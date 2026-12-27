package com.northfield.shopfair.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.northfield.shopfair.R
import com.northfield.shopfair.domain.QuoteAuditSummary
import com.northfield.shopfair.domain.QuoteVerdict
import com.northfield.shopfair.ui.theme.CaliperAmberAccent
import com.northfield.shopfair.ui.theme.TabularNumberStyle
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DualArcFairnessGauge(
    summary: QuoteAuditSummary,
    shopHourlyRate: Double,
    onSelectRate: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val gaugeDesc = stringResource(R.string.cd_gauge_semantics)

    val laborRatioTarget = if (summary.totalLaborHoursBenchmarkHigh > 0.0) {
        (summary.totalLaborHoursCharged / summary.totalLaborHoursBenchmarkHigh)
            .toFloat()
            .coerceIn(0.1f, 1.8f)
    } else {
        0.5f
    }
    val outerSweepFraction by animateFloatAsState(
        targetValue = (laborRatioTarget / 1.6f).coerceIn(0.08f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "outer_sweep",
    )
    val markupFraction by animateFloatAsState(
        targetValue = ((summary.partsMarkupMultiplier - 1.0) / 1.8).toFloat().coerceIn(0.08f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "inner_sweep",
    )

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val secondaryBlue = MaterialTheme.colorScheme.secondary
    val needleColor = MaterialTheme.colorScheme.onSurface
    val outerActiveColor = when (summary.verdict) {
        QuoteVerdict.FAIR -> MaterialTheme.colorScheme.tertiary
        QuoteVerdict.SLIGHTLY_HIGH -> CaliperAmberAccent
        QuoteVerdict.OVERPRICED -> MaterialTheme.colorScheme.error
    }
    val outerTextColor = when (summary.verdict) {
        QuoteVerdict.FAIR -> MaterialTheme.colorScheme.tertiary
        QuoteVerdict.SLIGHTLY_HIGH -> MaterialTheme.colorScheme.primary
        QuoteVerdict.OVERPRICED -> MaterialTheme.colorScheme.error
    }
    val verdictLabel = when (summary.verdict) {
        QuoteVerdict.FAIR -> stringResource(R.string.workbench_verdict_fair)
        QuoteVerdict.SLIGHTLY_HIGH -> stringResource(R.string.workbench_verdict_slightly_high)
        QuoteVerdict.OVERPRICED -> stringResource(R.string.workbench_verdict_overpriced)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GaugeHeaderRow(verdictLabel = verdictLabel, verdictColor = outerTextColor)
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(188.dp)
                    .semantics { contentDescription = gaugeDesc },
            ) {
                Canvas(
                    modifier = Modifier
                        .size(180.dp)
                        .testTag("dual_arc_gauge_canvas")
                        .pointerInput(shopHourlyRate) {
                            detectTapGestures { offset ->
                                val rate = mapTapToRate(offset, size.width, size.height)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectRate(rate)
                            }
                        },
                ) {
                    drawTachometerArcs(
                        trackColor = trackColor,
                        outerActiveColor = outerActiveColor,
                        secondaryBlue = secondaryBlue,
                        needleColor = needleColor,
                        outerSweepFraction = outerSweepFraction,
                        markupFraction = markupFraction,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 56.dp),
                ) {
                    Text(
                        text = "${summary.fairnessScore}",
                        modifier = Modifier.testTag("gauge_score_text"),
                        style = TabularNumberStyle.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.workbench_score_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            GaugeFooterRow(
                summary = summary,
                outerTextColor = outerTextColor,
                secondaryBlue = secondaryBlue,
            )
        }
    }
}

@Composable
private fun GaugeHeaderRow(verdictLabel: String, verdictColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.workbench_gauge_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Surface(
            shape = MaterialTheme.shapes.small,
            color = verdictColor.copy(alpha = 0.16f),
        ) {
            Text(
                text = verdictLabel,
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("gauge_verdict_badge"),
                style = MaterialTheme.typography.labelLarge,
                color = verdictColor,
            )
        }
    }
}

@Composable
private fun GaugeFooterRow(
    summary: QuoteAuditSummary,
    outerTextColor: Color,
    secondaryBlue: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(
                R.string.workbench_labor_arc_label,
                summary.totalLaborHoursCharged,
                summary.totalLaborHoursBenchmarkHigh,
            ),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = outerTextColor,
        )
        Text(
            text = stringResource(R.string.workbench_markup_arc_label, summary.partsMarkupMultiplier),
            style = MaterialTheme.typography.labelMedium,
            color = secondaryBlue,
        )
    }
}

