package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.service.AiKtpOcrResult
import com.bukukredit.bukukredit.service.AiLegalClauseDraft
import com.bukukredit.bukukredit.service.AiRestructuringOption
import com.bukukredit.bukukredit.service.AiRestructuringPlan
import com.bukukredit.bukukredit.service.BusinessAiResult
import com.bukukredit.bukukredit.service.GeminiBusinessAiExtensions
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Fitur #1 (Baru): Scan KTP Otomatis dengan Gemini Vision OCR di Form Pelanggan.
 * Melengkapi ML Kit Offline untuk foto KTP buram/miring agar NIK, Nama, dan Alamat terisi akurat.
 */
@Composable
fun AiKtpVisionOcrBar(
    ktpPhotoBase64: String,
    onApplyExtractedData: (nik: String, fullName: String, address: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (ktpPhotoBase64.isBlank()) return
    val scope = rememberCoroutineScope()
    var isScanning by remember { mutableStateOf(false) }
    var result by remember(ktpPhotoBase64) { mutableStateOf<AiKtpOcrResult?>(null) }
    var errorMsg by remember(ktpPhotoBase64) { mutableStateOf<String?>(null) }

    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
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
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = "Scan KTP AI Vision",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Scan KTP Akurat (AI Vision)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Auto-isi NIK, Nama & Alamat dari foto KTP",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalButton(
                    enabled = !isScanning,
                    onClick = {
                        scope.launch {
                            isScanning = true
                            errorMsg = null
                            val bmp = withContext(Dispatchers.IO) {
                                runCatching {
                                    val bytes = Base64.decode(ktpPhotoBase64, Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                }.getOrNull()
                            }
                            if (bmp == null) {
                                errorMsg = "Gagal membaca gambar KTP."
                            } else {
                                when (val res = GeminiBusinessAiExtensions.scanKtpWithGeminiVision(bmp)) {
                                    is BusinessAiResult.Success -> {
                                        result = res.data
                                        if (res.data.nik.isNotBlank() || res.data.fullName.isNotBlank() || res.data.address.isNotBlank()) {
                                            onApplyExtractedData(res.data.nik, res.data.fullName, res.data.address)
                                        }
                                    }
                                    is BusinessAiResult.Error -> errorMsg = res.message
                                }
                            }
                            isScanning = false
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("ai_ktp_vision_scan_button")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan...", style = MaterialTheme.typography.labelSmall)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan AI", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            result?.let { r ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (r.nik.length == 16) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = if (r.nik.length == 16) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = r.confidenceNote.ifBlank {
                            if (r.nik.length == 16) "NIK, Nama & Alamat berhasil diisi dari KTP." else "Sebagian data KTP terbaca, periksa kembali."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (r.qualityWarning.isNotBlank()) {
                    Text(
                        text = "Catatan foto: ${r.qualityWarning}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LedgerTokens.DueSoonAmber
                    )
                }
            }
        }
    }
}

/**
 * Fitur #2 (Baru): Dialog AI Penyelamat Kredit Macet (Restrukturisasi Cicilan).
 */
@Composable
fun AiRestructuringAdvisorDialog(
    credit: CreditContract,
    storeName: String,
    canApplyToContract: Boolean,
    onApplyOption: (AiRestructuringOption) -> Unit,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var plan by remember { mutableStateOf<AiRestructuringPlan?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun loadPlan() {
        scope.launch {
            isLoading = true
            errorMsg = null
            when (val res = GeminiBusinessAiExtensions.generateRestructuringOptions(credit, storeName)) {
                is BusinessAiResult.Success -> plan = res.data
                is BusinessAiResult.Error -> errorMsg = res.message
            }
            isLoading = false
        }
    }

    LaunchedEffect(credit.id) {
        loadPlan()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Handshake, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("Penyelamat Kredit Macet (AI)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${credit.customerName} • Sisa ${FormatUtils.formatRupiah(credit.remainingBalance)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 16.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Gemini AI sedang menyusun 3 opsi restrukturisasi...", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                plan?.let { p ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(p.riskSummary, style = MaterialTheme.typography.bodySmall)
                            if (p.recommendedStrategy.isNotBlank()) {
                                Text(
                                    text = "Rekomendasi: ${p.recommendedStrategy}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    p.options.forEachIndexed { idx, opt ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_restructure_option_$idx")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}. ${opt.optionTitle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Sisa Angsuran Baru: ${opt.newRemainingInstallments}x • ${FormatUtils.formatRupiah(opt.suggestedInstallmentRupiah)} / ${credit.frequencyEnum().unitLabel}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (opt.discountRupiah > 0L) {
                                    Text(
                                        text = "Potongan / Diskon: ${FormatUtils.formatRupiah(opt.discountRupiah)}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = LedgerTokens.InflowGreen
                                    )
                                }
                                if (opt.cashflowImpactNote.isNotBlank()) {
                                    Text(
                                        text = opt.cashflowImpactNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (opt.whatsappOfferText.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = opt.whatsappOfferText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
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
                                            cm.setPrimaryClip(ClipData.newPlainText("Tawaran Restrukturisasi", opt.whatsappOfferText))
                                            onMessage("Tawaran restrukturisasi disalin.")
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.weight(1f).height(40.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Salin", style = MaterialTheme.typography.labelSmall)
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            openWhatsAppWithMessage(
                                                context = context,
                                                rawPhone = credit.customerPhone,
                                                messageText = opt.whatsappOfferText,
                                                onMessage = onMessage
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.weight(1f).height(40.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Kirim WA", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (canApplyToContract) {
                                    Button(
                                        onClick = { onApplyOption(opt) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                            .testTag("ai_restructure_apply_$idx")
                                    ) {
                                        Text("Terapkan Opsi Ini ke Kontrak")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !isLoading, onClick = { loadPlan() }) {
                Text("Analisa Ulang")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}

/**
 * Fitur #6 (Baru): AI Penyusun Pasal Perjanjian Khusus di Form Surat Perjanjian.
 */
@Composable
fun AiAgreementClauseAssistantBar(
    agreementText: String,
    isHutangMode: Boolean,
    onInsertClause: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    var topicInput by remember { mutableStateOf("") }
    var isDrafting by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<AiLegalClauseDraft?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val quickTopics = remember(isHutangMode) {
        if (isHutangMode) {
            listOf(
                "Jaminan BPKB / Barang Berharga",
                "Denda Keterlambatan Wajar",
                "Pelunasan Dipercepat & Keringanan",
                "Penyelesaian Musyawarah & Saksi"
            )
        } else {
            listOf(
                "Hak Penarikan Unit Bila Macet",
                "Denda Keterlambatan Cicilan",
                "Larangan Pindah Tangan Barang",
                "Pelunasan Dipercepat & Diskon"
            )
        }
    }

    fun generateClause(topic: String) {
        val clean = topic.trim()
        if (clean.isBlank() || isDrafting) return
        topicInput = clean
        scope.launch {
            isDrafting = true
            errorMsg = null
            when (val res = GeminiBusinessAiExtensions.draftCustomAgreementClause(clean, isHutangMode, agreementText)) {
                is BusinessAiResult.Success -> draft = res.data
                is BusinessAiResult.Error -> errorMsg = res.message
            }
            isDrafting = false
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.36f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = "AI Penyusun Pasal Perjanjian",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "AI Penyusun Pasal Tambahan",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("ai_clause_toggle_button")
                ) {
                    Text(if (expanded) "Sembunyikan" else "Buat Pasal")
                }
            }

            if (expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickTopics.forEach { preset ->
                        FilterChip(
                            selected = topicInput == preset,
                            onClick = { generateClause(preset) },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                        )
                    }
                }

                OutlinedTextField(
                    value = topicInput,
                    onValueChange = { topicInput = it; errorMsg = null },
                    label = { Text("Topik pasal khusus yang diinginkan") },
                    placeholder = { Text("Misal: Denda 1% per minggu bila telat lebih dari 7 hari") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_clause_topic_input")
                )

                FilledTonalButton(
                    enabled = !isDrafting && topicInput.isNotBlank(),
                    onClick = { generateClause(topicInput) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("ai_clause_generate_button")
                ) {
                    if (isDrafting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Menyusun Pasal Hukum...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Susun Pasal dengan AI")
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                draft?.let { d ->
                    HorizontalDivider()
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = d.clauseTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = d.clauseBody,
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (d.plainExplanation.isNotBlank()) {
                                Text(
                                    text = "Ringkasan: ${d.plainExplanation}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val block = "\n\n${d.clauseTitle}\n${d.clauseBody}".trimEnd()
                            onInsertClause(agreementText.trimEnd() + block)
                            draft = null
                            topicInput = ""
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("ai_clause_insert_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sisipkan ke Surat Perjanjian")
                    }
                }
            }
        }
    }
}

internal fun openWhatsAppWithMessage(
    context: Context,
    rawPhone: String,
    messageText: String,
    onMessage: (String) -> Unit
) {
    val digits = rawPhone.filter(Char::isDigit)
    val intlPhone = when {
        digits.startsWith("0") -> "62${digits.drop(1)}"
        digits.startsWith("62") -> digits
        digits.isNotBlank() -> "62$digits"
        else -> ""
    }
    val encoded = Uri.encode(messageText.trim())
    val url = if (intlPhone.isNotBlank()) {
        "https://wa.me/$intlPhone?text=$encoded"
    } else {
        "https://wa.me/?text=$encoded"
    }
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }.onFailure {
        onMessage("Tidak dapat membuka WhatsApp. Silakan salin pesan secara manual.")
    }
}
