package com.northfield.shopfair.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.northfield.shopfair.domain.EstimateLineItem
import com.northfield.shopfair.domain.JobCategory
import com.northfield.shopfair.domain.PartType
import com.northfield.shopfair.domain.RegionalRateProfile
import com.northfield.shopfair.domain.RepairEstimate
import com.northfield.shopfair.domain.ShopParameters

@Entity(tableName = "estimates")
data class EstimateEntity(
    @PrimaryKey val id: String,
    val title: String,
    val vehicleLabel: String,
    val shopName: String,
    val shopHourlyRate: Double,
    val regionalBenchmarkRate: Double,
    val shopSuppliesPercent: Double,
    val shopSuppliesCap: Double,
    val hazmatFee: Double,
    val taxRatePercent: Double,
    val applyTaxToLabor: Boolean,
    val regionProfileName: String,
    val updatedAtMillis: Long,
)

@Entity(
    tableName = "estimate_lines",
    foreignKeys = [
        ForeignKey(
            entity = EstimateEntity::class,
            parentColumns = ["id"],
            childColumns = ["estimateId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["estimateId"])],
)
data class EstimateLineEntity(
    @PrimaryKey val id: String,
    val estimateId: String,
    val sortOrder: Int,
    val description: String,
    val categoryName: String,
    val laborHoursCharged: Double,
    val partCostQuoted: Double,
    val partWholesaleRef: Double?,
    val partTypeName: String,
    val flatRateJobId: String?,
    val notes: String,
)

fun EstimateEntity.toDomain(lines: List<EstimateLineEntity>): RepairEstimate {
    val profile = RegionalRateProfile.entries.firstOrNull { it.name == regionProfileName }
        ?: RegionalRateProfile.INDEPENDENT
    return RepairEstimate(
        id = id,
        title = title,
        vehicleLabel = vehicleLabel,
        shopName = shopName,
        parameters = ShopParameters(
            shopHourlyRate = shopHourlyRate,
            regionalBenchmarkRate = regionalBenchmarkRate,
            shopSuppliesPercent = shopSuppliesPercent,
            shopSuppliesCap = shopSuppliesCap,
            hazmatFee = hazmatFee,
            taxRatePercent = taxRatePercent,
            applyTaxToLabor = applyTaxToLabor,
            regionProfile = profile,
        ),
        lines = lines.sortedBy { it.sortOrder }.map { it.toDomain() },
        updatedAtMillis = updatedAtMillis,
    )
}

fun EstimateLineEntity.toDomain(): EstimateLineItem = EstimateLineItem(
    id = id,
    description = description,
    category = JobCategory.entries.firstOrNull { it.name == categoryName } ?: JobCategory.MAINTENANCE,
    laborHoursCharged = laborHoursCharged,
    partCostQuoted = partCostQuoted,
    partWholesaleRef = partWholesaleRef,
    partType = PartType.entries.firstOrNull { it.name == partTypeName } ?: PartType.OEM,
    flatRateJobId = flatRateJobId,
    notes = notes,
)

fun RepairEstimate.toEntity(): EstimateEntity = EstimateEntity(
    id = id,
    title = title,
    vehicleLabel = vehicleLabel,
    shopName = shopName,
    shopHourlyRate = parameters.shopHourlyRate,
    regionalBenchmarkRate = parameters.regionalBenchmarkRate,
    shopSuppliesPercent = parameters.shopSuppliesPercent,
    shopSuppliesCap = parameters.shopSuppliesCap,
    hazmatFee = parameters.hazmatFee,
    taxRatePercent = parameters.taxRatePercent,
    applyTaxToLabor = parameters.applyTaxToLabor,
    regionProfileName = parameters.regionProfile.name,
    updatedAtMillis = updatedAtMillis,
)

fun EstimateLineItem.toEntity(estimateId: String, sortOrder: Int): EstimateLineEntity = EstimateLineEntity(
    id = id,
    estimateId = estimateId,
    sortOrder = sortOrder,
    description = description,
    categoryName = category.name,
    laborHoursCharged = laborHoursCharged,
    partCostQuoted = partCostQuoted,
    partWholesaleRef = partWholesaleRef,
    partTypeName = partType.name,
    flatRateJobId = flatRateJobId,
    notes = notes,
)
