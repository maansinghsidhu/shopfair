package com.northfield.shopfair.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object QuoteFairnessEngine {

    private const val DEFAULT_WHOLESALE_BASELINE_DIVISOR = 1.45
    private const val ELEVATED_MARKUP_THRESHOLD = 1.75
    private const val HIGH_MARKUP_THRESHOLD = 2.15
    private const val REMAN_SAVINGS_RATIO = 0.62

    fun auditQuote(estimate: RepairEstimate): QuoteAuditSummary {
        val params = estimate.parameters
        val safeRate = params.shopHourlyRate.coerceIn(40.0, 450.0)
        val safeBenchmarkRate = params.regionalBenchmarkRate.coerceIn(40.0, 400.0)
        val safeSuppliesPct = params.shopSuppliesPercent.coerceIn(0.0, 35.0)
        val safeSuppliesCap = params.shopSuppliesCap.coerceAtLeast(0.0)
        val safeHazmat = params.hazmatFee.coerceAtLeast(0.0)
        val safeTaxPct = params.taxRatePercent.coerceIn(0.0, 20.0)

        val matchedJobs = mutableListOf<Pair<EstimateLineItem, FlatRateJob?>>()
        val lineAudits = estimate.lines.map { line ->
            val matchedJob = FlatRateCatalog.findById(line.flatRateJobId)
                ?: FlatRateCatalog.matchLineDescription(line.description, line.category)
            matchedJobs.add(line to matchedJob)

            val chargedHours = line.laborHoursCharged.coerceAtLeast(0.0)
            val benchLow = matchedJob?.standardHoursLow ?: (chargedHours * 0.85).coerceAtLeast(0.2)
            val benchHigh = matchedJob?.standardHoursHigh ?: (chargedHours * 1.10).coerceAtLeast(benchLow)
            val varianceHours = (chargedHours - benchHigh).coerceAtLeast(0.0)

            val laborFairness = when {
                chargedHours <= benchHigh * 1.10 + 0.15 -> FairnessRating.FAIR
                chargedHours <= benchHigh * 1.35 + 0.25 -> FairnessRating.ELEVATED
                else -> FairnessRating.HIGH
            }

            val partQuoted = line.partCostQuoted.coerceAtLeast(0.0)
            val estWholesale = resolveWholesaleReference(line, matchedJob, partQuoted)
            val markupRatio = if (estWholesale > 0.5 && partQuoted > 0.0) {
                (partQuoted / estWholesale).coerceIn(0.8, 5.0)
            } else {
                1.0
            }

            val partsFairness = when {
                partQuoted <= 0.0 -> FairnessRating.FAIR
                markupRatio <= ELEVATED_MARKUP_THRESHOLD -> FairnessRating.FAIR
                markupRatio <= HIGH_MARKUP_THRESHOLD -> FairnessRating.ELEVATED
                else -> FairnessRating.HIGH
            }

            val aftermarketCost = if (partQuoted > 0.0) {
                val ratio = matchedJob?.aftermarketPartRatio ?: 0.58
                when (line.partType) {
                    PartType.OEM -> (partQuoted * ratio).roundToCents()
                    PartType.REMAN -> (partQuoted * 0.90).roundToCents()
                    PartType.AFTERMARKET -> partQuoted
                }
            } else {
                0.0
            }

            val lineTotal = (chargedHours * safeRate) + partQuoted
            LineAuditResult(
                lineId = line.id,
                description = line.description,
                matchedJobName = matchedJob?.name,
                category = matchedJob?.category ?: line.category,
                chargedHours = chargedHours,
                benchmarkHoursLow = benchLow,
                benchmarkHoursHigh = benchHigh,
                laborVarianceHours = varianceHours,
                laborFairness = laborFairness,
                partQuoted = partQuoted,
                estimatedWholesale = estWholesale,
                markupRatio = markupRatio,
                partsFairness = partsFairness,
                suggestedAftermarketPartCost = aftermarketCost,
                effectiveLineTotal = lineTotal.roundToCents(),
            )
        }

        val overlapFindings = detectOverlappingLabor(matchedJobs, safeRate)
        val overlapHoursTotal = overlapFindings.sumOf { it.redundantHours }
        val overlapSavingsTotal = overlapFindings.sumOf { it.estimatedSavings }

        val totalHoursCharged = lineAudits.sumOf { it.chargedHours }
        val totalBenchLow = (lineAudits.sumOf { it.benchmarkHoursLow } - overlapHoursTotal * 0.7)
            .coerceAtLeast(0.0)
        val totalBenchHigh = (lineAudits.sumOf { it.benchmarkHoursHigh } - overlapHoursTotal * 0.5)
            .coerceAtLeast(totalBenchLow)

        val totalLaborCost = (totalHoursCharged * safeRate).roundToCents()
        val totalPartsCost = lineAudits.sumOf { it.partQuoted }.roundToCents()
        val totalWholesaleCost = lineAudits.sumOf { it.estimatedWholesale }.roundToCents()

        val rawSupplies = (totalLaborCost * (safeSuppliesPct / 100.0)).roundToCents()
        val cappedSupplies = if (safeSuppliesCap > 0.0) min(rawSupplies, safeSuppliesCap) else rawSupplies
        val suppliesOverCap = (rawSupplies - cappedSupplies).coerceAtLeast(0.0)

        val taxableBase = if (params.applyTaxToLabor) {
            totalLaborCost + totalPartsCost + rawSupplies + safeHazmat
        } else {
            totalPartsCost
        }
        val taxAmount = (taxableBase * (safeTaxPct / 100.0)).roundToCents()
        val grandTotal = (totalLaborCost + totalPartsCost + rawSupplies + safeHazmat + taxAmount).roundToCents()

        val fairLaborLow = totalBenchLow * safeBenchmarkRate
        val fairLaborHigh = totalBenchHigh * (safeBenchmarkRate * 1.12)
        val fairPartsLow = totalWholesaleCost * 1.25
        val fairPartsHigh = totalWholesaleCost * 1.55
        val fairSupplies = min(fairLaborHigh * 0.05, safeSuppliesCap.coerceAtLeast(45.0))
        val fairTaxLow = (fairPartsLow * (safeTaxPct / 100.0))
        val fairTaxHigh = (fairPartsHigh * (safeTaxPct / 100.0))

        val fairEstimateLow = (fairLaborLow + fairPartsLow + safeHazmat + fairTaxLow).roundToCents()
        val fairEstimateHigh = (fairLaborHigh + fairPartsHigh + fairSupplies + safeHazmat + fairTaxHigh).roundToCents()

        val oemSavings = lineAudits.sumOf { audit ->
            if (audit.partQuoted > audit.suggestedAftermarketPartCost) {
                audit.partQuoted - audit.suggestedAftermarketPartCost
            } else {
                0.0
            }
        }.roundToCents()

        val partsMarkupMultiplier = if (totalWholesaleCost > 1.0 && totalPartsCost > 0.0) {
            (totalPartsCost / totalWholesaleCost).coerceIn(0.8, 5.0)
        } else {
            1.0
        }

        val potentialOvercharge = max(0.0, grandTotal - fairEstimateHigh).roundToCents()

        val score = computeFairnessScore(
            totalHoursCharged = totalHoursCharged,
            totalBenchHigh = totalBenchHigh,
            safeRate = safeRate,
            safeBenchmarkRate = safeBenchmarkRate,
            partsMarkupMultiplier = partsMarkupMultiplier,
            overlapHours = overlapHoursTotal,
            suppliesOverCap = suppliesOverCap,
            hasLines = estimate.lines.isNotEmpty(),
        )

        val laborRating = when {
            totalHoursCharged <= totalBenchHigh * 1.08 + 0.2 &&
                safeRate <= safeBenchmarkRate * 1.18 -> FairnessRating.FAIR
            totalHoursCharged <= totalBenchHigh * 1.30 + 0.4 &&
                safeRate <= safeBenchmarkRate * 1.38 -> FairnessRating.ELEVATED
            else -> FairnessRating.HIGH
        }

        val verdict = when {
            score >= 76 -> QuoteVerdict.FAIR
            score >= 52 -> QuoteVerdict.SLIGHTLY_HIGH
            else -> QuoteVerdict.OVERPRICED
        }

        val questions = buildAdvisorQuestions(
            lineAudits = lineAudits,
            overlapFindings = overlapFindings,
            oemSavings = oemSavings,
            suppliesOverCap = suppliesOverCap,
            safeRate = safeRate,
            safeBenchmarkRate = safeBenchmarkRate,
            totalHoursCharged = totalHoursCharged,
        )

        return QuoteAuditSummary(
            totalLaborHoursCharged = totalHoursCharged.roundToTenth(),
            totalLaborHoursBenchmarkLow = totalBenchLow.roundToTenth(),
            totalLaborHoursBenchmarkHigh = totalBenchHigh.roundToTenth(),
            totalLaborCost = totalLaborCost,
            totalPartsCost = totalPartsCost,
            shopSuppliesCharged = rawSupplies,
            shopSuppliesCapped = cappedSupplies,
            hazmatFee = safeHazmat,
            taxAmount = taxAmount,
            grandTotal = grandTotal,
            fairEstimateLow = fairEstimateLow,
            fairEstimateHigh = fairEstimateHigh,
            potentialOvercharge = potentialOvercharge,
            fairnessScore = score,
            laborRating = laborRating,
            partsMarkupMultiplier = partsMarkupMultiplier.roundToCents(),
            oemVsAftermarketSavings = oemSavings,
            lineAudits = lineAudits,
            overlapFindings = overlapFindings,
            advisorQuestions = questions,
            verdict = verdict,
        )
    }

    fun applyPartTypeToEstimate(estimate: RepairEstimate, targetType: PartType): RepairEstimate {
        val updatedLines = estimate.lines.map { line ->
            if (line.partType == targetType || line.partCostQuoted <= 0.0) {
                line
            } else {
                val job = FlatRateCatalog.findById(line.flatRateJobId)
                    ?: FlatRateCatalog.matchLineDescription(line.description, line.category)
                val oemApprox = when (line.partType) {
                    PartType.OEM -> line.partCostQuoted
                    PartType.AFTERMARKET -> line.partCostQuoted / (job?.aftermarketPartRatio ?: 0.58)
                    PartType.REMAN -> line.partCostQuoted / REMAN_SAVINGS_RATIO
                }
                val converted = when (targetType) {
                    PartType.OEM -> oemApprox
                    PartType.AFTERMARKET -> oemApprox * (job?.aftermarketPartRatio ?: 0.58)
                    PartType.REMAN -> oemApprox * REMAN_SAVINGS_RATIO
                }
                line.copy(
                    partType = targetType,
                    partCostQuoted = converted.roundToCents(),
                )
            }
        }
        return estimate.copy(lines = updatedLines)
    }

    fun buildShopComparisonMatrix(estimate: RepairEstimate): List<ShopComparisonEntry> {
        val currentSummary = auditQuote(estimate)
        return RegionalRateProfile.entries.map { profile ->
            val adjusted = estimate.copy(
                parameters = estimate.parameters.copy(
                    shopHourlyRate = profile.defaultRate,
                    regionalBenchmarkRate = profile.benchmarkRate,
                    shopSuppliesCap = profile.typicalSuppliesCap,
                    regionProfile = profile,
                ),
            )
            val profileSummary = auditQuote(adjusted)
            ShopComparisonEntry(
                label = profile.name,
                profile = profile,
                hourlyRate = profile.defaultRate,
                grandTotal = profileSummary.grandTotal,
                fairnessScore = profileSummary.fairnessScore,
                potentialSavingsVsQuoted = (currentSummary.grandTotal - profileSummary.grandTotal).roundToCents(),
            )
        }
    }

    private fun resolveWholesaleReference(
        line: EstimateLineItem,
        matchedJob: FlatRateJob?,
        partQuoted: Double,
    ): Double {
        if (partQuoted <= 0.0) return 0.0
        line.partWholesaleRef?.takeIf { it > 0.0 }?.let { return it }
        if (matchedJob != null && matchedJob.oemPartTypicalHigh > 0.0) {
            val midOem = (matchedJob.oemPartTypicalLow + matchedJob.oemPartTypicalHigh) / 2.0
            val baseWholesale = when (line.partType) {
                PartType.OEM -> midOem * 0.72
                PartType.AFTERMARKET -> midOem * matchedJob.aftermarketPartRatio * 0.70
                PartType.REMAN -> midOem * REMAN_SAVINGS_RATIO * 0.70
            }
            return baseWholesale.coerceAtLeast(10.0).roundToCents()
        }
        return (partQuoted / DEFAULT_WHOLESALE_BASELINE_DIVISOR).roundToCents()
    }

    private fun detectOverlappingLabor(
        matchedJobs: List<Pair<EstimateLineItem, FlatRateJob?>>,
        shopRate: Double,
    ): List<OverlapFinding> {
        val grouped = matchedJobs
            .mapNotNull { (line, job) ->
                val group = job?.assemblyGroup ?: inferAssemblyGroup(line.description)
                if (group == AssemblyGroup.NONE || line.laborHoursCharged <= 0.0) null else group to line
            }
            .groupBy({ it.first }, { it.second })

        val findings = mutableListOf<OverlapFinding>()
        for ((group, linesInGroup) in grouped) {
            if (linesInGroup.size < 2) continue
            val sorted = linesInGroup.sortedByDescending { it.laborHoursCharged }
            val primary = sorted.first()
            for (secondary in sorted.drop(1)) {
                val overlapFactor = when (group) {
                    AssemblyGroup.TIMING_COVER_BELT, AssemblyGroup.CLUTCH_FLYWHEEL -> 0.55
                    AssemblyGroup.FRONT_BRAKE_CORNER, AssemblyGroup.REAR_BRAKE_CORNER -> 0.45
                    AssemblyGroup.FRONT_STRUT_KNUCKLE, AssemblyGroup.REAR_SUSPENSION_HUB -> 0.40
                    else -> 0.35
                }
                val redundantHours = (secondary.laborHoursCharged * overlapFactor).roundToTenth()
                if (redundantHours >= 0.2) {
                    findings.add(
                        OverlapFinding(
                            assemblyGroup = group,
                            primaryJobName = primary.description,
                            secondaryJobName = secondary.description,
                            redundantHours = redundantHours,
                            estimatedSavings = (redundantHours * shopRate).roundToCents(),
                        ),
                    )
                }
            }
        }
        return findings
    }

    private fun inferAssemblyGroup(description: String): AssemblyGroup {
        val lower = description.lowercase()
        return when {
            lower.contains("front") &&
                (lower.contains("pad") || lower.contains("rotor") || lower.contains("caliper")) ->
                AssemblyGroup.FRONT_BRAKE_CORNER
            lower.contains("rear") &&
                (lower.contains("pad") || lower.contains("rotor") || lower.contains("caliper")) ->
                AssemblyGroup.REAR_BRAKE_CORNER
            lower.contains("timing") || lower.contains("water pump") ->
                AssemblyGroup.TIMING_COVER_BELT
            lower.contains("strut") || lower.contains("control arm") || lower.contains("wheel bearing") ->
                AssemblyGroup.FRONT_STRUT_KNUCKLE
            lower.contains("clutch") || lower.contains("flywheel") || lower.contains("rear main") ->
                AssemblyGroup.CLUTCH_FLYWHEEL
            lower.contains("valve cover") || lower.contains("spark plug") || lower.contains("coil") ->
                AssemblyGroup.VALVE_COVER_IGNITION
            else -> AssemblyGroup.NONE
        }
    }

    private fun computeFairnessScore(
        totalHoursCharged: Double,
        totalBenchHigh: Double,
        safeRate: Double,
        safeBenchmarkRate: Double,
        partsMarkupMultiplier: Double,
        overlapHours: Double,
        suppliesOverCap: Double,
        hasLines: Boolean,
    ): Int {
        if (!hasLines) return 100
        var penalty = 0.0
        if (totalBenchHigh > 0.0 && totalHoursCharged > totalBenchHigh) {
            val excessPct = ((totalHoursCharged - totalBenchHigh) / totalBenchHigh).coerceIn(0.0, 1.5)
            penalty += excessPct * 38.0
        }
        if (safeRate > safeBenchmarkRate) {
            val rateExcess = ((safeRate - safeBenchmarkRate) / safeBenchmarkRate).coerceIn(0.0, 1.2)
            penalty += rateExcess * 24.0
        }
        if (partsMarkupMultiplier > 1.65) {
            penalty += ((partsMarkupMultiplier - 1.65) * 22.0).coerceAtMost(28.0)
        }
        if (overlapHours > 0.0) {
            penalty += (overlapHours * 11.0).coerceAtMost(22.0)
        }
        if (suppliesOverCap > 0.0) {
            penalty += min(8.0, suppliesOverCap / 10.0)
        }
        return (100.0 - penalty).roundToInt().coerceIn(8, 100)
    }

    private fun buildAdvisorQuestions(
        lineAudits: List<LineAuditResult>,
        overlapFindings: List<OverlapFinding>,
        oemSavings: Double,
        suppliesOverCap: Double,
        safeRate: Double,
        safeBenchmarkRate: Double,
        totalHoursCharged: Double,
    ): List<AdvisorQuestion> {
        val questions = mutableListOf<AdvisorQuestion>()

        overlapFindings.forEachIndexed { idx, overlap ->
            questions.add(
                AdvisorQuestion(
                    id = "q_overlap_$idx",
                    reason = QuestionReason.OVERLAP_LABOR,
                    subject = "${overlap.primaryJobName} + ${overlap.secondaryJobName}",
                    impactDollars = overlap.estimatedSavings,
                    secondaryValue = overlap.redundantHours,
                ),
            )
        }

        lineAudits.filter { it.laborVarianceHours >= 0.3 }.forEachIndexed { idx, line ->
            questions.add(
                AdvisorQuestion(
                    id = "q_hours_$idx",
                    reason = QuestionReason.ELEVATED_HOURS,
                    subject = line.description,
                    impactDollars = (line.laborVarianceHours * safeRate).roundToCents(),
                    secondaryValue = line.benchmarkHoursHigh,
                ),
            )
        }

        lineAudits
            .filter { it.partsFairness != FairnessRating.FAIR && it.partQuoted > 0.0 }
            .forEachIndexed { idx, line ->
            val fairPartMax = (line.estimatedWholesale * 1.55).roundToCents()
            val delta = (line.partQuoted - fairPartMax).coerceAtLeast(0.0).roundToCents()
            if (delta >= 15.0) {
                questions.add(
                    AdvisorQuestion(
                        id = "q_markup_$idx",
                        reason = QuestionReason.HIGH_PARTS_MARKUP,
                        subject = line.description,
                        impactDollars = delta,
                        secondaryValue = line.markupRatio,
                    ),
                )
            }
        }

        if (oemSavings >= 35.0) {
            questions.add(
                AdvisorQuestion(
                    id = "q_oem_aftermarket",
                    reason = QuestionReason.OEM_TO_AFTERMARKET,
                    subject = "CAPA / OEM-Grade Aftermarket Parts",
                    impactDollars = oemSavings,
                ),
            )
        }

        if (suppliesOverCap >= 8.0) {
            questions.add(
                AdvisorQuestion(
                    id = "q_supplies_cap",
                    reason = QuestionReason.SUPPLIES_CAP,
                    subject = "Shop Supplies Cap",
                    impactDollars = suppliesOverCap.roundToCents(),
                ),
            )
        }

        if (safeRate > safeBenchmarkRate * 1.18 && totalHoursCharged > 0.0) {
            questions.add(
                AdvisorQuestion(
                    id = "q_shop_rate",
                    reason = QuestionReason.SHOP_RATE_BENCHMARK,
                    subject = "Shop Hourly Rate",
                    impactDollars = ((safeRate - safeBenchmarkRate) * totalHoursCharged).roundToCents(),
                    secondaryValue = safeRate,
                ),
            )
        }

        return questions.sortedByDescending { it.impactDollars }
    }

    private fun Double.roundToCents(): Double = (this * 100.0).roundToInt() / 100.0
    private fun Double.roundToTenth(): Double = (this * 10.0).roundToInt() / 10.0
}
