package co.slashtype.android

import android.annotation.SuppressLint
import android.app.LocaleManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowInsetsControllerCompat

/**
 * A keyboard whose keys are the person's snippets: one tap types the text. It needs no Accessibility permission, has no
 * letters, and its first key brings the person's own keyboard back. It reads nothing of what stands in a field, and the
 * clipboard only for a snippet that asks for it ({clipboard}).
 */
class SnippetKeyboard : InputMethodService() {
    private val library by lazy { Library.of(this) }
    private var folder = ""
    private var root: LinearLayout? = null

    /** Android gives a service the phone's language, also where the person chose another one for this app. */
    private var said: Context = this
    private fun inTheAppsLanguage(): Context {
        val own = (if (Build.VERSION.SDK_INT >= 33) getSystemService(LocaleManager::class.java).applicationLocales else null)?.takeIf { !it.isEmpty } ?: return this
        return createConfigurationContext(Configuration(resources.configuration).apply { setLocales(own) })
    }

    private fun dp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()
    private val dark get() = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    private val ink get() = if (dark) 0xFFF4F4F5.toInt() else 0xFF18181B.toInt()
    private val soft get() = if (dark) 0xFFB4B4BC.toInt() else 0xFF52525B.toInt()
    private val accent get() = if (dark) 0xFFFF8A73.toInt() else 0xFFC22F17.toInt()

    override fun onEvaluateFullscreenMode() = false

    /** Where the cursor stands, as a number: all this keyboard knows of a field. -1 where the app does not say. */
    private var cursor = -1
    private var web = false
    override fun onStartInput(info: EditorInfo?, restarting: Boolean) {
        super.onStartInput(info, restarting)
        cursor = info?.let { minOf(it.initialSelStart, it.initialSelEnd) } ?: -1
        web = info != null && info.inputType and InputType.TYPE_MASK_VARIATION in listOf(InputType.TYPE_TEXT_VARIATION_WEB_EDIT_TEXT, InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS)
    }
    override fun onUpdateSelection(oldStart: Int, oldEnd: Int, start: Int, end: Int, from: Int, to: Int) {
        super.onUpdateSelection(oldStart, oldEnd, start, end, from, to); cursor = minOf(start, end)
    }

    override fun onCreateInputView(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        // The system's own bar lies over a keyboard's foot from Android 15.
        setOnApplyWindowInsetsListener { v, i ->
            @Suppress("DEPRECATION")
            val foot = if (Build.VERSION.SDK_INT >= 30) i.getInsets(WindowInsets.Type.systemBars()).bottom else i.systemWindowInsetBottom
            v.setPadding(0, 0, 0, foot); i
        }
        root = this
        draw()
    }

