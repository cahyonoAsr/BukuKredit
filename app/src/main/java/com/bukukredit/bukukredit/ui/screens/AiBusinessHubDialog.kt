package com.bukukredit.bukukredit.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Loyalty
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.service.AiCashflowAnalystReport
import com.bukukredit.bukukredit.service.AiCollectionRoutePlan
import com.bukukredit.bukukredit.service.AiCollectorCommandPlan
import com.bukukredit.bukukredit.service.AiDocumentPhotoVerification
import com.bukukredit.bukukredit.service.AiFraudAuditReport
import com.bukukredit.bukukredit.service.BusinessAiResult
import com.bukukredit.bukukredit.service.CollectorCommandIntent
import com.bukukredit.bukukredit.service.GeminiBusinessAiService
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.bukukredit.bukukredit.ui.theme.MonetPopupContainer
import com.bukukredit.bukukredit.ui.theme.SmoothKeepAliveTabHost
import com.bukukredit.bukukredit.ui.theme.SyncDialogWindowSecureFlag
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class AiBusinessHubTab(val labelId: String) {
    ASSISTANT("Suara/Chat"),
    ROUTE("Rute Tagih"),
    CASHFLOW("Prediksi Kas"),
    FRAUD_VISION("Fraud & Foto"),
    TEAM_REGION("Tim & Wilayah"),
    CATALOG_PRICING("Harga Katalog"),
    LOYALTY_REPEAT("Loyal & Repeat")
}

/**
 * Kartu akses cepat "Pusat AI Bisnis" di Beranda agar seluruh 6 fitur AI
 * mudah dijangkau dalam 1 ketukan oleh semua pengguna.
 */
@Composable
fun AiBusinessHubBannerCard(
    data: LedgerWorkspaceData,
    onOpenHubTab: (AiBusinessHubTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalAppAppearance.current
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
        ),
        border = cardBorderForAppearance(appearance),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_ai_business_hub_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Pusat AI Bisnis",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Pusat AI Bisnis BukuKredit",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Asisten Suara, Rute, Kas, Fraud, Tim/Wilayah, Katalog & Loyalitas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onOpenHubTab(AiBusinessHubTab.ASSISTANT) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("ai_hub_quick_assistant")
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Asisten Suara", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = { onOpenHubTab(AiBusinessHubTab.ROUTE) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("ai_hub_quick_route")
                ) {
                    Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Rute Tagih (${data.overdueCount + data.dueTodayCount})", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = { onOpenHubTab(AiBusinessHubTab.CASHFLOW) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("ai_hub_quick_cashflow")
                ) {
                    Icon(Icons.Rounded.Insights, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Prediksi Kas", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = { onOpenHubTab(AiBusinessHubTab.FRAUD_VISION) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("ai_hub_quick_fraud")
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Fraud & Foto", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = { onOpenHubTab(AiBusinessHubTab.TEAM_REGION) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("ai_hub_quick_team_region")
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tim & Wilayah", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = { onOpenHubTab(AiBusinessHubTab.CATALOG_PRICING) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("ai_hub_quick_catalog_pricing")
                ) {
                    Icon(Icons.Rounded.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Harga Katalog", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = { onOpenHubTab(AiBusinessHubTab.LOYALTY_REPEAT) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("ai_hub_quick_loyalty_repeat")
                ) {
                    Icon(Icons.Rounded.Loyalty, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Loyal & Repeat", maxLines = 1)
                }
            }
        }
    }
}

/**
 * Dialog utama Pusat AI Bisnis yang mengintegrasikan Fitur #2, #3, #4, #5, dan #6
 * secara langsung dengan data transaksi real-time workspace.
 */
