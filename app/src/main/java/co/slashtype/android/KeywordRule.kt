package co.slashtype.android

/**
 * When a typed keyword becomes its snippet: the same rules as Slashtype on the Mac, Windows and the iPhone, stated over
 * the text before the cursor.
 *   - A keyword expands the moment its last character is typed, when it starts the text or follows a space or
 *     punctuation, never inside a word or a path ("src/fix", "http://x.com/cc"). Where words have no spaces between them
 *     (Chinese, Japanese, Thai) it may follow a letter.
 *   - A keyword that starts a longer one ("/mo" and "/monitor") waits for a space, Return or punctuation.
 */
object KeywordRule {
    const val MAX = 64
    /** The slash as a Japanese or Chinese keyboard writes it among its own characters: it counts as "/", place for place. */
    private const val WIDE = '／'
    private fun narrow(text: String) = text.replace(WIDE, '/')

    /** The keyword stands at [start] of the text before the cursor; what follows it there is kept behind the snippet. */
    data class Match(val keyword: String, val start: Int)

    /** The keyword the text before the cursor has just completed, if any. */
    fun match(before: String, keywords: Set<String>): Match? {
        longest(before, keywords)?.let { if (!startsLonger(it, keywords)) return Match(it, before.length - it.length) }
        val last = before.lastOrNull() ?: return null
        if (!ends(last)) return null
        val typed = before.dropLast(1)
        return longest(typed, keywords)?.takeIf { startsLonger(it, keywords) }?.let { Match(it, typed.length - it.length) }
    }

    /**
     * The same, for a change from [was] to [now] (both the text before the cursor): only what a person typed counts. The
     * keyword must have been begun before this change, so a pasted text that holds one stays as it is; a suggestion the
     * keyboard completes ("/ad" to "/addr ") counts as typed. An app that reports fast typing in one go ("/lat" to
     * "/late b") counts too: each place the text stood at in between is looked at. Where nobody pastes ([whole], the app's own
     * place to practise) a keyword counts also when it came in one go: a slow phone reports what was typed in its first seconds so.
     */
    fun typed(was: String, now: String, keywords: Set<String>, whole: Boolean = false): Match? {
        if (WIDE in now) return typed(narrow(was), narrow(now), keywords, whole)
        if (was == now) return null
        val same = was.commonPrefixWith(now).length
        // Shorter by Backspace is no typing; shorter by a choice is: Japanese kana become the characters they mean ("/じゅうしょ", "/住所").
        if (was.startsWith(now) || now.length <= was.length && same < was.length - MAX) return null
        for (end in same + 1..now.length) match(now.substring(0, end), keywords)?.let { return it.takeIf { m -> whole || m.start < same || end == same + 1 && now.length == was.length + 1 } }
        return null
    }

    /** A keyword typed whole behind a snippet that was still going in: [head] is the text up to that snippet's end. */
    fun behind(head: String, now: String, keywords: Set<String>): Match? {
        if (WIDE in now) return behind(narrow(head), narrow(now), keywords)
        if (!now.startsWith(head)) return null
        for (end in head.length + 1..now.length) match(now.substring(0, end), keywords)?.let { if (it.start >= head.length) return it }
        return null
    }

    private fun startsLonger(keyword: String, all: Set<String>) = all.any { it.length > keyword.length && it.startsWith(keyword) }

    private fun longest(text: String, keywords: Set<String>) = keywords.filter { k ->
        k.isNotEmpty() && text.endsWith(k) && (text.length == k.length || text[text.length - k.length - 1].let { startsAfter(it) || spaceless(it) && !k.first().isLetterOrDigit() })
    }.maxByOrNull { it.length }

    /** The word being typed at the end of [before], with the "/" it may start with: what the bar offers matches for. */
    fun word(before: String): String {
        val run = before.takeLastWhile { !it.isWhitespace() }.takeLast(MAX)
        val slash = maxOf(run.lastIndexOf('/'), run.lastIndexOf(WIDE))
        return if (slash > 0 && spaceless(run[slash - 1])) run.substring(slash) else run
    }

    /** Chinese, Japanese and Thai are written without spaces, so there a "/keyword" may follow a letter. */
    fun spaceless(c: Char) = c in '\u0E00'..'\u0E7F' || c in '\u3040'..'\u30FF' || c in '\u3400'..'\u9FFF' || c in '\uF900'..'\uFAFF'

    /** The snippets the word being typed could mean: its keyword, or a word of its name, starts with it. */
    fun offers(word: String, snippets: List<Snippet>): List<Snippet> {
        if (WIDE in word) return offers(narrow(word), snippets)
        val bare = word.dropWhile { !it.isLetterOrDigit() }
        if (word.isEmpty() || word.first().isLetterOrDigit()) return emptyList()
        // Only a word that begins the way one of the keywords does ("/", ";", "."), so nothing shows over ordinary typing.
        if (snippets.none { it.keyword.first() == word.first() }) return emptyList()
        if (bare.isEmpty()) return snippets.filter { it.keyword.startsWith(word) }
        val byKeyword = snippets.filter { it.keyword.startsWith(word, ignoreCase = true) }
        val byName = snippets.filter { s -> s !in byKeyword && s.name.split(' ').any { it.startsWith(bare, ignoreCase = true) } }
        return byKeyword + byName
    }

    /**
     * What a person typed so far ([stream]) and what came next ([more]). A keyboard that had not finished its word writes
     * it once more, one letter longer ("plea", then "pleas"): then only what is new is added.
     */
    fun goOn(stream: String, more: String): String {
        val word = stream.takeLastWhile { it.isLetterOrDigit() }
        val again = word.isNotEmpty() && more.startsWith(word) && (word.length > 1 || more.length > 1)
        return (if (again) stream.dropLast(word.length) else stream) + more
    }

    /**
     * What a person typed from the keyword on, told from what stands there once the snippet is in: [stream] is the
     * keyword and what followed it when its place was cleared, [front] what stands in front of the snippet and [late]
     * what stands behind what followed. A letter that came between looking and clearing is gone from the field, and in
     * exchange the clearing left the start of the keyword standing: the field had reported that letter ([seen]).
     */
    fun meant(stream: String, seen: String?, front: String, late: String): String {
        val all = if (seen != null && seen.length > stream.length && seen.startsWith(stream)) goOn(stream, seen.substring(stream.length)) else stream
        return goOn(goOn(all, front.substring(left(stream, front))), late)
    }

    /** How many signs of the keyword the clearing left standing in [front]: as many letters typed meanwhile went instead. */
    fun left(stream: String, front: String) = front.commonPrefixWith(stream).length

    private val joiners = setOf('/', '\\', '.', ':', '_', '-', '~', '@', '$', '%', '#', '&', '=', '+')

    fun startsAfter(previous: Char) = previous.isWhitespace() || !previous.isLetterOrDigit() && previous !in joiners

    private fun ends(c: Char) = c.isWhitespace() || !c.isLetterOrDigit() && c !in setOf('_', '-', '/')
}
