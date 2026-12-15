package com.bukukredit.bukukredit.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.AppUpdateRelease
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.OnlinePortalApkRelease
import com.bukukredit.bukukredit.data.model.StaffAllowedAppMode
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest
import com.bukukredit.bukukredit.data.model.SuperUserRenewalRequest
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.service.LocalAppSoundPlayer
import com.bukukredit.bukukredit.service.SoundEvent
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.Android17UpwardDrawerLayout
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.SmoothKeepAliveTabHost
import com.bukukredit.bukukredit.ui.theme.StyledBottomNavBar
import com.bukukredit.bukukredit.ui.theme.StyledNavTabSpec
import com.bukukredit.bukukredit.ui.theme.TactileNavItem
import com.bukukredit.bukukredit.util.MasterSecurityPreferences

enum class SuperAdminTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Ringkas", Icons.Rounded.Dashboard),
    USERS("User", Icons.Rounded.Group),
    AI_STUDIO("AI Studio", Icons.Rounded.AutoAwesome),
    BILLING("Sewa", Icons.Rounded.ReceiptLong),
    BROADCAST("Siaran", Icons.Rounded.Campaign),
    CONTROLS("Kontrol", Icons.Rounded.Security)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperAdminModeScreen(
    data: LedgerWorkspaceData,
    masterSecurityPrefs: MasterSecurityPreferences,
    isMutating: Boolean,
    snackbarHostState: SnackbarHostState,
    initialTab: SuperAdminTab = SuperAdminTab.OVERVIEW,
    onExitSuperAdmin: () -> Unit,
    onSwitchToAppMode: (AppOperatingMode) -> Unit,
    onOpenChat: (String?) -> Unit,
    onSaveSuperUserLicense: (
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
    onToggleActive: (String, Boolean, String) -> Unit,
    onDeleteLicense: (String) -> Unit,
    onBulkExtend: (Int, Boolean, () -> Unit) -> Unit,
    onBulkDeactivateExpired: () -> Unit,
    onSendExpiryReminders: (Int) -> Unit,
    onSaveBillingConfig: (String, String, String, String, String, Long, String, String, () -> Unit) -> Unit,
    onApproveRequest: (SuperUserRegistrationRequest, Int?) -> Unit,
    onRejectRequest: (SuperUserRegistrationRequest) -> Unit,
    onDeleteRequest: (SuperUserRegistrationRequest) -> Unit,
    onApproveRenewal: (SuperUserRenewalRequest, Int?) -> Unit,
    onRejectRenewal: (SuperUserRenewalRequest) -> Unit,
    onDeleteRenewal: (SuperUserRenewalRequest) -> Unit,
    onClearProcessedRenewals: () -> Unit,
    onSendBroadcast: (String, () -> Unit) -> Unit,
    onSaveGlobalControls: (Boolean, Int, Boolean, String, String, Int) -> Unit,
    onSaveAutoReply: (Boolean, String) -> Unit,
    onPublishAppUpdate: (String, Int, String, Long, String, String, Boolean, Boolean, () -> Unit) -> Unit,
    onToggleAppUpdateActive: (AppUpdateRelease, Boolean) -> Unit,
    onToggleAppUpdateMandatory: (AppUpdateRelease, Boolean) -> Unit,
    onDeleteAppUpdate: (AppUpdateRelease) -> Unit,
    onPublishOnlinePortalApk: (String, Int, String, Long, String, String, Boolean, (OnlinePortalApkRelease) -> Unit) -> Unit,
    onToggleOnlinePortalApkActive: (OnlinePortalApkRelease, Boolean) -> Unit,
    onResolvedOnlinePortalApkSize: (String, Long) -> Unit,
    onDeleteOnlinePortalApk: (OnlinePortalApkRelease) -> Unit,
    onMessage: (String) -> Unit,
    onChangeMasterPassword: (String, String, (Boolean, String) -> Unit) -> Unit,
    onConfigureMasterPin: (Boolean, String?, (Boolean, String) -> Unit) -> Unit,
    onUpdateSecurityToggles: (Boolean, Int, Boolean) -> Unit,
    onClearAuditLog: () -> Unit,
    onUpdateSuperUserAiFeatures: (SuperUserLicense, List<String>, () -> Unit) -> Unit = { _, _, _ -> },
    onBulkUpdateSuperUserAiFeatures: (List<String>, Boolean, () -> Unit) -> Unit = { _, _, _ -> },
    onUpdateSuperUserFirebaseAppCheckToken: (SuperUserLicense, String, () -> Unit) -> Unit = { _, _, _ -> },
    onBulkUpdateSuperUserFirebaseAppCheckToken: (String, Boolean, () -> Unit) -> Unit = { _, _, _ -> },
    onOpenAiBusinessHub: (AiBusinessHubTab) -> Unit = {},
    onOpenAiUxStudio: (AiUxStudioTab) -> Unit = {},
    onOpenHeatCalendar: () -> Unit = {},
    onOpenPasteWaTransaction: () -> Unit = {},
    onOpenPhotoToForm: () -> Unit = {},
    onToggleHideBalances: (Boolean) -> Unit = {},
    onApplyAppearance: (com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences) -> Unit = {},
    onRunLocalSelfHeal: () -> com.bukukredit.bukukredit.service.SelfHealCheckResult = {
        com.bukukredit.bukukredit.service.AppIntelligenceGuardian.runSelfHealingDiagnostics(null, false, {}, {})
    },
    onConfigureTransactionPin: (
        enable: Boolean,
        newPin: String?,
        requireForSensitive: Boolean,
        onResult: (Boolean, String) -> Unit
    ) -> Unit = { _, _, _, cb -> cb(false, "") },
    onToggleFullScreenAntiScreenshot: (Boolean) -> Unit = {}
) {
    // Hard fail-closed guard: Mode Super Admin is EXCLUSIVELY for Super User Utama
    if (!data.isMasterGoogleOwner || data.currentRole != WorkspaceRole.SUPER_USER) {
        onExitSuperAdmin()
        return
    }

    val tabs = SuperAdminTab.entries
    var currentTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    var openAddUserOnSwitch by remember { mutableStateOf(false) }
    var preselectedAiLicenseId by remember { mutableStateOf<String?>(null) }

    val appearance = LocalAppAppearance.current
    val haptic = LocalHapticFeedback.current
    val playSound = LocalAppSoundPlayer.current

    fun selectAdminTab(tab: SuperAdminTab) {
        if (currentTab != tab) {
            if (appearance.hapticFeedbackEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            playSound(SoundEvent.NAVIGATION)
            currentTab = tab
        }
    }

    BackHandler {
        if (currentTab != SuperAdminTab.OVERVIEW) {
            selectAdminTab(SuperAdminTab.OVERVIEW)
        } else {
            onExitSuperAdmin()
        }
    }

    val pendingTotal = data.pendingSuperUserRequests.size + data.pendingSuperUserRenewals.size
    val warningDays = (data.superUserBillingConfig?.expiryWarningDays ?: 3).coerceIn(1, 30)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    val latestSelectAdminTab by rememberUpdatedState(::selectAdminTab)
                    val bottomNavTabs = remember(tabs, currentTab, pendingTotal) {
                        tabs.map { tab ->
                            StyledNavTabSpec(
                                id = tab.name,
                                label = tab.label,
                                icon = tab.icon,
                                selected = currentTab == tab,
                                badgeCount = if (tab == SuperAdminTab.BILLING) pendingTotal else 0,
                                testTag = "super_admin_nav_${tab.name.lowercase()}",
                                onClick = { latestSelectAdminTab(tab) }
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
                activeTabKey = "SUPER_ADMIN_${currentTab.name}",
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Mode Super Admin",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(7.dp)
                                        .size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mode Super Admin",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (data.superUserBillingConfig?.maintenanceMode == true) {
                                        "MODE PEMELIHARAAN AKTIF"
                                    } else {
                                        "Pusat Kendali Super User Utama"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (data.superUserBillingConfig?.maintenanceMode == true) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { onOpenChat(null) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("super_admin_topbar_chat_button")
                            ) {
                                Icon(Icons.Rounded.Forum, contentDescription = "Buka Chat Super User")
                            }
                            FilledTonalButton(
                                onClick = onExitSuperAdmin,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("super_admin_exit_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ExitToApp,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Keluar", style = MaterialTheme.typography.labelMedium)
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
                            tabs.forEach { tab ->
                                val badgeCount = if (tab == SuperAdminTab.BILLING) pendingTotal else 0
                                TactileNavItem(
                                    selected = currentTab == tab,
                                    onClick = { selectAdminTab(tab) },
                                    icon = tab.icon,
                                    label = tab.label,
                                    badgeCount = badgeCount,
                                    modifier = Modifier
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                        .testTag("super_admin_rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    SmoothKeepAliveTabHost(
                        currentTab = currentTab,
                        allTabs = tabs,
                        onTabSelected = { selectAdminTab(it) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) { tab ->
                    when (tab) {
                        SuperAdminTab.OVERVIEW -> SuperAdminOverviewTab(
                            data = data,
                            warningDays = warningDays,
                            onGoToUsersAdd = {
                                openAddUserOnSwitch = true
                                selectAdminTab(SuperAdminTab.USERS)
                            },
                            onGoToTab = { selectAdminTab(it) },
                            onSwitchToAppMode = onSwitchToAppMode,
                            onExtendDays = { lic, days -> onExtendDays(lic, days) {} },
                            onSendExpiryReminders = onSendExpiryReminders,
                            onOpenDirectChat = { email -> onOpenChat(email) }
                        )

                        SuperAdminTab.USERS -> SuperAdminUsersTab(
                            licenses = data.superUserLicenses,
                            warningDays = warningDays,
                            onAddOrEditLicense = onSaveSuperUserLicense,
                            onExtendDays = onExtendDays,
                            onAdjustDeltaDays = onAdjustDeltaDays,
                            onSetExactDays = onSetExactDays,
                            onForceExpire = onForceExpire,
                            onResetPassword = onResetPassword,
                            onToggleActive = onToggleActive,
                            onDeleteLicense = onDeleteLicense,
                            onBulkExtend = onBulkExtend,
                            onBulkDeactivateExpired = onBulkDeactivateExpired,
                            onSendExpiryReminders = onSendExpiryReminders,
                            onOpenDirectChat = { email -> onOpenChat(email) },
                            onOpenAiAccessForLicense = { lic ->
                                preselectedAiLicenseId = lic.id
                                selectAdminTab(SuperAdminTab.AI_STUDIO)
                            },
                            openAddDialogInitially = openAddUserOnSwitch,
                            onConsumedOpenAdd = { openAddUserOnSwitch = false }
                        )

                        SuperAdminTab.AI_STUDIO -> SuperAdminAiAccessStudioTab(
                            data = data,
                            appearancePrefs = appearance,
                            masterSecurityPrefs = masterSecurityPrefs,
                            isMutating = isMutating,
                            preselectedLicenseId = preselectedAiLicenseId,
                            onConsumedPreselectedLicense = { preselectedAiLicenseId = null },
                            onUpdateSuperUserAiFeatures = onUpdateSuperUserAiFeatures,
                            onBulkUpdateSuperUserAiFeatures = onBulkUpdateSuperUserAiFeatures,
                            onUpdateSuperUserFirebaseAppCheckToken = onUpdateSuperUserFirebaseAppCheckToken,
                            onBulkUpdateSuperUserFirebaseAppCheckToken = onBulkUpdateSuperUserFirebaseAppCheckToken,
                            onOpenAiBusinessHub = onOpenAiBusinessHub,
                            onOpenAiUxStudio = onOpenAiUxStudio,
                            onOpenHeatCalendar = onOpenHeatCalendar,
                            onOpenPasteWaTransaction = onOpenPasteWaTransaction,
                            onOpenPhotoToForm = onOpenPhotoToForm,
                            onToggleHideBalances = onToggleHideBalances,
                            onApplyAppearance = onApplyAppearance,
                            onRunLocalSelfHeal = onRunLocalSelfHeal,
                            onConfigureTransactionPin = onConfigureTransactionPin,
                            onToggleFullScreenAntiScreenshot = onToggleFullScreenAntiScreenshot,
                            onOpenChat = onOpenChat,
                            onExitToWorkspace = onExitSuperAdmin,
                            onMessage = onMessage
                        )

                        SuperAdminTab.BILLING -> SuperAdminBillingAndRequestsTab(
                            billingConfig = data.superUserBillingConfig,
                            pendingRequests = data.pendingSuperUserRequests,
                            allRequests = data.allSuperUserRequests,
                            pendingRenewals = data.pendingSuperUserRenewals,
                            allRenewals = data.allSuperUserRenewals,
                            isMutating = isMutating,
                            onSaveBillingConfig = onSaveBillingConfig,
                            onApproveRequest = onApproveRequest,
                            onRejectRequest = onRejectRequest,
                            onDeleteRequest = onDeleteRequest,
                            onApproveRenewal = onApproveRenewal,
                            onRejectRenewal = onRejectRenewal,
                            onDeleteRenewal = onDeleteRenewal,
                            onClearProcessedRenewals = onClearProcessedRenewals
                        )

                        SuperAdminTab.BROADCAST -> SuperAdminBroadcastTab(
                            billingConfig = data.superUserBillingConfig,
                            licenses = data.superUserLicenses,
                            chats = data.superUserChats,
                            warningDays = warningDays,
                            isMutating = isMutating,
                            onSendBroadcast = onSendBroadcast,
                            onSaveAutoReply = onSaveAutoReply,
                            onSendExpiryReminders = onSendExpiryReminders,
                            onOpenChatThread = onOpenChat
                        )

                        SuperAdminTab.CONTROLS -> SuperAdminControlsTab(
                            billingConfig = data.superUserBillingConfig,
                            masterSecurityPrefs = masterSecurityPrefs,
                            appUpdateReleases = data.appUpdateReleases,
                            onlinePortalApkReleases = data.onlinePortalApkReleases,
                            isMutating = isMutating,
                            onSaveGlobalControls = onSaveGlobalControls,
                            onSaveAutoReply = onSaveAutoReply,
                            onPublishAppUpdate = onPublishAppUpdate,
                            onToggleAppUpdateActive = onToggleAppUpdateActive,
                            onToggleAppUpdateMandatory = onToggleAppUpdateMandatory,
                            onDeleteAppUpdate = onDeleteAppUpdate,
                            onPublishOnlinePortalApk = onPublishOnlinePortalApk,
                            onToggleOnlinePortalApkActive = onToggleOnlinePortalApkActive,
                            onResolvedOnlinePortalApkSize = onResolvedOnlinePortalApkSize,
                            onDeleteOnlinePortalApk = onDeleteOnlinePortalApk,
                            onMessage = onMessage,
                            onChangeMasterPassword = onChangeMasterPassword,
                            onConfigureMasterPin = onConfigureMasterPin,
                            onUpdateSecurityToggles = onUpdateSecurityToggles,
                            onClearAuditLog = onClearAuditLog,
                            onSwitchToAppMode = onSwitchToAppMode
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun SuperAdminOverviewTab(
    data: LedgerWorkspaceData,
    warningDays: Int,
    onGoToUsersAdd: () -> Unit,
    onGoToTab: (SuperAdminTab) -> Unit,
    onSwitchToAppMode: (AppOperatingMode) -> Unit,
    onExtendDays: (SuperUserLicense, Int) -> Unit,
    onSendExpiryReminders: (Int) -> Unit,
    onOpenDirectChat: (String) -> Unit
) {
    val nowMillis = remember(data.superUserLicenses) { System.currentTimeMillis() }
    val totalCount = data.superUserLicenses.size
    val activeList = remember(data.superUserLicenses, nowMillis) {
        data.superUserLicenses.filter { it.isUsable(nowMillis) }
    }
    val expiringList = remember(activeList, warningDays, nowMillis) {
        activeList
            .filter { it.remainingDaysCeil(nowMillis) <= warningDays }
            .sortedBy { it.expiresAtMillis }
    }
    val inactiveOrExpiredCount = totalCount - activeList.size
    val pendingQueueCount = data.pendingSuperUserRequests.size + data.pendingSuperUserRenewals.size
    val approvedRevenue = remember(data.allSuperUserRenewals) {
        data.allSuperUserRenewals
            .filter { it.statusEnum() == SuperUserRequestStatus.APPROVED }
            .sumOf { it.amountPaid }
    }
    val maintenanceOn = data.superUserBillingConfig?.maintenanceMode == true

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("super_admin_overview_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Executive Hero Header Card
        item(key = "overview_hero") {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "EKSKLUSIF SUPER USER UTAMA",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (maintenanceOn) {
                            Surface(
                                color = MaterialTheme.colorScheme.error,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "MAINTENANCE ON",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Pusat Kendali Super Admin",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Kelola seluruh Super User, batas mode aplikasi, kuota staf, perpanjangan sewa, siaran notifikasi, dan keamanan utama dari satu ruang terpisah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { onSwitchToAppMode(AppOperatingMode.KREDIT) },
                            color = Color.White.copy(alpha = 0.18f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Mode Kredit", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                        Surface(
                            onClick = { onSwitchToAppMode(AppOperatingMode.HUTANG_PIUTANG) },
                            color = Color.White.copy(alpha = 0.18f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Hutang Piutang", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // KPI Grid (3 rows of 2 cards)
        item(key = "overview_kpi_1") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SuperAdminKpiCard(
                    title = "Total Super User",
                    value = "$totalCount",
                    subtitle = "${activeList.size} aktif sekarang",
                    tint = MaterialTheme.colorScheme.primary,
                    icon = Icons.Rounded.Group,
                    onClick = { onGoToTab(SuperAdminTab.USERS) },
                    modifier = Modifier.weight(1f)
                )
                SuperAdminKpiCard(
                    title = "Segera Habis",
                    value = "${expiringList.size}",
                    subtitle = "Sisa ≤ $warningDays hari",
                    tint = LedgerTokens.DueSoonAmber,
                    icon = Icons.Rounded.Schedule,
                    onClick = { onGoToTab(SuperAdminTab.USERS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item(key = "overview_kpi_2") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SuperAdminKpiCard(
                    title = "Antrean Persetujuan",
                    value = "$pendingQueueCount",
                    subtitle = "${data.pendingSuperUserRequests.size} daftar • ${data.pendingSuperUserRenewals.size} sewa",
                    tint = if (pendingQueueCount > 0) LedgerTokens.OutflowRed else LedgerTokens.InflowGreen,
                    icon = Icons.Rounded.HowToReg,
                    onClick = { onGoToTab(SuperAdminTab.BILLING) },
                    modifier = Modifier.weight(1f)
                )
                SuperAdminKpiCard(
                    title = "Habis / Diblokir",
                    value = "$inactiveOrExpiredCount",
                    subtitle = "Tidak dapat login",
                    tint = LedgerTokens.OutflowRed,
                    icon = Icons.Rounded.Lock,
                    onClick = { onGoToTab(SuperAdminTab.USERS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item(key = "overview_kpi_3") {
            SuperAdminKpiCard(
                title = "Total Pendapatan Sewa Disetujui",
                value = FormatUtils.formatRupiah(approvedRevenue),
                subtitle = "Tarif aktif: ${FormatUtils.formatRupiah(data.superUserBillingConfig?.dailyPriceRupiah ?: 0L)} / hari",
                tint = LedgerTokens.InflowGreen,
                icon = Icons.Rounded.Payments,
                onClick = { onGoToTab(SuperAdminTab.BILLING) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Quick Actions Row
        item(key = "overview_quick_actions") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Aksi Cepat Super Admin", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onGoToUsersAdd,
                            modifier = Modifier.weight(1f).testTag("sa_overview_add_user")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Super User")
                        }
                        FilledTonalButton(
                            onClick = { onGoToTab(SuperAdminTab.BROADCAST) },
                            modifier = Modifier.weight(1f).testTag("sa_overview_broadcast")
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Siaran")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onGoToTab(SuperAdminTab.BILLING) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sewa & Tarif")
                        }
                        OutlinedButton(
                            onClick = { onGoToTab(SuperAdminTab.CONTROLS) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Kontrol Global")
                        }
                    }
                    Button(
                        onClick = { onGoToTab(SuperAdminTab.AI_STUDIO) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sa_overview_ai_studio")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "AI Studio • Izin Akses & ${com.bukukredit.bukukredit.data.model.AiManagedFeature.entries.size} Fitur AI",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FilledTonalButton(
                        onClick = { onGoToTab(SuperAdminTab.CONTROLS) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sa_overview_app_update")
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        val count = data.appUpdateReleases.size
                        Text(
                            text = if (count > 0) "Kirim & Kelola Update APK ($count Riwayat)" else "Kirim Update APK ke Super User",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Pending Alert Banner if any registrations/renewals await review
        if (pendingQueueCount > 0) {
            item(key = "overview_pending_banner") {
                Card(
                    onClick = { onGoToTab(SuperAdminTab.BILLING) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                    shape = MaterialTheme.shapes.large
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Column {
                                Text(
                                    "$pendingQueueCount Pengajuan Menunggu Persetujuan",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    "${data.pendingSuperUserRequests.size} pendaftaran baru • ${data.pendingSuperUserRenewals.size} bukti transfer sewa",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                        Text(
                            "Tinjau",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Expiring Soon Watchlist
        item(key = "overview_expiring_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pantauan Segera Habis (≤ $warningDays Hari)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (expiringList.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = { onSendExpiryReminders(warningDays) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ingatkan Semua", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (expiringList.isEmpty()) {
            item(key = "overview_expiring_empty") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LedgerTokens.InflowGreen)
                        Text(
                            text = "Semua Super User aktif masih memiliki sisa masa aktif lebih dari $warningDays hari.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(items = expiringList, key = { "exp_${it.id}" }) { lic ->
                val rem = lic.remainingDaysCeil(nowMillis)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, LedgerTokens.DueSoonAmber.copy(alpha = 0.5f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(lic.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Sisa $rem hari • ${FormatUtils.formatDate(lic.expiresAtMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LedgerTokens.DueSoonAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = { onExtendDays(lic, 7) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) { Text("+7 Hr", style = MaterialTheme.typography.labelSmall) }
                            FilledTonalButton(
                                onClick = { onExtendDays(lic, 30) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) { Text("+30 Hr", style = MaterialTheme.typography.labelSmall) }
                            IconButton(
                                onClick = { onOpenDirectChat(lic.email) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Forum, contentDescription = "Chat Super User", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SuperAdminKpiCard(
    title: String,
    value: String,
    subtitle: String,
    tint: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = tint,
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
    }
}
