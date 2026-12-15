package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.preferences.ReceiptPaperTheme
import com.bukukredit.bukukredit.service.AiComfortRecommendation
import com.bukukredit.bukukredit.service.AiCreditCleanupItem
import com.bukukredit.bukukredit.service.AiCustomerCleanupItem
import com.bukukredit.bukukredit.service.AiDataCleanupReport
import com.bukukredit.bukukredit.service.AiProductCleanupItem
import com.bukukredit.bukukredit.service.AiPromoCardCopy
import com.bukukredit.bukukredit.service.AiReceiptStyleProposal
import com.bukukredit.bukukredit.service.AiThemeDesignProposal
import com.bukukredit.bukukredit.service.AiUserGuideAnswer
import com.bukukredit.bukukredit.service.BusinessAiResult
import com.bukukredit.bukukredit.service.EyeComfortMode
import com.bukukredit.bukukredit.service.GeminiUxStudioAiService
import com.bukukredit.bukukredit.service.PromoCardPosterRenderer
import com.bukukredit.bukukredit.service.RenderedPromoCard
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import android.graphics.BitmapFactory
import android.util.Base64
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.bukukredit.bukukredit.ui.theme.SmoothKeepAliveTabHost
import com.bukukredit.bukukredit.ui.theme.SyncDialogWindowSecureFlag
import kotlinx.coroutines.launch

enum class AiUxStudioTab(val label: String, val icon: ImageVector) {
    THEME_COMFORT("Tema & Mata", Icons.Rounded.Palette),
    RECEIPT_STYLE("Kwitansi", Icons.Rounded.ReceiptLong),
    DATA_CLEANER("Perapi Data", Icons.Rounded.CleaningServices),
    PROMO_CARD("Promo WA", Icons.Rounded.Share),
    GUIDE_HELPER("Panduan AI", Icons.AutoMirrored.Rounded.HelpOutline)
}

@Composable
fun AiUxStudioDialog(
    data: LedgerWorkspaceData,
    appearancePrefs: AppAppearancePreferences,
    receiptPrefs: ReceiptDisplayPreferences,
    initialTab: AiUxStudioTab = AiUxStudioTab.THEME_COMFORT,
    onDismiss: () -> Unit,
    onSaveAppearance: (AppAppearancePreferences) -> Unit,
    onSaveReceiptPrefs: (ReceiptDisplayPreferences) -> Unit,
    onApplyCustomerFix: (Customer, AiCustomerCleanupItem) -> Unit,
    onApplyProductFix: (ProductItem, AiProductCleanupItem) -> Unit,
    onApplyCreditFix: (CreditContract, AiCreditCleanupItem) -> Unit = { _, _ -> },
    onNavigateGuideAction: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val isScreenSecure = LocalScreenSecurityEnabled.current
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SyncDialogWindowSecureFlag(secure = isScreenSecure)
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .testTag("ai_ux_studio_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Studio AI Tampilan",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "Studio Tampilan & Kemudahan AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Desain Tema, Kenyamanan Mata, Kwitansi, Perapi Data, Promo WA & Panduan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("ai_ux_studio_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup Studio AI")
                    }
                }

                // Horizontal scrollable tab chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiUxStudioTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            leadingIcon = {
                                Icon(tab.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag("ai_ux_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider()

                val haptic = LocalHapticFeedback.current
                SmoothKeepAliveTabHost(
                    currentTab = selectedTab,
                    allTabs = AiUxStudioTab.entries,
                    onTabSelected = { tab ->
                        if (selectedTab != tab) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedTab = tab
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) { tab ->
                    when (tab) {
                        AiUxStudioTab.THEME_COMFORT -> ThemeAndComfortTabContent(
                            data = data,
                            appearancePrefs = appearancePrefs,
                            onSaveAppearance = onSaveAppearance,
                            onMessage = onMessage
                        )
                        AiUxStudioTab.RECEIPT_STYLE -> ReceiptStylistTabContent(
                            data = data,
                            receiptPrefs = receiptPrefs,
                            onSaveReceiptPrefs = onSaveReceiptPrefs,
                            onMessage = onMessage
                        )
                        AiUxStudioTab.DATA_CLEANER -> SmartDataCleanerTabContent(
                            data = data,
                            onApplyCustomerFix = onApplyCustomerFix,
                            onApplyProductFix = onApplyProductFix,
                            onApplyCreditFix = onApplyCreditFix,
                            onMessage = onMessage
                        )
                        AiUxStudioTab.PROMO_CARD -> PromoCardStudioTabContent(
                            data = data,
                            onMessage = onMessage
                        )
                        AiUxStudioTab.GUIDE_HELPER -> NewUserGuideTabContent(
                            data = data,
                            onNavigateGuideAction = { actionKey ->
                                onDismiss()
                                onNavigateGuideAction(actionKey)
                            }
                        )
                    }
                }
            }
        }
    }
}

