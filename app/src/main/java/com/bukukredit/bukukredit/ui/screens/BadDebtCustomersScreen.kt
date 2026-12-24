package com.bukukredit.bukukredit.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.AutoOverdueBadDebtCandidate
import com.bukukredit.bukukredit.data.model.BadDebtRegistryEngine
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.SharedBadDebtCustomer
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LocalCrystalBackdropState
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog
import com.bukukredit.bukukredit.ui.theme.crystalGlassBackdrop
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full-screen Crystal Glass registry modal for **Pelanggan Macet Global (Bersama)**.
 * - Visible to ALL Super Users, Users, and Kolektors across all workspaces.
 * - Any Super User, User, or Kolektor can report delinquent customers (from existing customers or manually).
 * - Deletion is strictly limited ONLY to Super User Utama (`canDelete == true`).
 */
@Composable
fun BadDebtCustomersModal(
    records: List<SharedBadDebtCustomer>,
    unreportedAutoOverdue: List<AutoOverdueBadDebtCandidate>,
    workspaceCustomers: List<Customer>,
    workspaceCredits: List<CreditContract>,
    activeAppMode: AppOperatingMode,
    canDelete: Boolean,
    isMutating: Boolean,
    preselectedCustomerForReport: Customer? = null,
    onReportBadDebt: (
        customerName: String,
        ktpNumber: String,
        phone: String,
        address: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        productOrLoanInfo: String,
        outstandingAmount: Long,
        overdueDays: Int,
        reason: String,
        sourceType: String,
        contractMode: String,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onDeleteBadDebt: (recordId: String, customerName: String) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(preselectedCustomerForReport != null) }
    var reportInitialCustomer by remember { mutableStateOf(preselectedCustomerForReport) }
    var selectedRecordDetail by remember { mutableStateOf<SharedBadDebtCustomer?>(null) }
    var pendingDeleteRecord by remember { mutableStateOf<SharedBadDebtCustomer?>(null) }

    LaunchedEffect(preselectedCustomerForReport) {
        if (preselectedCustomerForReport != null) {
            reportInitialCustomer = preselectedCustomerForReport
            showReportDialog = true
        }
    }

    val cleanQuery = searchQuery.trim()
    val filteredRecords = remember(records, cleanQuery) {
        if (cleanQuery.isEmpty()) {
            records
        } else {
            records.filter { rec ->
                rec.customerName.contains(cleanQuery, ignoreCase = true) ||
                    rec.ktpNumber.contains(cleanQuery, ignoreCase = true) ||
                    rec.ktpNormalized.contains(cleanQuery, ignoreCase = true) ||
                    rec.phone.contains(cleanQuery, ignoreCase = true) ||
                    rec.phoneNormalized.contains(cleanQuery, ignoreCase = true) ||
                    rec.address.contains(cleanQuery, ignoreCase = true) ||
                    rec.productOrLoanInfo.contains(cleanQuery, ignoreCase = true) ||
                    rec.reportedByStoreName.contains(cleanQuery, ignoreCase = true) ||
                    rec.reportedByName.contains(cleanQuery, ignoreCase = true) ||
                    rec.reason.contains(cleanQuery, ignoreCase = true)
            }
        }
    }

    val filteredAutoOverdue = remember(unreportedAutoOverdue, cleanQuery) {
        if (cleanQuery.isEmpty()) {
            unreportedAutoOverdue
        } else {
            unreportedAutoOverdue.filter { cand ->
                cand.customerName.contains(cleanQuery, ignoreCase = true) ||
                    cand.ktpNumber.contains(cleanQuery, ignoreCase = true) ||
                    cand.phone.contains(cleanQuery, ignoreCase = true) ||
                    cand.productOrLoanInfo.contains(cleanQuery, ignoreCase = true)
            }
        }
    }

    val crystalState = LocalCrystalBackdropState.current
    val isDark = crystalState.isDark ||
        MaterialTheme.colorScheme.background.red * 0.299f +
            MaterialTheme.colorScheme.background.green * 0.587f +
            MaterialTheme.colorScheme.background.blue * 0.114f < 0.45f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .crystalGlassBackdrop(
                    cornerRadiusDp = 28.dp,
                    tintColor = if (isDark) Color(0xFF1A1F24) else Color(0xFFFDFBF7),
                    tintAlpha = if (isDark) 0.88f else 0.90f,
                    drawCrystalRim = true
                )
                .padding(16.dp)
                .testTag("bad_debt_registry_modal")
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.errorContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pelanggan Macet Global",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${records.size} terdaftar bersama" +
                                if (unreportedAutoOverdue.isNotEmpty()) " • ${unreportedAutoOverdue.size} telat >90 hari" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("bad_debt_modal_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }

                // Shared Visibility & Master-Only Delete Governance Banner
                Surface(
                    color = if (canDelete) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (canDelete) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (canDelete) Icons.Rounded.Shield else Icons.Rounded.Public,
                            contentDescription = null,
                            tint = if (canDelete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (canDelete) {
                                "Super User Utama: Data ini terlihat oleh semua Super User, User & Kolektor. Hanya Anda yang berhak menghapus data macet."
                            } else {
                                "Daftar bersama semua Super User, User & Kolektor. Anda dapat melihat & melaporkan, namun hanya Super User Utama yang dapat menghapus."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (canDelete) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                // Search & Report Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Cari nama, NIK, HP, alamat...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bad_debt_search_field")
                    )
                    Button(
                        onClick = {
                            reportInitialCustomer = null
                            showReportDialog = true
                        },
                        enabled = !isMutating,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.testTag("bad_debt_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Laporkan", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Main List
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    flingBehavior = rememberSmoothVerticalFlingBehavior(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    // Section 1: Unreported Local >90-day Overdue Contracts (1-tap publish to global)
                    if (filteredAutoOverdue.isNotEmpty()) {
                        item(key = "header_auto_overdue") {
                            Text(
                                text = "Tunggakan Lokal > 90 Hari (${filteredAutoOverdue.size} belum dilaporkan global)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(filteredAutoOverdue, key = { "auto_${it.creditId}" }) { cand ->
                            AutoOverdueCandidateCard(
                                candidate = cand,
                                enabled = !isMutating,
                                onPublishGlobal = {
                                    onReportBadDebt(
                                        cand.customerName,
                                        cand.ktpNumber,
                                        cand.phone,
                                        cand.address,
                                        cand.facePhotoBase64,
                                        cand.ktpPhotoBase64,
                                        cand.productOrLoanInfo,
                                        cand.outstandingAmount,
                                        cand.overdueDays,
                                        "Otomatis terdeteksi menunggak ${cand.overdueDays} hari (> 90 hari)",
                                        "AUTO_OVERDUE_90D",
                                        cand.contractMode
                                    ) { }
                                }
                            )
                        }
                        item(key = "divider_auto_global") {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }

                    item(key = "header_global_list") {
                        Text(
                            text = "Daftar Pelanggan Macet Global (${filteredRecords.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (filteredRecords.isEmpty()) {
                        item(key = "empty_global_list") {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = if (cleanQuery.isEmpty()) {
                                            "Belum ada data pelanggan macet global"
                                        } else {
                                            "Tidak ditemukan hasil untuk \"$cleanQuery\""
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Tekan tombol Laporkan di atas untuk mencatat pelanggan bermasalah agar bisa dilihat semua Super User, User, dan Kolektor lainnya.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredRecords, key = { it.id.ifBlank { "${it.customerName}_${it.reportedAtMillis}" } }) { rec ->
                            SharedBadDebtCard(
                                record = rec,
                                canDelete = canDelete,
                                onClick = { selectedRecordDetail = rec },
                                onRequestDelete = { pendingDeleteRecord = rec }
                            )
                        }
                    }
                }
            }
        }
    }

    // Detail Dialog
    selectedRecordDetail?.let { detail ->
        BadDebtCustomerDetailDialog(
            record = detail,
            canDelete = canDelete,
            onRequestDelete = {
                selectedRecordDetail = null
                pendingDeleteRecord = detail
            },
            onDismiss = { selectedRecordDetail = null }
        )
    }

    // Master-Only Delete Confirmation Dialog
    if (canDelete && pendingDeleteRecord != null) {
        val target = pendingDeleteRecord!!
        MonetAlertDialog(
            onDismissRequest = { pendingDeleteRecord = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Hapus dari Daftar Macet Global?") },
            text = {
                Text(
                    "Data pelanggan macet \"${target.customerName}\" akan dihapus permanen untuk seluruh Super User, User, dan Kolektor. Tindakan ini khusus Super User Utama."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBadDebt(target.id, target.customerName)
                        pendingDeleteRecord = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("bad_debt_confirm_delete_button")
                ) {
                    Text("Ya, Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRecord = null }) {
                    Text("Batal")
                }
            }
        )
    }

    // Report Dialog
    if (showReportDialog) {
        ReportBadDebtCustomerDialog(
            workspaceCustomers = workspaceCustomers,
            workspaceCredits = workspaceCredits,
            activeAppMode = activeAppMode,
            initialCustomer = reportInitialCustomer,
            isMutating = isMutating,
            onSubmit = { name, ktp, phone, address, faceB64, ktpB64, product, amount, overdueDays, reason, mode ->
                onReportBadDebt(
                    name,
                    ktp,
                    phone,
                    address,
                    faceB64,
                    ktpB64,
                    product,
                    amount,
                    overdueDays,
                    reason,
                    "MANUAL",
                    mode
                ) { success ->
                    if (success) {
                        showReportDialog = false
                        reportInitialCustomer = null
                    }
                }
            },
            onDismiss = {
                showReportDialog = false
                reportInitialCustomer = null
            }
        )
    }
}

@Composable
private fun AutoOverdueCandidateCard(
    candidate: AutoOverdueBadDebtCandidate,
    enabled: Boolean,
    onPublishGlobal: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = candidate.customerName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${candidate.productOrLoanInfo.ifBlank { "Kontrak aktif" }} • Telat ${candidate.overdueDays} hari",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Sisa: ${FormatUtils.formatRupiah(candidate.outstandingAmount)}" +
                        if (candidate.ktpNumber.isNotBlank()) " • NIK ${candidate.ktpNumber}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onPublishGlobal,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Laporkan Global", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun SharedBadDebtCard(
    record: SharedBadDebtCustomer,
    canDelete: Boolean,
    onClick: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val faceBitmap = rememberDecodedImageBitmap(record.facePhotoBase64)
    val reportedDate = remember(record.reportedAtMillis, record.createdAt) {
        val ms = record.effectiveReportedAtMillis()
        if (ms > 0L) FormatUtils.formatDate(ms) else "-"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.30f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("bad_debt_card_${record.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (faceBitmap != null) {
                    Image(
                        bitmap = faceBitmap,
                        contentDescription = "Foto ${record.customerName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f), CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.errorContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = record.customerName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (record.contractMode == "HUTANG") "Hutang" else "Kredit",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (record.ktpNumber.isNotBlank() || record.phone.isNotBlank()) {
                        Text(
                            text = buildString {
                                if (record.ktpNumber.isNotBlank()) append("NIK: ${record.ktpNumber}")
                                if (record.ktpNumber.isNotBlank() && record.phone.isNotBlank()) append(" • ")
                                if (record.phone.isNotBlank()) append("HP: ${record.phone}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // STRICTLY ONLY Super User Utama sees Delete action!
                if (canDelete) {
                    IconButton(
                        onClick = onRequestDelete,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("bad_debt_delete_button_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus Pelanggan Macet",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (record.outstandingAmount > 0L || record.overdueDays > 0 || record.productOrLoanInfo.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = record.productOrLoanInfo.ifBlank { "Tunggakan aktif" },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = buildString {
                            if (record.outstandingAmount > 0L) append(FormatUtils.formatRupiah(record.outstandingAmount))
                            if (record.overdueDays > 0) {
                                if (isNotEmpty()) append(" • ")
                                append("Telat ${record.overdueDays} hr")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (record.address.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = record.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (record.reason.isNotBlank()) {
                Text(
                    text = record.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Store,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${record.reportedByName.ifBlank { "Petugas" }} (${record.reporterRoleLabel()})" +
                            if (record.reportedByStoreName.isNotBlank()) " • ${record.reportedByStoreName}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = reportedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BadDebtCustomerDetailDialog(
    record: SharedBadDebtCustomer,
    canDelete: Boolean,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val faceBitmap = rememberDecodedImageBitmap(record.facePhotoBase64)
    val ktpBitmap = rememberDecodedImageBitmap(record.ktpPhotoBase64)
    val reportedAtText = remember(record.reportedAtMillis, record.createdAt) {
        val ms = record.effectiveReportedAtMillis()
        if (ms > 0L) FormatUtils.formatDateTime(ms) else "-"
    }

    MonetAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = record.customerName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (faceBitmap != null || ktpBitmap != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (faceBitmap != null) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Foto Wajah", style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                Image(
                                    bitmap = faceBitmap,
                                    contentDescription = "Foto Wajah",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(118.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }
                        if (ktpBitmap != null) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Foto KTP", style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.height(4.dp))
                                Image(
                                    bitmap = ktpBitmap,
                                    contentDescription = "Foto KTP",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(118.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }
                    }
                }

                BadDebtDetailRow("NIK / KTP", record.ktpNumber.ifBlank { "-" })
                BadDebtDetailRow("Nomor HP", record.phone.ifBlank { "-" })
                BadDebtDetailRow("Alamat", record.address.ifBlank { "-" })
                BadDebtDetailRow("Jenis / Barang", "${if (record.contractMode == "HUTANG") "Hutang" else "Kredit"} • ${record.productOrLoanInfo.ifBlank { "-" }}")
                BadDebtDetailRow(
                    "Sisa Tunggakan",
                    if (record.outstandingAmount > 0L) FormatUtils.formatRupiah(record.outstandingAmount) else "-"
                )
                BadDebtDetailRow(
                    "Lama Menunggak",
                    if (record.overdueDays > 0) "${record.overdueDays} hari" else "-"
                )
                BadDebtDetailRow("Keterangan / Kronologi", record.reason.ifBlank { "-" })
                HorizontalDivider()
                BadDebtDetailRow(
                    "Dilaporkan Oleh",
                    "${record.reportedByName.ifBlank { "Petugas" }} (${record.reporterRoleLabel()})"
                )
                BadDebtDetailRow("Usaha / Toko", record.reportedByStoreName.ifBlank { "-" })
                BadDebtDetailRow("Waktu Laporan", reportedAtText)

                if (!canDelete) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Data dilindungi: hanya Super User Utama yang dapat menghapus pelanggan dari daftar macet global.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canDelete) {
                    Button(
                        onClick = onRequestDelete,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.testTag("bad_debt_detail_delete_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hapus")
                    }
                }
                Button(onClick = onDismiss) {
                    Text("Tutup")
                }
            }
        }
    )
}

@Composable
private fun BadDebtDetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportBadDebtCustomerDialog(
    workspaceCustomers: List<Customer>,
    workspaceCredits: List<CreditContract>,
    activeAppMode: AppOperatingMode,
    initialCustomer: Customer?,
    isMutating: Boolean,
    onSubmit: (
        customerName: String,
        ktpNumber: String,
        phone: String,
        address: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        productOrLoanInfo: String,
        outstandingAmount: Long,
        overdueDays: Int,
        reason: String,
        contractMode: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pickFromExisting by remember { mutableStateOf(initialCustomer != null || workspaceCustomers.isNotEmpty()) }
    var customerDropdownExpanded by remember { mutableStateOf(false) }
    var selectedCustomer by remember { mutableStateOf(initialCustomer) }

    var customerName by remember { mutableStateOf(initialCustomer?.name.orEmpty()) }
    var ktpNumber by remember { mutableStateOf(initialCustomer?.ktpNumber.orEmpty()) }
    var phone by remember { mutableStateOf(initialCustomer?.phone.orEmpty()) }
    var address by remember { mutableStateOf(initialCustomer?.address.orEmpty()) }
    var facePhotoBase64 by remember { mutableStateOf(initialCustomer?.facePhotoBase64.orEmpty()) }
    var ktpPhotoBase64 by remember { mutableStateOf(initialCustomer?.ktpPhotoBase64.orEmpty()) }
    var productOrLoanInfo by remember { mutableStateOf("") }
    var outstandingInput by remember { mutableStateOf("") }
    var overdueDaysInput by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var contractMode by remember {
        mutableStateOf(if (activeAppMode == AppOperatingMode.HUTANG_PIUTANG) "HUTANG" else "KREDIT")
    }
    var formError by remember { mutableStateOf<String?>(null) }

    fun prefillFromCustomer(cust: Customer) {
        selectedCustomer = cust
        customerName = cust.name
        ktpNumber = cust.ktpNumber
        phone = cust.phone
        address = cust.address
        facePhotoBase64 = cust.facePhotoBase64
        ktpPhotoBase64 = cust.ktpPhotoBase64
        val relatedCredit = workspaceCredits
            .filter { it.customerId == cust.id && it.remainingBalance > 0L }
            .maxByOrNull { BadDebtRegistryEngine.computeOverdueDays(it) }
            ?: workspaceCredits.firstOrNull { it.customerId == cust.id }
        if (relatedCredit != null) {
            productOrLoanInfo = relatedCredit.productName
            outstandingInput = relatedCredit.remainingBalance.takeIf { it > 0L }?.toString().orEmpty()
            val days = BadDebtRegistryEngine.computeOverdueDays(relatedCredit)
            overdueDaysInput = days.takeIf { it > 0 }?.toString().orEmpty()
            contractMode = relatedCredit.contractTypeEnum().name
        }
    }

    LaunchedEffect(initialCustomer) {
        if (initialCustomer != null) {
            prefillFromCustomer(initialCustomer)
        }
    }

    val facePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    CustomerMediaUtils.encodeUriToCompressedBase64(
                        context = context,
                        uri = uri,
                        maxDimensionPx = 480,
                        initialQuality = 78,
                        maxBase64Chars = 150_000
                    )
                }
                if (!encoded.isNullOrBlank()) facePhotoBase64 = encoded
            }
        }
    }

    val ktpPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    CustomerMediaUtils.encodeUriToCompressedBase64(
                        context = context,
                        uri = uri,
                        maxDimensionPx = 640,
                        initialQuality = 80,
                        maxBase64Chars = 190_000
                    )
                }
                if (!encoded.isNullOrBlank()) ktpPhotoBase64 = encoded
            }
        }
    }

    MonetAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Laporkan Pelanggan Macet") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Laporan ini langsung terlihat oleh semua Super User, User, dan Kolektor lainnya untuk mencegah kredit macet berulang.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (workspaceCustomers.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = pickFromExisting,
                            onClick = { pickFromExisting = true },
                            label = { Text("Dari Data Pelanggan") }
                        )
                        FilterChip(
                            selected = !pickFromExisting,
                            onClick = {
                                pickFromExisting = false
                                selectedCustomer = null
                            },
                            label = { Text("Input Manual") }
                        )
                    }
                }

                if (pickFromExisting && workspaceCustomers.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = customerDropdownExpanded,
                        onExpandedChange = { customerDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedCustomer?.let { "${it.name}${if (it.ktpNumber.isNotBlank()) " (${it.ktpNumber})" else ""}" }
                                ?: "Pilih pelanggan dari data...",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Pilih Pelanggan") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = customerDropdownExpanded,
                            onDismissRequest = { customerDropdownExpanded = false }
                        ) {
                            workspaceCustomers.forEach { cust ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(cust.name, fontWeight = FontWeight.SemiBold)
                                            if (cust.ktpNumber.isNotBlank() || cust.phone.isNotBlank()) {
                                                Text(
                                                    text = "${cust.ktpNumber} ${cust.phone}".trim(),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        prefillFromCustomer(cust)
                                        customerDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customerName,
                    onValueChange = {
                        customerName = it
                        formError = null
                    },
                    label = { Text("Nama Pelanggan *") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bad_debt_input_name")
                )

                OutlinedTextField(
                    value = ktpNumber,
                    onValueChange = { ktpNumber = it.filter { ch -> ch.isDigit() || ch == '-' || ch == ' ' }.take(24) },
                    label = { Text("NIK / Nomor KTP") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bad_debt_input_ktp")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(24) },
                    label = { Text("Nomor HP / WhatsApp") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bad_debt_input_phone")
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.take(240) },
                    label = { Text("Alamat Lengkap (RT/RW/Kec/Kab)") },
                    maxLines = 2,
                    leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = contractMode == "KREDIT",
                        onClick = { contractMode = "KREDIT" },
                        label = { Text("Kredit Barang") }
                    )
                    FilterChip(
                        selected = contractMode == "HUTANG",
                        onClick = { contractMode = "HUTANG" },
                        label = { Text("Hutang Piutang") }
                    )
                }

                OutlinedTextField(
                    value = productOrLoanInfo,
                    onValueChange = { productOrLoanInfo = it.take(120) },
                    label = { Text(if (contractMode == "HUTANG") "Keterangan Pinjaman" else "Nama Barang") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = outstandingInput,
                        onValueChange = { outstandingInput = it.filter(Char::isDigit).take(12) },
                        label = { Text("Sisa Tunggakan (Rp)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = overdueDaysInput,
                        onValueChange = { overdueDaysInput = it.filter(Char::isDigit).take(4) },
                        label = { Text("Telat (Hari)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(106.dp)
                    )
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(500) },
                    label = { Text("Kronologi / Alasan Macet") },
                    placeholder = { Text("Mis. Kabur / nomor diblokir / tidak bayar 3 bulan") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bad_debt_input_reason")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { facePickerLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Face, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (facePhotoBase64.isNotBlank()) "Foto Wajah ✓" else "Foto Wajah",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = { ktpPickerLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (ktpPhotoBase64.isNotBlank()) "Foto KTP ✓" else "Foto KTP",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }

                if (!formError.isNullOrBlank()) {
                    Text(
                        text = formError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isMutating,
                onClick = {
                    val cleanName = customerName.trim()
                    if (cleanName.isEmpty()) {
                        formError = "Nama pelanggan wajib diisi."
                        return@Button
                    }
                    onSubmit(
                        cleanName,
                        ktpNumber.trim(),
                        phone.trim(),
                        address.trim(),
                        facePhotoBase64,
                        ktpPhotoBase64,
                        productOrLoanInfo.trim(),
                        outstandingInput.toLongOrNull() ?: 0L,
                        overdueDaysInput.toIntOrNull() ?: 0,
                        reason.trim(),
                        contractMode
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("bad_debt_submit_button")
            ) {
                Text("Simpan & Bagikan Global")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
