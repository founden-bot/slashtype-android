package co.slashtype.android

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import androidx.annotation.RequiresApi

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

    override fun onServiceConnected() {
        running = this
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean { running = null; bar.hide(); return super.onUnbind(intent) }
    override fun onDestroy() { running = null; bar.hide(); worker.quitSafely(); super.onDestroy() }
    override fun onInterrupt() = Unit

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val shelf = library.shelf
        if (!shelf.agreed || paused && event.packageName == packageName) return bar.hide()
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
        val node = event.source ?: return bar.hide()
        if (node.isPassword || !node.isEditable) return bar.hide()
        field = node
        if (busy) return bar.hide()
        val match = KeywordRule.typed(was, now, shelf.keywords)
        val snippet = match?.let { m -> shelf.all.firstOrNull { it.keyword == m.keyword } }
        if (snippet != null) { bar.hide(); insert(snippet, match.keyword, now.substring(0, match.start), node); return }
        offer(now, shelf)
    }

    private fun moved(event: AccessibilityEvent) {
        if (!bar.isShown || busy || event.isPassword) return
        val text = event.text.firstOrNull()?.toString() ?: return
        if (event.fromIndex == event.toIndex && event.fromIndex in 0..text.length) {
            val now = text.substring(0, event.fromIndex)
            if (now != before) { before = now; offer(now, library.shelf) }
        }
    }

    private fun offer(now: String, shelf: Library.Shelf) {
        val offers = if (shelf.bar) KeywordRule.offers(KeywordRule.word(now), shelf.all) else emptyList()
        if (offers.isEmpty()) bar.hide() else bar.show(offers.take(12), keyboardTop())
    }

    /** A snippet tapped in the bar takes the place of the word typed so far. */
    private fun choose(snippet: Snippet) {
        val node = field ?: return
        val word = KeywordRule.word(before)
        insert(snippet, word, before.dropLast(word.length), node)
    }

    private fun insert(snippet: Snippet, typed: String, ahead: String, node: AccessibilityNodeInfo) {
        busy = true
        typing.post {
            val filled = Placeholders.fill(snippet.text, PhoneClock)
            val done = runCatching {
                (Build.VERSION.SDK_INT >= 33 && asKeyboard(typed, ahead, filled, node)) || asField(typed, ahead, filled, node)
            }.getOrDefault(false)
            if (done) library.change { it.copy(typed = it.typed + 1) }
            main.postDelayed({ busy = false }, 60)
        }
    }

    /** Android 13 and later: erase and write like a keyboard, through the connection the field gives input methods. */
    @RequiresApi(33)
    private fun asKeyboard(typed: String, ahead: String, filled: Placeholders.Filled, node: AccessibilityNodeInfo): Boolean {
        val method = inputMethod ?: return false
        if (!method.currentInputStarted || method.currentInputEditorInfo?.packageName != node.packageName?.toString()) return false
        val line = method.currentInputConnection ?: return false
        fun read() = line.getSurroundingText(400, 0, 0)?.let { it.text.toString().substring(0, it.selectionEnd.coerceIn(0, it.text.length)) to it.offset + it.selectionEnd }
        val (text, cursor) = read() ?: return false
        // Where the keyword stands now: letters typed since then stand behind it, and stay there.
        val at = text.lastIndexOf(typed).takeIf { it >= 0 && text.length - it - typed.length <= 60 } ?: return false
        if (at > 0 && !text.substring(0, at).endsWith(ahead.takeLast(at).takeLast(40))) return false
        val behind = text.substring(at + typed.length)
        // The keyboard may still hold the last word as unfinished ("composing"); writing nothing ends that and removes it.
        line.commitText("", 1, null)
        val (_, left) = read() ?: return false
        val removed = cursor - left
        val rest = typed.length + behind.length - removed
        if (rest > 0) line.deleteSurroundingText(rest, 0)
        val kept = if (rest < 0) text.substring(text.length - removed, at) else ""
        val parts = (kept + filled.text + behind).split(Placeholders.CLIPBOARD)
        parts.forEachIndexed { i, part ->
            if (i > 0) line.performContextMenuAction(android.R.id.paste)
            if (part.isNotEmpty()) line.commitText(part, 1, null)
        }
        if (filled.cursorBack > 0 && behind.isEmpty()) {
            read()?.let { (_, end) -> line.setSelection(end - filled.cursorBack, end - filled.cursorBack) }
        }
        return true
    }

    /** Any Android: the field is given its text with the snippet in it. */
    private fun asField(typed: String, ahead: String, filled: Placeholders.Filled, node: AccessibilityNodeInfo): Boolean {
        node.refresh()
        val text = (if (node.isShowingHintText) "" else node.text?.toString()) ?: return false
        val at = if (text.startsWith(ahead + typed)) ahead.length else text.lastIndexOf(typed, node.textSelectionEnd.coerceIn(0, text.length))
        if (at < 0) return false
        val end = at + typed.length
        val cursor = node.textSelectionEnd.takeIf { it >= end } ?: end
        val plain = filled.text.filter { it != Placeholders.CLIPBOARD }
        val set = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text.replaceRange(at, end, plain)) }
        if (!node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, set)) return false
        fun select(i: Int) = node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, Bundle().apply {
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, i); putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, i)
        })
        select(at + plain.length - (if (cursor == end) filled.cursorBack else 0) + (cursor - end))
        // The clipboard's text goes in last place first, so the places before it stay where they are.
        val places = filled.text.indices.filter { filled.text[it] == Placeholders.CLIPBOARD }
        for ((n, i) in places.withIndex().reversed()) { select(at + i - n); node.performAction(AccessibilityNodeInfo.ACTION_PASTE) }
        return true
    }

    private fun keyboard(): Rect? = runCatching {
        windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }?.let { w -> Rect().also { w.getBoundsInScreen(it) } }
    }.getOrNull()

    private fun keyboardShown() = keyboard() != null

    /** How far from the top of the screen the keyboard starts; null when no keyboard is on the screen. */
    private fun keyboardTop(): Int? = keyboard()?.top?.takeIf { it > 0 }

    companion object {
        /** The service, while Android runs it. */
        @Volatile var running: TypeService? = null
            private set
        /** The app's own editor is open: a keyword typed there is being written, not used. */
        @Volatile var paused = false

        fun isOn(context: Context): Boolean {
            val on = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
            val me = ComponentName(context, TypeService::class.java)
            return on.split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }
}
