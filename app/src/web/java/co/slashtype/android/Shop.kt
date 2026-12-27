package co.slashtype.android

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/**
 * The edition for the app stores that are not Google's. It holds nothing of Google's and sells nothing by itself: the
 * library bought on slashtype.co has no limit, and a phone connected to it has none either (Cloud.read).
 */
class Shop private constructor(private val context: Context) {
    enum class News { BOUGHT, PENDING, FAILED, NOTHING_FOUND }

    val price: String? = null
    var news by mutableStateOf<News?>(null)
    private val scope = MainScope()

    /** Each time the app opens, back from the browser too: what was bought there shows here at once. */
    fun open() { scope.launch { Cloud.of(context).read() } }

    @Suppress("UNUSED_PARAMETER") fun owned(ask: Boolean) = open()

    fun buy(activity: Activity) = (activity as MainActivity).web("${Cloud.SITE}/app/plan?lang=auto")

    companion object {
        /** This edition sells on slashtype.co (the other one, src/play, in the app). */
        const val ON_SITE = true

        /** The store this copy came from, as the site counts it. */
        fun from(context: Context): String {
            val store = runCatching {
                if (Build.VERSION.SDK_INT >= 30) context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
                else @Suppress("DEPRECATION") context.packageManager.getInstallerPackageName(context.packageName)
            }.getOrNull().orEmpty()
            return when {
                "samsung" in store -> "galaxystore"
                "uptodown" in store -> "uptodown"
                "apkpure" in store -> "apkpure"
                "aptoide" in store || store.startsWith("cm.") -> "aptoide"
                "huawei" in store -> "appgallery"
                else -> "androidapk"
            }
        }

        @Volatile private var one: Shop? = null
        fun of(context: Context): Shop = one ?: synchronized(this) { one ?: Shop(context.applicationContext).also { one = it } }
    }
}
