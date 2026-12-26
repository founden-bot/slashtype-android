package co.slashtype.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale

class RulesTest {
    private val keys = setOf("/addr", "/mo", "/monitor", ";sig", "/late", "omw")
    private fun match(text: String) = KeywordRule.match(text, keys)?.keyword

    @Test fun afterALetterWhereWordsHaveNoSpaces() {
        val own = setOf("/addr", "/地址", "omw")
        assertEquals(KeywordRule.Match("/addr", 3), KeywordRule.typed("请寄到/add", "请寄到/addr", own))
        assertEquals(KeywordRule.Match("/地址", 3), KeywordRule.typed("请寄到/", "请寄到/地址", own))
        assertEquals(KeywordRule.Match("/addr", 8), KeywordRule.typed("ส่งมาที่/add", "ส่งมาที่/addr", own))
        assertNull(KeywordRule.typed("адрес/add", "адрес/addr", own))
        assertNull(KeywordRule.typed("地址om", "地址omw", own))
        assertEquals("/ad", KeywordRule.word("请寄到/ad"))
        assertEquals("src/ad", KeywordRule.word("src/ad"))
    }

    @Test fun aKeywordExpandsOnItsLastCharacter() {
        assertEquals("/addr", match("/addr")); assertEquals("/addr", match("Send it to /addr")); assertEquals("/addr", match("(/addr"))
        assertEquals("/addr", match("line one\n/addr")); assertEquals(";sig", match("Bye ;sig")); assertEquals("omw", match("omw"))
        assertEquals(KeywordRule.Match("/addr", 11), KeywordRule.match("Send it to /addr", keys))
    }

    @Test fun neverInsideAWordOrAPath() {
        for (t in listOf("src/addr", "http://x.com/addr", "tomw", "a;sig", "//addr", "/add", "/addr2", "")) assertNull(t, match(t))
        assertNull(match("/addr ")) // it had its chance on the last character
    }

    @Test fun oneThatStartsALongerOneWaits() {
        assertNull(match("/mo")); assertEquals("/mo", match("/mo ")); assertEquals("/mo", match("/mo.")); assertEquals("/mo", match("/mo\n"))
        assertNull(match("/mon")); assertEquals("/monitor", match("/monitor")); assertNull(match("/mo_"))
    }

    @Test fun onlyTypingCounts() {
        fun typed(was: String, now: String) = KeywordRule.typed(was, now, keys)?.keyword
        assertEquals("/addr", typed("/add", "/addr")); assertEquals("/addr", typed("Hi /ad", "Hi /addr")) // a suggestion finishing it
        assertNull(typed("", "/addr")); assertNull(typed("Hi ", "Hi send /addr")) // pasted
        assertNull(typed("/addrx", "/addr")) // Backspace
        val own = setOf("/住所", "/地址", "/адрес")
        assertEquals(KeywordRule.Match("/住所", 3), KeywordRule.typed("はい ／じゅうしょ", "はい ／住所", own)) // the wide slash of a Japanese keyboard
        assertEquals(KeywordRule.Match("/住所", 3), KeywordRule.typed("はい /じゅうしょ", "はい /住所", own)); assertEquals(KeywordRule.Match("/地址", 0), KeywordRule.typed("/", "/地址", own))
        assertEquals(KeywordRule.Match("/адрес", 4), KeywordRule.typed("вот /адре", "вот /адрес", own)); assertNull(KeywordRule.typed("はい", "/住所", own))
        assertEquals(KeywordRule.Match("/late", 3), KeywordRule.typed("o", "ok /late bye", keys, whole = true)); assertNull(typed("o", "ok /late bye")) // the practice field of a phone that froze
        assertNull(typed("/addr", "/addr")); assertEquals("/mo", typed("/mo", "/mo "))
        assertEquals("/addr", typed("/adde", "/addr")) // the keyboard corrected the last letter
        assertEquals("/late", typed("ok /lat", "ok /late b")); assertEquals("/mo", typed("/m", "/mo x")) // an app that reports two keys at once
        assertNull(typed("/mo", "/mon")); assertNull(typed("a long text /addr", "a"))
    }

    @Test fun theBarOffersWhatFits() {
        val s = listOf(Snippet("/addr", "x", "Home address"), Snippet("/late", "y", "Running late"), Snippet("/ad", "z", "Ad copy"))
        fun offers(w: String) = KeywordRule.offers(KeywordRule.word(w), s).map { it.keyword }
        assertEquals(listOf("/addr", "/late", "/ad"), offers("see /")); assertEquals(listOf("/addr", "/ad"), offers("/ad")); assertEquals(listOf("/addr"), offers("/home"))
        assertTrue(offers("late").isEmpty()); assertTrue(offers("see ").isEmpty()); assertTrue(offers("(").isEmpty())
    }

