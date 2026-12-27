package com.northfield.shopfair.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.northfield.shopfair.R
import com.northfield.shopfair.domain.RegionalRateProfile
import com.northfield.shopfair.ui.ShopFairUiState
import com.northfield.shopfair.ui.theme.TabularNumberStyle
import java.util.Locale

@Composable
fun CompareScreen(
    uiState: ShopFairUiState,
    onOpenScanner: () -> Unit,
    onShareChecklist: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onSelectEstimate: (String) -> Unit,
    onDeleteEstimate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.compare_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        }

        // Multimodal AI Estimate Scanner Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.compare_ai_scanner_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = stringResource(R.string.compare_ai_scanner_card_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Button(
                        onClick = onOpenScanner,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_open_scanner_card"),
                    ) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text(stringResource(R.string.compare_open_scanner))
                    }
                }
            }
        }

        // Regional Rate Matrix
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
                        text = stringResource(R.string.compare_matrix_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.compare_matrix_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    uiState.comparisonMatrix.forEach { entry ->
                        val profileLabel = when (entry.profile) {
                            RegionalRateProfile.INDEPENDENT -> stringResource(R.string.profile_independent)
                            RegionalRateProfile.DEALER -> stringResource(R.string.profile_dealer)
                            RegionalRateProfile.NATIONAL_CHAIN -> stringResource(R.string.profile_national_chain)
                            RegionalRateProfile.RURAL_CUSTOM -> stringResource(R.string.profile_rural_custom)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = profileLabel, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = stringResource(R.string.workbench_shop_rate_fmt, entry.hourlyRate.toInt()),
                                    style = TabularNumberStyle.copy(fontSize = 12.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = String.format(Locale.US, "$%.0f", entry.grandTotal),
                                    style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold),
                                )
                                val deltaText = if (entry.potentialSavingsVsQuoted >= 0.0) {
                                    stringResource(R.string.compare_save_delta_fmt, entry.potentialSavingsVsQuoted)
                                } else {
                                    stringResource(R.string.compare_more_delta_fmt, -entry.potentialSavingsVsQuoted)
                                }
                                Text(
                                    text = deltaText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (entry.potentialSavingsVsQuoted > 10.0) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Export & Share Actions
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
                        text = stringResource(R.string.compare_exports_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Button(
                        onClick = onExportPdf,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_export_pdf"),
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text(stringResource(R.string.compare_export_pdf))
                    }
                    OutlinedButton(
                        onClick = onExportCsv,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_export_csv"),
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text(stringResource(R.string.compare_export_csv))
                    }
                    OutlinedButton(
                        onClick = onShareChecklist,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_share_checklist"),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text(stringResource(R.string.compare_share_checklist))
                    }
                }
            }
        }

        // Saved Estimates History
        item {
            Text(
                text = stringResource(R.string.compare_saved_quotes_title, uiState.estimates.size),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        items(uiState.estimates, key = { it.id }) { est ->
            Surface(
                onClick = { onSelectEstimate(est.id) },
                shape = MaterialTheme.shapes.medium,
                color = if (est.id == uiState.activeEstimate.id) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = est.vehicleLabel, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${est.shopName} · ${est.lines.size} items",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (uiState.estimates.size > 1) {
                        IconButton(
                            onClick = { onDeleteEstimate(est.id) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                            )
                        }
                    }
                }
            }
        }
    }
}