@Composable
fun AiBusinessSuiteHubDialog(
    data: LedgerWorkspaceData,
    initialTab: AiBusinessHubTab = AiBusinessHubTab.ASSISTANT,
    onDismiss: () -> Unit,
    onQuickPayCredit: (CreditContract) -> Unit,
    onDirectRecordPayment: (CreditContract, Long, PaymentMethod, String) -> Unit,
    onOpenDailyRemittance: () -> Unit,
    onStartCreditForCustomer: (Customer) -> Unit = {},
    onMessage: (String) -> Unit
) {
    val isScreenSecure = LocalScreenSecurityEnabled.current
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var waDialogCredit by remember { mutableStateOf<CreditContract?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            securePolicy = if (isScreenSecure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit
        )
    ) {
        SyncDialogWindowSecureFlag(secure = isScreenSecure)
        MonetPopupContainer(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 620.dp)
                .fillMaxHeight(0.90f)
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Pusat AI Bisnis",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Didukung Firebase AI Logic (Gemini)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup Pusat AI")
                    }
                }

                // Tab bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiBusinessHubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(tab.labelId, maxLines = 1) },
                            modifier = Modifier.testTag("ai_hub_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider()

                val haptic = LocalHapticFeedback.current
                SmoothKeepAliveTabHost(
                    currentTab = selectedTab,
                    allTabs = AiBusinessHubTab.entries,
                    onTabSelected = { tab ->
                        if (selectedTab != tab) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedTab = tab
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) { tab ->
                    when (tab) {
                        AiBusinessHubTab.ASSISTANT -> AiCollectorAssistantTab(
                            data = data,
                            onQuickPayCredit = { c ->
                                onDismiss()
                                onQuickPayCredit(c)
                            },
                            onDirectRecordPayment = onDirectRecordPayment,
                            onOpenWhatsAppAi = { c -> waDialogCredit = c },
                            onSwitchToRoute = { selectedTab = AiBusinessHubTab.ROUTE },
                            onMessage = onMessage
                        )

                        AiBusinessHubTab.ROUTE -> AiSmartRouteTab(
                            data = data,
                            onQuickPayCredit = { c ->
                                onDismiss()
                                onQuickPayCredit(c)
                            },
                            onOpenWhatsAppAi = { c -> waDialogCredit = c }
                        )

                        AiBusinessHubTab.CASHFLOW -> AiCashflowAnalystTab(data = data)

                        AiBusinessHubTab.FRAUD_VISION -> AiFraudAndVisionTab(
                            data = data,
                            onOpenDailyRemittance = {
                                onDismiss()
                                onOpenDailyRemittance()
                            }
                        )

                        AiBusinessHubTab.TEAM_REGION -> AiTeamRegionTab(data = data)

                        AiBusinessHubTab.CATALOG_PRICING -> AiCatalogPricingTab(data = data)

                        AiBusinessHubTab.LOYALTY_REPEAT -> AiLoyaltyRepeatTab(
                            data = data,
                            onStartCreditForCustomer = { cust ->
                                onDismiss()
                                onStartCreditForCustomer(cust)
                            },
                            onMessage = onMessage
                        )
                    }
                }
            }
        }
    }

    waDialogCredit?.let { credit ->
        AiWhatsAppReminderDialog(
            credit = credit,
            storeName = data.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit",
            onDismiss = { waDialogCredit = null },
            onMessage = onMessage
        )
    }
}

