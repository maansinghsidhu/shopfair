package com.northfield.shopfair.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.northfield.shopfair.R
import com.northfield.shopfair.domain.AdvisorQuestion
import com.northfield.shopfair.domain.EstimateLineItem
import com.northfield.shopfair.domain.FairnessRating
import com.northfield.shopfair.domain.PartType
import com.northfield.shopfair.domain.QuestionReason
import com.northfield.shopfair.ui.ShopFairUiState
import com.northfield.shopfair.ui.components.DualArcFairnessGauge
import com.northfield.shopfair.ui.theme.TabularNumberStyle
import java.util.Locale

@Composable
fun WorkbenchScreen(
    uiState: ShopFairUiState,
    onSelectRate: (Double) -> Unit,
    onSwitchPartTier: (PartType) -> Unit,
    onSaveLine: (existingId: String?, desc: String, hours: Double, partCost: Double, partType: PartType) -> Unit,
    onDeleteLine: (String) -> Unit,
    onSelectEstimate: (String) -> Unit,
    onCreateQuote: (vehicle: String, shop: String) -> Unit,
    onLoadBrakeSample: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenScanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingLineId by rememberSaveable { mutableStateOf<String?>(null) }
    val editingLine = uiState.activeEstimate.lines.firstOrNull { it.id == editingLineId }
    var showAddLineDialog by rememberSaveable { mutableStateOf(false) }
    var showNewQuoteDialog by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isSplitPane = maxWidth >= 600.dp
        if (isSplitPane) {
            WorkbenchSplitPane(
                uiState = uiState,
                onSelectRate = onSelectRate,
                onSwitchPartTier = onSwitchPartTier,
                onSelectEstimate = onSelectEstimate,
                onNewQuote = { showNewQuoteDialog = true },
                onLoadBrakeSample = onLoadBrakeSample,
                onAddLine = { showAddLineDialog = true },
                onEditLine = { editingLineId = it.id },
                onDeleteLine = onDeleteLine,
                onOpenCatalog = onOpenCatalog,
                onOpenScanner = onOpenScanner,
            )
        } else {
            WorkbenchCompactPane(
                uiState = uiState,
                onSelectRate = onSelectRate,
                onSwitchPartTier = onSwitchPartTier,
                onSelectEstimate = onSelectEstimate,
                onNewQuote = { showNewQuoteDialog = true },
                onLoadBrakeSample = onLoadBrakeSample,
                onAddLine = { showAddLineDialog = true },
                onEditLine = { editingLineId = it.id },
                onDeleteLine = onDeleteLine,
                onOpenCatalog = onOpenCatalog,
                onOpenScanner = onOpenScanner,
            )
        }
    }

    if (showAddLineDialog || editingLine != null) {
        LineEditorDialog(
            initial = editingLine,
            onSave = { desc, hrs, part, partType ->
                onSaveLine(editingLine?.id, desc, hrs, part, partType)
                showAddLineDialog = false
                editingLineId = null
            },
            onDismiss = {
                showAddLineDialog = false
                editingLineId = null
            },
        )
    }

    if (showNewQuoteDialog) {
        NewQuoteDialog(
            onCreate = { vehicle, shop ->
                onCreateQuote(vehicle, shop)
                showNewQuoteDialog = false
            },
            onDismiss = { showNewQuoteDialog = false },
        )
    }
}

