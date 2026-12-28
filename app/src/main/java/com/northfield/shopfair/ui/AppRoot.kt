package com.northfield.shopfair.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.shopfair.R
import com.northfield.shopfair.billing.AppTier
import com.northfield.shopfair.ui.components.PaywallSheet
import com.northfield.shopfair.ui.components.ScannerSheet
import com.northfield.shopfair.ui.screens.CatalogScreen
import com.northfield.shopfair.ui.screens.CompareScreen
import com.northfield.shopfair.ui.screens.SettingsScreen
import com.northfield.shopfair.ui.screens.WorkbenchScreen
import com.northfield.shopfair.ui.theme.ShopFairTheme
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ShopFairAppRoot(viewModel: ShopFairViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val exportErrorMsg = stringResource(R.string.export_error_msg)
    val cameraDeniedMsg = stringResource(R.string.scanner_camera_denied)
    var pendingCameraUriString by rememberSaveable { mutableStateOf<String?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.scanSharedOrPickedUri(uri)
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUriString?.let(Uri::parse)
        if (success && uri != null) viewModel.scanSharedOrPickedUri(uri)
    }
    fun launchCameraCapture() {
        val scanDir = File(context.cacheDir, "scans").apply { mkdirs() }
        val photoFile = File(scanDir, "quote-${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile,
        )
        pendingCameraUriString = uri.toString()
        cameraLauncher.launch(uri)
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            scope.launch { snackbarHostState.showSnackbar(cameraDeniedMsg) }
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    ShopFairTheme(useDynamicColor = uiState.preferences.useDynamicColor) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true },
        ) {
            val useRail = maxWidth >= 600.dp
            Scaffold(
                topBar = {
                    ShopFairTopBar(
                        vehicleLabel = uiState.activeEstimate.vehicleLabel,
                        isPro = uiState.entitlement.tier == AppTier.PRO,
                        onBadgeClick = viewModel::openPaywall,
                        onScanClick = { viewModel.openScanner(requireProGate = true) },
                    )
                },
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        ShopFairBottomBar(
                            current = uiState.destination,
                            onSelect = viewModel::navigateTo,
                        )
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        ShopFairNavRail(
                            current = uiState.destination,
                            onSelect = viewModel::navigateTo,
                        )
                    }
                    ShopFairScreenHost(
                        uiState = uiState,
                        viewModel = viewModel,
                        context = context,
                        activity = activity,
                        scope = scope,
                        snackbarHostState = snackbarHostState,
                        exportErrorMsg = exportErrorMsg,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (uiState.showPaywall) {
                PaywallSheet(
                    entitlement = uiState.entitlement,
                    onSelectPlan = { plan -> viewModel.purchaseProPlan(activity, plan) },
                    onRestore = viewModel::restorePurchases,
                    onDismiss = viewModel::closePaywall,
                )
            }

            if (uiState.scanner.isOpen) {
                ScannerSheet(
                    state = uiState.scanner,
                    onTextChanged = viewModel::updateScannerText,
                    onAnalyzeText = viewModel::runTextScan,
                    onRunSampleScan = viewModel::runSampleScan,
                    onPickFile = { filePickerLauncher.launch(arrayOf("image/*", "application/pdf")) },
                    onTakePhoto = {
                        val hasCamera = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasCamera) {
                            launchCameraCapture()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onApplyToWorkbench = viewModel::applyScannedEstimateToWorkbench,
                    onDismiss = viewModel::closeScanner,
                )
            }
        }
    }
}

