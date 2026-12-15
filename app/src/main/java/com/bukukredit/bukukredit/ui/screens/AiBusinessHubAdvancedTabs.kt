package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Loyalty
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.service.AiCatalogPricingReport
import com.bukukredit.bukukredit.service.AiLoyaltyRepeatReport
import com.bukukredit.bukukredit.service.AiTeamRegionReport
import com.bukukredit.bukukredit.service.BusinessAiResult
import com.bukukredit.bukukredit.service.GeminiBusinessAiExtensions
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import kotlinx.coroutines.launch

/**
 * Tab #3 (Baru): AI Evaluasi Kinerja Kolektor & Pembagian Wilayah.
 */
@Composable
fun AiTeamRegionTab(
    data: LedgerWorkspaceData
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<AiTeamRegionReport?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 12.dp)
    ) {
        item(key = "team_action") {
            Button(
                enabled = !isLoading,
                onClick = {
                    scope.launch {
                        isLoading = true
                        errorMsg = null
                        when (val res = GeminiBusinessAiExtensions.evaluateTeamAndRegions(data)) {
                            is BusinessAiResult.Success -> report = res.data
                            is BusinessAiResult.Error -> errorMsg = res.message
                        }
                        isLoading = false
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_team_region_run_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mengevaluasi Kolektor & Wilayah...")
                } else {
                    Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (report == null) "Evaluasi Kolektor & Wilayah (AI)" else "Perbarui Evaluasi Tim")
                }
            }
        }

        if (!errorMsg.isNullOrBlank()) {
            item(key = "team_err") { AdvancedAiErrorBanner(errorMsg!!) }
        }

        report?.let { r ->
            item(key = "team_summary") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Ringkasan Eksekutif Tim & Wilayah", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(r.executiveSummary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (r.collectorEvaluations.isNotEmpty()) {
                item(key = "col_header") {
                    Text("Evaluasi Kinerja Kolektor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(r.collectorEvaluations) { col ->
                    val badgeColor = when (col.statusBadge) {
                        "UNGGUL" -> LedgerTokens.InflowGreen
                        "PERLU_BANTUAN" -> LedgerTokens.OutflowRed
                        else -> LedgerTokens.DueSoonAmber
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(col.collectorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Surface(
                                    color = badgeColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "${col.statusBadge} • ${col.score}/100",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (col.strengthNote.isNotBlank()) {
                                Text("Kekuatan: ${col.strengthNote}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (col.improvementTip.isNotBlank()) {
                                Text(
                                    text = "Saran: ${col.improvementTip}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (r.regionInsights.isNotEmpty()) {
                item(key = "reg_header") {
                    Text("Analisis Beban Wilayah", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(r.regionInsights) { reg ->
                    val badgeColor = when (reg.loadBadge) {
                        "OPTIMAL" -> LedgerTokens.InflowGreen
                        "BERISIKO" -> LedgerTokens.OutflowRed
                        else -> LedgerTokens.DueSoonAmber
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(reg.regionName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = reg.loadBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor
                                )
                            }
                            Text(reg.summary, style = MaterialTheme.typography.bodySmall)
                            if (reg.actionTip.isNotBlank()) {
                                Text(
                                    text = "Tindakan: ${reg.actionTip}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (r.rebalancingActions.isNotEmpty()) {
                item(key = "rebal_card") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Saran Pemerataan Beban", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            r.rebalancingActions.forEach { step ->
                                Text("• $step", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tab #4 (Baru): AI Optimasi Harga, DP & Margin Katalog Produk.
 */
@Composable
fun AiCatalogPricingTab(
    data: LedgerWorkspaceData
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<AiCatalogPricingReport?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 12.dp)
    ) {
        item(key = "pricing_action") {
            Button(
                enabled = !isLoading,
                onClick = {
                    scope.launch {
                        isLoading = true
                        errorMsg = null
                        when (val res = GeminiBusinessAiExtensions.optimizeCatalogPricing(data)) {
                            is BusinessAiResult.Success -> report = res.data
                            is BusinessAiResult.Error -> errorMsg = res.message
                        }
                        isLoading = false
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_catalog_pricing_run_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Menganalisa Harga & Margin Katalog...")
                } else {
                    Icon(Icons.Rounded.Sell, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (report == null) "Analisa Harga & Margin Katalog (AI)" else "Analisa Ulang Katalog")
                }
            }
        }

        if (!errorMsg.isNullOrBlank()) {
            item(key = "pricing_err") { AdvancedAiErrorBanner(errorMsg!!) }
        }

        report?.let { r ->
            item(key = "pricing_summary") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Ringkasan Kesehatan Katalog", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(r.marketSummary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            items(r.productRecommendations) { prod ->
                val accent = when (prod.safetyBadge) {
                    "AMAN" -> LedgerTokens.InflowGreen
                    "BERISIKO" -> LedgerTokens.OutflowRed
                    else -> LedgerTokens.DueSoonAmber
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = prod.productName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = accent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = prod.safetyBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text("DP Minimal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${prod.recommendedMinDpPercent}%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text("Margin Ideal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${prod.recommendedMarginPercent}%", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text("Pola Aman", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(prod.safestFrequency, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (prod.rationale.isNotBlank()) {
                            Text(prod.rationale, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (r.pricingStrategyTips.isNotEmpty()) {
                item(key = "pricing_tips") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Tips Strategi Harga & DP", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            r.pricingStrategyTips.forEach { tip ->
                                Text("• $tip", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tab #5 (Baru): AI Pelanggan Loyal & Penawaran Repeat Order.
 */
@Composable
fun AiLoyaltyRepeatTab(
    data: LedgerWorkspaceData,
    onStartCreditForCustomer: (Customer) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<AiLoyaltyRepeatReport?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val customersById = remember(data.customers) { data.customers.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 12.dp)
    ) {
        item(key = "loyalty_action") {
            Button(
                enabled = !isLoading,
                onClick = {
                    scope.launch {
                        isLoading = true
                        errorMsg = null
                        when (val res = GeminiBusinessAiExtensions.findLoyalRepeatCustomers(data)) {
                            is BusinessAiResult.Success -> report = res.data
                            is BusinessAiResult.Error -> errorMsg = res.message
                        }
                        isLoading = false
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_loyalty_repeat_run_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mencari Pelanggan VIP & Repeat Order...")
                } else {
                    Icon(Icons.Rounded.Loyalty, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (report == null) "Cari Pelanggan Loyal & Repeat Order (AI)" else "Segarkan Daftar Loyal")
                }
            }
        }

        if (!errorMsg.isNullOrBlank()) {
            item(key = "loyalty_err") { AdvancedAiErrorBanner(errorMsg!!) }
        }

        report?.let { r ->
            item(key = "loyalty_summary") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Peluang Omzet Repeat Order", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(r.summary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            items(r.opportunities) { opp ->
                val customer = customersById[opp.customerId]
                val badgeColor = when (opp.loyaltyBadge) {
                    "VIP" -> MaterialTheme.colorScheme.primary
                    "HAMPIR_LUNAS" -> LedgerTokens.DueSoonAmber
                    else -> LedgerTokens.InflowGreen
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = customer?.name ?: opp.customerName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = badgeColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = opp.loyaltyBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (opp.recommendedLimitRupiah > 0L) {
                            Text(
                                text = "Saran Plafon Limit Baru: ${FormatUtils.formatRupiah(opp.recommendedLimitRupiah)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = LedgerTokens.InflowGreen
                            )
                        }
                        if (opp.offerAngle.isNotBlank()) {
                            Text(opp.offerAngle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (opp.whatsappOfferText.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = opp.whatsappOfferText,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Penawaran Repeat Order", opp.whatsappOfferText))
                                    onMessage("Pesan penawaran repeat order disalin.")
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f).height(42.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Salin", style = MaterialTheme.typography.labelSmall)
                            }
                            FilledTonalButton(
                                onClick = {
                                    openWhatsAppWithMessage(
                                        context = context,
                                        rawPhone = customer?.phone.orEmpty(),
                                        messageText = opp.whatsappOfferText,
                                        onMessage = onMessage
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f).height(42.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Kirim WA", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (customer != null && data.permissions.canCreateCredit) {
                            Button(
                                onClick = { onStartCreditForCustomer(customer) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Buat Kredit Baru untuk ${customer.name}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdvancedAiErrorBanner(message: String) {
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