    @Test fun aKeywordRightBehindASnippet() {
        val k = setOf("/late", "/mo", "/monitor")
        assertEquals(KeywordRule.Match("/late", 7), KeywordRule.behind("Sorry!", "Sorry! /late ok", k)); assertNull(KeywordRule.behind("I am /late", "I am /late ok", k))
        assertEquals(KeywordRule.Match("/monitor", 7), KeywordRule.behind("Monday", "Monday /monitor.", k)); assertNull(KeywordRule.behind("Sorry!", "Sorr", k))
    }

    @Test fun aWordTheKeyboardWritesAgain() {
        assertEquals("/addr please", KeywordRule.goOn("/addr plea", "please")); assertEquals("/addr please", KeywordRule.goOn("/addr plea", "se"))
        assertEquals("/addr ", KeywordRule.goOn("/addr", "addr ")); assertEquals("/late ok", KeywordRule.goOn("/late o", "ok"))
        assertEquals("/late aa", KeywordRule.goOn("/late a", "a")); assertEquals("/late", KeywordRule.goOn("/late", ""))
    }

    @Test fun whatIsWrongWithAKeyword() {
        val have = listOf(Snippet("/a1", "x"))
        assertEquals(Snippet.Problem.SHORT, Snippet.problem("/", "x", have)); assertEquals(Snippet.Problem.SPACE, Snippet.problem("/a b", "x", have))
        assertEquals(Snippet.Problem.TAKEN, Snippet.problem("/a1", "x", have)); assertEquals(Snippet.Problem.NO_TEXT, Snippet.problem("/a2", "", have))
        assertNull(Snippet.problem("/a2", "x", have))
    }

    private val clock = object : Placeholders.Clock {
        override fun pattern(moment: Date, pattern: String, locale: Locale) = SimpleDateFormat(pattern, locale).format(moment)
        private fun of(s: Placeholders.Style) = when (s) { Placeholders.Style.SHORT -> DateFormat.SHORT; Placeholders.Style.MEDIUM -> DateFormat.MEDIUM; Placeholders.Style.LONG -> DateFormat.LONG; else -> DateFormat.FULL }
        override fun style(moment: Date, date: Placeholders.Style?, time: Placeholders.Style?, locale: Locale) =
            if (date == null) "T" + of(time!!) else if (time == null) DateFormat.getDateInstance(of(date), locale).format(moment) else "DT"
    }
    private val now = GregorianCalendar(2026, 11, 23, 14, 5).time
    private fun fill(t: String, clip: String? = "copied") = Placeholders.fill(t, clock, now, clip, Locale.US)

    @Test fun placeholders() {
        assertEquals("Dec 23, 2026", fill("{date}").text); assertEquals("December 23, 2026", fill("{date:long}").text)
        assertEquals("2026-12-26", fill("{date format=\"yyyy-MM-dd\" offset=+3d}").text); assertEquals("2027-01-23", fill("{date +1M:yyyy-MM-dd}").text)
        assertEquals("Wednesday", fill("{day}").text); assertEquals("Tuesday", fill("{day offset=-1d}").text)
        assertEquals("x copied y", fill("x {clipboard} y").text); assertEquals("x ${Placeholders.CLIPBOARD} y", fill("x {clipboard} y", null).text)
        assertEquals(Placeholders.Filled("Dear ,\nBye", 5), fill("Dear {cursor},\nBye")); assertEquals(36, fill("{uuid}").text.length)
    }

    @Test fun anotherAppsPlaceholderIsTypedAsWritten() {
        for (t in listOf("{name}", "{{date}}", "{clipboard offset=1}", "{date x=1}", "{ }", "a { b", "{argument name=\"x\"}")) assertEquals(t, fill(t).text)
    }

    @Test fun aLetterLostWhileClearingComesBack() {
        fun meant(stream: String, seen: String?, front: String, late: String) = KeywordRule.meant(stream, seen, front, late)
        assertEquals("/late bye /", meant("/late by", "/late bye", "/", " /"))     // "e" went, the slash stayed
        assertEquals("/late bye /", meant("/late by", "/late bye", "/ ", "/"))     // and the space came in front
        assertEquals("/late bye", meant("/late", "/late by", "/la", "e"))
        assertEquals("/late by /", meant("/late by", null, "/ ", "/"))              // no report of it at all
        assertEquals("/late /late", meant("/late /la", "/late /lalat", "/la", "e")) // lost, and the keyboard's word once more
        assertEquals("/late t", meant("/late", "/late t", "", ""))                  // a field given a whole new text
        assertEquals("/late by /", meant("/late by", null, "/", " /"))              // never a slash nobody typed
        assertEquals("/late by", meant("/late", null, " ", "by"))                   // typed in front of the snippet
        assertEquals("/late bye", meant("/late by", "/late by", "", "bye"))         // the keyboard's word once more
        assertEquals("/late bye", meant("/late bye", "/late b", "", ""))
    }

