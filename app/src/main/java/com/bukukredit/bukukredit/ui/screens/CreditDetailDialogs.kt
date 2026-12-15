package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Refresh
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import com.bukukredit.bukukredit.ui.theme.MonetDatePickerDialog as DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.ScheduleItemStatus
import com.bukukredit.bukukredit.data.model.StaffAccount
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.model.computeDefaultFinalDueDateMillis
import com.bukukredit.bukukredit.data.model.computeNextDueDateMillis
import com.bukukredit.bukukredit.data.model.generateInstallmentSchedule
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.LedgerTokens

@Composable
fun PayInstallmentDialog(
    credit: CreditContract,
    initialAmount: Long? = null,
    initialMethod: PaymentMethod? = null,
    initialNotes: String = "",
    openedByVoiceAi: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (amount: Long, method: PaymentMethod, notes: String) -> Unit
) {
    val isHutang = credit.isHutang()
    val defaultDue = credit.installmentAmount.coerceAtMost(credit.remainingBalance)
    val effectiveInitialAmount = initialAmount
        ?.takeIf { it > 0L }
        ?: defaultDue
    var amountText by remember(credit.id, initialAmount) { mutableStateOf(effectiveInitialAmount.toString()) }
    var method by remember(credit.id, initialMethod) { mutableStateOf(initialMethod ?: PaymentMethod.TUNAI) }
    var notes by remember(credit.id, initialNotes) { mutableStateOf(initialNotes) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isHutang) "Catat Pembayaran Angsuran Hutang" else "Catat Pembayaran Cicilan")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (openedByVoiceAi) {
                    Surface(
                        color = LedgerTokens.InflowBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.42f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Dibuka otomatis oleh Asisten Suara AI Bayar (Offline)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = LedgerTokens.InflowGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Text(
                    text = "${credit.customerName} — ${credit.productName}",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (isHutang) {
                        "Angsuran ke-${credit.paidInstallments + 1} dari ${credit.totalInstallments} • Sisa Hutang ${FormatUtils.formatRupiah(credit.remainingBalance)}"
                    } else {
                        "Cicilan ke-${credit.paidInstallments + 1} dari ${credit.totalInstallments} • Sisa ${FormatUtils.formatRupiah(credit.remainingBalance)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Nominal Dibayar (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { amountText = defaultDue.toString() }) {
                        Text(if (isHutang) "1x Angsuran" else "1x Cicilan")
                    }
                    TextButton(onClick = { amountText = credit.remainingBalance.toString() }) {
                        Text("Lunasi Semua")
                    }
                }

                Text("Metode Pembayaran", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { m ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(m.labelId) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toLongOrNull() ?: 0L
                    if (amt <= 0L) {
                        errorMsg = "Nominal harus lebih dari Rp 0."
                    } else {
                        onConfirm(amt, method, notes)
                    }
                }
            ) {
                Text("Bayar & Cetak Struk")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun CreditDetailDialog(
    credit: CreditContract,
    linkedCustomer: Customer? = null,
    payments: List<CashflowEntry>,
    storeProfile: UserProfile? = null,
    canDelete: Boolean = true,
    canEditCreditDetail: Boolean = false,
    canEditAgreement: Boolean = false,
    canCancelInstallment: Boolean = false,
    availableRegions: List<RegionItem> = RegionCatalog.defaultRegions,
    availableCollectors: List<StaffAccount> = emptyList(),
    onDismiss: () -> Unit,
    onPayClick: () -> Unit,
    onOpenReceipt: (CashflowEntry) -> Unit,
    onCancelInstallment: (CashflowEntry) -> Unit = {},
    onEditCreditDetail: (
        productName: String,
        customerPhone: String,
        customerKtpNumber: String,
        totalPrice: Long,
        downPayment: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        customInstallmentAmount: Long?,
        nextDueDateMillis: Long,
        finalDueDateMillis: Long,
        regionCode: String,
        assignedCollectorId: String,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onUpdateAgreement: (
        agreementText: String,
        newCustomerSig: String?,
        newFirstPartySig: String?,
        newWitness1Name: String?,
        newWitness1Sig: String?,
        newWitness2Name: String?,
        newWitness2Sig: String?
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onSavePdfToBackup: (fileName: String, pdfBytes: ByteArray) -> Unit = { _, _ -> },
    onMessage: (String) -> Unit = {},
    onDelete: () -> Unit
) {
    val isHutang = credit.isHutang()
    var confirmDelete by remember { mutableStateOf(false) }
    var showEditDetailDialog by remember { mutableStateOf(false) }
    var showAiWhatsAppDialog by remember { mutableStateOf(false) }
    var showAiRestructureDialog by remember { mutableStateOf(false) }
    var cancelTargetPayment by remember { mutableStateOf<CashflowEntry?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Jadwal, 1 = Kwitansi, 2 = Perjanjian
    var showAllSchedule by remember { mutableStateOf(false) }

    val schedule = remember(credit) {
        val anchor = if (credit.nextDueDateMillis > 0L) {
            credit.nextDueDateMillis
        } else {
            computeNextDueDateMillis(credit.startDateMillis, credit.frequencyEnum(), 1)
        }
        generateInstallmentSchedule(
            anchorDueDateMillis = anchor,
            frequency = credit.frequencyEnum(),
            totalInstallments = credit.totalInstallments,
            principalFinanced = credit.principalFinanced,
            installmentAmount = credit.installmentAmount,
            paidInstallments = credit.paidInstallments,
            isPaidOff = credit.statusEnum() == CreditStatus.PAID_OFF
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(credit.customerName, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canEditCreditDetail) {
                        IconButton(
                            onClick = { showEditDetailDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_credit_detail_button")
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = if (isHutang) "Edit detail hutang" else "Edit detail cicilan",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = if (isHutang) "Hapus hutang" else "Hapus kontrak",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        },
        text = {
            val dialogScrollState = rememberScrollState()
            BindScrollPerformanceGate(dialogScrollState)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(dialogScrollState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = credit.productName,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    RegionBadgeChip(
                        regionCode = credit.regionCode,
                        regions = availableRegions,
                        compact = true
                    )
                }
                val masterCustomerKtp = linkedCustomer?.ktpNumber.orEmpty().trim()
                val resolvedKtpNumber = credit.customerKtpNumber.trim().ifBlank { masterCustomerKtp }
                val isKtpAutoFromCustomer = credit.customerKtpNumber.isBlank() && masterCustomerKtp.isNotBlank()
                if (resolvedKtpNumber.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Badge,
                            contentDescription = "Nomor KTP Pelanggan",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isKtpAutoFromCustomer) {
                                "No. KTP (NIK): $resolvedKtpNumber (Data Pelanggan)"
                            } else {
                                "No. KTP (NIK): $resolvedKtpNumber"
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("credit_detail_ktp_number")
                        )
                    }
                }
                Text(
                    text = if (isHutang) {
                        "Total Pinjaman: ${FormatUtils.formatRupiah(credit.totalPrice)} • Bayar Awal: ${FormatUtils.formatRupiah(credit.downPayment)}"
                    } else {
                        "Harga Kredit: ${FormatUtils.formatRupiah(credit.totalPrice)} • DP: ${FormatUtils.formatRupiah(credit.downPayment)}"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = if (isHutang) {
                        "Pola Angsuran: ${credit.frequencyEnum().labelId} • ${FormatUtils.formatRupiah(credit.installmentAmount)} / ${credit.frequencyEnum().unitLabel} (${credit.paidInstallments}/${credit.totalInstallments})"
                    } else {
                        "Pola Cicilan: ${credit.frequencyEnum().labelId} • ${FormatUtils.formatRupiah(credit.installmentAmount)} / ${credit.frequencyEnum().unitLabel} (${credit.paidInstallments}/${credit.totalInstallments})"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                val finalDueMillis = credit.effectiveFinalDueDateMillis()
                if (finalDueMillis > 0L) {
                    Text(
                        text = "Jatuh Tempo Akhir (Harus Lunas): ${FormatUtils.formatDate(finalDueMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = LedgerTokens.DueSoonAmber,
                        modifier = Modifier.testTag("credit_detail_final_due_date")
                    )
                }
                Text(
                    text = if (isHutang) {
                        "Sisa Hutang: ${FormatUtils.formatRupiah(credit.remainingBalance)}"
                    } else {
                        "Sisa Tagihan: ${FormatUtils.formatRupiah(credit.remainingBalance)}"
                    },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (credit.remainingBalance == 0L) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary
                )

                val accountFirstPartySig = storeProfile?.firstPartySignatureBase64.orEmpty()
                val effectiveFirstPartySig = accountFirstPartySig.ifBlank { credit.firstPartySignatureBase64 }
                val detailFirstPartyBmp = rememberDecodedImageBitmap(effectiveFirstPartySig)

                val customerProfileSig = linkedCustomer?.signatureBase64.orEmpty()
                val effectiveCustomerSig = customerProfileSig.ifBlank { credit.customerSignatureBase64 }
                val detailCustomerBmp = rememberDecodedImageBitmap(effectiveCustomerSig)

                val accountW1Name = storeProfile?.defaultWitness1Name.orEmpty().trim()
                val accountW1Sig = storeProfile?.defaultWitness1SignatureBase64.orEmpty()
                val effectiveW1Name = credit.witness1Name.ifBlank { accountW1Name }
                val effectiveW1Sig = credit.witness1SignatureBase64.ifBlank { accountW1Sig }
                val detailW1Bmp = rememberDecodedImageBitmap(effectiveW1Sig)

                val accountW2Name = storeProfile?.defaultWitness2Name.orEmpty().trim()
                val accountW2Sig = storeProfile?.defaultWitness2SignatureBase64.orEmpty()
                val effectiveW2Name = credit.witness2Name.ifBlank { accountW2Name }
                val effectiveW2Sig = credit.witness2SignatureBase64.ifBlank { accountW2Sig }
                val detailW2Bmp = rememberDecodedImageBitmap(effectiveW2Sig)

                val hasAnyDetailSignature = detailFirstPartyBmp != null ||
                    detailCustomerBmp != null ||
                    effectiveW1Name.isNotBlank() || detailW1Bmp != null ||
                    effectiveW2Name.isNotBlank() || detailW2Bmp != null

                var zoomedDetailSig by remember { mutableStateOf<Pair<String, androidx.compose.ui.graphics.ImageBitmap>?>(null) }

                if (hasAnyDetailSignature) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("credit_detail_first_party_signature_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = LedgerTokens.InflowGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Tanda Tangan Para Pihak & Saksi",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val storeTitle = storeProfile?.storeName?.ifBlank { "Toko" } ?: "Toko"
                                DetailSignatureMiniCard(
                                    roleLabel = "Pihak Pertama",
                                    personName = storeTitle,
                                    sourceHint = if (accountFirstPartySig.isNotBlank()) "Otomatis dari Akun" else null,
                                    bmp = detailFirstPartyBmp,
                                    onClick = detailFirstPartyBmp?.let { bmp -> { zoomedDetailSig = "Pihak Pertama • $storeTitle" to bmp } },
                                    modifier = Modifier.weight(1f)
                                )
                                DetailSignatureMiniCard(
                                    roleLabel = "Pihak Kedua",
                                    personName = credit.customerName,
                                    sourceHint = if (customerProfileSig.isNotBlank()) "Data Pelanggan" else null,
                                    bmp = detailCustomerBmp,
                                    onClick = detailCustomerBmp?.let { bmp -> { zoomedDetailSig = "Pihak Kedua • ${credit.customerName}" to bmp } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (effectiveW1Name.isNotBlank() || detailW1Bmp != null ||
                                effectiveW2Name.isNotBlank() || detailW2Bmp != null
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val w1Display = effectiveW1Name.ifBlank { "-" }
                                    DetailSignatureMiniCard(
                                        roleLabel = "Saksi I",
                                        personName = w1Display,
                                        sourceHint = if ((credit.witness1Name.isBlank() && accountW1Name.isNotBlank()) ||
                                            (credit.witness1SignatureBase64.isBlank() && accountW1Sig.isNotBlank())
                                        ) "Otomatis dari Akun" else null,
                                        bmp = detailW1Bmp,
                                        onClick = detailW1Bmp?.let { bmp -> { zoomedDetailSig = "Saksi I • $w1Display" to bmp } },
                                        modifier = Modifier.weight(1f)
                                    )
                                    val w2Display = effectiveW2Name.ifBlank { "-" }
                                    DetailSignatureMiniCard(
                                        roleLabel = "Saksi II",
                                        personName = w2Display,
                                        sourceHint = if ((credit.witness2Name.isBlank() && accountW2Name.isNotBlank()) ||
                                            (credit.witness2SignatureBase64.isBlank() && accountW2Sig.isNotBlank())
                                        ) "Otomatis dari Akun" else null,
                                        bmp = detailW2Bmp,
                                        onClick = detailW2Bmp?.let { bmp -> { zoomedDetailSig = "Saksi II • $w2Display" to bmp } },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                val zoomed = zoomedDetailSig
                if (zoomed != null) {
                    AlertDialog(
                        onDismissRequest = { zoomedDetailSig = null },
                        title = { Text(zoomed.first, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        text = {
                            Image(
                                bitmap = zoomed.second,
                                contentDescription = zoomed.first,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = { zoomedDetailSig = null }) { Text("Tutup") }
                        }
                    )
                }

                if (credit.statusEnum() == CreditStatus.ACTIVE &&
                    LocalAiFeatureAccess.current.isEnabled(com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_WHATSAPP_COLLECT)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAiWhatsAppDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("credit_detail_ai_whatsapp_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Buat Pesan Penagihan WhatsApp AI",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tagih WA (AI)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { showAiRestructureDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("credit_detail_ai_restructure_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Handshake,
                                contentDescription = "Opsi Restrukturisasi Kredit Macet AI",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restruktur AI", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                        modifier = Modifier.testTag("credit_detail_schedule_tab")
                    ) {
                        Text("Jadwal", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                        modifier = Modifier.testTag("credit_detail_receipts_tab")
                    ) {
                        Text("Kwitansi", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                        modifier = Modifier.testTag("credit_detail_agreement_tab")
                    ) {
                        Text("Perjanjian", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                if (selectedTab == 0) {
                    if (schedule.isEmpty()) {
                        Text(
                            "Tidak ada jadwal angsuran.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val visibleItems = if (showAllSchedule) schedule.take(120) else schedule.take(24)
                        visibleItems.forEach { item ->
                            val (badgeBg, badgeFg) = when (item.status) {
                                ScheduleItemStatus.PAID -> LedgerTokens.InflowBg to LedgerTokens.InflowGreen
                                ScheduleItemStatus.NEXT_DUE -> LedgerTokens.DueSoonBg to LedgerTokens.DueSoonAmber
                                ScheduleItemStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = if (isHutang) {
                                                    "Angsuran ke-${item.installmentNumber}"
                                                } else {
                                                    "Cicilan ke-${item.installmentNumber}"
                                                },
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            Surface(color = badgeBg, shape = RoundedCornerShape(6.dp)) {
                                                Text(
                                                    text = item.status.labelId,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = badgeFg,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "JT ${FormatUtils.formatDate(item.dueDateMillis)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = FormatUtils.formatRupiah(item.amount),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                        if (schedule.size > 24 && !showAllSchedule) {
                            TextButton(
                                onClick = { showAllSchedule = true },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Tampilkan semua (${schedule.size.coerceAtMost(120)} dari ${schedule.size})")
                            }
                        }
                    }
                } else if (selectedTab == 1) {
                    if (payments.isEmpty()) {
                        Text(
                            text = if (isHutang) "Belum ada angsuran hutang masuk." else "Belum ada cicilan masuk.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        payments.forEach { p ->
                            val entryLabel = when {
                                isHutang && p.entryTypeEnum() == EntryType.INSTALLMENT -> "Angsuran Hutang"
                                isHutang && p.entryTypeEnum() == EntryType.DOWN_PAYMENT -> "Bayar Awal / Potongan"
                                else -> p.entryTypeEnum().labelId
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenReceipt(p) }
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(entryLabel, style = MaterialTheme.typography.labelMedium)
                                            Text(
                                                text = buildString {
                                                    append(FormatUtils.formatDateTime(p.paidAtMillis))
                                                    if (p.recordedByName.isNotBlank()) {
                                                        append(" • ")
                                                        append(p.recordedByName)
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            FormatUtils.formatRupiah(p.amount),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = LedgerTokens.InflowGreen
                                        )
                                    }
                                    // Batal Bayar — ONLY User & Super User (NOT Kolektor)
                                    if (canCancelInstallment && p.entryTypeEnum() == EntryType.INSTALLMENT) {
                                        OutlinedButton(
                                            onClick = { cancelTargetPayment = p },
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                                .testTag("cancel_installment_btn_${p.id}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (isHutang) "Batal Bayar Angsuran Ini" else "Batal Bayar Cicilan Ini")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    CreditAgreementTabContent(
                        credit = credit,
                        profile = storeProfile,
                        linkedCustomer = linkedCustomer,
                        canEditAgreement = canEditAgreement,
                        onUpdateAgreement = onUpdateAgreement,
                        onSavePdfToBackup = onSavePdfToBackup,
                        onMessage = onMessage
                    )
                }
            }
        },
        confirmButton = {
            if (credit.statusEnum() == CreditStatus.ACTIVE) {
                Button(onClick = onPayClick) {
                    Text(if (isHutang) "Bayar Angsuran" else "Bayar Cicilan")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Tutup")
                }
            }
        },
        dismissButton = {
            if (credit.statusEnum() == CreditStatus.ACTIVE) {
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        }
    )

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (isHutang) "Hapus Catatan Hutang?" else "Hapus Kontrak Kredit?") },
            text = {
                Text(
                    if (isHutang) {
                        "Catatan hutang ${credit.customerName} (${credit.productName}) akan dihapus dari daftar aktif."
                    } else {
                        "Kontrak kredit ${credit.customerName} (${credit.productName}) akan dihapus dari daftar aktif."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    confirmDelete = false
                    onDelete()
                }) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Batal") }
            }
        )
    }

    cancelTargetPayment?.let { targetPayment ->
        AlertDialog(
            onDismissRequest = { cancelTargetPayment = null },
            title = {
                Text(if (isHutang) "Batalkan Pembayaran Angsuran?" else "Batalkan Pembayaran Cicilan?")
            },
            text = {
                Text(
                    "Pembayaran ${FormatUtils.formatRupiah(targetPayment.amount)} (${targetPayment.receiptNumber}) akan dibatalkan, kwitansi dihapus dari arus kas, dan sisa ${if (isHutang) "hutang" else "tagihan"} ${credit.customerName} akan dikembalikan."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        cancelTargetPayment = null
                        onCancelInstallment(targetPayment)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_cancel_installment_button")
                ) {
                    Text("Ya, Batalkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTargetPayment = null }) { Text("Tidak") }
            }
        )
    }

    if (showEditDetailDialog && canEditCreditDetail) {
        EditCreditDetailDialog(
            credit = credit,
            customerMasterKtp = linkedCustomer?.ktpNumber.orEmpty().trim(),
            availableRegions = availableRegions,
            availableCollectors = availableCollectors,
            onDismiss = { showEditDetailDialog = false },
            onSave = { prodName, phone, ktp, total, dp, freq, tenor, instAmt, nextDue, finalDue, regCode, colId ->
                onEditCreditDetail(
                    prodName,
                    phone,
                    ktp,
                    total,
                    dp,
                    freq,
                    tenor,
                    instAmt,
                    nextDue,
                    finalDue,
                    regCode,
                    colId
                ) {
                    showEditDetailDialog = false
                }
            }
        )
    }

    if (showAiWhatsAppDialog) {
        AiWhatsAppReminderDialog(
            credit = credit,
            storeName = storeProfile?.storeName.orEmpty(),
            onDismiss = { showAiWhatsAppDialog = false },
            onMessage = onMessage
        )
    }

    if (showAiRestructureDialog) {
        AiRestructuringAdvisorDialog(
            credit = credit,
            storeName = storeProfile?.storeName.orEmpty(),
            canApplyToContract = canEditCreditDetail,
            onApplyOption = { opt ->
                val newTotalInstallments = (credit.paidInstallments + opt.newRemainingInstallments).coerceAtLeast(1L)
                val paidSoFar = (credit.totalPrice - credit.remainingBalance).coerceAtLeast(0L)
                val newTotalPrice = (credit.totalPrice - opt.discountRupiah).coerceAtLeast(paidSoFar)
                val anchor = if (credit.nextDueDateMillis > 0L) credit.nextDueDateMillis else System.currentTimeMillis()
                val newFinalDue = computeDefaultFinalDueDateMillis(
                    firstDueDateMillis = anchor,
                    frequency = credit.frequencyEnum(),
                    totalInstallments = opt.newRemainingInstallments
                )
                onEditCreditDetail(
                    credit.productName,
                    credit.customerPhone,
                    credit.customerKtpNumber.ifBlank { linkedCustomer?.ktpNumber.orEmpty().trim() },
                    newTotalPrice,
                    credit.downPayment,
                    credit.frequencyEnum(),
                    newTotalInstallments,
                    opt.suggestedInstallmentRupiah,
                    anchor,
                    newFinalDue,
                    credit.regionCode,
                    credit.assignedCollectorId
                ) {
                    showAiRestructureDialog = false
                    onMessage("Opsi restrukturisasi '${opt.optionTitle}' berhasil diterapkan ke kontrak.")
                }
            },
            onDismiss = { showAiRestructureDialog = false },
            onMessage = onMessage
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCreditDetailDialog(
    credit: CreditContract,
    customerMasterKtp: String = "",
    availableRegions: List<RegionItem>,
    availableCollectors: List<StaffAccount>,
    onDismiss: () -> Unit,
    onSave: (
        productName: String,
        customerPhone: String,
        customerKtpNumber: String,
        totalPrice: Long,
        downPayment: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        customInstallmentAmount: Long?,
        nextDueDateMillis: Long,
        finalDueDateMillis: Long,
        regionCode: String,
        assignedCollectorId: String
    ) -> Unit
) {
    val isHutang = credit.isHutang()
    var productName by remember(credit.id) { mutableStateOf(credit.productName) }
    var customerPhone by remember(credit.id) { mutableStateOf(credit.customerPhone) }
    var customerKtp by remember(credit.id, customerMasterKtp) {
        mutableStateOf(credit.customerKtpNumber.trim().ifBlank { customerMasterKtp })
    }
    LaunchedEffect(credit.id, customerMasterKtp) {
        if (customerKtp.isBlank() && customerMasterKtp.isNotBlank()) {
            customerKtp = customerMasterKtp
        }
    }
    var totalPriceText by remember(credit.id) { mutableStateOf(credit.totalPrice.toString()) }
    var downPaymentText by remember(credit.id) { mutableStateOf(credit.downPayment.toString()) }
    var frequency by remember(credit.id) { mutableStateOf(credit.frequencyEnum()) }
    var totalInstallmentsText by remember(credit.id) { mutableStateOf(credit.totalInstallments.toString()) }
    var installmentAmountText by remember(credit.id) { mutableStateOf(credit.installmentAmount.toString()) }
    var nextDueMillis by remember(credit.id) {
        mutableLongStateOf(
            if (credit.nextDueDateMillis > 0L) credit.nextDueDateMillis
            else computeNextDueDateMillis(credit.startDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(), credit.frequencyEnum(), 1)
        )
    }
    var finalDueMillis by remember(credit.id) {
        mutableLongStateOf(credit.effectiveFinalDueDateMillis())
    }
    var selectedRegionCode by remember(credit.id) {
        mutableStateOf(RegionCatalog.normalizeCode(credit.regionCode))
    }
    var selectedCollectorId by remember(credit.id) {
        mutableStateOf(credit.assignedCollectorId)
    }
    var pickingNextDue by remember { mutableStateOf(false) }
    var pickingFinalDue by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedTotal = totalPriceText.toLongOrNull() ?: 0L
    val parsedDp = (downPaymentText.toLongOrNull() ?: 0L).coerceIn(0L, parsedTotal.coerceAtLeast(0L))
    val parsedTenor = (totalInstallmentsText.toLongOrNull() ?: 1L).coerceIn(1L, 3650L)
    val previewPrincipal = (parsedTotal - parsedDp).coerceAtLeast(0L)
    val autoInstallment = if (previewPrincipal <= 0L) {
        1L
    } else {
        kotlin.math.ceil(previewPrincipal.toDouble() / parsedTenor.toDouble()).toLong().coerceAtLeast(1L)
    }
    val previewRemaining = (previewPrincipal - credit.paidInstallmentsAmount).coerceAtLeast(0L)
    val previewStatusLabel = if (previewRemaining <= 0L) "Lunas" else "Berjalan"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (isHutang) "Edit Detail Hutang (Super User)" else "Edit Detail Cicilan (Super User)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = credit.customerName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = productName,
                    onValueChange = {
                        productName = it.take(100)
                        errorMsg = null
                    },
                    label = { Text(if (isHutang) "Keterangan Pinjaman" else "Nama Barang / Kredit") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_credit_product_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it.take(30) },
                        label = { Text("No. HP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customerKtp,
                        onValueChange = { customerKtp = it.filter(Char::isDigit).take(16) },
                        label = { Text("No. KTP (NIK)") },
                        trailingIcon = if (customerMasterKtp.isNotBlank() &&
                            FormatUtils.normalizeKtp(customerKtp) != FormatUtils.normalizeKtp(customerMasterKtp)
                        ) {
                            {
                                IconButton(onClick = { customerKtp = customerMasterKtp.filter(Char::isDigit).take(16) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Ambil NIK dari Data Pelanggan"
                                    )
                                }
                            }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_credit_ktp_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = totalPriceText,
                        onValueChange = {
                            totalPriceText = it.filter(Char::isDigit)
                            errorMsg = null
                        },
                        label = { Text(if (isHutang) "Total Pinjaman (Rp)" else "Harga Kredit (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_credit_total_price_input")
                    )
                    OutlinedTextField(
                        value = downPaymentText,
                        onValueChange = {
                            downPaymentText = it.filter(Char::isDigit)
                            errorMsg = null
                        },
                        label = { Text(if (isHutang) "Bayar Awal (Rp)" else "DP (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Frekuensi Cicilan",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InstallmentFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(freq.labelId) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = totalInstallmentsText,
                        onValueChange = {
                            totalInstallmentsText = it.filter(Char::isDigit).take(4)
                            errorMsg = null
                        },
                        label = { Text("Tenor (${frequency.unitLabel})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = installmentAmountText,
                        onValueChange = {
                            installmentAmountText = it.filter(Char::isDigit)
                            errorMsg = null
                        },
                        label = { Text("Per Cicilan (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                }

                TextButton(
                    onClick = {
                        installmentAmountText = autoInstallment.toString()
                        finalDueMillis = computeDefaultFinalDueDateMillis(
                            firstDueDateMillis = nextDueMillis,
                            frequency = frequency,
                            totalInstallments = (parsedTenor - credit.paidInstallments).coerceAtLeast(1L)
                        )
                    }
                ) {
                    Text("Hitung Otomatis Nominal (${FormatUtils.formatRupiah(autoInstallment)}) & Jatuh Tempo Akhir")
                }

                // Date pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickingNextDue = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text("JT Berikutnya", style = MaterialTheme.typography.labelSmall)
                            Text(
                                FormatUtils.formatDate(nextDueMillis),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { pickingFinalDue = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text("JT Akhir", style = MaterialTheme.typography.labelSmall)
                            Text(
                                FormatUtils.formatDate(finalDueMillis),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Region selection via dropdown
                RegionDropdownSelector(
                    selectedRegionCode = selectedRegionCode,
                    permittedRegions = availableRegions,
                    allRegions = availableRegions,
                    allowUnassigned = true,
                    isSuperUser = true,
                    label = if (isHutang) "Wilayah Hutang Piutang" else "Wilayah Kredit",
                    onSelectRegion = { selectedRegionCode = it },
                    testTag = "edit_credit_region_dropdown"
                )

                // Collector selection
                if (availableCollectors.isNotEmpty()) {
                    Text(
                        text = "Kolektor Penagih",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedCollectorId.isBlank(),
                            onClick = { selectedCollectorId = "" },
                            label = { Text("Semua / Bebas") }
                        )
                        availableCollectors.forEach { col ->
                            FilterChip(
                                selected = selectedCollectorId == col.id,
                                onClick = { selectedCollectorId = col.id },
                                label = { Text(col.displayName.ifBlank { col.username }) }
                            )
                        }
                    }
                }

                // Live Preview Summary
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Ringkasan Setelah Edit",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Pokok Pembiayaan: ${FormatUtils.formatRupiah(previewPrincipal)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                        Text(
                            text = "Sudah Dibayar (${credit.paidInstallments}x): ${FormatUtils.formatRupiah(credit.paidInstallmentsAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                        Text(
                            text = "Sisa Tagihan Baru: ${FormatUtils.formatRupiah(previewRemaining)} ($previewStatusLabel)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (previewRemaining == 0L) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = productName.trim()
                    val total = totalPriceText.toLongOrNull() ?: 0L
                    val dp = downPaymentText.toLongOrNull() ?: 0L
                    val tenor = totalInstallmentsText.toLongOrNull() ?: 0L
                    val inst = installmentAmountText.toLongOrNull()
                    when {
                        cleanName.isEmpty() -> errorMsg = "Nama barang / keterangan tidak boleh kosong."
                        total <= 0L -> errorMsg = "Harga / total pinjaman harus lebih dari Rp 0."
                        dp < 0L || dp > total -> errorMsg = "DP / bayar awal tidak boleh melebihi total."
                        tenor < 1L || tenor > 3650L -> errorMsg = "Tenor harus antara 1 sampai 3650."
                        inst != null && inst <= 0L -> errorMsg = "Nominal per cicilan harus lebih dari Rp 0."
                        else -> onSave(
                            cleanName,
                            customerPhone.trim(),
                            customerKtp.trim(),
                            total,
                            dp,
                            frequency,
                            tenor,
                            inst,
                            nextDueMillis,
                            finalDueMillis,
                            selectedRegionCode,
                            selectedCollectorId
                        )
                    }
                },
                modifier = Modifier.testTag("save_edit_credit_detail_button")
            ) {
                Text("Simpan Perubahan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )

    if (pickingNextDue) {
        val dpState = rememberDatePickerState(initialSelectedDateMillis = nextDueMillis)
        DatePickerDialog(
            onDismissRequest = { pickingNextDue = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dpState.selectedDateMillis?.let { nextDueMillis = it }
                        pickingNextDue = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { pickingNextDue = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = dpState)
        }
    }

    if (pickingFinalDue) {
        val dpState = rememberDatePickerState(
            initialSelectedDateMillis = finalDueMillis.takeIf { it > 0L } ?: nextDueMillis
        )
        DatePickerDialog(
            onDismissRequest = { pickingFinalDue = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dpState.selectedDateMillis?.let { finalDueMillis = it }
                        pickingFinalDue = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { pickingFinalDue = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = dpState)
        }
    }
}

@Composable
private fun DetailSignatureMiniCard(
    roleLabel: String,
    personName: String,
    sourceHint: String?,
    bmp: androidx.compose.ui.graphics.ImageBitmap?,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = roleLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = "$roleLabel $personName",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White)
                )
            } else {
                Text(
                    text = "Belum TTD",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 14.dp)
                )
            }
            Text(
                text = personName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!sourceHint.isNullOrBlank()) {
                Text(
                    text = sourceHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = LedgerTokens.InflowGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

