package com.northfield.shopfair.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class EstimateWithLines(
    @Embedded val estimate: EstimateEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "estimateId",
    )
    val lines: List<EstimateLineEntity>,
)

@Dao
interface EstimateDao {
    @Transaction
    @Query("SELECT * FROM estimates ORDER BY updatedAtMillis DESC")
    fun observeAllEstimatesWithLines(): Flow<List<EstimateWithLines>>

    @Transaction
    @Query("SELECT * FROM estimates ORDER BY updatedAtMillis DESC")
    suspend fun getAllEstimatesWithLines(): List<EstimateWithLines>

    @Query("SELECT COUNT(*) FROM estimates")
    suspend fun countEstimates(): Int

    @Upsert
    suspend fun upsertEstimate(estimate: EstimateEntity)

    @Upsert
    suspend fun upsertLines(lines: List<EstimateLineEntity>)

    @Query("DELETE FROM estimate_lines WHERE estimateId = :estimateId AND id NOT IN (:keepIds)")
    suspend fun deleteRemovedLines(estimateId: String, keepIds: List<String>)

    @Query("DELETE FROM estimate_lines WHERE estimateId = :estimateId")
    suspend fun deleteAllLinesForEstimate(estimateId: String)

    @Query("DELETE FROM estimates WHERE id = :estimateId")
    suspend fun deleteEstimateById(estimateId: String)

    @Transaction
    suspend fun saveEstimateWithLines(
        estimate: EstimateEntity,
        lines: List<EstimateLineEntity>,
    ) {
        upsertEstimate(estimate)
        if (lines.isEmpty()) {
            deleteAllLinesForEstimate(estimate.id)
        } else {
            deleteRemovedLines(estimate.id, lines.map { it.id })
            upsertLines(lines)
        }
    }
}