    @Test fun foldersAndReadyAnswers() {
        val withFolder = Snippet("/yes", "Hi! Yes, still available.{cursor}", "Still available", "id-1", "Selling")
        assertEquals("Hi! Yes, still available.", withFolder.preview)
        assertTrue(withFolder.matches("selling"))
        val roundTrip = Snippet.list(org.json.JSONArray().put(withFolder.json())).single()
        assertEquals("Selling", roundTrip.folder)
        val legacy = org.json.JSONObject().put("id", "old").put("keyword", "/old").put("name", "Old").put("text", "Hello")
        assertEquals("", Snippet.list(org.json.JSONArray().put(legacy)).single().folder)

        val raw = java.io.File("src/main/assets/answers.json").readText()
        for (lang in listOf("en", "de", "fr", "nl", "it", "es")) {
            val pack = ReadyAnswers.parse(raw, lang)
            assertTrue("pack missing for $lang", pack != null)
            assertEquals(8, pack!!.answers.size)
            assertTrue(pack.folder.isNotBlank())
            val seen = mutableListOf<Snippet>()
            for (a in pack.answers) {
                assertNull("bad keyword ${a.keyword} in $lang", Snippet.problem(a.keyword, a.text, seen))
                assertTrue("cursor leaked in preview", "{cursor}" !in ReadyAnswers.cleanPreview(a.text))
                seen.add(Snippet(a.keyword, a.text, a.name, folder = pack.folder))
            }
        }
        assertNull(ReadyAnswers.parse(raw, "ja"))
        assertEquals(7, ReadyAnswers.maxSelectable(unlimited = false, existingCount = 3, packSize = 8))
        assertEquals(0, ReadyAnswers.maxSelectable(unlimited = false, existingCount = 10, packSize = 8))
        assertEquals(8, ReadyAnswers.maxSelectable(unlimited = true, existingCount = 10, packSize = 8))
    }

    /** The wishes: complete in every language, no keyword that starts another, each at its own time of year. */
    @Test fun wishesAtTheirTime() {
        val raw = java.io.File("src/main/assets/occasions.json").readText()
        val all = org.json.JSONArray(raw)
        for (i in 0 until all.length()) {
            val words = all.getJSONObject(i).getJSONObject("words")
            for (language in words.keys()) {
                val pack = ReadyAnswers.pack(words.getJSONObject(language))!!
                assertEquals(language, 6, pack.answers.size)
                for (a in pack.answers) {
                    assertTrue("$language ${a.keyword}", a.keyword.startsWith("/") && a.keyword.length in 2..16 && a.keyword.none { it.isWhitespace() })
                    assertTrue("$language ${a.keyword} starts another", pack.answers.none { it !== a && it.keyword.startsWith(a.keyword) })
                }
            }
        }
        fun offer(day: String, language: String) = Occasion.on(java.time.LocalDate.parse(day), language, raw)?.key
        assertNull(offer("2026-12-17", "en"))
        assertEquals("newyear-2027", offer("2026-12-28", "en"))
        assertEquals("newyear-2027", offer("2027-01-14", "ko"))
        assertNull(offer("2027-01-15", "ko"))
        assertEquals("lunar-2027", offer("2027-02-06", "zh-Hant"))
        assertNull(offer("2027-02-06", "en"))
        for (l in listOf("ar", "tr", "id")) assertEquals("ramadan-2027", offer("2027-02-08", l))
        assertNull(offer("2027-02-08", "en"))
        assertEquals("eid-2027", offer("2027-03-10", "tr"))
        assertEquals("newyear-2028", offer("2027-12-20", "de"))
        assertNull(offer("2026-12-28", "he"))
        assertEquals("zh-Hant", Occasion.code(java.util.Locale.forLanguageTag("zh-TW")))
        assertEquals("zh-Hans", Occasion.code(java.util.Locale.forLanguageTag("zh-CN")))
        assertEquals("pt-BR", Occasion.code(java.util.Locale.forLanguageTag("pt-BR")))
        assertEquals("id", Occasion.code(java.util.Locale.forLanguageTag("id-ID")))
    }
}
