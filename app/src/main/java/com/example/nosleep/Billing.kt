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

/** Состояние покупки для экрана Pro. */
data class BillingUi(
    val ready: Boolean = false,
    val price: String? = null,
)

/**
 * Разовая покупка Pro через Google Play Billing.
 * Товар "pro_unlock" создаётся в Play Console (Монетизация → Товары → Разовые товары).
 * Pro включается локально; при каждом запуске покупка проверяется заново (восстановление).
 */
class BillingManager(private val context: Context, private val store: Store) {

    companion object {
        const val PRODUCT_ID = "pro_unlock"
    }

    private val _ui = MutableStateFlow(BillingUi())
    val ui: StateFlow<BillingUi> = _ui

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var details: ProductDetails? = null

    /** В сборках из Android Studio (debug) разрешена имитация покупки, чтобы можно было проверять Pro. */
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

    /** Если Pro уже куплен (переустановка, новый телефон), включаем его заново. */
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
        // Покупку нужно подтвердить в течение 3 дней, иначе Google вернёт деньги.
        if (!purchase.isAcknowledged) {
            scope.launch {
                client.acknowledgePurchase(
                    AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
                )
            }
        }
    }
}
