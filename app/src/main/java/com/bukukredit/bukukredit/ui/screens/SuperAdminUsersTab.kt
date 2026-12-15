package com.bukukredit.bukukredit.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.StaffAllowedAppMode
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.util.InputSanitizer
import kotlinx.coroutines.delay

private enum class SuperUserFilterType(val label: String) {
    ALL("Semua"),
    ACTIVE("Aktif"),
    EXPIRING("Segera Habis"),
    EXPIRED("Habis"),
    INACTIVE("Diblokir")
}

private enum class SuperUserSortType(val label: String) {
    EXPIRY_SOON("Terdekat Habis"),
    NAME_ASC("Nama A-Z"),
    DURATION_DESC("Durasi Terlama")
}

@Composable
fun SuperAdminUsersTab(
    licenses: List<SuperUserLicense>,
    warningDays: Int,
    onAddOrEditLicense: (
        existingLicenseId: String?,
        email: String,
        displayName: String,
        passwordPlain: String,
        existingPasswordHash: String,
        phone: String,
        notes: String,
        durationDays: Int,
        expiresAtMillis: Long,
        active: Boolean,
        allowedAppMode: StaffAllowedAppMode,
        maxStaffAccounts: Int,
        canExportBackup: Boolean,
        canUseCalculator: Boolean,
        suspendReason: String,
        adminTag: String,
        onDone: () -> Unit
    ) -> Unit,
    onExtendDays: (SuperUserLicense, Int, () -> Unit) -> Unit,
    onAdjustDeltaDays: (SuperUserLicense, Int, () -> Unit) -> Unit,
    onSetExactDays: (SuperUserLicense, Int, () -> Unit) -> Unit,
    onForceExpire: (SuperUserLicense, () -> Unit) -> Unit,
    onResetPassword: (SuperUserLicense, String, () -> Unit) -> Unit,
    onToggleActive: (licenseId: String, active: Boolean, reason: String) -> Unit,
    onDeleteLicense: (String) -> Unit,
    onBulkExtend: (addDays: Int, includeExpired: Boolean, onDone: () -> Unit) -> Unit,
    onBulkDeactivateExpired: () -> Unit,
    onSendExpiryReminders: (Int) -> Unit,
    onOpenDirectChat: (String) -> Unit,
    onOpenAiAccessForLicense: (SuperUserLicense) -> Unit = {},
    openAddDialogInitially: Boolean = false,
    onConsumedOpenAdd: () -> Unit = {}
) {
    val nowMillis = remember(licenses) { System.currentTimeMillis() }
    var searchQuery by remember { mutableStateOf("") }
    var debouncedSearchQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedSearchQuery = ""
        } else {
            delay(220L)
            debouncedSearchQuery = InputSanitizer.sanitizeSearchQuery(searchQuery)
        }
    }
    var selectedFilter by remember { mutableStateOf(SuperUserFilterType.ALL) }
    var selectedSort by remember { mutableStateOf(SuperUserSortType.EXPIRY_SOON) }

    var showAddDialog by remember { mutableStateOf(openAddDialogInitially) }
    if (openAddDialogInitially && !showAddDialog) {
        showAddDialog = true
        onConsumedOpenAdd()
    }
    var editingLicense by remember { mutableStateOf<SuperUserLicense?>(null) }
    var adjustTimeTarget by remember { mutableStateOf<SuperUserLicense?>(null) }
    var resetPasswordTarget by remember { mutableStateOf<SuperUserLicense?>(null) }
    var suspendTarget by remember { mutableStateOf<SuperUserLicense?>(null) }
    var deleteTarget by remember { mutableStateOf<SuperUserLicense?>(null) }
    var showBulkExtendDialog by remember { mutableStateOf(false) }

    val filteredLicenses = remember(licenses, debouncedSearchQuery, selectedFilter, selectedSort, warningDays, nowMillis) {
        val q = debouncedSearchQuery.trim().lowercase()
        val matched = licenses.filter { lic ->
            val expired = lic.isExpired(nowMillis)
            val rem = lic.remainingDaysCeil(nowMillis)
            val filterOk = when (selectedFilter) {
                SuperUserFilterType.ALL -> true
                SuperUserFilterType.ACTIVE -> lic.active && !expired
                SuperUserFilterType.EXPIRING -> lic.active && !expired && rem <= warningDays
                SuperUserFilterType.EXPIRED -> expired
                SuperUserFilterType.INACTIVE -> !lic.active
            }
            val searchOk = q.isEmpty() ||
                lic.displayName.lowercase().contains(q) ||
                lic.email.lowercase().contains(q) ||
                lic.phone.lowercase().contains(q) ||
                lic.adminTag.lowercase().contains(q) ||
                lic.notes.lowercase().contains(q)
            filterOk && searchOk
        }
        when (selectedSort) {
            SuperUserSortType.EXPIRY_SOON -> matched.sortedWith(
                compareByDescending<SuperUserLicense> { it.isUsable(nowMillis) }
                    .thenBy { it.expiresAtMillis }
            )
            SuperUserSortType.NAME_ASC -> matched.sortedBy { it.displayName.lowercase() }
            SuperUserSortType.DURATION_DESC -> matched.sortedByDescending { it.remainingDaysCeil(nowMillis) }
        }
    }

    val expiredActiveCount = remember(licenses, nowMillis) {
        licenses.count { it.active && it.isExpired(nowMillis) }
    }
    val expiringCount = remember(licenses, warningDays, nowMillis) {
        licenses.count { it.isUsable(nowMillis) && it.remainingDaysCeil(nowMillis) <= warningDays }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("super_admin_users_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Add Super User button
        item(key = "users_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manajemen Super User",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${licenses.size} akun terdaftar • Batas peringatan ≤ $warningDays hari",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("super_admin_add_user_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tambah")
                }
            }
        }

        // Bulk Operations Toolbar
        item(key = "users_bulk_bar") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Aksi Massal & Kendali Cepat",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { showBulkExtendDialog = true },
                            enabled = licenses.isNotEmpty(),
                            modifier = Modifier.testTag("super_admin_bulk_extend_button")
                        ) {
                            Icon(Icons.Rounded.AddAlarm, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Perpanjang Massal")
                        }
                        OutlinedButton(
                            onClick = { onSendExpiryReminders(warningDays) },
                            enabled = expiringCount > 0,
                            modifier = Modifier.testTag("super_admin_bulk_remind_button")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ingatkan ($expiringCount)")
                        }
                        OutlinedButton(
                            onClick = onBulkDeactivateExpired,
                            enabled = expiredActiveCount > 0,
                            modifier = Modifier.testTag("super_admin_bulk_deactivate_expired_button")
                        ) {
                            Icon(Icons.Rounded.TimerOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tutup yg Habis ($expiredActiveCount)")
                        }
                    }
                }
            }
        }

        // Search + Filter + Sort
        item(key = "users_search_filter") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Cari") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Bersihkan pencarian")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("super_admin_users_search_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SuperUserFilterType.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("super_admin_filter_${filter.name.lowercase()}")
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Urutkan:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SuperUserSortType.entries.forEach { sort ->
                        FilterChip(
                            selected = selectedSort == sort,
                            onClick = { selectedSort = sort },
                            label = { Text(sort.label) }
                        )
                    }
                }
            }
        }

        if (filteredLicenses.isEmpty()) {
            item(key = "users_empty") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (licenses.isEmpty()) "Belum Ada Super User Terdaftar" else "Tidak Ada Hasil yang Cocok",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (licenses.isEmpty()) {
                                "Ketuk tombol Tambah untuk mendaftarkan Super User cabang beserta batas hari dan kontrol aksesnya."
                            } else {
                                "Coba ubah filter atau kata kunci pencarian Anda."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(items = filteredLicenses, key = { it.id.ifBlank { it.email } }) { lic ->
                SuperAdminUserCard(
                    license = lic,
                    warningDays = warningDays,
                    nowMillis = nowMillis,
                    onQuickExtend7 = { onExtendDays(lic, 7) {} },
                    onQuickExtend30 = { onExtendDays(lic, 30) {} },
                    onOpenAdjustTime = { adjustTimeTarget = lic },
                    onOpenResetPassword = { resetPasswordTarget = lic },
                    onOpenChat = { onOpenDirectChat(lic.email) },
                    onOpenAiAccess = { onOpenAiAccessForLicense(lic) },
                    onEditControls = { editingLicense = lic },
                    onToggleActiveClick = {
                        if (lic.active) {
                            suspendTarget = lic
                        } else {
                            onToggleActive(lic.id, true, "")
                        }
                    },
                    onDeleteClick = { deleteTarget = lic }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        SuperAdminLicenseControlDialog(
            initial = null,
            onDismiss = { showAddDialog = false },
            onSave = { email, name, pass, existingHash, phone, notes, days, expiry, active, mode, maxStaff, canBackup, canCalc, suspendReason, tag ->
                onAddOrEditLicense(
                    null, email, name, pass, existingHash, phone, notes, days, expiry, active,
                    mode, maxStaff, canBackup, canCalc, suspendReason, tag
                ) { showAddDialog = false }
            }
        )
    }

    editingLicense?.let { target ->
        SuperAdminLicenseControlDialog(
            initial = target,
            onDismiss = { editingLicense = null },
            onSave = { email, name, pass, existingHash, phone, notes, days, expiry, active, mode, maxStaff, canBackup, canCalc, suspendReason, tag ->
                onAddOrEditLicense(
                    target.id, email, name, pass, existingHash, phone, notes, days, expiry, active,
                    mode, maxStaff, canBackup, canCalc, suspendReason, tag
                ) { editingLicense = null }
            }
        )
    }

    adjustTimeTarget?.let { target ->
        AdjustSuperUserTimeDialog(
            license = target,
            onDismiss = { adjustTimeTarget = null },
            onDeltaDays = { delta ->
                onAdjustDeltaDays(target, delta) { adjustTimeTarget = null }
            },
            onSetExactDays = { exact ->
                onSetExactDays(target, exact) { adjustTimeTarget = null }
            },
            onForceExpire = {
                onForceExpire(target) { adjustTimeTarget = null }
            }
        )
    }

    resetPasswordTarget?.let { target ->
        ResetSuperUserPasswordDialog(
            license = target,
            onDismiss = { resetPasswordTarget = null },
            onConfirmReset = { newPass ->
                onResetPassword(target, newPass) { resetPasswordTarget = null }
            }
        )
    }

    suspendTarget?.let { target ->
        SuspendSuperUserWithReasonDialog(
            license = target,
            onDismiss = { suspendTarget = null },
            onConfirmSuspend = { reason ->
                onToggleActive(target.id, false, reason)
                suspendTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus Lisensi Super User?") },
            text = {
                Text(
                    "Akun ${target.displayName} (${target.email}) akan dihapus dari daftar Super User aktif dan langsung tidak dapat login."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLicense(target.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("super_admin_confirm_delete_user_button")
                ) {
                    Text("Hapus Permanen")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Batal") }
            }
        )
    }

    if (showBulkExtendDialog) {
        BulkExtendSuperUsersDialog(
            totalCount = licenses.size,
            onDismiss = { showBulkExtendDialog = false },
            onConfirm = { addDays, includeExpired ->
                onBulkExtend(addDays, includeExpired) { showBulkExtendDialog = false }
            }
        )
    }
}

@Composable
private fun SuperAdminUserCard(
    license: SuperUserLicense,
    warningDays: Int,
    nowMillis: Long,
    onQuickExtend7: () -> Unit,
    onQuickExtend30: () -> Unit,
    onOpenAdjustTime: () -> Unit,
    onOpenResetPassword: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenAiAccess: () -> Unit,
    onEditControls: () -> Unit,
    onToggleActiveClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val expired = license.isExpired(nowMillis)
    val remainingDays = license.remainingDaysCeil(nowMillis)
    val progress = if (expired || !license.active) {
        0f
    } else {
        (remainingDays.toFloat() / license.durationDays.coerceAtLeast(1).toFloat()).coerceIn(0.05f, 1f)
    }

    val (statusLabel, statusTint) = when {
        !license.active -> "DIBLOKIR" to LedgerTokens.OutflowRed
        expired -> "HABIS" to LedgerTokens.OutflowRed
        remainingDays <= warningDays -> "SISA $remainingDays HR" to LedgerTokens.DueSoonAmber
        else -> "AKTIF • $remainingDays HR" to LedgerTokens.InflowGreen
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, statusTint.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("super_admin_user_card_${license.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Identity Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = license.displayName.ifBlank { license.email.substringBefore("@") },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (license.adminTag.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = license.adminTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = license.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(license.email))
                                Toast.makeText(context, "Email disalin", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "Salin email",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    color = statusTint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusTint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Expiry Progress & Date
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = statusTint,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Berakhir: ${FormatUtils.formatDateTime(license.expiresAtMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (license.phone.isNotBlank()) {
                        Text(
                            text = "WA: ${license.phone}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Active Policy Badges (Mode, Quota, Backup, Calculator)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ControlBadgePill(
                    text = "Mode: ${license.allowedAppModeEnum().shortLabel}",
                    container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    content = MaterialTheme.colorScheme.onPrimaryContainer
                )
                ControlBadgePill(
                    text = if (license.maxStaffAccounts <= 0) "Staf: Bebas" else "Maks Staf: ${license.maxStaffAccounts}",
                    container = MaterialTheme.colorScheme.surfaceContainerHigh,
                    content = MaterialTheme.colorScheme.onSurface
                )
                if (!license.canExportBackup) {
                    ControlBadgePill(
                        text = "Backup: Kunci",
                        container = LedgerTokens.DueSoonAmber.copy(alpha = 0.16f),
                        content = LedgerTokens.DueSoonAmber
                    )
                }
                if (!license.canUseCalculator) {
                    ControlBadgePill(
                        text = "Kalkulator: Kunci",
                        container = LedgerTokens.DueSoonAmber.copy(alpha = 0.16f),
                        content = LedgerTokens.DueSoonAmber
                    )
                }
                val aiCount = license.enabledAiFeatureSet().size
                val aiTotal = com.bukukredit.bukukredit.data.model.AiManagedFeature.entries.size
                ControlBadgePill(
                    text = if (aiCount == 0) "AI: Tersembunyi" else "AI: $aiCount/$aiTotal Aktif",
                    container = if (aiCount > 0) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    content = if (aiCount > 0) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!license.active && license.suspendReason.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Alasan Blokir: ${license.suspendReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (license.notes.isNotBlank()) {
                Text(
                    text = "Catatan: ${license.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Quick Actions Row 1: Time & Communication
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(
                    onClick = onQuickExtend7,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("sa_ext7_${license.id}")
                ) {
                    Text("+7 Hr", style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = onQuickExtend30,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("sa_ext30_${license.id}")
                ) {
                    Text("+30 Hr", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenAdjustTime,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("sa_adjust_time_${license.id}")
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Atur Hari", style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = onOpenAiAccess,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("sa_ai_access_${license.id}")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Izin AI", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenChat,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("sa_chat_${license.id}")
                ) {
                    Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Chat", style = MaterialTheme.typography.labelMedium)
                }
                if (license.phone.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val clean = license.phone.filter { it.isDigit() }
                            val waNum = if (clean.startsWith("0")) "62${clean.drop(1)}" else clean
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waNum"))
                                )
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("WA", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Quick Actions Row 2: Control, Password, Suspend, Delete
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onEditControls,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("sa_edit_${license.id}")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit Kontrol", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenResetPassword,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("sa_reset_pw_${license.id}")
                ) {
                    Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset Sandi", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onToggleActiveClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (license.active) LedgerTokens.OutflowRed else LedgerTokens.InflowGreen
                    ),
                    modifier = Modifier.testTag("sa_toggle_${license.id}")
                ) {
                    Icon(
                        if (license.active) Icons.Rounded.Block else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (license.active) "Blokir" else "Aktifkan", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onDeleteClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("sa_delete_${license.id}")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun ControlBadgePill(
    text: String,
    container: Color,
    content: Color
) {
    Surface(
        color = container,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SuperAdminLicenseControlDialog(
    initial: SuperUserLicense?,
    onDismiss: () -> Unit,
    onSave: (
        email: String,
        displayName: String,
        passwordPlain: String,
        existingPasswordHash: String,
        phone: String,
        notes: String,
        durationDays: Int,
        expiresAtMillis: Long,
        active: Boolean,
        allowedAppMode: StaffAllowedAppMode,
        maxStaffAccounts: Int,
        canExportBackup: Boolean,
        canUseCalculator: Boolean,
        suspendReason: String,
        adminTag: String
    ) -> Unit
) {
    val isEdit = initial != null
    var email by remember(initial) { mutableStateOf(initial?.email.orEmpty()) }
    var displayName by remember(initial) { mutableStateOf(initial?.displayName.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var phone by remember(initial) { mutableStateOf(initial?.phone.orEmpty()) }
    var adminTag by remember(initial) { mutableStateOf(initial?.adminTag.orEmpty()) }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var durationText by remember(initial) {
        val rem = initial?.remainingDaysCeil()?.takeIf { it > 0 } ?: (initial?.durationDays ?: 30)
        mutableStateOf(rem.toString())
    }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }
    var suspendReason by remember(initial) { mutableStateOf(initial?.suspendReason.orEmpty()) }
    var allowedMode by remember(initial) { mutableStateOf(initial?.allowedAppModeEnum() ?: StaffAllowedAppMode.BOTH) }
    var maxStaffText by remember(initial) { mutableStateOf((initial?.maxStaffAccounts ?: 0).toString()) }
    var canExportBackup by remember(initial) { mutableStateOf(initial?.canExportBackup ?: true) }
    var canUseCalculator by remember(initial) { mutableStateOf(initial?.canUseCalculator ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val quickTags = listOf("VIP", "Cabang", "Trial", "Prioritas", "Menunggak")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEdit) "Edit Kontrol Super User" else "Tambah Super User Baru",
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
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = { Text("Email Google Super User") },
                    enabled = !isEdit,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; errorMsg = null },
                    label = { Text("Nama Toko / Pemilik") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (isEdit) "Sandi Baru (kosongkan jika tetap)" else "Sandi Login Super User") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Tampilkan sandi"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Nomor WA") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Masa Aktif (Hari)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Admin Tag
                OutlinedTextField(
                    value = adminTag,
                    onValueChange = { adminTag = it.take(40) },
                    label = { Text("Label / Tag Admin (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickTags.forEach { tag ->
                        FilterChip(
                            selected = adminTag.equals(tag, ignoreCase = true),
                            onClick = { adminTag = if (adminTag.equals(tag, ignoreCase = true)) "" else tag },
                            label = { Text(tag) }
                        )
                    }
                }

                HorizontalDivider()
                Text(
                    text = "Kendali Akses & Fitur Super User",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                // Allowed App Mode
                Text(
                    text = "Mode Aplikasi yang Diizinkan:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StaffAllowedAppMode.entries.forEach { mode ->
                        FilterChip(
                            selected = allowedMode == mode,
                            onClick = { allowedMode = mode },
                            label = { Text(mode.labelId) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Staff Account Quota
                OutlinedTextField(
                    value = maxStaffText,
                    onValueChange = { maxStaffText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Kuota Maks Akun Staf (0 = Bebas / Tanpa Batas)") },
                    supportingText = { Text("Membatasi jumlah akun User & Kolektor yang bisa dibuat Super User ini.") },
                    leadingIcon = { Icon(Icons.Rounded.Group, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                // Feature switches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Izinkan Export & Backup Data", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = canExportBackup, onCheckedChange = { canExportBackup = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Izinkan Kalkulator Kredit", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(checked = canUseCalculator, onCheckedChange = { canUseCalculator = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (active) "Status Akun: AKTIF" else "Status Akun: DIBLOKIR",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) LedgerTokens.InflowGreen else LedgerTokens.OutflowRed
                    )
                    Switch(checked = active, onCheckedChange = { active = it })
                }

                if (!active) {
                    OutlinedTextField(
                        value = suspendReason,
                        onValueChange = { suspendReason = it.take(200) },
                        label = { Text("Alasan Blokir (tampil di layar login Super User)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(200) },
                    label = { Text("Catatan Internal Super Admin") },
                    modifier = Modifier.fillMaxWidth()
                )

                errorMsg?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanEmail = email.trim().lowercase()
                    if (!cleanEmail.contains("@") || cleanEmail.length < 5) {
                        errorMsg = "Email Google tidak valid."
                        return@Button
                    }
                    if (StaffAuthConstants.isMasterGoogleAccount(cleanEmail)) {
                        errorMsg = "Akun Admin Utama sudah aktif permanen."
                        return@Button
                    }
                    val days = (durationText.toIntOrNull() ?: 30).coerceIn(1, 3650)
                    val now = System.currentTimeMillis()
                    val expiryMillis = now + days.toLong() * StaffAuthConstants.MILLIS_PER_DAY
                    val maxStaff = (maxStaffText.toIntOrNull() ?: 0).coerceIn(0, 500)
                    onSave(
                        cleanEmail,
                        displayName.trim().ifEmpty { cleanEmail.substringBefore("@") },
                        password.trim(),
                        initial?.passwordHash.orEmpty(),
                        phone.trim(),
                        notes.trim(),
                        days,
                        expiryMillis,
                        active,
                        allowedMode,
                        maxStaff,
                        canExportBackup,
                        canUseCalculator,
                        suspendReason.trim(),
                        adminTag.trim()
                    )
                },
                modifier = Modifier.testTag("super_admin_save_license_button")
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun AdjustSuperUserTimeDialog(
    license: SuperUserLicense,
    onDismiss: () -> Unit,
    onDeltaDays: (Int) -> Unit,
    onSetExactDays: (Int) -> Unit,
    onForceExpire: () -> Unit
) {
    var exactDaysText by remember { mutableStateOf("30") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Atur Masa Aktif • ${license.displayName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Berakhir saat ini: ${FormatUtils.formatDateTime(license.expiresAtMillis)} (sisa ${license.remainingDaysCeil()} hari)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Tambah / Kurangi Cepat:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(onClick = { onDeltaDays(7) }, modifier = Modifier.weight(1f)) { Text("+7 Hr") }
                    FilledTonalButton(onClick = { onDeltaDays(30) }, modifier = Modifier.weight(1f)) { Text("+30 Hr") }
                    FilledTonalButton(onClick = { onDeltaDays(90) }, modifier = Modifier.weight(1f)) { Text("+90 Hr") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(onClick = { onDeltaDays(-1) }, modifier = Modifier.weight(1f)) { Text("-1 Hr") }
                    OutlinedButton(onClick = { onDeltaDays(-7) }, modifier = Modifier.weight(1f)) { Text("-7 Hr") }
                    OutlinedButton(onClick = { onDeltaDays(-30) }, modifier = Modifier.weight(1f)) { Text("-30 Hr") }
                }
                HorizontalDivider()
                Text("Atur Tepat dari Hari Ini:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = exactDaysText,
                        onValueChange = { exactDaysText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Jumlah Hari") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val d = (exactDaysText.toIntOrNull() ?: 30).coerceIn(1, 3650)
                            onSetExactDays(d)
                        }
                    ) {
                        Text("Terapkan")
                    }
                }
                HorizontalDivider()
                OutlinedButton(
                    onClick = onForceExpire,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.TimerOff, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Akhiri Masa Aktif Sekarang (Kunci Sesi)")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun ResetSuperUserPasswordDialog(
    license: SuperUserLicense,
    onDismiss: () -> Unit,
    onConfirmReset: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var newPassword by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Sandi Super User", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Atur ulang sandi login untuk ${license.displayName} (${license.email}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; err = null },
                    label = { Text("Sandi Baru (min 4 karakter)") },
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle visibility"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789"
                            newPassword = (1..8).map { chars.random() }.joinToString("")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Buat Acak")
                    }
                    OutlinedButton(
                        onClick = {
                            if (newPassword.isNotBlank()) {
                                clipboard.setText(AnnotatedString(newPassword))
                                Toast.makeText(context, "Sandi disalin", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = newPassword.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Salin")
                    }
                }
                err?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newPassword.trim().length < 4) {
                        err = "Sandi minimal 4 karakter."
                        return@Button
                    }
                    onConfirmReset(newPassword.trim())
                }
            ) {
                Text("Simpan Sandi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun SuspendSuperUserWithReasonDialog(
    license: SuperUserLicense,
    onDismiss: () -> Unit,
    onConfirmSuspend: (String) -> Unit
) {
    var reason by remember { mutableStateOf("Masa sewa belum diperpanjang") }
    val presets = listOf(
        "Masa sewa belum diperpanjang",
        "Verifikasi pembayaran tertunda",
        "Pelanggaran ketentuan penggunaan",
        "Permintaan penangguhan sementara"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Blokir / Nonaktifkan Super User", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sesi ${license.displayName} (${license.email}) akan langsung dikunci dan alasan berikut ditampilkan di layar loginnya:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                presets.forEach { preset ->
                    FilterChip(
                        selected = reason == preset,
                        onClick = { reason = preset },
                        label = { Text(preset) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(200) },
                    label = { Text("Alasan Blokir Kustom") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmSuspend(reason.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Blokir Sekarang")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun BulkExtendSuperUsersDialog(
    totalCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (addDays: Int, includeExpired: Boolean) -> Unit
) {
    var addDays by remember { mutableIntStateOf(7) }
    var customText by remember { mutableStateOf("7") }
    var includeExpired by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Perpanjang Massal Super User", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Tambahkan bonus/perpanjangan masa aktif sekaligus untuk Super User aktif ($totalCount total terdaftar).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(3, 7, 14, 30).forEach { d ->
                        FilterChip(
                            selected = addDays == d,
                            onClick = { addDays = d; customText = d.toString() },
                            label = { Text("+$d Hr") }
                        )
                    }
                }
                OutlinedTextField(
                    value = customText,
                    onValueChange = {
                        customText = it.filter { ch -> ch.isDigit() }.take(4)
                        addDays = (customText.toIntOrNull() ?: 7).coerceIn(1, 3650)
                    },
                    label = { Text("Jumlah Hari Ditambahkan") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sertakan akun aktif yang sudah habis",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = includeExpired, onCheckedChange = { includeExpired = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(addDays.coerceIn(1, 3650), includeExpired) }) {
                Text("Terapkan Massal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
