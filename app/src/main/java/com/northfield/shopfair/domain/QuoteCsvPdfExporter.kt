package com.northfield.shopfair.domain

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

object QuoteCsvPdfExporter {

    private const val MAX_IMPORT_BYTES = 512 * 1024
    private const val MAX_IMPORT_LINES = 250

    fun sanitizeCsvCell(value: String): String {
        val trimmed = value.trimStart()
        val needsPrefix = value.isNotEmpty() && (
            value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r') ||
                (trimmed.isNotEmpty() && trimmed[0] in charArrayOf('=', '+', '-', '@'))
            )
        val safe = if (needsPrefix) "'$value" else value
        val escaped = safe.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun exportEstimateToCsv(estimate: RepairEstimate, summary: QuoteAuditSummary): String {
        val sb = StringBuilder()
        sb.appendLine("Vehicle,Shop,Hourly Rate,Shop Supplies %,Hazmat Fee,Fairness Score,Grand Total,Fair Range")
        sb.appendLine(
            listOf(
                sanitizeCsvCell(estimate.vehicleLabel),
                sanitizeCsvCell(estimate.shopName),
                String.format(Locale.US, "%.2f", estimate.parameters.shopHourlyRate),
                String.format(Locale.US, "%.1f%%", estimate.parameters.shopSuppliesPercent),
                String.format(Locale.US, "%.2f", estimate.parameters.hazmatFee),
                summary.fairnessScore.toString(),
                String.format(Locale.US, "%.2f", summary.grandTotal),
                sanitizeCsvCell(
                    String.format(Locale.US, "$%.0f - $%.0f", summary.fairEstimateLow, summary.fairEstimateHigh),
                ),
            ).joinToString(","),
        )
        sb.appendLine()
        sb.appendLine("Line Item,Part Type,Charged Hrs,Book Hrs Low,Book Hrs High,Part Quoted,Markup x,Line Total")
        summary.lineAudits.forEachIndexed { idx, audit ->
            val partType = estimate.lines.getOrNull(idx)?.partType?.name ?: PartType.OEM.name
            sb.appendLine(
                listOf(
                    sanitizeCsvCell(audit.description),
                    sanitizeCsvCell(partType),
                    String.format(Locale.US, "%.1f", audit.chargedHours),
                    String.format(Locale.US, "%.1f", audit.benchmarkHoursLow),
                    String.format(Locale.US, "%.1f", audit.benchmarkHoursHigh),
                    String.format(Locale.US, "%.2f", audit.partQuoted),
                    String.format(Locale.US, "%.2fx", audit.markupRatio),
                    String.format(Locale.US, "%.2f", audit.effectiveLineTotal),
                ).joinToString(","),
            )
        }
        return sb.toString()
    }

    fun parseCsvLines(rawCsv: String): List<EstimateLineItem> {
        val bytes = rawCsv.encodeToByteArray()
        require(bytes.size <= MAX_IMPORT_BYTES) { "CSV payload exceeds 512 KB safety limit" }
        val lines = rawCsv.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(MAX_IMPORT_LINES)
            .toList()
        if (lines.isEmpty()) return emptyList()

        val lineHeaderIndex = lines.indexOfFirst { it.startsWith("Line Item", ignoreCase = true) }
        val dataLines = if (lineHeaderIndex >= 0) {
            lines.drop(lineHeaderIndex + 1)
        } else {
            lines.filterNot { it.startsWith("Vehicle", ignoreCase = true) }
        }

        val parsed = mutableListOf<EstimateLineItem>()
        dataLines.forEach { row ->
            val cols = splitCsvRow(row)
            val desc = cols.firstOrNull()?.trim()?.removePrefix("'").orEmpty()
            if (cols.size >= 3 && desc.isNotBlank()) {
                val partType = PartType.entries.firstOrNull {
                    it.name.equals(cols.getOrNull(1)?.trim(), true)
                } ?: PartType.OEM
                val hours = cols.getOrNull(2)?.toDoubleOrNull()?.coerceIn(0.0, 60.0) ?: 1.0
                val partCost = (cols.getOrNull(5) ?: cols.getOrNull(3))
                    ?.toDoubleOrNull()?.coerceIn(0.0, 25000.0) ?: 0.0
                val matched = FlatRateCatalog.matchLineDescription(desc)
                parsed.add(
                    EstimateLineItem(
                        id = UUID.randomUUID().toString(),
                        description = desc.take(120),
                        category = matched?.category ?: JobCategory.MAINTENANCE,
                        laborHoursCharged = hours,
                        partCostQuoted = partCost,
                        partType = partType,
                        flatRateJobId = matched?.id,
                    ),
                )
            }
        }
        return parsed
    }

    fun formatAdvisorChecklistText(
        estimate: RepairEstimate,
        summary: QuoteAuditSummary,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("ShopFair Second-Opinion Checklist — ${estimate.vehicleLabel}")
        sb.appendLine("Shop: ${estimate.shopName} | Rate: $${estimate.parameters.shopHourlyRate.toInt()}/hr")
        sb.appendLine(
            String.format(
                Locale.US,
                "Quoted Total: $%.2f | Fair Range: $%.0f–$%.0f | Score: %d/100",
                summary.grandTotal,
                summary.fairEstimateLow,
                summary.fairEstimateHigh,
                summary.fairnessScore,
            ),
        )
        sb.appendLine()
        if (summary.overlapFindings.isNotEmpty()) {
            sb.appendLine("Overlapping Labor Detected:")
            summary.overlapFindings.forEach { ov ->
                sb.appendLine(
                    String.format(
                        Locale.US,
                        "- %s + %s: ~%.1f hrs overlap (~$%.0f savings)",
                        ov.primaryJobName,
                        ov.secondaryJobName,
                        ov.redundantHours,
                        ov.estimatedSavings,
                    ),
                )
            }
            sb.appendLine()
        }
        sb.appendLine("Questions to Ask the Service Advisor:")
        if (summary.advisorQuestions.isEmpty()) {
            sb.appendLine("- Line-item labor hours and parts markup look within normal flat-rate ranges.")
        } else {
            summary.advisorQuestions.forEachIndexed { idx, q ->
                sb.appendLine(
                    String.format(
                        Locale.US,
                        "%d. [%s] %s (~$%.0f potential savings)",
                        idx + 1,
                        q.reason.name,
                        q.subject,
                        q.impactDollars,
                    ),
                )
            }
        }
        return sb.toString()
    }

    fun generateSecondOpinionPdf(
        context: Context,
        estimate: RepairEstimate,
        summary: QuoteAuditSummary,
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "shopfair-comparison-${System.currentTimeMillis()}.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(612, 792, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val headerPaint = Paint().apply {
            color = Color.rgb(20, 21, 24)
            textSize = 18f
            isFakeBoldText = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(154, 78, 0)
            textSize = 12f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(38, 41, 48)
            textSize = 10.5f
        }
        val dividerPaint = Paint().apply {
            color = Color.rgb(217, 119, 6)
            strokeWidth = 2f
        }

        var y = 48f
        canvas.drawText("ShopFair — Second-Opinion Repair Estimate Sheet", 40f, y, headerPaint)
        y += 18f
        canvas.drawText(
            "Vehicle: ${estimate.vehicleLabel}  |  Quoted Shop: ${estimate.shopName}",
            40f,
            y,
            subPaint,
        )
        y += 10f
        canvas.drawLine(40f, y, 572f, y, dividerPaint)
        y += 20f

        canvas.drawText(
            String.format(
                Locale.US,
                "Quoted Total: $%.2f   |   Fair Benchmark Range: $%.0f - $%.0f   |   Fairness Score: %d/100",
                summary.grandTotal,
                summary.fairEstimateLow,
                summary.fairEstimateHigh,
                summary.fairnessScore,
            ),
            40f,
            y,
            bodyPaint,
        )
        y += 16f
        canvas.drawText(
            String.format(
                Locale.US,
                "Labor: %.1f hrs @ $%.0f/hr ($%.2f)   |   Parts: $%.2f (%.2fx markup)   |   Supplies: $%.2f",
                summary.totalLaborHoursCharged,
                estimate.parameters.shopHourlyRate,
                summary.totalLaborCost,
                summary.totalPartsCost,
                summary.partsMarkupMultiplier,
                summary.shopSuppliesCharged,
            ),
            40f,
            y,
            bodyPaint,
        )
        y += 24f

        canvas.drawText("Requested Repair Scope (For Competing Bid)", 40f, y, subPaint)
        y += 16f
        for (audit in summary.lineAudits.take(14)) {
            val rowText = String.format(
                Locale.US,
                "• %-36s | Charged: %.1fh (Book: %.1f-%.1fh) | Parts: $%.0f",
                audit.description.take(36),
                audit.chargedHours,
                audit.benchmarkHoursLow,
                audit.benchmarkHoursHigh,
                audit.partQuoted,
            )
            canvas.drawText(rowText, 44f, y, bodyPaint)
            y += 15f
        }

        if (summary.overlapFindings.isNotEmpty()) {
            y += 10f
            canvas.drawText("Shared-Assembly Labor Overlaps Flagged", 40f, y, subPaint)
            y += 16f
            for (ov in summary.overlapFindings.take(4)) {
                canvas.drawText(
                    String.format(
                        Locale.US,
                        "• %s + %s (~%.1fh overlap / $%.0f)",
                        ov.primaryJobName.take(28),
                        ov.secondaryJobName.take(28),
                        ov.redundantHours,
                        ov.estimatedSavings,
                    ),
                    44f,
                    y,
                    bodyPaint,
                )
                y += 15f
            }
        }

        doc.finishPage(page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }

    private fun splitCsvRow(row: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < row.length) {
            val c = row[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < row.length && row[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