// =============================================================================
// TAB 1 (FITUR #4): Asisten Suara / Chat Input Cepat Kolektor Lapangan
// =============================================================================
@Composable
private fun AiCollectorAssistantTab(
    data: LedgerWorkspaceData,
    onQuickPayCredit: (CreditContract) -> Unit,
    onDirectRecordPayment: (CreditContract, Long, PaymentMethod, String) -> Unit,
    onOpenWhatsAppAi: (CreditContract) -> Unit,
    onSwitchToRoute: () -> Unit,
    onMessage: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var inputText by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var plan by remember { mutableStateOf<AiCollectorCommandPlan?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun runCommand(cmd: String) {
        val clean = cmd.trim()
        if (clean.isEmpty()) return
        inputText = clean
        scope.launch {
            isProcessing = true
            errorMsg = null
            when (val res = GeminiBusinessAiService.parseCollectorCommand(clean, data)) {
                is BusinessAiResult.Success -> {
                    plan = res.data
                    if (res.data.intent == CollectorCommandIntent.OPEN_ROUTE) {
                        onSwitchToRoute()
                    }
                }
                is BusinessAiResult.Error -> errorMsg = res.message
            }
            isProcessing = false
        }
    }

    // Zero-permission Android Speech Recognition Intent
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                runCommand(spoken)
            }
        }
    }

    val matchedCredits = remember(plan, data.credits) {
        val p = plan ?: return@remember emptyList<CreditContract>()
        val active = data.credits.filter { it.statusEnum() == CreditStatus.ACTIVE }
        when (p.intent) {
            CollectorCommandIntent.LIST_OVERDUE -> active.filter { c ->
                c.dueUrgency() == DueUrgency.OVERDUE &&
                    (p.regionQuery.isBlank() || c.regionCode.contains(p.regionQuery, ignoreCase = true))
            }
            CollectorCommandIntent.LIST_DUE_TODAY -> active.filter { c ->
                c.dueUrgency() == DueUrgency.DUE_TODAY &&
                    (p.regionQuery.isBlank() || c.regionCode.contains(p.regionQuery, ignoreCase = true))
            }
            CollectorCommandIntent.RECORD_PAYMENT,
            CollectorCommandIntent.CHECK_CUSTOMER -> {
                val q = p.customerQuery.trim()
                if (q.isBlank()) active.take(5)
                else active.filter { it.customerName.contains(q, ignoreCase = true) }
            }
            else -> emptyList()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Ketik atau ucapkan perintah lapangan, misalnya catat pembayaran cicilan atau cek tunggakan wilayah.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Cth: Catat bayar Budi 300 ribu tunai") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_collector_command_input")
                )
                FilledTonalIconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale("id", "ID").toLanguageTag())
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Ucapkan perintah penagihan...")
                        }
                        runCatching { voiceLauncher.launch(intent) }.onFailure {
                            onMessage("Fitur suara tidak tersedia di perangkat ini; silakan ketik perintah.")
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_collector_voice_button")
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Input Suara")
                }
                FilledIconButton(
                    enabled = inputText.isNotBlank() && !isProcessing,
                    onClick = { runCommand(inputText) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_collector_send_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Kirim Perintah AI")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val quickPrompts = listOf(
                    "Siapa saja yang telat bayar?",
                    "Daftar jatuh tempo hari ini",
                    "Urutkan rute penagihan hari ini"
                )
                quickPrompts.forEach { sample ->
                    FilterChip(
                        selected = false,
                        onClick = { runCommand(sample) },
                        label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        if (!errorMsg.isNullOrBlank()) {
            item {
                AiErrorBanner(message = errorMsg!!)
            }
        }

        plan?.let { p ->
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Asisten AI",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(text = p.assistantReply, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (p.intent == CollectorCommandIntent.RECORD_PAYMENT && matchedCredits.isNotEmpty()) {
                val target = matchedCredits.first()
                val suggestedAmount = p.amountRupiah.takeIf { it > 0L }
                    ?: target.installmentAmount.coerceAtMost(target.remainingBalance)
                item {
                    Surface(
                        color = LedgerTokens.InflowBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Konfirmasi Input Cepat",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = LedgerTokens.InflowGreen
                            )
                            Text(
                                text = "${target.customerName} (${target.productName})\nNominal: ${FormatUtils.formatRupiah(suggestedAmount)} • Metode: ${p.paymentMethod.labelId}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onDirectRecordPayment(
                                            target,
                                            suggestedAmount.coerceAtMost(target.remainingBalance),
                                            p.paymentMethod,
                                            "Dicatat via Asisten AI"
                                        )
                                        onMessage("Pembayaran ${target.customerName} sedang disimpan...")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("ai_confirm_quick_pay_button")
                                ) {
                                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Simpan Bayar")
                                }
                                OutlinedButton(
                                    onClick = { onQuickPayCredit(target) },
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Text("Ubah")
                                }
                            }
                        }
                    }
                }
            } else if (matchedCredits.isNotEmpty()) {
                items(matchedCredits.take(12), key = { it.id }) { credit ->
                    AiQuickCreditActionCard(
                        credit = credit,
                        badgeText = credit.dueUrgency().name,
                        subtitle = "Sisa ${FormatUtils.formatRupiah(credit.remainingBalance)} • Cicilan ${FormatUtils.formatRupiah(credit.installmentAmount)}",
                        onPay = { onQuickPayCredit(credit) },
                        onWhatsApp = { onOpenWhatsAppAi(credit) }
                    )
                }
            } else if (p.intent != CollectorCommandIntent.UNKNOWN && p.intent != CollectorCommandIntent.OPEN_ROUTE) {
                item {
                    Text(
                        text = "Tidak ditemukan kontrak aktif yang cocok dengan kriteria tersebut.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// =============================================================================
// TAB 2 (FITUR #6): Rute & Prioritas Penagihan Harian Cerdas
// =============================================================================
@Composable
private fun AiSmartRouteTab(
    data: LedgerWorkspaceData,
    onQuickPayCredit: (CreditContract) -> Unit,
    onOpenWhatsAppAi: (CreditContract) -> Unit
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var routePlan by remember { mutableStateOf<AiCollectionRoutePlan?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val creditsById = remember(data.credits) { data.credits.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                enabled = !isLoading,
                onClick = {
                    scope.launch {
                        isLoading = true
                        errorMsg = null
                        when (val res = GeminiBusinessAiService.buildSmartCollectionRoute(data)) {
                            is BusinessAiResult.Success -> routePlan = res.data
                            is BusinessAiResult.Error -> errorMsg = res.message
                        }
                        isLoading = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_generate_smart_route_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Menyusun Rute Penagihan Cerdas...")
                } else {
                    Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (routePlan == null) "Susun Rute Tagih Hari Ini (AI)" else "Perbarui Rute Tagih AI")
                }
            }
        }

        if (!errorMsg.isNullOrBlank()) {
            item { AiErrorBanner(errorMsg!!) }
        }

        routePlan?.let { plan ->
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Strategi Penagihan Hari Ini", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(plan.routeSummary, style = MaterialTheme.typography.bodySmall)
                        if (plan.estimatedCollectableRupiah > 0L) {
                            Text(
                                text = "Estimasi Tertagih: ${FormatUtils.formatRupiah(plan.estimatedCollectableRupiah)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = LedgerTokens.InflowGreen,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            items(plan.stops, key = { "${it.priorityRank}_${it.creditId}" }) { stop ->
                val credit = creditsById[stop.creditId]
                if (credit != null) {
                    AiQuickCreditActionCard(
                        credit = credit,
                        badgeText = "#${stop.priorityRank} ${stop.priorityBadge}",
                        subtitle = "${stop.suggestedVisitWindow} • ${stop.reason}\nTips: ${stop.approachTip}",
                        onPay = { onQuickPayCredit(credit) },
                        onWhatsApp = { onOpenWhatsAppAi(credit) }
                    )
                }
            }
        }
    }
}

// =============================================================================
// TAB 3 (FITUR #3): Ringkasan Eksekutif & Prediksi Arus Kas (AI Financial Analyst)
// =============================================================================
@Composable
private fun AiCashflowAnalystTab(data: LedgerWorkspaceData) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<AiCashflowAnalystReport?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                enabled = !isLoading,
                onClick = {
                    scope.launch {
                        isLoading = true
                        errorMsg = null
                        when (val res = GeminiBusinessAiService.analyzeCashflowAndForecast(data)) {
                            is BusinessAiResult.Success -> report = res.data
                            is BusinessAiResult.Error -> errorMsg = res.message
                        }
                        isLoading = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_generate_cashflow_forecast_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Menganalisa Arus Kas & Prediksi...")
                } else {
                    Icon(Icons.Rounded.Insights, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (report == null) "Analisa & Prediksi Arus Kas AI" else "Segarkan Analisa AI")
                }
            }
        }

        if (!errorMsg.isNullOrBlank()) {
            item { AiErrorBanner(errorMsg!!) }
        }

        report?.let { r ->
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = LedgerTokens.InflowBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Prediksi 7 Hari", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = FormatUtils.formatRupiah(r.forecast7DaysRupiah),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = LedgerTokens.InflowGreen,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Prediksi 30 Hari", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = FormatUtils.formatRupiah(r.forecast30DaysRupiah),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Ringkasan Eksekutif (Keyakinan: ${r.forecastConfidence})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(r.executiveSummary, style = MaterialTheme.typography.bodySmall)
                        if (r.topRiskHighlight.isNotBlank()) {
                            Text(
                                text = "Perhatian Risiko: ${r.topRiskHighlight}",
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTokens.OutflowRed
                            )
                        }
                        if (r.topOpportunityHighlight.isNotBlank()) {
                            Text(
                                text = "Peluang Cepat: ${r.topOpportunityHighlight}",
                                style = MaterialTheme.typography.bodySmall,
                                color = LedgerTokens.InflowGreen
                            )
                        }
                        if (r.recommendations.isNotEmpty()) {
                            HorizontalDivider()
                            Text("Rekomendasi Strategi:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            r.recommendations.forEachIndexed { idx, rec ->
                                Text("${idx + 1}. $rec", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

// =============================================================================
// TAB 4 (FITUR #5): Verifikasi Foto Dokumen (AI Vision) & Audit Fraud Setoran
// =============================================================================
@Composable
private fun AiFraudAndVisionTab(
    data: LedgerWorkspaceData,
    onOpenDailyRemittance: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isAuditing by remember { mutableStateOf(false) }
    var fraudReport by remember { mutableStateOf<AiFraudAuditReport?>(null) }
    var fraudError by remember { mutableStateOf<String?>(null) }

    var isVerifyingPhoto by remember { mutableStateOf(false) }
    var photoReport by remember { mutableStateOf<AiDocumentPhotoVerification?>(null) }
    var photoError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isVerifyingPhoto = true
                photoError = null
                val bitmap = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }.getOrNull()
                }
                if (bitmap == null) {
                    photoError = "Gagal membuka foto yang dipilih."
                } else {
                    when (val res = GeminiBusinessAiService.verifyDocumentPhoto(bitmap, "KTP / Bukti Serah Terima / Bukti Setoran")) {
                        is BusinessAiResult.Success -> photoReport = res.data
                        is BusinessAiResult.Error -> photoError = res.message
                    }
                }
                isVerifyingPhoto = false
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    enabled = !isAuditing,
                    onClick = {
                        scope.launch {
                            isAuditing = true
                            fraudError = null
                            when (val res = GeminiBusinessAiService.auditFraudAndRemittances(data)) {
                                is BusinessAiResult.Success -> fraudReport = res.data
                                is BusinessAiResult.Error -> fraudError = res.message
                            }
                            isAuditing = false
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ai_run_fraud_audit_button")
                ) {
                    if (isAuditing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Audit...")
                    } else {
                        Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Audit Setoran", maxLines = 1)
                    }
                }
                OutlinedButton(
                    enabled = !isVerifyingPhoto,
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ai_pick_photo_verify_button")
                ) {
                    if (isVerifyingPhoto) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cek Foto...")
                    } else {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cek Foto KTP", maxLines = 1)
                    }
                }
            }
        }

        if (!photoError.isNullOrBlank()) {
            item { AiErrorBanner(photoError!!) }
        }

        photoReport?.let { p ->
            item {
                val accent = if (p.isAcceptable) LedgerTokens.InflowGreen else LedgerTokens.OutflowRed
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Hasil AI Vision: ${if (p.isAcceptable) "Layak" else "Perlu Foto Ulang"} (${p.qualityScore}/100)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                        if (p.detectedIssues.isNotEmpty()) {
                            Text("Temuan: ${p.detectedIssues.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(p.recommendation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (!fraudError.isNullOrBlank()) {
            item { AiErrorBanner(fraudError!!) }
        }

        fraudReport?.let { rep ->
            item {
                val accent = when (rep.overallRiskLevel) {
                    "AMAN" -> LedgerTokens.InflowGreen
                    "TINGGI" -> LedgerTokens.OutflowRed
                    else -> LedgerTokens.DueSoonAmber
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Status Audit: ${rep.overallRiskLevel}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                            Text(
                                text = "Skor ${rep.anomalyScore}/100",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                        Text(rep.summary, style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(
                            onClick = onOpenDailyRemittance,
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text("Buka Setoran Harian")
                        }
                    }
                }
            }

            items(rep.findings) { finding ->
                val fColor = when (finding.severity) {
                    "TINGGI" -> LedgerTokens.OutflowRed
                    "SEDANG" -> LedgerTokens.DueSoonAmber
                    else -> MaterialTheme.colorScheme.primary
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "[${finding.severity}] ${finding.title}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = fColor
                        )
                        Text(finding.detail, style = MaterialTheme.typography.bodySmall)
                        if (finding.actionTip.isNotBlank()) {
                            Text(
                                text = "Saran: ${finding.actionTip}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiQuickCreditActionCard(
    credit: CreditContract,
    badgeText: String,
    subtitle: String,
    onPay: () -> Unit,
    onWhatsApp: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = credit.customerName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = "${credit.productName} • Tagihan ${FormatUtils.formatRupiah(credit.installmentAmount.coerceAtMost(credit.remainingBalance))}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPay,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).height(42.dp)
                ) {
                    Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Bayar")
                }
                OutlinedButton(
                    onClick = onWhatsApp,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).height(42.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WA AI")
                }
            }
        }
    }
}

@Composable
private fun AiErrorBanner(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}
