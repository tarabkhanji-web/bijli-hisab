package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "BijliAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ScannedBillResult(
    val discoCode: String,
    val referenceNumber: String,
    val customerId: String,
    val billingMonth: String,
    val billingYear: Int,
    val unitsConsumed: Int,
    val previousReading: Int?,
    val currentReading: Int?,
    val billingDays: Int?,
    val tariffSlabLabel: String?,
    val energyChargesPkr: Double?,
    val fixedChargesPkr: Double?,
    val gstAmountPkr: Double?,
    val electricityDutyPkr: Double?,
    val fpaAmountPkr: Double?,
    val qtrAmountPkr: Double?,
    val ptvAndSurchargesPkr: Double?,
    val arrearsOrCreditsPkr: Double?,
    val latePaymentSurchargePkr: Double?,
    val totalPayablePkr: Double,
    val dueDate: String,
    val confidenceNote: String
)

data class QrReferenceScanResult(
    val discoCode: String,
    val referenceNumber: String,
    val customerId: String,
    val note: String
)

data class AiPredictionReport(
    val projectedMonthUnits: Int,
    val projectedBillRangePkr: String,
    val slabWarning: String,
    val savingTipsEn: List<String>,
    val savingTipsUr: List<String>
)

class BijliAiService {

    private val billScanSchema = Schema.obj(
        properties = mapOf(
            "discoCode" to Schema.enumeration(
                values = listOf("LESCO", "MEPCO", "FESCO", "IESCO", "GEPCO", "PESCO", "HESCO", "SEPCO", "QESCO", "KE", "OTHER"),
                description = "Pakistan electricity distribution company code printed on the bill"
            ),
            "referenceNumber" to Schema.string(description = "14-digit consumer reference number or KE account number if visible, else empty"),
            "customerId" to Schema.string(description = "Customer ID if printed on the bill, else empty"),
            "billingMonth" to Schema.string(description = "Billing month e.g. Dec 2026"),
            "billingYear" to Schema.integer(description = "4-digit billing year e.g. 2026"),
            "unitsConsumed" to Schema.integer(description = "Total electricity units (kWh) consumed"),
            "previousReading" to Schema.integer(description = "Previous meter reading if printed", nullable = true),
            "currentReading" to Schema.integer(description = "Current meter reading if printed", nullable = true),
            "billingDays" to Schema.integer(description = "Number of billing days if printed", nullable = true),
            "tariffSlabLabel" to Schema.string(description = "Applicable tariff code/category printed on bill e.g. A-1a(01)", nullable = true),
            "energyChargesPkr" to Schema.double(description = "Cost of electricity / energy charges in PKR", nullable = true),
            "fixedChargesPkr" to Schema.double(description = "Fixed charges in PKR if printed", nullable = true),
            "gstAmountPkr" to Schema.double(description = "General Sales Tax (GST) in PKR if printed", nullable = true),
            "electricityDutyPkr" to Schema.double(description = "Electricity Duty in PKR if printed", nullable = true),
            "fpaAmountPkr" to Schema.double(description = "Fuel Price Adjustment (FPA) in PKR if printed", nullable = true),
            "qtrAmountPkr" to Schema.double(description = "Quarterly Tariff Adjustment (QTR) in PKR if printed", nullable = true),
            "ptvAndSurchargesPkr" to Schema.double(description = "Combined PTV Fee + FC Surcharge + N.J. Surcharge if printed", nullable = true),
            "arrearsOrCreditsPkr" to Schema.double(description = "Arrears or deferred/credit balance if printed", nullable = true),
            "latePaymentSurchargePkr" to Schema.double(description = "Late payment surcharge (LP Surcharge) if printed", nullable = true),
            "totalPayablePkr" to Schema.double(description = "Payable within due date amount in PKR"),
            "dueDate" to Schema.string(description = "Bill due date if visible"),
            "confidenceNote" to Schema.string(description = "Short note on extraction clarity and any missing/uncertain fields")
        ),
        optionalProperties = listOf(
            "previousReading", "currentReading", "billingDays", "tariffSlabLabel",
            "energyChargesPkr", "fixedChargesPkr", "gstAmountPkr", "electricityDutyPkr",
            "fpaAmountPkr", "qtrAmountPkr", "ptvAndSurchargesPkr", "arrearsOrCreditsPkr",
            "latePaymentSurchargePkr"
        )
    )

    private val qrScanSchema = Schema.obj(
        properties = mapOf(
            "discoCode" to Schema.enumeration(
                values = listOf("LESCO", "MEPCO", "FESCO", "IESCO", "GEPCO", "PESCO", "HESCO", "SEPCO", "QESCO", "KE", "UNKNOWN"),
                description = "Detected DISCO provider code"
            ),
            "referenceNumber" to Schema.string(description = "Detected 14-digit Reference Number or 13-digit KE Account Number"),
            "customerId" to Schema.string(description = "Detected Customer ID if visible, else empty"),
            "note" to Schema.string(description = "Short note describing what was found in QR or text")
        )
    )

    private val predictionSchema = Schema.obj(
        properties = mapOf(
            "projectedMonthUnits" to Schema.integer(description = "Estimated total units for the 30-day cycle"),
            "projectedBillRangePkr" to Schema.string(description = "Estimated PKR range e.g. PKR 9,200 - 10,800"),
            "slabWarning" to Schema.string(description = "Short warning about Protected/Non-Protected slab thresholds or peak usage"),
            "savingTipsEn" to Schema.array(items = Schema.string(), description = "3 concise actionable energy-saving tips in English"),
            "savingTipsUr" to Schema.array(items = Schema.string(), description = "3 concise actionable energy-saving tips in Urdu script")
        )
    )

