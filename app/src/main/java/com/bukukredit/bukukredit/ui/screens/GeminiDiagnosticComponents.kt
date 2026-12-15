package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.VerifiedUser
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.service.AiMaintenanceReport
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.GeminiAppIntelligenceService
import com.bukukredit.bukukredit.ui.components.AiStreamingSkeletonPlaceholder
import com.bukukredit.bukukredit.ui.components.rememberSkeletonPulseAlpha
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Modular live-streaming card that displays Gemini 4 Neon diagnostic text
 * word-by-word as chunks arrive, with a GPU-pulsing skeleton before the first token.
 */
@Composable
fun GeminiStreamingDiagnosticCard(
    streamedText: String,
    modelUsed: String,
    modifier: Modifier = Modifier
) {
    if (streamedText.isBlank()) {
        AiStreamingSkeletonPlaceholder(
            modelLabel = modelUsed,
            modifier = modifier
        )
        return
    }
    val cursorAlpha = rememberSkeletonPulseAlpha()
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("gemini_live_streaming_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { alpha = cursorAlpha }
                    )
                    Text(
                        text = "Streaming Gemini 4 Neon...",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = modelUsed,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "$streamedText ▍",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun GeminiDiagnosticResultCard(
    report: AiMaintenanceReport,
    appliedNote: String?,
    fromCache: Boolean = false
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gemini_diagnostic_result_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Laporan Gemini AI • ${report.overallStatus}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "${report.aiHealthScore}/100",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "⚡ ${report.modelUsed}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                if (fromCache) {
                    Surface(
                        color = LedgerTokens.InflowGreen.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Cache Instan",
                            style = MaterialTheme.typography.labelSmall,
                            color = LedgerTokens.InflowGreen,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (report.streamedNarrative.isNotBlank()) {
                Text(
                    text = report.streamedNarrative,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Text(
                    text = report.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = "• Self-Heal & Bug: ${report.bugAndSelfHealAction}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• Anti-Lag: ${report.antiLagAction}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• Pola Baterai (${report.recommendedBatteryProfile.labelId}): ${report.batteryPatternAdvice}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "• Update Keamanan: ${report.securityPolicyUpdateNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (report.priorityActions.isNotEmpty()) {
                    Text(
                        text = "Langkah Prioritas:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    report.priorityActions.forEachIndexed { index, item ->
                        Text(
                            text = "${index + 1}. $item",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!appliedNote.isNullOrBlank()) {
                Surface(
                    color = LedgerTokens.InflowGreen.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = LedgerTokens.InflowGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = appliedNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * Streaming interactive Care Assistant powered by Gemini 4 Neon.
 * Displays an instant skeleton placeholder before the first token and streams
 * text word-by-word with smooth auto-scroll.
 */
@Composable
fun GeminiCareAssistantDialog(
    appearancePrefs: AppAppearancePreferences,
    onDismiss: () -> Unit
) {
    val snapshot by AppIntelligenceGuardian.snapshot.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var question by remember { mutableStateOf("") }
    var streamedAnswer by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isStreaming by remember { mutableStateOf(false) }
    val answerScrollState = rememberScrollState()

    val quickPrompts = remember {
        listOf(
            "Cek penyebab lag & cara lebih mulus 60fps",
            "Tips hemat baterai sesuai pola saya",
            "Audit keamanan akun & data saat ini",
            "Cara cegah error & stuck sinkronisasi"
        )
    }

    LaunchedEffect(streamedAnswer.length) {
        if (isStreaming && streamedAnswer.isNotEmpty()) {
            answerScrollState.scrollTo(answerScrollState.maxValue)
        }
    }

    fun askGemini(promptText: String) {
        val clean = promptText.trim()
        if (clean.isBlank() || isStreaming) return
        scope.launch {
            isStreaming = true
            errorText = null
            streamedAnswer = ""
            try {
                GeminiAppIntelligenceService.streamCareAssistantReply(
                    userQuestion = clean,
                    snapshot = snapshot,
                    appearance = appearancePrefs
                ).collect { chunk ->
                    streamedAnswer += chunk
                }
                if (streamedAnswer.isBlank()) {
                    errorText = "Gemini AI belum memberikan jawaban. Silakan coba lagi."
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                errorText = "Gagal menghubungi Gemini AI: ${e.localizedMessage ?: "periksa koneksi internet"}"
            } finally {
                isStreaming = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text("Asisten AI Perawatan & Keamanan", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Gemini 4 Neon • ${GeminiAppIntelligenceService.FAST_FLASH_MODEL_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickPrompts.forEach { preset ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                question = preset
                                askGemini(preset)
                            },
                            label = { Text(preset, maxLines = 1) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        placeholder = { Text("Tanya soal lag, bug, baterai, atau keamanan...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_care_question_input")
                    )
                    IconButton(
                        onClick = { askGemini(question) },
                        enabled = !isStreaming && question.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_care_send_button")
                    ) {
                        if (isStreaming) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Kirim pertanyaan ke Gemini AI",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (errorText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BugReport,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = errorText.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                if (isStreaming && streamedAnswer.isBlank()) {
                    AiStreamingSkeletonPlaceholder(modelLabel = GeminiAppIntelligenceService.FAST_FLASH_MODEL_NAME)
                } else if (streamedAnswer.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(answerScrollState)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = if (isStreaming) "$streamedAnswer ▍" else streamedAnswer,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}
