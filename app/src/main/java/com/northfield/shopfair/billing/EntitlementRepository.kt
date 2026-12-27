package com.northfield.shopfair.billing

import android.app.Activity
import com.northfield.shopfair.BuildConfig
import com.northfield.shopfair.data.local.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class AppTier {
    FREE,
    PRO,
}

data class EntitlementState(
    val tier: AppTier = AppTier.FREE,
    val isLiveBillingPro: Boolean = false,
    val isTestProPreview: Boolean = false,
    val hasPendingPurchase: Boolean = false,
    val productPrices: Map<String, String> = emptyMap(),
    val statusMessage: String? = null,
)

class EntitlementRepository(
    private val billingManager: PlayBillingManager,
    private val preferences: UserPreferencesRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) {
    val state: StateFlow<EntitlementState> = combine(
        billingManager.state,
        preferences.preferencesFlow,
    ) { billing, prefs ->
        val debugPreview = if (BuildConfig.DEBUG) prefs.testProPreview else false
        val isPro = billing.hasActivePurchase || debugPreview
        EntitlementState(
            tier = if (isPro) AppTier.PRO else AppTier.FREE,
            isLiveBillingPro = billing.hasActivePurchase,
            isTestProPreview = debugPreview,
            hasPendingPurchase = billing.hasPendingPurchase,
            productPrices = billing.productPrices,
            statusMessage = billing.statusMessage,
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = EntitlementState(),
    )

    fun start() {
        billingManager.startConnection()
    }

    fun onResume() {
        billingManager.refreshPurchasesOnResume()
    }

    fun restorePurchases() {
        billingManager.refreshCatalogAndPurchases()
    }

    fun launchPurchase(activity: Activity, productId: BillingProductId): Boolean {
        return billingManager.launchPurchase(activity, productId)
    }

    suspend fun setTestProPreview(enabled: Boolean) {
        preferences.setTestProPreview(enabled)
    }
}
