package com.bukukredit.bukukredit.service

import android.util.Log
import com.bukukredit.bukukredit.data.model.AiManagedFeature
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

data class AiAccessPlanProposal(
    val planTitle: String,
    val explanation: String,
    val recommendedFeatureIds: List<String>,
    val cautionNote: String
)

/**
 * Layanan Gemini AI (Firebase AI Logic) khusus untuk AI Studio Izin Akses Fitur Super User.
 * Menerjemahkan perintah bahasa Indonesia alami dari Master Super Admin menjadi daftar
 * fitur AI yang tepat, aman, dan mudah ditinjau sebelum disimpan ke Firestore.
 */
object GeminiAiAccessManagerService {
    private const val TAG = "GeminiAiAccessMgr"
    private const val PRIMARY_MODEL = "gemini-4-neon"
    private const val FALLBACK_MODEL = "gemini-4-hydrogen"
    private const val PRIMARY_TIMEOUT_MS = 30_000L
    private const val FALLBACK_TIMEOUT_MS = 45_000L

    private val accessPlanSchema = Schema.obj(
        properties = mapOf(
            "planTitle" to Schema.string("Judul singkat paket izin akses yang disarankan (maksimal 5 kata)"),
            "explanation" to Schema.string("Penjelasan 2 kalimat dalam Bahasa Indonesia yang sangat mudah dipahami mengenai alasan pemilihan fitur tersebut"),
            "recommendedFeatureIds" to Schema.array(
                items = Schema.enumeration(
                    AiManagedFeature.entries.map { it.id },
                    "ID fitur AI yang diizinkan aktif"
                ),
                description = "Daftar final ID fitur AI yang diaktifkan untuk target Super User"
            ),
            "cautionNote" to Schema.string("Catatan singkat opsional (1 kalimat) tentang fitur yang sengaja tetap disembunyikan atau tips penggunaan")
        )
    )

