package co.slashtype.android

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams

/** The one thing the app sells: no limit on snippets, paid once, through Google Play. */
class Shop private constructor(context: Context) {
    enum class News { BOUGHT, PENDING, FAILED, NOTHING_FOUND }

    private val library = Library.of(context)
    private var product: ProductDetails? = null
    /** The price as Google Play writes it for this person; null while Play has not answered. */
    var price by mutableStateOf<String?>(null)
        private set
    var news by mutableStateOf<News?>(null)

    private val client = BillingClient.newBuilder(context)
        .setListener { result, purchases ->
            when (result.responseCode) {
                BillingResponseCode.OK -> purchases.orEmpty().forEach { take(it, said = true) }
                BillingResponseCode.ITEM_ALREADY_OWNED -> owned(ask = true)
                BillingResponseCode.USER_CANCELED -> Unit
                else -> news = News.FAILED
            }
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /** Reads the price and what this Google account owns. Safe to call each time the app opens. */
    fun open() {
        if (client.isReady) { ask(); return }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) { if (result.responseCode == BillingResponseCode.OK) ask() }
            override fun onBillingServiceDisconnected() = Unit
        })
    }

    private fun ask() {
        owned(ask = false)
        if (product != null) return
        val one = QueryProductDetailsParams.Product.newBuilder().setProductId(UNLIMITED).setProductType(ProductType.INAPP).build()
        client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(listOf(one)).build()) { _, found ->
            product = found.productDetailsList.firstOrNull()
            price = product?.oneTimePurchaseOfferDetails?.formattedPrice
        }
    }

    /** @param ask the person asked for it ("Restore purchase"), so an empty answer is said. */
    fun owned(ask: Boolean) {
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()) { result, purchases ->
            if (result.responseCode != BillingResponseCode.OK) { if (ask) news = News.FAILED; return@queryPurchasesAsync }
            val mine = purchases.filter { UNLIMITED in it.products }
            if (mine.none { it.purchaseState == Purchase.PurchaseState.PURCHASED }) {
                // Refunded, or never bought. Every snippet stays; only adding past the free number stops.
                library.change { it.copy(unlimited = false) }
                if (ask) news = if (mine.isEmpty()) News.NOTHING_FOUND else News.PENDING
            } else mine.forEach { take(it, said = ask) }
        }
    }

    private fun take(p: Purchase, said: Boolean) {
        if (UNLIMITED !in p.products) return
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED) { if (said) news = News.PENDING; return }
        library.change { it.copy(unlimited = true) }
        if (said) news = News.BOUGHT
        // Google returns the money of a purchase nobody confirmed within three days.
        if (!p.isAcknowledged) client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) { }
    }

    fun buy(activity: Activity) {
        val it = product ?: run { news = News.FAILED; open(); return }
        val line = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(it).build()
        client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(line)).build())
    }

    companion object {
        const val UNLIMITED = "unlimited_snippets"
        /** This edition sells in the app (the other one, src/web, on slashtype.co). */
        const val ON_SITE = false
        /** The store this copy came from, as the site counts it. */
        @Suppress("UNUSED_PARAMETER") fun from(context: Context) = "android"
        @Volatile private var one: Shop? = null
        fun of(context: Context): Shop = one ?: synchronized(this) { one ?: Shop(context.applicationContext).also { one = it } }
    }
}