@Composable
private fun WorkbenchSplitPane(
    uiState: ShopFairUiState,
    onSelectRate: (Double) -> Unit,
    onSwitchPartTier: (PartType) -> Unit,
    onSelectEstimate: (String) -> Unit,
    onNewQuote: () -> Unit,
    onLoadBrakeSample: () -> Unit,
    onAddLine: () -> Unit,
    onEditLine: (EstimateLineItem) -> Unit,
    onDeleteLine: (String) -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenScanner: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1.05f),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                EstimateSwitcherBar(
                    uiState = uiState,
                    onSelectEstimate = onSelectEstimate,
                    onNewQuote = onNewQuote,
                    onBrakeSample = onLoadBrakeSample,
                )
            }
            item {
                ControlsPanel(
                    uiState = uiState,
                    onSelectRate = onSelectRate,
                    onSwitchPartTier = onSwitchPartTier,
                )
            }
            item {
                LineHeaderActions(
                    lineCount = uiState.activeEstimate.lines.size,
                    onAddLine = onAddLine,
                    onBrowseCatalog = onOpenCatalog,
                    onOpenScanner = onOpenScanner,
                )
            }
            if (uiState.activeEstimate.lines.isEmpty()) {
                item { EmptyLinesCard(onBrowseCatalog = onOpenCatalog) }
            } else {
                itemsIndexed(
                    items = uiState.activeEstimate.lines,
                    key = { _, item -> item.id },
                ) { index, line ->
                    val audit = uiState.auditSummary.lineAudits.getOrNull(index)
                    EstimateLineCard(
                        index = index,
                        line = line,
                        benchmarkLow = audit?.benchmarkHoursLow ?: line.laborHoursCharged,
                        benchmarkHigh = audit?.benchmarkHoursHigh ?: line.laborHoursCharged,
                        markupRatio = audit?.markupRatio ?: 1.0,
                        laborRating = audit?.laborFairness ?: FairnessRating.FAIR,
                        onEdit = { onEditLine(line) },
                        onDelete = { onDeleteLine(line.id) },
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(0.95f),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DualArcFairnessGauge(
                    summary = uiState.auditSummary,
                    shopHourlyRate = uiState.activeEstimate.parameters.shopHourlyRate,
                    onSelectRate = onSelectRate,
                )
            }
            item { QuoteKpiStrip(uiState = uiState) }
            item { OverlapAndQuestionsCard(uiState = uiState) }
        }
    }
}

