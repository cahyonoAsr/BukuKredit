package com.bukukredit.bukukredit.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Print
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Surface
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.data.firebase.AuthManager
import com.bukukredit.bukukredit.data.firebase.SyncConnectionState
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.StaffAllowedAppMode
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest
import com.bukukredit.bukukredit.data.model.SuperUserRenewalRequest
import com.bukukredit.bukukredit.data.model.WorkspaceInvite
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppThemeMode
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.data.preferences.ScreenCoverPreferences
import com.bukukredit.bukukredit.data.preferences.ScreenCoverTheme
import com.bukukredit.bukukredit.BuildConfig
import com.bukukredit.bukukredit.R
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.ui.res.stringResource
import com.bukukredit.bukukredit.service.AppSoundPreferences
import com.bukukredit.bukukredit.service.BackupBundle
import com.bukukredit.bukukredit.service.BluetoothPrinterInfo
import com.bukukredit.bukukredit.service.BluetoothPrinterManager
import com.bukukredit.bukukredit.service.PrinterConnectionState
import com.bukukredit.bukukredit.service.PrinterPaperWidth
import com.bukukredit.bukukredit.service.PrinterSettings
import com.bukukredit.bukukredit.service.ReminderNotificationHelper
import com.bukukredit.bukukredit.service.SdCardBackupManager
import com.bukukredit.bukukredit.service.SuperUserBackgroundNotificationEngine
import com.bukukredit.bukukredit.service.SuperUserNotificationStateStore
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.Android17UpwardDrawerLayout
import com.bukukredit.bukukredit.ui.theme.BindScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.ButtonActionIcon
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.LocalBottomNavOverlayClearance
import com.bukukredit.bukukredit.ui.theme.PackButtonIcon
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.ui.theme.crystalGlassBackdrop
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.BiometricAuthHelper
import com.bukukredit.bukukredit.service.BiometricAvailability
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import com.bukukredit.bukukredit.util.MasterSecurityPreferences
import com.bukukredit.bukukredit.util.rememberDecodedImageBitmap
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    data: LedgerWorkspaceData,
    printerManager: BluetoothPrinterManager,
    sdCardManager: SdCardBackupManager,
    appearancePrefs: AppAppearancePreferences,
    soundPrefs: AppSoundPreferences = AppSoundPreferences(),
    receiptPrefs: ReceiptDisplayPreferences,
    calculatorRates: CalculatorRatePreferences = CalculatorRatePreferences(),
    masterSecurityPrefs: MasterSecurityPreferences = MasterSecurityPreferences(),
    screenCoverPrefs: ScreenCoverPreferences = ScreenCoverPreferences(),
    onSaveCalculatorRates: (CalculatorRatePreferences, () -> Unit) -> Unit = { _, done -> done() },
    onConfigureTransactionPin: (
        enable: Boolean,
        newPin: String?,
        requireForSensitive: Boolean,
        onResult: (Boolean, String) -> Unit
    ) -> Unit = { _, _, _, cb -> cb(false, "Pengaturan PIN tidak tersedia") },
    onToggleKeepScreenOn: (Boolean) -> Unit = {},
    onToggleFullScreenAntiScreenshot: (Boolean) -> Unit = {},
    onSaveScreenCover: (ScreenCoverPreferences) -> Unit = {},
    onLaunchScreenCoverNow: () -> Unit = {},
    onPreviewScreenCoverTheme: (ScreenCoverTheme) -> Unit = {},
    onSaveAppearance: (AppAppearancePreferences) -> Unit,
    onResetAppearance: () -> Unit,
    onPickGalleryBackground: () -> Unit = {},
    onSaveSoundPrefs: (AppSoundPreferences) -> Unit = {},
    onResetSoundPrefs: () -> Unit = {},
    onSaveReceiptPrefs: (ReceiptDisplayPreferences) -> Unit,
    onLogoutStaffSession: () -> Unit,
    onSwitchAppMode: (AppOperatingMode) -> Unit = {},
    onOpenSuperAdminMode: () -> Unit = {},
    onOpenRegionDivisionMode: (RegionDivisionTab) -> Unit = {},
    onToggleManualOfflineMode: (Boolean) -> Unit = {},
    onSyncNow: () -> Unit = {},
    onEditOwnAccount: (
        displayName: String,
        phone: String,
        ktpNumber: String,
        address: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        newPasswordPlain: String?,
        onDone: () -> Unit
    ) -> Unit,
    onSaveDirectStaffAccount: (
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
    onDeleteDirectStaffAccount: (String) -> Unit,
    onOpenRegionAssignment: () -> Unit = {},
    onOpenManageRegions: () -> Unit = {},
    onOpenRenewalSheet: () -> Unit = {},
    onUpdateStoreProfile: (
        storeName: String,
        storePhone: String,
        storeAddress: String,
        storeLogoBase64: String?,
        receiptFooterNote: String?,
        firstPartySignatureBase64: String?,
        defaultWitness1Name: String?,
        defaultWitness1SignatureBase64: String?,
        defaultWitness2Name: String?,
        defaultWitness2SignatureBase64: String?
    ) -> Unit,
    onUpdateAgreementTemplate: (String) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onBuildBackupBundle: (photoFolderHint: String) -> BackupBundle?,
    onRestoreJson: (String) -> Unit,
    onSwitchWorkspace: (String) -> Unit,
    onInviteMember: (email: String, name: String, role: WorkspaceRole, onDone: () -> Unit) -> Unit,
    onAcceptInvite: (WorkspaceInvite) -> Unit,
    onRevokeInvite: (String) -> Unit,
    onUpdateMemberRole: (String, WorkspaceRole) -> Unit,
    onToggleMemberActive: (String, Boolean) -> Unit,
    onRemoveMember: (String) -> Unit,
    onLeaveWorkspace: (String) -> Unit,
    onSignOutGoogleAccount: () -> Unit = {},
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = Firebase.auth.currentUser

    var storeName by remember(data.profile?.storeName) {
        mutableStateOf(data.profile?.storeName ?: "Usaha Kredit Saya")
    }
    var storePhone by remember(data.profile?.storePhone) {
        mutableStateOf(data.profile?.storePhone ?: "")
    }
    var storeAddress by remember(data.profile?.storeAddress) {
        mutableStateOf(data.profile?.storeAddress ?: "")
    }
    var storeLogoBase64 by remember(data.profile?.storeLogoBase64) {
        mutableStateOf(data.profile?.storeLogoBase64 ?: "")
    }
    var receiptFooterNote by remember(data.profile?.receiptFooterNote) {
        mutableStateOf(data.profile?.receiptFooterNote ?: "Simpan kwitansi ini sebagai bukti pembayaran sah.")
    }
    var firstPartySigBase64 by remember(data.profile?.firstPartySignatureBase64) {
        mutableStateOf(data.profile?.firstPartySignatureBase64 ?: "")
    }
    var defaultWitness1Name by remember(data.profile?.defaultWitness1Name) {
        mutableStateOf(data.profile?.defaultWitness1Name ?: "")
    }
    var defaultWitness1SigBase64 by remember(data.profile?.defaultWitness1SignatureBase64) {
        mutableStateOf(data.profile?.defaultWitness1SignatureBase64 ?: "")
    }
    var defaultWitness2Name by remember(data.profile?.defaultWitness2Name) {
        mutableStateOf(data.profile?.defaultWitness2Name ?: "")
    }
    var defaultWitness2SigBase64 by remember(data.profile?.defaultWitness2SignatureBase64) {
        mutableStateOf(data.profile?.defaultWitness2SignatureBase64 ?: "")
    }

    val printerSettings by printerManager.settingsFlow.collectAsStateWithLifecycle(
        initialValue = PrinterSettings()
    )
    val printerConnectionState by printerManager.connectionState.collectAsStateWithLifecycle()
    val savedPrinter = printerSettings.savedPrinter
    var showPrinterPicker by remember { mutableStateOf(false) }
    var isTestPrinting by remember { mutableStateOf(false) }

    var confirmSignOutGoogle by remember { mutableStateOf(false) }
    var showEditTemplateDialog by remember { mutableStateOf(false) }
    var showEditOwnAccountDialog by remember { mutableStateOf(false) }
    var showReceiptCustomizeDialog by remember { mutableStateOf(false) }
    var showTransactionPinDialog by remember { mutableStateOf(false) }
    var activeAccountSigTarget by remember { mutableStateOf<AccountSignatureTarget?>(null) }

    val ownFaceBase64 = if (data.currentRole == WorkspaceRole.SUPER_USER) {
        data.profile?.superUserFacePhotoBase64.orEmpty()
    } else {
        data.activeStaffAccount?.facePhotoBase64.orEmpty()
    }
    val ownFaceBmp = rememberDecodedImageBitmap(ownFaceBase64)
    val firstPartyBmp = rememberDecodedImageBitmap(firstPartySigBase64)
    val witness1Bmp = rememberDecodedImageBitmap(defaultWitness1SigBase64)
    val witness2Bmp = rememberDecodedImageBitmap(defaultWitness2SigBase64)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleReminder(true)
            ReminderNotificationHelper.scheduleDailyReminder(context, true)
            ReminderNotificationHelper.showDueRemindersNotification(context, data.credits)
            onMessage("Pengingat jatuh tempo diaktifkan")
        } else {
            onToggleReminder(false)
            onMessage("Izin notifikasi diperlukan untuk pengingat jatuh tempo")
        }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) {
            showPrinterPicker = true
        } else {
            onMessage("Izin Bluetooth ditolak")
        }
    }

    val scrollState = rememberScrollState()
    BindScrollPerformanceGate(scrollState)
    val isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG

    val bottomClearance = LocalBottomNavOverlayClearance.current

    Android17UpwardDrawerLayout(
        activeTabKey = "SETTINGS",
        topHeader = {
            Text(
                text = "Pengaturan & Akun",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    ) {
        val density = LocalDensity.current
        val settingsAppearance = LocalAppAppearance.current
        var floatingAccountHeightPx by remember { mutableIntStateOf(0) }
        val listTopPadding = if (floatingAccountHeightPx > 0) {
            with(density) { floatingAccountHeightPx.toDp() } + 8.dp
        } else {
            152.dp
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(
                        state = scrollState,
                        flingBehavior = rememberSmoothVerticalFlingBehavior()
                    )
                    .padding(start = 16.dp, end = 16.dp, top = listTopPadding, bottom = bottomClearance + 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Masa Aktif Super User + Perpanjang Sewa for every Google account other than saputragadel@gmail.com
                val ownLicense = data.ownSuperUserLicense
                if (!data.isMasterGoogleOwner) {
                    if (ownLicense != null) {
                        SuperUserActivePeriodBanner(
                            license = ownLicense,
                            compact = true,
                            warningDays = (data.superUserBillingConfig?.expiryWarningDays ?: 3).coerceIn(1, 30),
                            onRenewClick = onOpenRenewalSheet
                        )
                    } else {
                        OutlinedButton(
                            onClick = onOpenRenewalSheet,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_open_renewal_button")
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Perpanjang Sewa Super User")
                        }
                    }
                }

        // Update Aplikasi Card (with expandable version history) for non-master Super Users
        if (!data.isMasterGoogleOwner &&
            data.currentRole == WorkspaceRole.SUPER_USER &&
            data.appUpdateReleases.any { it.active }
        ) {
            SuperUserAppUpdateCard(
                releases = data.appUpdateReleases,
                showHistoryToggle = true,
                onMessage = onMessage
            )
        }

        // Mode Aplikasi Switcher (Mode Kredit Barang vs Mode Hutang Piutang — Data 100% Terpisah dalam 1 Akun)
        Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isHutangMode) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = if (isHutangMode) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Mode Aplikasi",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Kredit Barang & Hutang Piutang (Data Terpisah)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            color = if (isHutangMode) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = data.appMode.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isHutangMode) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (data.canSwitchAppMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppOperatingMode.entries.forEach { modeOption ->
                                val selected = data.appMode == modeOption
                                val accentColor = if (modeOption == AppOperatingMode.HUTANG_PIUTANG) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                                val containerColor = if (selected) {
                                    if (modeOption == AppOperatingMode.HUTANG_PIUTANG) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    }
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                                val contentColor = if (selected) {
                                    if (modeOption == AppOperatingMode.HUTANG_PIUTANG) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                                Surface(
                                    color = containerColor,
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable {
                                            if (!selected) onSwitchAppMode(modeOption)
                                        }
                                        .testTag(
                                            if (modeOption == AppOperatingMode.HUTANG_PIUTANG) {
                                                "switch_mode_hutang_button"
                                            } else {
                                                "switch_mode_kredit_button"
                                            }
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (modeOption == AppOperatingMode.HUTANG_PIUTANG) {
                                                    Icons.Rounded.AccountBalanceWallet
                                                } else {
                                                    Icons.Rounded.Storefront
                                                },
                                                contentDescription = null,
                                                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Mode aktif",
                                                    tint = accentColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = modeOption.shortLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = contentColor
                                        )
                                        Text(
                                            text = if (modeOption == AppOperatingMode.HUTANG_PIUTANG) {
                                                "Harian, Mingguan & Bulanan"
                                            } else {
                                                "Kredit Barang, Stok & DP"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) contentColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Semua data pelanggan/debitur, barang/paket pinjaman, kontrak, angsuran, arus kas & laporan dipisahkan total seperti dua aplikasi berbeda dalam satu akun.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Exclusive 3rd Workspace Mode: Mode Super Admin — ONLY rendered for Super User Utama
                        if (data.isMasterGoogleOwner && data.currentRole == WorkspaceRole.SUPER_USER) {
                            val pendingCount = data.pendingSuperUserRequests.size + data.pendingSuperUserRenewals.size
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onOpenSuperAdminMode() }
                                    .testTag("switch_mode_super_admin_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.AdminPanelSettings,
                                                contentDescription = "Mode Super Admin",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Mode Super Admin",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = "Eksklusif Utama",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (pendingCount > 0) {
                                                Surface(
                                                    color = LedgerTokens.OutflowRed,
                                                    shape = RoundedCornerShape(999.dp)
                                                ) {
                                                    Text(
                                                        text = "$pendingCount",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        val pendingParts = buildList {
                                            if (data.pendingSuperUserRequests.isNotEmpty()) {
                                                add("${data.pendingSuperUserRequests.size} pendaftaran Super User baru")
                                            }
                                            if (data.pendingSuperUserRenewals.isNotEmpty()) {
                                                add("${data.pendingSuperUserRenewals.size} perpanjangan sewa")
                                            }
                                        }
                                        Text(
                                            text = if (pendingParts.isNotEmpty()) {
                                                "Menunggu persetujuan: ${pendingParts.joinToString(" • ")}. Total ${data.superUserLicenses.size} Super User terdaftar."
                                            } else {
                                                "Kelola seluruh Super User, batas fitur, tarif & bukti sewa, siaran, kebijakan cloud & keamanan utama (${data.superUserLicenses.size} Super User)."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Masuk Mode Super Admin",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Aktif: ${data.appMode.labelId}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Mode aplikasi untuk akun ${data.currentRole.labelId} diatur oleh Super User pada menu Edit Akun & Akses.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Dedicated Mode Bagi Data ke Wilayah — available to ALL Super Users
                    if (data.currentRole == WorkspaceRole.SUPER_USER) {
                        val unassignedTotal = (data.regionCustomerCounts[RegionCatalog.UNASSIGNED_CODE] ?: 0) +
                            (data.regionCreditCounts[RegionCatalog.UNASSIGNED_CODE] ?: 0)
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onOpenRegionDivisionMode(RegionDivisionTab.OVERVIEW) }
                                .testTag("switch_mode_region_division_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondary,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Map,
                                            contentDescription = "Mode Bagi Data ke Wilayah",
                                            tint = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Mode Bagi Data ke Wilayah",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        if (unassignedTotal > 0) {
                                            Surface(
                                                color = LedgerTokens.DueSoonAmber,
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = "$unassignedTotal",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "Tambah/edit/hapus wilayah, pindahkan data massal, atur wilayah User & Kolektor, dan kontrol isolasi (${data.availableRegions.size} wilayah aktif).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.86f)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Masuk Mode Bagi Data ke Wilayah",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

        // Direct User & Kolektor Account Management (No Invite Needed + Deep Super User Permissions + Dynamic Wilayah Isolation)
        DirectStaffManagementCard(
            data = data,
            onSaveStaffAccount = onSaveDirectStaffAccount,
            onDeleteStaffAccount = onDeleteDirectStaffAccount,
            onOpenRegionAssignment = { onOpenRegionDivisionMode(RegionDivisionTab.TRANSFER) },
            onOpenManageRegions = { onOpenRegionDivisionMode(RegionDivisionTab.OVERVIEW) }
        )

        // Mode Offline & Sinkronisasi Otomatis Card
        run {
            val liveManualOffline by com.bukukredit.bukukredit.service.OfflineAiConnectivity.manualOfflineFlow.collectAsStateWithLifecycle()
            val rawSyncInfo = data.syncStatus
            val syncInfo = remember(rawSyncInfo, liveManualOffline) {
                if (rawSyncInfo.isManualOfflineMode == liveManualOffline) {
                    rawSyncInfo
                } else {
                    val connState = when {
                        liveManualOffline || !rawSyncInfo.isNetworkOnline -> SyncConnectionState.OFFLINE_LOCAL
                        rawSyncInfo.pendingWritesCount > 0 -> SyncConnectionState.SYNCING
                        else -> SyncConnectionState.ONLINE_SYNCED
                    }
                    rawSyncInfo.copy(
                        connectionState = connState,
                        isManualOfflineMode = liveManualOffline
                    )
                }
            }
            val (sIcon, sColor, sTitle) = when (syncInfo.connectionState) {
                SyncConnectionState.ONLINE_SYNCED -> Triple(
                    Icons.Rounded.CloudDone,
                    LedgerTokens.InflowGreen,
                    "Online • Semua Data Tersinkron"
                )
                SyncConnectionState.SYNCING -> Triple(
                    Icons.Rounded.Sync,
                    LedgerTokens.DueSoonAmber,
                    "Menyinkronkan ${syncInfo.pendingWritesCount} Data..."
                )
                SyncConnectionState.OFFLINE_LOCAL -> Triple(
                    Icons.Rounded.CloudOff,
                    LedgerTokens.OutflowRed,
                    if (syncInfo.isManualOfflineMode) "Mode Offline Manual Aktif" else "Offline • Tersimpan di Memori HP"
                )
            }
            CollapsibleSettingsDropdownCard(
                title = "Mode Offline & Sinkron Otomatis",
                subtitle = sTitle,
                icon = sIcon,
                iconTint = sColor,
                subtitleColor = sColor,
                badgeText = if (syncInfo.pendingWritesCount > 0) "${syncInfo.pendingWritesCount} tunda" else if (syncInfo.isManualOfflineMode) "Offline" else "Auto",
                badgeContainerColor = sColor.copy(alpha = 0.14f),
                badgeContentColor = sColor,
                headerTestTag = "settings_dropdown_offline_sync"
            ) {
                    Text(
                        text = if (syncInfo.pendingWritesCount > 0) {
                            "Menunggu sinkronisasi: ${syncInfo.pendingWritesCount} data (${syncInfo.pendingSummary}). Data aman tersimpan di cache lokal 100 MB dan otomatis diunggah saat online."
                        } else {
                            "Cache lokal persisten aktif (100 MB). Anda tetap bisa mencatat pelanggan, kredit, cicilan, dan kas saat tanpa sinyal — otomatis tersinkron ke cloud begitu online."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (syncInfo.lastSyncedAtMillis > 0L) {
                        Text(
                            text = "Terakhir tersinkron: ${FormatUtils.formatDateTime(syncInfo.lastSyncedAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Surface(
                        onClick = { onToggleManualOfflineMode(!syncInfo.isManualOfflineMode) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (syncInfo.isManualOfflineMode) {
                            LedgerTokens.OutflowRed.copy(alpha = 0.10f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (syncInfo.isManualOfflineMode) {
                                LedgerTokens.OutflowRed.copy(alpha = 0.40f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                // Shield horizontal thumb drags on Switch/Row from SwipeNavigationEngine
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        event.changes.forEach { change ->
                                            if (change.positionChanged()) {
                                                change.consume()
                                            }
                                        }
                                    }
                                }
                            }
                            .testTag("toggle_manual_offline_row")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (syncInfo.isManualOfflineMode) {
                                        "Mode Offline Manual: AKTIF"
                                    } else {
                                        "Mode Offline Manual (Simpan Lokal)"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (syncInfo.isManualOfflineMode) {
                                        LedgerTokens.OutflowRed
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = "Ketuk di mana saja pada baris ini untuk mengaktifkan/mematikan secara instan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = syncInfo.isManualOfflineMode,
                                onCheckedChange = { next -> onToggleManualOfflineMode(next) },
                                modifier = Modifier.testTag("toggle_manual_offline_switch")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = { onToggleManualOfflineMode(!syncInfo.isManualOfflineMode) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (syncInfo.isManualOfflineMode) {
                                    LedgerTokens.InflowGreen.copy(alpha = 0.16f)
                                } else {
                                    LedgerTokens.OutflowRed.copy(alpha = 0.14f)
                                },
                                contentColor = if (syncInfo.isManualOfflineMode) {
                                    LedgerTokens.InflowGreen
                                } else {
                                    LedgerTokens.OutflowRed
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("toggle_manual_offline_button")
                        ) {
                            Icon(
                                imageVector = if (syncInfo.isManualOfflineMode) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (syncInfo.isManualOfflineMode) "Kembali Online" else "Aktifkan Offline",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = onSyncNow,
                            enabled = !syncInfo.isManualOfflineMode,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_sync_now_button")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (syncInfo.pendingWritesCount > 0) {
                                    "Sinkron (${syncInfo.pendingWritesCount})"
                                } else {
                                    "Sinkronkan"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
            }
        }

        // Tampilan Kaca Kristal, Latar Galeri (Tajam Tanpa Blur), Mode Malam & Sembunyikan Navigasi Bawah
        run {
            val isDarkSelected = appearancePrefs.themeMode == AppThemeMode.DARK ||
                appearancePrefs.themeMode == AppThemeMode.GLASS_DARK ||
                appearancePrefs.themeMode == AppThemeMode.AMOLED ||
                appearancePrefs.themeMode == AppThemeMode.MIDNIGHT ||
                appearancePrefs.themeMode == AppThemeMode.FOREST ||
                appearancePrefs.themeMode == AppThemeMode.NEON_CYBER ||
                appearancePrefs.themeMode == AppThemeMode.AURORA_GLASS
            val hasCustomBg = appearancePrefs.customBackgroundImagePath.isNotBlank()
            CollapsibleSettingsDropdownCard(
                title = "Tampilan Kaca Kristal & Latar Galeri",
                subtitle = buildString {
                    append(if (hasCustomBg) "Foto galeri aktif (latar tajam)" else "Latar Nova Studio default")
                    append(" • ")
                    append(if (appearancePrefs.hideBottomNavBar) "Dock bawah disembunyikan" else "Dock bawah tampil")
                },
                icon = Icons.Rounded.Palette,
                badgeText = if (hasCustomBg) "Galeri" else "Kaca",
                headerTestTag = "settings_dropdown_crystal_appearance"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mode Malam",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Ubah nuansa kaca kristal terang atau gelap",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = isDarkSelected,
                            onCheckedChange = { dark ->
                                onSaveAppearance(
                                    appearancePrefs.copy(
                                        themeMode = if (dark) AppThemeMode.GLASS_DARK else AppThemeMode.GLASS_LIGHT
                                    )
                                )
                            },
                            modifier = Modifier.testTag("settings_dark_mode_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sembunyikan Navigasi Bawah",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Gunakan menu Navigasi Atas untuk berpindah halaman",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = appearancePrefs.hideBottomNavBar,
                            onCheckedChange = { hide ->
                                onSaveAppearance(appearancePrefs.copy(hideBottomNavBar = hide))
                            },
                            modifier = Modifier.testTag("settings_hide_bottom_nav_switch")
                        )
                    }

                    Button(
                        onClick = onPickGalleryBackground,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("settings_pick_gallery_bg_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ganti Latar Belakang dari Galeri")
                    }

                    OutlinedButton(
                        onClick = onResetAppearance,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("settings_reset_default_appearance_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kembali ke Default Tampilan")
                    }
                }
            }
        }

        // Pengaturan Suara Lengkap & 50 Efek Suara Unik
        SoundSettingsCard(
            soundPrefs = soundPrefs,
            activeAppMode = data.appMode,
            onSaveSoundPrefs = onSaveSoundPrefs,
            onResetSoundPrefs = onResetSoundPrefs
        )

        // Keamanan Transaksi Sensitif (PIN 6 Digit + Biometrik) & Layar Tetap Menyala
        run {
            val isPinConfigured = masterSecurityPrefs.pinEnabled && masterSecurityPrefs.pinHash.isNotBlank()
            val isSensitivePinActive = isPinConfigured && masterSecurityPrefs.requirePinForSensitiveActions
            val isKeepScreenOn = appearancePrefs.keepScreenOn
            val guardianSnap by AppIntelligenceGuardian.snapshot.collectAsStateWithLifecycle()
            val biometricAvailable = remember(context) {
                BiometricAuthHelper.checkAvailability(context) == BiometricAvailability.AVAILABLE
            }
            val activeBadgeText = when {
                isSensitivePinActive && isKeepScreenOn -> "PIN & Layar Aktif"
                isSensitivePinActive -> "PIN Aktif"
                isKeepScreenOn -> "Layar Menyala"
                else -> "Standar"
            }
            val activeBadgeColor = if (isSensitivePinActive || isKeepScreenOn) {
                LedgerTokens.InflowGreen
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }

            CollapsibleSettingsDropdownCard(
                title = "PIN Transaksi Sensitif & Layar Menyala",
                subtitle = buildString {
                    append(if (isSensitivePinActive) "PIN 6 digit aktif" else "PIN transaksi nonaktif")
                    append(" • ")
                    append(if (isKeepScreenOn) "Layar tetap menyala" else "Layar hemat daya")
                },
                icon = Icons.Rounded.Security,
                iconTint = if (isSensitivePinActive) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary,
                badgeText = activeBadgeText,
                badgeContainerColor = if (isSensitivePinActive || isKeepScreenOn) {
                    LedgerTokens.InflowGreen.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                badgeContentColor = activeBadgeColor,
                headerTestTag = "settings_dropdown_pin_and_screen"
            ) {
                // 1. PIN Transaksi Sensitif (6 Digit)
                Surface(
                    color = if (isSensitivePinActive) {
                        LedgerTokens.InflowGreen.copy(alpha = 0.08f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSensitivePinActive) {
                            LedgerTokens.InflowGreen.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            event.changes.forEach { change ->
                                                if (change.positionChanged()) change.consume()
                                            }
                                        }
                                    }
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (isSensitivePinActive) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "PIN Transaksi Sensitif (6 Digit)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Minta PIN sebelum batal cicilan, ubah/hapus kredit, hapus pelanggan/barang, ubah bunga, & pulihkan backup",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = isSensitivePinActive,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        if (isPinConfigured) {
                                            onConfigureTransactionPin(true, null, true) { _, msg ->
                                                if (msg.isNotBlank()) onMessage(msg)
                                            }
                                        } else {
                                            showTransactionPinDialog = true
                                        }
                                    } else {
                                        onConfigureTransactionPin(true, null, false) { _, msg ->
                                            if (msg.isNotBlank()) onMessage(msg)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("settings_sensitive_pin_switch")
                            )
                        }

                        FilledTonalButton(
                            onClick = { showTransactionPinDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("settings_configure_transaction_pin_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isPinConfigured) "Kelola / Ganti PIN 6 Digit" else "Buat PIN Transaksi 6 Digit",
                                maxLines = 1
                            )
                        }

                        if (biometricAvailable) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(Unit) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Main)
                                                event.changes.forEach { change ->
                                                    if (change.positionChanged()) change.consume()
                                                }
                                            }
                                        }
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fingerprint,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Verifikasi Sidik Jari / Wajah",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Gunakan biometrik perangkat untuk konfirmasi transaksi sensitif",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Switch(
                                    checked = guardianSnap.settings.biometricPromptEnabled,
                                    onCheckedChange = { checked ->
                                        AppIntelligenceGuardian.updateSettings {
                                            it.copy(biometricPromptEnabled = checked)
                                        }
                                        onMessage(
                                            if (checked) "Verifikasi biometrik transaksi diaktifkan"
                                            else "Verifikasi biometrik transaksi dimatikan"
                                        )
                                    },
                                    modifier = Modifier.testTag("settings_biometric_tx_switch")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            event.changes.forEach { change ->
                                                if (change.positionChanged()) change.consume()
                                            }
                                        }
                                    }
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhonelinkLock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Anti-Screenshot Seluruh Layar",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Blokir tangkapan & rekaman layar di semua halaman aplikasi",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = masterSecurityPrefs.screenSecurityFlagEnabled,
                                onCheckedChange = { checked -> onToggleFullScreenAntiScreenshot(checked) },
                                modifier = Modifier.testTag("settings_full_anti_screenshot_switch")
                            )
                        }
                    }
                }

                // 2. Layar Tetap Menyala (Keep Screen On)
                Surface(
                    onClick = { onToggleKeepScreenOn(!isKeepScreenOn) },
                    color = if (isKeepScreenOn) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isKeepScreenOn) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    event.changes.forEach { change ->
                                        if (change.positionChanged()) change.consume()
                                    }
                                }
                            }
                        }
                        .testTag("settings_keep_screen_on_row")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = if (isKeepScreenOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Layar Tetap Menyala",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isKeepScreenOn) {
                                        "Aktif — layar tidak otomatis tidur saat aplikasi dibuka (otomatis hemat bila baterai ≤5% atau panas)"
                                    } else {
                                        "Nonaktif — layar mengikuti waktu tidur HP agar baterai lebih hemat"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = isKeepScreenOn,
                            onCheckedChange = { checked -> onToggleKeepScreenOn(checked) },
                            modifier = Modifier.testTag("settings_keep_screen_on_switch")
                        )
                    }
                }
            }
        }

        // Animasi Penutup Layar Penuh (5 Tema Animasi Unik + 1 Tema Jam Digital Hitam AMOLED)
        CollapsibleSettingsDropdownCard(
            title = "Animasi Penutup Layar Penuh",
            subtitle = if (screenCoverPrefs.enabled) {
                "Aktif • ${screenCoverPrefs.theme.labelId} (${ScreenCoverPreferences.formatTimeoutLabel(screenCoverPrefs.idleTimeoutSeconds)})"
            } else {
                "5 tema animasi unik + 1 tema jam digital hitam AMOLED full layar"
            },
            icon = Icons.Rounded.NightsStay,
            badgeText = if (screenCoverPrefs.enabled) "Aktif" else "6 Tema",
            headerTestTag = "settings_dropdown_screen_cover"
        ) {
            ScreenCoverSettingsContent(
                prefs = screenCoverPrefs,
                isTransactionPinConfigured = masterSecurityPrefs.pinEnabled && masterSecurityPrefs.pinHash.isNotBlank(),
                onUpdatePrefs = onSaveScreenCover,
                onLaunchNow = onLaunchScreenCoverNow,
                onLaunchThemePreview = onPreviewScreenCoverTheme
            )
        }

        // Device Permissions & Stability Card (All Roles)
        DevicePermissionsSettingsCard(onMessage = onMessage)

        // Pengaturan Bunga Kalkulator Harian, Mingguan & Bulanan (Khusus Super User)
        if (data.currentRole == WorkspaceRole.SUPER_USER) {
            CalculatorRateSettingsCard(
                calculatorRates = calculatorRates,
                masterSecurityPrefs = masterSecurityPrefs,
                onSaveCalculatorRates = onSaveCalculatorRates
            )
        }

        // Tampilan Kwitansi Digital (terpisah dari Paket Tema)
        CollapsibleSettingsDropdownCard(
            title = "Tampilan Kwitansi Digital",
            subtitle = "Atur header, stempel, dan informasi pada kwitansi",
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            badgeText = "Kwitansi",
            headerTestTag = "settings_dropdown_receipt_appearance"
        ) {
            OutlinedButton(
                onClick = { showReceiptCustomizeDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_receipt_appearance_button")
            ) {
                PackButtonIcon(action = ButtonActionIcon.RECEIPT, iconSize = 18.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Atur Tampilan Kwitansi", maxLines = 1)
            }
        }

        if (data.permissions.canManageStoreSettings) {
            // Identitas Usaha, Logo Usaha, Catatan Bawah Kwitansi & TTD Pihak Pertama
            CollapsibleSettingsDropdownCard(
                title = "Identitas Usaha & Header Kwitansi",
                subtitle = "${storeName.ifBlank { "Belum diatur" }} • Logo, TTD, Saksi & Template",
                icon = Icons.Rounded.Storefront,
                headerTestTag = "settings_dropdown_store_identity"
            ) {
                        StandalonePhotoPickerCard(
                            title = "Logo Usaha (Tampil di Kwitansi & PDF)",
                            icon = Icons.Rounded.Storefront,
                            base64 = storeLogoBase64,
                            testTagPrefix = "store_logo",
                            maxDimensionPx = 512,
                            maxBase64Chars = 200_000,
                            onPhotoChanged = { storeLogoBase64 = it }
                        )

                        OutlinedTextField(
                            value = storeName,
                            onValueChange = { storeName = it },
                            label = { Text("Nama Usaha / Toko") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = storePhone,
                            onValueChange = { storePhone = it },
                            label = { Text("No. Telepon / WhatsApp Toko") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = storeAddress,
                            onValueChange = { storeAddress = it },
                            label = { Text("Alamat Usaha") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = receiptFooterNote,
                            onValueChange = { receiptFooterNote = it.take(300) },
                            label = { Text("Catatan Bawah Kwitansi (Footer)") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("receipt_footer_note_input")
                        )

                        HorizontalDivider()

                        // Default First Party Signature for Legal Agreements
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tanda Tangan Pihak Pertama (Toko)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (firstPartyBmp != null) {
                                IconButton(
                                    onClick = { firstPartySigBase64 = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus TTD Pihak Pertama",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        if (firstPartyBmp != null) {
                            Image(
                                bitmap = firstPartyBmp,
                                contentDescription = "Tanda Tangan Pihak Pertama",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                            )
                        }
                        OutlinedButton(
                            onClick = { activeAccountSigTarget = AccountSignatureTarget.FIRST_PARTY },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_first_party_sig_button")
                        ) {
                            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (firstPartyBmp == null) "Atur / Foto TTD Pihak Pertama" else "Ubah / Foto TTD Pihak Pertama")
                        }

                        HorizontalDivider()

                        // Default Witness 1 & Witness 2 (Auto-fill in Catat Kredit & Detail Cicilan)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.People,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Saksi I & Saksi II Default (Otomatis di Kredit & Cicilan)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Nama dan tanda tangan / foto TTD Saksi I & II di sini akan tampil otomatis pada Catat Kredit, Detail Cicilan, dan PDF Perjanjian.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Saksi I
                        OutlinedTextField(
                            value = defaultWitness1Name,
                            onValueChange = { defaultWitness1Name = it.take(80) },
                            label = { Text("Nama Saksi I (Default)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_witness1_name_input")
                        )
                        if (witness1Bmp != null) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Image(
                                    bitmap = witness1Bmp,
                                    contentDescription = "Tanda Tangan Saksi I",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(78.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White)
                                )
                                IconButton(
                                    onClick = { defaultWitness1SigBase64 = "" },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus TTD Saksi I",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { activeAccountSigTarget = AccountSignatureTarget.WITNESS_1 },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_witness1_sig_button")
                        ) {
                            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (witness1Bmp == null) "Atur / Foto TTD Saksi I" else "Ubah / Foto TTD Saksi I")
                        }

                        // Saksi II
                        OutlinedTextField(
                            value = defaultWitness2Name,
                            onValueChange = { defaultWitness2Name = it.take(80) },
                            label = { Text("Nama Saksi II (Default)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_witness2_name_input")
                        )
                        if (witness2Bmp != null) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Image(
                                    bitmap = witness2Bmp,
                                    contentDescription = "Tanda Tangan Saksi II",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(78.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White)
                                )
                                IconButton(
                                    onClick = { defaultWitness2SigBase64 = "" },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus TTD Saksi II",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { activeAccountSigTarget = AccountSignatureTarget.WITNESS_2 },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_witness2_sig_button")
                        ) {
                            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (witness2Bmp == null) "Atur / Foto TTD Saksi II" else "Ubah / Foto TTD Saksi II")
                        }

                        Button(
                            onClick = {
                                onUpdateStoreProfile(
                                    storeName,
                                    storePhone,
                                    storeAddress,
                                    storeLogoBase64,
                                    receiptFooterNote,
                                    firstPartySigBase64,
                                    defaultWitness1Name,
                                    defaultWitness1SigBase64,
                                    defaultWitness2Name,
                                    defaultWitness2SigBase64
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_store_identity_button")
                        ) {
                            Text("Simpan Identitas, Logo, Saksi & Footer")
                        }

                        OutlinedButton(
                            onClick = { showEditTemplateDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("edit_default_agreement_template_button")
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Template Perjanjian Kredit Hukum Indonesia")
                        }
            }

            // SD Card / External Storage Backup (Folder: Buku Kredit + Foto Buku Kredit terpisah)
            SdCardBackupCard(
                sdCardManager = sdCardManager,
                onBuildBackupBundle = onBuildBackupBundle,
                onRestoreJson = onRestoreJson,
                onMessage = onMessage,
                canRestore = true
            )
        } else {
            if (data.permissions.canExportBackup) {
                SdCardBackupCard(
                    sdCardManager = sdCardManager,
                    onBuildBackupBundle = onBuildBackupBundle,
                    onRestoreJson = onRestoreJson,
                    onMessage = onMessage,
                    canRestore = false
                )
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Identitas Usaha & Pemulihan Terkunci", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Anda login sebagai ${data.currentRole.labelId}. Hanya Super User yang dapat mengubah identitas toko atau memulihkan cadangan data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Notification Settings (Due Date + Always-On Super User Background Alerts)
        run {
            var superBgEnabled by remember {
                mutableStateOf(SuperUserNotificationStateStore.isBackgroundAlertsEnabled(context))
            }
            var checkingSuperAlerts by remember { mutableStateOf(false) }
            val hasNotifPerm = ReminderNotificationHelper.hasNotificationPermission(context)
            val dailyReminderOn = data.personalProfile?.reminderEnabled ?: (data.profile?.reminderEnabled == true)

            CollapsibleSettingsDropdownCard(
                title = "Notifikasi & Pengingat Otomatis",
                subtitle = if (dailyReminderOn) "Pengingat jatuh tempo harian aktif" else "Pengingat jatuh tempo harian mati",
                icon = Icons.Rounded.NotificationsActive,
                badgeText = if (dailyReminderOn) "Aktif" else "Mati",
                badgeContainerColor = if (dailyReminderOn) LedgerTokens.InflowGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                badgeContentColor = if (dailyReminderOn) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                headerTestTag = "settings_dropdown_notifications"
            ) {
                    if (data.currentRole == WorkspaceRole.SUPER_USER) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Notifikasi Latar Belakang Super User", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Munculkan notifikasi pesan, pengumuman, perpanjangan sewa, pendaftaran & undangan walau aplikasi tidak dibuka",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = superBgEnabled,
                                onCheckedChange = { checked ->
                                    if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !ReminderNotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    superBgEnabled = checked
                                    SuperUserNotificationStateStore.setBackgroundAlertsEnabled(context, checked)
                                    ReminderNotificationHelper.scheduleSuperUserBackgroundSync(context, checked)
                                    SuperUserBackgroundNotificationEngine.refreshRealtimeListeners(context)
                                    onMessage(
                                        if (checked) "Notifikasi latar belakang Super User diaktifkan"
                                        else "Notifikasi latar belakang Super User dimatikan"
                                    )
                                },
                                modifier = Modifier.testTag("super_user_bg_notif_switch")
                            )
                        }
                        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("grant_notif_permission_button")
                            ) {
                                Text("Izinkan Notifikasi Android Sekarang")
                            }
                        }
                        OutlinedButton(
                            enabled = !checkingSuperAlerts,
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ReminderNotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    checkingSuperAlerts = true
                                    scope.launch {
                                        val count = SuperUserBackgroundNotificationEngine.checkOnceInBackground(context)
                                        checkingSuperAlerts = false
                                        onMessage(
                                            if (count > 0) "$count notifikasi Super User baru ditampilkan di bilah status"
                                            else "Semua notifikasi Super User sudah sinkron (tidak ada yang baru)"
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("check_super_user_notif_now_button")
                        ) {
                            Text(if (checkingSuperAlerts) "Memeriksa Notifikasi..." else "Cek Notifikasi Super User Sekarang")
                        }
                        AlwaysOnBackgroundMonitorControls(onMessage = onMessage)
                        if (data.isMasterGoogleOwner) {
                            MasterEmailForwarderCard(onMessage = onMessage)
                        }
                        HorizontalDivider()
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notifikasi Tagihan Harian", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Ingatkan otomatis jika ada cicilan jatuh tempo hari ini atau terlambat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = dailyReminderOn,
                            onCheckedChange = { checked ->
                                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ReminderNotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onToggleReminder(checked)
                                    ReminderNotificationHelper.scheduleDailyReminder(context, checked)
                                    onMessage(if (checked) "Pengingat harian diaktifkan" else "Pengingat harian dimatikan")
                                }
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ReminderNotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val shown = ReminderNotificationHelper.showDueRemindersNotification(context, data.credits)
                                onMessage(
                                    if (shown) "Notifikasi pengingat dikirim ke bilah status"
                                    else "Saat ini tidak ada cicilan yang jatuh tempo hari ini atau terlambat"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Cek & Kirim Pengingat Sekarang")
                    }
                    HorizontalDivider()
                    FirebaseTokenInfoCard(
                        onMessage = onMessage,
                        embedded = true
                    )
            }
        }

        // Bluetooth Printer Setup
        run {
            val isPrinterConnected = printerConnectionState is PrinterConnectionState.Connected
            CollapsibleSettingsDropdownCard(
                title = "Printer Thermal Bluetooth",
                subtitle = if (savedPrinter != null) {
                    "${savedPrinter.name} • ${printerSettings.paperWidth.label}"
                } else {
                    "Belum ada printer dipilih • 58mm / 80mm ESC/POS"
                },
                icon = Icons.Rounded.Print,
                badgeText = when {
                    isPrinterConnected -> "Terhubung"
                    savedPrinter != null -> printerSettings.paperWidth.label
                    else -> "Belum"
                },
                badgeContainerColor = if (isPrinterConnected) LedgerTokens.InflowGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer,
                badgeContentColor = if (isPrinterConnected) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onPrimaryContainer,
                headerTestTag = "settings_dropdown_printer"
            ) {
                    Text(
                        text = if (savedPrinter != null) {
                            "Printer tersimpan: ${savedPrinter.name} (${savedPrinter.address})"
                        } else {
                            "Belum ada printer dipilih. Pindai printer thermal 58mm/80mm di sekitar Anda untuk menyambungkan."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (savedPrinter != null) {
                        val (connLabel, connContainer, connContent) = when (val st = printerConnectionState) {
                            is PrinterConnectionState.Connected -> Triple(
                                "Terhubung ke ${st.printer.name}",
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            is PrinterConnectionState.Connecting -> Triple(
                                "Menyambungkan ke ${st.deviceName}...",
                                MaterialTheme.colorScheme.secondaryContainer,
                                MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            is PrinterConnectionState.Error -> Triple(
                                st.message,
                                MaterialTheme.colorScheme.errorContainer,
                                MaterialTheme.colorScheme.onErrorContainer
                            )
                            PrinterConnectionState.Disconnected -> Triple(
                                "Status: Siap disambungkan (Terputus)",
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = connContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = connLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = connContent,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val isConnecting = printerConnectionState is PrinterConnectionState.Connecting
                                val isConnected = printerConnectionState is PrinterConnectionState.Connected
                                TextButton(
                                    enabled = !isConnecting,
                                    onClick = {
                                        if (isConnected) {
                                            scope.launch {
                                                printerManager.disconnect()
                                                onMessage("Koneksi printer Bluetooth diputus")
                                            }
                                        } else if (!printerManager.hasPermissions()) {
                                            btPermissionLauncher.launch(BluetoothPrinterManager.requiredPermissions())
                                        } else {
                                            scope.launch {
                                                printerManager.connect(savedPrinter)
                                                    .onSuccess { onMessage("Berhasil terhubung ke ${it.name}") }
                                                    .onFailure { err -> onMessage(err.localizedMessage ?: "Gagal menyambungkan printer") }
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("printer_connect_toggle_button")
                                ) {
                                    Text(
                                        when {
                                            isConnecting -> "Proses..."
                                            isConnected -> "Putuskan"
                                            else -> "Sambungkan"
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Text("Lebar Kertas Thermal", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrinterPaperWidth.entries.forEach { width ->
                            FilterChip(
                                selected = printerSettings.paperWidth == width,
                                onClick = {
                                    scope.launch {
                                        printerManager.savePaperWidth(width)
                                        onMessage("Ukuran kertas diatur ke ${width.label}")
                                    }
                                },
                                label = { Text(width.label) },
                                modifier = Modifier.testTag("printer_width_${width.columns}")
                            )
                        }
                    }

                    Text("Jumlah Salinan Cetak", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "1x (Pelanggan)", 2 to "2x (Pelanggan + Arsip)").forEach { (copies, label) ->
                            FilterChip(
                                selected = printerSettings.receiptCopies == copies,
                                onClick = {
                                    scope.launch {
                                        printerManager.saveReceiptCopies(copies)
                                        onMessage("Salinan struk diatur ke $label")
                                    }
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("printer_copies_$copies")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Potong Kertas Otomatis (Auto-Cut)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Kirim perintah potong parsial ESC/POS setelah cetak (khusus printer 80mm / auto-cutter)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = printerSettings.autoCutPaper,
                            onCheckedChange = { checked ->
                                scope.launch {
                                    printerManager.setAutoCutPaper(checked)
                                    onMessage(
                                        if (checked) "Auto-cut kertas thermal diaktifkan"
                                        else "Auto-cut kertas thermal dimatikan"
                                    )
                                }
                            },
                            modifier = Modifier.testTag("auto_cut_paper_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cetak Struk Otomatis", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Langsung cetak ke printer tersimpan setelah pembayaran cicilan dicatat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = printerSettings.autoPrintOnPayment,
                            enabled = savedPrinter != null,
                            onCheckedChange = { checked ->
                                scope.launch {
                                    printerManager.setAutoPrintOnPayment(checked)
                                    onMessage(
                                        if (checked) "Cetak struk otomatis diaktifkan"
                                        else "Cetak struk otomatis dimatikan"
                                    )
                                }
                            },
                            modifier = Modifier.testTag("auto_print_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (printerManager.hasPermissions()) {
                                    showPrinterPicker = true
                                } else {
                                    btPermissionLauncher.launch(BluetoothPrinterManager.requiredPermissions())
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("choose_printer_button")
                        ) {
                            Text(if (savedPrinter == null) "Pindai & Pilih" else "Ganti / Pindai")
                        }

                        Button(
                            onClick = {
                                val target = savedPrinter
                                if (target == null) {
                                    onMessage("Pilih printer Bluetooth terlebih dahulu")
                                } else if (!printerManager.hasPermissions()) {
                                    btPermissionLauncher.launch(BluetoothPrinterManager.requiredPermissions())
                                } else {
                                    scope.launch {
                                        isTestPrinting = true
                                        val res = printerManager.printTestPage(target.address, data.profile)
                                        isTestPrinting = false
                                        res.onSuccess {
                                            onMessage("Tes cetak berhasil dikirim ke ${target.name}")
                                        }.onFailure { err ->
                                            onMessage(err.localizedMessage ?: "Gagal tes cetak printer")
                                        }
                                    }
                                }
                            },
                            enabled = savedPrinter != null && !isTestPrinting,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("test_print_button")
                        ) {
                            if (isTestPrinting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Tes Cetak")
                            }
                        }
                    }
            }
        }

        // App Version Footer at the bottom of Akun screen
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(14.dp),
            border = cardBorderForAppearance(settingsAppearance) ?: BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_app_version_footer")
        ) {
            val latestUpdate = data.latestActiveAppUpdate
            val hasNewerUpdate = latestUpdate != null && latestUpdate.versionCode > BuildConfig.VERSION_CODE
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Informasi versi aplikasi",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Versi ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = if (hasNewerUpdate) {
                        LedgerTokens.DueSoonAmber.copy(alpha = 0.15f)
                    } else {
                        LedgerTokens.InflowGreen.copy(alpha = 0.14f)
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (hasNewerUpdate) {
                            "Update v${latestUpdate.versionName}"
                        } else {
                            "v${BuildConfig.VERSION_NAME}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (hasNewerUpdate) LedgerTokens.DueSoonAmber else LedgerTokens.InflowGreen,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
            }

            // Floating & pinned Active Account Info Card (Keterangan Akun)
            val hasAccountCrystalBlur = com.bukukredit.bukukredit.ui.theme.LocalCrystalBackdropState.current.blurredWallpaper != null &&
                settingsAppearance.blurCardsEnabled
            val floatingBorder = if (hasAccountCrystalBlur) {
                null
            } else {
                cardBorderForAppearance(settingsAppearance) ?: BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { if (it.height != floatingAccountHeightPx) floatingAccountHeightPx = it.height }
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = com.bukukredit.bukukredit.ui.theme.TOP_CONTENT_GAP_1MM_DP
                    )
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (hasAccountCrystalBlur) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = floatingBorder,
                    shadowElevation = if (hasAccountCrystalBlur) 0.dp else 4.dp,
                    tonalElevation = if (hasAccountCrystalBlur) 0.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (hasAccountCrystalBlur) {
                                Modifier.crystalGlassBackdrop(
                                    cornerRadiusDp = 18.dp,
                                    drawCrystalRim = true
                                )
                            } else {
                                Modifier
                            }
                        )
                ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (ownFaceBmp != null) {
                                Image(
                                    bitmap = ownFaceBmp,
                                    contentDescription = "Foto wajah akun aktif",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = data.staffSession.displayName.ifBlank {
                                    currentUser?.displayName?.ifBlank { "Pemilik Usaha" } ?: "Pengguna Aktif"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ID: ${data.staffSession.username.ifBlank { currentUser?.email.orEmpty() }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val liveAccountManualOffline by com.bukukredit.bukukredit.service.OfflineAiConnectivity.manualOfflineFlow.collectAsStateWithLifecycle()
                            val effectiveSyncState = when {
                                liveAccountManualOffline || !data.syncStatus.isNetworkOnline -> SyncConnectionState.OFFLINE_LOCAL
                                data.syncStatus.pendingWritesCount > 0 -> SyncConnectionState.SYNCING
                                else -> SyncConnectionState.ONLINE_SYNCED
                            }
                            val (syncIcon, syncColor) = when (effectiveSyncState) {
                                SyncConnectionState.ONLINE_SYNCED -> Icons.Rounded.CloudDone to LedgerTokens.InflowGreen
                                SyncConnectionState.SYNCING -> Icons.Rounded.Sync to LedgerTokens.DueSoonAmber
                                SyncConnectionState.OFFLINE_LOCAL -> Icons.Rounded.CloudOff to LedgerTokens.OutflowRed
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = { onToggleManualOfflineMode(!liveAccountManualOffline) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = syncColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, syncColor.copy(alpha = 0.35f)),
                                    modifier = Modifier.testTag("settings_quick_offline_toggle_chip")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(syncIcon, contentDescription = null, tint = syncColor, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (liveAccountManualOffline) {
                                                "Mode Offline Aktif (Ketuk -> Online)"
                                            } else {
                                                "${effectiveSyncState.labelId} (Ketuk -> Offline)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = syncColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        RoleBadgePill(role = data.currentRole)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { showEditOwnAccountDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("edit_own_account_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit Akun", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onLogoutStaffSession,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("logout_role_session_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ganti Peran", style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { confirmSignOutGoogle = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("sign_out_button")
                        ) {
                            Text("Keluar", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
                }
            }
        }
    }

    if (showEditOwnAccountDialog) {
        EditOwnAccountDialog(
            data = data,
            onDismiss = { showEditOwnAccountDialog = false },
            onSave = onEditOwnAccount
        )
    }

    if (showReceiptCustomizeDialog) {
        ReceiptCustomizationDialog(
            current = receiptPrefs,
            previewProfile = data.profile,
            isHutangMode = data.appMode == AppOperatingMode.HUTANG_PIUTANG,
            onDismiss = { showReceiptCustomizeDialog = false },
            onSave = onSaveReceiptPrefs
        )
    }

    val sigTarget = activeAccountSigTarget
    if (sigTarget != null) {
        SignaturePadDialog(
            title = sigTarget.title,
            onDismiss = { activeAccountSigTarget = null },
            onSave = { base64 ->
                val nextFirstParty = if (sigTarget == AccountSignatureTarget.FIRST_PARTY) base64 else firstPartySigBase64
                val nextW1 = if (sigTarget == AccountSignatureTarget.WITNESS_1) base64 else defaultWitness1SigBase64
                val nextW2 = if (sigTarget == AccountSignatureTarget.WITNESS_2) base64 else defaultWitness2SigBase64
                firstPartySigBase64 = nextFirstParty
                defaultWitness1SigBase64 = nextW1
                defaultWitness2SigBase64 = nextW2
                activeAccountSigTarget = null
                onUpdateStoreProfile(
                    storeName,
                    storePhone,
                    storeAddress,
                    storeLogoBase64,
                    receiptFooterNote,
                    nextFirstParty,
                    defaultWitness1Name,
                    nextW1,
                    defaultWitness2Name,
                    nextW2
                )
            }
        )
    }

    if (showPrinterPicker) {
        BluetoothPrinterPickerDialog(
            printerManager = printerManager,
            selectedAddress = savedPrinter?.address,
            onSelect = { printer ->
                showPrinterPicker = false
                scope.launch {
                    printerManager.savePreferredPrinter(printer)
                    onMessage("Printer ${printer.name} disimpan sebagai default")
                }
            },
            onDismiss = { showPrinterPicker = false },
            onMessage = onMessage
        )
    }

    if (confirmSignOutGoogle) {
        AlertDialog(
            onDismissRequest = { confirmSignOutGoogle = false },
            title = { Text("Keluar dari Akun Google Cloud?") },
            text = { Text("Anda dapat masuk kembali kapan saja atau berganti akun Google Cloud lain.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmSignOutGoogle = false
                        onLogoutStaffSession()
                        AuthManager.signOut(CredentialManager.create(context), scope)
                        onSignOutGoogleAccount()
                    }
                ) { Text("Keluar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOutGoogle = false }) { Text("Batal") }
            }
        )
    }

    if (showEditTemplateDialog) {
        val currentTemplate = data.profile?.agreementTemplate?.takeIf { it.isNotBlank() }
            ?: CreditAgreementHelper.DEFAULT_TEMPLATE
        EditAgreementTextDialog(
            title = "Template Perjanjian Kredit Default",
            initialText = currentTemplate,
            showTemplatePlaceholderHelpers = true,
            canSaveAsDefaultTemplate = false,
            onDismiss = { showEditTemplateDialog = false },
            onSave = { updated ->
                showEditTemplateDialog = false
                onUpdateAgreementTemplate(updated)
            },
            onResetDefault = {
                showEditTemplateDialog = false
                onUpdateAgreementTemplate(CreditAgreementHelper.DEFAULT_TEMPLATE)
            }
        )
    }

    if (showTransactionPinDialog) {
        TransactionPinSetupDialog(
            masterSecurityPrefs = masterSecurityPrefs,
            onConfigureTransactionPin = onConfigureTransactionPin,
            onMessage = onMessage,
            onDismiss = { showTransactionPinDialog = false }
        )
    }
}

@Composable
private fun TransactionPinSetupDialog(
    masterSecurityPrefs: MasterSecurityPreferences,
    onConfigureTransactionPin: (
        enable: Boolean,
        newPin: String?,
        requireForSensitive: Boolean,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isCurrentlyEnabled = masterSecurityPrefs.pinEnabled && masterSecurityPrefs.pinHash.isNotBlank()
    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var requireSensitive by remember(masterSecurityPrefs) {
        mutableStateOf(if (isCurrentlyEnabled) masterSecurityPrefs.requirePinForSensitiveActions else true)
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (isCurrentlyEnabled) "Kelola PIN Transaksi 6 Digit" else "Buat PIN Transaksi 6 Digit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "PIN 6 digit dienkripsi PBKDF2-SHA256 lokal dan diminta sebelum transaksi sensitif (batal cicilan, ubah/hapus kredit, ubah bunga kalkulator, hapus pelanggan/barang, atau pulihkan backup).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        pinInput = raw.filter { it.isDigit() }.take(6)
                        errorText = null
                    },
                    label = {
                        Text(
                            if (isCurrentlyEnabled) "PIN Baru 6 Digit (kosongkan jika tidak ubah)"
                            else "Masukkan PIN 6 Digit"
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_pin_input")
                )

                OutlinedTextField(
                    value = confirmPinInput,
                    onValueChange = { raw ->
                        confirmPinInput = raw.filter { it.isDigit() }.take(6)
                        errorText = null
                    },
                    label = { Text("Konfirmasi PIN 6 Digit") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transaction_pin_confirm_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wajib PIN untuk Transaksi Sensitif",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Batal cicilan, edit/hapus kredit, ubah bunga, hapus data, & restore",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = requireSensitive,
                        onCheckedChange = { requireSensitive = it },
                        modifier = Modifier.testTag("transaction_pin_require_sensitive_switch")
                    )
                }

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (isCurrentlyEnabled) {
                    OutlinedButton(
                        onClick = {
                            onConfigureTransactionPin(false, null, false) { ok, msg ->
                                if (ok) {
                                    onMessage(msg)
                                    onDismiss()
                                } else {
                                    errorText = msg
                                }
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("transaction_pin_disable_button")
                    ) {
                        Text("Nonaktifkan PIN Transaksi")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val enteringNewPin = pinInput.isNotEmpty() || !isCurrentlyEnabled
                    if (enteringNewPin) {
                        if (pinInput.length != 6) {
                            errorText = "PIN harus tepat 6 digit angka."
                            return@Button
                        }
                        if (pinInput != confirmPinInput) {
                            errorText = "Konfirmasi PIN tidak sama."
                            return@Button
                        }
                    }
                    onConfigureTransactionPin(
                        true,
                        pinInput.takeIf { it.isNotEmpty() },
                        requireSensitive
                    ) { ok, msg ->
                        if (ok) {
                            onMessage(msg)
                            onDismiss()
                        } else {
                            errorText = msg
                        }
                    }
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("transaction_pin_save_button")
            ) {
                Text("Simpan PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

private enum class AccountSignatureTarget(val title: String) {
    FIRST_PARTY("Tanda Tangan Pihak Pertama (Toko)"),
    WITNESS_1("Tanda Tangan Saksi I (Default)"),
    WITNESS_2("Tanda Tangan Saksi II (Default)")
}

