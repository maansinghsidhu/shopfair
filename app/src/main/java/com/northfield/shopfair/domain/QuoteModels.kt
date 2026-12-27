package com.northfield.shopfair.domain

import kotlinx.serialization.Serializable

@Serializable
enum class PartType {
    OEM,
    AFTERMARKET,
    REMAN,
}

@Serializable
enum class JobCategory {
    BRAKES,
    ENGINE_TIMING,
    ELECTRICAL,
    SUSPENSION,
    COOLING_AC,
    DRIVETRAIN,
    EXHAUST_FUEL,
    MAINTENANCE,
}

@Serializable
enum class AssemblyGroup {
    NONE,
    FRONT_BRAKE_CORNER,
    REAR_BRAKE_CORNER,
    TIMING_COVER_BELT,
    FRONT_STRUT_KNUCKLE,
    REAR_SUSPENSION_HUB,
    CLUTCH_FLYWHEEL,
    VALVE_COVER_IGNITION,
    AC_COMPRESSOR_LOOP,
    COOLING_RADIATOR_THERMOSTAT,
    SERPENTINE_ACCESSORY_DRIVE,
    STEERING_RACK_TIE_ROD,
}

@Serializable
enum class RegionalRateProfile(
    val defaultRate: Double,
    val benchmarkRate: Double,
    val typicalSuppliesCap: Double,
) {
    INDEPENDENT(defaultRate = 135.0, benchmarkRate = 130.0, typicalSuppliesCap = 55.0),
    DEALER(defaultRate = 195.0, benchmarkRate = 175.0, typicalSuppliesCap = 75.0),
    NATIONAL_CHAIN(defaultRate = 155.0, benchmarkRate = 140.0, typicalSuppliesCap = 60.0),
    RURAL_CUSTOM(defaultRate = 105.0, benchmarkRate = 105.0, typicalSuppliesCap = 40.0),
}

enum class FairnessRating {
    FAIR,
    ELEVATED,
    HIGH,
}

enum class QuoteVerdict {
    FAIR,
    SLIGHTLY_HIGH,
    OVERPRICED,
}

@Serializable
data class FlatRateJob(
    val id: String,
    val name: String,
    val category: JobCategory,
    val standardHoursLow: Double,
    val standardHoursHigh: Double,
    val oemPartTypicalLow: Double,
    val oemPartTypicalHigh: Double,
    val aftermarketPartRatio: Double,
    val assemblyGroup: AssemblyGroup = AssemblyGroup.NONE,
    val keywords: List<String> = emptyList(),
    val notes: String = "",
)

@Serializable
data class EstimateLineItem(
    val id: String,
    val description: String,
    val category: JobCategory = JobCategory.MAINTENANCE,
    val laborHoursCharged: Double,
    val partCostQuoted: Double,
    val partWholesaleRef: Double? = null,
    val partType: PartType = PartType.OEM,
    val flatRateJobId: String? = null,
    val notes: String = "",
)

@Serializable
data class ShopParameters(
    val shopHourlyRate: Double = 145.0,
    val regionalBenchmarkRate: Double = 130.0,
    val shopSuppliesPercent: Double = 6.0,
    val shopSuppliesCap: Double = 55.0,
    val hazmatFee: Double = 12.0,
    val taxRatePercent: Double = 8.0,
    val applyTaxToLabor: Boolean = false,
    val regionProfile: RegionalRateProfile = RegionalRateProfile.INDEPENDENT,
)

@Serializable
data class RepairEstimate(
    val id: String,
    val title: String,
    val vehicleLabel: String,
    val shopName: String,
    val parameters: ShopParameters,
    val lines: List<EstimateLineItem>,
    val updatedAtMillis: Long = 0L,
)

data class LineAuditResult(
    val lineId: String,
    val description: String,
    val matchedJobName: String?,
    val category: JobCategory,
    val chargedHours: Double,
    val benchmarkHoursLow: Double,
    val benchmarkHoursHigh: Double,
    val laborVarianceHours: Double,
    val laborFairness: FairnessRating,
    val partQuoted: Double,
    val estimatedWholesale: Double,
    val markupRatio: Double,
    val partsFairness: FairnessRating,
    val suggestedAftermarketPartCost: Double,
    val effectiveLineTotal: Double,
)

data class OverlapFinding(
    val assemblyGroup: AssemblyGroup,
    val primaryJobName: String,
    val secondaryJobName: String,
    val redundantHours: Double,
    val estimatedSavings: Double,
)

enum class QuestionReason {
    OVERLAP_LABOR,
    ELEVATED_HOURS,
    HIGH_PARTS_MARKUP,
    OEM_TO_AFTERMARKET,
    SUPPLIES_CAP,
    SHOP_RATE_BENCHMARK,
}

data class AdvisorQuestion(
    val id: String,
    val reason: QuestionReason,
    val subject: String,
    val impactDollars: Double,
    val secondaryValue: Double = 0.0,
)

data class QuoteAuditSummary(
    val totalLaborHoursCharged: Double,
    val totalLaborHoursBenchmarkLow: Double,
    val totalLaborHoursBenchmarkHigh: Double,
    val totalLaborCost: Double,
    val totalPartsCost: Double,
    val shopSuppliesCharged: Double,
    val shopSuppliesCapped: Double,
    val hazmatFee: Double,
    val taxAmount: Double,
    val grandTotal: Double,
    val fairEstimateLow: Double,
    val fairEstimateHigh: Double,
    val potentialOvercharge: Double,
    val fairnessScore: Int,
    val laborRating: FairnessRating,
    val partsMarkupMultiplier: Double,
    val oemVsAftermarketSavings: Double,
    val lineAudits: List<LineAuditResult>,
    val overlapFindings: List<OverlapFinding>,
    val advisorQuestions: List<AdvisorQuestion>,
    val verdict: QuoteVerdict,
)

data class ShopComparisonEntry(
    val label: String,
    val profile: RegionalRateProfile,
    val hourlyRate: Double,
    val grandTotal: Double,
    val fairnessScore: Int,
    val potentialSavingsVsQuoted: Double,
)

@Serializable
data class ScannedLineDraft(
    val description: String,
    val category: String = "MAINTENANCE",
    val laborHours: Double,
    val partCost: Double,
    val partType: String = "OEM",
)

@Serializable
data class AiEstimateScanPayload(
    val shopName: String = "",
    val vehicleLabel: String = "",
    val shopHourlyRate: Double = 145.0,
    val shopSuppliesPercent: Double = 6.0,
    val hazmatFee: Double = 10.0,
    val lines: List<ScannedLineDraft> = emptyList(),
    val flaggedNotes: List<String> = emptyList(),
    val isOfflinePreview: Boolean = false,
)
