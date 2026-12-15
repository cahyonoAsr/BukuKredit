package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ZoomIn
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import com.bukukredit.bukukredit.ui.theme.MonetPopupContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.SuperUserBillingConfig
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRenewalRequest
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.SyncDialogWindowSecureFlag
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap

private val RENEWAL_PRESET_DAYS = listOf(7, 14, 30, 90, 180, 365)
private val RENEWAL_PAYMENT_METHODS = listOf("Transfer Bank", "DANA", "OVO", "GoPay", "ShopeePay", "QRIS")

/**
 * Master Owner (saputragadel@gmail.com) dialog for editing bank account number,
 * holder name, other payment methods, pricing info, WA contact, and optional QRIS photo.
 */
@Composable
fun EditSuperUserBillingConfigDialog(
    initial: SuperUserBillingConfig?,
    isSaving: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        bankName: String,
        accountNumber: String,
        accountHolderName: String,
        otherPaymentMethods: String,
        dailyPriceRupiah: Long,
        priceNote: String,
        whatsappContact: String,
        qrisPhotoBase64: String
    ) -> Unit
) {
    var bankName by remember(initial) { mutableStateOf(initial?.bankName.orEmpty()) }
    var accountNumber by remember(initial) { mutableStateOf(initial?.accountNumber.orEmpty()) }
    var accountHolderName by remember(initial) { mutableStateOf(initial?.accountHolderName.orEmpty()) }
    var otherPaymentMethods by remember(initial) { mutableStateOf(initial?.otherPaymentMethods.orEmpty()) }
    var dailyPriceText by remember(initial) {
        mutableStateOf(initial?.dailyPriceRupiah?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var priceNote by remember(initial) { mutableStateOf(initial?.priceNote.orEmpty()) }
    var whatsappContact by remember(initial) { mutableStateOf(initial?.whatsappContact.orEmpty()) }
    var qrisPhotoBase64 by remember(initial) { mutableStateOf(initial?.qrisPhotoBase64.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val parsedDailyPrice = dailyPriceText.toLongOrNull()?.coerceIn(0L, 100_000_000L) ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pengaturan Pembayaran Sewa")
            }
        },
        text = {
            val dialogScrollState = rememberScrollState()
            BindScrollPerformanceGate(dialogScrollState)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(dialogScrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Rekening, nama pemilik, dan metode pembayaran lainnya dapat diubah kapan saja dan langsung tampil di menu Perpanjang Sewa akun Super User lain.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it.take(80); errorMsg = null },
                    label = { Text("Nama Bank (cth: BCA / BRI / Mandiri)") },
                    leadingIcon = { Icon(Icons.Rounded.AccountBalance, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("billing_bank_name_input")
                )

                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it.take(60); errorMsg = null },
                    label = { Text("Nomor Rekening") },
                    leadingIcon = { Icon(Icons.Rounded.CreditCard, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("billing_account_number_input")
                )

                OutlinedTextField(
                    value = accountHolderName,
                    onValueChange = { accountHolderName = it.take(80); errorMsg = null },
                    label = { Text("Atas Nama Pemilik Rekening") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("billing_account_holder_input")
                )

                OutlinedTextField(
                    value = otherPaymentMethods,
                    onValueChange = { otherPaymentMethods = it.take(600); errorMsg = null },
                    label = { Text("Metode Pembayaran Lainnya") },
                    placeholder = { Text("Contoh:\nDANA: 0812-xxxx-xxxx a.n Nama\nOVO / GoPay: 0812-xxxx-xxxx") },
                    leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("billing_other_methods_input")
                )

                OutlinedTextField(
                    value = dailyPriceText,
                    onValueChange = { raw -> dailyPriceText = raw.filter(Char::isDigit).take(9); errorMsg = null },
                    label = { Text("Harga Sewa Per Hari (Rp/hari)") },
                    placeholder = { Text("Contoh: 2000") },
                    leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
                    suffix = { Text("/ hari") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    supportingText = {
                        Text("Nominal bayar Super User lain otomatis = Harga/Hari × Jumlah Hari (tidak bisa diubah Super User).")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("billing_daily_price_input")
                )

                if (parsedDailyPrice > 0L) {
                    Surface(
                        color = LedgerTokens.InflowGreen.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.30f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Simulasi Otomatis: 7 hr ${FormatUtils.formatRupiah(parsedDailyPrice * 7L)} • 30 hr ${FormatUtils.formatRupiah(parsedDailyPrice * 30L)} • 90 hr ${FormatUtils.formatRupiah(parsedDailyPrice * 90L)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = priceNote,
                    onValueChange = { priceNote = it.take(600); errorMsg = null },
                    label = { Text("Catatan Tarif Sewa Tambahan (Opsional)") },
                    placeholder = { Text("Contoh: Promo diskon khusus perpanjangan 1 tahun") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("billing_price_note_input")
                )

                OutlinedTextField(
                    value = whatsappContact,
                    onValueChange = { whatsappContact = it.take(30); errorMsg = null },
                    label = { Text("Nomor WhatsApp Konfirmasi (Opsional)") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("billing_wa_input")
                )

                StandalonePhotoPickerCard(
                    title = "Foto QRIS Pembayaran (Opsional)",
                    icon = Icons.Rounded.QrCode2,
                    base64 = qrisPhotoBase64,
                    testTagPrefix = "billing_qris_photo",
                    maxDimensionPx = 800,
                    maxBase64Chars = 240_000,
                    requiredHint = "Unggah gambar QRIS jika menerima pembayaran scan QR",
                    onPhotoChanged = {
                        qrisPhotoBase64 = it
                        errorMsg = null
                    }
                )

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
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
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    if (accountNumber.isBlank() && otherPaymentMethods.isBlank() && qrisPhotoBase64.isBlank() && parsedDailyPrice <= 0L) {
                        errorMsg = "Isi minimal Harga Sewa Per Hari, Nomor Rekening, Metode Pembayaran Lainnya, atau Foto QRIS."
                    } else {
                        onSave(
                            bankName.trim(),
                            accountNumber.trim(),
                            accountHolderName.trim(),
                            otherPaymentMethods.trim(),
                            parsedDailyPrice,
                            priceNote.trim(),
                            whatsappContact.trim(),
                            qrisPhotoBase64
                        )
                    }
                },
                modifier = Modifier.testTag("save_billing_config_confirm_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Simpan Pengaturan")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

/**
 * Master Owner (saputragadel@gmail.com) card displaying incoming Super User rental extension
 * payment proofs with zoomable proof photo preview and Approve & Extend / Reject actions.
 */
@Composable
fun MasterSuperUserRenewalReviewCard(
    renewals: List<SuperUserRenewalRequest>,
    onApprove: (SuperUserRenewalRequest, Int?) -> Unit,
    onReject: (SuperUserRenewalRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    if (renewals.isEmpty()) return

    var viewingProofBitmap by remember { mutableStateOf<Pair<String, ImageBitmap>?>(null) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .fillMaxWidth()
            .testTag("master_super_user_renewal_review_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = "Bukti Perpanjangan Sewa",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(7.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bukti Perpanjangan Sewa Masuk (${renewals.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Periksa foto bukti bayar lalu Terima & Perpanjang atau Tolak.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            renewals.forEach { req ->
                MasterRenewalRequestItem(
                    req = req,
                    onViewPhoto = { title, bmp -> viewingProofBitmap = title to bmp },
                    onApprove = onApprove,
                    onReject = onReject
                )
            }
        }
    }

    viewingProofBitmap?.let { (title, bitmap) ->
        FullScreenPhotoPreviewDialog(
            title = title,
            bitmap = bitmap,
            onDismiss = { viewingProofBitmap = null }
        )
    }
}

@Composable
private fun MasterRenewalRequestItem(
    req: SuperUserRenewalRequest,
    onViewPhoto: (String, ImageBitmap) -> Unit,
    onApprove: (SuperUserRenewalRequest, Int?) -> Unit,
    onReject: (SuperUserRenewalRequest) -> Unit
) {
    val proofBitmap = rememberDecodedImageBitmap(req.proofPhotoBase64)
    var overrideDaysText by remember(req.id, req.requestedDays) {
        mutableStateOf(req.requestedDays.toString())
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_super_user_renewal_item_${req.email}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = req.displayName.ifBlank { req.email },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = req.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = LedgerTokens.InflowGreen.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "+${req.requestedDays} Hari",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = LedgerTokens.InflowGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (req.amountPaid > 0L) {
                    Text(
                        text = "Nominal: ${FormatUtils.formatRupiah(req.amountPaid)} • ${req.paymentMethod}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = "Metode: ${req.paymentMethod}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (req.senderAccountName.isNotBlank()) {
                    Text(
                        text = "Pengirim: ${req.senderAccountName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (req.notes.isNotBlank()) {
                    Text(
                        text = "Catatan: ${req.notes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val submittedAt = req.createdAt?.toDate()?.time ?: 0L
                if (submittedAt > 0L) {
                    Text(
                        text = "Dikirim: ${FormatUtils.formatDateTime(submittedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (proofBitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable {
                            onViewPhoto("Bukti Bayar • ${req.displayName}", proofBitmap)
                        }
                        .testTag("renewal_proof_photo_preview_${req.id}")
                ) {
                    Image(
                        bitmap = proofBitmap,
                        contentDescription = "Foto bukti pembayaran dari ${req.displayName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomIn,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Perbesar Bukti",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = overrideDaysText,
                onValueChange = { raw -> overrideDaysText = raw.filter(Char::isDigit).take(4) },
                label = { Text("Hari yang Ditambahkan") },
                leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) },
                suffix = { Text("hari") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onReject(req) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(0.85f)
                        .height(48.dp)
                        .testTag("reject_renewal_button_${req.email}")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tolak", maxLines = 1)
                }
                Button(
                    onClick = {
                        val days = overrideDaysText.toIntOrNull()?.coerceIn(1, 3650) ?: req.requestedDays
                        onApprove(req, days)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LedgerTokens.InflowGreen),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .testTag("approve_renewal_button_${req.email}")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Terima & Perpanjang", maxLines = 1)
                }
            }
        }
    }
}

/**
 * Master Owner (saputragadel@gmail.com) card displaying full history of Super User renewal
 * submissions (PENDING, APPROVED, REJECTED) with delete capability.
 */
@Composable
fun MasterSuperUserRenewalHistoryCard(
    renewals: List<SuperUserRenewalRequest>,
    onDeleteRenewal: (SuperUserRenewalRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    if (renewals.isEmpty()) return

    var viewingProofBitmap by remember { mutableStateOf<Pair<String, ImageBitmap>?>(null) }
    var deleteTarget by remember { mutableStateOf<SuperUserRenewalRequest?>(null) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .testTag("master_super_user_renewal_history_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Riwayat Pengajuan Perpanjangan (${renewals.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Semua riwayat perpanjangan Super User. Ketuk ikon hapus untuk membersihkan riwayat.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                renewals.take(30).forEach { item ->
                    val status = item.statusEnum()
                    val statusColor = when (status) {
                        SuperUserRequestStatus.PENDING -> LedgerTokens.DueSoonAmber
                        SuperUserRequestStatus.APPROVED -> LedgerTokens.InflowGreen
                        SuperUserRequestStatus.REJECTED -> LedgerTokens.OutflowRed
                    }
                    val thumb = rememberDecodedImageBitmap(item.proofPhotoBase64)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.30f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb,
                                    contentDescription = "Bukti bayar ${item.displayName}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            viewingProofBitmap = "Bukti Bayar • ${item.displayName}" to thumb
                                        }
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.displayName.ifBlank { item.email },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        color = statusColor.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = status.labelId,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "+${item.requestedDays} Hari • ${item.paymentMethod}" +
                                        if (item.amountPaid > 0L) " • ${FormatUtils.formatRupiah(item.amountPaid)}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val ts = item.createdAt?.toDate()?.time ?: 0L
                                if (ts > 0L) {
                                    Text(
                                        text = "${item.email} • ${FormatUtils.formatDateTime(ts)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { deleteTarget = item },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("master_delete_renewal_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Hapus riwayat perpanjangan ${item.displayName}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    viewingProofBitmap?.let { (title, bitmap) ->
        FullScreenPhotoPreviewDialog(
            title = title,
            bitmap = bitmap,
            onDismiss = { viewingProofBitmap = null }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus Riwayat Perpanjangan?") },
            text = {
                Text(
                    "Riwayat pengajuan perpanjangan +${target.requestedDays} hari dari ${target.displayName.ifBlank { target.email }} (${target.statusEnum().labelId}) akan dihapus permanen."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRenewal(target)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_master_delete_renewal_button")
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Batal") }
            }
        )
    }
}

/**
 * Non-master Google account sheet for viewing Admin Utama's editable payment accounts
 * (bank, account number, holder name, e-wallets, QRIS, daily rental rate) and uploading a
 * payment proof photo to extend Super User rental days. Never displays saputragadel@gmail.com text.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SuperUserRenewalSheet(
    billingConfig: SuperUserBillingConfig?,
    ownLicense: SuperUserLicense?,
    ownRenewals: List<SuperUserRenewalRequest>,
    defaultDisplayName: String,
    isSubmitting: Boolean = false,
    onSubmitRenewal: (
        displayName: String,
        requestedDays: Int,
        amountPaid: Long,
        paymentMethod: String,
        senderAccountName: String,
        notes: String,
        proofPhotoBase64: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onDeleteRenewal: (SuperUserRenewalRequest) -> Unit = {},
    onMessage: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val appearance = LocalAppAppearance.current
    val isScreenSecure = LocalScreenSecurityEnabled.current
    val baseCorner = (appearance.cornerStyle.baseRadiusDp + 8).coerceIn(14, 30).dp
    val sheetScrollState = rememberScrollState()
    BindScrollPerformanceGate(sheetScrollState)

    var displayName by remember(defaultDisplayName) { mutableStateOf(defaultDisplayName) }
    var daysText by remember { mutableStateOf("30") }
    var paymentMethod by remember { mutableStateOf("Transfer Bank") }
    var senderAccountName by remember { mutableStateOf(defaultDisplayName) }
    var notes by remember { mutableStateOf("") }
    var proofPhotoBase64 by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }
    var viewingImage by remember { mutableStateOf<Pair<String, ImageBitmap>?>(null) }
    var deleteTargetRenewal by remember { mutableStateOf<SuperUserRenewalRequest?>(null) }

    val parsedDays = daysText.toIntOrNull()?.coerceIn(1, 3650) ?: 0
    val dailyRate = billingConfig?.dailyPriceRupiah?.coerceAtLeast(0L) ?: 0L
    val computedAmount = billingConfig?.computeRentalAmount(parsedDays) ?: 0L
    val qrisBitmap = rememberDecodedImageBitmap(billingConfig?.qrisPhotoBase64.orEmpty())

    val dialogProperties = remember(isScreenSecure) {
        DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            securePolicy = if (isScreenSecure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit,
            usePlatformDefaultWidth = false
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = dialogProperties
    ) {
        SyncDialogWindowSecureFlag(isScreenSecure)
        MonetPopupContainer(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .fillMaxWidth()
                .widthIn(min = 280.dp, max = 560.dp)
                .imePadding()
                .testTag("super_user_renewal_sheet"),
            cornerRadiusDp = baseCorner,
            shape = RoundedCornerShape(baseCorner)
        ) {
            val scheme = MaterialTheme.colorScheme
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp)
            ) {
                // === FIXED FLOATING POPUP HEADER ===
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = scheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Payments,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Perpanjang Sewa Super User",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Transfer ke Admin Utama & unggah bukti bayar",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_super_user_renewal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup perpanjangan sewa",
                            tint = scheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // === SCROLLABLE RENEWAL CONTENT ===
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(sheetScrollState),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

            if (ownLicense != null) {
                SuperUserActivePeriodBanner(
                    license = ownLicense,
                    compact = true
                )
            }

            // Master Owner's live payment details card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("renewal_payment_details_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Rekening & Metode Pembayaran Admin Utama",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (billingConfig == null || (!billingConfig.hasPaymentDetails() && billingConfig.dailyPriceRupiah <= 0L)) {
                        Text(
                            text = "Admin Utama belum mengatur informasi rekening pembayaran. Silakan hubungi Admin Utama melalui Chat Admin untuk info rekening.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        if (dailyRate > 0L) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Tarif Sewa Harian",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "${FormatUtils.formatRupiah(dailyRate)} / hari",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (billingConfig.accountNumber.isNotBlank() || billingConfig.bankName.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        if (billingConfig.bankName.isNotBlank()) {
                                            Text(
                                                text = billingConfig.bankName,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (billingConfig.accountNumber.isNotBlank()) {
                                            Text(
                                                text = billingConfig.accountNumber,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (billingConfig.accountHolderName.isNotBlank()) {
                                            Text(
                                                text = "a.n. ${billingConfig.accountHolderName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (billingConfig.accountNumber.isNotBlank()) {
                                        FilledTonalButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(billingConfig.accountNumber))
                                                onMessage("Nomor rekening berhasil disalin")
                                            },
                                            modifier = Modifier
                                                .height(44.dp)
                                                .testTag("copy_account_number_button")
                                        ) {
                                            Icon(
                                                Icons.Rounded.ContentCopy,
                                                contentDescription = "Salin Nomor Rekening",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Salin")
                                        }
                                    }
                                }
                            }
                        }

                        if (billingConfig.otherPaymentMethods.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Metode Pembayaran Lainnya",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = billingConfig.otherPaymentMethods,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (billingConfig.priceNote.isNotBlank()) {
                            Surface(
                                color = LedgerTokens.InflowGreen.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = billingConfig.priceNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (billingConfig.whatsappContact.isNotBlank()) {
                            Text(
                                text = "WA Konfirmasi: ${billingConfig.whatsappContact}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (qrisBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .clickable { viewingImage = "QRIS Pembayaran Admin Utama" to qrisBitmap }
                                    .testTag("renewal_qris_image")
                            ) {
                                Image(
                                    bitmap = qrisBitmap,
                                    contentDescription = "Kode QRIS Pembayaran",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp)
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.62f),
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "Ketuk untuk perbesar QRIS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Form Upload Bukti Perpanjangan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(80); errorMsg = null },
                label = { Text("Nama Super User / Usaha *") },
                leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("renewal_display_name_input")
            )

            Text(
                text = "Durasi Perpanjangan (Hari) *",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RENEWAL_PRESET_DAYS.forEach { preset ->
                    FilterChip(
                        selected = parsedDays == preset,
                        onClick = { daysText = preset.toString(); errorMsg = null },
                        label = { Text("$preset Hari") }
                    )
                }
            }

            OutlinedTextField(
                value = daysText,
                onValueChange = { raw -> daysText = raw.filter(Char::isDigit).take(4); errorMsg = null },
                label = { Text("Jumlah Hari *") },
                suffix = { Text("hari") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("renewal_days_input")
            )

            OutlinedTextField(
                value = when {
                    dailyRate <= 0L -> "Tarif harian belum diatur Admin Utama"
                    parsedDays <= 0 -> FormatUtils.formatRupiah(0L)
                    else -> FormatUtils.formatRupiah(computedAmount)
                },
                onValueChange = {},
                readOnly = true,
                enabled = false,
                label = { Text("Nominal Bayar (Otomatis)") },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = "Nominal otomatis terkunci") },
                singleLine = true,
                supportingText = {
                    Text(
                        if (dailyRate > 0L) {
                            "$parsedDays hari × ${FormatUtils.formatRupiah(dailyRate)}/hari • Nominal ditetapkan Admin Utama (tidak dapat diubah)"
                        } else {
                            "Nominal otomatis akan muncul setelah Admin Utama mengatur harga sewa per hari."
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("renewal_amount_locked_display")
            )

            Text(
                text = "Metode Pembayaran Digunakan *",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RENEWAL_PAYMENT_METHODS.forEach { method ->
                    FilterChip(
                        selected = paymentMethod.equals(method, ignoreCase = true),
                        onClick = { paymentMethod = method; errorMsg = null },
                        label = { Text(method) }
                    )
                }
            }

            OutlinedTextField(
                value = paymentMethod,
                onValueChange = { paymentMethod = it.take(60); errorMsg = null },
                label = { Text("Detail Metode Pembayaran") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("renewal_method_input")
            )

            OutlinedTextField(
                value = senderAccountName,
                onValueChange = { senderAccountName = it.take(80); errorMsg = null },
                label = { Text("Atas Nama Pengirim (Opsional)") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("renewal_sender_name_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Catatan Pembayaran (Opsional)") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null) },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            StandalonePhotoPickerCard(
                title = "Foto Bukti Pembayaran (Wajib) *",
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                base64 = proofPhotoBase64,
                testTagPrefix = "renewal_proof_photo",
                maxDimensionPx = 900,
                maxBase64Chars = 280_000,
                requiredHint = "Unggah foto struk transfer / screenshot bukti bayar untuk dikirim ke Admin Utama",
                onPhotoChanged = {
                    proofPhotoBase64 = it
                    errorMsg = null
                }
            )

            // Own submission history
            if (ownRenewals.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Riwayat Pengajuan Perpanjangan (${ownRenewals.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ownRenewals.take(30).forEach { item ->
                        val status = item.statusEnum()
                        val statusColor = when (status) {
                            SuperUserRequestStatus.PENDING -> LedgerTokens.DueSoonAmber
                            SuperUserRequestStatus.APPROVED -> LedgerTokens.InflowGreen
                            SuperUserRequestStatus.REJECTED -> LedgerTokens.OutflowRed
                        }
                        val thumb = rememberDecodedImageBitmap(item.proofPhotoBase64)
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb,
                                        contentDescription = "Thumbnail bukti bayar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                viewingImage = "Bukti Bayar (+${item.requestedDays} Hari)" to thumb
                                            }
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "+${item.requestedDays} Hari • ${item.paymentMethod}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            color = statusColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = status.labelId,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (item.amountPaid > 0L) {
                                        Text(
                                            text = FormatUtils.formatRupiah(item.amountPaid),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val ts = item.createdAt?.toDate()?.time ?: 0L
                                    if (ts > 0L) {
                                        Text(
                                            text = FormatUtils.formatDateTime(ts),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { deleteTargetRenewal = item },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("own_delete_renewal_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Hapus riwayat pengajuan perpanjangan",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
                }

                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    scheme.primary.copy(alpha = 0.08f),
                                    scheme.primary.copy(alpha = 0.34f),
                                    scheme.tertiary.copy(alpha = 0.30f),
                                    scheme.primary.copy(alpha = 0.08f)
                                )
                            )
                        )
                )
                Spacer(modifier = Modifier.height(10.dp))

                // === PINNED BOTTOM SUBMIT FOOTER ===
                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = scheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (!successMsg.isNullOrBlank()) {
                    Surface(
                        color = LedgerTokens.InflowGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = LedgerTokens.InflowGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = successMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurface
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Button(
                    enabled = !isSubmitting,
                    onClick = {
                        val days = daysText.toIntOrNull() ?: 0
                        val amount = billingConfig?.computeRentalAmount(days) ?: 0L
                        when {
                            displayName.trim().isEmpty() ->
                                errorMsg = "Nama Super User / Usaha wajib diisi."
                            days !in 1..3650 ->
                                errorMsg = "Masukkan jumlah hari perpanjangan antara 1 s/d 3650 hari."
                            paymentMethod.trim().isEmpty() ->
                                errorMsg = "Metode pembayaran wajib diisi."
                            proofPhotoBase64.length < 10 ->
                                errorMsg = "Foto bukti pembayaran wajib diunggah terlebih dahulu."
                            else -> {
                                errorMsg = null
                                successMsg = null
                                onSubmitRenewal(
                                    displayName.trim(),
                                    days,
                                    amount,
                                    paymentMethod.trim(),
                                    senderAccountName.trim(),
                                    notes.trim(),
                                    proofPhotoBase64
                                ) { ok, msg ->
                                    if (ok) {
                                        successMsg = msg
                                        proofPhotoBase64 = ""
                                        notes = ""
                                    } else {
                                        errorMsg = msg
                                    }
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_super_user_renewal_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = scheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Kirim Bukti Pembayaran", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    viewingImage?.let { (title, bitmap) ->
        FullScreenPhotoPreviewDialog(
            title = title,
            bitmap = bitmap,
            onDismiss = { viewingImage = null }
        )
    }

    deleteTargetRenewal?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTargetRenewal = null },
            title = { Text("Hapus Riwayat Pengajuan?") },
            text = {
                Text(
                    "Riwayat pengajuan perpanjangan +${target.requestedDays} hari (${target.statusEnum().labelId}) akan dihapus dari daftar riwayat Anda."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRenewal(target)
                        deleteTargetRenewal = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_own_delete_renewal_button")
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetRenewal = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun FullScreenPhotoPreviewDialog(
    title: String,
    bitmap: ImageBitmap,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MonetPopupContainer(
            cornerRadiusDp = 16.dp,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 620.dp)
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
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup pratinjau")
                    }
                }
                Image(
                    bitmap = bitmap,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 240.dp, max = 480.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                )
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Tutup")
                }
            }
        }
    }
}
