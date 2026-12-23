package com.bukukredit.bukukredit.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.StaffAccount
import com.bukukredit.bukukredit.data.model.TenantIsolationEngine
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.service.LocalAppSoundPlayer
import com.bukukredit.bukukredit.service.SoundEvent
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.Android17UpwardDrawerLayout
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.JetBrainsMonoFontFamily
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.SmoothKeepAliveTabHost
import com.bukukredit.bukukredit.ui.theme.StyledBottomNavBar
import com.bukukredit.bukukredit.ui.theme.StyledNavTabSpec
import com.bukukredit.bukukredit.ui.theme.TactileNavItem
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior

enum class RegionDivisionTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Wilayah", Icons.Rounded.Map),
    TRANSFER("Bagi Data", Icons.Rounded.SwapHoriz),
    STAFF("Staf", Icons.Rounded.Groups),
    CONTROLS("Kontrol", Icons.Rounded.Tune)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegionDivisionModeScreen(
    data: LedgerWorkspaceData,
    initialTab: RegionDivisionTab = RegionDivisionTab.OVERVIEW,
    onExitMode: () -> Unit,
    onSelectDashboardRegionFilterAndExit: (String?) -> Unit,
    onSaveRegion: (
        editingRegion: RegionItem?,
        name: String,
        shortLabel: String,
        description: String,
        colorIndex: Int,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteRegion: (
        region: RegionItem,
        reassignToRegionCode: String,
        onDone: () -> Unit
    ) -> Unit,
    onAssignDataToRegion: (
        targetRegionCode: String,
        customerIds: List<String>,
        productIds: List<String>,
        creditIds: List<String>,
        includeLinkedRecords: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onReassignStaffRegions: (
        staffAccount: StaffAccount,
        newRegionCodes: List<String>,
        syncOwnedData: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onMoveAllRegionData: (
        fromRegionCode: String,
        toRegionCode: String,
        includeStaff: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onUpdateRegionPolicySettings: (
        defaultRegionCodeForNewData: String,
        kolektorFollowsParentRegion: Boolean,
        allowSharedUnassignedProducts: Boolean,
        strictRegionIsolation: Boolean,
        onDone: () -> Unit
    ) -> Unit
) {
    val tabs = RegionDivisionTab.entries
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var editingRegionDialog by remember { mutableStateOf<RegionItem?>(null) }
    var showCreateRegionDialog by remember { mutableStateOf(false) }
    var pendingDeleteRegion by remember { mutableStateOf<RegionItem?>(null) }
    var bulkMoveSourceCode by remember { mutableStateOf<String?>(null) }
    var preselectedSourceForTransfer by remember { mutableStateOf<String?>(null) }

    val appearance = LocalAppAppearance.current
    val haptic = LocalHapticFeedback.current
    val playSound = LocalAppSoundPlayer.current

    fun selectRegionTab(tab: RegionDivisionTab) {
        if (activeTab != tab) {
            if (appearance.hapticFeedbackEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            playSound(SoundEvent.NAVIGATION)
            activeTab = tab
        }
    }

    BackHandler {
        if (activeTab != RegionDivisionTab.OVERVIEW) {
            selectRegionTab(RegionDivisionTab.OVERVIEW)
        } else {
            onExitMode()
        }
    }

    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    val latestSelectRegionTab by rememberUpdatedState(::selectRegionTab)
                    val bottomNavTabs = remember(tabs, activeTab) {
                        tabs.map { tab ->
                            StyledNavTabSpec(
                                id = tab.name,
                                label = tab.label,
                                icon = tab.icon,
                                selected = activeTab == tab,
                                testTag = "region_mode_tab_${tab.name.lowercase()}",
                                onClick = { latestSelectRegionTab(tab) }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        StyledBottomNavBar(
                            tabs = bottomNavTabs,
                            appearance = appearance
                        )
                    }
                }
            }
        ) { innerPadding ->
            Android17UpwardDrawerLayout(
                activeTabKey = "REGION_DIVISION_${activeTab.name}",
                appearance = appearance,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                topHeader = {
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
                            IconButton(
                                onClick = onExitMode,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("exit_region_division_mode_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Kembali ke aplikasi utama"
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mode Bagi Data Wilayah",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${data.appMode.shortLabel} • ${data.availableRegions.size} Wilayah Aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (activeTab == RegionDivisionTab.OVERVIEW) {
                            FilledTonalButton(
                                onClick = { showCreateRegionDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("region_mode_add_region_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Wilayah", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            windowInsets = WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Start + WindowInsetsSides.Bottom
                            )
                        ) {
                            Spacer(modifier = Modifier.height(8.dp))
                            tabs.forEach { tab ->
                                TactileNavItem(
                                    selected = activeTab == tab,
                                    onClick = { selectRegionTab(tab) },
                                    icon = tab.icon,
                                    label = tab.label,
                                    modifier = Modifier
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                        .testTag("region_mode_rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    SmoothKeepAliveTabHost(
                        currentTab = activeTab,
                        allTabs = tabs,
                        onTabSelected = { selectRegionTab(it) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) { tab ->
                    when (tab) {
                        RegionDivisionTab.OVERVIEW -> RegionOverviewTab(
                            data = data,
                            isHutangMode = isHutangMode,
                            onAddRegion = { showCreateRegionDialog = true },
                            onEditRegion = { editingRegionDialog = it },
                            onDeleteRegion = { pendingDeleteRegion = it },
                            onQuickBulkMove = { sourceCode -> bulkMoveSourceCode = sourceCode },
                            onOpenTransferFromRegion = { sourceCode ->
                                preselectedSourceForTransfer = sourceCode
                                selectRegionTab(RegionDivisionTab.TRANSFER)
                            },
                            onFilterDashboardToRegion = { regionCode ->
                                onSelectDashboardRegionFilterAndExit(
                                    TenantIsolationEngine.regionFilterKey(regionCode)
                                )
                            }
                        )

                        RegionDivisionTab.TRANSFER -> RegionTransferTab(
                            data = data,
                            isHutangMode = isHutangMode,
                            initialSourceFilter = preselectedSourceForTransfer,
                            onAssignDataToRegion = onAssignDataToRegion
                        )

                        RegionDivisionTab.STAFF -> RegionStaffControlTab(
                            data = data,
                            onReassignStaffRegions = onReassignStaffRegions
                        )

                        RegionDivisionTab.CONTROLS -> RegionPolicyControlsTab(
                            data = data,
                            onUpdateRegionPolicySettings = onUpdateRegionPolicySettings,
                            onOpenBulkMove = { sourceCode -> bulkMoveSourceCode = sourceCode }
                        )
                    }
                }
            }
        }
        }
    }

    if (showCreateRegionDialog || editingRegionDialog != null) {
        RegionEditorDialog(
            editingRegion = editingRegionDialog,
            defaultColorIndex = data.availableRegions.size % RegionColorPalette.size,
            onDismiss = {
                showCreateRegionDialog = false
                editingRegionDialog = null
            },
            onSave = { name, shortLabel, desc, colorIdx ->
                onSaveRegion(editingRegionDialog, name, shortLabel, desc, colorIdx) {
                    showCreateRegionDialog = false
                    editingRegionDialog = null
                }
            }
        )
    }

    val deleteTarget = pendingDeleteRegion
    if (deleteTarget != null) {
        RegionDeleteDialog(
            region = deleteTarget,
            availableRegions = data.availableRegions,
            staffCount = data.regionStaffCounts[deleteTarget.effectiveCode()] ?: 0,
            customerCount = data.regionCustomerCounts[deleteTarget.effectiveCode()] ?: 0,
            creditCount = data.regionCreditCounts[deleteTarget.effectiveCode()] ?: 0,
            onDismiss = { pendingDeleteRegion = null },
            onConfirmDelete = { reassignCode ->
                onDeleteRegion(deleteTarget, reassignCode) {
                    pendingDeleteRegion = null
                }
            }
        )
    }

    val moveSource = bulkMoveSourceCode
    if (moveSource != null) {
        BulkMoveRegionDataDialog(
            sourceCode = moveSource,
            availableRegions = data.availableRegions,
            onDismiss = { bulkMoveSourceCode = null },
            onConfirmMove = { targetCode, includeStaff ->
                onMoveAllRegionData(moveSource, targetCode, includeStaff) {
                    bulkMoveSourceCode = null
                }
            }
        )
    }
}

@Composable
private fun RegionOverviewTab(
    data: LedgerWorkspaceData,
    isHutangMode: Boolean,
    onAddRegion: () -> Unit,
    onEditRegion: (RegionItem) -> Unit,
    onDeleteRegion: (RegionItem) -> Unit,
    onQuickBulkMove: (String) -> Unit,
    onOpenTransferFromRegion: (String) -> Unit,
    onFilterDashboardToRegion: (String) -> Unit
) {
    val allCust = data.allWorkspaceCustomersForSuperUser
    val allCred = data.allWorkspaceCreditsForSuperUser
    val allProd = data.allWorkspaceProductsForSuperUser
    val allStaff = data.allStaffAccounts

    val unassignedCustomers = remember(allCust) {
        allCust.count { RegionCatalog.normalizeCode(it.regionCode).isEmpty() }
    }
    val unassignedCredits = remember(allCred) {
        allCred.count { RegionCatalog.normalizeCode(it.regionCode).isEmpty() }
    }
    val unassignedProducts = remember(allProd) {
        allProd.count { RegionCatalog.normalizeCode(it.regionCode).isEmpty() }
    }
    val unassignedStaff = remember(allStaff) {
        allStaff.count { it.effectiveAllowedRegionCodes().isEmpty() }
    }
    val assignedStaffCount = (allStaff.size - unassignedStaff).coerceAtLeast(0)
    val totalUnassignedRecords = unassignedCustomers + unassignedCredits + unassignedProducts
    val listState = rememberLazyListState()
    BindScrollPerformanceGate(listState)

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberSmoothVerticalFlingBehavior()
    ) {
        // KPI Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RegionKpiPill(
                    label = "Wilayah",
                    value = "${data.availableRegions.size}",
                    modifier = Modifier.weight(1f)
                )
                RegionKpiPill(
                    label = "Staf Terbagi",
                    value = "$assignedStaffCount/${allStaff.size}",
                    modifier = Modifier.weight(1f)
                )
                RegionKpiPill(
                    label = "Belum Diatur",
                    value = "$totalUnassignedRecords",
                    highlightWarning = totalUnassignedRecords > 0,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Unassigned Data Alert Card (if any unassigned data exists)
        if (totalUnassignedRecords > 0 || unassignedStaff > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                    ),
                    shape = RoundedCornerShape(16.dp),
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
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Data Belum Masuk Wilayah",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = "$unassignedCustomers ${if (isHutangMode) "debitur" else "pelanggan"} • " +
                                "$unassignedCredits kontrak • $unassignedProducts ${if (isHutangMode) "paket" else "barang"} • " +
                                "$unassignedStaff akun staf belum dibagi ke wilayah.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onOpenTransferFromRegion(RegionCatalog.UNASSIGNED_CODE) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pilih & Bagi")
                            }
                            if (data.availableRegions.isNotEmpty()) {
                                Button(
                                    onClick = { onQuickBulkMove(RegionCatalog.UNASSIGNED_CODE) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("bulk_move_unassigned_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pindah Semua")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daftar Wilayah Pembagian",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = onAddRegion,
                    modifier = Modifier.testTag("overview_add_region_text_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tambah Baru")
                }
            }
        }

        if (data.availableRegions.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "Belum Ada Wilayah",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tambahkan wilayah untuk memisahkan data pelanggan, kontrak, dan akun User/Kolektor secara rapi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onAddRegion, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Buat Wilayah Pertama")
                        }
                    }
                }
            }
        } else {
            items(data.availableRegions, key = { it.effectiveCode() }) { region ->
                val code = region.effectiveCode()
                val (bg, fg) = regionColorsForIndex(region.colorIndex)
                val staffList = allStaff.filter { it.hasRegionAccess(code) }
                val userCount = staffList.count { it.roleEnum() == WorkspaceRole.USER }
                val collectorCount = staffList.count { it.roleEnum() == WorkspaceRole.COLEKTOR }
                val custCount = data.regionCustomerCounts[code] ?: 0
                val prodCount = allProd.count { RegionCatalog.normalizeCode(it.regionCode).equals(code, ignoreCase = true) }
                val regionCredits = allCred.filter { RegionCatalog.normalizeCode(it.regionCode).equals(code, ignoreCase = true) }
                val activeCredCount = regionCredits.count { it.statusEnum() == CreditStatus.ACTIVE }
                val outstanding = regionCredits
                    .filter { it.statusEnum() == CreditStatus.ACTIVE }
                    .sumOf { it.remainingBalance }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(bg)
                            ) {
                                Text(
                                    text = region.displayShortLabel().take(4),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = fg,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = region.displayName(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (region.description.isNotBlank()) {
                                    Text(
                                        text = region.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text(
                                        text = "$userCount User • $collectorCount Kolektor",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onEditRegion(region) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("mode_edit_region_${code.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit ${region.displayName()}"
                                )
                            }
                            IconButton(
                                onClick = { onDeleteRegion(region) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("mode_delete_region_${code.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus ${region.displayName()}",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        // Compact stats strip
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                RegionMiniStat(
                                    label = "Staf",
                                    value = "${staffList.size}"
                                )
                                RegionMiniStat(
                                    label = if (isHutangMode) "Debitur" else "Pelanggan",
                                    value = "$custCount"
                                )
                                RegionMiniStat(
                                    label = "Aktif",
                                    value = "$activeCredCount"
                                )
                                RegionMiniStat(
                                    label = if (isHutangMode) "Paket" else "Barang",
                                    value = "$prodCount"
                                )
                                RegionMiniStat(
                                    label = "Piutang",
                                    value = FormatUtils.formatShortRupiah(outstanding),
                                    mono = true
                                )
                            }
                        }

                        // Quick actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onFilterDashboardToRegion(code) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Icon(Icons.Rounded.FilterAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Lihat Data", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = { onQuickBulkMove(code) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Pindah Semua", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegionKpiPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlightWarning: Boolean = false
) {
    Surface(
        color = if (highlightWarning) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        },
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlightWarning) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily,
                color = if (highlightWarning) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}

@Composable
private fun RegionMiniStat(
    label: String,
    value: String,
    mono: Boolean = false
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            fontFamily = if (mono) JetBrainsMonoFontFamily else null,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun RegionTransferTab(
    data: LedgerWorkspaceData,
    isHutangMode: Boolean,
    initialSourceFilter: String?,
    onAssignDataToRegion: (
        targetRegionCode: String,
        customerIds: List<String>,
        productIds: List<String>,
        creditIds: List<String>,
        includeLinkedRecords: Boolean,
        onDone: () -> Unit
    ) -> Unit
) {
    val defaultTarget = data.availableRegions.firstOrNull()?.effectiveCode() ?: RegionCatalog.UNASSIGNED_CODE
    var targetRegionCode by remember(data.availableRegions) { mutableStateOf(defaultTarget) }
    var selectedCategory by remember { mutableIntStateOf(0) } // 0 = Pelanggan, 1 = Kontrak, 2 = Barang
    var searchQuery by remember { mutableStateOf("") }
    var sourceFilterCode by remember(initialSourceFilter) { mutableStateOf(initialSourceFilter) }
    var includeLinkedData by remember { mutableStateOf(true) }

    var selectedCustomerIds by remember { mutableStateOf(setOf<String>()) }
    var selectedCreditIds by remember { mutableStateOf(setOf<String>()) }
    var selectedProductIds by remember { mutableStateOf(setOf<String>()) }

    val q = searchQuery.trim().lowercase()
    val filteredCustomers = remember(data.allWorkspaceCustomersForSuperUser, sourceFilterCode, q) {
        data.allWorkspaceCustomersForSuperUser.filter { c ->
            val regMatch = sourceFilterCode == null ||
                RegionCatalog.normalizeCode(c.regionCode).equals(sourceFilterCode, ignoreCase = true)
            val qMatch = q.isEmpty() ||
                c.name.lowercase().contains(q) ||
                c.phone.lowercase().contains(q) ||
                c.address.lowercase().contains(q)
            regMatch && qMatch
        }
    }
    val filteredCredits = remember(data.allWorkspaceCreditsForSuperUser, sourceFilterCode, q) {
        data.allWorkspaceCreditsForSuperUser.filter { c ->
            val regMatch = sourceFilterCode == null ||
                RegionCatalog.normalizeCode(c.regionCode).equals(sourceFilterCode, ignoreCase = true)
            val qMatch = q.isEmpty() ||
                c.customerName.lowercase().contains(q) ||
                c.productName.lowercase().contains(q) ||
                c.customerPhone.lowercase().contains(q)
            regMatch && qMatch
        }
    }
    val filteredProducts = remember(data.allWorkspaceProductsForSuperUser, sourceFilterCode, q) {
        data.allWorkspaceProductsForSuperUser.filter { p ->
            val regMatch = sourceFilterCode == null ||
                RegionCatalog.normalizeCode(p.regionCode).equals(sourceFilterCode, ignoreCase = true)
            val qMatch = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            regMatch && qMatch
        }
    }

    val totalSelected = selectedCustomerIds.size + selectedCreditIds.size + selectedProductIds.size
    val targetLabel = RegionCatalog.labelForCode(data.availableRegions, targetRegionCode)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Step 1: Target Region Picker
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "1. Pilih Wilayah Tujuan",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    data.availableRegions.forEach { reg ->
                        val code = reg.effectiveCode()
                        FilterChip(
                            selected = targetRegionCode.equals(code, ignoreCase = true),
                            onClick = { targetRegionCode = code },
                            label = { Text(reg.displayName()) },
                            modifier = Modifier.testTag("transfer_target_${code.lowercase()}")
                        )
                    }
                    FilterChip(
                        selected = targetRegionCode == RegionCatalog.UNASSIGNED_CODE,
                        onClick = { targetRegionCode = RegionCatalog.UNASSIGNED_CODE },
                        label = { Text("Belum Diatur") }
                    )
                }
            }
        }

        // Step 2: Category Tabs
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val labels = listOf(
                "${if (isHutangMode) "Debitur" else "Pelanggan"} (${selectedCustomerIds.size})",
                "Kontrak (${selectedCreditIds.size})",
                "${if (isHutangMode) "Paket" else "Barang"} (${selectedProductIds.size})"
            )
            labels.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = selectedCategory == index,
                    onClick = { selectedCategory = index },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = labels.size),
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        // Search & Source Filter
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Cari") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Cari") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = sourceFilterCode == null,
                onClick = { sourceFilterCode = null },
                label = { Text("Semua Asal") }
            )
            FilterChip(
                selected = sourceFilterCode == RegionCatalog.UNASSIGNED_CODE,
                onClick = { sourceFilterCode = RegionCatalog.UNASSIGNED_CODE },
                label = { Text("Belum Diatur") }
            )
            data.availableRegions.forEach { reg ->
                val code = reg.effectiveCode()
                FilterChip(
                    selected = sourceFilterCode != null && sourceFilterCode.equals(code, ignoreCase = true),
                    onClick = { sourceFilterCode = code },
                    label = { Text(reg.displayShortLabel()) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = {
                    when (selectedCategory) {
                        0 -> {
                            val ids = filteredCustomers.map { it.id }.toSet()
                            selectedCustomerIds = if (ids.all { it in selectedCustomerIds }) {
                                selectedCustomerIds - ids
                            } else {
                                selectedCustomerIds + ids
                            }
                        }
                        1 -> {
                            val ids = filteredCredits.map { it.id }.toSet()
                            selectedCreditIds = if (ids.all { it in selectedCreditIds }) {
                                selectedCreditIds - ids
                            } else {
                                selectedCreditIds + ids
                            }
                        }
                        else -> {
                            val ids = filteredProducts.map { it.id }.toSet()
                            selectedProductIds = if (ids.all { it in selectedProductIds }) {
                                selectedProductIds - ids
                            } else {
                                selectedProductIds + ids
                            }
                        }
                    }
                }
            ) {
                Text("Pilih / Batal Semua")
            }
            if (selectedCategory == 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Ikutkan kontrak",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = includeLinkedData,
                        onCheckedChange = { includeLinkedData = it }
                    )
                }
            }
        }

        HorizontalDivider()

        val listState = rememberLazyListState()
        BindScrollPerformanceGate(listState)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            flingBehavior = rememberSmoothVerticalFlingBehavior()
        ) {
            when (selectedCategory) {
                0 -> {
                    if (filteredCustomers.isEmpty()) {
                        item {
                            Text(
                                text = "Tidak ada data ${if (isHutangMode) "debitur" else "pelanggan"} pada filter ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    } else {
                        items(filteredCustomers, key = { it.id }) { cust ->
                            val checked = cust.id in selectedCustomerIds
                            val ownerLabel = data.ownerNamesByAccountId[cust.ownerAccountId] ?: "Super User"
                            TransferSelectableRow(
                                checked = checked,
                                title = cust.name,
                                subtitle = "${cust.phone.ifBlank { "-" }} • $ownerLabel",
                                regionCode = cust.regionCode,
                                regions = data.availableRegions,
                                onToggle = {
                                    selectedCustomerIds = if (checked) {
                                        selectedCustomerIds - cust.id
                                    } else {
                                        selectedCustomerIds + cust.id
                                    }
                                }
                            )
                        }
                    }
                }

                1 -> {
                    if (filteredCredits.isEmpty()) {
                        item {
                            Text(
                                text = "Tidak ada kontrak pada filter ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    } else {
                        items(filteredCredits, key = { it.id }) { cred ->
                            val checked = cred.id in selectedCreditIds
                            TransferSelectableRow(
                                checked = checked,
                                title = cred.customerName,
                                subtitle = "${cred.productName} • Sisa ${FormatUtils.formatShortRupiah(cred.remainingBalance)}",
                                regionCode = cred.regionCode,
                                regions = data.availableRegions,
                                onToggle = {
                                    selectedCreditIds = if (checked) {
                                        selectedCreditIds - cred.id
                                    } else {
                                        selectedCreditIds + cred.id
                                    }
                                }
                            )
                        }
                    }
                }

                else -> {
                    if (filteredProducts.isEmpty()) {
                        item {
                            Text(
                                text = "Tidak ada ${if (isHutangMode) "paket" else "barang"} pada filter ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    } else {
                        items(filteredProducts, key = { it.id }) { prod ->
                            val checked = prod.id in selectedProductIds
                            TransferSelectableRow(
                                checked = checked,
                                title = prod.name,
                                subtitle = "${prod.category} • ${FormatUtils.formatShortRupiah(prod.defaultCreditPrice)}",
                                regionCode = prod.regionCode,
                                regions = data.availableRegions,
                                onToggle = {
                                    selectedProductIds = if (checked) {
                                        selectedProductIds - prod.id
                                    } else {
                                        selectedProductIds + prod.id
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Sticky Submit Action
        Button(
            onClick = {
                onAssignDataToRegion(
                    targetRegionCode,
                    selectedCustomerIds.toList(),
                    selectedProductIds.toList(),
                    selectedCreditIds.toList(),
                    includeLinkedData
                ) {
                    selectedCustomerIds = emptySet()
                    selectedCreditIds = emptySet()
                    selectedProductIds = emptySet()
                }
            },
            enabled = totalSelected > 0,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("transfer_mode_apply_button")
        ) {
            Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (totalSelected > 0) {
                    "Pindahkan $totalSelected Data ke $targetLabel"
                } else {
                    "Centang Data yang Akan Dipindahkan"
                }
            )
        }
    }
}

@Composable
private fun TransferSelectableRow(
    checked: Boolean,
    title: String,
    subtitle: String,
    regionCode: String,
    regions: List<RegionItem>,
    onToggle: () -> Unit
) {
    Surface(
        color = if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            RegionBadgeChip(regionCode = regionCode, regions = regions, compact = true)
        }
    }
}

@Composable
private fun RegionStaffControlTab(
    data: LedgerWorkspaceData,
    onReassignStaffRegions: (
        staffAccount: StaffAccount,
        newRegionCodes: List<String>,
        syncOwnedData: Boolean,
        onDone: () -> Unit
    ) -> Unit
) {
    var roleFilter by remember { mutableIntStateOf(0) } // 0 = Semua, 1 = User, 2 = Kolektor
    var syncOwnedData by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    val q = searchQuery.trim().lowercase()
    val filteredStaff = remember(data.allStaffAccounts, roleFilter, q) {
        data.allStaffAccounts.filter { acc ->
            val roleOk = when (roleFilter) {
                1 -> acc.roleEnum() == WorkspaceRole.USER
                2 -> acc.roleEnum() == WorkspaceRole.COLEKTOR
                else -> true
            }
            val qOk = q.isEmpty() ||
                acc.displayName.lowercase().contains(q) ||
                acc.username.lowercase().contains(q)
            roleOk && qOk
        }
    }

    val allCust = data.allWorkspaceCustomersForSuperUser
    val allCred = data.allWorkspaceCreditsForSuperUser
    val allRegionCodes = remember(data.availableRegions) {
        data.availableRegions.map { it.effectiveCode() }.filter { it.isNotEmpty() }
    }
    val listState = rememberLazyListState()
    BindScrollPerformanceGate(listState)

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        flingBehavior = rememberSmoothVerticalFlingBehavior()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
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
                            text = "Ikut Pindahkan Data di Luar Wilayah Baru",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Anda dapat memilih 1 atau beberapa wilayah per User/Kolektor. Data lama di luar wilayah izin akan otomatis dipindahkan ke wilayah utama.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = syncOwnedData,
                        onCheckedChange = { syncOwnedData = it },
                        modifier = Modifier.testTag("staff_sync_owned_data_switch")
                    )
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf(
                    "Semua (${data.allStaffAccounts.size})",
                    "User (${data.allStaffAccounts.count { it.roleEnum() == WorkspaceRole.USER }})",
                    "Kolektor (${data.allStaffAccounts.count { it.roleEnum() == WorkspaceRole.COLEKTOR }})"
                )
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = roleFilter == idx,
                        onClick = { roleFilter = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Cari") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filteredStaff.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Belum ada akun staf",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tambahkan akun User atau Kolektor melalui menu Pengaturan > Akun & Akses.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredStaff, key = { it.id }) { staff ->
                val currentCodes = staff.effectiveAllowedRegionCodes()
                val allSelected = allRegionCodes.isNotEmpty() && allRegionCodes.all { code ->
                    currentCodes.any { it.equals(code, ignoreCase = true) }
                }
                val ownedCust = allCust.count { it.ownerAccountId == staff.id }
                val ownedCred = allCred.count {
                    it.ownerAccountId == staff.id || it.assignedCollectorId == staff.id
                }
                val parentLabel = if (staff.roleEnum() == WorkspaceRole.COLEKTOR) {
                    data.ownerNamesByAccountId[staff.parentAccountId] ?: "Super User"
                } else null

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = staff.displayName.ifBlank { staff.username },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        color = if (staff.roleEnum() == WorkspaceRole.USER) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        },
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = staff.roleEnum().labelId,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = buildString {
                                        append("@${staff.username}")
                                        if (parentLabel != null) append(" • Induk: $parentLabel")
                                        append(" • $ownedCust plg / $ownedCred kontrak")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = if (currentCodes.isEmpty()) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = if (currentCodes.isEmpty()) "0 Wilayah" else "${currentCodes.size} Wilayah",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (currentCodes.isEmpty()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        StaffRegionBadgesRow(
                            regionCodes = currentCodes,
                            regions = data.availableRegions,
                            compact = true
                        )

                        // Instant multi-select region toggle chips (tap to add/remove wilayah)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (allRegionCodes.size > 1) {
                                FilterChip(
                                    selected = allSelected,
                                    onClick = {
                                        val next = if (allSelected) emptyList() else allRegionCodes
                                        onReassignStaffRegions(staff, next, syncOwnedData) {}
                                    },
                                    leadingIcon = if (allSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Semua dipilih",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    label = { Text("Semua") },
                                    modifier = Modifier.testTag("staff_${staff.id}_region_all")
                                )
                            }
                            data.availableRegions.forEach { reg ->
                                val code = reg.effectiveCode()
                                val selected = currentCodes.any { it.equals(code, ignoreCase = true) }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val updated = if (selected) {
                                            currentCodes.filterNot { it.equals(code, ignoreCase = true) }
                                        } else {
                                            RegionCatalog.normalizeCodeList(currentCodes + code)
                                        }
                                        onReassignStaffRegions(staff, updated, syncOwnedData) {}
                                    },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Dipilih",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    label = { Text(reg.displayName()) },
                                    modifier = Modifier.testTag("staff_${staff.id}_region_${code.lowercase()}")
                                )
                            }
                            FilterChip(
                                selected = currentCodes.isEmpty(),
                                onClick = {
                                    if (currentCodes.isNotEmpty()) {
                                        onReassignStaffRegions(staff, emptyList(), syncOwnedData) {}
                                    }
                                },
                                label = { Text("Belum Diatur") },
                                modifier = Modifier.testTag("staff_${staff.id}_region_unassigned")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegionPolicyControlsTab(
    data: LedgerWorkspaceData,
    onUpdateRegionPolicySettings: (
        defaultRegionCodeForNewData: String,
        kolektorFollowsParentRegion: Boolean,
        allowSharedUnassignedProducts: Boolean,
        strictRegionIsolation: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onOpenBulkMove: (String) -> Unit
) {
    val profile = data.profile
    var defaultRegion by remember(profile?.defaultRegionCodeForNewData) {
        mutableStateOf(RegionCatalog.normalizeCode(profile?.defaultRegionCodeForNewData))
    }
    var strictIsolation by remember(profile?.strictRegionIsolation) {
        mutableStateOf(profile?.strictRegionIsolation ?: true)
    }
    var kolektorFollowsParent by remember(profile?.kolektorFollowsParentRegion) {
        mutableStateOf(profile?.kolektorFollowsParentRegion ?: true)
    }
    var sharedUnassignedProducts by remember(profile?.allowSharedUnassignedProducts) {
        mutableStateOf(profile?.allowSharedUnassignedProducts ?: false)
    }

    val hasChanges = defaultRegion != RegionCatalog.normalizeCode(profile?.defaultRegionCodeForNewData) ||
        strictIsolation != (profile?.strictRegionIsolation ?: true) ||
        kolektorFollowsParent != (profile?.kolektorFollowsParentRegion ?: true) ||
        sharedUnassignedProducts != (profile?.allowSharedUnassignedProducts ?: false)

    val rulesScrollState = rememberScrollState()
    BindScrollPerformanceGate(rulesScrollState)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(
                state = rulesScrollState,
                flingBehavior = rememberSmoothVerticalFlingBehavior()
            )
            .padding(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Kontrol Pembagian Wilayah",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Atur bagaimana data dipisahkan untuk User dan Kolektor agar operasional rapi, aman, dan tetap mudah dikelola.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Toggle 1: Strict Isolation
        RegionPolicyToggleCard(
            icon = Icons.Rounded.Lock,
            title = "Isolasi Ketat per Wilayah",
            description = "Aktif (disarankan): User & Kolektor hanya bisa melihat data di wilayahnya sendiri. Tidak bisa melihat data wilayah lain ataupun data Belum Diatur.",
            checked = strictIsolation,
            onCheckedChange = { strictIsolation = it },
            testTag = "policy_strict_isolation_switch"
        )

        // Toggle 2: Collector follows parent User region
        RegionPolicyToggleCard(
            icon = Icons.Rounded.Groups,
            title = "Kolektor Otomatis Ikut Wilayah User Induk",
            description = "Saat wilayah User induk dipindahkan, semua Kolektor di bawahnya otomatis ikut berpindah ke wilayah yang sama.",
            checked = kolektorFollowsParent,
            onCheckedChange = { kolektorFollowsParent = it },
            testTag = "policy_kolektor_follows_parent_switch"
        )

        // Toggle 3: Shared Unassigned Catalog
        RegionPolicyToggleCard(
            icon = Icons.Rounded.Inventory2,
            title = "Katalog Barang/Paket Bersama",
            description = "Izinkan semua User & Kolektor melihat barang/paket yang berstatus 'Belum Diatur' sebagai katalog bersama di semua wilayah.",
            checked = sharedUnassignedProducts,
            onCheckedChange = { sharedUnassignedProducts = it },
            testTag = "policy_shared_products_switch"
        )

        // Control 4: Default Region for new Super User entries
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Wilayah Bawaan saat Super User Input Data Baru",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Jika Super User sedang melihat 'Semua Wilayah', pelanggan/kontrak/barang baru akan otomatis masuk ke wilayah pilihan di bawah ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = defaultRegion.isEmpty(),
                        onClick = { defaultRegion = RegionCatalog.UNASSIGNED_CODE },
                        label = { Text("Belum Diatur") }
                    )
                    data.availableRegions.forEach { reg ->
                        val code = reg.effectiveCode()
                        FilterChip(
                            selected = defaultRegion.equals(code, ignoreCase = true),
                            onClick = { defaultRegion = code },
                            label = { Text(reg.displayName()) }
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                onUpdateRegionPolicySettings(
                    defaultRegion,
                    kolektorFollowsParent,
                    sharedUnassignedProducts,
                    strictIsolation
                ) {}
            },
            enabled = hasChanges,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("save_region_policy_button")
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (hasChanges) "Simpan Pengaturan Kontrol Wilayah" else "Pengaturan Sudah Tersimpan")
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        // Quick bulk tools card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Pemindahan Massal Cepat",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Pindahkan seluruh data dari status 'Belum Diatur' atau gabungkan satu wilayah ke wilayah lain dalam sekali klik.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { onOpenBulkMove(RegionCatalog.UNASSIGNED_CODE) },
                    enabled = data.availableRegions.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pindahkan Semua Data 'Belum Diatur' ke Wilayah...")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun RegionPolicyToggleCard(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun RegionEditorDialog(
    editingRegion: RegionItem?,
    defaultColorIndex: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, shortLabel: String, description: String, colorIndex: Int) -> Unit
) {
    var name by remember(editingRegion) { mutableStateOf(editingRegion?.name.orEmpty()) }
    var shortLabel by remember(editingRegion) { mutableStateOf(editingRegion?.shortLabel.orEmpty()) }
    var description by remember(editingRegion) { mutableStateOf(editingRegion?.description.orEmpty()) }
    var colorIndex by remember(editingRegion) {
        mutableIntStateOf(editingRegion?.colorIndex ?: defaultColorIndex)
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (editingRegion == null) "Tambah Wilayah Baru" else "Edit Wilayah",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(60)
                        errorText = null
                    },
                    label = { Text("Nama Wilayah") },
                    placeholder = { Text("Contoh: Wilayah Utara / Pasar Baru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = shortLabel,
                    onValueChange = { shortLabel = it.take(16) },
                    label = { Text("Singkatan (opsional)") },
                    placeholder = { Text("Otomatis jika kosong, mis. W5 / UTR") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(200) },
                    label = { Text("Keterangan / Cakupan Area (opsional)") },
                    placeholder = { Text("Contoh: Kecamatan Kota & Pasar Induk") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Warna Identitas Wilayah",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RegionColorPalette.forEachIndexed { idx, (bg, fg) ->
                        val selected = idx == colorIndex
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(bg)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) fg else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { colorIndex = idx }
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Warna dipilih",
                                    tint = fg,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(fg)
                                )
                            }
                        }
                    }
                }
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) {
                        errorText = "Nama wilayah wajib diisi."
                    } else {
                        onSave(clean, shortLabel.trim(), description.trim(), colorIndex)
                    }
                },
                modifier = Modifier.testTag("region_editor_save_button")
            ) {
                Text(if (editingRegion == null) "Simpan Wilayah" else "Simpan Perubahan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun RegionDeleteDialog(
    region: RegionItem,
    availableRegions: List<RegionItem>,
    staffCount: Int,
    customerCount: Int,
    creditCount: Int,
    onDismiss: () -> Unit,
    onConfirmDelete: (reassignToRegionCode: String) -> Unit
) {
    val otherRegions = availableRegions.filter {
        !it.effectiveCode().equals(region.effectiveCode(), ignoreCase = true)
    }
    var reassignTarget by remember(region) { mutableStateOf(RegionCatalog.UNASSIGNED_CODE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hapus ${region.displayName()}?", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Saat ini terdapat $staffCount staf, $customerCount pelanggan/debitur, dan $creditCount kontrak di wilayah ini.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Pindahkan seluruh data & akun ke:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = reassignTarget.isEmpty(),
                        onClick = { reassignTarget = RegionCatalog.UNASSIGNED_CODE },
                        label = { Text("Belum Diatur") }
                    )
                    otherRegions.forEach { other ->
                        val code = other.effectiveCode()
                        FilterChip(
                            selected = reassignTarget.equals(code, ignoreCase = true),
                            onClick = { reassignTarget = code },
                            label = { Text(other.displayName()) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmDelete(reassignTarget) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_delete_region_mode_button")
            ) {
                Text("Hapus Wilayah")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun BulkMoveRegionDataDialog(
    sourceCode: String,
    availableRegions: List<RegionItem>,
    onDismiss: () -> Unit,
    onConfirmMove: (targetRegionCode: String, includeStaff: Boolean) -> Unit
) {
    val sourceLabel = RegionCatalog.labelForCode(availableRegions, sourceCode)
    val candidates = availableRegions.filter {
        !it.effectiveCode().equals(sourceCode, ignoreCase = true)
    }
    var targetCode by remember(sourceCode, availableRegions) {
        mutableStateOf(candidates.firstOrNull()?.effectiveCode() ?: RegionCatalog.UNASSIGNED_CODE)
    }
    var includeStaff by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pindahkan Semua Data", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pindahkan seluruh pelanggan/debitur, kontrak, barang/paket, dan riwayat dari \"$sourceLabel\" ke wilayah tujuan:",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    candidates.forEach { reg ->
                        val code = reg.effectiveCode()
                        FilterChip(
                            selected = targetCode.equals(code, ignoreCase = true),
                            onClick = { targetCode = code },
                            label = { Text(reg.displayName()) }
                        )
                    }
                    if (sourceCode.isNotEmpty()) {
                        FilterChip(
                            selected = targetCode.isEmpty(),
                            onClick = { targetCode = RegionCatalog.UNASSIGNED_CODE },
                            label = { Text("Belum Diatur") }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ikut pindahkan akun User & Kolektor",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = includeStaff, onCheckedChange = { includeStaff = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmMove(targetCode, includeStaff) },
                enabled = !targetCode.equals(sourceCode, ignoreCase = true),
                modifier = Modifier.testTag("confirm_bulk_move_region_button")
            ) {
                Text("Pindahkan Sekarang")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