    /** The library may have changed, and so may light and dark, since the keyboard was last open. */
    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) { super.onStartInputView(info, restarting); if (!restarting) draw() }

    private fun draw() {
        val board = root ?: return
        said = inTheAppsLanguage()
        board.layoutDirection = said.resources.configuration.layoutDirection
        val shelf = library.shelf
        if (folder !in shelf.folders) folder = ""
        val texts = shelf.all.filter { folder.isEmpty() || it.folder.trim() == folder }
        val wide = resources.configuration.screenWidthDp >= 600
        board.removeAllViews()
        val ground = if (dark) 0xFF1B1B1E.toInt() else 0xFFEDEDF0.toInt()
        board.setBackgroundColor(ground)
        // Android's own two signs below the keyboard: dark on a light ground, light on a dark one.
        window?.window?.let { w ->
            @Suppress("DEPRECATION")
            w.navigationBarColor = ground
            WindowInsetsControllerCompat(w, w.decorView).isAppearanceLightNavigationBars = !dark
        }
        board.addView(top(shelf.folders), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46f)))
        val space = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(if (resources.configuration.screenHeightDp < 480) 112f else 214f))
        board.addView(if (texts.isEmpty()) label(said.getString(R.string.none_yet), 15f, soft).apply { gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_CENTER; setOnClickListener { openApp() } } else GridView(this).apply {
            id = R.id.snippet_keys
            numColumns = if (wide) 3 else 2
            horizontalSpacing = dp(6f); verticalSpacing = dp(6f)
            setPadding(dp(6f), dp(2f), dp(6f), dp(6f)); clipToPadding = false
            selector = android.graphics.drawable.ColorDrawable(0)
            adapter = Keys(texts)
        }, space)
        board.addView(bottom(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54f)))
    }

    private inner class Keys(private val texts: List<Snippet>) : BaseAdapter() {
        override fun getCount() = texts.size
        override fun getItem(i: Int) = texts[i]
        override fun getItemId(i: Int) = i.toLong()
        override fun getView(i: Int, old: View?, parent: ViewGroup): View {
            val key = old as? LinearLayout ?: LinearLayout(this@SnippetKeyboard).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(58f); setPadding(dp(12f), dp(6f), dp(12f), dp(6f))
                background = face(if (dark) 0xFF2E2E33.toInt() else 0xFFFFFFFF.toInt())
                addView(label("", 15f, ink).apply { typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) })
                addView(label("", 12.5f, soft))
                layoutParams = android.widget.AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58f))
            }
            val s = texts[i]
            (key.getChildAt(0) as TextView).text = s.title
            (key.getChildAt(1) as TextView).text = shown(s)
            key.contentDescription = said.getString(R.string.bar_insert, s.title)
            key.setOnClickListener { press(it); type(s) }
            return key
        }
    }

    private fun top(folders: List<String>) = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL; setPadding(dp(8f), 0, dp(4f), 0)
        val row = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        if (folders.isEmpty()) row.addView(label(said.getString(R.string.tile_label), 14f, soft).apply { setPadding(dp(8f), 0, dp(8f), 0) })
        else (listOf("") + folders).forEach { f ->
            row.addView(label(f.ifEmpty { said.getString(R.string.folder_all) }, 14f, if (f == folder) (if (dark) 0xFF1B1B1E.toInt() else -1) else ink).apply {
                gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_CENTER; maxWidth = dp(180f); minWidth = dp(44f); setPadding(dp(14f), 0, dp(14f), 0)
                background = face(if (f == folder) accent else 0, 18f); isSelected = f == folder
                setOnClickListener { press(it); folder = f; draw() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36f)).apply { marginEnd = dp(4f) })
        }
        addView(HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; addView(row) }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(icon(R.drawable.ic_plus, R.string.new_snippet, 0) { openApp(true) }, LinearLayout.LayoutParams(dp(46f), dp(42f)))
    }

    private fun bottom() = LinearLayout(this).apply {
        gravity = Gravity.CENTER; setPadding(dp(3f), 0, dp(3f), dp(6f))
        val quiet = if (dark) 0xFF3A3A40.toInt() else 0xFFD9D9DE.toInt()
        fun put(v: View, share: Float) = addView(v, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, share).apply { marginStart = dp(3f); marginEnd = dp(3f) })
        put(icon(R.drawable.ic_keyboard, R.string.key_own, quiet) { ownKeyboard() }.apply { id = R.id.key_own }, 1.3f)
        put(label(said.getString(R.string.key_space), 14f, soft).apply {
            gravity = Gravity.CENTER; textAlignment = View.TEXT_ALIGNMENT_CENTER; background = face(if (dark) 0xFF2E2E33.toInt() else 0xFFFFFFFF.toInt())
            setOnClickListener { press(it); currentInputConnection?.commitText(" ", 1) }
        }, 3.4f)
        put(icon(R.drawable.ic_erase, R.string.key_erase, quiet) { }.apply { id = R.id.key_erase; holds { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) } }, 1.3f)
        put(icon(R.drawable.ic_enter, R.string.key_return, quiet) { if (!sendDefaultEditorAction(true)) currentInputConnection?.commitText("\n", 1) }.apply { id = R.id.key_return }, 1.3f)
    }

    /** A key that goes on while it is held. A click that comes without a touch (TalkBack) counts as one press. */
    @SuppressLint("ClickableViewAccessibility")
    private fun View.holds(act: () -> Unit) {
        var again: Runnable? = null
        setOnClickListener { act() }
        setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true; press(v); act()
                    again = object : Runnable { override fun run() { act(); v.postDelayed(this, 55) } }.also { v.postDelayed(it, 420) }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { v.isPressed = false; again?.let(v::removeCallbacks); again = null }
            }
            true
        }
    }

    /** Its text on one line, the way it will be written: with the date in it, and nothing where the cursor will stand. */
    private fun shown(s: Snippet) = Placeholders.fill(s.text.replace(CURSOR, ""), PhoneClock, clipboard = "\u2026").text.replace(BLANKS, " ").trim()

    private fun type(s: Snippet) {
        val field = currentInputConnection ?: return
        val copied = if ("{clipboard}" !in s.text) "" else runCatching { getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.coerceToText(this)?.toString() }.getOrNull().orEmpty()
        val filled = Placeholders.fill(s.text, PhoneClock, clipboard = copied)
        val at = filled.text.length - filled.cursorBack
        field.beginBatchEdit()
        field.commitText(filled.text.substring(0, at), 1)
        // Position 0 is the start of what is put in: the cursor stays where {cursor} stood. A field of Android 11's own puts
        // it at the end all the same, so it is told the place; a web page counts its line breaks in its own way.
        if (filled.cursorBack > 0) {
            val stood = cursor
            field.commitText(filled.text.substring(at), 0)
            if (stood >= 0 && !web) field.setSelection(stood + at, stood + at)
        }
        field.endBatchEdit()
        library.change { it.copy(typed = it.typed + 1) }
    }

    private fun ownKeyboard() {
        val desk = getSystemService(InputMethodManager::class.java)
        @Suppress("DEPRECATION")
        val back = if (Build.VERSION.SDK_INT >= 28) switchToPreviousInputMethod() else desk.switchToLastInputMethod(window?.window?.attributes?.token)
        if (!back) desk.showInputMethodPicker()
    }

    private fun openApp(new: Boolean = false) {
        requestHideSelf(0)
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(MainActivity.NEW, new))
    }

    private fun press(v: View) { v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP) }

    private fun face(color: Int, round: Float = 10f) = RippleDrawable(
        ColorStateList.valueOf(0x33D4361C), GradientDrawable().apply { setColor(color); cornerRadius = dp(round).toFloat() },
        GradientDrawable().apply { setColor(-1); cornerRadius = dp(round).toFloat() },
    )

    private fun label(words: String, size: Float, color: Int) = TextView(this).apply { text = words; textSize = size; setTextColor(color); isSingleLine = true; ellipsize = TextUtils.TruncateAt.END; textAlignment = View.TEXT_ALIGNMENT_VIEW_START }

    private fun icon(picture: Int, words: Int, color: Int, act: () -> Unit) = ImageView(this).apply {
        setImageResource(picture); imageTintList = ColorStateList.valueOf(ink); scaleType = ImageView.ScaleType.CENTER
        background = face(color); contentDescription = said.getString(words); setOnClickListener { press(it); act() }
    }
}

private val CURSOR = Regex(" ?\\{cursor\\}")
private val BLANKS = Regex("\\s+")
