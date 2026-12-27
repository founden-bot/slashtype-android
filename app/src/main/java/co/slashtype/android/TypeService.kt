package co.slashtype.android

import android.accessibilityservice.AccessibilityService
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.annotation.RequiresApi
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit

/**
 * Types a snippet where its keyword was typed, with whatever keyboard the person uses.
 *
 * It sees the text of the field being typed in, only to compare its end with the person's own keywords. Nothing of it is
 * kept, logged or sent anywhere, password fields are left alone, and it does nothing at all until the person agreed to
 * that in the app (Library.Shelf.agreed).
 *
 * From Android 13 the snippet goes in the way a keyboard puts text in (an accessibility service may be an input method),
 * so a formatted email or a web page keeps everything around it. Before that, the field is given its new text.
 */
class TypeService : AccessibilityService() {
    private val library by lazy { Library.of(this) }
    private val main = Handler(Looper.getMainLooper())
    private val worker = HandlerThread("typing").apply { start() }
    private val typing by lazy { Handler(worker.looper) }
    private val bar by lazy { SnippetBar(this) { choose(it) } }
    /** The field being typed in: its node, and the text before its cursor. */
    @Volatile private var field: AccessibilityNodeInfo? = null
    @Volatile private var before = ""
    /** Our own text is going in: the changes it causes are not typing. */
    @Volatile private var busy = false
    /** The text before the cursor as last seen while a snippet was going in. */
    private var meanwhile: Pair<String, AccessibilityNodeInfo>? = null
    /** The text up to the keyword's end, and the most typed behind it that the field reported before the snippet took its place. */
    @Volatile private var ready = ""
    @Volatile private var reported: String? = null
    /** When a field last reported a change, and how long after the one before. */
    @Volatile private var changedAt = 0L
    @Volatile private var gap = 0L

