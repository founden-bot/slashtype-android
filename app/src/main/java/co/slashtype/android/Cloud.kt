package co.slashtype.android

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * A person's Slashtype library, the one their computers type from, read into this phone. Connecting is optional: the app
 * shows a code, slashtype.co asks the person to sign in and confirm it, and the phone gets a key that can read snippets
 * and add new ones, never change or delete one. The key stays out of every backup.
 */
class Cloud private constructor(context: Context) {
    data class Pairing(val code: String, val secret: String, val url: String)
    enum class Added { YES, EXISTS, LIMIT, OFFLINE, NO }
    private class Refused(val status: Int, val reason: String) : Exception()

    private val library = Library.of(context)
    private val from = Shop.from(context)
    private val file = File(context.noBackupFilesDir, "library-key")
    // A pairing screen closes as soon as the connection exists. The first download belongs
    // to the library, so leaving the screen must not cancel it.
    private val downloads = MainScope()
    private val connection = LibraryConnection(runCatching { file.readText() }.getOrNull())
    private var key: String?
        get() = connection.key
        set(value) { connection.change(value); reading = false; if (value == null) file.delete() else file.writeText(value); connected = value != null }
    var connected by mutableStateOf(key != null)
        private set
    var reading by mutableStateOf(false)
        private set

    suspend fun startPairing(): Pairing = send("/api/apps/pair", form = mapOf("app" to "android", "from" to from))
        .let { Pairing(it.getString("code"), it.getString("secret"), it.getString("url")) }

    /** Asks until the person confirmed the code on slashtype.co. True once connected; false when the code ran out. */
    suspend fun finish(p: Pairing): Boolean {
        while (true) {
            val a = try { send("/api/apps/pair/poll", form = mapOf("secret" to p.secret)) } catch (_: IOException) { null } catch (_: Refused) { return false }
            when (a?.optString("state")) {
                null, "waiting" -> delay(2000)
                "ready" -> { key = a.getString("key"); downloads.launch { read() }; return true }
                else -> return false
            }
        }
    }

    suspend fun read() {
        val request = connection.startRead() ?: return
        reading = true
        try {
            val a = send("/api/v1/snippets", authorization = request.key)
            if (!connection.current(request)) return
            val known = library.shelf.synced.associateBy { it.keyword }
            val snippets = Snippet.list(a.getJSONArray("snippets")).map { s ->
                val old = known[s.keyword]
                if (old != null) s.copy(id = old.id, folder = old.folder) else s
            }
            // Only the web edition uses the connected library's plan. Publish it with its snippets.
            val unlimited = if (Shop.ON_SITE) a.optJSONObject("plan")?.optBoolean("personal") else null
            library.change { it.copy(synced = snippets, unlimited = unlimited ?: it.unlimited) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Offline, or the site does not answer: the snippets stay as they were last time.
        } finally { if (connection.current(request)) reading = false }
    }

    /** Adds a snippet to the library, so the person's computers type it too. */
    suspend fun add(s: Snippet): Added = try {
        val account = key ?: throw IOException("disconnected")
        send("/api/v1/snippets", authorization = account, json = JSONObject().put("keyword", s.keyword).put("name", s.name).put("text", s.text))
        if (key == account) read()
        Added.YES
    } catch (e: Refused) {
        when (e.reason) { "exists" -> Added.EXISTS; "limit" -> Added.LIMIT; else -> Added.NO }
    } catch (_: IOException) { Added.OFFLINE }

    fun disconnect() { key = null; library.change { it.copy(synced = emptyList(), unlimited = it.unlimited && !Shop.ON_SITE) } }

    private suspend fun send(path: String, authorization: String? = null, form: Map<String, String>? = null, json: JSONObject? = null): JSONObject = withContext(Dispatchers.IO) {
        val line = URL(SITE + path).openConnection() as HttpURLConnection
        try {
            line.connectTimeout = 15_000; line.readTimeout = 20_000; line.useCaches = false
            line.setRequestProperty("User-Agent", "Slashtype-Android/${BuildConfig.VERSION_NAME}")
            if (authorization != null) line.setRequestProperty("Authorization", "Bearer $authorization")
            val body = json?.toString() ?: form?.entries?.joinToString("&") { "${it.key}=${URLEncoder.encode(it.value, "UTF-8")}" }
            if (body != null) {
                line.requestMethod = "POST"; line.doOutput = true
                line.setRequestProperty("Content-Type", if (json != null) "application/json" else "application/x-www-form-urlencoded")
                line.outputStream.use { it.write(body.toByteArray()) }
            }
            val status = line.responseCode
            val text = (if (status < 400) line.inputStream else line.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val answer = runCatching { JSONObject(text) }.getOrNull()
            if (status !in 200..299) {
                // The key was turned off on slashtype.co: this phone is no longer connected.
                if (status == 401 && authorization != null) withContext(Dispatchers.Main) { if (key == authorization) disconnect() }
                throw Refused(status, answer?.optString("reason").orEmpty())
            }
            answer ?: throw IOException("no answer")
        } finally { line.disconnect() }
    }

    companion object {
        const val SITE = "https://slashtype.co"
        @Volatile private var one: Cloud? = null
        fun of(context: Context): Cloud = one ?: synchronized(this) { one ?: Cloud(context.applicationContext).also { one = it } }
    }
}