    private fun scanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = billScanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun qrConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = qrScanSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun predictionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = predictionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val assistantInstruction = content {
        text(
            "You are Bijli Hisab (بجلی حساب) Assistant, an expert on Pakistan electricity billing " +
                "(LESCO, MEPCO, FESCO, IESCO, GEPCO, PESCO, HESCO, SEPCO, QESCO, KE), NEPRA residential categories " +
                "(Lifeline, Protected <=200 units for 6 months, Non-Protected), FPA, QTR, FC Surcharge, " +
                "GST, solar net metering, and home energy savings. " +
                "Respond in the user's language (English or Urdu; if asked in Urdu, respond clearly in simple everyday Urdu script). " +
                "Never invent guaranteed official NEPRA tariff numbers or accuse DISCOs of deliberate overbilling; explain calculations neutrally."
        )
    }

    private val primaryScanModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = scanConfig(ThinkingLevel.LOW))
    }
    private val fallbackScanModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = scanConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryQrModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = qrConfig(ThinkingLevel.LOW))
    }
    private val fallbackQrModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = qrConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryPredictionModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = predictionConfig(ThinkingLevel.LOW))
    }
    private val fallbackPredictionModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = predictionConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = assistantInstruction
        )
    }
    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = assistantInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun scanBillImage(bitmap: Bitmap): ScannedBillResult {
        val scaled = scaleBitmapSafely(bitmap, maxDim = 1600)
        val prompt = content {
            image(scaled)
            text(
                "Extract all visibly printed Pakistani electricity bill fields from this image/PDF page. " +
                    "Only populate optional fields if they are clearly printed on the bill—do NOT invent or guess missing charges; return null for any field not visible."
            )
        }
        val rawJson = runWithFallback(primaryScanModel, fallbackScanModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val obj = JSONObject(rawJson)
        fun optNullableInt(key: String): Int? = if (obj.isNull(key)) null else obj.optInt(key)
        fun optNullableDouble(key: String): Double? = if (obj.isNull(key)) null else obj.optDouble(key)
        fun optNullableString(key: String): String? =
            if (obj.isNull(key)) null else obj.optString(key).takeIf { it.isNotBlank() }

        return ScannedBillResult(
            discoCode = obj.optString("discoCode", "LESCO"),
            referenceNumber = obj.optString("referenceNumber", ""),
            customerId = obj.optString("customerId", ""),
            billingMonth = obj.optString("billingMonth", "Uploaded Bill"),
            billingYear = obj.optInt("billingYear", 2026),
            unitsConsumed = obj.optInt("unitsConsumed", 0),
            previousReading = optNullableInt("previousReading"),
            currentReading = optNullableInt("currentReading"),
            billingDays = optNullableInt("billingDays"),
            tariffSlabLabel = optNullableString("tariffSlabLabel"),
            energyChargesPkr = optNullableDouble("energyChargesPkr"),
            fixedChargesPkr = optNullableDouble("fixedChargesPkr"),
            gstAmountPkr = optNullableDouble("gstAmountPkr"),
            electricityDutyPkr = optNullableDouble("electricityDutyPkr"),
            fpaAmountPkr = optNullableDouble("fpaAmountPkr"),
            qtrAmountPkr = optNullableDouble("qtrAmountPkr"),
            ptvAndSurchargesPkr = optNullableDouble("ptvAndSurchargesPkr"),
            arrearsOrCreditsPkr = optNullableDouble("arrearsOrCreditsPkr"),
            latePaymentSurchargePkr = optNullableDouble("latePaymentSurchargePkr"),
            totalPayablePkr = obj.optDouble("totalPayablePkr", 0.0),
            dueDate = obj.optString("dueDate", ""),
            confidenceNote = obj.optString("confidenceNote", "Verify extracted fields before saving.")
        )
    }

    suspend fun scanQrOrReference(bitmap: Bitmap): QrReferenceScanResult {
        val scaled = scaleBitmapSafely(bitmap, maxDim = 1280)
        val prompt = content {
            image(scaled)
            text(
                "Read any QR code, barcode, or printed Reference Number / Customer ID / DISCO name " +
                    "(LESCO, MEPCO, FESCO, IESCO, GEPCO, PESCO, HESCO, SEPCO, QESCO, KE) from this Pakistani electricity bill photo."
            )
        }
        val rawJson = runWithFallback(primaryQrModel, fallbackQrModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val obj = JSONObject(rawJson)
        return QrReferenceScanResult(
            discoCode = obj.optString("discoCode", "UNKNOWN"),
            referenceNumber = obj.optString("referenceNumber", ""),
            customerId = obj.optString("customerId", ""),
            note = obj.optString("note", "")
        )
    }

    suspend fun generatePredictionAndAdvice(summaryPrompt: String): AiPredictionReport {
        val rawJson = runWithFallback(primaryPredictionModel, fallbackPredictionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(summaryPrompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val obj = JSONObject(rawJson)
        val enArr = obj.getJSONArray("savingTipsEn")
        val urArr = obj.getJSONArray("savingTipsUr")
        return AiPredictionReport(
            projectedMonthUnits = obj.optInt("projectedMonthUnits", 0),
            projectedBillRangePkr = obj.optString("projectedBillRangePkr", "Estimate unavailable"),
            slabWarning = obj.optString("slabWarning", ""),
            savingTipsEn = (0 until enArr.length()).map { enArr.getString(it) },
            savingTipsUr = (0 until urArr.length()).map { urArr.getString(it) }
        )
    }

    suspend fun streamAssistantMessage(
        history: List<Content>,
        userPrompt: String,
        onChunk: (String) -> Unit
    ): String {
        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private fun scaleBitmapSafely(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height)
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
