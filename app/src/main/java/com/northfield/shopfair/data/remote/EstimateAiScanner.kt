package com.northfield.shopfair.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.northfield.shopfair.domain.AiEstimateScanPayload
import com.northfield.shopfair.domain.EstimateLineItem
import com.northfield.shopfair.domain.FlatRateCatalog
import com.northfield.shopfair.domain.JobCategory
import com.northfield.shopfair.domain.PartType
import com.northfield.shopfair.domain.RegionalRateProfile
import com.northfield.shopfair.domain.RepairEstimate
import com.northfield.shopfair.domain.ScannedLineDraft
import com.northfield.shopfair.domain.ShopParameters
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class EstimateAiScanner(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun scanEstimateText(rawText: String): AiEstimateScanPayload = withContext(Dispatchers.IO) {
        if (rawText.isBlank()) {
            return@withContext offlineSampleFallback("Empty text input — loaded sample shop estimate.")
        }
        val prompt = buildExtractionPrompt(extraText = rawText.take(8000))
        if (FirebaseApp.getApps(context).isEmpty()) {
            return@withContext parseTextDeterministically(rawText)
        }
        return@withContext runCatching {
            val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = MODEL_NAME,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                },
            )
            val response = model.generateContent(prompt)
            decodePayload(response.text)
        }.getOrElse {
            parseTextDeterministically(rawText)
        }
    }

    suspend fun scanEstimateUri(uri: Uri): AiEstimateScanPayload = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri).orEmpty()
        val bytes = resolver.openInputStream(uri)?.use { stream ->
            stream.readBytes()
        } ?: return@withContext offlineSampleFallback("Could not read shared file; loaded demo estimate.")

        if (bytes.size > MAX_DOCUMENT_BYTES) {
            return@withContext offlineSampleFallback("Document exceeds 15 MB limit; loaded preview parse.")
        }

        if (FirebaseApp.getApps(context).isEmpty()) {
            return@withContext offlineSampleFallback("Offline / CI preview parse (Firebase unconfigured).")
        }

        return@withContext runCatching {
            val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = MODEL_NAME,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                },
            )
            val response = if (mimeType.contains("pdf", ignoreCase = true)) {
                model.generateContent(
                    content {
                        inlineData(bytes = bytes, mimeType = "application/pdf")
                        text(buildExtractionPrompt())
                    },
                )
            } else {
                val bitmap = decodeScaledBitmap(bytes)
                    ?: return@withContext offlineSampleFallback("Unsupported image format; loaded preview parse.")
                model.generateContent(
                    content {
                        image(bitmap)
                        text(buildExtractionPrompt())
                    },
                )
            }
            decodePayload(response.text)
        }.getOrElse {
            offlineSampleFallback("Offline preview parse (device offline or AI service unavailable).")
        }
    }

    fun toRepairEstimate(payload: AiEstimateScanPayload): RepairEstimate {
        val lines = payload.lines.map { draft ->
            val category = JobCategory.entries.firstOrNull { it.name.equals(draft.category, true) }
                ?: FlatRateCatalog.matchLineDescription(draft.description)?.category
                ?: JobCategory.MAINTENANCE
            val matched = FlatRateCatalog.matchLineDescription(draft.description, category)
            val partType = PartType.entries.firstOrNull { it.name.equals(draft.partType, true) }
                ?: PartType.OEM
            EstimateLineItem(
                id = UUID.randomUUID().toString(),
                description = draft.description,
                category = category,
                laborHoursCharged = draft.laborHours.coerceIn(0.0, 50.0),
                partCostQuoted = draft.partCost.coerceIn(0.0, 25000.0),
                partType = partType,
                flatRateJobId = matched?.id,
            )
        }
        val profile = if (payload.shopHourlyRate >= 180.0) {
            RegionalRateProfile.DEALER
        } else {
            RegionalRateProfile.INDEPENDENT
        }
        return RepairEstimate(
            id = "scan_${UUID.randomUUID()}",
            title = payload.shopName.ifBlank { "Scanned Repair Estimate" },
            vehicleLabel = payload.vehicleLabel.ifBlank { "Scanned Vehicle" },
            shopName = payload.shopName.ifBlank { "Quoted Repair Shop" },
            parameters = ShopParameters(
                shopHourlyRate = payload.shopHourlyRate.coerceIn(50.0, 400.0),
                regionalBenchmarkRate = profile.benchmarkRate,
                shopSuppliesPercent = payload.shopSuppliesPercent.coerceIn(0.0, 25.0),
                shopSuppliesCap = profile.typicalSuppliesCap,
                hazmatFee = payload.hazmatFee.coerceIn(0.0, 250.0),
                regionProfile = profile,
            ),
            lines = lines,
            updatedAtMillis = System.currentTimeMillis(),
        )
    }

    fun offlineSampleFallback(note: String): AiEstimateScanPayload {
        return AiEstimateScanPayload(
            shopName = "Apex Auto Works",
            vehicleLabel = "2020 Honda CR-V Touring",
            shopHourlyRate = 175.0,
            shopSuppliesPercent = 8.5,
            hazmatFee = 18.0,
            lines = listOf(
                ScannedLineDraft(
                    description = "Front Brake Pads Replacement",
                    category = "BRAKES",
                    laborHours = 1.6,
                    partCost = 168.0,
                    partType = "OEM",
                ),
                ScannedLineDraft(
                    description = "Front Brake Rotors Replacement (Pair)",
                    category = "BRAKES",
                    laborHours = 1.5,
                    partCost = 330.0,
                    partType = "OEM",
                ),
                ScannedLineDraft(
                    description = "Alternator Replacement",
                    category = "ELECTRICAL",
                    laborHours = 2.4,
                    partCost = 490.0,
                    partType = "OEM",
                ),
                ScannedLineDraft(
                    description = "Serpentine Drive Belt",
                    category = "ENGINE_TIMING",
                    laborHours = 0.8,
                    partCost = 62.0,
                    partType = "OEM",
                ),
            ),
            flaggedNotes = listOf(
                note,
                "Overlapping front brake corner tear-down billed twice.",
                "Serpentine belt overlaps alternator removal.",
            ),
            isOfflinePreview = true,
        )
    }

    private fun parseTextDeterministically(rawText: String): AiEstimateScanPayload {
        val rateMatch = Regex("""\$?\s*(\d{2,3})\s*/\s*(?:hr|hour)""", RegexOption.IGNORE_CASE)
            .find(rawText)
            ?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 165.0

        val parsedLines = mutableListOf<ScannedLineDraft>()
        val linePattern = Regex(
            """([A-Za-z0-9 &/()-]{4,60})[:\-\s]+(\d+(?:\.\d+)?)\s*(?:hr|hrs|h)\b.*?\$?(\d+(?:\.\d+)?)?""",
        )
        rawText.lineSequence().take(40).forEach { line ->
            val m = linePattern.find(line.trim())
            if (m != null) {
                val desc = m.groupValues[1].trim()
                val hrs = m.groupValues[2].toDoubleOrNull() ?: 1.0
                val part = m.groupValues.getOrNull(3)?.toDoubleOrNull() ?: 0.0
                val matched = FlatRateCatalog.matchLineDescription(desc)
                parsedLines.add(
                    ScannedLineDraft(
                        description = desc,
                        category = (matched?.category ?: JobCategory.MAINTENANCE).name,
                        laborHours = hrs,
                        partCost = part,
                        partType = "OEM",
                    ),
                )
            }
        }
        return if (parsedLines.isNotEmpty()) {
            AiEstimateScanPayload(
                shopName = "Parsed Counter Quote",
                vehicleLabel = "Customer Vehicle",
                shopHourlyRate = rateMatch,
                lines = parsedLines,
                flaggedNotes = listOf("Parsed offline via local line-item parser."),
                isOfflinePreview = true,
            )
        } else {
            offlineSampleFallback("Offline preview scan loaded from quote snippet.")
        }
    }

    private fun decodePayload(rawJson: String?): AiEstimateScanPayload {
        val cleaned = rawJson.orEmpty()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        return json.decodeFromString(AiEstimateScanPayload.serializer(), cleaned)
    }

    private fun decodeScaledBitmap(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun buildExtractionPrompt(extraText: String? = null): String {
        val categories = JobCategory.entries.joinToString("|") { it.name }
        val suffix = if (extraText.isNullOrBlank()) "" else "\nEstimate text:\n$extraText"
        return """
            Extract this automotive repair estimate into strict JSON matching:
            {
              "shopName": "string",
              "vehicleLabel": "string",
              "shopHourlyRate": 150.0,
              "shopSuppliesPercent": 6.0,
              "hazmatFee": 12.0,
              "lines": [
                {
                  "description": "string",
                  "category": "$categories",
                  "laborHours": 1.2,
                  "partCost": 180.0,
                  "partType": "OEM|AFTERMARKET|REMAN"
                }
              ],
              "flaggedNotes": ["string"]
            }
            Flag overlapping tear-down labor or inflated supplies fees in flaggedNotes.$suffix
        """.trimIndent()
    }

    companion object {
        private const val MODEL_NAME = "gemini-2.5-flash"
        private const val MAX_DOCUMENT_BYTES = 15 * 1024 * 1024
    }
}
