package co.slashtype.android

import android.content.Context
import org.json.JSONArray
import java.time.LocalDate
import java.util.Locale

/** Ready wishes for a time of year (New Year, Lunar New Year, Ramadan, Eid), offered in the languages that have them from a while
 *  before the day until a while after it: people answer more wishes than they send. assets/occasions.json holds the words
 *  and the days, the same as the iPhone app's; nothing is fetched. */
object Occasion {
    /** [key] names this year's: December's wishes are for the year to come, so each year's are offered once. */
    data class Offer(val key: String, val pack: ReadyPack)

    fun on(day: LocalDate, language: String, raw: String): Offer? {
        val all = runCatching { JSONArray(raw) }.getOrNull() ?: return null
        val date = day.toString()
        for (i in 0 until all.length()) {
            val o = all.getJSONObject(i)
            val words = o.getJSONObject("words").optJSONObject(language) ?: continue
            val times = o.getJSONArray("when")
            val now = (0 until times.length()).any { t ->
                val from = times.getJSONArray(t).getString(0); val to = times.getJSONArray(t).getString(1)
                date.takeLast(from.length) >= from && date.takeLast(to.length) <= to
            }
            if (now) return ReadyAnswers.pack(words)?.let { Offer("${o.getString("id")}-${day.plusDays(30).year}", it) }
        }
        return null
    }

    fun load(context: Context, day: LocalDate = LocalDate.now()): Offer? =
        runCatching { context.assets.open("occasions.json").bufferedReader().use { it.readText() } }
            .getOrNull()?.let { on(day, code(context.resources.configuration.locales[0]), it) }

    /** The language as occasions.json names it. */
    fun code(l: Locale): String = when (l.language) {
        "in" -> "id"
        "no", "nn" -> "nb"
        "pt" -> if (l.country == "BR") "pt-BR" else "pt-PT"
        "zh" -> if (l.script == "Hant" || l.script != "Hans" && l.country in setOf("TW", "HK", "MO")) "zh-Hant" else "zh-Hans"
        else -> l.language
    }
}
