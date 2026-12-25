package co.slashtype.android

import android.content.Context
import org.json.JSONObject
import java.util.Locale

/** Ready-made buyer replies for people who sell second-hand or handmade things online (EN, DE, FR, NL, IT, ES). */
data class ReadyReply(val name: String, val keyword: String, val text: String)

data class ReadyPack(
    val title: String,
    val row: String,
    val lead: String,
    val folder: String,
    val add: String,
    val answers: List<ReadyReply>,
)

object ReadyAnswers {
    private val supported = setOf("en", "de", "fr", "nl", "it", "es")

    fun parse(raw: String, lang: String): ReadyPack? {
        val code = lang.lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
        if (code !in supported) return null
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val o = root.optJSONObject(code) ?: return null
        val arr = o.optJSONArray("answers") ?: return null
        val items = (0 until arr.length()).mapNotNull { i ->
            val a = arr.optJSONObject(i) ?: return@mapNotNull null
            val name = a.optString("name")
            val keyword = a.optString("keyword")
            val text = a.optString("text")
            if (name.isBlank() || keyword.isBlank() || text.isBlank()) null else ReadyReply(name, keyword, text)
        }
        if (items.isEmpty()) return null
        return ReadyPack(
            title = o.optString("title"),
            row = o.optString("row"),
            lead = o.optString("lead"),
            folder = o.optString("folder"),
            add = o.optString("add"),
            answers = items,
        )
    }

    fun load(context: Context, locale: Locale = Locale.getDefault(), asset: String = "answers.json"): ReadyPack? =
        runCatching { context.assets.open(asset).bufferedReader().use { it.readText() } }
            .getOrNull()?.let { parse(it, locale.language) }

    fun loadHosts(context: Context, locale: Locale = Locale.getDefault()): ReadyPack? =
        load(context, locale, "host_answers.json")

    /** Preview without literal placeholder tokens like {cursor}. */
    fun cleanPreview(text: String): String =
        text.replace("{cursor}", "").lineSequence().map { it.trimEnd() }.joinToString("\n").trim()

    /** How many ready replies fit inside the free tier (or all of them once unlocked). */
    fun maxSelectable(unlimited: Boolean, existingCount: Int, packSize: Int, freeLimit: Int = Library.FREE): Int =
        if (unlimited) packSize else (freeLimit - existingCount).coerceIn(0, packSize)
}
