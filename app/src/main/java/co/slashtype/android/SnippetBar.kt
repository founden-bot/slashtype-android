package co.slashtype.android

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView

/** The row of fitting snippets above the keyboard (or above the text being typed there) while a keyword is being typed. */
@SuppressLint("ViewConstructor")
class SnippetBar(private val service: TypeService, private val onChoose: (Snippet) -> Unit) {
    private val manager = service.getSystemService(WindowManager::class.java)
    private var view: HorizontalScrollView? = null
    private var shown: List<Snippet> = emptyList()
    private var at = Int.MIN_VALUE
    val isShown get() = view != null

    fun owns(e: AccessibilityEvent) = e.packageName == service.packageName && e.className?.contains("HorizontalScrollView") == true

    private fun dp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, service.resources.displayMetrics).toInt()

    /** [top]: what the bar stands on, in pixels from the top of the screen; null puts it at the bottom. */
    fun show(snippets: List<Snippet>, top: Int?) {
        val height = manager.maximumWindowMetricsHeight()
        val y = if (top == null) dp(12f) else (height - top + dp(6f)).coerceAtLeast(0)
        if (view != null && snippets == shown && y == at) return
        val dark = service.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val row = LinearLayout(service).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(6f), dp(5f), dp(6f), dp(5f)) }
        snippets.forEach { row.addView(chip(it, dark)) }
        val box = view ?: HorizontalScrollView(service).apply { isHorizontalScrollBarEnabled = false; elevation = dp(4f).toFloat() }
        box.background = GradientDrawable().apply { setColor(if (dark) 0xFF26262A.toInt() else 0xFFFFFFFF.toInt()); cornerRadius = dp(16f).toFloat(); setStroke(dp(1f), if (dark) 0xFF3A3A40.toInt() else 0xFFE4E4E7.toInt()) }
        box.clipToOutline = true
        box.removeAllViews(); box.addView(row); box.scrollTo(0, 0)
        val place = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.BOTTOM or Gravity.START; x = dp(8f); this.y = y; title = "Slashtype" }
        runCatching { if (view == null) manager.addView(box, place) else manager.updateViewLayout(box, place) }.onSuccess { view = box; shown = snippets; at = y }
    }

    fun hide() {
        view?.let { runCatching { manager.removeViewImmediate(it) } }
        view = null; shown = emptyList(); at = Int.MIN_VALUE
    }

    private fun chip(s: Snippet, dark: Boolean): View = LinearLayout(service).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(44f)
        setPadding(dp(12f), dp(4f), dp(12f), dp(4f))
        background = RippleDrawable(ColorStateList.valueOf(0x33D4361C), null, GradientDrawable().apply { setColor(-1); cornerRadius = dp(12f).toFloat() })
        addView(TextView(service).apply { text = s.keyword; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD); textSize = 14f; setTextColor(if (dark) 0xFFFF8A73.toInt() else 0xFFC22F17.toInt()); isSingleLine = true })
        addView(TextView(service).apply { text = s.title; textSize = 12f; setTextColor(if (dark) 0xFFD4D4D8.toInt() else 0xFF52525B.toInt()); isSingleLine = true; ellipsize = TextUtils.TruncateAt.END; maxWidth = dp(170f) })
        contentDescription = service.getString(R.string.bar_insert, s.title)
        isClickable = true
        setOnClickListener { hide(); onChoose(s) }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }
}

/** The whole screen's height, the navigation bar included: the bar's place is counted from the bottom of it. */
@Suppress("DEPRECATION")
private fun WindowManager.maximumWindowMetricsHeight(): Int =
    if (android.os.Build.VERSION.SDK_INT >= 30) maximumWindowMetrics.bounds.height()
    else android.graphics.Point().also { defaultDisplay.getRealSize(it) }.y
