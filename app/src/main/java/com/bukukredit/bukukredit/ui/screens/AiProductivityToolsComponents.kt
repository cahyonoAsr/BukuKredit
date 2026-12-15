package com.bukukredit.bukukredit.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bukukredit.bukukredit.data.model.AiFeatureAccessPolicy
import com.bukukredit.bukukredit.data.model.AiManagedFeature
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.SuperUserChatMessage
import com.bukukredit.bukukredit.service.AiChatAssistResult
import com.bukukredit.bukukredit.service.AiDailyBriefingScript
import com.bukukredit.bukukredit.service.AiDueDateInsight
import com.bukukredit.bukukredit.service.AiParsedWaPayment
import com.bukukredit.bukukredit.service.AiProductFormatSuggestion
import com.bukukredit.bukukredit.service.BusinessAiResult
import com.bukukredit.bukukredit.service.GeminiUxStudioAiService
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.SyncDialogWindowSecureFlag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

/**
 * Mengontrol visibilitas seluruh fitur AI terbaru secara granular per fitur.
 * Master Super User selalu aktif semua (19/19); Super User lain mengikuti izin dari AI Studio Super Admin.
 */
val LocalAiFeatureAccess = compositionLocalOf { AiFeatureAccessPolicy() }

val LocalNewAiFeaturesVisible = compositionLocalOf { false }

// ==================== #13: AI SMART PRIVACY SHIELD BAR (DASHBOARD) ====================

