package com.bukukredit.bukukredit.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.OnlineStoreDirectoryEntry
import com.bukukredit.bukukredit.data.model.ProfileChangeRequestStatus
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.service.CreditAgreementPdfGenerator
import com.bukukredit.bukukredit.ui.CustomerPortalUiState
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import com.bukukredit.bukukredit.util.InputSanitizer
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CustomerPortalBillsTab(
    state: CustomerPortalUiState,
    onMessage: (String) -> Unit
) {
    var filterIndex by remember { mutableIntStateOf(0) } // 0=Semua, 1=Pinjaman/Hutang, 2=Kredit, 3=Aktif, 4=Lunas, 5=Riwayat Bayar
    var agreementDialogContract by remember { mutableStateOf<CreditContract?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val hutangContractsCount = remember(state.contracts) {
        state.contracts.count { it.isHutang() }
    }
    val kreditContractsCount = remember(state.contracts) {
        state.contracts.count { !it.isHutang() }
    }
    val filteredContracts = remember(state.contracts, filterIndex) {
        when (filterIndex) {
            1 -> state.contracts.filter { it.isHutang() }
            2 -> state.contracts.filter { !it.isHutang() }
            3 -> state.contracts.filter { it.statusEnum() == CreditStatus.ACTIVE }
            4 -> state.contracts.filter { it.statusEnum() == CreditStatus.PAID_OFF }
            else -> state.contracts
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Ringkasan Tagihan & Perjanjian",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total Sisa Tagihan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FormatUtils.formatRupiah(state.limitSummary.totalRemainingBillsRupiah),
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total Sudah Dibayar",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = FormatUtils.formatRupiah(state.limitSummary.totalPaidRupiah),
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = LedgerTokens.InflowGreen
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    "Semua (${state.contracts.size})",
                    "Hutang/Pinjaman ($hutangContractsCount)",
                    "Kredit ($kreditContractsCount)",
                    "Aktif (${state.limitSummary.activeContractsCount})",
                    "Lunas (${state.limitSummary.paidOffContractsCount})",
                    "Riwayat Bayar (${state.payments.size})"
                )
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = filterIndex == idx,
                        onClick = { filterIndex = idx },
                        label = { Text(label) },
                        modifier = Modifier.testTag("portal_bills_filter_$idx")
                    )
                }
            }
        }

        if (filterIndex == 5) {
            if (state.payments.isEmpty()) {
                item {
                    EmptyPortalInfoCard(
                        title = "Belum Ada Riwayat Pembayaran",
                        subtitle = "Setiap pembayaran DP atau cicilan yang dicatat toko akan tampil otomatis di sini lengkap dengan nomor kwitansi."
                    )
                }
            } else {
                items(state.payments, key = { it.id }) { payment ->
                    PortalPaymentReceiptCard(payment = payment)
                }
            }
        } else {
            if (filteredContracts.isEmpty()) {
                item {
                    EmptyPortalInfoCard(
                        title = "Belum Ada Kontrak Kredit / Hutang",
                        subtitle = "Setelah pengajuan online Anda disetujui atau toko menautkan email Google Anda ke data pelanggan, tagihan & surat perjanjian akan muncul di sini."
                    )
                }
            } else {
                items(filteredContracts, key = { it.id }) { contract ->
                    PortalContractCard(
                        contract = contract,
                        onOpenAgreement = { agreementDialogContract = contract }
                    )
                }
            }
        }
    }

    val targetContract = agreementDialogContract
    if (targetContract != null) {
        val storeProfile = remember(state.connectedStore, state.account) {
            UserProfile(
                storeName = state.connectedStore?.storeName?.ifBlank { state.account?.storeName.orEmpty() }.orEmpty().ifBlank { "Toko" },
                storePhone = state.connectedStore?.storePhone.orEmpty(),
                storeAddress = state.connectedStore?.storeAddress.orEmpty(),
                storeLogoBase64 = state.connectedStore?.storeLogoBase64.orEmpty()
            )
        }
        val resolvedAgreementText = remember(targetContract, storeProfile) {
            targetContract.agreementText.ifBlank {
                CreditAgreementHelper.renderFallbackFromContract(targetContract, storeProfile)
            }
        }
        PortalAgreementViewerDialog(
            contract = targetContract,
            agreementText = resolvedAgreementText,
            onSharePdf = {
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            val bytes = CreditAgreementPdfGenerator.generatePdfBytes(
                                targetContract,
                                storeProfile,
                                resolvedAgreementText
                            )
                            val fileName = CreditAgreementPdfGenerator.buildSuggestedFileName(targetContract)
                            CreditAgreementPdfGenerator.sharePdf(context, fileName, bytes).getOrThrow()
                        }
                    }
                    result.onFailure { err ->
                        onMessage(err.localizedMessage ?: "Gagal membagikan PDF perjanjian")
                    }
                }
            },
            onDismiss = { agreementDialogContract = null }
        )
    }
}