private fun mapTapToRate(offset: Offset, width: Int, height: Int): Double {
    val center = Offset(width / 2f, height / 2f)
    var deg = (atan2((offset.y - center.y).toDouble(), (offset.x - center.x).toDouble()) * 180.0 / PI).toFloat()
    if (deg > 90f) deg -= 360f
    val normalized = ((deg - (-215f)) / 250f).coerceIn(0f, 1f)
    return (((85.0 + normalized * 160.0) / 10.0).roundToInt() * 10.0).coerceIn(85.0, 245.0)
}

private fun DrawScope.drawTachometerArcs(
    trackColor: Color,
    outerActiveColor: Color,
    secondaryBlue: Color,
    needleColor: Color,
    outerSweepFraction: Float,
    markupFraction: Float,
) {
    val startAngle = 145f
    val sweepTotal = 250f
    val outerStroke = 18.dp.toPx()
    val innerStroke = 11.dp.toPx()

    val outerInset = outerStroke / 2f + 6.dp.toPx()
    val outerSize = Size(size.width - outerInset * 2f, size.height - outerInset * 2f)
    val outerTopLeft = Offset(outerInset, outerInset)

    drawArc(
        color = trackColor,
        startAngle = startAngle,
        sweepAngle = sweepTotal,
        useCenter = false,
        topLeft = outerTopLeft,
        size = outerSize,
        style = Stroke(width = outerStroke, cap = StrokeCap.Round),
    )
    drawArc(
        color = outerActiveColor,
        startAngle = startAngle,
        sweepAngle = sweepTotal * outerSweepFraction,
        useCenter = false,
        topLeft = outerTopLeft,
        size = outerSize,
        style = Stroke(width = outerStroke, cap = StrokeCap.Round),
    )

    val center = Offset(size.width / 2f, size.height / 2f)
    val tickOuterRadius = outerSize.width / 2f + outerStroke * 0.45f
    val tickInnerRadius = tickOuterRadius - 6.dp.toPx()
    for (step in 0..10) {
        val angleRad = (startAngle + (sweepTotal * step / 10f)) * PI / 180.0
        val p1 = Offset(
            center.x + (cos(angleRad) * tickInnerRadius).toFloat(),
            center.y + (sin(angleRad) * tickInnerRadius).toFloat(),
        )
        val p2 = Offset(
            center.x + (cos(angleRad) * tickOuterRadius).toFloat(),
            center.y + (sin(angleRad) * tickOuterRadius).toFloat(),
        )
        drawLine(
            color = if (step >= 7) CaliperAmberAccent else trackColor,
            start = p1,
            end = p2,
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }

    val innerInset = outerInset + outerStroke + 12.dp.toPx()
    val innerSize = Size(size.width - innerInset * 2f, size.height - innerInset * 2f)
    val innerTopLeft = Offset(innerInset, innerInset)

    drawArc(
        color = trackColor,
        startAngle = startAngle,
        sweepAngle = sweepTotal,
        useCenter = false,
        topLeft = innerTopLeft,
        size = innerSize,
        style = Stroke(width = innerStroke, cap = StrokeCap.Round),
    )
    drawArc(
        color = secondaryBlue,
        startAngle = startAngle,
        sweepAngle = sweepTotal * markupFraction,
        useCenter = false,
        topLeft = innerTopLeft,
        size = innerSize,
        style = Stroke(width = innerStroke, cap = StrokeCap.Round),
    )

    val needleAngleRad = (startAngle + sweepTotal * outerSweepFraction) * PI / 180.0
    val needleRadius = outerSize.width / 2f - outerStroke * 0.3f
    val tip = Offset(
        center.x + (cos(needleAngleRad) * needleRadius).toFloat(),
        center.y + (sin(needleAngleRad) * needleRadius).toFloat(),
    )
    drawLine(
        color = needleColor,
        start = center,
        end = tip,
        strokeWidth = 3.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawCircle(color = CaliperAmberAccent, radius = 6.dp.toPx(), center = center)
    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = center)
}
