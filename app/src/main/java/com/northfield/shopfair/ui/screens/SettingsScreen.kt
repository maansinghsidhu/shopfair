package com.northfield.shopfair.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.shopfair.BuildConfig
import com.northfield.shopfair.R
import com.northfield.shopfair.billing.AppTier
import com.northfield.shopfair.domain.RegionalRateProfile
import com.northfield.shopfair.ui.ShopFairUiState

@Composable
fun SettingsScreen(
    uiState: ShopFairUiState,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectRegionalProfile: (RegionalRateProfile) -> Unit,
    onOpenPaywall: () -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleTestProPreview: (Boolean) -> Unit,
    onSignInGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        // Benchmarks & Appearance
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_defaults_section),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.settings_region_preset),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RegionalRateProfile.entries) { profile ->
                            val label = when (profile) {
                                RegionalRateProfile.INDEPENDENT -> stringResource(R.string.profile_independent)
                                RegionalRateProfile.DEALER -> stringResource(R.string.profile_dealer)
                                RegionalRateProfile.NATIONAL_CHAIN -> stringResource(R.string.profile_national_chain)
                                RegionalRateProfile.RURAL_CUSTOM -> stringResource(R.string.profile_rural_custom)
                            }
                            FilterChip(
                                selected = uiState.preferences.regionalProfile == profile,
                                onClick = { onSelectRegionalProfile(profile) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                label = { Text(label) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_dynamic_color),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = stringResource(R.string.settings_dynamic_color_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = uiState.preferences.useDynamicColor,
                            onCheckedChange = onToggleDynamicColor,
                            modifier = Modifier.testTag("switch_dynamic_color"),
                        )
                    }
                }
            }
        }

        // Pro Billing & Debug Pro Preview
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_billing_section),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (uiState.entitlement.tier == AppTier.PRO) {
                        Text(
                            text = stringResource(R.string.settings_pro_active),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    } else {
                        Button(
                            onClick = onOpenPaywall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_settings_upgrade"),
                        ) {
                            Text(stringResource(R.string.settings_upgrade_cta))
                        }
                    }

                    OutlinedButton(
                        onClick = onRestorePurchases,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_settings_restore"),
                    ) {
                        Text(stringResource(R.string.settings_restore_purchases))
                    }

                    if (BuildConfig.DEBUG) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_debug_pro_preview),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = stringResource(R.string.settings_debug_pro_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.preferences.testProPreview,
                                onCheckedChange = onToggleTestProPreview,
                                modifier = Modifier.testTag("switch_debug_pro_preview"),
                            )
                        }
                    }
                }
            }
        }

        // Optional Cloud Sync
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_cloud_section),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val email = uiState.cloudSync.signedInEmail
                    if (email == null) {
                        Text(
                            text = stringResource(R.string.settings_cloud_signed_out),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onSignInGoogle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_google_signin"),
                        ) {
                            Text(stringResource(R.string.settings_google_signin))
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.settings_cloud_signed_in_fmt, email),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onSyncNow,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("btn_sync_now"),
                            ) {
                                Text(stringResource(R.string.settings_sync_now))
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            ) {
                                Text(stringResource(R.string.settings_sign_out))
                            }
                        }
                    }
                }
            }
        }

        // Privacy & Disclaimer
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_privacy_section),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.settings_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onOpenPrivacyPolicy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_privacy_policy"),
                    ) {
                        Text(stringResource(R.string.settings_privacy_policy))
                    }
                }
            }
        }
    }
}
