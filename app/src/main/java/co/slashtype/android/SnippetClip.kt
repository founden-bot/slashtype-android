package co.slashtype.android

import android.content.ClipData
import android.content.ClipDescription
import android.os.PersistableBundle

/** A snippet can contain private text. Keep it out of Android's copy preview. */
internal fun snippetClip(text: String): ClipData = ClipData.newPlainText("Slashtype", text).apply {
    description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
}
