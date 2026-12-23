package co.slashtype.android

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    /** Android's own switch for the typing service, read each time the person comes back to the app. */
    var typingOn by mutableStateOf(false)
        private set
    /** Text another app shared to Slashtype, to be saved as a snippet. */
    var shared by mutableStateOf<String?>(null)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge()
        if (state == null) take(intent)
        setContent { SlashtypeTheme { App(this) } }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); take(intent) }
    override fun onResume() { super.onResume(); typingOn = TypeService.isOn(this); Shop.of(this).open() }

    private fun take(i: Intent) { if (i.action == Intent.ACTION_SEND) shared = i.getStringExtra(Intent.EXTRA_TEXT) }

    /** Android's list of accessibility services, with Slashtype's line marked where the phone supports it. */
    fun openAccessibilitySettings() {
        val me = ComponentName(this, TypeService::class.java).flattenToString()
        val mark = Bundle().apply { putString(":settings:fragment_args_key", me) }
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).putExtra(":settings:fragment_args_key", me).putExtra(":settings:show_fragment_args", mark))
    }

    fun web(address: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address))) } catch (_: ActivityNotFoundException) { }
    }

    /** Google Play's own small card, once, after the app has shown its use. */
    fun askToRate() {
        val library = Library.of(this)
        if (library.shelf.askedToRate || library.shelf.typed < 8) return
        library.change { it.copy(askedToRate = true) }
        val desk = com.google.android.play.core.review.ReviewManagerFactory.create(this)
        desk.requestReviewFlow().addOnSuccessListener { desk.launchReviewFlow(this, it) }
    }
}
