package co.slashtype.android

import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * The dynamic placeholders a snippet's text may hold, filled in at the moment it is typed: the set every Slashtype app
 * shares, in Raycast's and Alfred's spelling, so a snippet types the same on a phone as on a computer.
 *
 *   {clipboard} {cursor} {date} {time} {datetime} {day} {uuid}
 *   {date format="yyyy-MM-dd"} {date offset="+2y +5M"} {day offset=-3d} and {date:short} {time:full} {date +7d +3h:long}
 *
 * Offset units: m minutes, h hours, d days, w weeks, M months, y years. Anything else between braces is typed as written.
 */
object Placeholders {
    /** Stands where the clipboard goes: Android lets only the app in front read it, so that app pastes it itself. */
    const val CLIPBOARD = '\uE000'
    private const val CURSOR = "\u0000cursor\u0000"

    /** @property cursorBack how far the cursor goes back from the end once the text is in. */
    data class Filled(val text: String, val cursorBack: Int)

    enum class Style { SHORT, MEDIUM, LONG, FULL }

    /** Writes a moment: with a Unicode pattern, or with a date and a time style (null: that part is left out). */
    interface Clock {
        fun pattern(moment: Date, pattern: String, locale: Locale): String
        fun style(moment: Date, date: Style?, time: Style?, locale: Locale): String
    }

    private val token = Regex(
        """(?<!\{)\{(clipboard|cursor|datetime|date|time|day|uuid)((?:\s+[+-]\d+[mhdwMy])*)(?::([^{}\n]+))?((?:\s+[a-z]+=(?:"[^"\n]*"|[^\s"{}]+))*)\s*\}(?!\})"""
    )
    private val attribute = Regex("""([a-z]+)=(?:"([^"\n]*)"|([^\s"{}]+))""")
    private val term = Regex("""([+-])(\d+)([mhdwMy])""")

    fun fill(text: String, clock: Clock, now: Date = Date(), clipboard: String? = null, locale: Locale = Locale.getDefault()): Filled {
        if ('{' !in text) return Filled(text, 0)
        val out = StringBuilder()
        var cursor = -1
        var last = 0
        for (m in token.findAll(text)) {
            val value = value(m, now, clipboard, clock, locale) ?: continue
            out.append(text, last, m.range.first)
            if (value == CURSOR) { if (cursor < 0) cursor = out.length } else out.append(value)
            last = m.range.last + 1
        }
        out.append(text, last, text.length)
        return Filled(out.toString(), if (cursor < 0) 0 else out.length - cursor)
    }

    private fun value(m: MatchResult, now: Date, clipboard: String?, clock: Clock, locale: Locale): String? {
        val name = m.groupValues[1]
        val offsets = m.groupValues[2]
        val alfred = m.groupValues[3].trim().ifEmpty { null }
        val attributes = attribute.findAll(m.groupValues[4]).associate { it.groupValues[1] to it.groupValues[2].ifEmpty { it.groupValues[3] } }
        val isDate = name in setOf("date", "time", "datetime", "day")
        // Options only a date takes, or an attribute Slashtype does not know, mean another app's placeholder.
        if (!isDate && (offsets.isNotEmpty() || alfred != null || attributes.isNotEmpty())) return null
        if (attributes.keys.any { it != "format" && it != "offset" }) return null
        if (alfred != null && "format" in attributes) return null
        when (name) {
            "clipboard" -> return clipboard ?: CLIPBOARD.toString()
            "cursor" -> return CURSOR
            "uuid" -> return UUID.randomUUID().toString().uppercase()
        }
        val at = Calendar.getInstance().apply { time = now }
        for (t in term.findAll(offsets + " " + (attributes["offset"] ?: ""))) {
            val n = t.groupValues[2].toIntOrNull() ?: return null
            at.add(
                when (t.groupValues[3]) {
                    "m" -> Calendar.MINUTE; "h" -> Calendar.HOUR_OF_DAY; "d" -> Calendar.DAY_OF_YEAR
                    "w" -> Calendar.WEEK_OF_YEAR; "M" -> Calendar.MONTH; else -> Calendar.YEAR
                }, if (t.groupValues[1] == "-") -n else n
            )
        }
        val style = Style.entries.firstOrNull { it.name.lowercase() == alfred }
        val pattern = attributes["format"]?.ifEmpty { null } ?: alfred.takeIf { style == null }
        return runCatching {
            when {
                pattern != null -> clock.pattern(at.time, pattern, locale)
                name == "day" -> clock.pattern(at.time, "EEEE", locale)
                else -> clock.style(at.time, if (name == "time") null else style ?: Style.MEDIUM, if (name == "date") null else style ?: Style.SHORT, locale)
            }
        }.getOrNull()
    }
}

/** The phone's own clock and date style. */
object PhoneClock : Placeholders.Clock {
    override fun pattern(moment: Date, pattern: String, locale: Locale): String = android.icu.text.SimpleDateFormat(pattern, locale).format(moment)
    override fun style(moment: Date, date: Placeholders.Style?, time: Placeholders.Style?, locale: Locale): String {
        fun Placeholders.Style.icu() = when (this) {
            Placeholders.Style.SHORT -> android.icu.text.DateFormat.SHORT
            Placeholders.Style.MEDIUM -> android.icu.text.DateFormat.MEDIUM
            Placeholders.Style.LONG -> android.icu.text.DateFormat.LONG
            Placeholders.Style.FULL -> android.icu.text.DateFormat.FULL
        }
        return when {
            date == null -> android.icu.text.DateFormat.getTimeInstance(time!!.icu(), locale)
            time == null -> android.icu.text.DateFormat.getDateInstance(date.icu(), locale)
            else -> android.icu.text.DateFormat.getDateTimeInstance(date.icu(), time.icu(), locale)
        }.format(moment)
    }
}
