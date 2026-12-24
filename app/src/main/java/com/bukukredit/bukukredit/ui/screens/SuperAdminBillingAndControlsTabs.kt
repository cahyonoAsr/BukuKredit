package com.bukukredit.bukukredit.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.bukukredit.bukukredit.service.ReminderNotificationHelper
import com.bukukredit.bukukredit.service.SuperUserBackgroundNotificationEngine
import com.bukukredit.bukukredit.service.SuperUserNotificationStateStore
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.AppUpdateRelease
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.SuperUserBillingConfig
import com.bukukredit.bukukredit.data.model.SuperUserChatMessage
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest
import com.bukukredit.bukukredit.data.model.SuperUserRenewalRequest
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior
import com.bukukredit.bukukredit.util.MasterSecurityPreferences
import java.util.Calendar

@Composable
fun SuperAdminBillingAndRequestsTab(
    billingConfig: SuperUserBillingConfig?,
    pendingRequests: List<SuperUserRegistrationRequest>,
    allRequests: List<SuperUserRegistrationRequest>,
    pendingRenewals: List<SuperUserRenewalRequest>,
    allRenewals: List<SuperUserRenewalRequest>,
    isMutating: Boolean,
    onSaveBillingConfig: (
        bankName: String,
        accountNumber: String,
        accountHolderName: String,
        otherPaymentMethods: String,
        priceNote: String,
        dailyPriceRupiah: Long,
        whatsappContact: String,
        qrisPhotoBase64: String,
        onDone: () -> Unit
    ) -> Unit,
    onApproveRequest: (SuperUserRegistrationRequest, SuperUserApprovalConfig) -> Unit,
    onRejectRequest: (SuperUserRegistrationRequest, String) -> Unit,
    onDeleteRequest: (SuperUserRegistrationRequest) -> Unit,
    onClearProcessedRequests: () -> Unit = {},
    onApproveRenewal: (SuperUserRenewalRequest, Int?) -> Unit,
    onRejectRenewal: (SuperUserRenewalRequest) -> Unit,
    onDeleteRenewal: (SuperUserRenewalRequest) -> Unit,
    onClearProcessedRenewals: () -> Unit
) {
    val context = LocalContext.current
    var showEditBillingDialog by remember { mutableStateOf(false) }
    var reqHistoryFilter by remember { mutableStateOf<SuperUserRequestStatus?>(null) }
    var showClearRenewalsConfirm by remember { mutableStateOf(false) }
    var showClearRequestsConfirm by remember { mutableStateOf(false) }
    var approveConfigTarget by remember { mutableStateOf<SuperUserRegistrationRequest?>(null) }
    var rejectRequestTarget by remember { mutableStateOf<SuperUserRegistrationRequest?>(null) }

    val approvedRenewals = remember(allRenewals) {
        allRenewals.filter { it.statusEnum() == SuperUserRequestStatus.APPROVED }
    }
    val totalRevenue = remember(approvedRenewals) {
        approvedRenewals.sumOf { it.amountPaid }
    }
    val monthRevenue = remember(approvedRenewals) {
        val cal = Calendar.getInstance()
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH)
        approvedRenewals.filter { req ->
            val ts = req.reviewedAtMillis.takeIf { it > 0L } ?: (req.createdAt?.toDate()?.time ?: 0L)
            if (ts <= 0L) false else {
                val c = Calendar.getInstance().apply { timeInMillis = ts }
                c.get(Calendar.YEAR) == y && c.get(Calendar.MONTH) == m
            }
        }.sumOf { it.amountPaid }
    }
    val processedRenewalsCount = remember(allRenewals) {
        allRenewals.count { it.statusEnum() != SuperUserRequestStatus.PENDING }
    }
    val processedRequestsCount = remember(allRequests) {
        allRequests.count { it.statusEnum() != SuperUserRequestStatus.PENDING }
    }
    val filteredRequestHistory = remember(allRequests, reqHistoryFilter) {
        allRequests.filter { reqHistoryFilter == null || it.statusEnum() == reqHistoryFilter }
    }
    val listState = rememberLazyListState()
    BindScrollPerformanceGate(listState)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("super_admin_billing_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        flingBehavior = rememberSmoothVerticalFlingBehavior()
    ) {
        // Revenue Summary Banner
        item(key = "billing_revenue") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Ringkasan Pendapatan Sewa Super User",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Total Disetujui", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    FormatUtils.formatRupiah(totalRevenue),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LedgerTokens.InflowGreen
                                )
                                Text("${approvedRenewals.size} transaksi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Bulan Ini", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    FormatUtils.formatRupiah(monthRevenue),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text("${pendingRenewals.size} menunggu cek", style = MaterialTheme.typography.labelSmall, color = LedgerTokens.DueSoonAmber)
                            }
                        }
                    }
                }
            }
        }

        // Billing Settings Card
        item(key = "billing_config") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Tarif Harian & Rekening Sewa", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(
                            onClick = { showEditBillingDialog = true },
                            modifier = Modifier.testTag("super_admin_edit_billing_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Atur")
                        }
                    }
                    val daily = billingConfig?.dailyPriceRupiah ?: 0L
                    Text(
                        text = if (daily > 0L) {
                            "Tarif Sewa Aktif: ${FormatUtils.formatRupiah(daily)} / hari (30 hari = ${FormatUtils.formatRupiah(daily * 30L)})"
                        } else {
                            "Tarif harian belum diatur — ketuk Atur untuk menetapkan harga per hari."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (daily > 0L) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber
                    )
                    if (billingConfig != null) {
                        if (billingConfig.bankName.isNotBlank() || billingConfig.accountNumber.isNotBlank()) {
                            Text(
                                text = "${billingConfig.bankName} • ${billingConfig.accountNumber} a.n ${billingConfig.accountHolderName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (billingConfig.otherPaymentMethods.isNotBlank()) {
                            Text(
                                text = "E-Wallet / Lainnya: ${billingConfig.otherPaymentMethods}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (billingConfig.whatsappContact.isNotBlank()) {
                            Text(
                                text = "WA Konfirmasi: ${billingConfig.whatsappContact}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Pending Registration Requests (with quick approve, full license config dialog, and rejection dialog)
        if (pendingRequests.isNotEmpty()) {
            item(key = "pending_reg_header") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.HowToReg, contentDescription = null, tint = LedgerTokens.DueSoonAmber)
                    Text(
                        text = "Pendaftaran Super User Menunggu (${pendingRequests.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            items(items = pendingRequests, key = { "pending_req_${it.id}" }) { req ->
                var customDaysText by remember(req.id) { mutableStateOf(req.requestedDays.toString()) }
                val createdLabel = remember(req.createdAt) {
                    req.createdAt?.toDate()?.time?.takeIf { it > 0L }?.let { FormatUtils.formatDateTime(it) }.orEmpty()
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)),
                    border = BorderStroke(1.dp, LedgerTokens.DueSoonAmber.copy(alpha = 0.5f)),
                    shape = MaterialTheme.shapes.large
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(req.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (createdLabel.isNotBlank()) {
                                    Text(
                                        text = "Masuk: $createdLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (req.whatsappNumber.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        val clean = req.whatsappNumber.filter { it.isDigit() }
                                        val wa = if (clean.startsWith("0")) "62${clean.drop(1)}" else clean
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$wa")))
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Phone, contentDescription = "Hubungi WhatsApp", tint = LedgerTokens.InflowGreen)
                                }
                            }
                        }
                        Text(
                            text = "Pengajuan: ${req.requestedDays} hari • WA: ${req.whatsappNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customDaysText,
                                onValueChange = { customDaysText = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = { Text("Hari Disetujui") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val days = (customDaysText.toIntOrNull() ?: req.requestedDays).coerceIn(1, 3650)
                                    onApproveRequest(req, SuperUserApprovalConfig(days = days))
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LedgerTokens.InflowGreen,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("sa_approve_req_${req.id}")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Terima")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { approveConfigTarget = req },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(44.dp)
                                    .testTag("sa_config_approve_req_${req.id}")
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Atur Lisensi & Terima", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { rejectRequestTarget = req },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(0.8f)
                                    .height(44.dp)
                                    .testTag("sa_reject_req_${req.id}")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Blokir", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // Pending Renewal Proof Reviews (reuses full proof-photo viewer component)
        if (pendingRenewals.isNotEmpty()) {
            item(key = "pending_renewals_card") {
                MasterSuperUserRenewalReviewCard(
                    renewals = pendingRenewals,
                    onApprove = onApproveRenewal,
                    onReject = onRejectRenewal
                )
            }
        }

        // Renewal History + Clear Processed button
        if (allRenewals.isNotEmpty()) {
            item(key = "renewal_history_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Riwayat Perpanjangan Sewa (${allRenewals.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (processedRenewalsCount > 0) {
                        TextButton(
                            onClick = { showClearRenewalsConfirm = true },
                            modifier = Modifier.testTag("sa_clear_processed_renewals")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bersihkan ($processedRenewalsCount)")
                        }
                    }
                }
            }
            item(key = "renewal_history_card") {
                MasterSuperUserRenewalHistoryCard(
                    renewals = allRenewals,
                    onDeleteRenewal = onDeleteRenewal
                )
            }
        }

        // Full Registration History (with filter, re-approve rejected, clear processed, + delete)
        if (allRequests.isNotEmpty()) {
            item(key = "reg_history_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Riwayat Semua Pendaftaran (${allRequests.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (processedRequestsCount > 0) {
                            TextButton(
                                onClick = { showClearRequestsConfirm = true },
                                modifier = Modifier.testTag("sa_clear_processed_requests")
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Bersihkan ($processedRequestsCount)")
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = reqHistoryFilter == null,
                            onClick = { reqHistoryFilter = null },
                            label = { Text("Semua") }
                        )
                        SuperUserRequestStatus.entries.forEach { st ->
                            FilterChip(
                                selected = reqHistoryFilter == st,
                                onClick = { reqHistoryFilter = st },
                                label = { Text(st.labelId) }
                            )
                        }
                    }
                }
            }
            items(items = filteredRequestHistory, key = { "req_hist_${it.id}" }) { req ->
                val st = req.statusEnum()
                val stColor = when (st) {
                    SuperUserRequestStatus.APPROVED -> LedgerTokens.InflowGreen
                    SuperUserRequestStatus.REJECTED -> LedgerTokens.OutflowRed
                    SuperUserRequestStatus.PENDING -> LedgerTokens.DueSoonAmber
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(req.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${req.email} • ${req.requestedDays} hari • WA: ${req.whatsappNumber.ifBlank { "-" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = st.labelId,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = stColor
                            )
                        }
                        if (st == SuperUserRequestStatus.REJECTED) {
                            TextButton(
                                onClick = { approveConfigTarget = req },
                                modifier = Modifier.testTag("sa_reapprove_req_${req.id}")
                            ) {
                                Text("Aktifkan", color = LedgerTokens.InflowGreen)
                            }
                        }
                        IconButton(
                            onClick = { onDeleteRequest(req) },
                            modifier = Modifier.testTag("sa_delete_req_${req.id}")
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Hapus riwayat pendaftaran",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showEditBillingDialog) {
        EditSuperUserBillingConfigDialog(
            initial = billingConfig,
            isSaving = isMutating,
            onDismiss = { showEditBillingDialog = false },
            onSave = { bank, accNo, holder, other, daily, priceNote, wa, qris ->
                onSaveBillingConfig(bank, accNo, holder, other, priceNote, daily, wa, qris) {
                    showEditBillingDialog = false
                }
            }
        )
    }

    approveConfigTarget?.let { target ->
        ApproveSuperUserRequestDialog(
            request = target,
            onDismiss = { approveConfigTarget = null },
            onConfirm = { config ->
                approveConfigTarget = null
                onApproveRequest(target, config)
            }
        )
    }

    rejectRequestTarget?.let { target ->
        RejectSuperUserRequestDialog(
            request = target,
            onDismiss = { rejectRequestTarget = null },
            onConfirmReject = { reason ->
                rejectRequestTarget = null
                onRejectRequest(target, reason)
            }
        )
    }

    if (showClearRenewalsConfirm) {
        AlertDialog(
            onDismissRequest = { showClearRenewalsConfirm = false },
            title = { Text("Bersihkan Riwayat Sewa Selesai?") },
            text = {
                Text("Hapus $processedRenewalsCount riwayat perpanjangan yang sudah Diterima/Ditolak? Pengajuan yang masih Menunggu tidak akan dihapus.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearProcessedRenewals()
                        showClearRenewalsConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Bersihkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearRenewalsConfirm = false }) { Text("Batal") }
            }
        )
    }

    if (showClearRequestsConfirm) {
        AlertDialog(
            onDismissRequest = { showClearRequestsConfirm = false },
            title = { Text("Bersihkan Riwayat Pendaftaran Selesai?") },
            text = {
                Text("Hapus $processedRequestsCount riwayat pendaftaran yang sudah Diterima/Ditolak? Pengajuan yang masih Menunggu tidak akan dihapus.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearProcessedRequests()
                        showClearRequestsConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Bersihkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearRequestsConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
fun SuperAdminBroadcastTab(
    billingConfig: SuperUserBillingConfig?,
    licenses: List<SuperUserLicense>,
    chats: List<SuperUserChatMessage>,
    warningDays: Int,
    isMutating: Boolean,
    onSendBroadcast: (messageText: String, onSent: () -> Unit) -> Unit,
    onSaveAutoReply: (enabled: Boolean, message: String) -> Unit,
    onSendExpiryReminders: (Int) -> Unit,
    onOpenChatThread: (String?) -> Unit
) {
    var broadcastText by remember { mutableStateOf("") }
    val nowMillis = remember(licenses) { System.currentTimeMillis() }
    val expiringCount = remember(licenses, warningDays, nowMillis) {
        licenses.count { it.isUsable(nowMillis) && it.remainingDaysCeil(nowMillis) <= warningDays }
    }

    val templates = listOf(
        "Pengingat Sewa" to "Halo seluruh Super User, mohon cek sisa masa aktif akun Anda di beranda dan ajukan perpanjangan sebelum berakhir agar operasional tetap lancar.",
        "Info Pemeliharaan" to "Pemberitahuan: Akan dilakukan pemeliharaan sistem singkat. Pastikan seluruh data sudah tersinkron ke cloud.",
        "Update Fitur" to "Halo Super User! Fitur terbaru kini sudah aktif. Silakan manfaatkan untuk mempermudah pencatatan kredit & hutang piutang.",
        "Info Rekening" to "Info terbaru: Rekening & tarif sewa Super User telah diperbarui. Silakan cek menu Perpanjangan Sewa untuk detail terbaru."
    )

    val latestPerBranch = remember(licenses, chats) {
        licenses.map { lic ->
            val lastMsg = chats.lastOrNull { it.belongsToThreadWith(lic.email) }
            lic to lastMsg
        }.sortedByDescending { it.second?.effectiveTimestampMillis() ?: 0L }
    }
    val listState = rememberLazyListState()
    BindScrollPerformanceGate(listState)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("super_admin_broadcast_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        flingBehavior = rememberSmoothVerticalFlingBehavior()
    ) {
        // Exclusive Master Owner Auto-Reply Settings Card
        item(key = "broadcast_master_auto_reply") {
            MasterAutoReplySettingsCard(
                billingConfig = billingConfig,
                isMutating = isMutating,
                onSave = onSaveAutoReply
            )
        }

        // Broadcast Composer Card
        item(key = "broadcast_composer") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Siaran ke Semua Super User", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Terkirim instan ke chat & memicu notifikasi meski aplikasi ditutup",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        templates.forEach { (title, body) ->
                            FilterChip(
                                selected = broadcastText == body,
                                onClick = { broadcastText = body },
                                label = { Text(title) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = broadcastText,
                        onValueChange = { broadcastText = it.take(1000) },
                        label = { Text("Tulis pesan siaran untuk seluruh Super User...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_admin_broadcast_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val text = broadcastText.trim()
                                if (text.isNotEmpty()) {
                                    onSendBroadcast(text) { broadcastText = "" }
                                }
                            },
                            enabled = broadcastText.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("super_admin_send_broadcast_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kirim Siaran")
                        }
                        OutlinedButton(
                            onClick = { onOpenChatThread(StaffAuthConstants.SUPER_USER_CHAT_ALL) },
                            modifier = Modifier.testTag("super_admin_open_full_chat_button")
                        ) {
                            Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Buka Chat")
                        }
                    }
                }
            }
        }

        // Automated Expiring Reminder Action
        item(key = "broadcast_auto_remind") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)),
                border = BorderStroke(1.dp, LedgerTokens.DueSoonAmber.copy(alpha = 0.45f)),
                shape = MaterialTheme.shapes.large
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Pengingat Otomatis Masa Aktif",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$expiringCount Super User aktif tersisa ≤ $warningDays hari",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { onSendExpiryReminders(warningDays) },
                        enabled = expiringCount > 0,
                        modifier = Modifier.testTag("super_admin_send_expiry_reminders_button")
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kirim")
                    }
                }
            }
        }

        // Direct Chat Threads per Super User
        item(key = "threads_header") {
            Text(
                text = "Percakapan Langsung per Super User (${latestPerBranch.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (latestPerBranch.isEmpty()) {
            item(key = "threads_empty") {
                Text(
                    text = "Belum ada Super User terdaftar untuk chat langsung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(items = latestPerBranch, key = { "thread_${it.first.email}" }) { (lic, lastMsg) ->
                Surface(
                    onClick = { onOpenChatThread(lic.email) },
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_thread_${lic.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(lic.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = lastMsg?.previewText() ?: "Belum ada pesan pribadi — ketuk untuk mulai chat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (lastMsg != null) {
                            Text(
                                text = FormatUtils.formatDate(lastMsg.effectiveTimestampMillis()),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun SuperAdminControlsTab(
    billingConfig: SuperUserBillingConfig?,
    masterSecurityPrefs: MasterSecurityPreferences,
    appUpdateReleases: List<AppUpdateRelease>,
    isMutating: Boolean,
    onSaveGlobalControls: (
        allowNewRegistrations: Boolean,
        defaultTrialDays: Int,
        maintenanceMode: Boolean,
        maintenanceMessage: String,
        globalAnnouncement: String,
        expiryWarningDays: Int
    ) -> Unit,
    onSaveAutoReply: (enabled: Boolean, message: String) -> Unit,
    onPublishAppUpdate: (
        versionName: String,
        versionCode: Int,
        apkFileName: String,
        apkFileSizeBytes: Long,
        downloadUrl: String,
        releaseNotes: String,
        mandatory: Boolean,
        active: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onToggleAppUpdateActive: (AppUpdateRelease, Boolean) -> Unit,
    onToggleAppUpdateMandatory: (AppUpdateRelease, Boolean) -> Unit,
    onDeleteAppUpdate: (AppUpdateRelease) -> Unit,
    onMessage: (String) -> Unit,
    onChangeMasterPassword: (String, String, (Boolean, String) -> Unit) -> Unit,
    onConfigureMasterPin: (Boolean, String?, (Boolean, String) -> Unit) -> Unit,
    onUpdateSecurityToggles: (Boolean, Int, Boolean) -> Unit,
    onClearAuditLog: () -> Unit,
    onSwitchToAppMode: (AppOperatingMode) -> Unit
) {
    var allowNewRegistrations by remember(billingConfig) {
        mutableStateOf(billingConfig?.allowNewRegistrations ?: true)
    }
    var defaultTrialDaysText by remember(billingConfig) {
        mutableStateOf((billingConfig?.defaultTrialDays ?: 30).toString())
    }
    var expiryWarningDays by remember(billingConfig) {
        mutableIntStateOf((billingConfig?.expiryWarningDays ?: 3).coerceIn(1, 30))
    }
    var globalAnnouncement by remember(billingConfig) {
        mutableStateOf(billingConfig?.globalAnnouncement.orEmpty())
    }
    var maintenanceMode by remember(billingConfig) {
        mutableStateOf(billingConfig?.maintenanceMode ?: false)
    }
    var maintenanceMessage by remember(billingConfig) {
        mutableStateOf(
            billingConfig?.maintenanceMessage?.ifBlank {
                "Sistem sedang dalam pemeliharaan sementara oleh Super Admin. Silakan coba kembali sebentar lagi."
            } ?: "Sistem sedang dalam pemeliharaan sementara oleh Super Admin. Silakan coba kembali sebentar lagi."
        )
    }
    var showMasterSecurityDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    BindScrollPerformanceGate(listState)

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("super_admin_controls_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        flingBehavior = rememberSmoothVerticalFlingBehavior()
    ) {
        // Exclusive Master Owner Auto-Reply Settings Card
        item(key = "controls_master_auto_reply") {
            MasterAutoReplySettingsCard(
                billingConfig = billingConfig,
                isMutating = isMutating,
                onSave = onSaveAutoReply
            )
        }

        // Exclusive Master Owner Email Forwarding Card (Google Apps Script -> saputragadel@gmail.com)
        item(key = "controls_master_email_forwarder") {
            MasterEmailForwarderCard(onMessage = onMessage)
        }

        // Exclusive Master Owner APK Update Distribution & History Card
        item(key = "controls_app_update_distribution") {
            SuperAdminAppUpdateCard(
                releases = appUpdateReleases,
                isMutating = isMutating,
                onPublishRelease = onPublishAppUpdate,
                onToggleActive = onToggleAppUpdateActive,
                onToggleMandatory = onToggleAppUpdateMandatory,
                onDeleteRelease = onDeleteAppUpdate,
                onMessage = onMessage
            )
        }

        // Global Policy Control Card
        item(key = "controls_global_policy") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Kebijakan & Kendali Global Cloud", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Berlaku seketika untuk seluruh Super User lain (tidak membatasi Super Admin)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Allow new registrations toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Buka Pendaftaran Super User Baru", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (allowNewRegistrations) "Pendaftar baru dapat mengajukan akun dari layar login"
                                else "Formulir pendaftaran ditutup sementara",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = allowNewRegistrations,
                            onCheckedChange = { allowNewRegistrations = it },
                            modifier = Modifier.testTag("sa_toggle_allow_registrations")
                        )
                    }

                    HorizontalDivider()

                    // Default Trial / Registration Days
                    Text("Default Durasi Pendaftaran Baru (Hari)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(7, 14, 30, 90).forEach { d ->
                            FilterChip(
                                selected = defaultTrialDaysText == d.toString(),
                                onClick = { defaultTrialDaysText = d.toString() },
                                label = { Text("$d Hari") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = defaultTrialDaysText,
                        onValueChange = { defaultTrialDaysText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Hari Default (1 - 365)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Expiry Warning Days Threshold
                    Text(
                        text = "Batas Peringatan Masa Aktif: ≤ $expiryWarningDays Hari",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 3, 5, 7, 14).forEach { d ->
                            FilterChip(
                                selected = expiryWarningDays == d,
                                onClick = { expiryWarningDays = d },
                                label = { Text("≤ $d Hr") }
                            )
                        }
                    }

                    HorizontalDivider()

                    // Live Global Announcement Banner
                    OutlinedTextField(
                        value = globalAnnouncement,
                        onValueChange = { globalAnnouncement = it.take(400) },
                        label = { Text("Pengumuman Banner Beranda Super User") },
                        supportingText = { Text("Jika diisi, tampil otomatis di bagian atas Beranda semua Super User lain. Kosongkan untuk menyembunyikan.") },
                        trailingIcon = {
                            if (globalAnnouncement.isNotEmpty()) {
                                IconButton(onClick = { globalAnnouncement = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Hapus pengumuman")
                                }
                            }
                        },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_global_announcement_input")
                    )

                    HorizontalDivider()

                    // Emergency Maintenance Mode (Danger Zone)
                    Surface(
                        color = if (maintenanceMode) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (maintenanceMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        if (maintenanceMode) Icons.Rounded.Warning else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (maintenanceMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Column {
                                        Text(
                                            text = "Mode Pemeliharaan (Kunci Darurat)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (maintenanceMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Mengunci sesi seluruh Super User lain secara langsung. Hanya Super Admin yang tetap bebas masuk.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = maintenanceMode,
                                    onCheckedChange = { maintenanceMode = it },
                                    modifier = Modifier.testTag("sa_toggle_maintenance_mode")
                                )
                            }
                            if (maintenanceMode) {
                                OutlinedTextField(
                                    value = maintenanceMessage,
                                    onValueChange = { maintenanceMessage = it.take(300) },
                                    label = { Text("Pesan Pemeliharaan untuk Super User") },
                                    minLines = 2,
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onSaveGlobalControls(
                                allowNewRegistrations,
                                (defaultTrialDaysText.toIntOrNull() ?: 30).coerceIn(1, 365),
                                maintenanceMode,
                                maintenanceMessage.trim(),
                                globalAnnouncement.trim(),
                                expiryWarningDays.coerceIn(1, 30)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("sa_save_global_controls_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Simpan Kebijakan Global ke Cloud", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Always-On Screen Notification Monitor for Super User Utama
        item(key = "controls_realtime_notifications") {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var alertsEnabled by remember {
                mutableStateOf(SuperUserNotificationStateStore.isBackgroundAlertsEnabled(context))
            }
            var hasPermission by remember {
                mutableStateOf(ReminderNotificationHelper.hasNotificationPermission(context))
            }
            var statusNote by remember { mutableStateOf<String?>(null) }
            var checkingNow by remember { mutableStateOf(false) }
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                hasPermission = granted
                if (granted) {
                    ReminderNotificationHelper.ensureChannel(context)
                    SuperUserBackgroundNotificationEngine.refreshRealtimeListeners(context)
                    statusNote = "Izin notifikasi Android aktif — notifikasi siap tampil hemat baterai."
                } else {
                    statusNote = "Izin notifikasi ditolak. Aktifkan di Pengaturan Aplikasi Android agar pop-up bisa tampil."
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(
                    1.dp,
                    if (alertsEnabled && hasPermission) LedgerTokens.InflowGreen.copy(alpha = 0.45f)
                    else LedgerTokens.DueSoonAmber.copy(alpha = 0.5f)
                ),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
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
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (alertsEnabled && hasPermission) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber
                            )
                            Column {
                                Text(
                                    text = "Notifikasi Super User Hemat Baterai",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (alertsEnabled && hasPermission) {
                                        "Aktif — Notifikasi langsung saat aplikasi dibuka dan disinkronkan berkala oleh sistem tanpa proses aktif terus-menerus"
                                    } else if (!hasPermission) {
                                        "Menunggu izin notifikasi Android agar pop-up bisa muncul di layar"
                                    } else {
                                        "Notifikasi berkala sedang dimatikan"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = alertsEnabled,
                            onCheckedChange = { checked ->
                                alertsEnabled = checked
                                SuperUserNotificationStateStore.setBackgroundAlertsEnabled(context, checked)
                                ReminderNotificationHelper.scheduleSuperUserBackgroundSync(context, checked)
                                SuperUserBackgroundNotificationEngine.refreshRealtimeListeners(context)
                                if (checked) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !ReminderNotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        statusNote = "Notifikasi hemat baterai Super User Utama aktif."
                                    }
                                } else {
                                    statusNote = "Notifikasi berkala dinonaktifkan."
                                }
                            },
                            modifier = Modifier.testTag("sa_toggle_realtime_notifications")
                        )
                    }

                    if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sa_grant_notif_permission_button")
                        ) {
                            Text("Izinkan Pop-Up Notifikasi Android")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ReminderNotificationHelper.hasNotificationPermission(context)
                                ) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val shown = ReminderNotificationHelper.showTestSuperAdminHeadsUpNotification(context)
                                    statusNote = if (shown) {
                                        "Tes pop-up notifikasi dikirim ke layar Anda."
                                    } else {
                                        "Izin notifikasi belum aktif."
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sa_test_headsup_notif_button")
                        ) {
                            Text("Tes Pop-Up", maxLines = 1)
                        }
                        OutlinedButton(
                            enabled = !checkingNow,
                            onClick = {
                                checkingNow = true
                                scope.launch {
                                    val count = SuperUserBackgroundNotificationEngine.checkOnceInBackground(context)
                                    checkingNow = false
                                    statusNote = if (count > 0) {
                                        "$count notifikasi baru dari Super User lain ditampilkan di layar."
                                    } else {
                                        "Semua chat, sewa & pendaftaran Super User sudah sinkron."
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("sa_check_notif_now_button")
                        ) {
                            Text(if (checkingNow) "Memeriksa..." else "Cek Sekarang", maxLines = 1)
                        }
                    }

                    if (!statusNote.isNullOrBlank()) {
                        Text(
                            text = statusNote.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    AlwaysOnBackgroundMonitorControls(onMessage = onMessage)
                }
            }
        }

        // Device Firebase Token (FCM) Viewer & Copy Card
        item(key = "controls_firebase_token") {
            FirebaseTokenInfoCard(onMessage = onMessage)
        }

        // Master Security Center Card (Moved exclusively into Mode Super Admin!)
        item(key = "controls_master_security") {
            MasterSecuritySummaryCard(
                securityPrefs = masterSecurityPrefs,
                onOpenSecurityCenter = { showMasterSecurityDialog = true }
            )
        }

        // Switch Back to Business Operating Modes
        item(key = "controls_switch_mode") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Beralih ke Mode Operasional Usaha", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onSwitchToAppMode(AppOperatingMode.KREDIT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sa_switch_kredit_button")
                        ) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Mode Kredit")
                        }
                        FilledTonalButton(
                            onClick = { onSwitchToAppMode(AppOperatingMode.HUTANG_PIUTANG) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sa_switch_hutang_button")
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Hutang Piutang")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showMasterSecurityDialog) {
        MasterSecuritySettingsDialog(
            securityPrefs = masterSecurityPrefs,
            onDismiss = { showMasterSecurityDialog = false },
            onChangeMasterPassword = onChangeMasterPassword,
            onConfigureMasterPin = onConfigureMasterPin,
            onUpdateSecurityToggles = onUpdateSecurityToggles,
            onClearAuditLog = onClearAuditLog
        )
    }
}
