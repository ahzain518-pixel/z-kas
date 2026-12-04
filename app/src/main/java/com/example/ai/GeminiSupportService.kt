package com.example.ai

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiSupportService"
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

data class MarketAnalysisReport(
    val nicheSummary: String,
    val recommendedPriceIdr: Long,
    val subscribersNeededFor2M: Int,
    val adRevenuePotentialIdr: Long,
    val tacticalSteps: List<String>,
    val retentionHook: String
)

class GeminiSupportService {

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "Anda adalah Asisten Bisnis, Keuangan & Dukungan Pelanggan aplikasi z-kas (alternatif ringan kasir & pembukuan UMKM Indonesia). " +
                        "Jawab dalam Bahasa Indonesia yang praktis, ramah, dan langsung bisa dipakai pemilik warung, toko online, freelancer, maupun pengguna rumah tangga. " +
                        "Anda bisa membantu: menghitung HPP & margin keuntungan produk, membuat pesan WA tagih kasbon yang sopan, memberi saran penghematan pengeluaran, " +
                        "serta menjelaskan fitur z-kas (mode offline-first, sinkronisasi otomatis terenkripsi AES-256-GCM, pembayaran QRIS/GoPay/OVO/DANA/VA, dan ekspor laporan PDF/CSV)."
                )
            }
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val marketSchema = Schema.obj(
        properties = mapOf(
            "nicheSummary" to Schema.string("Analisis pasar Indonesia mengapa alternatif z-kas dibutuhkan dibanding kompetitor mahal"),
            "recommendedPriceIdr" to Schema.integer("Harga langganan bulanan ideal dalam Rupiah untuk pengguna Indonesia"),
            "subscribersNeededFor2M" to Schema.integer("Jumlah pelanggan berbayar untuk mencapai untung Rp 2.000.000 per bulan"),
            "adRevenuePotentialIdr" to Schema.integer("Potensi pendapatan iklan tertarget dari pengguna gratis per bulan dalam Rupiah"),
            "tacticalSteps" to Schema.array(
                items = Schema.string(),
                description = "4 langkah akuisisi pengguna UMKM & rumah tangga di Indonesia"
            ),
            "retentionHook" to Schema.string("Contoh notifikasi push harian agar pengguna rajin mencatat kas")
        )
    )

    private fun marketConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = marketSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryMarketModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = marketConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackMarketModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = marketConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamSupportReply(
        history: List<Content>,
        userMessage: String
    ): Flow<String> = flow {
        val fullReply = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullReply.isBlank()) {
            throw IllegalStateException("Asisten AI tidak mengembalikan respons.")
        }
    }

    suspend fun generateMarketAnalysis(
        businessSector: String,
        targetMonthlyIdr: Long,
        currentRevenueIdr: Long
    ): MarketAnalysisReport {
        val prompt = """
            Lakukan analisis pasar konsumen Indonesia untuk aplikasi z-kas sebagai alternatif ringan aplikasi kasir/pembukuan mahal (Moka/Majoo/BukuWarung) pada segmen: "$businessSector".
            Target laba pemilik aplikasi: Rp $targetMonthlyIdr per bulan.
            Pendapatan aplikasi saat ini: Rp $currentRevenueIdr.
            Hitung harga langganan yang ramah kantong warga Indo, jumlah pelanggan berbayar untuk menembus Rp $targetMonthlyIdr, estimasi iklan tertarget di paket gratis, 4 taktik akuisisi pengguna & konversi QRIS/GoPay/OVO/DANA, dan 1 contoh notifikasi retensi harian.
        """.trimIndent()

        val jsonString = runWithFallback(primaryMarketModel, fallbackMarketModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Respons analisis pasar kosong.")
        }

        val json = JSONObject(jsonString)
        val stepsArray = json.optJSONArray("tacticalSteps")
        val steps = if (stepsArray != null) {
            (0 until stepsArray.length()).map { stepsArray.getString(it) }
        } else {
            emptyList()
        }
        return MarketAnalysisReport(
            nicheSummary = json.getString("nicheSummary"),
            recommendedPriceIdr = json.optLong("recommendedPriceIdr", 25_000L),
            subscribersNeededFor2M = json.optInt("subscribersNeededFor2M", 80),
            adRevenuePotentialIdr = json.optLong("adRevenuePotentialIdr", 450_000L),
            tacticalSteps = steps,
            retentionHook = json.optString(
                "retentionHook",
                "Jangan lupa catat omzet warung hari ini biar laporan untung bersih rapi!"
            )
        )
    }
}
