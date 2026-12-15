package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditScore
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bukukredit.bukukredit.data.firebase.BukuKreditRepository
import com.bukukredit.bukukredit.data.firebase.CustomerPortalRepository
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CustomerPortalAccount
import com.bukukredit.bukukredit.data.model.CustomerPortalStatus
import com.bukukredit.bukukredit.data.model.CustomerProfileChangeRequest
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.OnlineApplicationStatus
import com.bukukredit.bukukredit.data.model.OnlineCreditApplication
import com.bukukredit.bukukredit.data.model.OnlineStoreCodeUtils
import com.bukukredit.bukukredit.data.model.OnlineStoreDirectoryEntry
import com.bukukredit.bukukredit.data.model.ProfileChangeRequestStatus
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import com.bukukredit.bukukredit.ui.theme.SmoothKeepAliveTabHost
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import kotlinx.coroutines.launch

private enum class StorePortalManageTab {
    APPS,
    BIODATA,
    CUSTOMERS,
    SETTINGS
}

@Composable
fun StoreOnlinePortalManagementDialog(
    data: LedgerWorkspaceData,
    calculatorRates: CalculatorRatePreferences = CalculatorRatePreferences(),
    portalRepository: CustomerPortalRepository,
    bukuKreditRepository: BukuKreditRepository,
    onSwitchAppMode: (AppOperatingMode) -> Unit = {},
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val workspaceId = data.activeWorkspaceId
    val isSuperUser = data.currentRole == WorkspaceRole.SUPER_USER
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Pengajuan, 1=Biodata, 2=Limit, 3=Pengaturan
    var storeConfig by remember(workspaceId) { mutableStateOf(data.onlineStoreDirectory) }
    var applications by remember { mutableStateOf<List<OnlineCreditApplication>>(emptyList()) }
    var profileChangeRequests by remember { mutableStateOf<List<CustomerProfileChangeRequest>>(emptyList()) }
    var portalAccounts by remember { mutableStateOf<List<CustomerPortalAccount>>(emptyList()) }
    var isBusy by remember { mutableStateOf(false) }

    var rejectTarget by remember { mutableStateOf<OnlineCreditApplication?>(null) }
    var rejectProfileChangeTarget by remember { mutableStateOf<CustomerProfileChangeRequest?>(null) }
    var deleteApplicationTarget by remember { mutableStateOf<OnlineCreditApplication?>(null) }
    var deleteProfileChangeTarget by remember { mutableStateOf<CustomerProfileChangeRequest?>(null) }
    var editLimitTarget by remember { mutableStateOf<CustomerPortalAccount?>(null) }
    var lastApprovedTarget by remember { mutableStateOf<Pair<String, AppOperatingMode>?>(null) }

    LaunchedEffect(data.onlineStoreDirectory) {
        if (data.onlineStoreDirectory != null) {
            storeConfig = data.onlineStoreDirectory
        }
    }

    LaunchedEffect(workspaceId) {
        launch {
            portalRepository.observeOwnStoreDirectory(workspaceId).collect { latest ->
                if (latest != null) {
                    storeConfig = latest
                }
            }
        }
        launch {
            portalRepository.observeWorkspaceOnlineApplications(workspaceId).collect { applications = it }
        }
        launch {
            portalRepository.observeWorkspaceProfileChangeRequests(workspaceId).collect { profileChangeRequests = it }
        }
        launch {
            portalRepository.observeWorkspacePortalAccounts(workspaceId).collect { portalAccounts = it }
        }
    }

    val pendingCount = remember(applications) {
        applications.count { it.statusEnum() == OnlineApplicationStatus.PENDING }
    }
    val pendingProfileChangeCount = remember(profileChangeRequests) {
        profileChangeRequests.count { it.statusEnum() == ProfileChangeRequestStatus.PENDING }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.92f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Portal Pengajuan Kredit & Hutang Online",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val headerStoreCode = storeConfig?.storeCode?.takeIf { it.isNotBlank() }
                                ?: data.activePortalStoreCode
                            Text(
                                text = if (storeConfig?.acceptingOnlineApplications == true) {
                                    "Aktif • Kode Toko: $headerStoreCode"
                                } else if (headerStoreCode.isNotBlank()) {
                                    "Kode Toko: $headerStoreCode • Belum dipublikasikan"
                                } else {
                                    "Belum dipublikasikan — aktifkan di tab Pengaturan"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (storeConfig?.acceptingOnlineApplications == true) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }

                // Segmented Tabs
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 4),
                        modifier = Modifier.testTag("store_portal_tab_apps")
                    ) {
                        Text(
                            text = if (pendingCount > 0) "Masuk ($pendingCount)" else "Masuk",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 4),
                        modifier = Modifier.testTag("store_portal_tab_biodata")
                    ) {
                        Text(
                            text = if (pendingProfileChangeCount > 0) "Biodata ($pendingProfileChangeCount)" else "Biodata",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(2, 4),
                        modifier = Modifier.testTag("store_portal_tab_customers")
                    ) {
                        Text(
                            text = "Limit (${portalAccounts.size})",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        shape = SegmentedButtonDefaults.itemShape(3, 4),
                        modifier = Modifier.testTag("store_portal_tab_settings")
                    ) {
                        Text(
                            text = "Atur",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()

                val approvedBanner = lastApprovedTarget
                if (approvedBanner != null) {
                    val (approvedName, targetMode) = approvedBanner
                    val modeLabel = if (targetMode == AppOperatingMode.HUTANG_PIUTANG) {
                        "Mode Hutang Piutang"
                    } else {
                        "Mode Kredit Barang"
                    }
                    val needsModeSwitch = data.appMode != targetMode && data.canSwitchAppMode
                    Surface(
                        color = LedgerTokens.InflowGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.45f)),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("store_portal_approved_mode_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = LedgerTokens.InflowGreen
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kontrak $approvedName masuk ke $modeLabel",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (targetMode == AppOperatingMode.HUTANG_PIUTANG) {
                                        "Data Debitur & Kontrak Pinjaman otomatis tersimpan di Mode Hutang Piutang."
                                    } else {
                                        "Data Pelanggan & Kontrak Kredit otomatis tersimpan di Mode Kredit Barang."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    if (needsModeSwitch) {
                                        onSwitchAppMode(targetMode)
                                    }
                                    lastApprovedTarget = null
                                    onDismiss()
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("store_portal_open_target_mode_button")
                            ) {
                                if (needsModeSwitch) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(if (needsModeSwitch) "Buka $modeLabel" else "Lihat", maxLines = 1)
                            }
                        }
                    }
                }

                val activeManageTab = StorePortalManageTab.entries.getOrElse(selectedTab) { StorePortalManageTab.APPS }
                SmoothKeepAliveTabHost(
                    currentTab = activeManageTab,
                    allTabs = StorePortalManageTab.entries,
                    onTabSelected = { tab ->
                        if (selectedTab != tab.ordinal) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedTab = tab.ordinal
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) { tab ->
                    when (tab) {
                        StorePortalManageTab.APPS -> StoreApplicationsInboxTab(
                            applications = applications,
                            activeAppMode = data.appMode,
                            isBusy = isBusy,
                            onApprove = { app ->
                                scope.launch {
                                    isBusy = true
                                    val ownerAccountId = if (isSuperUser) {
                                        StaffAuthConstants.SUPER_USER_ACCOUNT_ID
                                    } else {
                                        data.activeStaffAccount?.id.orEmpty()
                                    }
                                    val reviewerName = data.activeStaffAccount?.displayName
                                        ?: data.profile?.storeName?.ifBlank { "Admin Toko" }
                                        ?: "Admin Toko"
                                    val res = portalRepository.approveOnlineApplication(
                                        bukuKreditRepository = bukuKreditRepository,
                                        workspaceId = workspaceId,
                                        ownerAccountId = ownerAccountId,
                                        profile = data.profile,
                                        existingCustomers = data.allWorkspaceCustomersForSuperUser.ifEmpty { data.customers },
                                        existingProducts = data.allWorkspaceProductsForSuperUser.ifEmpty { data.products },
                                        application = app,
                                        reviewerName = reviewerName,
                                        reviewNote = if (app.isHutang()) {
                                            "Disetujui — kontrak pinjaman & surat hutang piutang aktif"
                                        } else {
                                            "Disetujui — kontrak & perjanjian aktif"
                                        },
                                        defaultLimitFallback = storeConfig?.defaultCustomerLimitRupiah ?: 3_000_000L,
                                        regionCode = data.defaultRegionCodeForNewEntry
                                    )
                                    isBusy = false
                                    res.onSuccess {
                                        val targetMode = if (app.isHutang()) {
                                            AppOperatingMode.HUTANG_PIUTANG
                                        } else {
                                            AppOperatingMode.KREDIT
                                        }
                                        lastApprovedTarget = app.applicantName to targetMode
                                        val modeText = if (targetMode == AppOperatingMode.HUTANG_PIUTANG) {
                                            "Mode Hutang Piutang"
                                        } else {
                                            "Mode Kredit Barang"
                                        }
                                        onMessage("Pengajuan ${app.applicantName} disetujui & masuk ke $modeText!")
                                    }.onFailure { err ->
                                        onMessage(err.localizedMessage ?: "Gagal menyetujui pengajuan")
                                    }
                                }
                            },
                            onReject = { app -> rejectTarget = app },
                            onDelete = { app -> deleteApplicationTarget = app }
                        )

                        StorePortalManageTab.BIODATA -> StoreProfileChangeHistoryTab(
                            requests = profileChangeRequests,
                            regions = data.availableRegions,
                            isBusy = isBusy,
                            onApprove = { req ->
                                scope.launch {
                                    isBusy = true
                                    val reviewerName = data.activeStaffAccount?.displayName
                                        ?: data.profile?.storeName?.ifBlank { "Admin Toko" }
                                        ?: "Admin Toko"
                                    val res = portalRepository.approveProfileChangeRequest(
                                        workspaceId = workspaceId,
                                        request = req,
                                        reviewerName = reviewerName
                                    )
                                    isBusy = false
                                    res.onSuccess {
                                        onMessage("Perubahan biodata ${req.newName} disetujui & data pelanggan Kredit/Hutang Piutang telah diperbarui!")
                                    }.onFailure { err ->
                                        onMessage(err.localizedMessage ?: "Gagal menyetujui perubahan biodata")
                                    }
                                }
                            },
                            onReject = { req -> rejectProfileChangeTarget = req },
                            onDelete = { req -> deleteProfileChangeTarget = req }
                        )

                        StorePortalManageTab.CUSTOMERS -> StorePortalCustomersTab(
                            accounts = portalAccounts,
                            onEditLimit = { acc -> editLimitTarget = acc }
                        )

                        StorePortalManageTab.SETTINGS -> StoreOnlinePortalSettingsTab(
                            data = data,
                            storeConfig = storeConfig,
                            calculatorRates = calculatorRates,
                            canEdit = isSuperUser,
                            isBusy = isBusy,
                            onCopyCode = { code ->
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Kode Toko BukuKredit", code))
                                onMessage("Kode toko $code disalin")
                            },
                            onShareCode = { entry ->
                                val shareText = "Ajukan kredit barang & pinjaman online di ${entry.storeName}!\nKode Toko: ${entry.storeCode}\nLimit awal: ${FormatUtils.formatRupiah(entry.defaultCustomerLimitRupiah)}\nBuka aplikasi BukuKredit -> Masuk dengan akun Google -> masukkan Kode Toko ${entry.storeCode}."
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(intent, "Bagikan Kode Toko"))
                                }
                            },
                            onSaveSettings = { code, name, phone, addr, desc, accepting, allowCredit, allowLoan, defaultLimit, maxTenor, marginPct, note ->
                                scope.launch {
                                    isBusy = true
                                    val res = portalRepository.saveStoreDirectorySettings(
                                        workspaceId = workspaceId,
                                        storeCode = code,
                                        storeName = name,
                                        storePhone = phone,
                                        storeAddress = addr,
                                        storeDescription = desc,
                                        storeLogoBase64 = data.profile?.storeLogoBase64.orEmpty(),
                                        acceptingOnlineApplications = accepting,
                                        allowCreditOnline = allowCredit,
                                        allowLoanOnline = allowLoan,
                                        defaultCustomerLimitRupiah = defaultLimit,
                                        maxTenorInstallments = maxTenor,
                                        loanAdminMarginPercent = marginPct,
                                        agreementNote = note,
                                        calculatorRates = calculatorRates
                                    )
                                    isBusy = false
                                    res.onSuccess { saved ->
                                        onMessage(
                                            if (saved.acceptingOnlineApplications) "Mode Pengajuan Online AKTIF & sinkron kalkulator (Kode: ${saved.storeCode})"
                                            else "Pengaturan Portal Online disimpan (nonaktif sementara)"
                                        )
                                    }.onFailure { err ->
                                        onMessage(err.localizedMessage ?: "Gagal menyimpan pengaturan portal")
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    val targetReject = rejectTarget
    if (targetReject != null) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Tolak Pengajuan ${targetReject.applicantName}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(250) },
                    label = { Text("Alasan penolakan (tampil ke pelanggan)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val app = targetReject
                        rejectTarget = null
                        scope.launch {
                            isBusy = true
                            val reviewer = data.activeStaffAccount?.displayName ?: data.profile?.storeName ?: "Admin"
                            val res = portalRepository.rejectOnlineApplication(workspaceId, app.id, reviewer, reason)
                            isBusy = false
                            res.onSuccess { onMessage("Pengajuan ${app.applicantName} ditolak") }
                                .onFailure { onMessage(it.localizedMessage ?: "Gagal menolak pengajuan") }
                        }
                    }
                ) { Text("Tolak") }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }) { Text("Batal") }
            }
        )
    }

    val targetRejectProfileChange = rejectProfileChangeTarget
    if (targetRejectProfileChange != null) {
        var reason by remember(targetRejectProfileChange.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectProfileChangeTarget = null },
            title = { Text("Tidak Setujui Perubahan Biodata") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Biodata ${targetRejectProfileChange.oldName.ifBlank { targetRejectProfileChange.newName }} tidak akan diubah dan tetap menggunakan data sebelumnya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(250) },
                        label = { Text("Alasan tidak disetujui (tampil ke pelanggan)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val req = targetRejectProfileChange
                        rejectProfileChangeTarget = null
                        scope.launch {
                            isBusy = true
                            val reviewer = data.activeStaffAccount?.displayName
                                ?: data.profile?.storeName?.ifBlank { "Admin Toko" }
                                ?: "Admin Toko"
                            val res = portalRepository.rejectProfileChangeRequest(
                                workspaceId = workspaceId,
                                requestId = req.id,
                                reviewerName = reviewer,
                                reviewNote = reason
                            )
                            isBusy = false
                            res.onSuccess {
                                onMessage("Perubahan biodata ${req.oldName.ifBlank { req.newName }} tidak disetujui.")
                            }.onFailure { err ->
                                onMessage(err.localizedMessage ?: "Gagal menolak perubahan biodata")
                            }
                        }
                    }
                ) { Text("Tidak Setujui") }
            },
            dismissButton = {
                TextButton(onClick = { rejectProfileChangeTarget = null }) { Text("Batal") }
            }
        )
    }

    val targetLimit = editLimitTarget
    if (targetLimit != null) {
        var limitInput by remember(targetLimit.uid) { mutableStateOf(targetLimit.creditLimitRupiah.toString()) }
        var selectedStatus by remember(targetLimit.uid) { mutableStateOf(targetLimit.portalStatusEnum()) }
        var noteInput by remember(targetLimit.uid) { mutableStateOf(targetLimit.notes) }
        AlertDialog(
            onDismissRequest = { editLimitTarget = null },
            title = { Text("Atur Limit: ${targetLimit.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = targetLimit.email,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = limitInput,
                        onValueChange = { limitInput = it.filter(Char::isDigit).take(10) },
                        label = { Text("Total Limit Kredit & Hutang (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        CustomerPortalStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                label = { Text(st.labelId, maxLines = 1) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it.take(180) },
                        label = { Text("Catatan Admin (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedLimit = limitInput.filter(Char::isDigit).toLongOrNull() ?: targetLimit.creditLimitRupiah
                        val acc = targetLimit
                        editLimitTarget = null
                        scope.launch {
                            isBusy = true
                            val res = portalRepository.updateCustomerLimitAndStatus(
                                workspaceId = workspaceId,
                                customerPortalUid = acc.uid,
                                linkedCustomerId = acc.linkedCustomerId,
                                creditLimitRupiah = parsedLimit,
                                status = selectedStatus,
                                notes = noteInput,
                                customerEmail = acc.email
                            )
                            isBusy = false
                            res.onSuccess {
                                onMessage("Limit ${acc.name} diperbarui menjadi ${FormatUtils.formatRupiah(parsedLimit)}")
                            }.onFailure { err ->
                                onMessage(err.localizedMessage ?: "Gagal memperbarui limit")
                            }
                        }
                    }
                ) { Text("Simpan Limit") }
            },
            dismissButton = {
                TextButton(onClick = { editLimitTarget = null }) { Text("Batal") }
            }
        )
    }

    val targetDeleteApp = deleteApplicationTarget
    if (targetDeleteApp != null) {
        AlertDialog(
            onDismissRequest = { deleteApplicationTarget = null },
            title = { Text("Hapus Riwayat Pengajuan?") },
            text = {
                Text(
                    "Hapus riwayat pengajuan ${targetDeleteApp.productName} atas nama ${targetDeleteApp.applicantName} secara permanen?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val app = targetDeleteApp
                        deleteApplicationTarget = null
                        scope.launch {
                            isBusy = true
                            val res = portalRepository.deleteOnlineApplication(workspaceId, app.id)
                            isBusy = false
                            res.onSuccess { onMessage("Riwayat pengajuan ${app.applicantName} dihapus") }
                                .onFailure { onMessage(it.localizedMessage ?: "Gagal menghapus riwayat pengajuan") }
                        }
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deleteApplicationTarget = null }) { Text("Batal") }
            }
        )
    }

    val targetDeleteProfileChange = deleteProfileChangeTarget
    if (targetDeleteProfileChange != null) {
        AlertDialog(
            onDismissRequest = { deleteProfileChangeTarget = null },
            title = { Text("Hapus Riwayat Perubahan Biodata?") },
            text = {
                Text(
                    "Hapus riwayat perubahan biodata milik ${targetDeleteProfileChange.oldName.ifBlank { targetDeleteProfileChange.newName }} secara permanen?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val req = targetDeleteProfileChange
                        deleteProfileChangeTarget = null
                        scope.launch {
                            isBusy = true
                            val res = portalRepository.deleteProfileChangeRequest(workspaceId, req.id)
                            isBusy = false
                            res.onSuccess { onMessage("Riwayat perubahan biodata dihapus") }
                                .onFailure { onMessage(it.localizedMessage ?: "Gagal menghapus riwayat perubahan biodata") }
                        }
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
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
}

@Composable
private fun StoreApplicationsInboxTab(
    applications: List<OnlineCreditApplication>,
    activeAppMode: AppOperatingMode,
    isBusy: Boolean,
    onApprove: (OnlineCreditApplication) -> Unit,
    onReject: (OnlineCreditApplication) -> Unit,
    onDelete: (OnlineCreditApplication) -> Unit = {}
) {
    var statusFilter by remember { mutableIntStateOf(1) } // 0=Pending, 1=Semua
    var typeFilter by remember { mutableIntStateOf(0) } // 0=Semua Jenis, 1=Kredit Barang, 2=Hutang Piutang

    val statusMatched = remember(applications, statusFilter) {
        if (statusFilter == 0) applications.filter { it.statusEnum() == OnlineApplicationStatus.PENDING }
        else applications
    }
    val kreditCount = remember(statusMatched) { statusMatched.count { !it.isHutang() } }
    val hutangCount = remember(statusMatched) { statusMatched.count { it.isHutang() } }
    val filtered = remember(statusMatched, typeFilter) {
        when (typeFilter) {
            1 -> statusMatched.filter { !it.isHutang() }
            2 -> statusMatched.filter { it.isHutang() }
            else -> statusMatched
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = statusFilter == 0,
                        onClick = { statusFilter = 0 },
                        label = { Text("Menunggu (${applications.count { it.statusEnum() == OnlineApplicationStatus.PENDING }})") }
                    )
                    FilterChip(
                        selected = statusFilter == 1,
                        onClick = { statusFilter = 1 },
                        label = { Text("Semua (${applications.size})") }
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = typeFilter == 0,
                        onClick = { typeFilter = 0 },
                        label = { Text("Semua Jenis (${statusMatched.size})") },
                        modifier = Modifier.testTag("store_portal_type_filter_all")
                    )
                    FilterChip(
                        selected = typeFilter == 1,
                        onClick = { typeFilter = 1 },
                        label = { Text("Kredit Barang ($kreditCount)") },
                        modifier = Modifier.testTag("store_portal_type_filter_kredit")
                    )
                    FilterChip(
                        selected = typeFilter == 2,
                        onClick = { typeFilter = 2 },
                        label = { Text("Hutang Piutang ($hutangCount)") },
                        modifier = Modifier.testTag("store_portal_type_filter_hutang")
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyPortalInfoCard(
                    title = "Belum Ada Pengajuan Masuk",
                    subtitle = "Aktifkan Mode Pengajuan Online di tab Pengaturan lalu bagikan Kode Toko ke pelanggan Anda."
                )
            }
        } else {
            items(filtered, key = { it.id }) { app ->
                val status = app.statusEnum()
                val sigBmp = rememberDecodedImageBitmap(app.applicantSignatureBase64)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.applicantName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${app.applicantEmail} • ${app.applicantPhone}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = when (status) {
                                    OnlineApplicationStatus.PENDING -> LedgerTokens.DueSoonAmber.copy(alpha = 0.16f)
                                    OnlineApplicationStatus.APPROVED -> LedgerTokens.InflowGreen.copy(alpha = 0.16f)
                                    else -> LedgerTokens.OutflowRed.copy(alpha = 0.16f)
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = status.labelId,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "${if (app.isHutang()) "[HUTANG]" else "[KREDIT]"} ${app.productName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Harga/Total: ${FormatUtils.formatRupiah(app.requestedPrice)} • DP: ${FormatUtils.formatRupiah(app.downPayment)} • Pokok: ${FormatUtils.formatRupiah(app.principalFinanced)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                        Text(
                            text = "Skema: ${app.totalInstallments}x ${app.frequencyEnum().labelId} @ ${FormatUtils.formatRupiah(app.estimatedInstallmentAmount)} • NIK: ${app.applicantKtpNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (app.purposeNote.isNotBlank()) {
                            Text("Catatan: ${app.purposeNote}", style = MaterialTheme.typography.labelSmall)
                        }
                        if (sigBmp != null) {
                            Image(
                                bitmap = sigBmp,
                                contentDescription = "Tanda tangan pemohon",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(width = 110.dp, height = 42.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White)
                            )
                        }

                        if (status == OnlineApplicationStatus.PENDING) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onReject(app) },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Tolak")
                                }
                                Button(
                                    onClick = { onApprove(app) },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("approve_online_app_${app.id}")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Setujui & Buat Kontrak")
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { onDelete(app) },
                                enabled = !isBusy,
                                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.testTag("delete_online_app_${app.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Hapus riwayat pengajuan",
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

@Composable
private fun StorePortalCustomersTab(
    accounts: List<CustomerPortalAccount>,
    onEditLimit: (CustomerPortalAccount) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (accounts.isEmpty()) {
            item {
                EmptyPortalInfoCard(
                    title = "Belum Ada Pelanggan Portal Online",
                    subtitle = "Pelanggan yang mendaftar lewat akun Google menggunakan Kode Toko Anda akan otomatis terdaftar di sini agar limitnya bisa diatur."
                )
            }
        } else {
            items(accounts, key = { it.uid }) { acc ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CustomerAvatarThumb(name = acc.name, facePhotoBase64 = acc.facePhotoBase64)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(acc.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${acc.email} • ${acc.phone}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Limit: ${FormatUtils.formatRupiah(acc.creditLimitRupiah)} • ${acc.portalStatusEnum().labelId} • KYC ${acc.kycCompletedSteps()}/5",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (acc.portalStatusEnum() == CustomerPortalStatus.REMOVED) {
                                    LedgerTokens.OutflowRed
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        OutlinedButton(onClick = { onEditLimit(acc) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Limit")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreOnlinePortalSettingsTab(
    data: LedgerWorkspaceData,
    storeConfig: OnlineStoreDirectoryEntry?,
    calculatorRates: CalculatorRatePreferences,
    canEdit: Boolean,
    isBusy: Boolean,
    onCopyCode: (String) -> Unit,
    onShareCode: (OnlineStoreDirectoryEntry) -> Unit,
    onSaveSettings: (
        code: String,
        name: String,
        phone: String,
        addr: String,
        desc: String,
        accepting: Boolean,
        allowCredit: Boolean,
        allowLoan: Boolean,
        defaultLimit: Long,
        maxTenor: Long,
        marginPct: Double,
        note: String
    ) -> Unit
) {
    val defaultCode = remember(data.activeWorkspaceId, data.profile?.storeName) {
        OnlineStoreCodeUtils.generateDefaultCode(data.profile?.storeName.orEmpty(), data.activeWorkspaceId)
    }
    val liveSyncedCode = storeConfig?.storeCode?.takeIf { it.isNotBlank() }
        ?: data.activePortalStoreCode.takeIf { it.isNotBlank() }
        ?: defaultCode
    var storeCode by remember(liveSyncedCode) { mutableStateOf(liveSyncedCode) }
    var storeName by remember(storeConfig?.storeName, data.profile?.storeName) {
        mutableStateOf(storeConfig?.storeName?.ifBlank { data.profile?.storeName.orEmpty() } ?: data.profile?.storeName.orEmpty().ifBlank { "Toko BukuKredit" })
    }
    var storePhone by remember(storeConfig?.storePhone, data.profile?.storePhone) {
        mutableStateOf(storeConfig?.storePhone?.ifBlank { data.profile?.storePhone.orEmpty() } ?: data.profile?.storePhone.orEmpty())
    }
    var storeAddress by remember(storeConfig?.storeAddress, data.profile?.storeAddress) {
        mutableStateOf(storeConfig?.storeAddress?.ifBlank { data.profile?.storeAddress.orEmpty() } ?: data.profile?.storeAddress.orEmpty())
    }
    var storeDesc by remember(storeConfig?.storeDescription) {
        mutableStateOf(storeConfig?.storeDescription ?: "Melayani kredit barang & pinjaman cicilan resmi.")
    }
    var accepting by remember(storeConfig?.acceptingOnlineApplications) {
        mutableStateOf(storeConfig?.acceptingOnlineApplications ?: true)
    }
    var allowCredit by remember(storeConfig?.allowCreditOnline) { mutableStateOf(storeConfig?.allowCreditOnline ?: true) }
    var allowLoan by remember(storeConfig?.allowLoanOnline) { mutableStateOf(storeConfig?.allowLoanOnline ?: true) }
    var defaultLimitInput by remember(storeConfig?.defaultCustomerLimitRupiah) {
        mutableStateOf((storeConfig?.defaultCustomerLimitRupiah ?: 3_000_000L).toString())
    }
    var maxTenorInput by remember(storeConfig?.maxTenorInstallments) {
        mutableStateOf((storeConfig?.maxTenorInstallments ?: 24L).toString())
    }
    var marginInput by remember(storeConfig?.loanAdminMarginPercent) {
        mutableStateOf((storeConfig?.loanAdminMarginPercent ?: 15.0).toInt().toString())
    }
    var agreementNote by remember(storeConfig?.agreementNote) {
        mutableStateOf(storeConfig?.agreementNote ?: "Wajib melengkapi KTP asli & tanda tangan digital.")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (liveSyncedCode.isNotBlank()) {
            val shareEntry = storeConfig?.copy(storeCode = liveSyncedCode) ?: OnlineStoreDirectoryEntry(
                id = data.activeWorkspaceId,
                workspaceId = data.activeWorkspaceId,
                storeCode = liveSyncedCode,
                storeName = storeName,
                defaultCustomerLimitRupiah = defaultLimitInput.toLongOrNull() ?: 3_000_000L
            )
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.medium,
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
                        Text(
                            text = if (storeConfig?.acceptingOnlineApplications == true) {
                                "Kode Toko Aktif untuk Pelanggan (Sinkron Semua Peran)"
                            } else {
                                "Kode Toko Tersimpan (Sinkron Semua Peran • Belum Publik)"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = liveSyncedCode,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { onCopyCode(liveSyncedCode) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin kode toko")
                    }
                    IconButton(onClick = { onShareCode(shareEntry) }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Bagikan kode toko")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Buka Mode Pengajuan Online", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Pelanggan baru dapat melihat katalog & mengajukan kredit/hutang dengan akun Google.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = accepting, onCheckedChange = { if (canEdit) accepting = it }, enabled = canEdit)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Izinkan Pengajuan Kredit Barang", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = allowCredit, onCheckedChange = { if (canEdit) allowCredit = it }, enabled = canEdit)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Izinkan Pengajuan Hutang / Pinjaman Tunai", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = allowLoan, onCheckedChange = { if (canEdit) allowLoan = it }, enabled = canEdit)
        }

        OutlinedTextField(
            value = storeCode,
            onValueChange = { storeCode = OnlineStoreCodeUtils.normalizeCode(it) },
            enabled = canEdit,
            label = { Text("Kode Toko Unik (huruf besar & angka)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = storeName,
            onValueChange = { storeName = it },
            enabled = canEdit,
            label = { Text("Nama Toko di Portal Pelanggan") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = storePhone,
            onValueChange = { storePhone = it },
            enabled = canEdit,
            label = { Text("No. WhatsApp Toko") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = storeAddress,
            onValueChange = { storeAddress = it },
            enabled = canEdit,
            label = { Text("Alamat Toko") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = defaultLimitInput,
            onValueChange = { defaultLimitInput = it.filter(Char::isDigit).take(10) },
            enabled = canEdit,
            label = { Text("Limit Awal Pelanggan Baru (Rp)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = maxTenorInput,
                onValueChange = { maxTenorInput = it.filter(Char::isDigit).take(3) },
                enabled = canEdit,
                label = { Text("Maks. Tenor Bulanan") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = marginInput,
                onValueChange = { marginInput = it.filter(Char::isDigit).take(3) },
                enabled = canEdit,
                label = { Text("Cadangan Margin (%)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Sinkronisasi Kalkulator ke Mode Pelanggan (Otomatis)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "Harian ${CalculatorRatePreferences.formatRateNumber(calculatorRates.dailyPercentPerDay)}%/1 hr • Mingguan ${CalculatorRatePreferences.formatRateNumber(calculatorRates.weeklyPercentPer7Days)}%/7 hr • Bulanan ${CalculatorRatePreferences.formatRateNumber(calculatorRates.monthlyPercentPer30Days)}%/30 hr",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "Basis: ${calculatorRates.marginBasis.labelId}" +
                        if (calculatorRates.roundToThousand) " • Bulatkan Rp 1.000 aktif" else " • Tanpa pembulatan ribuan",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
            }
        }
        OutlinedTextField(
            value = storeDesc,
            onValueChange = { storeDesc = it.take(300) },
            enabled = canEdit,
            label = { Text("Deskripsi Layanan Toko") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = agreementNote,
            onValueChange = { agreementNote = it.take(500) },
            enabled = canEdit,
            label = { Text("Syarat & Catatan Perjanjian Online") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        if (canEdit) {
            Button(
                onClick = {
                    onSaveSettings(
                        storeCode,
                        storeName,
                        storePhone,
                        storeAddress,
                        storeDesc,
                        accepting,
                        allowCredit,
                        allowLoan,
                        defaultLimitInput.toLongOrNull() ?: 3_000_000L,
                        (maxTenorInput.toLongOrNull() ?: 24L).coerceIn(1L, 365L),
                        (marginInput.toDoubleOrNull() ?: 15.0).coerceIn(0.0, 200.0),
                        agreementNote
                    )
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_store_online_portal_settings_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Menyimpan...")
                } else {
                    Icon(Icons.Rounded.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simpan & Publikasikan Portal Online")
                }
            }
        } else {
            Text(
                text = "Hanya Super User yang dapat mengubah pengaturan publikasi Portal Online toko.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