    override fun onServiceConnected() {
        running = this
        if (BuildConfig.DEBUG) Log.i("TYPED", "service connected")
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean { if (BuildConfig.DEBUG) Log.i("TYPED", "service unbound"); running = null; bar.hide(); return super.onUnbind(intent) }
    override fun onDestroy() { running = null; bar.hide(); worker.quitSafely(); super.onDestroy() }
    override fun onInterrupt() = Unit

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val shelf = library.shelf
        if (BuildConfig.DEBUG) Log.d("TYPED", "news ${AccessibilityEvent.eventTypeToString(event.eventType)} ${event.packageName} agreed ${shelf.agreed} practice $practice")
        if (!shelf.agreed) return bar.hide()
        // In the app itself a keyword is typed to be saved or searched for, except where it is practised.
        val typing = event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED || event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED
        if (typing && !practice && event.packageName == packageName) return bar.hide()
        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> changed(event, shelf)
            AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED -> moved(event)
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> if (event.packageName != packageName || bar.isShown && !bar.owns(event)) main.postDelayed({ if (!keyboardShown()) bar.hide() }, 150)
        }
    }

    private fun changed(event: AccessibilityEvent, shelf: Library.Shelf) {
        if (event.isPassword) return bar.hide()
        val text = event.text.firstOrNull()?.toString() ?: return bar.hide()
        val cursor = (event.fromIndex + event.addedCount).coerceIn(0, text.length)
        if (event.fromIndex < 0) return
        val now = text.substring(0, cursor)
        val old = event.beforeText?.toString()
        // What stood before the cursor before this change: the old text up to the same distance from its end.
        val was = old?.let { o -> o.substring(0, (o.length - (text.length - cursor)).coerceIn(0, o.length)) } ?: before
        before = now
        SystemClock.uptimeMillis().let { gap = it - changedAt; changedAt = it }
        val node = event.source
        if (BuildConfig.DEBUG) Log.d("TYPED", "event ${event.packageName} length ${was.length} to ${now.length} ${node?.className} editable ${node?.isEditable} busy $busy")
        if (node == null) return bar.hide()
        if (node.isPassword || !node.isEditable) return bar.hide()
        field = node
        if (busy) {
            if (now.startsWith(ready) && now.length > (reported?.length ?: 0)) reported = now
            meanwhile = now to node
            return bar.hide()
        }
        val match = KeywordRule.typed(was, now, shelf.keywords, whole = event.packageName == packageName)
        val snippet = match?.let { m -> shelf.all.firstOrNull { it.keyword == m.keyword } }
        if (snippet != null) { bar.hide(); insert(snippet, now.substring(match.start, match.start + match.keyword.length), now.substring(0, match.start), node); return }
        offer(now, shelf)
    }

    // WebView can expose the selection only on the event, not on the refreshed node.
    private class Selection(val node: AccessibilityNodeInfo, val from: Int, val to: Int, val whenSent: Long)
    @Volatile private var selection: Selection? = null
    private val selectionChanged = Semaphore(0)

    private fun moved(event: AccessibilityEvent) {
        if (busy) {
            selection = if (event.isPassword) null else event.source?.let {
                Selection(it, event.fromIndex, event.toIndex, event.eventTime)
            }
            selectionChanged.release()
        }
        if (!bar.isShown || busy || event.isPassword) return
        val text = event.text.firstOrNull()?.toString() ?: return
        if (event.fromIndex == event.toIndex && event.fromIndex in 0..text.length) {
            val now = text.substring(0, event.fromIndex)
            if (now != before) { before = now; offer(now, library.shelf) }
        }
    }

    private fun offer(now: String, shelf: Library.Shelf) {
        val offers = if (shelf.bar) KeywordRule.offers(KeywordRule.word(now), shelf.all) else emptyList()
        if (offers.isEmpty()) bar.hide() else bar.show(offers.take(12), barFloor())
    }

    /** A snippet tapped in the bar takes the place of the word typed so far. */
    private fun choose(snippet: Snippet) {
        val node = field ?: return
        val word = KeywordRule.word(before)
        insert(snippet, word, before.dropLast(word.length), node)
    }

    private fun insert(snippet: Snippet, typed: String, ahead: String, node: AccessibilityNodeInfo) {
        ready = ahead + typed; reported = null; selection = null
        busy = true; meanwhile = null
        typing.post {
            val filled = Placeholders.fill(snippet.text, PhoneClock)
            var byKeys = false
            val done = runCatching {
                // A web page does not say what stands before its cursor when asked as a keyboard asks, only as a field.
                val web = webRole(node) != null
                // A selection in a rich editor temporarily replaces the cursor. Wait for
                // the trailing input even if the last two reports were far apart.
                if (web && isFormatted(node)) {
                    val until = SystemClock.uptimeMillis() + 2500
                    while (SystemClock.uptimeMillis() - changedAt < 700 && SystemClock.uptimeMillis() < until) Thread.sleep(25)
                } else rest(if (web) 450 else 250)
                byKeys = Build.VERSION.SDK_INT >= 33 && !web && asKeyboard(typed, ahead, filled, node)
                byKeys || asField(typed, ahead, filled, node)
            }.onFailure { if (BuildConfig.DEBUG) Log.w("TYPED", it) }.getOrDefault(false)
            if (BuildConfig.DEBUG) Log.i("TYPED", "inserted: $done by ${if (byKeys) "keyboard" else "field"} ${node.className} ${webRole(node)}")
            if (done) library.change { it.copy(typed = it.typed + 1) }
            main.postDelayed({
                busy = false
                selection = null
                // A keyword typed right behind the snippet, while it was going in, has its turn now. The field is asked what
                // stands there: a text set whole is not reported by every Android.
                val (heard, there) = meanwhile ?: return@postDelayed
                val now = standing(there) ?: heard
                before = now
                val head = ahead + filled.text.dropLast(filled.cursorBack)
                val shelf = library.shelf
                val next = (KeywordRule.behind(head, now, shelf.keywords) ?: KeywordRule.behind(head, heard, shelf.keywords)?.also { before = heard })?.takeIf { done }
                // Or a slash typed there: the bar it asks for comes now.
                if (next == null) return@postDelayed offer(before, shelf)
                shelf.all.firstOrNull { it.keyword == next.keyword }?.let { insert(it, before.substring(next.start, next.start + next.keyword.length), before.substring(0, next.start), there) }
            }, 60)
        }
    }

    /** The text before the cursor, as the field itself says now. */
    private fun standing(node: AccessibilityNodeInfo): String? {
        if (!node.refresh()) return null
        if (node.isShowingHintText) return ""
        val text = node.text ?: return null
        return node.textSelectionEnd.takeIf { it in 0..text.length }?.let { text.substring(0, it) }
    }

    /**
     * A letter typed in the very moment the snippet goes in can be lost or land in front of it. So where keys come faster
     * than one in [quiet] milliseconds, the burst ends first (two and a half seconds at most); else the snippet goes in at once.
     */
    private fun rest(quiet: Long) {
        if (gap >= quiet) return
        val end = SystemClock.uptimeMillis() + 2500
        while (SystemClock.uptimeMillis() - changedAt < quiet && SystemClock.uptimeMillis() < end) Thread.sleep(20)
    }

    /** The keyword and what was typed behind it, as the field last reported them before [snippet] took their place. */
    private fun seen(ahead: String, snippet: String) = reported?.substring(ahead.length)?.takeIf { !it.startsWith(snippet) }

    /** Android 13 and later: erase and write like a keyboard, through the connection the field gives input methods. */
    @RequiresApi(33)
    private fun asKeyboard(typed: String, ahead: String, filled: Placeholders.Filled, node: AccessibilityNodeInfo): Boolean {
        val method = inputMethod ?: return false
        if (!method.currentInputStarted || method.currentInputEditorInfo?.packageName != node.packageName?.toString()) return false
        val line = method.currentInputConnection ?: return false
        fun read() = line.getSurroundingText(NEAR, 0, 0)?.let { Near(it.text.toString().take(it.selectionEnd.coerceIn(0, it.text.length)), it.offset) }
        val stands = extra(read() ?: return false, ahead) ?: return false
        if (!stands.startsWith(typed)) return false
        // Letters typed since then stand behind the keyword, and stay, where the cursor is to be.
        var stream = stands
        /** Empties the place between [ahead] and the cursor, where [known] stood; what an unfinished word there took along of [ahead] comes back. */
        fun clear(known: String): String? {
            // The keyboard may still hold the last word as unfinished ("composing"); writing nothing ends that and removes it.
            line.commitText("", 1, null)
            val near = read() ?: return null
            val left = extra(near, ahead) ?: return if (near.offset >= 0) ahead.drop(near.offset + near.text.length) else ""
            if (left.startsWith(known)) stream = KeywordRule.goOn(stream, left.substring(known.length)) // typed this very moment
            if (left.isNotEmpty()) line.deleteSurroundingText(left.length, 0)
            return ""
        }
        val cursor = filled.text.length - filled.cursorBack
        val before = filled.text.substring(0, cursor)
        val after = filled.text.substring(cursor)
        fun write(lost: String) = (lost + before + stream.substring(typed.length) + after).split(Placeholders.CLIPBOARD).forEachIndexed { i, part ->
            if (i > 0) line.performContextMenuAction(android.R.id.paste)
            if (part.isNotEmpty()) line.commitText(part, 1, null)
        }
        write(clear(stands) ?: return false)
        if (filled.cursorBack > 0) {
            line.getSurroundingText(NEAR, 0, 0)?.let { val end = it.offset + it.selectionEnd; if (it.offset >= 0) line.setSelection(end - filled.cursorBack, end - filled.cursorBack) }
            return true
        }
        // The person types on meanwhile: letters can land in front of the snippet, and the keyboard can write its last word
        // once more. So look at what stands there, and put it right; twice at most, since that takes time as well.
        var again = 0
        if (Placeholders.CLIPBOARD !in before) for (look in 0..8) {
            if (look > 0) Thread.sleep(40)
            val now = extra(read() ?: break, ahead) ?: break
            val at = now.indexOf(before).takeIf { it >= 0 } ?: break
            val front = now.substring(0, at)
            val whole = stream.substring(typed.length)
            val rest = now.substring(at + before.length)
            if (!rest.startsWith(whole)) break
            val late = rest.substring(whole.length)
            val seen = seen(ahead, before)
            val meant = KeywordRule.meant(stream, seen, front, late)
            if (front.isEmpty() && meant == stream + late) continue
            // A letter was lost, and the field's report of it is still on its way.
            if (look < 4 && front.isNotEmpty() && (seen?.length ?: 0) < stream.length + KeywordRule.left(stream, front)) continue
            if (++again > 2 || !meant.startsWith(typed)) break
            stream = meant
            write(clear(now) ?: break)
        }
        return true
    }

    /** The text before the cursor, as far back as asked, and where in the field it starts (-1 when the app does not say). */
    private class Near(val text: String, val offset: Int)

    /** What stands between the words that came before the keyword ([ahead]) and the cursor; null when that place is not found. */
    private fun extra(near: Near, ahead: String): String? {
        val from = when {
            near.offset >= 0 -> ahead.length - near.offset
            near.text.startsWith(ahead) -> ahead.length
            else -> ahead.takeLast(40).let { tail -> near.text.lastIndexOf(tail).takeIf { it >= 0 }?.plus(tail.length) ?: -1 }
        }
        return if (from in 0..near.text.length && near.text.substring(0, from).endsWith(ahead.takeLast(minOf(40, from)))) near.text.substring(from) else null
    }

    /** Any Android: the field is given its text with the snippet in it. */
    private fun asField(typed: String, ahead: String, filled: Placeholders.Filled, node: AccessibilityNodeInfo): Boolean {
        // What the field says of itself can be a moment behind what was typed.
        var text = ""; var at = -1
        for (look in 0..7) {
            node.refresh()
            text = (if (node.isShowingHintText) "" else node.text?.toString()).orEmpty()
            at = if (text.startsWith(ahead + typed)) ahead.length else text.lastIndexOf(typed, node.textSelectionEnd.coerceIn(0, text.length))
            if (at >= 0) break
            Thread.sleep(40)
        }
        if (at < 0) return false
        val end = at + typed.length
        val cursor = node.textSelectionEnd.takeIf { it >= end } ?: end
        val plain = filled.text.filter { it != Placeholders.CLIPBOARD }
        fun select(from: Int, to: Int = from) = node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, Bundle().apply {
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, from); putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, to)
        })
        // A rich editor processes selection asynchronously. An accepted request does not tell us
        // where the next paste will land. Keep the formatting and never replace the whole field
        // if the editor cannot confirm that it still has this keyword selected.
        if (isFormatted(node) && plain == filled.text) {
            val last = reported ?: ready
            if (!text.startsWith(last) || !last.startsWith(ahead + typed) || at != ahead.length) return false
            val caret = last.length
            fun matches() = node.refresh() && !node.isPassword && node.isEditable && node.isFocused &&
                node.text?.toString() == text && field == node
            val requested = SystemClock.uptimeMillis()
            fun selected(): Boolean {
                val seen = selection ?: return node.textSelectionStart == at && node.textSelectionEnd == end
                if (seen.whenSent < requested || seen.from < 0 || seen.to - seen.from != typed.length) return false
                if (seen.node == node) return seen.from == at
                // WebView takes offsets into the entire editable field but reports the
                // selection on a child containing a single run of formatted text.
                // Match that run to one unambiguous place in this exact field.
                val run = seen.node.text?.toString() ?: return false
                val start = at - seen.from
                if (seen.node.windowId != node.windowId || seen.to > run.length || start < 0 ||
                    text.indexOf(run) != start || text.lastIndexOf(run) != start) return false
                var ancestor = seen.node.parent
                repeat(16) {
                    val parent = ancestor ?: return false
                    if (parent == node) return true
                    ancestor = parent.parent
                }
                return false
            }
            selectionChanged.drainPermits()
            selection = null
            if (!matches() || !select(at, end)) return false
            // A WebView can deliver the selection event more than a second after
            // accepting the request. Wake on that event and also check the field
            // itself for editors that report the selection only on their node.
            val until = SystemClock.uptimeMillis() + 2200
            while (true) {
                selectionChanged.tryAcquire(120, TimeUnit.MILLISECONDS)
                if (!matches()) return false
                if (selected()) {
                    val target = at + plain.length + caret - end
                    getSystemService(ClipboardManager::class.java).setPrimaryClip(snippetClip(plain))
                    if (!matches() || !selected()) return false
                    if (!node.performAction(AccessibilityNodeInfo.ACTION_PASTE)) {
                        if (matches()) select(caret)
                        return false
                    }
                    if (target > at + plain.length) select(target)
                    return true
                }
                val event = selection
                // A new cursor position is the person's. Never pull it back.
                if (event != null && event.whenSent >= requested && event.from == event.to && event.from != caret && event.node == node) return false
                if (SystemClock.uptimeMillis() >= until) {
                    if (BuildConfig.DEBUG) Log.d("TYPED", "unconfirmed selection " + node.textSelectionStart + ":" + node.textSelectionEnd + " event " + event?.from + ":" + event?.to)
                    if (event == null && node.textSelectionStart == caret && node.textSelectionEnd == caret) select(caret)
                    return false
                }
            }
        }
        // What was typed behind the keyword goes on where the snippet puts the cursor.
        val first = filled.text.dropLast(filled.cursorBack).filter { it != Placeholders.CLIPBOARD }
        val typedOn = text.substring(end, cursor)
        val set = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text.replaceRange(at, cursor, first + typedOn + plain.substring(first.length))) }
        if (!node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, set)) return false
        select(at + first.length + typedOn.length)
        // As above: a letter typed a moment before is lost, or the keyboard writes its last word once more behind the snippet.
        if (plain == filled.text && filled.cursorBack == 0) {
            val head = text.substring(0, at) + plain
            val rest = text.substring(cursor)
            var stream = typed + text.substring(end, cursor)
            for (look in 0..4) {
                Thread.sleep(80); node.refresh()
                val now = node.text?.toString() ?: break
                val behind = stream.substring(typed.length)
                if (!now.startsWith(head + behind) || !now.endsWith(rest) || now.length < head.length + behind.length + rest.length) continue
                val late = now.substring(head.length + behind.length, now.length - rest.length)
                val meant = KeywordRule.meant(stream, seen(ahead, plain), "", late)
                if (meant == stream + late || !meant.startsWith(typed)) continue
                stream = meant
                val good = head + meant.substring(typed.length)
                set.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, good + rest)
                node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, set); select(good.length)
            }
        }
        // The clipboard's text goes in last place first, so the places before it stay where they are.
        val places = filled.text.indices.filter { filled.text[it] == Placeholders.CLIPBOARD }
        for ((n, i) in places.withIndex().reversed()) { select(at + i - n + if (i - n >= first.length && filled.cursorBack > 0) typedOn.length else 0); node.performAction(AccessibilityNodeInfo.ACTION_PASTE) }
        return true
    }

    /** What a part of a web page is, in the browser's own word for it; null outside a web page. */
    private fun webRole(node: AccessibilityNodeInfo): String? = node.extras?.getCharSequence("AccessibilityNodeInfo.chromeRole")?.toString()?.ifEmpty { null }

    /** An editable part of a web page that is no plain text box, as the body of a web mail is. */
    private fun isFormatted(node: AccessibilityNodeInfo): Boolean {
        val role = webRole(node) ?: return false
        return !role.contains("textField", ignoreCase = true) && !role.contains("search", ignoreCase = true)
    }

    private fun keyboard(): Rect? = runCatching {
        windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }?.let { w -> Rect().also { w.getBoundsInScreen(it) } }
    }.getOrNull()

    private fun keyboardShown() = keyboard() != null

    /** How far from the top of the screen the keyboard starts; null when no keyboard is on the screen. */
    private fun keyboardTop(): Int? = keyboard()?.top?.takeIf { it > 0 }

    /**
     * What the bar stands on: the keyboard, or, where the text being typed would be under it, that text. A message field
     * right above the keyboard is stepped over whole, a long page only from the line with the cursor up.
     */
    private fun barFloor(): Int? {
        val top = keyboardTop() ?: return null
        val node = field ?: return top
        val density = resources.displayMetrics.density
        val bar = (68 * density).toInt()
        fun covered(box: Rect) = !box.isEmpty && box.bottom > top - bar && box.top < top
        val box = Rect().also { node.getBoundsInScreen(it) }
        if (!covered(box)) return top
        val floor = if (box.height() < top / 3) box.top else line(node)?.takeIf { covered(it) }?.top ?: return top
        return floor.takeIf { it > bar + 32 * density } ?: top
    }

    /** Where on the screen the character before the cursor stands, when the app can say. */
    @Suppress("DEPRECATION")
    private fun line(node: AccessibilityNodeInfo): Rect? = runCatching {
        val key = AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_KEY
        node.refreshWithExtraData(key, Bundle().apply {
            putInt(AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_START_INDEX, before.length - 1)
            putInt(AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_LENGTH, 1)
        })
        (node.extras.getParcelableArray(key)?.firstOrNull() as? RectF)?.let { r -> Rect().also { r.round(it) } }
    }.getOrNull()

    companion object {
        /** How much text before the cursor is looked at when a snippet goes in. */
        private const val NEAR = 400
        /** The service, while Android runs it. */
        @Volatile var running: TypeService? = null
            private set
        /** The app shows its place to practise: only there does it use the keywords typed in it. Elsewhere they are being written. */
        @Volatile var practice = false

        fun isOn(context: Context): Boolean {
            val on = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            val me = ComponentName(context, TypeService::class.java)
            return on.split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }
}
