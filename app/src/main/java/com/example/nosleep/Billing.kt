package com.example.nosleep

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Purchase state for the Pro screen. */
data class BillingUi(
    val ready: Boolean = false,
    val price: String? = null,
)

/**
 * One-time Pro purchase via Google Play Billing.
 * The "pro_unlock" product is created in Play Console (Monetize → Products → One-time products).
 * Pro is enabled locally; the purchase is re-checked on every launch (restore).
 */
class BillingManager(private val context: Context, private val store: Store) {

    companion object {
        const val PRODUCT_ID = "pro_unlock"
    }

    private val _ui = MutableStateFlow(BillingUi())
    val ui: StateFlow<BillingUi> = _ui

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var details: ProductDetails? = null

    /** Debug builds from Android Studio may simulate a purchase so Pro can be tested. */
    val isDebuggable: Boolean =
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases?.forEach { handle(it) }
            }
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    fun connect() {
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    scope.launch {
                        loadProduct()
                        restore()
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                _ui.value = _ui.value.copy(ready = false)
            }
        })
    }

    fun release() {
        scope.cancel()
        client.endConnection()
    }

    private suspend fun loadProduct() {
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PRODUCT_ID)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val params = QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()
        val result = client.queryProductDetails(params)
        details = result.productDetailsList?.firstOrNull()
        _ui.value = BillingUi(
            ready = details != null,
            price = details?.oneTimePurchaseOfferDetails?.formattedPrice,
        )
    }

    /** If Pro is already purchased (reinstall, new phone), enable it again. */
    private suspend fun restore() {
        val result = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        )
        if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            result.purchasesList.forEach { handle(it) }
        }
    }

    fun buy(activity: Activity) {
        val d = details ?: return
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).build())
            )
            .build()
        client.launchBillingFlow(activity, params)
    }

    private fun handle(purchase: Purchase) {
        if (!purchase.products.contains(PRODUCT_ID)) return
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        store.updatePro(true)
        // The purchase must be acknowledged within 3 days, otherwise Google refunds it.
        if (!purchase.isAcknowledged) {
            scope.launch {
                client.acknowledgePurchase(
                    AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
                )
            }
        }
    }
}
