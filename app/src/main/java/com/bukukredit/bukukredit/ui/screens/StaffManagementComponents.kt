package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.text.style.TextOverflow
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.StaffAccount
import com.bukukredit.bukukredit.data.model.StaffAllowedAppMode
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap

@Composable
fun DirectStaffManagementCard(
    data: LedgerWorkspaceData,
    onSaveStaffAccount: (
        accountId: String?,
        username: String,
        googleEmail: String,
        passwordPlain: String,
        existingPasswordHash: String,
        displayName: String,
        role: WorkspaceRole,
        phone: String,
        ktpNumber: String,
        address: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        active: Boolean,
        canCreateCustomer: Boolean,
        canEditCustomer: Boolean,
        canCreateProduct: Boolean,
        canCreateCredit: Boolean,
        canEditAgreement: Boolean,
        canCancelPayment: Boolean,
        canViewReports: Boolean,
        canExportBackup: Boolean,
        canAddCollector: Boolean,
        allowedAppMode: StaffAllowedAppMode,
        parentOverride: String?,
        regionCode: String,
        allowedRegionCodes: List<String>,
        syncExistingDataToRegion: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteStaffAccount: (String) -> Unit,
    onOpenRegionAssignment: () -> Unit = {},
    onOpenManageRegions: () -> Unit = {}
) {
    val isSuperUser = data.currentRole == WorkspaceRole.SUPER_USER
    val isUserCanAddCollector = data.currentRole == WorkspaceRole.USER && data.permissions.canAddCollector
    if (!isSuperUser && !isUserCanAddCollector) return

    var createInitialRole by remember { mutableStateOf<WorkspaceRole?>(null) }
    var editingAccount by remember { mutableStateOf<StaffAccount?>(null) }
    var viewingAccount by remember { mutableStateOf<StaffAccount?>(null) }
    var deletingAccount by remember { mutableStateOf<StaffAccount?>(null) }
    var filterRegionCode by remember { mutableStateOf<String?>(null) }

    val availableUsersForParent = remember(data.allStaffAccounts) {
        data.allStaffAccounts.filter { it.roleEnum() == WorkspaceRole.USER }
    }
    val displayedStaffAccounts = remember(data.visibleStaffAccounts, filterRegionCode, isSuperUser) {
        if (!isSuperUser || filterRegionCode == null) {
            data.visibleStaffAccounts
        } else if (filterRegionCode == RegionCatalog.UNASSIGNED_CODE) {
            data.visibleStaffAccounts.filter { it.effectiveAllowedRegionCodes().isEmpty() }
        } else {
            data.visibleStaffAccounts.filter { it.hasRegionAccess(filterRegionCode) }
        }
    }

    val staffCount = data.visibleStaffAccounts.size
    CollapsibleSettingsDropdownCard(
        title = if (isSuperUser) "Akun User & Kolektor" else "Kolektor Saya",
        subtitle = if (isSuperUser) {
            if (staffCount > 0) "$staffCount akun terdaftar • Kelola akses, wilayah & login Google"
            else "Daftarkan akun Google User & Kolektor beserta wilayah & akses"
        } else {
            if (staffCount > 0) "$staffCount kolektor aktif khusus data Anda"
            else "Tambahkan & kelola kolektor khusus data Anda"
        },
        icon = Icons.Rounded.Groups,
        badgeText = "$staffCount akun",
        headerTestTag = "settings_dropdown_staff_management"
    ) {
            Text(
                text = if (isSuperUser) {
                    "Daftarkan akun Google User & Kolektor beserta User ID, Password, Wilayah & Akses — saat login Google hanya muncul form sesuai perannya."
                } else {
                    "Tambahkan & kelola kolektor khusus data Anda — data kolektor Anda tidak bisa dilihat User lain."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isSuperUser) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { createInitialRole = WorkspaceRole.USER },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_direct_user_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah User", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { createInitialRole = WorkspaceRole.COLEKTOR },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_direct_collector_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah Kolektor", maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenManageRegions,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("staff_card_manage_regions_button")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kelola Wilayah", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenRegionAssignment,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("staff_card_assign_region_data_button")
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bagi Data", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (data.visibleStaffAccounts.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = filterRegionCode == null,
                            onClick = { filterRegionCode = null },
                            label = { Text("Semua (${data.visibleStaffAccounts.size})") },
                            modifier = Modifier.testTag("staff_region_filter_all")
                        )
                        data.availableRegions.forEach { reg ->
                            val code = reg.effectiveCode()
                            val count = data.visibleStaffAccounts.count { it.hasRegionAccess(code) }
                            FilterChip(
                                selected = filterRegionCode != null && filterRegionCode.equals(code, ignoreCase = true),
                                onClick = { filterRegionCode = code },
                                label = { Text("${reg.displayName()} ($count)") },
                                modifier = Modifier.testTag("staff_region_filter_${code.lowercase()}")
                            )
                        }
                        val unassignedCount = data.visibleStaffAccounts.count {
                            it.effectiveAllowedRegionCodes().isEmpty()
                        }
                        if (unassignedCount > 0) {
                            FilterChip(
                                selected = filterRegionCode == RegionCatalog.UNASSIGNED_CODE,
                                onClick = { filterRegionCode = RegionCatalog.UNASSIGNED_CODE },
                                label = { Text("Belum Diatur ($unassignedCount)") },
                                modifier = Modifier.testTag("staff_region_filter_unassigned")
                            )
                        }
                    }
                }
            } else {
                Button(
                    onClick = { createInitialRole = WorkspaceRole.COLEKTOR },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_direct_staff_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tambah Kolektor Saya")
                }
            }

            if (displayedStaffAccounts.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isSuperUser && filterRegionCode != null) {
                            "Belum ada akun User atau Kolektor pada ${RegionCatalog.labelForCode(data.availableRegions, filterRegionCode)}."
                        } else if (isSuperUser) {
                            "Belum ada akun User atau Kolektor. Tekan Tambah User atau Tambah Kolektor di atas untuk menambahkan langsung lengkap dengan Nama Pengguna, Password, Foto Wajah, Foto KTP, Alamat, Nomor HP, Pembagian Wilayah, dan pengaturan akses."
                        } else {
                            "Belum ada kolektor yang Anda tambahkan."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                displayedStaffAccounts.forEach { acc ->
                    val role = acc.roleEnum()
                    val parentName = if (role == WorkspaceRole.COLEKTOR) {
                        availableUsersForParent.find { it.id == acc.parentAccountId }?.displayName
                            ?: if (acc.parentAccountId == "SUPER_USER") "Super User" else "User"
                    } else null
                    val faceBmp = rememberDecodedImageBitmap(acc.facePhotoBase64)

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewingAccount = acc }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                if (faceBmp != null) {
                                    Image(
                                        bitmap = faceBmp,
                                        contentDescription = "Foto ${acc.displayName}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (role == WorkspaceRole.USER) Icons.Rounded.Person else Icons.Rounded.Badge,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = acc.displayName.ifBlank { acc.username },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        color = if (acc.active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (acc.active) role.labelId else "Nonaktif",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (acc.active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    val staffMode = acc.allowedAppModeEnum()
                                    Surface(
                                        color = when (staffMode) {
                                            StaffAllowedAppMode.HUTANG_PIUTANG -> MaterialTheme.colorScheme.tertiaryContainer
                                            StaffAllowedAppMode.BOTH -> MaterialTheme.colorScheme.secondaryContainer
                                            StaffAllowedAppMode.KREDIT -> MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = staffMode.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (staffMode) {
                                                StaffAllowedAppMode.HUTANG_PIUTANG -> MaterialTheme.colorScheme.onTertiaryContainer
                                                StaffAllowedAppMode.BOTH -> MaterialTheme.colorScheme.onSecondaryContainer
                                                StaffAllowedAppMode.KREDIT -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "ID: ${acc.username} • ${acc.phone.ifBlank { "Tanpa HP" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (acc.googleEmail.isNotBlank()) {
                                    Text(
                                        text = "Google: ${acc.googleEmail}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (acc.address.isNotBlank()) {
                                    Text(
                                        text = acc.address,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 3.dp)
                                ) {
                                    StaffRegionBadgesRow(
                                        regionCodes = acc.effectiveAllowedRegionCodes(),
                                        regions = data.availableRegions,
                                        compact = true,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    val docBadge = buildList {
                                        if (acc.facePhotoBase64.isNotBlank()) add("Wajah ✓")
                                        if (acc.ktpPhotoBase64.isNotBlank()) add("KTP ✓")
                                    }.joinToString(" • ")
                                    if (docBadge.isNotBlank()) {
                                        Text(
                                            text = docBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (parentName != null && isSuperUser) {
                                    Text(
                                        text = "Di bawah: $parentName",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { editingAccount = acc },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("edit_staff_${acc.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit ${acc.displayName}"
                                )
                            }
                            if (isSuperUser || (isUserCanAddCollector && role == WorkspaceRole.COLEKTOR)) {
                                IconButton(
                                    onClick = { deletingAccount = acc },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("delete_staff_${acc.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus ${acc.displayName}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
            }
        }
    }

    if (viewingAccount != null) {
        val target = viewingAccount!!
        val faceBmp = rememberDecodedImageBitmap(target.facePhotoBase64)
        val ktpBmp = rememberDecodedImageBitmap(target.ktpPhotoBase64)
        AlertDialog(
            onDismissRequest = { viewingAccount = null },
            title = { Text("${target.displayName.ifBlank { target.username }} (${target.roleEnum().labelId})") },
            text = {
                val dialogScrollState = rememberScrollState()
                BindScrollPerformanceGate(dialogScrollState)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(dialogScrollState),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Nama Pengguna (User ID): ${target.username}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    if (target.googleEmail.isNotBlank()) {
                        Text("Email Google Terdaftar: ${target.googleEmail}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("Nomor HP: ${target.phone.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    if (target.ktpNumber.isNotBlank()) {
                        Text("Nomor KTP: ${target.ktpNumber}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Alamat: ${target.address.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val allowedCount = target.effectiveAllowedRegionCodes().size
                        Text(
                            text = if (allowedCount > 1) "Wilayah Data ($allowedCount Wilayah):" else "Wilayah Data:",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        StaffRegionBadgesRow(
                            regionCodes = target.effectiveAllowedRegionCodes(),
                            regions = data.availableRegions,
                            compact = false
                        )
                    }
                    Text("Mode Aplikasi: ${target.allowedAppModeEnum().labelId}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    Text("Status: ${if (target.active) "Aktif" else "Nonaktif"}", style = MaterialTheme.typography.bodySmall)

                    HorizontalDivider()
                    Text("Foto Wajah", style = MaterialTheme.typography.labelLarge)
                    if (faceBmp != null) {
                        Image(
                            bitmap = faceBmp,
                            contentDescription = "Foto wajah ${target.displayName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Text("Belum ada foto wajah", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Text("Foto KTP", style = MaterialTheme.typography.labelLarge)
                    if (ktpBmp != null) {
                        Image(
                            bitmap = ktpBmp,
                            contentDescription = "Foto KTP ${target.displayName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Text("Belum ada foto KTP", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val acc = target
                        viewingAccount = null
                        editingAccount = acc
                    }
                ) {
                    Text("Edit Akun & Akses")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewingAccount = null }) { Text("Tutup") }
            }
        )
    }

    if (createInitialRole != null || editingAccount != null) {
        val defaultModeForNew = if (data.appMode == AppOperatingMode.HUTANG_PIUTANG) {
            StaffAllowedAppMode.HUTANG_PIUTANG
        } else {
            StaffAllowedAppMode.KREDIT
        }
        StaffAccountFormDialog(
            existing = editingAccount,
            initialRole = createInitialRole ?: editingAccount?.roleEnum() ?: WorkspaceRole.USER,
            defaultAllowedAppMode = defaultModeForNew,
            isSuperUser = isSuperUser,
            availableUsersForParent = availableUsersForParent,
            availableRegions = data.availableRegions,
            onOpenManageRegions = onOpenManageRegions,
            onDismiss = {
                createInitialRole = null
                editingAccount = null
            },
            onSave = { username, googleEmail, pwd, name, role, phone, ktp, addr, face, ktpPhoto, active,
                       pCreateCust, pEditCust, pCreateProd, pCreateCred, pEditAgr, pCancelPay,
                       pViewRep, pExportBak, pAddColl, allowedMode, parentId, regionCode, allowedRegionCodes, syncExisting ->
                onSaveStaffAccount(
                    editingAccount?.id,
                    username,
                    googleEmail,
                    pwd,
                    editingAccount?.passwordHash.orEmpty(),
                    name,
                    role,
                    phone,
                    ktp,
                    addr,
                    face,
                    ktpPhoto,
                    active,
                    pCreateCust,
                    pEditCust,
                    pCreateProd,
                    pCreateCred,
                    pEditAgr,
                    pCancelPay,
                    pViewRep,
                    pExportBak,
                    pAddColl,
                    allowedMode,
                    parentId,
                    regionCode,
                    allowedRegionCodes,
                    syncExisting
                ) {
                    createInitialRole = null
                    editingAccount = null
                }
            }
        )
    }

    if (deletingAccount != null) {
        val target = deletingAccount!!
        AlertDialog(
            onDismissRequest = { deletingAccount = null },
            title = { Text("Hapus Akun ${target.displayName}?") },
            text = {
                Text("Akun dengan User ID \"${target.username}\" tidak akan bisa masuk lagi ke aplikasi.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStaffAccount(target.id)
                        deletingAccount = null
                    }
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingAccount = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun StaffAccountFormDialog(
    existing: StaffAccount?,
    initialRole: WorkspaceRole,
    defaultAllowedAppMode: StaffAllowedAppMode,
    isSuperUser: Boolean,
    availableUsersForParent: List<StaffAccount>,
    availableRegions: List<RegionItem>,
    onOpenManageRegions: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        username: String,
        googleEmail: String,
        passwordPlain: String,
        displayName: String,
        role: WorkspaceRole,
        phone: String,
        ktpNumber: String,
        address: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        active: Boolean,
        canCreateCustomer: Boolean,
        canEditCustomer: Boolean,
        canCreateProduct: Boolean,
        canCreateCredit: Boolean,
        canEditAgreement: Boolean,
        canCancelPayment: Boolean,
        canViewReports: Boolean,
        canExportBackup: Boolean,
        canAddCollector: Boolean,
        allowedAppMode: StaffAllowedAppMode,
        parentOverride: String?,
        regionCode: String,
        allowedRegionCodes: List<String>,
        syncExistingDataToRegion: Boolean
    ) -> Unit
) {
    var role by remember(existing, initialRole) {
        mutableStateOf(
            when {
                !isSuperUser -> WorkspaceRole.COLEKTOR
                existing != null -> existing.roleEnum()
                else -> initialRole
            }
        )
    }
    var username by remember(existing) { mutableStateOf(existing?.username.orEmpty()) }
    var googleEmail by remember(existing) { mutableStateOf(existing?.googleEmail.orEmpty()) }
    var password by remember(existing) { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var displayName by remember(existing) { mutableStateOf(existing?.displayName.orEmpty()) }
    var phone by remember(existing) { mutableStateOf(existing?.phone.orEmpty()) }
    var ktpNumber by remember(existing) { mutableStateOf(existing?.ktpNumber.orEmpty()) }
    var address by remember(existing) { mutableStateOf(existing?.address.orEmpty()) }
    var facePhoto by remember(existing) { mutableStateOf(existing?.facePhotoBase64.orEmpty()) }
    var ktpPhoto by remember(existing) { mutableStateOf(existing?.ktpPhotoBase64.orEmpty()) }
    var active by remember(existing) { mutableStateOf(existing?.active ?: true) }
    var selectedParentId by remember(existing) { mutableStateOf(existing?.parentAccountId?.ifBlank { "SUPER_USER" } ?: "SUPER_USER") }
    var allowedAppMode by remember(existing, defaultAllowedAppMode) {
        mutableStateOf(existing?.allowedAppModeEnum() ?: defaultAllowedAppMode)
    }
    var selectedRegionCodes by remember(existing) {
        mutableStateOf(existing?.effectiveAllowedRegionCodes().orEmpty())
    }
    var syncExistingDataToRegion by remember(existing) { mutableStateOf(true) }

    // Granular permissions (editable ONLY by Super User)
    var canCreateCustomer by remember(existing) { mutableStateOf(existing?.canCreateCustomer ?: true) }
    var canEditCustomer by remember(existing) { mutableStateOf(existing?.canEditCustomer ?: true) }
    var canCreateProduct by remember(existing) { mutableStateOf(existing?.canCreateProduct ?: true) }
    var canCreateCredit by remember(existing) { mutableStateOf(existing?.canCreateCredit ?: true) }
    var canEditAgreement by remember(existing) { mutableStateOf(existing?.canEditAgreement ?: true) }
    var canCancelPayment by remember(existing) { mutableStateOf(existing?.canCancelPayment ?: true) }
    var canViewReports by remember(existing) { mutableStateOf(existing?.canViewReports ?: true) }
    var canExportBackup by remember(existing) { mutableStateOf(existing?.canExportBackup ?: true) }
    var canAddCollector by remember(existing) { mutableStateOf(existing?.canAddCollector ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) {
                    if (isSuperUser) "Tambah Akun ${role.labelId} Langsung" else "Tambah Kolektor Baru"
                } else {
                    "Edit Akun & Akses: ${existing.displayName.ifBlank { existing.username }}"
                }
            )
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
                if (isSuperUser) {
                    Text("Peran Akun", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = role == WorkspaceRole.USER,
                            onClick = { role = WorkspaceRole.USER },
                            label = { Text("User") }
                        )
                        FilterChip(
                            selected = role == WorkspaceRole.COLEKTOR,
                            onClick = { role = WorkspaceRole.COLEKTOR },
                            label = { Text("Kolektor") }
                        )
                    }

                    if (role == WorkspaceRole.COLEKTOR && availableUsersForParent.isNotEmpty()) {
                        Text("Kolektor Milik Data:", style = MaterialTheme.typography.labelMedium)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FilterChip(
                                selected = selectedParentId == "SUPER_USER",
                                onClick = { selectedParentId = "SUPER_USER" },
                                label = { Text("Data Super User") }
                            )
                            availableUsersForParent.forEach { u ->
                                FilterChip(
                                    selected = selectedParentId == u.id,
                                    onClick = { selectedParentId = u.id },
                                    label = { Text("User: ${u.displayName} (${u.username})") }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = googleEmail,
                    onValueChange = { googleEmail = it; errorMsg = null },
                    label = {
                        Text(
                            if (isSuperUser) "Email Akun Google ${role.labelId} *"
                            else "Email Akun Google Kolektor (opsional)"
                        )
                    },
                    placeholder = { Text("contoh: nama@gmail.com") },
                    supportingText = {
                        Text(
                            if (isSuperUser) {
                                "Saat login dengan email Google ini, aplikasi otomatis menampilkan khusus form login ${role.labelId}."
                            } else {
                                "Email Google kolektor untuk pengikatan perangkat"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_google_email_input")
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; errorMsg = null },
                    label = { Text("Nama Pengguna (User ID) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_username_input")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = { Text(if (existing == null) "Password *" else "Password Baru (opsional)") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Tampilkan sandi"
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_password_input")
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; errorMsg = null },
                    label = { Text("Nama Lengkap (opsional)") },
                    placeholder = { Text("Otomatis ikuti Nama Pengguna jika kosong") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_displayname_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text("Nomor HP / WhatsApp *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_phone_input")
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it; errorMsg = null },
                    label = { Text("Alamat Lengkap *") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("staff_address_input")
                )

                OutlinedTextField(
                    value = ktpNumber,
                    onValueChange = { ktpNumber = it.filter { ch -> ch.isDigit() || ch == '-' }.take(24) },
                    label = { Text("Nomor KTP (opsional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("staff_ktp_input")
                )

                StandalonePhotoPickerCard(
                    title = "Foto Wajah",
                    icon = Icons.Rounded.Face,
                    base64 = facePhoto,
                    testTagPrefix = "staff_face",
                    maxDimensionPx = 640,
                    maxBase64Chars = 220_000,
                    onPhotoChanged = { facePhoto = it }
                )

                StandalonePhotoPickerCard(
                    title = "Foto KTP",
                    icon = Icons.Rounded.Badge,
                    base64 = ktpPhoto,
                    testTagPrefix = "staff_ktp",
                    maxDimensionPx = 840,
                    maxBase64Chars = 240_000,
                    onPhotoChanged = { ktpPhoto = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Status Akun Aktif", style = MaterialTheme.typography.labelLarge)
                    Switch(checked = active, onCheckedChange = { active = it })
                }

                // Deep permission, Dynamic Wilayah Division & App Mode controls ONLY for Super User
                if (isSuperUser) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pembagian Wilayah Data", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = onOpenManageRegions,
                            modifier = Modifier.testTag("staff_form_manage_regions_button")
                        ) {
                            Text("Kelola Wilayah", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    MultiRegionSelectorSection(
                        selectedRegionCodes = selectedRegionCodes,
                        availableRegions = availableRegions,
                        onSelectionChanged = { selectedRegionCodes = it },
                        title = "Pilih Wilayah Akses ${role.labelId} (Bisa Lebih Dari 1)",
                        subtitle = "Akun ${role.labelId} hanya bisa melihat & mengelola data pada wilayah yang dicentang di bawah ini.",
                        testTagPrefix = "staff_region"
                    )
                    if (existing != null && selectedRegionCodes.isNotEmpty()) {
                        val primaryRegionCode = selectedRegionCodes.first()
                        val primaryRegionLabel = RegionCatalog.labelForCode(availableRegions, primaryRegionCode)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pindahkan data lama di luar izin ke $primaryRegionLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Data milik akun ini yang belum masuk wilayah terpilih akan dipindahkan ke $primaryRegionLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = syncExistingDataToRegion,
                                onCheckedChange = { syncExistingDataToRegion = it },
                                modifier = Modifier.testTag("staff_region_sync_existing_switch")
                            )
                        }
                    }

                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mode Aplikasi (${role.labelId})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Atur apakah akun ${role.labelId} ini hanya memakai Mode Kredit, Mode Hutang Piutang, atau boleh beralih keduanya.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StaffAllowedAppMode.entries.forEach { option ->
                            FilterChip(
                                selected = allowedAppMode == option,
                                onClick = { allowedAppMode = option },
                                label = { Text(option.labelId) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("staff_mode_${option.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Akses Pengguna Mendalam", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    if (role == WorkspaceRole.USER) {
                        PermissionCheckRow("Tambah pelanggan / debitur baru", canCreateCustomer) { canCreateCustomer = it }
                        PermissionCheckRow("Ubah data pelanggan / debitur", canEditCustomer) { canEditCustomer = it }
                        PermissionCheckRow("Kelola katalog barang / paket pinjaman", canCreateProduct) { canCreateProduct = it }
                        PermissionCheckRow("Catat kontrak kredit / hutang baru", canCreateCredit) { canCreateCredit = it }
                        PermissionCheckRow("Edit naskah perjanjian", canEditAgreement) { canEditAgreement = it }
                        PermissionCheckRow("Batalkan pembayaran cicilan / angsuran", canCancelPayment) { canCancelPayment = it }
                        PermissionCheckRow("Lihat laporan arus kas", canViewReports) { canViewReports = it }
                        PermissionCheckRow("Ekspor / backup data", canExportBackup) { canExportBackup = it }
                        PermissionCheckRow("Tambah kolektor sendiri", canAddCollector) { canAddCollector = it }
                    } else {
                        PermissionCheckRow("Lihat laporan penagihan", canViewReports) { canViewReports = it }
                        Text(
                            text = "Kolektor hanya dapat mencatat penagihan cicilan/angsuran dan cetak struk sesuai Mode Aplikasi yang dipilih Super User di atas.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanUser = username.trim()
                    val cleanEmail = googleEmail.trim().lowercase()
                    val cleanName = displayName.trim().ifBlank { cleanUser }
                    val cleanPhone = phone.trim()
                    val cleanAddress = address.trim()
                    when {
                        isSuperUser && (cleanEmail.isEmpty() || !cleanEmail.contains("@") || !cleanEmail.contains(".")) ->
                            errorMsg = "Email akun Google wajib diisi dengan format yang valid."
                        !isSuperUser && cleanEmail.isNotEmpty() && (!cleanEmail.contains("@") || !cleanEmail.contains(".")) ->
                            errorMsg = "Format email Google tidak valid."
                        cleanUser.length < 3 -> errorMsg = "Nama Pengguna minimal 3 karakter."
                        existing == null && password.length < 4 -> errorMsg = "Password minimal 4 karakter."
                        cleanPhone.isEmpty() -> errorMsg = "Nomor HP wajib diisi."
                        cleanAddress.isEmpty() -> errorMsg = "Alamat wajib diisi."
                        else -> onSave(
                            cleanUser,
                            cleanEmail,
                            password,
                            cleanName,
                            role,
                            cleanPhone,
                            ktpNumber.trim(),
                            cleanAddress,
                            facePhoto,
                            ktpPhoto,
                            active,
                            canCreateCustomer,
                            canEditCustomer,
                            canCreateProduct,
                            canCreateCredit,
                            canEditAgreement,
                            canCancelPayment,
                            canViewReports,
                            canExportBackup,
                            canAddCollector,
                            allowedAppMode,
                            if (role == WorkspaceRole.COLEKTOR && isSuperUser) selectedParentId else null,
                            if (isSuperUser) selectedRegionCodes.firstOrNull().orEmpty() else RegionCatalog.UNASSIGNED_CODE,
                            if (isSuperUser) selectedRegionCodes else emptyList(),
                            if (isSuperUser && existing != null) syncExistingDataToRegion else false
                        )
                    }
                },
                modifier = Modifier.testTag("save_staff_account_button")
            ) {
                Text("Simpan Akun")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun PermissionCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun EditOwnAccountDialog(
    data: LedgerWorkspaceData,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        phone: String,
        ktpNumber: String,
        address: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        newPasswordPlain: String?,
        onDone: () -> Unit
    ) -> Unit
) {
    val isSuper = data.currentRole == WorkspaceRole.SUPER_USER
    val staff = data.activeStaffAccount
    val prof = data.profile

    var displayName by remember {
        mutableStateOf(
            if (isSuper) prof?.displayName.orEmpty().ifBlank { "Super User" }
            else staff?.displayName.orEmpty()
        )
    }
    var phone by remember {
        mutableStateOf(if (isSuper) prof?.superUserPhone.orEmpty() else staff?.phone.orEmpty())
    }
    var ktpNumber by remember {
        mutableStateOf(if (isSuper) prof?.superUserKtpNumber.orEmpty() else staff?.ktpNumber.orEmpty())
    }
    var address by remember {
        mutableStateOf(if (isSuper) prof?.superUserAddress.orEmpty() else staff?.address.orEmpty())
    }
    var facePhoto by remember {
        mutableStateOf(if (isSuper) prof?.superUserFacePhotoBase64.orEmpty() else staff?.facePhotoBase64.orEmpty())
    }
    var ktpPhoto by remember {
        mutableStateOf(if (isSuper) prof?.superUserKtpPhotoBase64.orEmpty() else staff?.ktpPhotoBase64.orEmpty())
    }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPwd by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Akun Saya (${data.currentRole.labelId})") },
        text = {
            val dialogScrollState = rememberScrollState()
            BindScrollPerformanceGate(dialogScrollState)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(dialogScrollState),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isSuper) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val assignedCount = data.activeAllowedRegionCodes.size
                            Text(
                                text = if (assignedCount > 1) {
                                    "Wilayah Tugas ($assignedCount Wilayah — Diatur Super User)"
                                } else {
                                    "Wilayah Tugas (Diatur Super User)"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StaffRegionBadgesRow(
                                regionCodes = data.activeAllowedRegionCodes,
                                regions = data.availableRegions,
                                compact = false
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Nomor HP / WhatsApp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_own_phone_input")
                )
                OutlinedTextField(
                    value = ktpNumber,
                    onValueChange = { ktpNumber = it.filter { c -> c.isDigit() || c == '-' }.take(24) },
                    label = { Text("Nomor KTP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_own_ktp_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Alamat") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("edit_own_address_input")
                )

                StandalonePhotoPickerCard(
                    title = "Foto Wajah",
                    icon = Icons.Rounded.Face,
                    base64 = facePhoto,
                    testTagPrefix = "own_face",
                    maxDimensionPx = 640,
                    maxBase64Chars = 220_000,
                    onPhotoChanged = { facePhoto = it }
                )

                StandalonePhotoPickerCard(
                    title = "Foto KTP",
                    icon = Icons.Rounded.Badge,
                    base64 = ktpPhoto,
                    testTagPrefix = "own_ktp",
                    maxDimensionPx = 840,
                    maxBase64Chars = 240_000,
                    onPhotoChanged = { ktpPhoto = it }
                )

                HorizontalDivider()
                Text("Ganti Sandi (Kosongkan jika tidak ingin mengubah)", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; errorMsg = null },
                    label = { Text("Sandi Baru") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showPwd = !showPwd }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                if (showPwd) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Tampilkan sandi"
                            )
                        }
                    },
                    visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_own_password_input")
                )
                if (newPassword.isNotEmpty()) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it; errorMsg = null },
                        label = { Text("Konfirmasi Sandi Baru") },
                        visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newPassword.isNotEmpty() && newPassword.length < 4) {
                        errorMsg = "Sandi baru minimal 4 karakter."
                    } else if (newPassword.isNotEmpty() && newPassword != confirmPassword) {
                        errorMsg = "Konfirmasi sandi tidak cocok."
                    } else {
                        onSave(
                            displayName.trim(),
                            phone.trim(),
                            ktpNumber.trim(),
                            address.trim(),
                            facePhoto,
                            ktpPhoto,
                            newPassword.takeIf { it.isNotEmpty() }
                        ) {
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("save_own_account_button")
            ) {
                Text("Simpan Perubahan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
