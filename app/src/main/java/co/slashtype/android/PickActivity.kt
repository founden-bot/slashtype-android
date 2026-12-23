package co.slashtype.android

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.quicksettings.TileService
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/**
 * The person's snippets over whatever app is in front, without the typing service: from "Slashtype" in the menu of a
 * selected word (the snippet takes the word's place), or from the tile in Quick Settings (the snippet is copied).
 */
class PickActivity : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge()
        val selected = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
        val replaces = selected != null && !intent.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, false)
        val library = Library.of(this)
        val query = selected?.trim()?.takeIf { q -> q.length <= 40 && library.shelf.all.any { it.matches(q) } }.orEmpty()
        setContent { SlashtypeTheme { PickSheet(library.shelf.all, query, replaces, onPick = { pick(it, replaces) }, onClose = ::finish) } }
    }

    private fun pick(s: Snippet, replaces: Boolean) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        val copied = runCatching { clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString() }.getOrNull().orEmpty()
        val text = Placeholders.fill(s.text, PhoneClock, clipboard = copied).text
        if (replaces) setResult(RESULT_OK, Intent().putExtra(Intent.EXTRA_PROCESS_TEXT, text))
        else {
            clipboard.setPrimaryClip(ClipData.newPlainText(s.title, text))
            // From Android 13 the system shows what was copied itself.
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}

class SnippetTile : TileService() {
    @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")
    override fun onClick() {
        val open = Intent(this, PickActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(android.app.PendingIntent.getActivity(this, 0, open, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT))
        else startActivityAndCollapse(open)
    }
}