@Composable
private fun PortalContractCard(
    contract: CreditContract,
    onOpenAgreement: () -> Unit
) {
    val urgency = contract.dueUrgency()
    val urgencyColor = when (urgency) {
        DueUrgency.OVERDUE -> LedgerTokens.OutflowRed
        DueUrgency.DUE_TODAY, DueUrgency.DUE_SOON -> LedgerTokens.DueSoonAmber
        DueUrgency.PAID_OFF -> LedgerTokens.InflowGreen
        DueUrgency.UPCOMING -> MaterialTheme.colorScheme.primary
    }
    val typeLabel = if (contract.isHutang()) "HUTANG / PINJAMAN" else "KREDIT BARANG"

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("portal_contract_card_${contract.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = urgencyColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = urgency.labelId,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = urgencyColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = contract.productName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Sisa Tagihan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.formatRupiah(contract.remainingBalance),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (contract.remainingBalance > 0L) MaterialTheme.colorScheme.primary else LedgerTokens.InflowGreen
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Angsuran / ${contract.frequencyEnum().unitLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.formatRupiah(contract.installmentAmount),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            LinearProgressIndicator(
                progress = { contract.progressFraction() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Terbayar: ${contract.paidInstallments}/${contract.totalInstallments}x (${contract.frequencyEnum().labelId})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (contract.statusEnum() == CreditStatus.ACTIVE && contract.nextDueDateMillis > 0L) {
                    Text(
                        text = "JT: ${FormatUtils.formatDate(contract.nextDueDateMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = urgencyColor
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenAgreement,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("portal_open_agreement_${contract.id}")
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Lihat Surat Perjanjian & Tanda Tangan")
            }
        }
    }
}

@Composable
private fun PortalPaymentReceiptCard(payment: CashflowEntry) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = LedgerTokens.InflowGreen.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = LedgerTokens.InflowGreen
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${payment.productName} • ${payment.receiptNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${FormatUtils.formatDateTime(payment.paidAtMillis)} • ${payment.paymentMethod}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Cicilan ke-${payment.installmentNumber}/${payment.totalInstallments} • Sisa: ${FormatUtils.formatRupiah(payment.remainingAfterPayment)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = FormatUtils.formatRupiah(payment.amount),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = LedgerTokens.InflowGreen
            )
        }
    }
}

@Composable
private fun PortalAgreementViewerDialog(
    contract: CreditContract,
    agreementText: String,
    onSharePdf: () -> Unit,
    onDismiss: () -> Unit
) {
    val firstPartySig = rememberDecodedImageBitmap(contract.firstPartySignatureBase64)
    val customerSig = rememberDecodedImageBitmap(contract.customerSignatureBase64)
    val witness1Sig = rememberDecodedImageBitmap(contract.witness1SignatureBase64)
    val witness2Sig = rememberDecodedImageBitmap(contract.witness2SignatureBase64)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (contract.isHutang()) "Perjanjian Hutang Piutang" else "Surat Perjanjian Kredit",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = agreementText,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Text(
                    text = "Tanda Tangan Para Pihak & Saksi",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PortalSignatureBox("Pihak I (Toko)", firstPartySig, Modifier.weight(1f))
                    PortalSignatureBox("Pihak II (Pelanggan)", customerSig, Modifier.weight(1f))
                }
                if (contract.witness1Name.isNotBlank() || witness1Sig != null || contract.witness2Name.isNotBlank() || witness2Sig != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PortalSignatureBox(
                            "Saksi 1${contract.witness1Name.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()}",
                            witness1Sig,
                            Modifier.weight(1f)
                        )
                        PortalSignatureBox(
                            "Saksi 2${contract.witness2Name.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()}",
                            witness2Sig,
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onSharePdf) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Bagikan PDF")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun PortalSignatureBox(
    label: String,
    bitmap: androidx.compose.ui.graphics.ImageBitmap?,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Belum TTD", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CustomerPortalProfileTab(
    state: CustomerPortalUiState,
    onUpdateProfile: (
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        regionCode: String,
        notes: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        signatureBase64: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onCancelProfileChangeRequest: (String) -> Unit,
    onDeleteProfileChangeRequest: (String) -> Unit = {},
    onSwitchStore: (OnlineStoreDirectoryEntry) -> Unit,
    onSwitchToSuperUserLogin: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onMessage: (String) -> Unit,
    previewCustomerOptions: List<PortalCustomerPreviewOption> = emptyList(),
    selectedPreviewCustomerKey: String? = null,
    onSelectPreviewCustomer: (PortalCustomerPreviewOption) -> Unit = {}
) {
    val account = state.account ?: return
    val context = LocalContext.current

    var name by remember(account.uid, account.linkedCustomerId, account.name) { mutableStateOf(account.name) }
    var ktpNumber by remember(account.uid, account.linkedCustomerId, account.ktpNumber) { mutableStateOf(account.ktpNumber) }
    var phone by remember(account.uid, account.linkedCustomerId, account.phone) { mutableStateOf(account.phone) }
    var address by remember(account.uid, account.linkedCustomerId, account.address) { mutableStateOf(account.address) }
    var regionCode by remember(account.uid, account.linkedCustomerId, account.regionCode) { mutableStateOf(RegionCatalog.normalizeCode(account.regionCode)) }
    var regionError by remember(account.uid, account.linkedCustomerId) { mutableStateOf(false) }
    var notes by remember(account.uid, account.linkedCustomerId, account.notes) { mutableStateOf(account.notes) }
    var facePhotoBase64 by remember(account.uid, account.linkedCustomerId, account.facePhotoBase64) { mutableStateOf(account.facePhotoBase64) }
    var ktpPhotoBase64 by remember(account.uid, account.linkedCustomerId, account.ktpPhotoBase64) { mutableStateOf(account.ktpPhotoBase64) }
    var signatureBase64 by remember(account.uid, account.linkedCustomerId, account.signatureBase64) { mutableStateOf(account.signatureBase64) }
    var showSwitchStoreDialog by remember { mutableStateOf(false) }
    var previewDropdownExpanded by remember { mutableStateOf(false) }
    var deleteProfileChangeTarget by remember { mutableStateOf<com.bukukredit.bukukredit.data.model.CustomerProfileChangeRequest?>(null) }

    val effectiveRegions = remember(state.storeRegions) {
        state.storeRegions.ifEmpty { RegionCatalog.defaultRegions }
    }
    val pendingChangeRequest = remember(state.profileChangeRequests) {
        state.profileChangeRequests.firstOrNull { it.statusEnum() == ProfileChangeRequestStatus.PENDING }
    }
    val hasPendingChange = pendingChangeRequest != null
    val kycSteps = account.kycCompletedSteps()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Account & KYC Status Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CustomerAvatarThumb(name = account.name, facePhotoBase64 = account.facePhotoBase64)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = account.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (kycSteps >= 5) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Verifikasi Profil: $kycSteps/5 • Status: ${account.portalStatusEnum().labelId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (account.regionCode.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                RegionBadgeChip(
                                    regionCode = account.regionCode,
                                    regions = effectiveRegions,
                                    compact = true
                                )
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (kycSteps / 5f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    if (previewCustomerOptions.isNotEmpty()) {
                        val selectedOption = remember(previewCustomerOptions, selectedPreviewCustomerKey, account.email, account.linkedCustomerId) {
                            previewCustomerOptions.firstOrNull { it.key == selectedPreviewCustomerKey }
                                ?: previewCustomerOptions.firstOrNull {
                                    account.email.isNotBlank() && it.email.equals(account.email, ignoreCase = true)
                                }
                                ?: previewCustomerOptions.firstOrNull {
                                    account.linkedCustomerId.isNotBlank() && it.customer?.id == account.linkedCustomerId
                                }
                                ?: previewCustomerOptions.firstOrNull()
                        }
                        val fallbackLabel = remember(account.name, account.email) {
                            if (account.email.isNotBlank()) {
                                "${account.name.ifBlank { account.email }} (${account.email})"
                            } else {
                                account.name.ifBlank { "Pelanggan" }
                            }
                        }
                        val currentLabel = selectedOption?.dropdownLabel() ?: fallbackLabel

                        Spacer(modifier = Modifier.height(2.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Pratinjau Akun Pelanggan di Toko",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { previewDropdownExpanded = true }
                                        .testTag("portal_preview_customer_dropdown")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = currentLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = if (previewDropdownExpanded) {
                                                Icons.Rounded.KeyboardArrowUp
                                            } else {
                                                Icons.Rounded.KeyboardArrowDown
                                            },
                                            contentDescription = "Pilih akun pelanggan di toko",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = previewDropdownExpanded,
                                    onDismissRequest = { previewDropdownExpanded = false },
                                    modifier = Modifier.fillMaxWidth(0.86f)
                                ) {
                                    previewCustomerOptions.forEach { option ->
                                        val isSelected = selectedOption?.key == option.key
                                        DropdownMenuItem(
                                            text = {
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = option.dropdownLabel(),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (option.subtitle.isNotBlank()) {
                                                        Text(
                                                            text = option.subtitle,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Person,
                                                    contentDescription = null,
                                                    tint = if (isSelected || option.isOnlineRegistered) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            trailingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = "Terpilih",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                            onClick = {
                                                previewDropdownExpanded = false
                                                onSelectPreviewCustomer(option)
                                            },
                                            modifier = Modifier.testTag("portal_preview_option_${option.key}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Connected Store Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.connectedStore?.storeName ?: account.storeName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            val liveStoreCode = state.connectedStore?.storeCode?.takeIf { it.isNotBlank() }
                                ?: account.storeCode
                            Text(
                                text = "Kode Toko: ${liveStoreCode.ifBlank { "-" }} • Limit: ${FormatUtils.formatRupiah(state.limitSummary.totalLimitRupiah)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    val storePhone = state.connectedStore?.storePhone.orEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (storePhone.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val digits = storePhone.filter(Char::isDigit).let {
                                        if (it.startsWith("0")) "62" + it.drop(1) else it
                                    }
                                    val url = "https://wa.me/$digits?text=" + Uri.encode("Halo ${account.storeName}, saya ${account.name} (${account.email}) ingin menanyakan info limit/pengajuan online.")
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }.onFailure {
                                        onMessage("WhatsApp tidak ditemukan di perangkat ini.")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Chat Toko")
                            }
                        }
                        OutlinedButton(
                            onClick = { showSwitchStoreDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("portal_switch_store_button")
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ganti Toko")
                        }
                    }
                }
            }
        }

        // Approval-Gated Editable Profile & KYC Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Biodata & Berkas Verifikasi Wajib (KYC)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        color = if (hasPendingChange) LedgerTokens.DueSoonAmber.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (hasPendingChange) LedgerTokens.DueSoonAmber.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (hasPendingChange) Icons.Rounded.History else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (hasPendingChange) LedgerTokens.DueSoonAmber else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (hasPendingChange) {
                                    "Pengajuan perubahan biodata sedang menunggu persetujuan toko (${pendingChangeRequest?.changeSummary.orEmpty()}). Edit perubahan data tidak diizinkan sampai diproses atau dibatalkan."
                                } else {
                                    "Semua biodata wajib diisi lengkap. Perubahan biodata akan masuk ke riwayat portal toko untuk disetujui atau tidak disetujui sebelum memperbarui data pelanggan."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Lengkap (sesuai KTP) *") },
                        enabled = !hasPendingChange,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ktpNumber,
                        onValueChange = { ktpNumber = it.filter(Char::isDigit).take(16) },
                        label = { Text("Nomor KTP / NIK (16 Digit) *") },
                        supportingText = { Text("${ktpNumber.length}/16 digit wajib lengkap") },
                        enabled = !hasPendingChange,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("No. HP / WhatsApp Aktif *") },
                        enabled = !hasPendingChange,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Alamat Domisili Lengkap *") },
                        enabled = !hasPendingChange,
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    RegionDropdownSelector(
                        selectedRegionCode = regionCode,
                        permittedRegions = effectiveRegions,
                        allRegions = effectiveRegions,
                        onSelectRegion = { selectedCode ->
                            if (!hasPendingChange) {
                                regionCode = selectedCode
                                regionError = false
                            }
                        },
                        enabled = !hasPendingChange,
                        allowUnassigned = false,
                        label = "Wilayah *",
                        placeholderText = "Pilih wilayah domisili Anda...",
                        helperText = if (regionError) {
                            "Wilayah wajib dipilih sebelum mengajukan perubahan biodata"
                        } else {
                            "Wajib dipilih — sinkron ke data Pelanggan Kredit & Debitur Hutang Piutang setelah disetujui"
                        },
                        requireExplicitSelection = true,
                        isError = regionError,
                        testTag = "portal_profile_region_dropdown"
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(180) },
                        label = { Text("Pekerjaan / Keterangan *") },
                        enabled = !hasPendingChange,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider()

                    val kycFilled = listOf(facePhotoBase64, ktpPhotoBase64, signatureBase64).count { it.isNotBlank() }
                    Text(
                        text = "Berkas Verifikasi Wajib (KYC) * ($kycFilled/3)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )

                    if (!hasPendingChange) {
                        CustomerKycFormSection(
                            facePhotoBase64 = facePhotoBase64,
                            ktpPhotoBase64 = ktpPhotoBase64,
                            signatureBase64 = signatureBase64,
                            onFaceChanged = { facePhotoBase64 = it },
                            onKtpChanged = { ktpPhotoBase64 = it },
                            onSignatureChanged = { signatureBase64 = it }
                        )
                    } else {
                        Text(
                            text = "Pengubahan foto wajah, KTP, dan tanda tangan dikunci sementara selama pengajuan sedang menunggu verifikasi toko.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (hasPendingChange && pendingChangeRequest != null) {
                        OutlinedButton(
                            onClick = { onCancelProfileChangeRequest(pendingChangeRequest.id) },
                            enabled = !state.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("portal_cancel_pending_profile_change_button")
                        ) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Batalkan Pengajuan Perubahan Menunggu")
                        }
                    } else {
                        Button(
                            onClick = {
                                val cleanName = InputSanitizer.sanitizeText(name, maxLength = 80)
                                val cleanKtp = FormatUtils.normalizeKtp(InputSanitizer.sanitizeNik(ktpNumber))
                                val cleanPhone = InputSanitizer.sanitizePhone(phone)
                                val cleanAddr = InputSanitizer.sanitizeText(address, maxLength = 200, allowNewlines = true)
                                val cleanRegion = RegionCatalog.normalizeCode(regionCode)
                                val cleanNotes = InputSanitizer.sanitizeText(notes, maxLength = 180)
                                when {
                                    cleanName.length < 2 -> onMessage("Nama lengkap wajib diisi (minimal 2 karakter).")
                                    cleanKtp.length != 16 -> onMessage("Nomor KTP / NIK wajib diisi lengkap 16 digit.")
                                    cleanPhone.filter(Char::isDigit).length < 8 -> onMessage("No. HP / WhatsApp wajib diisi (minimal 8 digit).")
                                    cleanAddr.length < 4 -> onMessage("Alamat domisili lengkap wajib diisi.")
                                    cleanRegion.isBlank() -> {
                                        regionError = true
                                        onMessage("Wilayah wajib dipilih terlebih dahulu.")
                                    }
                                    cleanNotes.length < 2 -> onMessage("Pekerjaan / keterangan wajib diisi.")
                                    facePhotoBase64.isBlank() -> onMessage("Foto wajah (selfie) wajib dilengkapi.")
                                    ktpPhotoBase64.isBlank() -> onMessage("Foto KTP wajib dilengkapi.")
                                    signatureBase64.isBlank() -> onMessage("Tanda tangan digital wajib dilengkapi.")
                                    else -> {
                                        regionError = false
                                        onUpdateProfile(
                                            cleanName,
                                            cleanKtp,
                                            cleanPhone,
                                            cleanAddr,
                                            cleanRegion,
                                            cleanNotes,
                                            facePhotoBase64,
                                            ktpPhotoBase64,
                                            signatureBase64
                                        ) { _, _ -> }
                                    }
                                }
                            },
                            enabled = !state.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("portal_save_profile_button")
                        ) {
                            if (state.isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Mengirim Pengajuan...")
                            } else {
                                Icon(Icons.Rounded.Send, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ajukan Perubahan Biodata")
                            }
                        }
                    }
                }
            }
        }

        // Customer Biodata Change Request History
        if (state.profileChangeRequests.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large,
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
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Riwayat Perubahan Biodata (${state.profileChangeRequests.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        state.profileChangeRequests.take(10).forEach { req ->
                            val st = req.statusEnum()
                            val stColor = when (st) {
                                ProfileChangeRequestStatus.PENDING -> LedgerTokens.DueSoonAmber
                                ProfileChangeRequestStatus.APPROVED -> LedgerTokens.InflowGreen
                                ProfileChangeRequestStatus.REJECTED -> LedgerTokens.OutflowRed
                                ProfileChangeRequestStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val submittedMillis = req.createdAt?.toDate()?.time ?: 0L
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (submittedMillis > 0L) FormatUtils.formatDate(submittedMillis) else "Baru diajukan",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Surface(
                                            color = stColor.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = st.labelId,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = stColor,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Perubahan: ${req.changeSummary.ifBlank { "Biodata" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val oldRegLabel = if (req.oldRegionCode.isBlank()) "-" else RegionCatalog.labelForCode(effectiveRegions, req.oldRegionCode)
                                    val newRegLabel = RegionCatalog.labelForCode(effectiveRegions, req.newRegionCode)
                                    if (req.oldName != req.newName) ProfileDiffLine("Nama", req.oldName, req.newName)
                                    if (req.oldKtpNumber != req.newKtpNumber) ProfileDiffLine("NIK", req.oldKtpNumber, req.newKtpNumber)
                                    if (req.oldPhone != req.newPhone) ProfileDiffLine("No. HP", req.oldPhone, req.newPhone)
                                    if (req.oldAddress != req.newAddress) ProfileDiffLine("Alamat", req.oldAddress, req.newAddress)
                                    if (!req.oldRegionCode.equals(req.newRegionCode, ignoreCase = true)) {
                                        ProfileDiffLine("Wilayah", oldRegLabel, newRegLabel, forceChanged = true)
                                    }
                                    if (req.oldNotes != req.newNotes) ProfileDiffLine("Pekerjaan", req.oldNotes, req.newNotes)
                                    if (req.reviewNote.isNotBlank()) {
                                        Text(
                                            text = "Catatan Toko: ${req.reviewNote}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = stColor
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = { deleteProfileChangeTarget = req },
                                            enabled = !state.isBusy,
                                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            modifier = Modifier.testTag("portal_profile_change_delete_${req.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Hapus riwayat perubahan biodata",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Hapus Riwayat")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Account Actions Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Pengaturan Akun",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = onSwitchToSuperUserLogin,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Masuk / Daftar sebagai Pemilik Toko (Super User)")
                    }
                    OutlinedButton(
                        onClick = onSignOutGoogle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("portal_sign_out_google_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Keluar Akun Google")
                    }
                }
            }
        }
    }

    val pendingDeleteReq = deleteProfileChangeTarget
    if (pendingDeleteReq != null) {
        AlertDialog(
            onDismissRequest = { deleteProfileChangeTarget = null },
            title = { Text("Hapus Riwayat Perubahan Biodata?") },
            text = {
                Text("Hapus riwayat perubahan biodata (${pendingDeleteReq.changeSummary.ifBlank { "Biodata" }}) secara permanen?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val reqId = pendingDeleteReq.id
                        deleteProfileChangeTarget = null
                        onDeleteProfileChangeRequest(reqId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deleteProfileChangeTarget = null }) { Text("Batal") }
            }
        )
    }

    if (showSwitchStoreDialog) {
        AlertDialog(
            onDismissRequest = { showSwitchStoreDialog = false },
            title = { Text("Pilih Toko Online") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.publishedStores.isEmpty()) {
                        Text("Belum ada toko lain yang membuka mode pengajuan online.")
                    } else {
                        state.publishedStores.forEach { store ->
                            StoreDirectoryOptionCard(
                                store = store,
                                selected = store.workspaceId == account.workspaceId,
                                onClick = {
                                    if (store.workspaceId != account.workspaceId) {
                                        onSwitchStore(store)
                                    }
                                    showSwitchStoreDialog = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSwitchStoreDialog = false }) { Text("Tutup") }
            }
        )
    }
}

@Composable
fun EmptyPortalInfoCard(title: String, subtitle: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
