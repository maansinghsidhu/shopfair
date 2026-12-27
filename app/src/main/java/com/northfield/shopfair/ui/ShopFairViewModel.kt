package com.northfield.shopfair.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.northfield.shopfair.MainActivity
import com.northfield.shopfair.R
import com.northfield.shopfair.billing.AppTier
import com.northfield.shopfair.billing.BillingProductId
import com.northfield.shopfair.billing.EntitlementRepository
import com.northfield.shopfair.billing.EntitlementState
import com.northfield.shopfair.billing.PlayBillingManager
import com.northfield.shopfair.data.EstimateRepository
import com.northfield.shopfair.data.local.ShopFairDatabase
import com.northfield.shopfair.data.local.UserPreferences
import com.northfield.shopfair.data.local.UserPreferencesRepository
import com.northfield.shopfair.data.remote.CloudSyncRepository
import com.northfield.shopfair.data.remote.CloudSyncState
import com.northfield.shopfair.data.remote.EstimateAiScanner
import com.northfield.shopfair.domain.AiEstimateScanPayload
import com.northfield.shopfair.domain.EstimateLineItem
import com.northfield.shopfair.domain.FlatRateCatalog
import com.northfield.shopfair.domain.FlatRateJob
import com.northfield.shopfair.domain.JobCategory
import com.northfield.shopfair.domain.PartType
import com.northfield.shopfair.domain.QuoteAuditSummary
import com.northfield.shopfair.domain.QuoteCsvPdfExporter
import com.northfield.shopfair.domain.QuoteFairnessEngine
import com.northfield.shopfair.domain.RegionalRateProfile
import com.northfield.shopfair.domain.RepairEstimate
import com.northfield.shopfair.domain.ShopComparisonEntry
import com.northfield.shopfair.domain.ShopParameters
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppDestination {
    WORKBENCH,
    COMPARE,
    CATALOG,
    SETTINGS,
}

data class ScannerUiState(
    val isOpen: Boolean = false,
    val isLoading: Boolean = false,
    val rawText: String = "",
    val lastPayload: AiEstimateScanPayload? = null,
    val errorMessage: String? = null,
)

data class ShopFairUiState(
    val isLoaded: Boolean = false,
    val destination: AppDestination = AppDestination.WORKBENCH,
    val estimates: List<RepairEstimate> = emptyList(),
    val activeEstimate: RepairEstimate = EstimateRepository.buildBrakeCheckSample(0L),
    val auditSummary: QuoteAuditSummary = QuoteFairnessEngine.auditQuote(
        EstimateRepository.buildBrakeCheckSample(0L),
    ),
    val comparisonMatrix: List<ShopComparisonEntry> = QuoteFairnessEngine.buildShopComparisonMatrix(
        EstimateRepository.buildBrakeCheckSample(0L),
    ),
    val preferences: UserPreferences = UserPreferences(),
    val entitlement: EntitlementState = EntitlementState(),
    val cloudSync: CloudSyncState = CloudSyncState(),
    val scanner: ScannerUiState = ScannerUiState(),
    val showPaywall: Boolean = false,
    val snackbarMessage: String? = null,
)

class ShopFairViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferencesRepo = UserPreferencesRepository(appContext)
    private val db = ShopFairDatabase.getInstance(appContext)
    private val estimateRepo = EstimateRepository(appContext, db.estimateDao(), preferencesRepo)
    private val billingManager = PlayBillingManager(appContext)
    private val entitlementRepo = EntitlementRepository(billingManager, preferencesRepo, viewModelScope)
    private val aiScanner = EstimateAiScanner(appContext)
    private val cloudSyncRepo = CloudSyncRepository(appContext)

    private val destinationFlow = MutableStateFlow(AppDestination.WORKBENCH)
    private val selectedEstimateIdFlow = MutableStateFlow("")
    private val scannerFlow = MutableStateFlow(ScannerUiState())
    private val showPaywallFlow = MutableStateFlow(false)
    private val snackbarFlow = MutableStateFlow<String?>(null)
    private val seededReadyFlow = MutableStateFlow(false)

    private val localSelectionsFlow = combine(
        destinationFlow,
        selectedEstimateIdFlow,
        scannerFlow,
        showPaywallFlow,
        snackbarFlow,
    ) { dest, selectedId, scanner, paywall, snack ->
        LocalUiSelections(dest, selectedId, scanner, paywall, snack)
    }

    val uiState: StateFlow<ShopFairUiState> = combine(
        estimateRepo.estimatesFlow,
        preferencesRepo.preferencesFlow,
        entitlementRepo.state,
        cloudSyncRepo.state,
        localSelectionsFlow,
    ) { estimates, prefs, entitlement, cloud, local ->
        val fallback = EstimateRepository.buildBrakeCheckSample(0L)
        val effectiveSelectedId = local.selectedEstimateId.ifBlank { prefs.lastSelectedEstimateId }
        val active = estimates.firstOrNull { it.id == effectiveSelectedId }
            ?: estimates.firstOrNull()
            ?: fallback
        val summary = QuoteFairnessEngine.auditQuote(active)
        val matrix = QuoteFairnessEngine.buildShopComparisonMatrix(active)

        ShopFairUiState(
            isLoaded = seededReadyFlow.value || estimates.isNotEmpty(),
            destination = local.destination,
            estimates = estimates,
            activeEstimate = active,
            auditSummary = summary,
            comparisonMatrix = matrix,
            preferences = prefs,
            entitlement = entitlement,
            cloudSync = cloud,
            scanner = local.scanner,
            showPaywall = local.showPaywall,
            snackbarMessage = local.snackbarMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ShopFairUiState(),
    )

    init {
        entitlementRepo.start()
        cloudSyncRepo.refreshAuthState()
        viewModelScope.launch {
            estimateRepo.ensureSeededIfEmpty()
            seededReadyFlow.value = true
            publishDynamicShortcuts(estimateRepo.getAllEstimates())
        }
    }

    fun onResume() {
        entitlementRepo.onResume()
        cloudSyncRepo.refreshAuthState()
    }

    fun navigateTo(destination: AppDestination) {
        destinationFlow.value = destination
    }

    fun selectEstimate(estimateId: String) {
        selectedEstimateIdFlow.value = estimateId
        viewModelScope.launch {
            preferencesRepo.setLastSelectedEstimateId(estimateId)
        }
    }

    fun loadBrakeCheckPreset() {
        viewModelScope.launch {
            val sample = EstimateRepository.buildBrakeCheckSample()
            estimateRepo.saveEstimate(sample)
            selectedEstimateIdFlow.value = sample.id
            preferencesRepo.setLastSelectedEstimateId(sample.id)
            destinationFlow.value = AppDestination.WORKBENCH
        }
    }

    fun createNewBlankEstimate(vehicleLabel: String, shopName: String) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            val newEstimate = RepairEstimate(
                id = "est_${UUID.randomUUID()}",
                title = vehicleLabel.ifBlank { "Custom Repair Quote" },
                vehicleLabel = vehicleLabel.ifBlank { "Customer Vehicle" },
                shopName = shopName.ifBlank { "Local Repair Shop" },
                parameters = ShopParameters(
                    shopHourlyRate = prefs.defaultShopRate,
                    regionalBenchmarkRate = prefs.regionalProfile.benchmarkRate,
                    shopSuppliesPercent = prefs.defaultSuppliesPercent,
                    shopSuppliesCap = prefs.regionalProfile.typicalSuppliesCap,
                    regionProfile = prefs.regionalProfile,
                ),
                lines = emptyList(),
                updatedAtMillis = System.currentTimeMillis(),
            )
            estimateRepo.saveEstimate(newEstimate)
            selectedEstimateIdFlow.value = newEstimate.id
            preferencesRepo.setLastSelectedEstimateId(newEstimate.id)
        }
    }

    fun updateShopHourlyRate(newRate: Double) {
        val current = uiState.value.activeEstimate
        val updated = current.copy(
            parameters = current.parameters.copy(
                shopHourlyRate = newRate.coerceIn(40.0, 450.0),
            ),
        )
        persistActiveEstimate(updated)
    }

    fun updateShopSuppliesPercent(percent: Double) {
        val current = uiState.value.activeEstimate
        val updated = current.copy(
            parameters = current.parameters.copy(
                shopSuppliesPercent = percent.coerceIn(0.0, 35.0),
            ),
        )
        persistActiveEstimate(updated)
    }

    fun updateHazmatFee(fee: Double) {
        val current = uiState.value.activeEstimate
        val updated = current.copy(
            parameters = current.parameters.copy(
                hazmatFee = fee.coerceIn(0.0, 250.0),
            ),
        )
        persistActiveEstimate(updated)
    }

    fun switchAllPartsTier(targetType: PartType) {
        val current = uiState.value.activeEstimate
        val updated = QuoteFairnessEngine.applyPartTypeToEstimate(current, targetType)
        persistActiveEstimate(updated)
    }

    fun addOrUpdateLineItem(
        existingId: String?,
        description: String,
        laborHours: Double,
        partCost: Double,
        partType: PartType,
    ) {
        val current = uiState.value.activeEstimate
        val matched = FlatRateCatalog.matchLineDescription(description)
        val cleanDesc = description.trim().ifBlank { "Custom Repair Operation" }
        val newItem = EstimateLineItem(
            id = existingId ?: UUID.randomUUID().toString(),
            description = cleanDesc,
            category = matched?.category ?: JobCategory.MAINTENANCE,
            laborHoursCharged = laborHours.coerceIn(0.0, 60.0),
            partCostQuoted = partCost.coerceIn(0.0, 25000.0),
            partType = partType,
            flatRateJobId = matched?.id,
        )
        val updatedLines = if (existingId == null) {
            current.lines + newItem
        } else {
            current.lines.map { if (it.id == existingId) newItem else it }
        }
        persistActiveEstimate(current.copy(lines = updatedLines))
    }

    fun deleteLineItem(lineId: String) {
        val current = uiState.value.activeEstimate
        persistActiveEstimate(current.copy(lines = current.lines.filterNot { it.id == lineId }))
    }

    fun addFlatRateJobToActiveEstimate(job: FlatRateJob) {
        val current = uiState.value.activeEstimate
        val midPart = ((job.oemPartTypicalLow + job.oemPartTypicalHigh) / 2.0)
        val midHours = ((job.standardHoursLow + job.standardHoursHigh) / 2.0)
        val newItem = EstimateLineItem(
            id = UUID.randomUUID().toString(),
            description = job.name,
            category = job.category,
            laborHoursCharged = midHours,
            partCostQuoted = midPart,
            partType = PartType.OEM,
            flatRateJobId = job.id,
        )
        persistActiveEstimate(current.copy(lines = current.lines + newItem))
        snackbarFlow.value = "Added ${job.name}"
    }

    fun deleteEstimate(estimateId: String) {
        viewModelScope.launch {
            estimateRepo.deleteEstimate(estimateId)
            if (selectedEstimateIdFlow.value == estimateId) {
                selectedEstimateIdFlow.value = ""
            }
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setUseDynamicColor(enabled) }
    }

    fun setDefaultRegionalProfile(profile: RegionalRateProfile) {
        viewModelScope.launch {
            preferencesRepo.setRegionalProfile(profile)
            val current = uiState.value.activeEstimate
            persistActiveEstimate(
                current.copy(
                    parameters = current.parameters.copy(
                        shopHourlyRate = profile.defaultRate,
                        regionalBenchmarkRate = profile.benchmarkRate,
                        shopSuppliesCap = profile.typicalSuppliesCap,
                        regionProfile = profile,
                    ),
                ),
            )
        }
    }

    fun setTestProPreview(enabled: Boolean) {
        viewModelScope.launch {
            entitlementRepo.setTestProPreview(enabled)
        }
    }

    fun openPaywall() {
        showPaywallFlow.value = true
    }

    fun closePaywall() {
        showPaywallFlow.value = false
    }

    fun purchaseProPlan(activity: Activity?, productId: BillingProductId) {
        if (activity == null) {
            snackbarFlow.value = "Billing requires an active screen."
            return
        }
        val launched = entitlementRepo.launchPurchase(activity, productId)
        if (!launched) {
            snackbarFlow.value = "Google Play Billing unavailable offline."
        }
    }

    fun restorePurchases() {
        entitlementRepo.restorePurchases()
        snackbarFlow.value = "Checked Google Play entitlements."
    }

    fun openScanner(requireProGate: Boolean = true) {
        if (requireProGate && uiState.value.entitlement.tier != AppTier.PRO) {
            showPaywallFlow.value = true
            return
        }
        scannerFlow.update { it.copy(isOpen = true, errorMessage = null) }
    }

    fun closeScanner() {
        scannerFlow.update { it.copy(isOpen = false, isLoading = false, errorMessage = null) }
    }

    fun updateScannerText(text: String) {
        scannerFlow.update { it.copy(rawText = text) }
    }

    fun runTextScan(text: String) {
        viewModelScope.launch {
            scannerFlow.update { it.copy(isLoading = true, errorMessage = null) }
            val payload = aiScanner.scanEstimateText(text)
            scannerFlow.update { it.copy(isLoading = false, lastPayload = payload) }
        }
    }

    fun runSampleScan() {
        viewModelScope.launch {
            scannerFlow.update { it.copy(isLoading = true, errorMessage = null) }
            val payload = aiScanner.offlineSampleFallback("Demo repair counter quote parsed.")
            scannerFlow.update { it.copy(isLoading = false, lastPayload = payload) }
        }
    }

    fun scanSharedOrPickedUri(uri: Uri) {
        viewModelScope.launch {
            scannerFlow.update { it.copy(isOpen = true, isLoading = true, errorMessage = null) }
            val payload = aiScanner.scanEstimateUri(uri)
            scannerFlow.update { it.copy(isLoading = false, lastPayload = payload) }
        }
    }

    fun applyScannedEstimateToWorkbench() {
        val payload = scannerFlow.value.lastPayload ?: return
        val estimate = aiScanner.toRepairEstimate(payload)
        selectedEstimateIdFlow.value = estimate.id
        scannerFlow.update { it.copy(isOpen = false) }
        destinationFlow.value = AppDestination.WORKBENCH
        viewModelScope.launch {
            estimateRepo.saveEstimate(estimate)
            preferencesRepo.setLastSelectedEstimateId(estimate.id)
            publishDynamicShortcuts(estimateRepo.getAllEstimates())
        }
    }

    fun buildChecklistShareIntent(): Intent {
        val state = uiState.value
        val text = QuoteCsvPdfExporter.formatAdvisorChecklistText(state.activeEstimate, state.auditSummary)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "ShopFair Checklist — ${state.activeEstimate.vehicleLabel}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }

    suspend fun exportCsvShareIntent(): Result<Intent> = withContext(Dispatchers.IO) {
        val state = uiState.value
        return@withContext runCatching {
            val csv = QuoteCsvPdfExporter.exportEstimateToCsv(state.activeEstimate, state.auditSummary)
            val dir = File(appContext.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "shopfair-estimate-${System.currentTimeMillis()}.csv")
            file.writeText(csv)
            buildFileShareIntent(file, "text/csv")
        }
    }

    suspend fun exportPdfShareIntent(): Result<Intent> = withContext(Dispatchers.IO) {
        val state = uiState.value
        if (state.entitlement.tier != AppTier.PRO) {
            showPaywallFlow.value = true
            return@withContext Result.failure(IllegalStateException("Pro required for Second-Opinion PDF."))
        }
        return@withContext runCatching {
            val file = QuoteCsvPdfExporter.generateSecondOpinionPdf(
                appContext,
                state.activeEstimate,
                state.auditSummary,
            )
            buildFileShareIntent(file, "application/pdf")
        }
    }

    fun signInWithGoogle(activity: Activity?) {
        if (activity == null) return
        viewModelScope.launch {
            val result = cloudSyncRepo.signInWithGoogle(activity)
            snackbarFlow.value = result.fold(
                onSuccess = { "Signed in as $it" },
                onFailure = { it.localizedMessage ?: "Sign-in unavailable offline" },
            )
        }
    }

    fun signOut() {
        cloudSyncRepo.signOut()
    }

    fun syncQuotesNow() {
        viewModelScope.launch {
            val estimates = estimateRepo.getAllEstimates()
            val result = cloudSyncRepo.syncEstimates(estimates)
            snackbarFlow.value = result.fold(
                onSuccess = { "Synced $it estimates to cloud" },
                onFailure = { it.localizedMessage ?: "Cloud sync unavailable" },
            )
        }
    }

    fun clearSnackbar() {
        snackbarFlow.value = null
    }

    private fun persistActiveEstimate(estimate: RepairEstimate) {
        viewModelScope.launch {
            estimateRepo.saveEstimate(estimate)
            publishDynamicShortcuts(estimateRepo.getAllEstimates())
        }
    }

    private fun publishDynamicShortcuts(estimates: List<RepairEstimate>) {
        runCatching {
            val dynamic = estimates.take(2).mapIndexed { index, est ->
                val intent = Intent(appContext, MainActivity::class.java).apply {
                    action = MainActivity.ACTION_OPEN_ESTIMATE
                    putExtra(MainActivity.EXTRA_ESTIMATE_ID, est.id)
                }
                ShortcutInfoCompat.Builder(appContext, "recent_quote_$index")
                    .setShortLabel(est.vehicleLabel.take(24))
                    .setLongLabel("${est.vehicleLabel} — ${est.shopName}".take(48))
                    .setIcon(IconCompat.createWithResource(appContext, R.drawable.ic_shortcut_gauge))
                    .setIntent(intent)
                    .build()
            }
            ShortcutManagerCompat.setDynamicShortcuts(appContext, dynamic)
        }
    }

    private fun buildFileShareIntent(file: File, mimeType: String): Intent {
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file,
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private data class LocalUiSelections(
        val destination: AppDestination,
        val selectedEstimateId: String,
        val scanner: ScannerUiState,
        val showPaywall: Boolean,
        val snackbarMessage: String?,
    )
}
