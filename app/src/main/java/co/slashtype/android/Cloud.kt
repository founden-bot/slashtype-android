package co.slashtype.android

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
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
    private var key: String? = runCatching { file.readText() }.getOrNull()
        set(value) { field = value; if (value == null) file.delete() else file.writeText(value); connected = value != null }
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
                "ready" -> { key = a.getString("key"); read(); return true }
                else -> return false
            }
        }
    }

    suspend fun read() {
        if (key == null || reading) return
        reading = true
        try {
            val a = send("/api/v1/snippets", withKey = true)
            val known = library.shelf.synced.associateBy { it.keyword }
            library.change { l -> l.copy(synced = Snippet.list(a.optJSONArray("snippets")).map { s ->
                val old = known[s.keyword]
                if (old != null) s.copy(id = old.id, folder = old.folder) else s
            }) }
            // Sold on slashtype.co in this edition: a full library has no limit here either.
            if (Shop.ON_SITE) a.optJSONObject("plan")?.let { plan -> library.change { it.copy(unlimited = plan.optBoolean("personal")) } }
        } catch (_: Exception) {
            // Offline, or the site does not answer: the snippets stay as they were last time.
        } finally { reading = false }
    }

    /** Adds a snippet to the library, so the person's computers type it too. */
    suspend fun add(s: Snippet): Added = try {
        send("/api/v1/snippets", withKey = true, json = JSONObject().put("keyword", s.keyword).put("name", s.name).put("text", s.text))
        read()
        Added.YES
    } catch (e: Refused) {
        when (e.reason) { "exists" -> Added.EXISTS; "limit" -> Added.LIMIT; else -> Added.NO }
    } catch (_: IOException) { Added.OFFLINE }

    fun disconnect() { key = null; library.change { it.copy(synced = emptyList(), unlimited = it.unlimited && !Shop.ON_SITE) } }

    private suspend fun send(path: String, withKey: Boolean = false, form: Map<String, String>? = null, json: JSONObject? = null): JSONObject = withContext(Dispatchers.IO) {
        val line = URL(SITE + path).openConnection() as HttpURLConnection
        try {
            line.connectTimeout = 15_000; line.readTimeout = 20_000; line.useCaches = false
            line.setRequestProperty("User-Agent", "Slashtype-Android/${BuildConfig.VERSION_NAME}")
            if (withKey) line.setRequestProperty("Authorization", "Bearer $key")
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
                if (status == 401 && withKey) withContext(Dispatchers.Main) { disconnect() }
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
