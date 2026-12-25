package co.slashtype.android

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** One saved text and the keyword that types it. */
data class Snippet(
    val keyword: String,
    val text: String,
    val name: String = "",
    val id: String = UUID.randomUUID().toString(),
    val folder: String = "",
) {
    /** What a list or the bar calls it: its name, else its own first words. */
    val title: String
        get() {
            if (name.isNotBlank()) return name
            text.replace("{cursor}", "").lineSequence().firstOrNull { it.isNotBlank() }?.let { if (!it.startsWith("{")) return it.trim().take(40) }
            return keyword.dropWhile { !it.isLetterOrDigit() }.ifEmpty { keyword }.replaceFirstChar { it.uppercase() }
        }

    /** The text on one line, for a preview. */
    val preview: String get() = text.replace("{cursor}", "").take(160).lineSequence().filter { it.isNotBlank() }.joinToString(" ") { it.trim() }

    fun matches(query: String): Boolean = query.isBlank() || listOf(keyword, name, text, folder).any { it.contains(query.trim(), ignoreCase = true) }

    fun json(): JSONObject = JSONObject().put("id", id).put("keyword", keyword).put("name", name).put("text", text).apply {
        if (folder.isNotBlank()) put("folder", folder)
    }

    companion object {
        fun list(a: JSONArray?): List<Snippet> = (0 until (a?.length() ?: 0)).mapNotNull { i ->
            val o = a!!.optJSONObject(i) ?: return@mapNotNull null
            val k = o.optString("keyword")
            if (k.isEmpty()) null else Snippet(
                k,
                o.optString("text"),
                if (o.isNull("name")) "" else o.optString("name"),
                o.optString("id").ifEmpty { UUID.randomUUID().toString() },
                if (o.isNull("folder")) "" else o.optString("folder").trim(),
            )
        }

        /** What is wrong with a keyword, or null. The same limits as the website's (lib/slashtype/keywords.ts). */
        fun problem(keyword: String, text: String, others: List<Snippet>): Problem? = when {
            keyword.isEmpty() -> Problem.NO_KEYWORD
            keyword.any { it.isWhitespace() } -> Problem.SPACE
            keyword.length < 2 -> Problem.SHORT
            keyword.length > KeywordRule.MAX -> Problem.LONG
            others.any { it.keyword == keyword } -> Problem.TAKEN
            text.isEmpty() -> Problem.NO_TEXT
            else -> null
        }
    }

    enum class Problem { NO_KEYWORD, SPACE, SHORT, LONG, TAKEN, NO_TEXT }
}
