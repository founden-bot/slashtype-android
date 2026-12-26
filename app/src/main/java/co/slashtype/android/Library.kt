package co.slashtype.android

import android.content.Context
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * The person's snippets, in one file of the app's own storage. The app changes it; the service that types reads the same
 * object, since both run in one process.
 */
class Library private constructor(private val context: Context) {
    data class Shelf(
        val snippets: List<Snippet> = emptyList(),
        /** A connected Slashtype library, as last read; its snippets are changed on slashtype.co or a computer. */
        val synced: List<Snippet> = emptyList(),
        val unlimited: Boolean = false,
        /** The person agreed to what the typing service reads (SetupScreen). Without it the service does nothing. */
        val agreed: Boolean = false,
        val bar: Boolean = true,
        /** How often a keyword became its text on this phone: a number only, for one request to rate the app. */
        val typed: Int = 0,
        val askedToRate: Boolean = false,
        val answersAdded: Boolean = false,
        /** The last occasion whose wishes were added (Occasion.Offer.key). */
        val wishesAdded: String = "",
    ) {
        /** Everything that can be typed: the phone's own first, and one snippet per keyword. */
        val all: List<Snippet> by lazy { (snippets + synced).distinctBy { it.keyword } }
        val keywords: Set<String> by lazy { all.mapTo(HashSet()) { it.keyword } }
        val folders: List<String> by lazy { all.map { it.folder.trim() }.filter { it.isNotEmpty() }.distinct().sorted() }
        val full: Boolean get() = !unlimited && snippets.size >= FREE
    }

    /** The agreement belongs to this phone: a restored backup on a new one asks again. */
    private val agreement = File(context.noBackupFilesDir, "agreed")
    private val file = AtomicFile(File(context.filesDir, "library.json"))

    var shelf by mutableStateOf(read())
        private set
    /** The last change is on the screen but not on the phone's storage (it is full). */
    var saveFailed by mutableStateOf(false)
        private set

    fun change(edit: (Shelf) -> Shelf) = synchronized(file) {
        val next = edit(shelf)
        if (next == shelf) return@synchronized
        shelf = next
        saveFailed = runCatching { write(next); if (next.agreed) agreement.createNewFile() else agreement.delete() }.isFailure
    }

    fun put(s: Snippet) = change { l -> l.copy(snippets = if (l.snippets.any { it.id == s.id }) l.snippets.map { if (it.id == s.id) s else it } else listOf(s) + l.snippets) }
    /** The buyers' replies, or an occasion's wishes. */
    fun addAnswers(list: List<Snippet>, occasion: String? = null) = change { l ->
        val have = l.snippets.mapTo(HashSet()) { it.keyword }
        val fresh = list.filter { it.keyword !in have }
        l.copy(snippets = fresh + l.snippets, answersAdded = l.answersAdded || occasion == null, wishesAdded = occasion ?: l.wishesAdded)
    }
    fun delete(s: Snippet) = change { l -> l.copy(snippets = l.snippets.filter { it.id != s.id }) }

    private fun read(): Shelf {
        val o = runCatching { JSONObject(file.readFully().decodeToString()) }.getOrNull()
            ?: return Shelf(snippets = starters(context), agreed = agreement.exists())
        return Shelf(
            Snippet.list(o.optJSONArray("snippets")), Snippet.list(o.optJSONArray("synced")),
            o.optBoolean("unlimited"), agreement.exists(), o.optBoolean("bar", true), o.optInt("typed"), o.optBoolean("askedToRate"), o.optBoolean("answersAdded"), o.optString("wishesAdded"),
        )
    }

    private fun write(l: Shelf) {
        fun list(s: List<Snippet>) = JSONArray().also { a -> s.forEach { a.put(it.json()) } }
        val o = JSONObject().put("snippets", list(l.snippets)).put("synced", list(l.synced))
            .put("unlimited", l.unlimited).put("bar", l.bar).put("typed", l.typed).put("askedToRate", l.askedToRate).put("answersAdded", l.answersAdded).put("wishesAdded", l.wishesAdded)
        val out = file.startWrite()
        try { out.write(o.toString().toByteArray()); file.finishWrite(out) } catch (e: Exception) { file.failWrite(out); throw e }
    }

    companion object {
        /** How many snippets the free app keeps on the phone itself. */
        const val FREE = 10
        @Volatile private var one: Library? = null
        fun of(context: Context): Library = one ?: synchronized(this) { one ?: Library(context.applicationContext).also { one = it } }

        private fun starters(c: Context) = listOf(
            Snippet(c.getString(R.string.keyword_late), c.getString(R.string.starter_late), c.getString(R.string.starter_late_name)),
            Snippet(c.getString(R.string.keyword_thanks), c.getString(R.string.starter_thanks), c.getString(R.string.starter_thanks_name)),
            Snippet(c.getString(R.string.keyword_today), "{date:long}", c.getString(R.string.starter_today_name)),
        )
    }
}