// ==================== TAB 1: THEME DESIGNER (#1) & EYE COMFORT (#2) ====================

@Composable
private fun ThemeAndComfortTabContent(
    data: LedgerWorkspaceData,
    appearancePrefs: AppAppearancePreferences,
    onSaveAppearance: (AppAppearancePreferences) -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val storeName = data.profile?.storeName?.ifBlank { "Toko Kredit" } ?: "Toko Kredit"
    val storeLogoBmp: Bitmap? = remember(data.profile?.storeLogoBase64) {
        val raw = data.profile?.storeLogoBase64.orEmpty()
        if (raw.isBlank()) null else runCatching {
            val clean = raw.substringAfter("base64,", raw)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    var promptText by remember { mutableStateOf("") }
    var useLogoForTheme by remember { mutableStateOf(storeLogoBmp != null) }
    var isDesigningTheme by remember { mutableStateOf(false) }
    var themeProposal by remember { mutableStateOf<AiThemeDesignProposal?>(null) }
    var themeError by remember { mutableStateOf<String?>(null) }

    var comfortSituation by remember { mutableStateOf("") }
    var isCheckingComfort by remember { mutableStateOf(false) }
    var comfortRec by remember { mutableStateOf<AiComfortRecommendation?>(null) }
    var comfortError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Section A: AI Desainer Tema & Gaya Otomatis
        item(key = "theme_designer_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = "AI Desainer Tema & Gaya Otomatis",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ketik nuansa tampilan atau cocokkan otomatis dari Logo Toko Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Quick style chips
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Bersih elegan hijau bisnis",
                            "Mewah emas gelap profesional",
                            "Modern biru kaca minimalis",
                            "Hangat ramah kertas sepia"
                        ).forEach { sample ->
                            FilterChip(
                                selected = promptText == sample,
                                onClick = { promptText = sample },
                                label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it; themeError = null },
                        label = { Text("Deskripsikan tampilan yang diinginkan") },
                        placeholder = { Text("Misal: tema terang bersih seperti bank syariah, tombol agak besar") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_theme_prompt_input")
                    )

                    if (storeLogoBmp != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { useLogoForTheme = !useLogoForTheme }
                        ) {
                            Checkbox(checked = useLogoForTheme, onCheckedChange = { useLogoForTheme = it })
                            Image(
                                bitmap = storeLogoBmp.asImageBitmap(),
                                contentDescription = "Logo Toko",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = "Analisis warna dominan dari Logo Toko ($storeName)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Button(
                        onClick = {
                            isDesigningTheme = true
                            themeError = null
                            scope.launch {
                                when (
                                    val res = GeminiUxStudioAiService.designThemeFromPromptOrLogo(
                                        promptText = promptText,
                                        storeLogoBitmap = if (useLogoForTheme) storeLogoBmp else null,
                                        storeName = storeName,
                                        currentAppearance = appearancePrefs
                                    )
                                ) {
                                    is BusinessAiResult.Success -> themeProposal = res.data
                                    is BusinessAiResult.Error -> themeError = res.message
                                }
                                isDesigningTheme = false
                            }
                        },
                        enabled = !isDesigningTheme,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_design_theme_button")
                    ) {
                        if (isDesigningTheme) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Merancang Tema AI...")
                        } else {
                            Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Rancang Tema Otomatis (AI)")
                        }
                    }

                    themeError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    themeProposal?.let { prop ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(prop.designName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(prop.designSummary, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "Mode: ${prop.appliedAppearance.themeMode.labelId} • Palet: ${prop.appliedAppearance.colorPalette.labelId} • Font: ${prop.appliedAppearance.fontChoice.labelId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                prop.highlights.forEach { hl ->
                                    Text("• $hl", style = MaterialTheme.typography.bodySmall)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        onSaveAppearance(prop.appliedAppearance)
                                        onMessage("Tema \"${prop.designName}\" diterapkan!")
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("ai_apply_theme_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Terapkan Tema Ini (1 Ketukan)")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section B: AI Penyesuai Kenyamanan Mata & Lingkungan
        item(key = "eye_comfort_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = LedgerTokens.DueSoonAmber)
                        Column {
                            Text(
                                text = "AI Penyesuai Kenyamanan Mata & Lingkungan",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pilih cepat sesuai kondisi lapangan, malam hari, atau huruf besar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    EyeComfortMode.entries.forEach { mode ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val updated = GeminiUxStudioAiService.buildComfortPreset(mode, appearancePrefs)
                                    onSaveAppearance(updated)
                                    onMessage("${mode.labelId} diaktifkan")
                                }
                                .testTag("comfort_mode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.labelId, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Rounded.Visibility, contentDescription = "Aktifkan ${mode.labelId}", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = comfortSituation,
                        onValueChange = { comfortSituation = it; comfortError = null },
                        label = { Text("Atau tulis kondisi Anda sekarang (opsional)") },
                        placeholder = { Text("Misal: lagi keliling tagih siang terik di motor / mata cepat lelah") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = {
                            isCheckingComfort = true
                            comfortError = null
                            scope.launch {
                                when (
                                    val res = GeminiUxStudioAiService.recommendComfortModeWithGemini(
                                        userSituation = comfortSituation,
                                        currentAppearance = appearancePrefs
                                    )
                                ) {
                                    is BusinessAiResult.Success -> comfortRec = res.data
                                    is BusinessAiResult.Error -> comfortError = res.message
                                }
                                isCheckingComfort = false
                            }
                        },
                        enabled = !isCheckingComfort,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_recommend_comfort_button")
                    ) {
                        if (isCheckingComfort) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Menganalisa Kondisi...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Pilihkan Otomatis oleh AI")
                        }
                    }

                    comfortError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    comfortRec?.let { rec ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Saran AI: ${rec.recommendedMode.labelId}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                Text(rec.explanation, style = MaterialTheme.typography.bodySmall)
                                Button(
                                    onClick = {
                                        onSaveAppearance(rec.appliedAppearance)
                                        onMessage("${rec.recommendedMode.labelId} diterapkan")
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Terapkan Saran Kenyamanan AI")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== TAB 2: AI RECEIPT STYLIST (#4) ====================

@Composable
private fun ReceiptStylistTabContent(
    data: LedgerWorkspaceData,
    receiptPrefs: ReceiptDisplayPreferences,
    onSaveReceiptPrefs: (ReceiptDisplayPreferences) -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val storeName = data.profile?.storeName?.ifBlank { "Toko Kredit" } ?: "Toko Kredit"
    var vibePrompt by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var proposal by remember { mutableStateOf<AiReceiptStyleProposal?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "receipt_style_form") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "AI Penata Gaya Kwitansi & Nota Digital",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "AI merapikan tema kertas, jenis huruf, garis pemisah, dan kelengkapan informasi kwitansi agar terlihat profesional saat dikirim ke WhatsApp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Struk kasir thermal klasik rapi",
                            "Nota putih bersih modern minimalis",
                            "Kwitansi biru formal seperti bank",
                            "Nota gelap mewah eksklusif"
                        ).forEach { sample ->
                            FilterChip(
                                selected = vibePrompt == sample,
                                onClick = { vibePrompt = sample },
                                label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = vibePrompt,
                        onValueChange = { vibePrompt = it; errorMsg = null },
                        label = { Text("Gaya kwitansi yang diinginkan") },
                        placeholder = { Text("Misal: huruf jelas untuk orang tua, tampilkan sisa angsuran & jatuh tempo") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("ai_receipt_prompt_input")
                    )
                    Button(
                        onClick = {
                            isLoading = true
                            errorMsg = null
                            scope.launch {
                                when (
                                    val res = GeminiUxStudioAiService.designReceiptStyle(
                                        vibePrompt = vibePrompt,
                                        storeName = storeName,
                                        currentPrefs = receiptPrefs
                                    )
                                ) {
                                    is BusinessAiResult.Success -> proposal = res.data
                                    is BusinessAiResult.Error -> errorMsg = res.message
                                }
                                isLoading = false
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_design_receipt_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Menata Gaya Kwitansi...")
                        } else {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Tata Gaya Kwitansi (AI)")
                        }
                    }
                    errorMsg?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        proposal?.let { prop ->
            item(key = "receipt_style_preview") {
                val previewBg = when (prop.appliedPrefs.paperTheme) {
                    ReceiptPaperTheme.THERMAL_CREAM -> Color(0xFFFFFBF0)
                    ReceiptPaperTheme.CLEAN_WHITE -> Color(0xFFFFFFFF)
                    ReceiptPaperTheme.CLASSIC_BLUE -> Color(0xFFF0F7FF)
                    ReceiptPaperTheme.DARK_SLATE -> Color(0xFF1E293B)
                }
                val previewInk = if (prop.appliedPrefs.paperTheme == ReceiptPaperTheme.DARK_SLATE) {
                    Color(0xFFF8FAFC)
                } else {
                    Color(0xFF0F172A)
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(prop.styleName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(prop.rationale, style = MaterialTheme.typography.bodySmall)

                        // Mini Receipt Preview
                        Surface(
                            color = previewBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = storeName.uppercase(),
                                    color = previewInk,
                                    fontFamily = prop.appliedPrefs.fontStyle.toFontFamily(),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Kertas: ${prop.appliedPrefs.paperTheme.labelId} • Huruf: ${prop.appliedPrefs.fontStyle.shortLabel} (${prop.appliedPrefs.fontSizeSp.toInt()}sp)",
                                    color = previewInk.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Text(
                                    text = when (prop.appliedPrefs.dividerStyle) {
                                        com.bukukredit.bukukredit.data.preferences.ReceiptDividerStyle.DASHED -> "- - - - - - - - - - - - - - -"
                                        com.bukukredit.bukukredit.data.preferences.ReceiptDividerStyle.SOLID -> "────────────────────────"
                                        com.bukukredit.bukukredit.data.preferences.ReceiptDividerStyle.DOUBLE -> "════════════════════════"
                                    },
                                    color = previewInk.copy(alpha = 0.45f),
                                    maxLines = 1
                                )
                                Text(
                                    text = "Angsuran Ke-3 • Rp 250.000",
                                    color = previewInk,
                                    fontFamily = prop.appliedPrefs.fontStyle.toFontFamily(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = prop.suggestedFooterNote,
                                    color = previewInk.copy(alpha = 0.78f),
                                    fontFamily = prop.appliedPrefs.fontStyle.toFontFamily(),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onSaveReceiptPrefs(prop.appliedPrefs)
                                onMessage("Gaya kwitansi \"${prop.styleName}\" berhasil diterapkan!")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ai_apply_receipt_style_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Terapkan Gaya Kwitansi Ini")
                        }
                    }
                }
            }
        }
    }
}

// ==================== TAB 3: AI SMART DATA CLEANER (#6) ====================

@Composable
private fun SmartDataCleanerTabContent(
    data: LedgerWorkspaceData,
    onApplyCustomerFix: (Customer, AiCustomerCleanupItem) -> Unit,
    onApplyProductFix: (ProductItem, AiProductCleanupItem) -> Unit,
    onApplyCreditFix: (CreditContract, AiCreditCleanupItem) -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG
    val creditLabel = if (isHutangMode) "kontrak hutang" else "kontrak kredit"
    var isScanning by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<AiDataCleanupReport?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val appliedCustomerIds = remember { mutableStateListOf<String>() }
    val appliedProductIds = remember { mutableStateListOf<String>() }
    val appliedCreditIds = remember { mutableStateListOf<String>() }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "cleaner_intro") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "AI Perapi Data Otomatis (1 Ketukan)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Siap memindai ${data.customers.size} pelanggan, ${data.products.size} produk katalog, dan ${data.credits.size} $creditLabel untuk merapikan huruf kapital, format nomor WA, NIK, alamat, nama barang, kategori, hingga nama saksi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            isScanning = true
                            errorMsg = null
                            appliedCustomerIds.clear()
                            appliedProductIds.clear()
                            appliedCreditIds.clear()
                            scope.launch {
                                when (val res = GeminiUxStudioAiService.auditAndCleanWorkspaceData(data)) {
                                    is BusinessAiResult.Success -> {
                                        report = res.data
                                        val totalFound = res.data.customerFixes.size +
                                            res.data.productFixes.size +
                                            res.data.creditFixes.size
                                        onMessage(
                                            if (totalFound > 0) "Ditemukan $totalFound data siap dirapikan!"
                                            else "Semua data pelanggan, katalog & kredit sudah rapi."
                                        )
                                    }
                                    is BusinessAiResult.Error -> errorMsg = res.message
                                }
                                isScanning = false
                            }
                        },
                        enabled = !isScanning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_scan_data_cleaner_button")
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Memindai ${data.customers.size} Pelanggan, ${data.products.size} Produk & ${data.credits.size} Kredit...")
                        } else {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (report == null) "Pindai & Rapikan Data Sekarang" else "Pindai Ulang Data")
                        }
                    }
                    errorMsg?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        report?.let { rep ->
            item(key = "cleaner_summary") {
                val remainingCust = rep.customerFixes.filter { it.customerId !in appliedCustomerIds }
                val remainingProd = rep.productFixes.filter { it.productId !in appliedProductIds }
                val remainingCredit = rep.creditFixes.filter { it.creditId !in appliedCreditIds }
                val totalRemaining = remainingCust.size + remainingProd.size + remainingCredit.size
                val allClean = totalRemaining == 0
                val hadAnyFix = rep.customerFixes.isNotEmpty() ||
                    rep.productFixes.isNotEmpty() ||
                    rep.creditFixes.isNotEmpty()
                Surface(
                    color = if (allClean) {
                        LedgerTokens.InflowGreen.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (allClean) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (allClean) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (allClean && hadAnyFix) {
                                    "Semua perbaikan data (Pelanggan, Katalog & Kredit) berhasil diterapkan!"
                                } else {
                                    rep.summary
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (!allClean) {
                            FilledTonalButton(
                                onClick = {
                                    remainingCust.forEach { fix ->
                                        data.customers.firstOrNull { it.id == fix.customerId }?.let { orig ->
                                            onApplyCustomerFix(orig, fix)
                                            appliedCustomerIds.add(fix.customerId)
                                        }
                                    }
                                    remainingProd.forEach { fix ->
                                        data.products.firstOrNull { it.id == fix.productId }?.let { orig ->
                                            onApplyProductFix(orig, fix)
                                            appliedProductIds.add(fix.productId)
                                        }
                                    }
                                    remainingCredit.forEach { fix ->
                                        data.credits.firstOrNull { it.id == fix.creditId }?.let { orig ->
                                            onApplyCreditFix(orig, fix)
                                            appliedCreditIds.add(fix.creditId)
                                        }
                                    }
                                    onMessage("Semua perbaikan data ($totalRemaining item) berhasil diterapkan!")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("ai_apply_all_cleanup_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Rapikan Semua ($totalRemaining Data)")
                            }
                        }
                    }
                }
            }

            items(rep.customerFixes, key = { "cfix_${it.customerId}" }) { fix ->
                val done = fix.customerId in appliedCustomerIds
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Pelanggan: ${fix.originalName} -> ${fix.cleanedName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        if (fix.originalPhone != fix.cleanedPhone) {
                            Text("HP: ${fix.originalPhone} -> ${fix.cleanedPhone}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (fix.originalAddress != fix.cleanedAddress) {
                            Text("Alamat: ${fix.cleanedAddress}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(fix.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = {
                                data.customers.firstOrNull { it.id == fix.customerId }?.let { orig ->
                                    onApplyCustomerFix(orig, fix)
                                    appliedCustomerIds.add(fix.customerId)
                                }
                            },
                            enabled = !done,
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text(if (done) "Sudah Dirapikan" else "Rapikan Data Ini")
                        }
                    }
                }
            }

            items(rep.productFixes, key = { "pfix_${it.productId}" }) { fix ->
                val done = fix.productId in appliedProductIds
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Produk: ${fix.originalName} -> ${fix.cleanedName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text("Kategori: ${fix.originalCategory} -> ${fix.cleanedCategory}", style = MaterialTheme.typography.bodySmall)
                        Text(fix.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = {
                                data.products.firstOrNull { it.id == fix.productId }?.let { orig ->
                                    onApplyProductFix(orig, fix)
                                    appliedProductIds.add(fix.productId)
                                }
                            },
                            enabled = !done,
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text(if (done) "Sudah Dirapikan" else "Rapikan Produk Ini")
                        }
                    }
                }
            }

            items(rep.creditFixes, key = { "kfix_${it.creditId}" }) { fix ->
                val done = fix.creditId in appliedCreditIds
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Kontrak ${if (isHutangMode) "Hutang" else "Kredit"} (${fix.statusLabel})",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (fix.originalCustomerName != fix.cleanedCustomerName) {
                            Text(
                                text = "Nama: ${fix.originalCustomerName} -> ${fix.cleanedCustomerName}",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            Text(
                                text = "Pelanggan: ${fix.cleanedCustomerName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (fix.originalProductName != fix.cleanedProductName) {
                            Text(
                                text = "Barang/Paket: ${fix.originalProductName} -> ${fix.cleanedProductName}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (fix.originalCustomerPhone != fix.cleanedCustomerPhone) {
                            Text(
                                text = "HP: ${fix.originalCustomerPhone.ifBlank { "(kosong)" }} -> ${fix.cleanedCustomerPhone}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (fix.originalCustomerKtp != fix.cleanedCustomerKtp) {
                            Text(
                                text = "NIK: ${fix.originalCustomerKtp.ifBlank { "(kosong)" }} -> ${fix.cleanedCustomerKtp}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (fix.originalWitness1Name != fix.cleanedWitness1Name) {
                            Text(
                                text = "Saksi 1: ${fix.originalWitness1Name} -> ${fix.cleanedWitness1Name}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (fix.originalWitness2Name != fix.cleanedWitness2Name) {
                            Text(
                                text = "Saksi 2: ${fix.originalWitness2Name} -> ${fix.cleanedWitness2Name}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(fix.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedButton(
                            onClick = {
                                data.credits.firstOrNull { it.id == fix.creditId }?.let { orig ->
                                    onApplyCreditFix(orig, fix)
                                    appliedCreditIds.add(fix.creditId)
                                }
                            },
                            enabled = !done,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("ai_apply_credit_fix_${fix.creditId}")
                        ) {
                            Text(if (done) "Kontrak Sudah Dirapikan" else "Rapikan Kontrak Ini")
                        }
                    }
                }
            }
        }
    }
}

// ==================== TAB 4: AI PROMO CARD FOR WA STATUS (#14) ====================

@Composable
private fun PromoCardStudioTabContent(
    data: LedgerWorkspaceData,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG
    val storeName = data.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit"
    val storePhone = data.profile?.storePhone.orEmpty()
    val storeLogoBase64 = data.profile?.storeLogoBase64.orEmpty()

    val selectedIds = remember {
        mutableStateListOf<String>().apply {
            data.products.take(2).forEach { add(it.id) }
        }
    }
    var designPrompt by remember {
        mutableStateOf(
            if (isHutangMode) {
                "Desain profesional & meyakinkan, tonjolkan proses cepat dan angsuran fleksibel."
            } else {
                "Poster promo menarik untuk Status WA, tampilkan foto barang jelas, tonjolkan cicilan ringan & DP hemat."
            }
        )
    }
    val productPhotoOverrides = remember { mutableStateMapOf<String, String>() }
    var pickingPhotoForProductId by remember { mutableStateOf<String?>(null) }

    var isGenerating by remember { mutableStateOf(false) }
    var renderedCards by remember { mutableStateOf<List<RenderedPromoCard>>(emptyList()) }
    var selectedDesignIndex by remember { mutableIntStateOf(0) }
    var modelLabelUsed by remember { mutableStateOf("") }
    var zoomedCard by remember { mutableStateOf<RenderedPromoCard?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val quickPrompts = remember(isHutangMode) {
        if (isHutangMode) {
            listOf(
                "Elegan Mewah Emas",
                "Bersih Minimalis Terpercaya",
                "Promo Cair Cepat",
                "Gelap Modern Neon",
                "Hangat Ramah Keluarga"
            )
        } else {
            listOf(
                "Mewah Emas & Hijau",
                "Flash Sale Gajian",
                "Minimalis Bersih Modern",
                "Gelap Neon Premium",
                "Promo Akhir Pekan Ceria"
            )
        }
    }

    val productPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetId = pickingPhotoForProductId
        pickingPhotoForProductId = null
        if (uri != null && targetId != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    CustomerMediaUtils.encodeUriToCompressedBase64(
                        context = context,
                        uri = uri,
                        maxDimensionPx = 720,
                        initialQuality = 80,
                        maxBase64Chars = 220_000
                    )
                }
                if (encoded != null) {
                    productPhotoOverrides[targetId] = encoded
                    onMessage("Foto barang dipasang untuk poster promo.")
                } else {
                    onMessage("Gagal memuat foto barang.")
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "promo_header") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "AI Kartu Promo Status WA (5 Variasi Desain)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pilih 1–3 barang beserta fotonya dan tulis prompt gaya desain. AI otomatis menghasilkan 5 desain poster HD berbeda siap unggah ke Status WhatsApp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (data.products.isEmpty()) {
                        Text(
                            text = "Katalog masih kosong. Tambahkan barang/paket terlebih dahulu di menu Katalog.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            data.products.take(12).forEach { prod ->
                                val checked = prod.id in selectedIds
                                val effectivePhoto = productPhotoOverrides[prod.id].orEmpty().ifBlank { prod.photoBase64 }
                                val thumbBmp = rememberDecodedImageBitmap(effectivePhoto)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            else MaterialTheme.colorScheme.surface
                                        )
                                        .clickable {
                                            if (checked) {
                                                selectedIds.remove(prod.id)
                                            } else if (selectedIds.size < 3) {
                                                selectedIds.add(prod.id)
                                            } else {
                                                onMessage("Maksimal 3 produk per kartu promo agar tetap rapi.")
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            if (isChecked && selectedIds.size < 3) {
                                                if (prod.id !in selectedIds) selectedIds.add(prod.id)
                                            } else if (!isChecked) {
                                                selectedIds.remove(prod.id)
                                            }
                                        }
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    ) {
                                        if (thumbBmp != null) {
                                            Image(
                                                bitmap = thumbBmp,
                                                contentDescription = "Foto ${prod.name}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = prod.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "B",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prod.name,
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Kredit ${FormatUtils.formatRupiah(if (prod.defaultCreditPrice > 0L) prod.defaultCreditPrice else prod.cashPrice)}" +
                                                if (thumbBmp != null) " • Foto siap" else " • Tanpa foto",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (thumbBmp != null) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            pickingPhotoForProductId = prod.id
                                            productPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("promo_pick_photo_${prod.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddPhotoAlternate,
                                            contentDescription = "Pilih foto ${prod.name}",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Kolom Prompt Pembuatan Desain
                    Text(
                        text = "Prompt Pembuatan Desain AI",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = designPrompt,
                        onValueChange = { designPrompt = it.take(400) },
                        label = { Text("Tulis arahan gaya, warna, atau tema promo") },
                        placeholder = { Text("Misal: Promo gajian nuansa mewah emas, cocok untuk HP & elektronik, tonjolkan DP ringan") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_promo_design_prompt_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickPrompts.forEach { preset ->
                            FilterChip(
                                selected = designPrompt.contains(preset, ignoreCase = true),
                                onClick = {
                                    designPrompt = "Buat kartu promo Status WA bergaya $preset, tampilkan foto barang dengan jelas dan menonjolkan cicilan ringan."
                                },
                                label = { Text(preset, maxLines = 1) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val chosen = data.products.filter { it.id in selectedIds }
                            if (chosen.isEmpty()) {
                                errorMsg = "Pilih minimal 1 produk terlebih dahulu."
                                return@Button
                            }
                            isGenerating = true
                            errorMsg = null
                            scope.launch {
                                when (
                                    val res = GeminiUxStudioAiService.generateCatalogPromoDesigns(
                                        products = chosen,
                                        storeName = storeName,
                                        userDesignPrompt = designPrompt,
                                        isHutangMode = isHutangMode
                                    )
                                ) {
                                    is BusinessAiResult.Success -> {
                                        modelLabelUsed = res.modelUsed
                                        runCatching {
                                            PromoCardPosterRenderer.renderAllDesigns(
                                                context = context,
                                                storeName = storeName,
                                                storePhone = storePhone,
                                                storeLogoBase64 = storeLogoBase64,
                                                products = chosen,
                                                productPhotoOverrides = productPhotoOverrides.toMap(),
                                                designs = res.data
                                            )
                                        }.onSuccess { cards ->
                                            renderedCards = cards
                                            selectedDesignIndex = 0
                                        }.onFailure { err ->
                                            errorMsg = "Gagal merender poster: ${err.localizedMessage}"
                                        }
                                    }
                                    is BusinessAiResult.Error -> errorMsg = res.message
                                }
                                isGenerating = false
                            }
                        },
                        enabled = !isGenerating && data.products.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("ai_generate_promo_card_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("AI Membuat 5 Desain Poster...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Buat 5 Desain Promo Status WA (${selectedIds.size}/3)")
                        }
                    }
                    errorMsg?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (renderedCards.isNotEmpty()) {
            val safeIdx = selectedDesignIndex.coerceIn(0, renderedCards.lastIndex)
            val activeCard = renderedCards[safeIdx]

            // Gallery selector showing all 5 AI-generated poster designs
            item(key = "promo_designs_gallery") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pilih Desain Hasil AI (${renderedCards.size} Variasi)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (modelLabelUsed.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = modelLabelUsed,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_promo_designs_gallery_row")
                        ) {
                            itemsIndexed(renderedCards) { idx, cardItem ->
                                val isSelected = idx == safeIdx
                                Surface(
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .width(116.dp)
                                        .clickable { selectedDesignIndex = idx }
                                        .testTag("ai_promo_design_thumb_${idx + 1}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Image(
                                            bitmap = cardItem.bitmap.asImageBitmap(),
                                            contentDescription = cardItem.design.designTitle,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(132.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Text(
                                            text = cardItem.design.designTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Full Preview + Design Prompt + Share Controls for Active Design
            item(key = "promo_preview_card") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeCard.design.designTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Gaya: ${activeCard.design.layoutStyle.labelId} • Ketuk poster untuk perbesar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${safeIdx + 1}/${renderedCards.size}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Image(
                            bitmap = activeCard.bitmap.asImageBitmap(),
                            contentDescription = "Pratinjau ${activeCard.design.designTitle}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(390.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { zoomedCard = activeCard }
                                .testTag("ai_promo_active_preview_image")
                        )

                        // Prompt Pembuatan Desain (terlihat jelas & bisa disalin / dipakai ulang)
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_promo_used_prompt_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Prompt Pembuatan Desain Ini",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = activeCard.design.designPromptUsed,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(
                                                ClipData.newPlainText(
                                                    "Prompt Desain Promo",
                                                    activeCard.design.designPromptUsed
                                                )
                                            )
                                            onMessage("Prompt pembuatan desain berhasil disalin.")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("ai_copy_design_prompt_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Salin Prompt", maxLines = 1)
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            designPrompt = activeCard.design.designPromptUsed
                                            onMessage("Prompt desain dimasukkan ke kolom input untuk diedit.")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .testTag("ai_reuse_design_prompt_button")
                                    ) {
                                        Text("Pakai Ulang", maxLines = 1)
                                    }
                                }
                            }
                        }

                        if (activeCard.design.captionForWa.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Caption Siap Kirim:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = activeCard.design.captionForWa,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, activeCard.uri)
                                    putExtra(Intent.EXTRA_TEXT, activeCard.design.captionForWa)
                                    clipData = ClipData.newUri(context.contentResolver, "Kartu Promo WA", activeCard.uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Bagikan Kartu Promo ke Status WA"))
                                }.onFailure {
                                    onMessage("Gagal membuka menu bagikan: ${it.localizedMessage}")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ai_share_promo_wa_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Bagikan Desain ${safeIdx + 1} ke Status WA")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val uris = ArrayList(renderedCards.map { it.uri })
                                    val multiIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                        type = "image/png"
                                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                                        putExtra(Intent.EXTRA_TEXT, activeCard.design.captionForWa)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(multiIntent, "Bagikan Semua ${renderedCards.size} Desain Promo"))
                                    }.onFailure {
                                        onMessage("Gagal membagikan semua desain: ${it.localizedMessage}")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("ai_share_all_promo_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Bagikan ${renderedCards.size} Desain", maxLines = 1)
                            }
                            if (activeCard.design.captionForWa.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Caption Promo WA", activeCard.design.captionForWa))
                                        onMessage("Caption promo WA berhasil disalin.")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("ai_copy_promo_caption_button")
                                ) {
                                    Text("Salin Caption", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val zoomed = zoomedCard
    if (zoomed != null) {
        Dialog(
            onDismissRequest = { zoomedCard = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = zoomed.design.designTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { zoomedCard = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Tutup pratinjau")
                        }
                    }
                    Image(
                        bitmap = zoomed.bitmap.asImageBitmap(),
                        contentDescription = zoomed.design.designTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(470.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    TextButton(
                        onClick = { zoomedCard = null },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Tutup")
                    }
                }
            }
        }
    }
}

// ==================== TAB 5: AI NEW USER GUIDE (#3) ====================

@Composable
private fun NewUserGuideTabContent(
    data: LedgerWorkspaceData,
    onNavigateGuideAction: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG
    var question by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf<AiUserGuideAnswer?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun askGuide(q: String) {
        val clean = q.trim()
        if (clean.isBlank()) return
        question = clean
        isLoading = true
        errorMsg = null
        scope.launch {
            when (
                val res = GeminiUxStudioAiService.answerNewUserGuide(
                    question = clean,
                    roleLabel = data.currentRole.labelId,
                    isHutangMode = isHutangMode
                )
            ) {
                is BusinessAiResult.Success -> answer = res.data
                is BusinessAiResult.Error -> errorMsg = res.message
            }
            isLoading = false
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "guide_form") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "AI Pemandu Pengguna Baru (Bahasa Sederhana)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Bingung cara pakai fitur? Tanyakan apa saja, AI akan menjelaskan langkah 1-2-3 yang mudah dipahami.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "Bagaimana cara mencatat kredit & cicilan baru?",
                            "Bagaimana cara setor uang harian kolektor?",
                            "Bagaimana cara cetak atau kirim kwitansi ke WA?",
                            "Bagaimana cara cadangkan data agar tidak hilang?"
                        ).forEach { faq ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { askGuide(faq) }
                            ) {
                                Text(
                                    text = "• $faq",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it; errorMsg = null },
                        label = { Text("Tulis pertanyaan Anda di sini") },
                        placeholder = { Text("Misal: cara atur huruf besar atau ganti bunga kalkulator") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("ai_guide_question_input")
                    )

                    Button(
                        onClick = { askGuide(question) },
                        enabled = !isLoading && question.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ai_guide_ask_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Menyiapkan Panduan...")
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Tanya Pemandu AI")
                        }
                    }
                    errorMsg?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        answer?.let { ans ->
            item(key = "guide_answer") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(ans.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(ans.simpleExplanation, style = MaterialTheme.typography.bodySmall)
                        ans.steps.forEachIndexed { idx, step ->
                            Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        }
                        if (ans.suggestedActionKey != "NONE" && ans.suggestedActionKey.isNotBlank()) {
                            Button(
                                onClick = { onNavigateGuideAction(ans.suggestedActionKey) },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(ans.suggestedActionLabel.ifBlank { "Buka Menu Terkait" })
                            }
                        }
                    }
                }
            }
        }
    }
}
