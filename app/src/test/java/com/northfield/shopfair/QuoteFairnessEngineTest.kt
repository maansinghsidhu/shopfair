package com.northfield.shopfair

import com.northfield.shopfair.domain.EstimateLineItem
import com.northfield.shopfair.domain.FlatRateCatalog
import com.northfield.shopfair.domain.JobCategory
import com.northfield.shopfair.domain.PartType
import com.northfield.shopfair.domain.QuestionReason
import com.northfield.shopfair.domain.QuoteCsvPdfExporter
import com.northfield.shopfair.domain.QuoteFairnessEngine
import com.northfield.shopfair.domain.QuoteVerdict
import com.northfield.shopfair.domain.RepairEstimate
import com.northfield.shopfair.domain.ShopParameters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuoteFairnessEngineTest {

    @Test
    fun `flat rate catalog contains at least 120 unique jobs`() {
        assertTrue(
            "Expected >= 120 jobs, found ${FlatRateCatalog.jobs.size}",
            FlatRateCatalog.jobs.size >= 120,
        )
        val distinctIds = FlatRateCatalog.jobs.map { it.id }.toSet()
        assertEquals(FlatRateCatalog.jobs.size, distinctIds.size)
    }

    @Test
    fun `detects overlapping tear-down labor on shared brake assembly`() {
        val estimate = RepairEstimate(
            id = "test_overlap",
            title = "Front Brake Quote",
            vehicleLabel = "2020 Accord",
            shopName = "Test Shop",
            parameters = ShopParameters(shopHourlyRate = 150.0, regionalBenchmarkRate = 130.0),
            lines = listOf(
                EstimateLineItem(
                    id = "1",
                    description = "Front Brake Pads Replacement",
                    category = JobCategory.BRAKES,
                    laborHoursCharged = 1.5,
                    partCostQuoted = 120.0,
                    flatRateJobId = "brk_front_pads",
                ),
                EstimateLineItem(
                    id = "2",
                    description = "Front Brake Rotors Replacement (Pair)",
                    category = JobCategory.BRAKES,
                    laborHoursCharged = 1.5,
                    partCostQuoted = 280.0,
                    flatRateJobId = "brk_front_rotors",
                ),
            ),
        )

        val summary = QuoteFairnessEngine.auditQuote(estimate)
        assertTrue("Expected overlap finding", summary.overlapFindings.isNotEmpty())
        assertTrue(summary.overlapFindings.first().redundantHours > 0.0)
        assertTrue(summary.advisorQuestions.any { it.reason == QuestionReason.OVERLAP_LABOR })
    }

    @Test
    fun `switching OEM to Aftermarket lowers grand total and parts cost`() {
        val oemEstimate = RepairEstimate(
            id = "test_oem",
            title = "Alternator Quote",
            vehicleLabel = "2018 Civic",
            shopName = "Dealer",
            parameters = ShopParameters(shopHourlyRate = 160.0),
            lines = listOf(
                EstimateLineItem(
                    id = "1",
                    description = "Alternator Replacement",
                    category = JobCategory.ELECTRICAL,
                    laborHoursCharged = 1.8,
                    partCostQuoted = 460.0,
                    partType = PartType.OEM,
                    flatRateJobId = "elc_alternator",
                ),
            ),
        )

        val oemSummary = QuoteFairnessEngine.auditQuote(oemEstimate)
        val aftermarketEstimate = QuoteFairnessEngine.applyPartTypeToEstimate(oemEstimate, PartType.AFTERMARKET)
        val aftermarketSummary = QuoteFairnessEngine.auditQuote(aftermarketEstimate)

        assertTrue(aftermarketSummary.totalPartsCost < oemSummary.totalPartsCost)
        assertTrue(aftermarketSummary.grandTotal < oemSummary.grandTotal)
        assertEquals(PartType.AFTERMARKET, aftermarketEstimate.lines.first().partType)
    }

    @Test
    fun `overpriced rate and inflated hours yield low fairness score and overpriced verdict`() {
        val inflated = RepairEstimate(
            id = "test_inflated",
            title = "Inflated Quote",
            vehicleLabel = "2021 RAV4",
            shopName = "Expensive Shop",
            parameters = ShopParameters(
                shopHourlyRate = 240.0,
                regionalBenchmarkRate = 130.0,
                shopSuppliesPercent = 12.0,
                shopSuppliesCap = 45.0,
            ),
            lines = listOf(
                EstimateLineItem(
                    id = "1",
                    description = "Front Brake Pads Replacement",
                    category = JobCategory.BRAKES,
                    laborHoursCharged = 2.8,
                    partCostQuoted = 320.0,
                    flatRateJobId = "brk_front_pads",
                ),
            ),
        )

        val summary = QuoteFairnessEngine.auditQuote(inflated)
        assertTrue(summary.fairnessScore < 55)
        assertEquals(QuoteVerdict.OVERPRICED, summary.verdict)
        assertTrue(summary.potentialOvercharge > 100.0)
        assertTrue(summary.advisorQuestions.isNotEmpty())
    }

    @Test
    fun `csv sanitization escapes formula injection prefixes and parses round trip`() {
        assertEquals("\"'=SUM(A1:A2)\"", QuoteCsvPdfExporter.sanitizeCsvCell("=SUM(A1:A2)"))
        assertEquals("\"'+1+1\"", QuoteCsvPdfExporter.sanitizeCsvCell("+1+1"))
        assertEquals("\"'-cmd\"", QuoteCsvPdfExporter.sanitizeCsvCell("-cmd"))
        assertEquals("\"'@IMPORT\"", QuoteCsvPdfExporter.sanitizeCsvCell("@IMPORT"))
        assertEquals("\"'\t=evil\"", QuoteCsvPdfExporter.sanitizeCsvCell("\t=evil"))

        val estimate = RepairEstimate(
            id = "csv_test",
            title = "CSV Test",
            vehicleLabel = "=2020 Civic",
            shopName = "Normal Garage",
            parameters = ShopParameters(),
            lines = listOf(
                EstimateLineItem(
                    id = "l1",
                    description = "Alternator Replacement",
                    laborHoursCharged = 1.6,
                    partCostQuoted = 310.0,
                    flatRateJobId = "elc_alternator",
                ),
            ),
        )
        val summary = QuoteFairnessEngine.auditQuote(estimate)
        val csv = QuoteCsvPdfExporter.exportEstimateToCsv(estimate, summary)
        assertFalse(csv.contains("\"=2020"))
        val reparsed = QuoteCsvPdfExporter.parseCsvLines(csv)
        assertEquals(1, reparsed.size)
        assertEquals("Alternator Replacement", reparsed.first().description)
    }
}
