package com.pdf.alldocument.office.pdfreaderapp.core.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.*
import com.pdf.alldocument.office.pdfreaderapp.core.analytics.AnalyticsManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BillingManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val analyticsManager: AnalyticsManager
) : PurchasesUpdatedListener {

    private val _purchaseState = MutableStateFlow<PurchaseState>(PurchaseState.Free)
    val purchaseState: StateFlow<PurchaseState> = _purchaseState.asStateFlow()

    private val _productDetailsList = MutableStateFlow<List<ProductDetails>>(emptyList())
    val productDetailsList: StateFlow<List<ProductDetails>> = _productDetailsList.asStateFlow()

    private val billingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    companion object {
        // Update these IDs if you create new Subscription Product IDs in Google Play Console
        const val PRODUCT_WEEKLY = "pro_weekly"
        const val PRODUCT_MONTHLY = "pro_monthly"
        const val PRODUCT_YEARLY = "pro_yearly"
    }

    fun setFakePremium(isPremium: Boolean = true) {
        _purchaseState.value = if (isPremium) PurchaseState.Subscribed else PurchaseState.Free
        analyticsManager.setUserPremiumStatus(isPremium)
    }

    init {
        startConnection()
    }

    fun startConnection() {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryPurchases()
                    queryProducts()
                }
            }

            override fun onBillingServiceDisconnected() {
                // Retry connection logic
            }
        })
    }

    fun ensureProductsLoaded() {
        if (_productDetailsList.value.isNotEmpty()) return
        if (billingClient.isReady) {
            queryProducts()
        } else {
            startConnection()
        }
    }

    private fun queryProducts() {
        val subProducts = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_WEEKLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_MONTHLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build(),
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT_YEARLY)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        )

        val subParams = QueryProductDetailsParams.newBuilder()
            .setProductList(subProducts)
            .build()

        billingClient.queryProductDetailsAsync(subParams) { subResult, subDetailsResult ->
            if (subResult.responseCode == BillingClient.BillingResponseCode.OK) {
                _productDetailsList.value = subDetailsResult.productDetailsList
            } else {
                android.util.Log.e("BillingManager", "Error querying subscriptions: ${subResult.debugMessage} code: ${subResult.responseCode}")
                _productDetailsList.value = emptyList()
            }
        }
    }

    fun queryPurchases() {
        if (!billingClient.isReady) return
        executeRestoreQuery(null)
    }

    fun restorePurchases(onResult: (isSuccess: Boolean, message: String) -> Unit) {
        if (!billingClient.isReady) {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        queryProducts()
                        executeRestoreQuery(onResult)
                    } else {
                        onResult(false, "Failed to connect to Google Play store.")
                    }
                }

                override fun onBillingServiceDisconnected() {
                    onResult(false, "Google Play service disconnected. Please try again.")
                }
            })
            return
        }

        executeRestoreQuery(onResult)
    }

    private fun executeRestoreQuery(onResult: ((isSuccess: Boolean, message: String) -> Unit)?) {
        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        ) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val hasActiveSub = purchases.any { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                if (hasActiveSub) {
                    _purchaseState.value = PurchaseState.Subscribed
                    analyticsManager.setUserPremiumStatus(true)
                    onResult?.invoke(true, "Subscription restored successfully! All features unlocked.")
                    return@queryPurchasesAsync
                }
            }

            _purchaseState.value = PurchaseState.Free
            analyticsManager.setUserPremiumStatus(false)
            onResult?.invoke(false, "No active subscriptions found to restore.")
        }
    }

    fun launchPurchaseFlow(
        activity: Activity,
        productDetails: ProductDetails,
        offerToken: String? = null
    ) {
        val selectedOffer = if (offerToken != null) {
            productDetails.subscriptionOfferDetails?.firstOrNull { it.offerToken == offerToken }
        } else {
            productDetails.subscriptionOfferDetails?.firstOrNull { it.offerId != null }
                ?: productDetails.subscriptionOfferDetails?.firstOrNull()
        } ?: return

        val pricingPhase = selectedOffer.pricingPhases.pricingPhaseList.firstOrNull()
        val priceMicros = pricingPhase?.priceAmountMicros ?: 0L
        val currencyCode = pricingPhase?.priceCurrencyCode ?: "USD"
        analyticsManager.logBeginCheckout(
            productId = productDetails.productId,
            priceMicros = priceMicros,
            currencyCode = currencyCode
        )

        val resolvedOfferToken = selectedOffer.offerToken
        val productDetailsParamsList = listOf(
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(productDetails)
                .setOfferToken(resolvedOfferToken)
                .build()
        )

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()

        billingClient.launchBillingFlow(activity, billingFlowParams)
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                handlePurchase(purchase)
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            val productId = purchase.products.firstOrNull() ?: "unknown"
            analyticsManager.logSubscriptionSuccess(productId = productId, orderId = purchase.orderId)

            if (!purchase.isAcknowledged) {
                val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(acknowledgePurchaseParams) {
                    queryPurchases()
                }
            } else {
                queryPurchases()
            }
        }
    }
}
