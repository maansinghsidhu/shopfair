package com.northfield.shopfair.data

import android.content.Context
import com.northfield.shopfair.data.local.EstimateDao
import com.northfield.shopfair.data.local.UserPreferencesRepository
import com.northfield.shopfair.data.local.toDomain
import com.northfield.shopfair.data.local.toEntity
import com.northfield.shopfair.domain.EstimateLineItem
import com.northfield.shopfair.domain.JobCategory
import com.northfield.shopfair.domain.PartType
import com.northfield.shopfair.domain.QuoteFairnessEngine
import com.northfield.shopfair.domain.RegionalRateProfile
import com.northfield.shopfair.domain.RepairEstimate
import com.northfield.shopfair.domain.ShopParameters
import com.northfield.shopfair.widget.ShopFairGlanceWidget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class EstimateRepository(
    private val context: Context,
    private val dao: EstimateDao,
    private val preferences: UserPreferencesRepository,
) {
    val estimatesFlow: Flow<List<RepairEstimate>> = dao.observeAllEstimatesWithLines().map { list ->
        list.map { item -> item.estimate.toDomain(item.lines) }
    }

    suspend fun ensureSeededIfEmpty() {
        if (dao.countEstimates() > 0) return
        val now = System.currentTimeMillis()
        val brakeSample = buildBrakeCheckSample(now)
        val timingSample = buildTimingBeltSample(now - 60_000L)
        saveEstimate(brakeSample, updateWidget = true)
        saveEstimate(timingSample, updateWidget = false)
        preferences.setLastSelectedEstimateId(brakeSample.id)
    }

    suspend fun saveEstimate(estimate: RepairEstimate, updateWidget: Boolean = true) {
        val stamped = estimate.copy(updatedAtMillis = System.currentTimeMillis())
        dao.saveEstimateWithLines(
            estimate = stamped.toEntity(),
            lines = stamped.lines.mapIndexed { idx, line -> line.toEntity(stamped.id, idx) },
        )
        if (updateWidget) {
            val summary = QuoteFairnessEngine.auditQuote(stamped)
            preferences.updateWidgetSnapshot(
                vehicleLabel = stamped.vehicleLabel,
                grandTotal = summary.grandTotal,
                fairnessScore = summary.fairnessScore,
                potentialSavings = summary.potentialOvercharge,
            )
            runCatching { ShopFairGlanceWidget.notifyDataUpdated(context) }
        }
    }

    suspend fun deleteEstimate(estimateId: String) {
        dao.deleteEstimateById(estimateId)
    }

    suspend fun getAllEstimates(): List<RepairEstimate> {
        return dao.getAllEstimatesWithLines().map { it.estimate.toDomain(it.lines) }
    }

    companion object {
        fun buildBrakeCheckSample(timestamp: Long = System.currentTimeMillis()): RepairEstimate {
            return RepairEstimate(
                id = "est_brake_sample",
                title = "Front Brake & Caliper Check",
                vehicleLabel = "2019 Honda Accord EX-L",
                shopName = "Metro Service Center",
                parameters = ShopParameters(
                    shopHourlyRate = 165.0,
                    regionalBenchmarkRate = 130.0,
                    shopSuppliesPercent = 8.0,
                    shopSuppliesCap = 55.0,
                    hazmatFee = 15.0,
                    taxRatePercent = 8.0,
                    regionProfile = RegionalRateProfile.INDEPENDENT,
                ),
                lines = listOf(
                    EstimateLineItem(
                        id = "ln_brk_pads",
                        description = "Front Brake Pads Replacement",
                        category = JobCategory.BRAKES,
                        laborHoursCharged = 1.6,
                        partCostQuoted = 175.0,
                        partType = PartType.OEM,
                        flatRateJobId = "brk_front_pads",
                    ),
                    EstimateLineItem(
                        id = "ln_brk_rotors",
                        description = "Front Brake Rotors Replacement (Pair)",
                        category = JobCategory.BRAKES,
                        laborHoursCharged = 1.5,
                        partCostQuoted = 340.0,
                        partType = PartType.OEM,
                        flatRateJobId = "brk_front_rotors",
                    ),
                    EstimateLineItem(
                        id = "ln_brk_flush",
                        description = "Brake Fluid Flush & Bleed",
                        category = JobCategory.BRAKES,
                        laborHoursCharged = 0.8,
                        partCostQuoted = 38.0,
                        partType = PartType.OEM,
                        flatRateJobId = "brk_fluid_flush",
                    ),
                ),
                updatedAtMillis = timestamp,
            )
        }

        fun buildTimingBeltSample(timestamp: Long = System.currentTimeMillis()): RepairEstimate {
            return RepairEstimate(
                id = "est_timing_sample",
                title = "100k Timing & Water Pump",
                vehicleLabel = "2020 Subaru Outback",
                shopName = "Valley Dealer Service",
                parameters = ShopParameters(
                    shopHourlyRate = 195.0,
                    regionalBenchmarkRate = 175.0,
                    shopSuppliesPercent = 6.0,
                    shopSuppliesCap = 75.0,
                    hazmatFee = 18.0,
                    taxRatePercent = 8.0,
                    regionProfile = RegionalRateProfile.DEALER,
                ),
                lines = listOf(
                    EstimateLineItem(
                        id = "ln_timing_belt",
                        description = "Timing Belt Kit Replacement",
                        category = JobCategory.ENGINE_TIMING,
                        laborHoursCharged = 4.6,
                        partCostQuoted = 320.0,
                        partType = PartType.OEM,
                        flatRateJobId = "eng_timing_belt",
                    ),
                    EstimateLineItem(
                        id = "ln_water_pump",
                        description = "Water Pump (Timing-Driven)",
                        category = JobCategory.ENGINE_TIMING,
                        laborHoursCharged = 3.2,
                        partCostQuoted = 195.0,
                        partType = PartType.OEM,
                        flatRateJobId = "eng_water_pump_timing",
                    ),
                ),
                updatedAtMillis = timestamp,
            )
        }
    }
}