@Composable
private fun WorkbenchCompactPane(
    uiState: ShopFairUiState,
    onSelectRate: (Double) -> Unit,
    onSwitchPartTier: (PartType) -> Unit,
    onSelectEstimate: (String) -> Unit,
    onNewQuote: () -> Unit,
    onLoadBrakeSample: () -> Unit,
    onAddLine: () -> Unit,
    onEditLine: (EstimateLineItem) -> Unit,
    onDeleteLine: (String) -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenScanner: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("workbench_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            EstimateSwitcherBar(
                uiState = uiState,
                onSelectEstimate = onSelectEstimate,
                onNewQuote = onNewQuote,
                onBrakeSample = onLoadBrakeSample,
            )
        }
        item {
            DualArcFairnessGauge(
                summary = uiState.auditSummary,
                shopHourlyRate = uiState.activeEstimate.parameters.shopHourlyRate,
                onSelectRate = onSelectRate,
            )
        }
        item { QuoteKpiStrip(uiState = uiState) }
        item {
            ControlsPanel(
                uiState = uiState,
                onSelectRate = onSelectRate,
                onSwitchPartTier = onSwitchPartTier,
            )
        }
        item {
            LineHeaderActions(
                lineCount = uiState.activeEstimate.lines.size,
                onAddLine = onAddLine,
                onBrowseCatalog = onOpenCatalog,
                onOpenScanner = onOpenScanner,
            )
        }
        if (uiState.activeEstimate.lines.isEmpty()) {
            item { EmptyLinesCard(onBrowseCatalog = onOpenCatalog) }
        } else {
            itemsIndexed(
                items = uiState.activeEstimate.lines,
                key = { _, item -> item.id },
            ) { index, line ->
                val audit = uiState.auditSummary.lineAudits.getOrNull(index)
                EstimateLineCard(
                    index = index,
                    line = line,
                    benchmarkLow = audit?.benchmarkHoursLow ?: line.laborHoursCharged,
                    benchmarkHigh = audit?.benchmarkHoursHigh ?: line.laborHoursCharged,
                    markupRatio = audit?.markupRatio ?: 1.0,
                    laborRating = audit?.laborFairness ?: FairnessRating.FAIR,
                    onEdit = { onEditLine(line) },
                    onDelete = { onDeleteLine(line.id) },
                )
            }
        }
        item { OverlapAndQuestionsCard(uiState = uiState) }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun EstimateSwitcherBar(
    uiState: ShopFairUiState,
    onSelectEstimate: (String) -> Unit,
    onNewQuote: () -> Unit,
    onBrakeSample: () -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(uiState.estimates, key = { it.id }) { est ->
            FilterChip(
                selected = est.id == uiState.activeEstimate.id,
                onClick = { onSelectEstimate(est.id) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                label = {
                    Text(
                        text = est.vehicleLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
        item {
            OutlinedButton(
                onClick = onNewQuote,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_new_quote"),
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(stringResource(R.string.workbench_new_quote))
            }
        }
        item {
            TextButton(
                onClick = onBrakeSample,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_brake_sample"),
            ) {
                Text(stringResource(R.string.workbench_load_brake_sample))
            }
        }
    }
}

@Composable
private fun QuoteKpiStrip(uiState: ShopFairUiState) {
    val summary = uiState.auditSummary
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        KpiTile(
            label = stringResource(R.string.workbench_quoted_total),
            value = String.format(Locale.US, "$%.0f", summary.grandTotal),
            tag = "kpi_quoted_total",
            modifier = Modifier.weight(1f),
        )
        KpiTile(
            label = stringResource(R.string.workbench_fair_range),
            value = String.format(Locale.US, "$%.0f–%.0f", summary.fairEstimateLow, summary.fairEstimateHigh),
            tag = "kpi_fair_range",
            modifier = Modifier.weight(1.2f),
        )
        KpiTile(
            label = stringResource(R.string.workbench_potential_savings),
            value = String.format(Locale.US, "$%.0f", summary.potentialOvercharge),
            tag = "kpi_potential_savings",
            highlight = summary.potentialOvercharge > 25.0,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    tag: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                modifier = Modifier.testTag(tag),
                style = TabularNumberStyle.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (highlight) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ControlsPanel(
    uiState: ShopFairUiState,
    onSelectRate: (Double) -> Unit,
    onSwitchPartTier: (PartType) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val activeRate = uiState.activeEstimate.parameters.shopHourlyRate.toInt()
    val currentPartTier = uiState.activeEstimate.lines.firstOrNull()?.partType ?: PartType.OEM

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.testTag("controls_panel"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.workbench_shop_rate_label),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(R.string.workbench_shop_rate_fmt, activeRate),
                    modifier = Modifier.testTag("active_shop_rate_text"),
                    style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val detents = listOf(105, 135, 165, 195)
                items(detents) { rate ->
                    FilterChip(
                        selected = kotlin.math.abs(activeRate - rate) <= 10,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectRate(rate.toDouble())
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("rate_chip_$rate"),
                        label = {
                            Text(
                                text = stringResource(R.string.workbench_shop_rate_fmt, rate),
                                style = TabularNumberStyle,
                            )
                        },
                    )
                }
            }

            Text(
                text = stringResource(R.string.workbench_part_tier_label),
                style = MaterialTheme.typography.titleSmall,
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    PartType.OEM to R.string.part_type_oem,
                    PartType.AFTERMARKET to R.string.part_type_aftermarket,
                    PartType.REMAN to R.string.part_type_reman,
                )
                options.forEachIndexed { index, (partType, labelRes) ->
                    SegmentedButton(
                        selected = currentPartTier == partType,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSwitchPartTier(partType)
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("part_tier_${partType.name.lowercase()}"),
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (uiState.auditSummary.oemVsAftermarketSavings >= 15.0) {
                Text(
                    text = stringResource(
                        R.string.workbench_oem_savings_fmt,
                        uiState.auditSummary.oemVsAftermarketSavings,
                    ),
                    modifier = Modifier.testTag("oem_savings_banner"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun LineHeaderActions(
    lineCount: Int,
    onAddLine: () -> Unit,
    onBrowseCatalog: () -> Unit,
    onOpenScanner: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.workbench_lines_header, lineCount),
            style = MaterialTheme.typography.titleMedium,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onAddLine,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_add_line"),
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text(
                    text = stringResource(R.string.workbench_add_custom_line),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onBrowseCatalog,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_browse_catalog"),
            ) {
                Icon(Icons.Default.Build, contentDescription = null)
                Text(
                    text = stringResource(R.string.workbench_browse_flat_rate),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onOpenScanner,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_workbench_scan"),
            ) {
                Icon(
                    Icons.Default.DocumentScanner,
                    contentDescription = stringResource(R.string.cd_scan_estimate),
                )
            }
        }
    }
}

@Composable
private fun EmptyLinesCard(onBrowseCatalog: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.workbench_empty_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.workbench_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onBrowseCatalog,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.workbench_browse_flat_rate))
            }
        }
    }
}

@Composable
private fun EstimateLineCard(
    index: Int,
    line: EstimateLineItem,
    benchmarkLow: Double,
    benchmarkHigh: Double,
    markupRatio: Double,
    laborRating: FairnessRating,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val badgeColor = when (laborRating) {
        FairnessRating.FAIR -> MaterialTheme.colorScheme.tertiary
        FairnessRating.ELEVATED -> MaterialTheme.colorScheme.primary
        FairnessRating.HIGH -> MaterialTheme.colorScheme.error
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("line_item_$index"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = line.description,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        R.string.workbench_line_hrs_fmt,
                        line.laborHoursCharged,
                        benchmarkLow,
                        benchmarkHigh,
                    ),
                    style = TabularNumberStyle.copy(fontSize = 12.sp),
                    color = badgeColor,
                )
                Text(
                    text = stringResource(
                        R.string.workbench_line_parts_fmt,
                        line.partCostQuoted,
                        markupRatio,
                    ),
                    style = TabularNumberStyle.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.cd_edit_line_item),
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.cd_delete_line_item),
                )
            }
        }
    }
}