@Composable
fun AiSmartPrivacyShieldBar(
    isPrivacyShieldActive: Boolean,
    onTogglePrivacyShield: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isPrivacyShieldActive) {
            LedgerTokens.DueSoonAmber.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (isPrivacyShieldActive) LedgerTokens.DueSoonAmber else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onTogglePrivacyShield(!isPrivacyShieldActive) }
            .testTag("dashboard_smart_privacy_shield_bar")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isPrivacyShieldActive) Icons.Rounded.VisibilityOff else Icons.Rounded.PrivacyTip,
                    contentDescription = "Mode Privasi Cerdas",
                    tint = if (isPrivacyShieldActive) LedgerTokens.DueSoonAmber else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = if (isPrivacyShieldActive) {
                            "Perisai Privasi Aktif (Aman di Depan Pelanggan)"
                        } else {
                            "Mode Privasi di Depan Pelanggan"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isPrivacyShieldActive) {
                            "Total omzet & piutang toko disamarkan. Ketuk lagi untuk menampilkan."
                        } else {
                            "1 ketukan samarkan total piutang & saldo saat layar dilihat pelanggan."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = if (isPrivacyShieldActive) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ==================== #8: AI DAILY AUDIO BRIEFING BAR (DASHBOARD) ====================

@Composable
fun AiDailyAudioBriefingBar(
    data: LedgerWorkspaceData,
    onOpenUxStudio: (AiUxStudioTab) -> Unit,
    onOpenHeatCalendar: () -> Unit,
    onOpenPasteWaTransaction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var briefing by remember { mutableStateOf<AiDailyBriefingScript?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var ttsReady by remember { mutableStateOf(false) }
    val ttsEngine = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale("id", "ID")
                ttsReady = true
            }
        }
        engine
    }

    DisposableEffect(ttsEngine) {
        onDispose {
            runCatching {
                ttsEngine?.stop()
                ttsEngine?.shutdown()
            }
        }
    }

    fun speakText(script: String) {
        val clean = script.trim()
        if (clean.isBlank()) return
        if (ttsReady) {
            ttsEngine?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "bukukredit_daily_brief")
            isSpeaking = true
        }
    }

    val aiAccess = LocalAiFeatureAccess.current
    val showAudio = aiAccess.isEnabled(AiManagedFeature.AI_AUDIO_BRIEFING)
    val showCalendar = aiAccess.isEnabled(AiManagedFeature.AI_HEAT_CALENDAR)
    val showPasteWa = aiAccess.isEnabled(AiManagedFeature.AI_PASTE_WA_TRANSACTION)
    val showUxStudio = aiAccess.isEnabled(AiManagedFeature.AI_UX_STUDIO_HUB)
    val hasAnyShortcut = showCalendar || showPasteWa || showUxStudio

    if (!showAudio && !hasAnyShortcut) return

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_ai_productivity_strip")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showAudio) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Ringkasan Suara Harian AI",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Ringkasan Suara & Alat Cepat AI",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Dengarkan laporan 20 detik serta pintasan cepat produktivitas AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                    if (isSpeaking) {
                        FilledTonalButton(
                            onClick = {
                                ttsEngine?.stop()
                                isSpeaking = false
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(40.dp).testTag("ai_audio_briefing_stop")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Stop")
                        }
                    } else {
                        FilledTonalButton(
                            onClick = {
                                val existing = briefing
                                if (existing != null) {
                                    speakText(existing.spokenScript)
                                } else {
                                    isLoading = true
                                    errorMsg = null
                                    scope.launch {
                                        when (val res = GeminiUxStudioAiService.generateDailyAudioBriefing(data)) {
                                            is BusinessAiResult.Success -> {
                                                briefing = res.data
                                                speakText(res.data.spokenScript)
                                            }
                                            is BusinessAiResult.Error -> errorMsg = res.message
                                        }
                                        isLoading = false
                                    }
                                }
                            },
                            enabled = !isLoading,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(40.dp).testTag("ai_audio_briefing_play")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Putar")
                            }
                        }
                    }
                }

                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }

                briefing?.let { b ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(b.headline, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(b.spokenScript, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else {
                Text(
                    text = "Alat Cepat Produktivitas AI",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (hasAnyShortcut) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showCalendar) {
                        OutlinedButton(
                            onClick = onOpenHeatCalendar,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.height(44.dp).testTag("dashboard_heat_calendar_button")
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kalender Jatuh Tempo")
                        }
                    }
                    if (showPasteWa) {
                        OutlinedButton(
                            onClick = onOpenPasteWaTransaction,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.height(44.dp).testTag("dashboard_paste_wa_button")
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tempel WA -> Bayar")
                        }
                    }
                    if (showUxStudio) {
                        OutlinedButton(
                            onClick = { onOpenUxStudio(AiUxStudioTab.THEME_COMFORT) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.height(44.dp).testTag("dashboard_ux_studio_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Studio Tampilan AI")
                        }
                        OutlinedButton(
                            onClick = { onOpenUxStudio(AiUxStudioTab.GUIDE_HELPER) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.height(44.dp).testTag("dashboard_guide_ai_button")
                        ) {
                            Text("Panduan Baru")
                        }
                    }
                }
            }
        }
    }
}

// ==================== #7: AI PRODUCT FORMATTER INLINE BAR (CatalogScreen ProductFormDialog) ====================

@Composable
fun AiProductFormatterInlineBar(
    rawName: String,
    cashPriceText: String,
    defaultMarginPercent: Double,
    isHutangMode: Boolean,
    onApplySuggestion: (AiProductFormatSuggestion) -> Unit
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var suggestion by remember { mutableStateOf<AiProductFormatSuggestion?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text("Pelengkap Katalog AI", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = {
                        isLoading = true
                        errorMsg = null
                        scope.launch {
                            val cashVal = cashPriceText.filter(Char::isDigit).toLongOrNull() ?: 0L
                            when (
                                val res = GeminiUxStudioAiService.formatProductCatalogDraft(
                                    rawName = rawName,
                                    cashPrice = cashVal,
                                    defaultMarginPercent = defaultMarginPercent,
                                    isHutangMode = isHutangMode
                                )
                            ) {
                                is BusinessAiResult.Success -> suggestion = res.data
                                is BusinessAiResult.Error -> errorMsg = res.message
                            }
                            isLoading = false
                        }
                    },
                    enabled = !isLoading && rawName.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp).testTag("ai_format_product_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Rapikan Otomatis", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            errorMsg?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
            suggestion?.let { sug ->
                Text(
                    text = "Saran: ${sug.cleanName} • Kategori: ${sug.suggestedCategory} • Margin: ${String.format(Locale.US, "%.1f", sug.recommendedMarginPercent)}%",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                if (sug.marketingHook.isNotBlank()) {
                    Text(sug.marketingHook, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = { onApplySuggestion(sug) },
                    modifier = Modifier.fillMaxWidth().height(40.dp).testTag("ai_apply_product_format_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Terapkan ke Formulir")
                }
            }
        }
    }
}

// ==================== #9: AI CHAT SUMMARY & SMART REPLY BAR (SuperUserChatSheet) ====================

@Composable
fun AiSuperUserChatAssistBar(
    messages: List<SuperUserChatMessage>,
    isMaster: Boolean,
    onSelectReplyDraft: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<AiChatAssistResult?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text("AI Ringkas Chat & Balasan Cepat", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = {
                    isLoading = true
                    errorMsg = null
                    scope.launch {
                        when (val res = GeminiUxStudioAiService.summarizeChatAndSuggestReplies(messages, isMaster)) {
                            is BusinessAiResult.Success -> result = res.data
                            is BusinessAiResult.Error -> errorMsg = res.message
                        }
                        isLoading = false
                    }
                },
                enabled = !isLoading && messages.isNotEmpty(),
                modifier = Modifier.testTag("ai_chat_smart_reply_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (result == null) "Buat Saran" else "Perbarui")
                }
            }
        }

        errorMsg?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
        }

        result?.let { res ->
            if (res.summaryBullets.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        res.summaryBullets.forEach { b ->
                            Text("• $b", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            if (res.quickReplies.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    res.quickReplies.forEachIndexed { index, reply ->
                        FilterChip(
                            selected = false,
                            onClick = { onSelectReplyDraft(reply) },
                            label = { Text(reply, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("ai_chat_reply_chip_$index")
                        )
                    }
                }
            }
        }
    }
}

// ==================== #10: GUIDED CREDIT FORM MODE BAR (CreateCreditDialog) ====================

@Composable
fun GuidedCreditFormModeBar(
    guidedMode: Boolean,
    guidedStep: Int,
    onToggleGuidedMode: (Boolean) -> Unit,
    onSelectStep: (Int) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.50f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (guidedMode) "Mode Bertahap (Langkah ${guidedStep + 1}/3)" else "Mode Formulir Lengkap",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                FilterChip(
                    selected = guidedMode,
                    onClick = { onToggleGuidedMode(!guidedMode) },
                    label = { Text(if (guidedMode) "Tampilan Lengkap" else "Mode Bertahap 1-2-3") },
                    modifier = Modifier.testTag("create_credit_guided_mode_toggle")
                )
            }

            if (guidedMode) {
                val labels = listOf("1. Pelanggan", "2. Nominal", "3. Perjanjian")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    labels.forEachIndexed { index, label ->
                        FilterChip(
                            selected = guidedStep == index,
                            onClick = { onSelectStep(index) },
                            label = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

// ==================== #5: AI PHOTO-TO-FORM DIALOG (ReportsScreen) ====================

@Composable
fun AiPhotoToFormDialog(
    isHutangMode: Boolean,
    onDismiss: () -> Unit,
    onSaveCashflow: (EntryType, String, Long, PaymentMethod, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var entryType by remember { mutableStateOf(EntryType.EXPENSE) }
    var titleText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.TUNAI) }
    var notesText by remember { mutableStateOf("") }
    var statusSummary by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isScanning = true
            errorMsg = null
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }.getOrNull()
                }
                if (bmp == null) {
                    errorMsg = "Gagal membuka foto yang dipilih."
                    isScanning = false
                    return@launch
                }
                pickedBitmap = bmp
                when (val res = GeminiUxStudioAiService.parsePaperNotePhotoToForm(bmp, isHutangMode)) {
                    is BusinessAiResult.Success -> {
                        val ext = res.data
                        entryType = ext.entryType
                        titleText = ext.title
                        amountText = ext.amountRupiah.takeIf { it > 0L }?.toString().orEmpty()
                        method = ext.paymentMethod
                        notesText = ext.notes
                        statusSummary = ext.confidenceSummary
                    }
                    is BusinessAiResult.Error -> errorMsg = res.message
                }
                isScanning = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.DocumentScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Foto Nota -> Laporan (AI)")
            }
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Text(
                        text = "Pilih foto nota belanja atau catatan kertas, AI otomatis mengisi formulir Arus Kas untuk Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    Button(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !isScanning,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_photo_to_form_pick_button")
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Membaca Foto Nota...")
                        } else {
                            Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (pickedBitmap == null) "Pilih Foto Nota / Catatan" else "Ganti Foto Nota")
                        }
                    }
                }
                pickedBitmap?.let { bmp ->
                    item {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Foto Nota Terpilih",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
                statusSummary?.let { sum ->
                    item {
                        Text(sum, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                errorMsg?.let { err ->
                    item {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = entryType == EntryType.EXPENSE,
                            onClick = { entryType = EntryType.EXPENSE },
                            label = { Text("Pengeluaran") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = entryType == EntryType.OTHER_INCOME,
                            onClick = { entryType = EntryType.OTHER_INCOME },
                            label = { Text("Pemasukan Lain") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { titleText = it },
                        label = { Text("Judul Transaksi *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter(Char::isDigit) },
                        label = { Text("Nominal (Rp) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        PaymentMethod.entries.forEach { pm ->
                            FilterChip(
                                selected = method == pm,
                                onClick = { method = pm },
                                label = { Text(pm.labelId) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Catatan") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    if (titleText.isBlank() || amt <= 0L) {
                        errorMsg = "Lengkapi judul transaksi dan nominal lebih dari 0."
                        return@Button
                    }
                    onSaveCashflow(entryType, titleText.trim(), amt, method, notesText.trim())
                    onDismiss()
                },
                modifier = Modifier.testTag("ai_photo_to_form_save_button")
            ) {
                Text("Simpan ke Laporan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

// ==================== #11: AI SMART HEAT CALENDAR DIALOG ====================

@Composable
fun AiSmartHeatCalendarDialog(
    data: LedgerWorkspaceData,
    onQuickPayCredit: (CreditContract) -> Unit,
    onDismiss: () -> Unit
) {
    val isScreenSecure = LocalScreenSecurityEnabled.current
    val scope = rememberCoroutineScope()
    val initialCal = remember { Calendar.getInstance() }
    var currentYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var currentMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) } // 0-based
    var selectedDay by remember { mutableIntStateOf(initialCal.get(Calendar.DAY_OF_MONTH)) }

    var isAnalyzingDay by remember { mutableStateOf(false) }
    var dayInsight by remember { mutableStateOf<AiDueDateInsight?>(null) }
    var insightError by remember { mutableStateOf<String?>(null) }

    val activeCredits = remember(data.credits) {
        data.credits.filter { it.statusEnum() == CreditStatus.ACTIVE }
    }

    val creditsByDayOfMonth = remember(activeCredits, currentYear, currentMonth) {
        val map = mutableMapOf<Int, MutableList<CreditContract>>()
        val cal = Calendar.getInstance()
        activeCredits.forEach { credit ->
            if (credit.nextDueDateMillis > 0L) {
                cal.timeInMillis = credit.nextDueDateMillis
                if (cal.get(Calendar.YEAR) == currentYear && cal.get(Calendar.MONTH) == currentMonth) {
                    val d = cal.get(Calendar.DAY_OF_MONTH)
                    map.getOrPut(d) { mutableListOf() }.add(credit)
                }
            }
        }
        map
    }

    val daysInMonth = remember(currentYear, currentMonth) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    val firstDayOffset = remember(currentYear, currentMonth) {
        val dow = Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }.get(Calendar.DAY_OF_WEEK) // 1 = Sun .. 7 = Sat
        (dow + 5) % 7 // Monday = 0 .. Sunday = 6
    }

    val selectedDayContracts = creditsByDayOfMonth[selectedDay].orEmpty()
    val monthLabel = FormatUtils.formatMonthYear(currentYear, currentMonth)
    val selectedDateLabel = "$selectedDay $monthLabel"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SyncDialogWindowSecureFlag(secure = isScreenSecure)
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 24.dp)
                .testTag("ai_heat_calendar_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Kalender Visual Jatuh Tempo AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Hijau aman • Kuning padat • Merah menunggak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup Kalender")
                        }
                    }
                }

                // Month navigation
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = {
                            if (currentMonth == 0) {
                                currentMonth = 11
                                currentYear -= 1
                            } else {
                                currentMonth -= 1
                            }
                            selectedDay = 1
                            dayInsight = null
                        }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Bulan Sebelumnya")
                        }
                        Text(monthLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        IconButton(onClick = {
                            if (currentMonth == 11) {
                                currentMonth = 0
                                currentYear += 1
                            } else {
                                currentMonth += 1
                            }
                            selectedDay = 1
                            dayInsight = null
                        }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Bulan Berikutnya")
                        }
                    }
                }

                // Day headers + Calendar Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach { d ->
                                Text(
                                    text = d,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val totalCells = firstDayOffset + daysInMonth
                        val rows = (totalCells + 6) / 7
                        for (row in 0 until rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (col in 0 until 7) {
                                    val cellIndex = row * 7 + col
                                    val dayNum = cellIndex - firstDayOffset + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val listForDay = creditsByDayOfMonth[dayNum].orEmpty()
                                        val hasOverdue = listForDay.any { it.dueUrgency() == DueUrgency.OVERDUE }
                                        val isSelected = selectedDay == dayNum
                                        val heatColor = when {
                                            listForDay.isEmpty() -> MaterialTheme.colorScheme.surfaceContainerLow
                                            hasOverdue || listForDay.size >= 4 -> LedgerTokens.OutflowRed.copy(alpha = 0.22f)
                                            else -> LedgerTokens.DueSoonAmber.copy(alpha = 0.26f)
                                        }
                                        val dotColor = when {
                                            listForDay.isEmpty() -> LedgerTokens.InflowGreen.copy(alpha = 0.35f)
                                            hasOverdue || listForDay.size >= 4 -> LedgerTokens.OutflowRed
                                            else -> LedgerTokens.DueSoonAmber
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(heatColor)
                                                .border(
                                                    width = if (isSelected) 2.dp else 0.5.dp,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    selectedDay = dayNum
                                                    dayInsight = null
                                                    insightError = null
                                                }
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = dayNum.toString(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                )
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Selected Day Detail + AI Strategy Button
                item {
                    HorizontalDivider()
                    Spacer(Modifier.height(4.dp))
                    val dayTotal = selectedDayContracts.sumOf { it.installmentAmount.coerceAtMost(it.remainingBalance) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tanggal $selectedDateLabel", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${selectedDayContracts.size} tagihan • Estimasi ${FormatUtils.formatRupiah(dayTotal)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selectedDayContracts.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = {
                                    isAnalyzingDay = true
                                    insightError = null
                                    scope.launch {
                                        when (val res = GeminiUxStudioAiService.analyzeDueDateInsight(selectedDateLabel, selectedDayContracts)) {
                                            is BusinessAiResult.Success -> dayInsight = res.data
                                            is BusinessAiResult.Error -> insightError = res.message
                                        }
                                        isAnalyzingDay = false
                                    }
                                },
                                enabled = !isAnalyzingDay,
                                modifier = Modifier.testTag("ai_heat_calendar_analyze_btn")
                            ) {
                                if (isAnalyzingDay) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Strategi AI")
                                }
                            }
                        }
                    }
                }

                insightError?.let { err ->
                    item { Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                }

                dayInsight?.let { ins ->
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Status Beban: ${ins.priorityLabel}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                Text(ins.summary, style = MaterialTheme.typography.bodySmall)
                                ins.actionTips.forEach { tip ->
                                    Text("• $tip", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                if (selectedDayContracts.isEmpty()) {
                    item {
                        Text(
                            text = "Tidak ada kontrak jatuh tempo pada tanggal $selectedDateLabel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(selectedDayContracts, key = { "hcal_${it.id}" }) { contract ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(contract.customerName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${contract.productName} • Tagihan ${FormatUtils.formatRupiah(contract.installmentAmount.coerceAtMost(contract.remainingBalance))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        onDismiss()
                                        onQuickPayCredit(contract)
                                    },
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Text("Bayar")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== #12: AI PASTE WHATSAPP MESSAGE TO TRANSACTION DIALOG ====================

@Composable
fun AiPasteWhatsAppTransactionDialog(
    data: LedgerWorkspaceData,
    onDirectRecordPayment: (CreditContract, Long, PaymentMethod, String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val activeCredits = remember(data.credits) {
        data.credits.filter { it.statusEnum() == CreditStatus.ACTIVE }
    }

    var rawMessage by remember { mutableStateOf("") }
    var isParsing by remember { mutableStateOf(false) }
    var parsed by remember { mutableStateOf<AiParsedWaPayment?>(null) }
    var selectedCreditId by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.TRANSFER) }
    var notesText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Tempel Pesan WA -> Transaksi (AI)")
            }
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Text(
                        text = "Tempel pesan konfirmasi transfer/bayar dari WhatsApp, AI langsung mencocokkan nama pelanggan, nominal, dan metode bayar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item {
                    OutlinedButton(
                        onClick = {
                            val clipText = clipboard.getText()?.text.orEmpty()
                            if (clipText.isNotBlank()) {
                                rawMessage = clipText
                                errorMsg = null
                            } else {
                                errorMsg = "Clipboard masih kosong. Salin dulu pesan dari WhatsApp."
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("ai_paste_clipboard_button")
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tempel dari Clipboard")
                    }
                }
                item {
                    OutlinedTextField(
                        value = rawMessage,
                        onValueChange = { rawMessage = it; errorMsg = null },
                        label = { Text("Isi Pesan WhatsApp") },
                        placeholder = { Text("Contoh: Pak sudah transfer 250rb buat cicilan kulkas a.n Budi via BRI") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("ai_paste_wa_input")
                    )
                }
                item {
                    Button(
                        onClick = {
                            isParsing = true
                            errorMsg = null
                            scope.launch {
                                when (val res = GeminiUxStudioAiService.parseWhatsAppMessageToPayment(rawMessage, activeCredits)) {
                                    is BusinessAiResult.Success -> {
                                        val p = res.data
                                        parsed = p
                                        selectedCreditId = p.matchedCreditId
                                        amountText = p.amountRupiah.takeIf { it > 0L }?.toString().orEmpty()
                                        method = p.paymentMethod
                                        notesText = p.notes
                                    }
                                    is BusinessAiResult.Error -> errorMsg = res.message
                                }
                                isParsing = false
                            }
                        },
                        enabled = !isParsing && rawMessage.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_parse_wa_button")
                    ) {
                        if (isParsing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Membaca Pesan WA...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Ekstrak & Cocokkan Otomatis (AI)")
                        }
                    }
                }

                errorMsg?.let { err ->
                    item { Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                }

                parsed?.let { p ->
                    item {
                        val matchedContract = activeCredits.firstOrNull { it.id == selectedCreditId }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (matchedContract != null) {
                                        "Cocok: ${matchedContract.customerName} — ${matchedContract.productName}"
                                    } else {
                                        "Terdeteksi: ${p.matchedCustomerName.ifBlank { "Belum cocok" }} (pilih kontrak di bawah)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(p.confidenceNote, style = MaterialTheme.typography.labelSmall)

                                if (matchedContract == null && activeCredits.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        activeCredits.take(8).forEach { c ->
                                            FilterChip(
                                                selected = selectedCreditId == c.id,
                                                onClick = {
                                                    selectedCreditId = c.id
                                                    if (amountText.isBlank()) amountText = c.installmentAmount.coerceAtMost(c.remainingBalance).toString()
                                                },
                                                label = { Text(c.customerName, maxLines = 1) }
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = amountText,
                                    onValueChange = { amountText = it.filter(Char::isDigit) },
                                    label = { Text("Nominal Bayar (Rp)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    PaymentMethod.entries.forEach { pm ->
                                        FilterChip(
                                            selected = method == pm,
                                            onClick = { method = pm },
                                            label = { Text(pm.labelId) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = notesText,
                                    onValueChange = { notesText = it },
                                    label = { Text("Catatan") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val matchedContract = activeCredits.firstOrNull { it.id == selectedCreditId }
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    if (matchedContract == null || amt <= 0L) {
                        errorMsg = "Pastikan kontrak pelanggan terpilih dan nominal bayar lebih dari 0."
                        return@Button
                    }
                    onDirectRecordPayment(matchedContract, amt, method, notesText.trim())
                    onDismiss()
                },
                enabled = matchedContract != null && (amountText.toLongOrNull() ?: 0L) > 0L,
                modifier = Modifier.testTag("ai_paste_wa_confirm_button")
            ) {
                Text("Catat Pembayaran")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
