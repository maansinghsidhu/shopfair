package com.northfield.shopfair.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class BillingProductId(
    val id: String,
    val productType: String,
    val fallbackPrice: String,
) {
    MONTHLY("shopfair_pro_monthly", BillingClient.ProductType.SUBS, "$4.99/mo"),
    YEARLY("shopfair_pro_yearly", BillingClient.ProductType.SUBS, "$27.99/yr"),
    LIFETIME("shopfair_pro_lifetime", BillingClient.ProductType.INAPP, "$49.99"),
}

data class BillingCatalogUiState(
    val isReady: Boolean = false,
    val hasActiveSubs: Boolean = false,
    val hasActiveInApp: Boolean = false,
    val hasPendingPurchase: Boolean = false,
    val productPrices: Map<String, String> = mapOf(
        BillingProductId.MONTHLY.id to BillingProductId.MONTHLY.fallbackPrice,
        BillingProductId.YEARLY.id to BillingProductId.YEARLY.fallbackPrice,
        BillingProductId.LIFETIME.id to BillingProductId.LIFETIME.fallbackPrice,
    ),
    val statusMessage: String? = null,
) {
    val hasActivePurchase: Boolean get() = hasActiveSubs || hasActiveInApp
}

class PlayBillingManager(context: Context) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val mutableState = MutableStateFlow(BillingCatalogUiState())
    val state: StateFlow<BillingCatalogUiState> = mutableState.asStateFlow()

    private val productDetailsCache = mutableMapOf<String, ProductDetails>()

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            refreshCatalogAndPurchases()
            return
        }
        runCatching {
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            mutableState.update { it.copy(isReady = true, statusMessage = null) }
                            refreshCatalogAndPurchases()
                        } else {
                            mutableState.update {
                                it.copy(
                                    isReady = false,
                                    statusMessage = billingResult.debugMessage.ifBlank { null },
                                )
                            }
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        mutableState.update { it.copy(isReady = false) }
                    }
                },
            )
        }
    }

    fun refreshPurchasesOnResume() {
        if (billingClient.isReady) {
            queryActivePurchases()
        } else {
            startConnection()
        }
    }

    fun refreshCatalogAndPurchases() {
        if (!billingClient.isReady) {
            startConnection()
            return
        }
        queryProducts(BillingClient.ProductType.SUBS)
        queryProducts(BillingClient.ProductType.INAPP)
        queryActivePurchases()
    }

    fun launchPurchase(activity: Activity, productId: BillingProductId): Boolean {
        val details = productDetailsCache[productId.id] ?: run {
            startConnection()
            return false
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (productId.productType == BillingClient.ProductType.SUBS) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken ?: return false
            productParamsBuilder.setOfferToken(offerToken)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val list = purchases.orEmpty()
                handlePurchasesList(list, productType = null)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                mutableState.update { it.copy(statusMessage = null) }
            }
            else -> {
                mutableState.update { it.copy(statusMessage = billingResult.debugMessage) }
            }
        }
    }

    private fun queryProducts(productType: String) {
        val requested = BillingProductId.entries
            .filter { it.productType == productType }
            .map {
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(it.id)
                    .setProductType(productType)
                    .build()
            }
        if (requested.isEmpty()) return

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(requested)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val updatedPrices = mutableState.value.productPrices.toMutableMap()
                for (details in queryProductDetailsResult.productDetailsList) {
                    productDetailsCache[details.productId] = details
                    val formatted = if (details.productType == BillingClient.ProductType.SUBS) {
                        details.subscriptionOfferDetails
                            ?.firstOrNull()
                            ?.pricingPhases
                            ?.pricingPhaseList
                            ?.firstOrNull()
                            ?.formattedPrice
                    } else {
                        details.oneTimePurchaseOfferDetails?.formattedPrice
                    }
                    if (!formatted.isNullOrBlank()) {
                        updatedPrices[details.productId] = formatted
                    }
                }
                mutableState.update { it.copy(productPrices = updatedPrices) }
            }
        }
    }

    private fun queryActivePurchases() {
        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build(),
        ) { result, list ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchasesList(list, BillingClient.ProductType.SUBS)
            }
        }

        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
        ) { result, list ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchasesList(list, BillingClient.ProductType.INAPP)
            }
        }
    }

    private fun handlePurchasesList(purchases: List<Purchase>, productType: String?) {
        var subsEntitled = false
        var inAppEntitled = false
        var pendingSeen = false

        for (purchase in purchases) {
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    acknowledgeIfNeeded(purchase)
                    val products = purchase.products
                    if (products.contains(BillingProductId.LIFETIME.id)) {
                        inAppEntitled = true
                    }
                    if (products.contains(BillingProductId.MONTHLY.id) ||
                        products.contains(BillingProductId.YEARLY.id)
                    ) {
                        subsEntitled = true
                    }
                }
                Purchase.PurchaseState.PENDING -> {
                    pendingSeen = true
                }
            }
        }

        mutableState.update { current ->
            current.copy(
                hasActiveSubs = when (productType) {
                    BillingClient.ProductType.SUBS -> subsEntitled
                    null -> current.hasActiveSubs || subsEntitled
                    else -> current.hasActiveSubs
                },
                hasActiveInApp = when (productType) {
                    BillingClient.ProductType.INAPP -> inAppEntitled
                    null -> current.hasActiveInApp || inAppEntitled
                    else -> current.hasActiveInApp
                },
                hasPendingPurchase = pendingSeen,
            )
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params) { /* Acknowledged asynchronously */ }
    }
}
