package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.service.AiCreditRiskAssessment
import com.bukukredit.bukukredit.service.AiDocumentPhotoVerification
import com.bukukredit.bukukredit.service.AiWhatsAppReminderDraft
import com.bukukredit.bukukredit.service.BusinessAiResult
import com.bukukredit.bukukredit.service.GeminiBusinessAiService
import com.bukukredit.bukukredit.service.WhatsAppReminderTone
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Fitur #1: Kartu inline Skor Risiko & Kelayakan Kredit Pelanggan (AI Credit Scoring)
 * di dalam form Catatan Kredit / Hutang Baru.
 */
@Composable
fun AiCreditRiskInlineCard(
    customer: Customer?,
    customerKtpNumber: String,
    itemName: String,
    totalPrice: Long,
    downPayment: Long,
    frequency: InstallmentFrequency,
    totalInstallments: Long,
    installmentAmount: Long,
    isHutangMode: Boolean,
    existingCredits: List<CreditContract>,
    onApplyRecommendedDp: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var assessment by remember { mutableStateOf<AiCreditRiskAssessment?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val canEvaluate = customer != null && totalPrice > 0L

    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Skor Kelayakan & Risiko AI",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    enabled = canEvaluate && !isLoading,
                    onClick = {
                        scope.launch {
                            isLoading = true
                            errorMsg = null
                            when (
                                val res = GeminiBusinessAiService.evaluateCreditRisk(
                                    customer = customer,
                                    customerKtpNumber = customerKtpNumber,
                                    itemName = itemName,
                                    totalPrice = totalPrice,
                                    downPayment = downPayment,
                                    frequency = frequency,
                                    totalInstallments = totalInstallments,
                                    installmentAmount = installmentAmount,
                                    isHutangMode = isHutangMode,
                                    existingCredits = existingCredits
                                )
                            ) {
                                is BusinessAiResult.Success -> assessment = res.data
                                is BusinessAiResult.Error -> errorMsg = res.message
                            }
                            isLoading = false
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("ai_evaluate_credit_risk_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Analisa...", style = MaterialTheme.typography.labelMedium)
                    } else {
                        Text(
                            text = if (assessment == null) "Cek AI" else "Analisa Ulang",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            if (!canEvaluate && assessment == null && errorMsg == null) {
                Text(
                    text = "Pilih pelanggan & isi harga untuk melihat skor risiko serta saran DP aman dari AI.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!errorMsg.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            assessment?.let { result ->
                val (badgeColor, badgeBg) = when (result.riskLevel) {
                    "RENDAH" -> LedgerTokens.InflowGreen to LedgerTokens.InflowBg
                    "TINGGI" -> LedgerTokens.OutflowRed to MaterialTheme.colorScheme.errorContainer
                    else -> LedgerTokens.DueSoonAmber to LedgerTokens.DueSoonBg
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "Risiko ${result.riskLevel} • Skor ${result.score}/100",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = result.approvalAdvice,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeColor
                    )
                }
                LinearProgressIndicator(
                    progress = { (result.score / 100f).coerceIn(0f, 1f) },
                    color = badgeColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
                Text(
                    text = result.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                result.keyFactors.forEach { factor ->
                    Text(
                        text = "• $factor",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (result.recommendedMinDpRupiah > 0L && result.recommendedMinDpRupiah < totalPrice) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Saran DP Aman (${result.recommendedDpPercent}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FormatUtils.formatRupiah(result.recommendedMinDpRupiah),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Button(
                            onClick = { onApplyRecommendedDp(result.recommendedMinDpRupiah) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("ai_apply_recommended_dp_button")
                        ) {
                            Text("Pakai DP Saran", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Fitur #5 (Inline Vision): Verifikasi kejelasan & kelayakan foto serah terima / KTP
 * langsung di form Catatan Kredit dengan Gemini Vision.
 */
@Composable
fun AiDocumentPhotoVerifyBar(
    photoBase64: String,
    documentLabel: String,
    modifier: Modifier = Modifier
) {
    if (photoBase64.isBlank()) return
    val scope = rememberCoroutineScope()
    var isChecking by remember { mutableStateOf(false) }
    var result by remember(photoBase64) { mutableStateOf<AiDocumentPhotoVerification?>(null) }
    var errorMsg by remember(photoBase64) { mutableStateOf<String?>(null) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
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
                        imageVector = Icons.Rounded.FactCheck,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Verifikasi Kualitas Foto (AI Vision)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(
                    enabled = !isChecking,
                    onClick = {
                        scope.launch {
                            isChecking = true
                            errorMsg = null
                            val bmp = withContext(Dispatchers.IO) {
                                runCatching {
                                    val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
                                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                }.getOrNull()
                            }
                            if (bmp == null) {
                                errorMsg = "Gagal membaca gambar foto."
                            } else {
                                when (val res = GeminiBusinessAiService.verifyDocumentPhoto(bmp, documentLabel)) {
                                    is BusinessAiResult.Success -> result = res.data
                                    is BusinessAiResult.Error -> errorMsg = res.message
                                }
                            }
                            isChecking = false
                        }
                    },
                    modifier = Modifier.testTag("ai_verify_handover_photo_button")
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Memeriksa...")
                    } else {
                        Text(if (result == null) "Periksa Foto" else "Cek Ulang")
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

            result?.let { v ->
                val accent = if (v.isAcceptable) LedgerTokens.InflowGreen else LedgerTokens.OutflowRed
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (v.isAcceptable) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${if (v.isAcceptable) "Foto Layak" else "Disarankan Foto Ulang"} • Skor ${v.qualityScore}/100",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                if (v.detectedIssues.isNotEmpty()) {
                    Text(
                        text = "Catatan: ${v.detectedIssues.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (v.recommendation.isNotBlank()) {
                    Text(
                        text = v.recommendation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/**
 * Fitur #2: Dialog Pembuat Pesan Penagihan WhatsApp Otomatis & Persuasif (AI)
 */
@Composable
fun AiWhatsAppReminderDialog(
    credit: CreditContract,
    storeName: String,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTone by remember { mutableStateOf(WhatsAppReminderTone.FRIENDLY) }
    var isGenerating by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<AiWhatsAppReminderDraft?>(null) }
    var editableText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun generate(tone: WhatsAppReminderTone) {
        scope.launch {
            isGenerating = true
            errorMsg = null
            when (val res = GeminiBusinessAiService.generateWhatsAppReminder(credit, storeName, tone)) {
                is BusinessAiResult.Success -> {
                    draft = res.data
                    editableText = res.data.messageText
                }
                is BusinessAiResult.Error -> errorMsg = res.message
            }
            isGenerating = false
        }
    }

    LaunchedEffect(credit.id) {
        generate(selectedTone)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
        title = { Text("Pesan Tagih WhatsApp (AI)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${credit.customerName} • ${credit.productName}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Pilih gaya pesan:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WhatsAppReminderTone.entries.take(2).forEach { tone ->
                            FilterChip(
                                selected = selectedTone == tone,
                                onClick = {
                                    selectedTone = tone
                                    generate(tone)
                                },
                                label = { Text(tone.labelId, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    val third = WhatsAppReminderTone.PERSONAL
                    FilterChip(
                        selected = selectedTone == third,
                        onClick = {
                            selectedTone = third
                            generate(third)
                        },
                        label = { Text(third.labelId, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (isGenerating) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Menyusun pesan penagihan dengan AI...", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            TextButton(onClick = { generate(selectedTone) }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Coba Lagi")
                            }
                        }
                    }
                }

                if (editableText.isNotBlank()) {
                    OutlinedTextField(
                        value = editableText,
                        onValueChange = { editableText = it },
                        label = { Text("Teks Pesan (Bisa Diedit)") },
                        minLines = 5,
                        maxLines = 9,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_whatsapp_message_input")
                    )
                    draft?.followUpTip?.takeIf { it.isNotBlank() }?.let { tip ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Tips: $tip",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = editableText.isNotBlank(),
                        onClick = {
                            val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clip?.setPrimaryClip(ClipData.newPlainText("Pesan Tagih AI", editableText))
                            onMessage("Pesan penagihan disalin ke clipboard")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ai_whatsapp_copy_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Salin")
                    }
                    Button(
                        enabled = editableText.isNotBlank(),
                        onClick = {
                            val normalizedPhone = normalizeIndonesianPhoneForWa(credit.customerPhone)
                            val encoded = Uri.encode(editableText)
                            val waUrl = if (normalizedPhone.isNotBlank()) {
                                "https://wa.me/$normalizedPhone?text=$encoded"
                            } else {
                                "https://wa.me/?text=$encoded"
                            }
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)))
                            }.onFailure {
                                val fallback = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, editableText)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(fallback, "Kirim Pesan Tagih"))
                                }.onFailure {
                                    onMessage("Tidak dapat membuka WhatsApp di perangkat ini.")
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ai_whatsapp_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("WhatsApp")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

private fun normalizeIndonesianPhoneForWa(raw: String): String {
    val digits = raw.replace(Regex("[^0-9]"), "")
    return when {
        digits.isEmpty() -> ""
        digits.startsWith("0") -> "62${digits.drop(1)}"
        digits.startsWith("62") -> digits
        digits.startsWith("8") -> "62$digits"
        else -> digits
    }
}