@Composable
private fun OverlapAndQuestionsCard(uiState: ShopFairUiState) {
    val summary = uiState.auditSummary
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (summary.overlapFindings.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.workbench_overlap_header),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                summary.overlapFindings.forEachIndexed { index, ov ->
                    val tag = if (index == 0) "overlap_finding_text" else "overlap_finding_text_$index"
                    Text(
                        text = stringResource(
                            R.string.workbench_overlap_item_fmt,
                            ov.primaryJobName,
                            ov.secondaryJobName,
                            ov.redundantHours,
                            ov.estimatedSavings,
                        ),
                        modifier = Modifier.testTag(tag),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            Text(
                text = stringResource(R.string.workbench_advisor_header),
                style = MaterialTheme.typography.titleSmall,
            )
            if (summary.advisorQuestions.isEmpty()) {
                Text(
                    text = stringResource(R.string.workbench_advisor_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                summary.advisorQuestions.take(5).forEach { question ->
                    Text(
                        text = "• ${formatQuestion(question)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun formatQuestion(question: AdvisorQuestion): String {
    return when (question.reason) {
        QuestionReason.OVERLAP_LABOR -> stringResource(
            R.string.question_overlap_fmt,
            question.subject,
            question.impactDollars,
        )
        QuestionReason.ELEVATED_HOURS -> stringResource(
            R.string.question_hours_fmt,
            question.subject,
            question.secondaryValue,
            question.impactDollars,
        )
        QuestionReason.HIGH_PARTS_MARKUP -> stringResource(
            R.string.question_markup_fmt,
            question.subject,
            question.secondaryValue,
            question.impactDollars,
        )
        QuestionReason.OEM_TO_AFTERMARKET -> stringResource(
            R.string.question_oem_fmt,
            question.impactDollars,
        )
        QuestionReason.SUPPLIES_CAP -> stringResource(
            R.string.question_supplies_fmt,
            question.impactDollars,
        )
        QuestionReason.SHOP_RATE_BENCHMARK -> stringResource(
            R.string.question_rate_fmt,
            question.secondaryValue,
            question.impactDollars,
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LineEditorDialog(
    initial: EstimateLineItem?,
    onSave: (desc: String, hours: Double, partCost: Double, partType: PartType) -> Unit,
    onDismiss: () -> Unit,
) {
    var desc by rememberSaveable(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    var hoursText by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.laborHoursCharged?.toString() ?: "1.2")
    }
    var partText by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.partCostQuoted?.toString() ?: "150.0")
    }
    val partType = initial?.partType ?: PartType.OEM

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = {
            Text(
                text = if (initial == null) {
                    stringResource(R.string.dialog_add_line_title)
                } else {
                    stringResource(R.string.dialog_edit_line_title)
                },
            )
        },
        text = {
            Column(
                modifier = Modifier.semantics { testTagsAsResourceId = true },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_line_desc"),
                    label = { Text(stringResource(R.string.field_job_description)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_line_hours"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    label = { Text(stringResource(R.string.field_labor_hours)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = partText,
                    onValueChange = { partText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_line_part"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    label = { Text(stringResource(R.string.field_part_cost)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val hrs = hoursText.toDoubleOrNull()?.coerceIn(0.0, 60.0) ?: 1.0
                    val part = partText.toDoubleOrNull()?.coerceIn(0.0, 25000.0) ?: 0.0
                    onSave(desc, hrs, part, partType)
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_save_line"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun NewQuoteDialog(
    onCreate: (vehicle: String, shop: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var vehicle by rememberSaveable { mutableStateOf("") }
    var shop by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_new_quote_title)) },
        text = {
            Column(
                modifier = Modifier.semantics { testTagsAsResourceId = true },
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = vehicle,
                    onValueChange = { vehicle = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_vehicle_label"),
                    label = { Text(stringResource(R.string.field_vehicle_label)) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = shop,
                    onValueChange = { shop = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_shop_name"),
                    label = { Text(stringResource(R.string.field_shop_name)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(vehicle, shop) },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_save_quote"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
