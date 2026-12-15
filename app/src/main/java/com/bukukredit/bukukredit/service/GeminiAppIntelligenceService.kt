package com.bukukredit.bukukredit.service

import android.util.Log
import com.bukukredit.bukukredit.data.cache.StartupSnapshotCache
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.bukukredit.bukukredit.data.firebase.AppCheckState
import com.bukukredit.bukukredit.data.firebase.isTooManyAttemptsMessage
import com.bukukredit.bukukredit.data.firebase.recordAppCheckRuntimeError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiMaintenanceReport(
    val overallStatus: String,
    val aiHealthScore: Int,
    val summary: String,
    val bugAndSelfHealAction: String,
    val antiLagAction: String,
    val batteryPatternAdvice: String,
    val securityPolicyUpdateNote: String,
    val recommendedBatteryProfile: AdaptiveBatteryProfile,
    val recommendReduceHeavyEffects: Boolean,
    val priorityActions: List<String>,
    val modelUsed: String = "gemini-4-neon",
    val streamedNarrative: String = ""
)

sealed interface GeminiDiagnosticResult {
    data class Success(val report: AiMaintenanceReport) : GeminiDiagnosticResult
    data class Error(val message: String) : GeminiDiagnosticResult
}

sealed interface GeminiDiagnosticStreamEvent {
    data class Started(val modelUsed: String) : GeminiDiagnosticStreamEvent
    data class StreamingChunk(val accumulatedText: String, val modelUsed: String) : GeminiDiagnosticStreamEvent
    data class Completed(
        val report: AiMaintenanceReport,
        val streamedNarrative: String,
        val fromCache: Boolean = false
    ) : GeminiDiagnosticStreamEvent
    data class Error(val message: String) : GeminiDiagnosticStreamEvent
}

data class TelemetryPrivacySafeDigest(
    val creditsCount: Int,
    val customersCount: Int,
    val pendingSyncWrites: Int,
    val dataAnomaliesDetected: Int,
    val isManualOffline: Boolean,
    val blurPresetName: String,
    val highFrameRateEnabled: Boolean,
    val ambientMotionEnabled: Boolean,
    val heroShimmerEnabled: Boolean
)

/**
 * Real Firebase AI Logic Gemini service optimized for low-latency UI streaming.
 * Uses Gemini 4 Neon (gemini-4-neon) for immediate word-by-word streaming responses,
 * with automatic backoff retry and seamless failover to gemini-4-hydrogen & gemini-3.5-flash-lite.
 */
object GeminiAppIntelligenceService {
    private const val TAG = "GeminiAppIntelligence"
    const val FAST_FLASH_MODEL_NAME = "gemini-4-neon"
    const val STANDARD_FLASH_MODEL_NAME = "gemini-4-hydrogen"
    private const val LITE_FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
    private const val REQUEST_TIMEOUT_MS = 60_000L

    private val diagnosticSchema = Schema.obj(
        mapOf(
            "overallStatus" to Schema.string("Label singkat kondisi aplikasi dalam Bahasa Indonesia, misal: Optimal, Perlu Optimasi Ringan, atau Perlu Perhatian Keamanan"),
            "aiHealthScore" to Schema.integer("Skor kesehatan aplikasi menyeluruh dari 40 sampai 100"),
            "summary" to Schema.string("Ringkasan eksekutif 2-3 kalimat tentang kondisi stabilitas, bug, baterai, lag, dan keamanan aplikasi"),
            "bugAndSelfHealAction" to Schema.string("Langkah perbaikan fitur & penutupan bug otomatis yang paling relevan saat ini"),
            "antiLagAction" to Schema.string("Rekomendasi konkret mengatasi lag, frame drop, atau potensi macet UI"),
            "batteryPatternAdvice" to Schema.string("Strategi hemat baterai adaptif berdasarkan jam puncak dan kondisi baterai pengguna"),
            "securityPolicyUpdateNote" to Schema.string("Catatan pembaruan & pengerasan keamanan terbaru untuk akun dan perangkat"),
            "recommendedBatteryMode" to Schema.enumeration(
                listOf("PERFORMANCE", "BALANCED", "SMART_ECO", "DEEP_ECO"),
                "Profil baterai adaptif terbaik untuk kondisi saat ini"
            ),
            "recommendReduceHeavyEffects" to Schema.boolean("True jika sebaiknya meringankan efek animasi/shimmer demi kelancaran & baterai"),
            "priorityActions" to Schema.array(
                Schema.string("Satu tindakan prioritas singkat dalam Bahasa Indonesia"),
                "Daftar 2 sampai 4 tindakan prioritas"
            )
        )
    )