    private fun buildModel(modelName: String): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.2f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = accessPlanSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = if (modelName.contains("flash-lite", ignoreCase = true)) {
                        ThinkingLevel.MINIMAL
                    } else {
                        ThinkingLevel.LOW
                    }
                }
            }
        )
    }

    private val primaryModel by lazy { buildModel(PRIMARY_MODEL) }
    private val fallbackModel by lazy { buildModel(FALLBACK_MODEL) }

    suspend fun planFeatureAccessFromPrompt(
        adminPrompt: String,
        targetLicense: SuperUserLicense?,
        isBulkAllActive: Boolean,
        currentSelectedIds: Set<String>
    ): BusinessAiResult<AiAccessPlanProposal> {
        val cleanPrompt = adminPrompt.trim()
        if (cleanPrompt.isBlank()) {
            return BusinessAiResult.Error("Tulis perintah atau kebutuhan izin fitur terlebih dahulu.")
        }
        if (OfflineAiConnectivity.isOfflineNow()) {
            return OfflineUxStudioAiEngine.planFeatureAccessOffline(
                adminPrompt = cleanPrompt,
                targetLicense = targetLicense,
                isBulkAllActive = isBulkAllActive,
                currentSelectedIds = currentSelectedIds
            )
        }

        val targetDesc = if (isBulkAllActive || targetLicense == null) {
            "TARGET: Semua Super User aktif secara massal."
        } else {
            "TARGET SUPER USER: ${targetLicense.displayName.ifBlank { targetLicense.email }} (${targetLicense.email}), " +
                "Status=${if (targetLicense.active) "Aktif" else "Diblokir"}, " +
                "SisaHari=${targetLicense.remainingDaysCeil()}, " +
                "Mode=${targetLicense.allowedAppModeEnum().shortLabel}, " +
                "Tag=${targetLicense.adminTag.ifBlank { "-" }}, " +
                "Catatan=${targetLicense.notes.ifBlank { "-" }}"
        }

        val catalogText = buildString {
            AiManagedFeature.entries.forEach { f ->
                val stateTag = if (currentSelectedIds.contains(f.id)) "AKTIF" else "SEMBUNYI"
                appendLine("- ${f.id} [${f.category.titleId} | ${f.tier.labelId} | saat ini: $stateTag]: ${f.title} (${f.menuLocation}) — ${f.description}")
            }
        }

        val prompt = buildString {
            appendLine("Anda adalah Asisten AI Pengatur Izin Akses Fitur di Mode Super Admin aplikasi BukuKredit.")
            appendLine(targetDesc)
            appendLine("Daftar lengkap ${AiManagedFeature.entries.size} fitur AI yang tersedia beserta status saat ini:")
            appendLine(catalogText)
            appendLine("PERINTAH MASTER SUPER ADMIN:")
            appendLine(cleanPrompt)
            appendLine()
            appendLine("ATURAN PENTING:")
            appendLine("1. Kembalikan daftar FINAL `recommendedFeatureIds` berisi SEMUA ID fitur yang seharusnya AKTIF setelah perintah dijalankan.")
            appendLine("2. Jika admin meminta 'tambahkan/buka X', pertahankan fitur yang saat ini sudah AKTIF lalu tambahkan X.")
            appendLine("3. Jika admin meminta 'matikan/sembunyikan Y', pertahankan fitur AKTIF lainnya dan keluarkan Y.")
            appendLine("4. Jika admin meminta paket baru (misal 'hanya fitur penagihan', 'paket hemat', 'tutup semua', 'buka semua', atau 'rekomendasikan'), susun daftar final terbaik yang paling pas.")
            appendLine("5. Gunakan Bahasa Indonesia sederhana, hangat, dan sangat mudah dipahami.")
        }

        val models = listOf(
            Triple(PRIMARY_MODEL, PRIMARY_TIMEOUT_MS) { primaryModel },
            Triple(FALLBACK_MODEL, FALLBACK_TIMEOUT_MS) { fallbackModel }
        )
        var lastError = "Gagal menghubungi Asisten AI Izin Akses."
        var lastThrowable: Throwable? = null

        for ((modelName, timeoutMs, provider) in models) {
            try {
                val raw = withTimeout(timeoutMs) {
                    provider().generateContent(prompt).text
                }
                if (raw.isNullOrBlank()) {
                    lastError = "AI tidak mengembalikan jawaban. Coba ulangi perintah."
                    continue
                }
                val cleanRaw = raw.trim()
                    .removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```")
                    .trim()
                val json = JSONObject(cleanRaw)
                val idsArr: JSONArray? = json.optJSONArray("recommendedFeatureIds")
                val rawIds = mutableListOf<String>()
                if (idsArr != null) {
                    for (i in 0 until idsArr.length()) {
                        val id = idsArr.optString(i, "").trim()
                        if (id.isNotEmpty()) rawIds.add(id)
                    }
                }
                val sanitizedIds = AiManagedFeature.sanitizeIds(rawIds)
                val proposal = AiAccessPlanProposal(
                    planTitle = json.optString("planTitle", "Rencana Izin Fitur AI").trim().ifBlank { "Rencana Izin Fitur AI" },
                    explanation = json.optString("explanation", "Izin fitur AI disesuaikan mengikuti perintah Anda.").trim(),
                    recommendedFeatureIds = sanitizedIds,
                    cautionNote = json.optString("cautionNote", "").trim()
                )
                return BusinessAiResult.Success(proposal, PRIMARY_MODEL)
            } catch (te: TimeoutCancellationException) {
                Log.w(TAG, "AI access planner timed out on $modelName after ${timeoutMs}ms")
                lastThrowable = te
                lastError = "Asisten AI melebihi batas waktu. Coba lagi saat koneksi stabil."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "AI access planner failed on $modelName: ${e.message}")
                lastThrowable = e
                val msg = e.localizedMessage.orEmpty()
                lastError = msg.takeIf { it.isNotBlank() } ?: "Gagal menyusun rencana izin AI."
                if (OfflineAiConnectivity.isNetworkFailure(e)) break
                if (!msg.contains("not found", ignoreCase = true) && !msg.contains("404", ignoreCase = true)) {
                    delay(200L)
                }
            }
        }
        if (OfflineAiConnectivity.isNetworkFailure(lastThrowable)) {
            return OfflineUxStudioAiEngine.planFeatureAccessOffline(
                adminPrompt = cleanPrompt,
                targetLicense = targetLicense,
                isBulkAllActive = isBulkAllActive,
                currentSelectedIds = currentSelectedIds
            )
        }
        return BusinessAiResult.Error(lastError)
    }
}