@Composable
private fun ShopFairScreenHost(
    uiState: ShopFairUiState,
    viewModel: ShopFairViewModel,
    context: Context,
    activity: Activity?,
    scope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
    exportErrorMsg: String,
    modifier: Modifier = Modifier,
) {
    when (uiState.destination) {
        AppDestination.WORKBENCH -> WorkbenchScreen(
            uiState = uiState,
            onSelectRate = viewModel::updateShopHourlyRate,
            onSwitchPartTier = viewModel::switchAllPartsTier,
            onSaveLine = viewModel::addOrUpdateLineItem,
            onDeleteLine = viewModel::deleteLineItem,
            onSelectEstimate = viewModel::selectEstimate,
            onCreateQuote = viewModel::createNewBlankEstimate,
            onLoadBrakeSample = viewModel::loadBrakeCheckPreset,
            onOpenCatalog = { viewModel.navigateTo(AppDestination.CATALOG) },
            onOpenScanner = { viewModel.openScanner(requireProGate = true) },
            modifier = modifier,
        )
        AppDestination.COMPARE -> CompareScreen(
            uiState = uiState,
            onOpenScanner = { viewModel.openScanner(requireProGate = true) },
            onShareChecklist = {
                context.startActivity(Intent.createChooser(viewModel.buildChecklistShareIntent(), null))
            },
            onExportCsv = {
                scope.launch {
                    viewModel.exportCsvShareIntent()
                        .onSuccess { intent ->
                            context.startActivity(Intent.createChooser(intent, null))
                        }
                        .onFailure {
                            snackbarHostState.showSnackbar(exportErrorMsg)
                        }
                }
            },
            onExportPdf = {
                scope.launch {
                    viewModel.exportPdfShareIntent()
                        .onSuccess { intent ->
                            context.startActivity(Intent.createChooser(intent, null))
                        }
                        .onFailure {
                            snackbarHostState.showSnackbar(exportErrorMsg)
                        }
                }
            },
            onSelectEstimate = {
                viewModel.selectEstimate(it)
                viewModel.navigateTo(AppDestination.WORKBENCH)
            },
            onDeleteEstimate = viewModel::deleteEstimate,
            modifier = modifier,
        )
        AppDestination.CATALOG -> CatalogScreen(
            onAddJobToEstimate = viewModel::addFlatRateJobToActiveEstimate,
            modifier = modifier,
        )
        AppDestination.SETTINGS -> SettingsScreen(
            uiState = uiState,
            onToggleDynamicColor = viewModel::setDynamicColor,
            onSelectRegionalProfile = viewModel::setDefaultRegionalProfile,
            onOpenPaywall = viewModel::openPaywall,
            onRestorePurchases = viewModel::restorePurchases,
            onToggleTestProPreview = viewModel::setTestProPreview,
            onSignInGoogle = { viewModel.signInWithGoogle(activity) },
            onSyncNow = viewModel::syncQuotesNow,
            onSignOut = viewModel::signOut,
            onOpenPrivacyPolicy = {
                val url = "https://maansinghsidhu.github.io/" +
                    "northfield-software-ltd/privacy-policy.html#shopfair"
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            },
            modifier = modifier,
        )
    }
}

@Composable
private fun ShopFairBottomBar(
    current: AppDestination,
    onSelect: (AppDestination) -> Unit,
) {
    NavigationBar {
        AppDestination.entries.forEach { dest ->
            NavigationBarItem(
                selected = current == dest,
                onClick = { onSelect(dest) },
                icon = { Icon(destIcon(dest), contentDescription = null) },
                label = { Text(destLabel(dest)) },
                modifier = Modifier.testTag(destTag(dest)),
            )
        }
    }
}

@Composable
private fun ShopFairNavRail(
    current: AppDestination,
    onSelect: (AppDestination) -> Unit,
) {
    NavigationRail(modifier = Modifier.displayCutoutPadding()) {
        AppDestination.entries.forEach { dest ->
            NavigationRailItem(
                selected = current == dest,
                onClick = { onSelect(dest) },
                icon = { Icon(destIcon(dest), contentDescription = null) },
                label = { Text(destLabel(dest)) },
                modifier = Modifier.testTag(destTag(dest)),
            )
        }
    }
}

@Composable
private fun ShopFairTopBar(
    vehicleLabel: String,
    isPro: Boolean,
    onBadgeClick: () -> Unit,
    onScanClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = vehicleLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                onClick = onBadgeClick,
                shape = MaterialTheme.shapes.small,
                color = if (isPro) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("top_tier_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isPro) {
                            stringResource(R.string.tier_pro_badge)
                        } else {
                            stringResource(R.string.tier_free_badge)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isPro) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                    )
                }
            }
            IconButton(
                onClick = onScanClick,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("top_scan_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.DocumentScanner,
                    contentDescription = stringResource(R.string.cd_scan_estimate),
                )
            }
        }
    }
}

private fun destIcon(dest: AppDestination) = when (dest) {
    AppDestination.WORKBENCH -> Icons.Default.Build
    AppDestination.COMPARE -> Icons.AutoMirrored.Filled.CompareArrows
    AppDestination.CATALOG -> Icons.AutoMirrored.Filled.MenuBook
    AppDestination.SETTINGS -> Icons.Default.Settings
}

@Composable
private fun destLabel(dest: AppDestination) = when (dest) {
    AppDestination.WORKBENCH -> stringResource(R.string.nav_workbench)
    AppDestination.COMPARE -> stringResource(R.string.nav_compare)
    AppDestination.CATALOG -> stringResource(R.string.nav_catalog)
    AppDestination.SETTINGS -> stringResource(R.string.nav_settings)
}

private fun destTag(dest: AppDestination) = when (dest) {
    AppDestination.WORKBENCH -> "nav_workbench"
    AppDestination.COMPARE -> "nav_compare"
    AppDestination.CATALOG -> "nav_catalog"
    AppDestination.SETTINGS -> "nav_settings"
}