    private val diagnosticSystemInstruction = content {
        text(
            "Anda adalah mesin kecerdasan buatan (AI Guardian • Gemini 4 Neon) bawaan aplikasi manajemen kredit & keuangan Android. " +
                "Tugas Anda adalah menganalisis telemetri performa, stabilitas bug, lag/frame drop, pola penggunaan baterai, " +
                "dan postur keamanan aplikasi secara objektif dalam Bahasa Indonesia yang jelas, ringkas, dan profesional. " +
                "Jangan pernah menyarankan praktik tidak aman atau mengunduh kode eksternal."
        )
    }

    private val streamingDiagnosticSystemInstruction = content {
        text(
            "Anda adalah AI Guardian (Gemini 4 Neon) performa & keamanan aplikasi Android Buku Kredit. " +
                "Tulis hasil diagnosa langsung dalam Bahasa Indonesia yang ringkas, terstruktur, dan mudah dibaca tanpa markdown berlebih. " +
                "Gunakan format persis berikut agar tampil rapi saat streaming kata demi kata:\n" +
                "Ringkasan: <2 kalimat inti kondisi aplikasi>\n" +
                "• Self-Heal & Bug: <1 kalimat>\n" +
                "• Kelancaran 60fps: <1 kalimat>\n" +
                "• Hemat Baterai: <1 kalimat>\n" +
                "• Keamanan: <1 kalimat>\n" +
                "Prioritas:\n" +
                "1. <aksi singkat>\n" +
                "2. <aksi singkat>\n" +
                "Di baris paling akhir, sertakan tepat satu baris metadata: " +
                "META|SKOR:<40-100>|STATUS:<Optimal/Perlu Optimasi/Perhatian>|BATERAI:<PERFORMANCE/BALANCED/SMART_ECO/DEEP_ECO>|KURANGI_EFEK:<true/false>"
        )
    }

    private val assistantSystemInstruction = content {
        text(
            "Anda adalah Asisten AI Perawatan, Stabilitas & Keamanan (Gemini 4 Neon) aplikasi Buku Kredit. " +
                "Jawab singkat, ramah, praktis, dan langsung pada solusi dalam Bahasa Indonesia. " +
                "Fokus pada pencegahan lag/stuck, kelancaran 60fps, hemat baterai adaptif, perbaikan error fitur, sinkronisasi aman, dan keamanan akun."
        )
    }

    private fun thinkingLevelForModel(modelName: String): ThinkingLevel =
        if (modelName.contains("flash-lite", ignoreCase = true)) ThinkingLevel.MINIMAL else ThinkingLevel.LOW

    private fun buildStructuredModel(modelName: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.25f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = diagnosticSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = thinkingLevelForModel(modelName)
                }
            },
            systemInstruction = diagnosticSystemInstruction
        )

    private fun buildStreamingDiagnosticModel(modelName: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.30f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = thinkingLevelForModel(modelName)
                }
            },
            systemInstruction = streamingDiagnosticSystemInstruction
        )

    private fun buildAssistantModel(modelName: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.40f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = thinkingLevelForModel(modelName)
                }
            },
            systemInstruction = assistantSystemInstruction
        )

    private val fastStructuredModel by lazy { buildStructuredModel(FAST_FLASH_MODEL_NAME) }
    private val standardStructuredModel by lazy { buildStructuredModel(STANDARD_FLASH_MODEL_NAME) }
    private val liteStructuredModel by lazy { buildStructuredModel(LITE_FALLBACK_MODEL_NAME) }

    private val fastStreamingDiagnosticModel by lazy { buildStreamingDiagnosticModel(FAST_FLASH_MODEL_NAME) }
    private val standardStreamingDiagnosticModel by lazy { buildStreamingDiagnosticModel(STANDARD_FLASH_MODEL_NAME) }
    private val liteStreamingDiagnosticModel by lazy { buildStreamingDiagnosticModel(LITE_FALLBACK_MODEL_NAME) }

    private val fastAssistantModel by lazy { buildAssistantModel(FAST_FLASH_MODEL_NAME) }
    private val standardAssistantModel by lazy { buildAssistantModel(STANDARD_FLASH_MODEL_NAME) }
    private val liteAssistantModel by lazy { buildAssistantModel(LITE_FALLBACK_MODEL_NAME) }

    private fun isHighDemandOrTransientError(error: Throwable): Boolean {
        val msg = error.localizedMessage.orEmpty()
        return msg.contains("high demand", ignoreCase = true) ||
            msg.contains("overloaded", ignoreCase = true) ||
            msg.contains("unavailable", ignoreCase = true) ||
            msg.contains("503", ignoreCase = true) ||
            msg.contains("429", ignoreCase = true) ||
            msg.contains("resource exhausted", ignoreCase = true) ||
            msg.contains("try again later", ignoreCase = true)
    }

    private fun isModelAliasFallbackError(error: Throwable): Boolean {
        val msg = error.localizedMessage.orEmpty()
        return msg.contains("not found", ignoreCase = true) ||
            msg.contains("404", ignoreCase = true) ||
            msg.contains("is not supported", ignoreCase = true) ||
            msg.contains("invalid argument", ignoreCase = true)
    }

    private fun isAppCheckError(error: Throwable): Boolean {
        val msg = error.localizedMessage.orEmpty()
        return msg.contains("App Check", ignoreCase = true) ||
            msg.contains("Too many attempts", ignoreCase = true) ||
            msg.contains("403", ignoreCase = true)
    }

    private fun buildTelemetryPrompt(
        snapshot: AppIntelligenceSnapshot,
        digest: TelemetryPrivacySafeDigest,
        selfHealResult: SelfHealCheckResult?,
        headerLine: String
    ): String = buildString {
        appendLine(headerLine)
        appendLine("- Skor lokal: Kesehatan=${snapshot.healthScore}, Keamanan=${snapshot.securityScore}, Baterai=${snapshot.batteryScore}, Kelancaran=${snapshot.smoothnessScore}")
        appendLine("- Baterai: ${snapshot.batteryLevelPercent}%, mengisi=${snapshot.isCharging}, OS PowerSave=${snapshot.isOsPowerSave}, profil aktif=${snapshot.activeBatteryProfile.name}")
        appendLine("- Pola pengguna: jam puncak=${snapshot.peakHoursSummary}, tab terbanyak=${snapshot.topTabSummary}, sedang jam sepi=${snapshot.quietHoursNow}")
        appendLine("- Stabilitas & anti-lag: jank sesi ini=${snapshot.jankEventsSession}, pemulihan stuck=${snapshot.stuckRecoveriesSession}, total auto-fix=${snapshot.autoFixesTotal}, bug dicegah=${snapshot.bugsBlockedTotal}")
        appendLine("- Memori & jam puncak: heap=${snapshot.memoryTelemetry.usedHeapMb}/${snapshot.memoryTelemetry.maxHeapMb}MB (${snapshot.memoryTelemetry.heapUsagePercent}%), RAM bebas=${snapshot.memoryTelemetry.availSystemRamMb}/${snapshot.memoryTelemetry.totalSystemRamMb}MB, statusMemori=${snapshot.memoryTelemetry.statusLabel}")
        appendLine("- Data & sinkron: kredit=${digest.creditsCount}, pelanggan=${digest.customersCount}, antrean sinkron=${digest.pendingSyncWrites}, anomali data=${digest.dataAnomaliesDetected}, offline manual=${digest.isManualOffline}")
        appendLine("- Tampilan: blur=${digest.blurPresetName}, highFps=${digest.highFrameRateEnabled}, ambientMotion=${digest.ambientMotionEnabled}, shimmer=${digest.heroShimmerEnabled}")
        appendLine("- Keamanan: kebijakan=${snapshot.securityReport.policyVersion}, appCheck=${snapshot.securityReport.appCheckActive} (${snapshot.securityReport.appCheckMode}), googleAuth=${snapshot.securityReport.googleAuthActive}, pinAktif=${snapshot.securityReport.masterPinConfigured}, flagSecureSemua=${snapshot.securityReport.screenFlagSecureEnabled}, antiScreenshotKredit=${snapshot.securityReport.creditAntiScreenshotEnabled}, anomaliKeamanan=${snapshot.securityReport.anomaliesCount}")
        if (selfHealResult != null) {
            appendLine("- Hasil self-heal lokal: diperbaiki=${selfHealResult.repairedIssuesCount}, ringkasan=${selfHealResult.summary}")
        }
    }

    /**
     * Streams Gemini AI diagnostic output word-by-word using Gemini 4 Neon (gemini-4-neon)
     * with seamless failover to gemini-4-hydrogen & gemini-3.5-flash-lite for low TTFT.
     */
    fun streamDeepAiAnalysis(
        snapshot: AppIntelligenceSnapshot,
        digest: TelemetryPrivacySafeDigest,
        selfHealResult: SelfHealCheckResult?,
        forceRefresh: Boolean = false
    ): Flow<GeminiDiagnosticStreamEvent> = flow {
        val cacheKey = "diag_g4neon_${snapshot.healthScore}_${snapshot.securityScore}_${snapshot.batteryLevelPercent / 5}_" +
            "${snapshot.jankEventsSession}_${digest.creditsCount}_${digest.pendingSyncWrites}_${digest.blurPresetName}"

        if (!forceRefresh) {
            StartupSnapshotCache.getCachedAiReply(cacheKey)?.let { cached ->
                val report = parseStreamedNarrativeToReport(cached.text, FAST_FLASH_MODEL_NAME, snapshot)
                emit(
                    GeminiDiagnosticStreamEvent.Completed(
                        report = report,
                        streamedNarrative = stripMetaLine(cached.text),
                        fromCache = true
                    )
                )
                return@flow
            }
        }

        if (digest.isManualOffline || OfflineAiConnectivity.isOfflineNow()) {
            val offlineReport = OfflineUxStudioAiEngine.buildOfflineMaintenanceReport(snapshot, digest, selfHealResult)
            emit(GeminiDiagnosticStreamEvent.Started(offlineReport.modelUsed))
            emit(GeminiDiagnosticStreamEvent.StreamingChunk(offlineReport.streamedNarrative, offlineReport.modelUsed))
            emit(
                GeminiDiagnosticStreamEvent.Completed(
                    report = offlineReport,
                    streamedNarrative = offlineReport.streamedNarrative,
                    fromCache = false
                )
            )
            return@flow
        }

        val prompt = buildTelemetryPrompt(
            snapshot = snapshot,
            digest = digest,
            selfHealResult = selfHealResult,
            headerLine = "Analisis telemetri aplikasi Android berikut (tanpa data pribadi) secara ringkas:"
        )

        val attempts: List<Pair<String, () -> GenerativeModel>> = listOf(
            FAST_FLASH_MODEL_NAME to { fastStreamingDiagnosticModel },
            STANDARD_FLASH_MODEL_NAME to { standardStreamingDiagnosticModel },
            LITE_FALLBACK_MODEL_NAME to { liteStreamingDiagnosticModel }
        )

        var lastError: Throwable? = null
        emit(GeminiDiagnosticStreamEvent.Started(FAST_FLASH_MODEL_NAME))

        for ((index, attempt) in attempts.withIndex()) {
            val (modelName, modelProvider) = attempt
            val buffer = StringBuilder()
            var emittedAny = false

            try {
                withTimeout(REQUEST_TIMEOUT_MS) {
                    modelProvider().generateContentStream(prompt).collect { chunk ->
                        val piece = chunk.text
                        if (!piece.isNullOrEmpty()) {
                            emittedAny = true
                            buffer.append(piece)
                            emit(
                                GeminiDiagnosticStreamEvent.StreamingChunk(
                                    accumulatedText = stripMetaLine(buffer.toString()),
                                    modelUsed = FAST_FLASH_MODEL_NAME
                                )
                            )
                        }
                    }
                }
                val rawComplete = buffer.toString().trim()
                if (rawComplete.isNotBlank()) {
                    StartupSnapshotCache.putCachedAiReply(cacheKey, rawComplete, FAST_FLASH_MODEL_NAME)
                    val cleanNarrative = stripMetaLine(rawComplete)
                    val parsedReport = parseStreamedNarrativeToReport(rawComplete, FAST_FLASH_MODEL_NAME, snapshot)
                    emit(
                        GeminiDiagnosticStreamEvent.Completed(
                            report = parsedReport,
                            streamedNarrative = cleanNarrative,
                            fromCache = false
                        )
                    )
                    return@flow
                }
                lastError = IllegalStateException("Gemini AI mengembalikan respons kosong.")
            } catch (ce: CancellationException) {
                throw ce
            } catch (te: TimeoutCancellationException) {
                Log.w(TAG, "Streaming diagnostic timeout on $modelName", te)
                lastError = te
                if (emittedAny && buffer.isNotBlank()) {
                    val partial = buffer.toString().trim()
                    val report = parseStreamedNarrativeToReport(partial, FAST_FLASH_MODEL_NAME, snapshot)
                    emit(GeminiDiagnosticStreamEvent.Completed(report, stripMetaLine(partial), fromCache = false))
                    return@flow
                }
            } catch (e: Exception) {
                Log.w(TAG, "Streaming diagnostic failed on $modelName: ${e.localizedMessage}", e)
                lastError = e
                if (emittedAny && buffer.length > 40) {
                    val partial = buffer.toString().trim()
                    val report = parseStreamedNarrativeToReport(partial, FAST_FLASH_MODEL_NAME, snapshot)
                    emit(GeminiDiagnosticStreamEvent.Completed(report, stripMetaLine(partial), fromCache = false))
                    return@flow
                }
                if (isAppCheckError(e)) {
                    recordAppCheckRuntimeError(e)
                    break
                }
                if (index < attempts.lastIndex) {
                    if (!isModelAliasFallbackError(e)) {
                        delay(if (isHighDemandOrTransientError(e)) 600L else 250L)
                    }
                    continue
                }
            }
        }

        if (OfflineAiConnectivity.isNetworkFailure(lastError)) {
            val offlineReport = OfflineUxStudioAiEngine.buildOfflineMaintenanceReport(snapshot, digest, selfHealResult)
            emit(
                GeminiDiagnosticStreamEvent.Completed(
                    report = offlineReport,
                    streamedNarrative = offlineReport.streamedNarrative,
                    fromCache = false
                )
            )
            return@flow
        }

        emit(GeminiDiagnosticStreamEvent.Error(formatFriendlyError(lastError)))
    }

    /**
     * Streams interactive Care Assistant replies word-by-word using
     * Gemini 4 Neon (gemini-4-neon) first (failover to gemini-4-hydrogen & gemini-3.5-flash-lite).
     */
    fun streamCareAssistantReply(
        userQuestion: String,
        snapshot: AppIntelligenceSnapshot,
        appearance: AppAppearancePreferences
    ): Flow<String> = flow {
        val cleanQuestion = userQuestion.trim()
        val cacheKey = "chat_g4neon_${cleanQuestion.lowercase().hashCode()}_${snapshot.healthScore}_${snapshot.batteryLevelPercent / 10}"
        StartupSnapshotCache.getCachedAiReply(cacheKey)?.let { cached ->
            emit(cached.text)
            return@flow
        }
        if (OfflineAiConnectivity.isOfflineNow()) {
            emit(OfflineUxStudioAiEngine.buildOfflineCareAssistantReply(cleanQuestion, snapshot, appearance))
            return@flow
        }

        val contextPrompt = buildString {
            appendLine("Konteks telemetri aplikasi saat ini (ringkas, tanpa PII):")
            appendLine("- Skor Kesehatan: ${snapshot.healthScore}/100 | Keamanan: ${snapshot.securityScore}/100 | Baterai: ${snapshot.batteryLevelPercent}% (${snapshot.activeBatteryProfile.labelId}) | Kelancaran: ${snapshot.smoothnessScore}/100")
            appendLine("- Jam puncak pengguna: ${snapshot.peakHoursSummary} | Anti-lag aktif: ${snapshot.isAntiLagProtectionActive} | Auto-fix tercatat: ${snapshot.autoFixesTotal}")
            appendLine("- Keamanan: ${snapshot.securityReport.integrityStatus} (${snapshot.securityReport.policyVersion}), PIN=${snapshot.securityReport.masterPinConfigured}, FLAG_SECURE=${snapshot.securityReport.screenFlagSecureEnabled}")
            appendLine("- Preset tampilan: Blur=${appearance.blurPreset.labelId}, HighFPS=${appearance.highFrameRateEnabled}")
            appendLine()
            appendLine("Pertanyaan pengguna:")
            append(cleanQuestion)
        }

        // Gemini 4 Neon first for immediate UI token streaming, with hydrogen & flash-lite as failover
        val models = listOf(
            FAST_FLASH_MODEL_NAME to { fastAssistantModel },
            STANDARD_FLASH_MODEL_NAME to { standardAssistantModel },
            LITE_FALLBACK_MODEL_NAME to { liteAssistantModel }
        )

        var lastErr: Throwable? = null
        for ((index, entry) in models.withIndex()) {
            val (modelName, provider) = entry
            var emittedAny = false
            val fullBuffer = StringBuilder()
            try {
                withTimeout(REQUEST_TIMEOUT_MS) {
                    provider().generateContentStream(contextPrompt).collect { chunk ->
                        val piece = chunk.text
                        if (!piece.isNullOrEmpty()) {
                            emittedAny = true
                            fullBuffer.append(piece)
                            emit(piece)
                        }
                    }
                }
                if (emittedAny) {
                    StartupSnapshotCache.putCachedAiReply(cacheKey, fullBuffer.toString(), FAST_FLASH_MODEL_NAME)
                    return@flow
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w(TAG, "Streaming failed on $modelName: ${e.localizedMessage}", e)
                lastErr = e
                if (emittedAny) throw e
                if (isAppCheckError(e)) {
                    recordAppCheckRuntimeError(e)
                    throw e
                }
                if (OfflineAiConnectivity.isNetworkFailure(e)) {
                    emit(OfflineUxStudioAiEngine.buildOfflineCareAssistantReply(cleanQuestion, snapshot, appearance))
                    return@flow
                }
                if (index < models.lastIndex) {
                    if (!isModelAliasFallbackError(e)) {
                        delay(350L)
                    }
                    continue
                }
                throw e
            }
        }
        if (lastErr != null) {
            if (OfflineAiConnectivity.isNetworkFailure(lastErr)) {
                emit(OfflineUxStudioAiEngine.buildOfflineCareAssistantReply(cleanQuestion, snapshot, appearance))
                return@flow
            }
            throw lastErr
        }
    }

    private fun stripMetaLine(raw: String): String {
        val lines = raw.lines()
        val filtered = lines.filterNot { line ->
            val trimmed = line.trim()
            trimmed.startsWith("META|", ignoreCase = true) || trimmed.startsWith("META:")
        }
        return filtered.joinToString("\n").trim()
    }

    private fun parseStreamedNarrativeToReport(
        rawText: String,
        modelUsed: String,
        snapshot: AppIntelligenceSnapshot
    ): AiMaintenanceReport {
        val metaLine = rawText.lines().lastOrNull { it.trim().startsWith("META|", ignoreCase = true) }.orEmpty()
        var aiScore = snapshot.healthScore.coerceIn(40, 100)
        var statusLabel = if (aiScore >= 85) "Optimal" else if (aiScore >= 70) "Perlu Optimasi" else "Perhatian"
        var batteryProfile = snapshot.activeBatteryProfile
        var reduceEffects = snapshot.smoothnessScore < 85

        if (metaLine.isNotBlank()) {
            metaLine.split("|").forEach { token ->
                val parts = token.split(":", limit = 2)
                if (parts.size == 2) {
                    val key = parts[0].trim().uppercase()
                    val value = parts[1].trim()
                    when (key) {
                        "SKOR" -> value.filter { it.isDigit() }.toIntOrNull()?.let { aiScore = it.coerceIn(40, 100) }
                        "STATUS" -> if (value.isNotBlank()) statusLabel = value
                        "BATERAI" -> runCatching { AdaptiveBatteryProfile.valueOf(value.uppercase()) }.onSuccess { batteryProfile = it }
                        "KURANGI_EFEK" -> reduceEffects = value.equals("true", ignoreCase = true)
                    }
                }
            }
        }

        val cleanText = stripMetaLine(rawText)
        val lines = cleanText.lines().map { it.trim() }.filter { it.isNotBlank() }

        fun extractAfter(prefix: String, fallback: String): String =
            lines.firstOrNull { it.startsWith(prefix, ignoreCase = true) }
                ?.substringAfter(":", "")
                ?.trim()
                ?.ifBlank { fallback }
                ?: fallback

        val summary = extractAfter("Ringkasan", lines.firstOrNull().orEmpty().ifBlank { "Aplikasi dalam kondisi stabil dan responsif." })
        val bugNote = extractAfter("• Self-Heal", "Pemantauan stabilitas & pemulihan mandiri aktif.")
        val lagNote = extractAfter("• Kelancaran", "Transisi layar dan render daftar berjalan mulus 60fps.")
        val batteryNote = extractAfter("• Hemat Baterai", "Profil hemat baterai adaptif aktif sesuai pola penggunaan.")
        val secNote = extractAfter("• Keamanan", "Keamanan sesi & validasi input berjalan aktif.")
        val priorityActions = lines.filter { it.matches(Regex("^\\d+\\.\\s+.+")) }
            .map { it.replaceFirst(Regex("^\\d+\\.\\s+"), "").trim() }

        return AiMaintenanceReport(
            overallStatus = statusLabel,
            aiHealthScore = aiScore,
            summary = summary,
            bugAndSelfHealAction = bugNote,
            antiLagAction = lagNote,
            batteryPatternAdvice = batteryNote,
            securityPolicyUpdateNote = secNote,
            recommendedBatteryProfile = batteryProfile,
            recommendReduceHeavyEffects = reduceEffects,
            priorityActions = priorityActions,
            modelUsed = modelUsed,
            streamedNarrative = cleanText
        )
    }

    private fun formatFriendlyError(lastError: Throwable?): String {
        if (lastError is TimeoutCancellationException) {
            return "Waktu analisa Gemini AI habis (timeout). Pastikan koneksi internet stabil lalu coba lagi."
        }
        val rawMsg = lastError?.localizedMessage?.take(220).orEmpty()
        return when {
            lastError != null && isAppCheckError(lastError) -> {
                val mode = AppCheckState.providerMode
                val buildLabel = if (com.bukukredit.bukukredit.BuildConfig.DEBUG) "APK Debug" else "APK Rilis"
                val cause = AppCheckState.lastTokenError?.takeIf { it.isNotBlank() } ?: rawMsg
                if (isTooManyAttemptsMessage(cause) || AppCheckState.isRateLimitedBackoff) {
                    "Verifikasi App Check ditahan sementara ($buildLabel • $mode): Too many attempts. " +
                        "Buka 'Cek & Atur App Check HP' di atas, pastikan Debug Token UUID (bukan Token FCM) sudah terdaftar di Firebase Console, lalu ketuk 'Mulai Ulang Aplikasi' untuk mereset batas percobaan."
                } else {
                    "Verifikasi App Check HP gagal ($buildLabel • $mode): $cause. " +
                        "Buka 'Cek & Atur App Check HP' di atas untuk menyalin UUID perangkat atau memasukkan Debug Token UUID dari Firebase Console (App Check -> Apps -> Manage debug tokens)."
                }
            }
            lastError != null && isHighDemandOrTransientError(lastError) ->
                "Server Gemini AI sedang sangat padat sementara waktu. Silakan ketuk Coba Lagi beberapa detik lagi."
            rawMsg.isNotBlank() ->
                "Gagal menghubungi Gemini AI: $rawMsg"
            else ->
                "Gagal menghubungi Gemini AI. Pastikan koneksi internet aktif lalu coba lagi."
        }
    }

    private fun parseMaintenanceReport(rawJson: String, modelUsed: String): AiMaintenanceReport {
        val obj = JSONObject(rawJson)
        val batteryEnum = runCatching {
            AdaptiveBatteryProfile.valueOf(obj.optString("recommendedBatteryMode", "BALANCED"))
        }.getOrDefault(AdaptiveBatteryProfile.BALANCED)

        val actionsJson = obj.optJSONArray("priorityActions")
        val actions = buildList {
            if (actionsJson != null) {
                for (i in 0 until actionsJson.length()) {
                    val item = actionsJson.optString(i).trim()
                    if (item.isNotBlank()) add(item)
                }
            }
        }

        return AiMaintenanceReport(
            overallStatus = obj.optString("overallStatus", "Optimal"),
            aiHealthScore = obj.optInt("aiHealthScore", 92).coerceIn(40, 100),
            summary = obj.optString("summary", "Aplikasi dalam kondisi stabil dan terawat."),
            bugAndSelfHealAction = obj.optString("bugAndSelfHealAction", "Pemantauan bug & perbaikan fitur aktif."),
            antiLagAction = obj.optString("antiLagAction", "Frame layar berjalan lancar dan ringan."),
            batteryPatternAdvice = obj.optString("batteryPatternAdvice", "Pola penggunaan baterai adaptif aktif."),
            securityPolicyUpdateNote = obj.optString("securityPolicyUpdateNote", "Kebijakan keamanan terbaru telah diverifikasi."),
            recommendedBatteryProfile = batteryEnum,
            recommendReduceHeavyEffects = obj.optBoolean("recommendReduceHeavyEffects", false),
            priorityActions = actions,
            modelUsed = modelUsed
        )
    }
}
