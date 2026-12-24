package com.bukukredit.bukukredit

import android.Manifest
import android.app.Activity
import android.content.ContextWrapper
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.view.MotionEvent
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import android.os.SystemClock
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bukukredit.bukukredit.ui.theme.LocalBottomNavOverlayClearance
import com.bukukredit.bukukredit.ui.theme.LocalTopCurvedBoundaryClearance
import com.bukukredit.bukukredit.ui.theme.topCurvedBoundaryClearanceFor
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bukukredit.bukukredit.data.firebase.AuthManager
import com.bukukredit.bukukredit.data.firebase.BukuKreditRepository
import com.bukukredit.bukukredit.data.firebase.SyncConnectionState
import com.bukukredit.bukukredit.data.firebase.FirestoreProvider
import com.bukukredit.bukukredit.data.firebase.NetworkSyncMonitor
import com.bukukredit.bukukredit.data.firebase.WorkspaceAccessRepository
import com.bukukredit.bukukredit.data.firebase.configureAppCheck
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.data.preferences.AmbientMotionStyle
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppCustomizationStore
import com.bukukredit.bukukredit.data.preferences.AppThemeMode
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.data.preferences.CardStylePreset
import com.bukukredit.bukukredit.data.preferences.NavBarStylePreset
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.preferences.ScreenCoverPreferences
import com.bukukredit.bukukredit.data.preferences.ScreenCoverTheme
import com.bukukredit.bukukredit.ui.screens.LocalRegisteredIdentities
import android.os.Build
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.service.AdaptiveBatteryProfile
import com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.AppSoundEngine
import com.bukukredit.bukukredit.service.AppSoundPreferences
import com.bukukredit.bukukredit.service.AppUpdateDownloader
import com.bukukredit.bukukredit.service.BiometricAuthHelper
import com.bukukredit.bukukredit.service.BiometricAvailability
import com.bukukredit.bukukredit.service.BluetoothPrinterManager
import com.bukukredit.bukukredit.service.CreditAgreementPdfGenerator
import com.bukukredit.bukukredit.service.GlobalCrashRecoveryManager
import com.bukukredit.bukukredit.service.InAppSuperUserAlert
import com.bukukredit.bukukredit.service.LocalAppSoundPlayer
import com.bukukredit.bukukredit.service.PrinterSettings
import com.bukukredit.bukukredit.service.ReminderNotificationHelper
import com.bukukredit.bukukredit.service.RemoteConfigSduiEngine
import com.bukukredit.bukukredit.service.SdCardBackupManager
import com.bukukredit.bukukredit.service.SdCardBackupPreferences
import com.bukukredit.bukukredit.service.SoundEvent
import com.bukukredit.bukukredit.service.SuperUserBackgroundNotificationEngine
import com.bukukredit.bukukredit.service.SuperUserNotificationStateStore
import com.bukukredit.bukukredit.ui.MainViewModel
import com.bukukredit.bukukredit.ui.UiState
import com.bukukredit.bukukredit.ui.components.FullScreenCoverOverlay
import com.bukukredit.bukukredit.ui.components.TopNavigationMenuOverlay
import com.bukukredit.bukukredit.ui.components.WorkspaceLoadingSkeleton
import com.bukukredit.bukukredit.ui.screens.AppUpdatePromptDialog
import com.bukukredit.bukukredit.ui.screens.AuthScreen
import com.bukukredit.bukukredit.ui.screens.BadDebtCustomersModal
import com.bukukredit.bukukredit.ui.screens.CatalogScreen
import com.bukukredit.bukukredit.ui.screens.CreditAgreementHelper
import com.bukukredit.bukukredit.ui.screens.CreditCalculatorSheet
import com.bukukredit.bukukredit.ui.screens.CreditDraftPrefill
import com.bukukredit.bukukredit.ui.screens.CreditsScreen
import com.bukukredit.bukukredit.ui.screens.DashboardScreen
import com.bukukredit.bukukredit.data.model.ChatMediaType
import com.bukukredit.bukukredit.ui.screens.DailyRemittanceDialog
import com.bukukredit.bukukredit.ui.screens.InAppAlertQuickAction
import com.bukukredit.bukukredit.ui.screens.InAppSuperUserAlertOverlay
import com.bukukredit.bukukredit.ui.screens.ManageRegionsDialog
import com.bukukredit.bukukredit.ui.screens.MasterPinPromptDialog
import com.bukukredit.bukukredit.ui.screens.PendingSuperUserRegistration
import com.bukukredit.bukukredit.ui.screens.ReceiptBottomSheet
import com.bukukredit.bukukredit.ui.screens.RegionDataAssignmentDialog
import com.bukukredit.bukukredit.ui.screens.RegionDivisionTab
import com.bukukredit.bukukredit.ui.screens.RegionDivisionWorkspaceHost
import com.bukukredit.bukukredit.ui.screens.ReportsScreen
import com.bukukredit.bukukredit.ui.screens.RoleLoginScreen
import com.bukukredit.bukukredit.ui.screens.SettingsScreen
import com.bukukredit.bukukredit.ui.screens.SoundSettingsModalDialog
import com.bukukredit.bukukredit.ui.screens.SuperAdminTab
import com.bukukredit.bukukredit.ui.screens.SuperAdminWorkspaceHost
import com.bukukredit.bukukredit.ui.screens.SuperUserChatSheet
import com.bukukredit.bukukredit.ui.screens.SuperUserRenewalSheet
import com.bukukredit.bukukredit.ui.screens.WorkspaceErrorFallbackCard
import com.bukukredit.bukukredit.ui.theme.AnimatedAmbientBackdrop
import com.bukukredit.bukukredit.ui.theme.AnimatedNavIcon
import com.bukukredit.bukukredit.ui.theme.AppIconPackResolver
import com.bukukredit.bukukredit.ui.theme.AppNavTabKey
import com.bukukredit.bukukredit.ui.theme.BukuKreditTheme
import com.bukukredit.bukukredit.ui.theme.CrystalBackdropState
import com.bukukredit.bukukredit.ui.theme.DisplayRefreshCoordinator
import com.bukukredit.bukukredit.ui.theme.LocalBadDebtCount
import com.bukukredit.bukukredit.ui.theme.LocalCrystalBackdropState
import com.bukukredit.bukukredit.ui.theme.LocalOpenBadDebtRegistry
import com.bukukredit.bukukredit.ui.theme.LocalOpenTopNavigation
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.SmoothKeepAliveTabHost
import com.bukukredit.bukukredit.ui.theme.ScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.StudioWallpaperManager
import com.bukukredit.bukukredit.ui.theme.StyledBottomNavBar
import com.bukukredit.bukukredit.ui.theme.StyledNavTabSpec
import com.bukukredit.bukukredit.ui.theme.TactileNavItem
import com.bukukredit.bukukredit.ui.theme.bottomBarOverlayClearanceFor
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import com.bukukredit.bukukredit.util.MasterSecurityManager
import com.bukukredit.bukukredit.util.MasterSecurityPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tabKey: AppNavTabKey
) {
    DASHBOARD("Beranda", Icons.Rounded.Home, Icons.Outlined.Home, AppNavTabKey.DASHBOARD),
    CREDITS("Kredit", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, AppNavTabKey.CREDITS),
    CATALOG("Data", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, AppNavTabKey.CATALOG),
    REPORTS("Laporan", Icons.Rounded.Assessment, Icons.Outlined.Assessment, AppNavTabKey.REPORTS),
    SETTINGS("Akun", Icons.Rounded.Settings, Icons.Outlined.Settings, AppNavTabKey.SETTINGS);

    fun labelForMode(isHutangMode: Boolean): String = when (this) {
        CREDITS -> if (isHutangMode) "Piutang" else "Kredit"
        CATALOG -> if (isHutangMode) "Debitur" else "Data"
        else -> label
    }
}

class MainActivity : FragmentActivity() {
    private var pendingNotificationDestination by mutableStateOf<String?>(null)
    private var pendingNotificationChatSender by mutableStateOf<String?>(null)
    private var pendingAutoStartUpdateDownload by mutableStateOf(false)
    private var lastAppliedScreenSecure: Boolean = false
    private var lastAppliedPrivacyCurtain: Boolean = true
    private var lastAppliedRecentsEnabled: Boolean? = null
    private var hasAppliedScreenSecureOnce: Boolean = false

    private var initialSystemBarsBehavior: Int? = null
    private var isSystemNavBarHiddenByApp: Boolean = false
    private var lastNavBarHideUptimeMs: Long = 0L

    private val lastUserInteractionUptimeMs = MutableStateFlow(SystemClock.uptimeMillis())
    private var isScreenCoverCurrentlyOpen by mutableStateOf(false)
    private var isActivityResumed by mutableStateOf(true)
    private var isCoverImmersiveApplied: Boolean = false

    private fun applyFullScreenCoverImmersive(active: Boolean) {
        if (isFinishing || isDestroyed) return
        if (isCoverImmersiveApplied == active) return
        isCoverImmersiveApplied = active
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val lp = window.attributes
                lp.layoutInDisplayCutoutMode = if (active) {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                } else {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
                }
                window.attributes = lp
            }
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (active) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
            hideSystemNavigationBarAutomatically(force = true)
        }
    }

    private fun hideSystemNavigationBarAutomatically(force: Boolean = false) {
        if (isFinishing || isDestroyed) return
        if (isCoverImmersiveApplied) return
        val now = SystemClock.uptimeMillis()
        if (!force && isSystemNavBarHiddenByApp && now - lastNavBarHideUptimeMs < 400L) {
            return
        }
        val decor = window.decorView
        val rootInsets = ViewCompat.getRootWindowInsets(decor)
        val navCurrentlyVisible = rootInsets?.isVisible(WindowInsetsCompat.Type.navigationBars()) ?: true
        if (!force && isSystemNavBarHiddenByApp && !navCurrentlyVisible) {
            return
        }
        val controller = WindowCompat.getInsetsController(window, decor)
        if (initialSystemBarsBehavior == null) {
            initialSystemBarsBehavior = controller.systemBarsBehavior
        }
        if (controller.systemBarsBehavior != WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        if (navCurrentlyVisible || !isSystemNavBarHiddenByApp) {
            lastNavBarHideUptimeMs = now
            controller.hide(WindowInsetsCompat.Type.navigationBars())
            isSystemNavBarHiddenByApp = true
        }
    }

    private fun applyWindowScreenSecurity(
        secure: Boolean,
        privacyCurtain: Boolean = AppIntelligenceGuardian.snapshot.value.settings.autoPrivacyCurtainEnabled
    ) {
        val currentFlagSecure =
            (window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
        val targetRecentsEnabled = !secure && !privacyCurtain
        if (hasAppliedScreenSecureOnce &&
            lastAppliedScreenSecure == secure &&
            lastAppliedPrivacyCurtain == privacyCurtain &&
            currentFlagSecure == secure &&
            lastAppliedRecentsEnabled == targetRecentsEnabled
        ) {
            return
        }
        hasAppliedScreenSecureOnce = true
        lastAppliedScreenSecure = secure
        lastAppliedPrivacyCurtain = privacyCurtain
        if (secure) {
            if (!currentFlagSecure) {
                window.setFlags(
                    WindowManager.LayoutParams.FLAG_SECURE,
                    WindowManager.LayoutParams.FLAG_SECURE
                )
            }
        } else {
            if (currentFlagSecure) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            lastAppliedRecentsEnabled != targetRecentsEnabled
        ) {
            lastAppliedRecentsEnabled = targetRecentsEnabled
            runCatching { setRecentsScreenshotEnabled(targetRecentsEnabled) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // CRITICAL: Initialize Firebase App Check before any Firebase operation (AI Logic, Firestore, Auth)
        configureAppCheck(this, intent)
        val initialFullScreenSecure = AppCustomizationStore.isFullScreenSecureSync(applicationContext)
        if (initialFullScreenSecure) {
            // Apply FLAG_SECURE synchronously before the first Surface is created
            applyWindowScreenSecurity(true)
        }
        pendingNotificationDestination = intent?.getStringExtra(ReminderNotificationHelper.EXTRA_OPEN_DESTINATION)
        pendingNotificationChatSender = intent?.getStringExtra(ReminderNotificationHelper.EXTRA_CHAT_SENDER_EMAIL)
        pendingAutoStartUpdateDownload = intent?.getBooleanExtra(
            ReminderNotificationHelper.EXTRA_AUTO_START_UPDATE_DOWNLOAD,
            false
        ) ?: false
        volumeControlStream = AudioManager.STREAM_MUSIC
        val initialSyncAppearance = AppCustomizationStore.readSyncAppearance(applicationContext)
        val initialSyncSound = AppCustomizationStore.readSyncSoundPrefs(applicationContext)
        val initialSyncMode = AppCustomizationStore.readSyncAppMode(applicationContext)
        val initialSyncScreenCover = AppCustomizationStore.readSyncScreenCover(applicationContext)
        AppSoundEngine.init(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.P..Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            window.navigationBarDividerColor = android.graphics.Color.TRANSPARENT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                @Suppress("DEPRECATION")
                window.isStatusBarContrastEnforced = false
            }
        }
        hideSystemNavigationBarAutomatically(force = true)
        val appCtx = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            AppIntelligenceGuardian.init(appCtx)
            AdaptivePerformanceAiEngine.initialize(appCtx)
            delay(320L)
            val snap = AppIntelligenceGuardian.snapshot.value
            val allowRemoteConfigFetch = snap.settings.remoteConfigSduiEnabled &&
                !(snap.settings.smartNetworkThrottleEnabled && snap.activeBatteryProfile == AdaptiveBatteryProfile.DEEP_ECO)
            if (allowRemoteConfigFetch) {
                RemoteConfigSduiEngine.initAndFetchAsync()
            }
            ReminderNotificationHelper.ensureChannel(appCtx)
            SuperUserBackgroundNotificationEngine.startRealtimeMonitor(appCtx)
        }
        setContent {
            val customizationStore = remember { AppCustomizationStore(applicationContext) }
            val appearance by customizationStore.appearanceFlow.collectAsStateWithLifecycle(
                initialValue = initialSyncAppearance
            )
            val soundPrefs by customizationStore.soundPreferencesFlow.collectAsStateWithLifecycle(
                initialValue = initialSyncSound
            )
            val masterSecurityPrefs by customizationStore.masterSecurityFlow.collectAsStateWithLifecycle(
                initialValue = MasterSecurityPreferences(
                    screenSecurityFlagEnabled = initialFullScreenSecure
                )
            )
            val activeModePref by customizationStore.selectedAppModeFlow.collectAsStateWithLifecycle(
                initialValue = initialSyncMode
            )
            val receiptPrefs by customizationStore.receiptDisplayFlow.collectAsStateWithLifecycle(
                initialValue = ReceiptDisplayPreferences()
            )
            val calculatorRates by customizationStore.calculatorRatesFlow.collectAsStateWithLifecycle(
                initialValue = CalculatorRatePreferences()
            )
            val screenCoverPrefs by customizationStore.screenCoverFlow.collectAsStateWithLifecycle(
                initialValue = initialSyncScreenCover
            )
            var previewCoverTheme by remember { mutableStateOf<ScreenCoverTheme?>(null) }
            var showCoverUnlockPinDialog by remember { mutableStateOf(false) }
            var activeStoreNameForCover by remember { mutableStateOf("BukuKredit") }
            val effectiveCoverPrefs = remember(screenCoverPrefs, previewCoverTheme) {
                previewCoverTheme?.let { screenCoverPrefs.copy(theme = it) } ?: screenCoverPrefs
            }
            val rootAuthFlow = remember { AuthManager.authStateFlow(Firebase.auth) }
            val authUser by rootAuthFlow
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            // Keep screen awake when explicitly enabled ("Layar Tetap Menyala") OR while the
            // Full-Screen Cover is open with Desk Clock Keep-Awake enabled, safely yielding on critical heat/battery.
            val emergencyScreenReleaseFlow = remember {
                AdaptivePerformanceAiEngine.snapshot
                    .map { AdaptivePerformanceAiEngine.shouldEmergencyReleaseKeepScreenOn(it) }
                    .distinctUntilChanged()
            }
            val emergencyScreenRelease by emergencyScreenReleaseFlow.collectAsStateWithLifecycle(initialValue = false)
            val shouldKeepScreenOn = (
                appearance.keepScreenOn ||
                    (isScreenCoverCurrentlyOpen && effectiveCoverPrefs.keepScreenAwakeWhileCovered)
                ) && !emergencyScreenRelease
            LaunchedEffect(shouldKeepScreenOn) {
                if (shouldKeepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            // Full-screen immersive system bar hiding when the animated cover is visible
            LaunchedEffect(isScreenCoverCurrentlyOpen, effectiveCoverPrefs.hideSystemBars) {
                applyFullScreenCoverImmersive(
                    isScreenCoverCurrentlyOpen && effectiveCoverPrefs.hideSystemBars
                )
            }

            // Battery-zero-polling idle watcher: wakes up ONLY after configured idle timeout with no touch
            LaunchedEffect(
                screenCoverPrefs.enabled,
                screenCoverPrefs.idleTimeoutSeconds,
                isScreenCoverCurrentlyOpen,
                isActivityResumed
            ) {
                if (!screenCoverPrefs.enabled ||
                    screenCoverPrefs.idleTimeoutSeconds <= 0 ||
                    isScreenCoverCurrentlyOpen ||
                    !isActivityResumed
                ) {
                    return@LaunchedEffect
                }
                val timeoutMs = screenCoverPrefs.idleTimeoutSeconds.toLong() * 1000L
                lastUserInteractionUptimeMs.collectLatest { lastTouchMs ->
                    val elapsed = (SystemClock.uptimeMillis() - lastTouchMs).coerceAtLeast(0L)
                    val remaining = (timeoutMs - elapsed).coerceAtLeast(0L)
                    if (remaining > 0L) {
                        delay(remaining)
                    }
                    if (isActivityResumed && !isScreenCoverCurrentlyOpen) {
                        previewCoverTheme = null
                        isScreenCoverCurrentlyOpen = true
                    }
                }
            }

            // Collect ONLY the 3 root-relevant Guardian flags with distinctUntilChanged so periodic
            // RAM/battery/watchdog updates never trigger full-tree recompositions at MainActivity root.
            val rootGuardianFlagsFlow = remember {
                AppIntelligenceGuardian.snapshot
                    .map {
                        Triple(
                            it.settings.creditScreenAntiScreenshot,
                            it.settings.autoPrivacyCurtainEnabled,
                            it.settings.remoteConfigSduiEnabled
                        )
                    }
                    .distinctUntilChanged()
            }
            val rootGuardianFlags by rootGuardianFlagsFlow
                .collectAsStateWithLifecycle(
                    initialValue = Triple(
                        AppIntelligenceGuardian.snapshot.value.settings.creditScreenAntiScreenshot,
                        AppIntelligenceGuardian.snapshot.value.settings.autoPrivacyCurtainEnabled,
                        AppIntelligenceGuardian.snapshot.value.settings.remoteConfigSduiEnabled
                    )
                )
            val (creditScreenAntiScreenshot, privacyCurtainEnabled, sduiEnabled) = rootGuardianFlags
            var isCreditScreenActive by remember { mutableStateOf(false) }

            // Keep synchronous cold-start mirror aligned with MMKV + StateFlow even for upgraded installs
            LaunchedEffect(masterSecurityPrefs.screenSecurityFlagEnabled) {
                AppCustomizationStore.setFullScreenSecureSync(
                    applicationContext,
                    masterSecurityPrefs.screenSecurityFlagEnabled
                )
            }

            // Anti-Screenshot & Screen-Recording protection (FLAG_SECURE):
            // Active automatically on the Kredit/Piutang information page (when enabled)
            // or across the entire app when full-app screen protection is turned on.
            val shouldSecureScreen = masterSecurityPrefs.screenSecurityFlagEnabled ||
                (isCreditScreenActive && creditScreenAntiScreenshot)
            LaunchedEffect(shouldSecureScreen, privacyCurtainEnabled) {
                // Defer clearing FLAG_SECURE past the tab-exit slide animation so WindowManager
                // surface sync never drops frames when tapping/swiping away from Kredit.
                if (!shouldSecureScreen && hasAppliedScreenSecureOnce) {
                    delay(210L)
                }
                applyWindowScreenSecurity(shouldSecureScreen, privacyCurtainEnabled)
            }

            // Stable refresh rate preference honoring appearance.highFrameRateEnabled + thermal/battery guard
            val shouldThrottleHighHzFlow = remember {
                AdaptivePerformanceAiEngine.snapshot
                    .map { AdaptivePerformanceAiEngine.shouldThrottleHighRefreshRate() }
                    .distinctUntilChanged()
            }
            val shouldThrottleHighHz by shouldThrottleHighHzFlow.collectAsStateWithLifecycle(initialValue = false)
            val effectiveHighFrameRate = appearance.highFrameRateEnabled && !shouldThrottleHighHz
            LaunchedEffect(effectiveHighFrameRate) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val currentLp = window.attributes
                    if (effectiveHighFrameRate &&
                        currentLp.preferredDisplayModeId == 0 &&
                        currentLp.preferredRefreshRate == 0f
                    ) {
                        return@LaunchedEffect
                    }
                    delay(180L)
                    runCatching {
                        val displayObj = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else @Suppress("DEPRECATION") windowManager.defaultDisplay
                        val currentMode = displayObj?.mode
                        val supported = displayObj?.supportedModes.orEmpty()
                        val sameResModes = if (currentMode != null) {
                            supported.filter {
                                it.physicalWidth == currentMode.physicalWidth &&
                                    it.physicalHeight == currentMode.physicalHeight
                            }
                        } else emptyList()

                        val targetModeId = if (!effectiveHighFrameRate) {
                            sameResModes.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }?.modeId ?: 0
                        } else {
                            0
                        }
                        val lp = window.attributes
                        if (lp.preferredDisplayModeId != targetModeId || lp.preferredRefreshRate != 0f) {
                            lp.preferredDisplayModeId = targetModeId
                            lp.preferredRefreshRate = 0f
                            window.attributes = lp
                        }
                    }
                }
            }

            val remoteConfigState by RemoteConfigSduiEngine.state.collectAsStateWithLifecycle()
            val effectiveAppearance = remember(appearance, remoteConfigState, sduiEnabled) {
                if (!sduiEnabled) {
                    appearance
                } else {
                    var tuned = appearance
                    if (remoteConfigState.hotfixDisableHeavyBlur) {
                        tuned = tuned.copy(
                            blurBackdropEnabled = false,
                            blurNavBarEnabled = false,
                            blurRadiusDp = 0f
                        )
                    }
                    if (remoteConfigState.hotfixDisableAmbientMotion) {
                        tuned = tuned.copy(
                            ambientMotion = AmbientMotionStyle.OFF,
                            heroShimmerEnabled = false
                        )
                    }
                    tuned
                }
            }

            BukuKreditTheme(
                appearance = effectiveAppearance,
                activeAppMode = activeModePref
            ) {
                val isLightSystemBars = MaterialTheme.colorScheme.background.luminance() > 0.5f
                LaunchedEffect(authUser?.uid) {
                    val signedInUid = authUser?.uid
                    if (!signedInUid.isNullOrBlank()) {
                        withContext(Dispatchers.IO) {
                            com.bukukredit.bukukredit.service.FcmTokenSyncManager.syncCurrentToken(applicationContext)
                        }
                    }
                }
                LaunchedEffect(isLightSystemBars) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    if (controller.isAppearanceLightStatusBars != isLightSystemBars) {
                        controller.isAppearanceLightStatusBars = isLightSystemBars
                    }
                    if (controller.isAppearanceLightNavigationBars != isLightSystemBars) {
                        controller.isAppearanceLightNavigationBars = isLightSystemBars
                    }
                }
                val isThemeDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                var crystalBackdropState by remember {
                    mutableStateOf(CrystalBackdropState(isDark = isThemeDark))
                }
                LaunchedEffect(effectiveAppearance.customBackgroundImagePath, isThemeDark) {
                    val loaded = StudioWallpaperManager.loadBackdropState(
                        customImagePath = effectiveAppearance.customBackgroundImagePath,
                        isDark = isThemeDark
                    )
                    crystalBackdropState = crystalBackdropState.copy(
                        sharpWallpaper = loaded.sharpWallpaper,
                        blurredWallpaper = loaded.blurredWallpaper,
                        isDark = loaded.isDark,
                        isCustomPhoto = loaded.isCustomPhoto
                    )
                }
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val rootW = constraints.maxWidth.coerceAtLeast(1)
                    val rootH = constraints.maxHeight.coerceAtLeast(1)
                    val syncedCrystalState = remember(crystalBackdropState, rootW, rootH) {
                        if (crystalBackdropState.rootWidthPx == rootW && crystalBackdropState.rootHeightPx == rootH) {
                            crystalBackdropState
                        } else {
                            crystalBackdropState.copy(rootWidthPx = rootW, rootHeightPx = rootH)
                        }
                    }
                    CompositionLocalProvider(
                        LocalScreenSecurityEnabled provides shouldSecureScreen,
                        LocalCrystalBackdropState provides syncedCrystalState
                    ) {
                        val coverPinRequired = effectiveCoverPrefs.requirePinToUnlock &&
                            previewCoverTheme == null &&
                            masterSecurityPrefs.pinEnabled &&
                            masterSecurityPrefs.pinHash.isNotBlank()
                        Box(modifier = Modifier.fillMaxSize()) {
                            AppNavigation(
                                customizationStore = customizationStore,
                                appearance = effectiveAppearance,
                                soundPrefs = soundPrefs,
                                masterSecurityPrefs = masterSecurityPrefs,
                                receiptPrefs = receiptPrefs,
                                calculatorRates = calculatorRates,
                                screenCoverPrefs = screenCoverPrefs,
                                pendingNotificationDestination = pendingNotificationDestination,
                                pendingNotificationChatSender = pendingNotificationChatSender,
                                pendingAutoStartUpdateDownload = pendingAutoStartUpdateDownload,
                                onCreditScreenVisibilityChanged = { isCreditScreenActive = it },
                                onActiveStoreNameChanged = { name ->
                                    if (name.isNotBlank()) activeStoreNameForCover = name
                                },
                                onLaunchScreenCoverNow = {
                                    previewCoverTheme = null
                                    isScreenCoverCurrentlyOpen = true
                                },
                                onPreviewScreenCoverTheme = { theme ->
                                    previewCoverTheme = theme
                                    isScreenCoverCurrentlyOpen = true
                                },
                                onConsumeNotificationDestination = {
                                    pendingNotificationDestination = null
                                    pendingNotificationChatSender = null
                                    pendingAutoStartUpdateDownload = false
                                }
                            )

                            FullScreenCoverOverlay(
                                visible = isScreenCoverCurrentlyOpen,
                                prefs = effectiveCoverPrefs,
                                storeName = activeStoreNameForCover,
                                pinRequired = coverPinRequired,
                                onRequestUnlock = {
                                    if (coverPinRequired) {
                                        showCoverUnlockPinDialog = true
                                    } else {
                                        isScreenCoverCurrentlyOpen = false
                                        previewCoverTheme = null
                                        lastUserInteractionUptimeMs.value = SystemClock.uptimeMillis()
                                    }
                                }
                            )

                            if (showCoverUnlockPinDialog) {
                                MasterPinPromptDialog(
                                    title = "Buka Penutup Layar",
                                    subtitle = "Masukkan PIN Sensitif 6 digit untuk kembali ke BukuKredit.",
                                    allowCancel = true,
                                    onVerifyPin = { pin, onResult ->
                                        val valid = MasterSecurityManager.verifySecret(pin, masterSecurityPrefs.pinHash)
                                        if (valid) {
                                            showCoverUnlockPinDialog = false
                                            isScreenCoverCurrentlyOpen = false
                                            previewCoverTheme = null
                                            lastUserInteractionUptimeMs.value = SystemClock.uptimeMillis()
                                            onResult(true, null)
                                        } else {
                                            onResult(false, "PIN 6 digit salah")
                                        }
                                    },
                                    onBiometricVerified = {
                                        showCoverUnlockPinDialog = false
                                        isScreenCoverCurrentlyOpen = false
                                        previewCoverTheme = null
                                        lastUserInteractionUptimeMs.value = SystemClock.uptimeMillis()
                                    },
                                    onDismiss = { showCoverUnlockPinDialog = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private var lastForegroundSyncUptimeMs: Long = 0L

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!intent.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN").isNullOrBlank()) {
            configureAppCheck(this, intent)
        }
        val dest = intent.getStringExtra(ReminderNotificationHelper.EXTRA_OPEN_DESTINATION)
        val sender = intent.getStringExtra(ReminderNotificationHelper.EXTRA_CHAT_SENDER_EMAIL)
        val autoStartDownload = intent.getBooleanExtra(
            ReminderNotificationHelper.EXTRA_AUTO_START_UPDATE_DOWNLOAD,
            false
        )
        if (!dest.isNullOrBlank()) {
            pendingNotificationDestination = dest
            pendingNotificationChatSender = sender
            pendingAutoStartUpdateDownload = autoStartDownload
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev != null) {
            val action = ev.actionMasked
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP) {
                DisplayRefreshCoordinator.pulseInteractionBoost()
                if (action == MotionEvent.ACTION_DOWN) {
                    AdaptivePerformanceAiEngine.notifyUserInteraction()
                }
                if (!isScreenCoverCurrentlyOpen && (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_UP)) {
                    lastUserInteractionUptimeMs.value = SystemClock.uptimeMillis()
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onStart() {
        super.onStart()
        applyWindowScreenSecurity(lastAppliedScreenSecure)
        AdaptivePerformanceAiEngine.startFrameMonitor(this)
        val appCtx = applicationContext
        val nowUptime = SystemClock.uptimeMillis()
        val shouldSyncForeground = lastForegroundSyncUptimeMs == 0L || (nowUptime - lastForegroundSyncUptimeMs) >= 60_000L
        if (shouldSyncForeground) {
            lastForegroundSyncUptimeMs = nowUptime
        }
        lifecycleScope.launch(Dispatchers.IO) {
            SuperUserBackgroundNotificationEngine.onAppForegrounded(appCtx)
            com.bukukredit.bukukredit.service.MasterEmailAlertForwarder.flushQueue(appCtx)
            if (shouldSyncForeground) {
                AdaptivePerformanceAiEngine.sampleDeviceTelemetry(appCtx)
                com.bukukredit.bukukredit.service.FcmTokenSyncManager.syncCurrentToken(appCtx)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        lastUserInteractionUptimeMs.value = SystemClock.uptimeMillis()
        AdaptivePerformanceAiEngine.startFrameMonitor(this)
        AppIntelligenceGuardian.attachForegroundWatchdog()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            if (isCoverImmersiveApplied) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                hideSystemNavigationBarAutomatically()
            }
        }
    }

    override fun onPause() {
        isActivityResumed = false
        AdaptivePerformanceAiEngine.stopFrameMonitor()
        AppIntelligenceGuardian.detachForegroundWatchdog()
        super.onPause()
    }

    override fun onStop() {
        AdaptivePerformanceAiEngine.stopFrameMonitor()
        AppIntelligenceGuardian.detachForegroundWatchdog()
        super.onStop()
        SuperUserBackgroundNotificationEngine.onAppBackgrounded(applicationContext)
        val isMasterSignedIn = StaffAuthConstants.isMasterGoogleAccount(Firebase.auth.currentUser?.email)
        val roleEligible = isMasterSignedIn || SuperUserNotificationStateStore.isActiveRoleSuperUser(applicationContext)
        if (roleEligible && SuperUserNotificationStateStore.isBackgroundAlertsEnabled(applicationContext)) {
            ReminderNotificationHelper.scheduleSuperUserBackgroundSync(applicationContext, true)
            ReminderNotificationHelper.scheduleImmediateSuperUserSync(applicationContext, delayMs = 20_000L)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        runCatching {
            CustomerMediaUtils.trimRamImageCache(level)
        }
    }

    override fun onDestroy() {
        AdaptivePerformanceAiEngine.stopFrameMonitor()
        AppIntelligenceGuardian.detachForegroundWatchdog()
        super.onDestroy()
    }
}

@Composable
fun AppNavigation(
    customizationStore: AppCustomizationStore,
    appearance: AppAppearancePreferences,
    soundPrefs: AppSoundPreferences,
    masterSecurityPrefs: MasterSecurityPreferences,
    receiptPrefs: ReceiptDisplayPreferences,
    calculatorRates: CalculatorRatePreferences,
    screenCoverPrefs: ScreenCoverPreferences = ScreenCoverPreferences(),
    pendingNotificationDestination: String? = null,
    pendingNotificationChatSender: String? = null,
    pendingAutoStartUpdateDownload: Boolean = false,
    onCreditScreenVisibilityChanged: (Boolean) -> Unit = {},
    onActiveStoreNameChanged: (String) -> Unit = {},
    onLaunchScreenCoverNow: () -> Unit = {},
    onPreviewScreenCoverTheme: (ScreenCoverTheme) -> Unit = {},
    onConsumeNotificationDestination: () -> Unit = {}
) {
    val auth = Firebase.auth
    val authFlow = remember(auth) { AuthManager.authStateFlow(auth) }
    val currentUser by authFlow
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var useLocalMasterAccount by rememberSaveable { mutableStateOf(false) }
    var pendingPreLoginRegistration by remember { mutableStateOf<PendingSuperUserRegistration?>(null) }

    val user = currentUser
    when {
        user == null && !useLocalMasterAccount -> {
            LaunchedEffect(Unit) {
                onCreditScreenVisibilityChanged(false)
            }
            AuthScreen(
                onBeforeGoogleSignIn = { customizationStore.clearStaffSession() },
                onContinueAsMasterSuperUser = { useLocalMasterAccount = true },
                onPendingRegistrationPrepared = { pendingPreLoginRegistration = it },
                onAuthSuccess = {}
            )
        }

        else -> {
            val isLocalMasterSession = user == null && useLocalMasterAccount
            val effectiveUserId = user?.uid ?: StaffAuthConstants.LOCAL_MASTER_UID
            val effectiveGoogleEmail = user?.email.orEmpty().ifBlank {
                if (isLocalMasterSession) StaffAuthConstants.SUPER_USER_ID else ""
            }
            key(effectiveUserId) {
                BukuKreditWorkspace(
                    currentUserId = effectiveUserId,
                    googleEmail = effectiveGoogleEmail,
                    isLocalMasterSession = isLocalMasterSession,
                    onSwitchToGoogleAuth = { useLocalMasterAccount = false },
                    pendingPreLoginRegistration = pendingPreLoginRegistration,
                    onConsumePendingRegistration = { pendingPreLoginRegistration = null },
                    customizationStore = customizationStore,
                    appearance = appearance,
                    soundPrefs = soundPrefs,
                    masterSecurityPrefs = masterSecurityPrefs,
                    receiptPrefs = receiptPrefs,
                    calculatorRates = calculatorRates,
                    screenCoverPrefs = screenCoverPrefs,
                    pendingNotificationDestination = pendingNotificationDestination,
                    pendingNotificationChatSender = pendingNotificationChatSender,
                    pendingAutoStartUpdateDownload = pendingAutoStartUpdateDownload,
                    onCreditScreenVisibilityChanged = onCreditScreenVisibilityChanged,
                    onActiveStoreNameChanged = onActiveStoreNameChanged,
                    onLaunchScreenCoverNow = onLaunchScreenCoverNow,
                    onPreviewScreenCoverTheme = onPreviewScreenCoverTheme,
                    onConsumeNotificationDestination = onConsumeNotificationDestination
                )
            }
        }
    }
}

@Composable
private fun AmbientBlurBackdrop(appearance: AppAppearancePreferences) {
    AnimatedAmbientBackdrop(appearance = appearance)
}

@Composable
private fun KeepAliveTabHost(
    currentTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
    tabContent: @Composable (AppTab) -> Unit
) {
    SmoothKeepAliveTabHost(
        currentTab = currentTab,
        allTabs = AppTab.entries,
        modifier = modifier,
        prewarmIdleTabs = true,
        onTabSelected = onTabSelected,
        tabContent = tabContent
    )
}

@Composable
fun BukuKreditWorkspace(
    currentUserId: String,
    googleEmail: String,
    isLocalMasterSession: Boolean = false,
    onSwitchToGoogleAuth: () -> Unit = {},
    pendingPreLoginRegistration: PendingSuperUserRegistration? = null,
    onConsumePendingRegistration: () -> Unit = {},
    customizationStore: AppCustomizationStore,
    appearance: AppAppearancePreferences,
    soundPrefs: AppSoundPreferences,
    masterSecurityPrefs: MasterSecurityPreferences,
    receiptPrefs: ReceiptDisplayPreferences,
    calculatorRates: CalculatorRatePreferences,
    screenCoverPrefs: ScreenCoverPreferences = ScreenCoverPreferences(),
    pendingNotificationDestination: String? = null,
    pendingNotificationChatSender: String? = null,
    pendingAutoStartUpdateDownload: Boolean = false,
    onCreditScreenVisibilityChanged: (Boolean) -> Unit = {},
    onActiveStoreNameChanged: (String) -> Unit = {},
    onLaunchScreenCoverNow: () -> Unit = {},
    onPreviewScreenCoverTheme: (ScreenCoverTheme) -> Unit = {},
    onConsumeNotificationDestination: () -> Unit = {}
) {
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirestoreProvider.getDatabase(app)
                val netMonitor = NetworkSyncMonitor(app)
                val localUid = if (isLocalMasterSession) currentUserId else null
                val localEmail = if (isLocalMasterSession) googleEmail else null
                MainViewModel(
                    repository = BukuKreditRepository(
                        db = db,
                        isOnlineProvider = { netMonitor.checkCurrentlyOnline() },
                        fallbackLocalUid = localUid,
                        fallbackLocalEmail = localEmail
                    ),
                    accessRepository = WorkspaceAccessRepository(
                        db = db,
                        fallbackLocalUid = localUid,
                        fallbackLocalEmail = localEmail
                    ),
                    customizationStore = AppCustomizationStore(app),
                    networkMonitor = netMonitor,
                    currentUserId = currentUserId,
                    currentUserEmail = googleEmail
                )
            }
        }
    )

    val printerManager = remember(context) { BluetoothPrinterManager(context.applicationContext) }
    DisposableEffect(printerManager) {
        onDispose { printerManager.release() }
    }
    val sdCardManager = remember(context) { SdCardBackupManager(context.applicationContext) }

    val workspaceState by viewModel.workspaceState.collectAsStateWithLifecycle()
    val selectedReceipt by viewModel.selectedReceipt.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val liveManualOffline by viewModel.manualOfflineMode.collectAsStateWithLifecycle()
    val localBackupCounter by viewModel.localBackupTriggerCount.collectAsStateWithLifecycle()
    val lastCreatedCreditForPdf by viewModel.lastCreatedCreditForPdf.collectAsStateWithLifecycle()
    val sdBackupPrefs by sdCardManager.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = SdCardBackupPreferences()
    )
    val printerSettings by printerManager.settingsFlow.collectAsStateWithLifecycle(
        initialValue = PrinterSettings()
    )
    val coroutineScope = rememberCoroutineScope()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }
    var openNewCreditOnCredits by remember { mutableStateOf(false) }
    var createCreditInitialType by remember { mutableStateOf(ContractType.KREDIT) }
    var initialPayCredit by remember { mutableStateOf<CreditContract?>(null) }
    var preselectedCustomerId by remember { mutableStateOf<String?>(null) }
    var preselectedProductId by remember { mutableStateOf<String?>(null) }
    var creditDraftPrefill by remember { mutableStateOf<CreditDraftPrefill?>(null) }
    var showCalculatorSheet by remember { mutableStateOf(false) }
    var showSuperUserChatSheet by remember { mutableStateOf(false) }
    var chatInitialRecipientEmail by remember { mutableStateOf<String?>(null) }
    var superAdminInitialTab by remember { mutableStateOf(SuperAdminTab.OVERVIEW) }
    var showSuperUserRenewalSheet by remember { mutableStateOf(false) }
    var showDailyRemittanceDialog by remember { mutableStateOf(false) }
    var showRegionAssignmentDialog by remember { mutableStateOf(false) }
    var showManageRegionsDialog by remember { mutableStateOf(false) }
    var isRegionDivisionModeActive by remember { mutableStateOf(false) }
    var regionDivisionInitialTab by remember { mutableStateOf(RegionDivisionTab.OVERVIEW) }
    var showTopNavMenu by remember { mutableStateOf(false) }
    var showSoundSettingsModal by remember { mutableStateOf(false) }
    var showBadDebtRegistryModal by remember { mutableStateOf(false) }
    var badDebtPreselectedCustomer by remember { mutableStateOf<com.bukukredit.bukukredit.data.model.Customer?>(null) }
    var filterOverdueOnCredits by remember { mutableStateOf(false) }

    // Auto-submit pre-login 7-day Super User registration immediately after Google authentication
    LaunchedEffect(pendingPreLoginRegistration, currentUserId, googleEmail) {
        val reg = pendingPreLoginRegistration ?: return@LaunchedEffect
        if (googleEmail.isNotBlank() && !StaffAuthConstants.isMasterGoogleAccount(googleEmail)) {
            onConsumePendingRegistration()
            viewModel.submitSuperUserRegistration(
                emailInput = googleEmail,
                displayName = reg.fullName,
                passwordPlain = reg.passwordPlain,
                requestedDays = StaffAuthConstants.AUTO_TRIAL_SUPER_USER_DAYS,
                whatsappNumber = reg.whatsappNumber,
                storeName = reg.storeName,
                businessType = reg.businessType,
                businessLocation = reg.businessLocation,
                fullAddress = reg.fullAddress,
                additionalNotes = reg.additionalNotes,
                autoLoginAfterRegister = true
            ) { _, msg ->
                viewModel.postMessage(msg)
            }
        } else if (StaffAuthConstants.isMasterGoogleAccount(googleEmail)) {
            onConsumePendingRegistration()
        }
    }

    // Gallery wallpaper picker (Tahap 3 & 6: sharp unblurred background + automatic full-app theme harmonization)
    val galleryBgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                StudioWallpaperManager.saveGalleryBackgroundAndBuildTheme(
                    context = context,
                    uri = uri,
                    currentAppearance = appearance
                ).onSuccess { updatedAppearance ->
                    customizationStore.saveAppearance(updatedAppearance)
                    val modeNow = (workspaceState as? UiState.Success)?.data?.appMode ?: AppOperatingMode.KREDIT
                    AppSoundEngine.play(SoundEvent.RECORD_SAVED, soundPrefs, modeNow)
                    viewModel.postMessage("Latar belakang galeri diterapkan (tajam tanpa blur) & tampilan disesuaikan otomatis")
                }.onFailure { err ->
                    viewModel.postMessage(err.localizedMessage ?: "Gagal memuat gambar dari galeri")
                }
            }
        }
    }

    fun resetAppearanceToDefault() {
        coroutineScope.launch {
            StudioWallpaperManager.clearCustomBackground(context)
            customizationStore.resetAppearance()
            val modeNow = (workspaceState as? UiState.Success)?.data?.appMode ?: AppOperatingMode.KREDIT
            AppSoundEngine.play(SoundEvent.RECORD_SAVED, soundPrefs, modeNow)
            viewModel.postMessage("Tampilan dikembalikan ke default Nova Studio")
        }
    }

    // Master Super User PIN Auto-Lock & Sensitive Action Gate
    var isMasterVaultLocked by remember { mutableStateOf(false) }
    var lastBackgroundAtMillis by remember { mutableLongStateOf(0L) }
    var pendingPinProtectedAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    val activeAppModeForAudio = (workspaceState as? UiState.Success)?.data?.appMode ?: AppOperatingMode.KREDIT
    val latestSoundPrefs by rememberUpdatedState(soundPrefs)
    val latestAudioMode by rememberUpdatedState(activeAppModeForAudio)
    val playAppSound: (SoundEvent) -> Unit = remember {
        { event -> AppSoundEngine.play(event, latestSoundPrefs, latestAudioMode) }
    }

    LaunchedEffect(viewModel) {
        viewModel.soundEvents.collect { event ->
            AppSoundEngine.play(event, latestSoundPrefs, latestAudioMode)
        }
    }

    val latestAppearance by rememberUpdatedState(appearance)
    val latestMasterSecurity by rememberUpdatedState(masterSecurityPrefs)

    val latestOnCreditVisibilityChanged by rememberUpdatedState(onCreditScreenVisibilityChanged)

    val isCreditInfoVisibleNow = currentTab == AppTab.CREDITS ||
        selectedReceipt != null ||
        initialPayCredit != null ||
        showDailyRemittanceDialog ||
        isRegionDivisionModeActive
    LaunchedEffect(isCreditInfoVisibleNow) {
        latestOnCreditVisibilityChanged(isCreditInfoVisibleNow)
    }

    LaunchedEffect(currentTab) {
        DisplayRefreshCoordinator.pulseInteractionBoost()
        // Wait until the tab slide animation finishes, then record telemetry & run predictive preloader off UI thread
        delay(240L)
        withContext(Dispatchers.IO) {
            AppIntelligenceGuardian.recordUserActivity(currentTab.label)
            AppIntelligenceGuardian.sampleMemoryAndPeakGuard(context, forceOptimize = false)
            AdaptivePerformanceAiEngine.recordTabVisit(context, currentTab.label)
            AdaptivePerformanceAiEngine.sampleDeviceTelemetry(context)
        }
        (workspaceState as? UiState.Success)?.data?.let { wsData ->
            AdaptivePerformanceAiEngine.runPredictivePreloadIfIdle(context, wsData)
        }
    }

    DisposableEffect(Unit) {
        onDispose { latestOnCreditVisibilityChanged(false) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val guardianSnapshot by AppIntelligenceGuardian.snapshot.collectAsStateWithLifecycle()
    val remoteConfigState by RemoteConfigSduiEngine.state.collectAsStateWithLifecycle()
    var dismissedSduiBannerId by remember { mutableStateOf<String?>(null) }

    // Page-Visibility equivalent: automatically pause periodic memory/thermal polling when app is in background,
    // and adapt polling cadence to battery profile & radio power tier to minimize CPU/radio wakeups.
    LaunchedEffect(context, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                withContext(Dispatchers.IO) {
                    AppIntelligenceGuardian.sampleMemoryAndPeakGuard(context, forceOptimize = false)
                    AdaptivePerformanceAiEngine.sampleDeviceTelemetry(context)
                }
                val snap = AppIntelligenceGuardian.snapshot.value
                val guardianDelayMs = when {
                    snap.settings.smartNetworkThrottleEnabled &&
                        (snap.activeBatteryProfile == AdaptiveBatteryProfile.DEEP_ECO ||
                            snap.activeBatteryProfile == AdaptiveBatteryProfile.SMART_ECO) -> 120_000L
                    snap.activeBatteryProfile == AdaptiveBatteryProfile.PERFORMANCE -> 45_000L
                    else -> 60_000L
                }
                val radioAwareDelayMs = AdaptivePerformanceAiEngine.recommendedBackgroundPollIntervalMs()
                delay(maxOf(guardianDelayMs, radioAwareDelayMs))
            }
        }
    }

    LaunchedEffect(isMutating) {
        if (isMutating && AppIntelligenceGuardian.snapshot.value.settings.autoAntiLagAndUnstick) {
            delay(14_000L)
            if (viewModel.isMutating.value) {
                viewModel.forceUnstickMutation("Proses simpan/muat melebihi 14 detik — otomatis dipulihkan agar layar tidak macet.")
            }
        }
    }

    DisposableEffect(customizationStore) {
        AppIntelligenceGuardian.registerOptimizationCallbacks(
            onAntiLagTune = {
                val snap = AppIntelligenceGuardian.snapshot.value
                if (snap.settings.autoAntiLagAndUnstick) {
                    val cur = latestAppearance
                    val tuned = AppIntelligenceGuardian.buildOptimizedAppearance(
                        current = cur,
                        reduceHeavyEffects = true
                    )
                    if (tuned != cur) {
                        coroutineScope.launch {
                            customizationStore.saveAppearance(tuned)
                        }
                    }
                }
            },
            onBatteryProfileChanged = { profile ->
                val snap = AppIntelligenceGuardian.snapshot.value
                if (snap.settings.adaptiveBatteryLearning && profile == AdaptiveBatteryProfile.DEEP_ECO) {
                    val cur = latestAppearance
                    val tuned = AppIntelligenceGuardian.buildOptimizedAppearance(
                        current = cur,
                        reduceHeavyEffects = false,
                        batteryProfile = profile
                    )
                    if (tuned != cur) {
                        coroutineScope.launch {
                            customizationStore.saveAppearance(tuned)
                        }
                    }
                }
            }
        )
        onDispose {
            AppIntelligenceGuardian.unregisterOptimizationCallbacks()
        }
    }

    DisposableEffect(lifecycleOwner, masterSecurityPrefs.pinEnabled, masterSecurityPrefs.autoLockMinutes, googleEmail, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    AppIntelligenceGuardian.attachForegroundWatchdog()
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshExpiryCheck()
                    coroutineScope.launch(Dispatchers.IO) {
                        AppIntelligenceGuardian.sampleMemoryAndPeakGuard(context, forceOptimize = false)
                        AppIntelligenceGuardian.runSecuritySelfAuditAndUpdate(
                            masterSecurity = latestMasterSecurity,
                            forcePolicyRefresh = false
                        )
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    AppIntelligenceGuardian.detachForegroundWatchdog()
                }
                else -> Unit
            }
            val isMaster = StaffAuthConstants.isMasterGoogleAccount(googleEmail)
            if (!isMaster || !masterSecurityPrefs.pinEnabled || masterSecurityPrefs.autoLockMinutes <= 0) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lastBackgroundAtMillis = System.currentTimeMillis()
                }
                Lifecycle.Event.ON_RESUME -> {
                    val leftAt = lastBackgroundAtMillis
                    if (leftAt > 0L) {
                        val elapsedMs = System.currentTimeMillis() - leftAt
                        if (elapsedMs >= masterSecurityPrefs.autoLockMinutes * 60_000L) {
                            isMasterVaultLocked = true
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            AppIntelligenceGuardian.detachForegroundWatchdog()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun runWithMasterPinGuard(actionTitle: String, block: () -> Unit) {
        val isMaster = StaffAuthConstants.isMasterGoogleAccount(googleEmail)
        if (isMaster && masterSecurityPrefs.pinEnabled && masterSecurityPrefs.pinHash.isNotBlank() && masterSecurityPrefs.requirePinForSensitiveActions) {
            pendingPinProtectedAction = actionTitle to block
        } else if (isMaster && guardianSnapshot.settings.biometricPromptEnabled && BiometricAuthHelper.checkAvailability(context) == BiometricAvailability.AVAILABLE) {
            BiometricAuthHelper.authenticate(
                context = context,
                title = "Verifikasi Sidik Jari / Wajah",
                subtitle = "Konfirmasi identitas untuk: $actionTitle",
                onSuccess = block,
                onError = { err -> viewModel.postMessage(err) }
            )
        } else {
            block()
        }
    }

    fun runWithSensitiveTransactionPinGuard(actionTitle: String, block: () -> Unit) {
        if (masterSecurityPrefs.pinEnabled &&
            masterSecurityPrefs.pinHash.isNotBlank() &&
            masterSecurityPrefs.requirePinForSensitiveActions
        ) {
            pendingPinProtectedAction = actionTitle to block
        } else if (guardianSnapshot.settings.biometricPromptEnabled && BiometricAuthHelper.checkAvailability(context) == BiometricAvailability.AVAILABLE) {
            BiometricAuthHelper.authenticate(
                context = context,
                title = "Verifikasi Biometrik Transaksi",
                subtitle = "Konfirmasi dengan sidik jari atau wajah: $actionTitle",
                onSuccess = block,
                onError = { err -> viewModel.postMessage(err) }
            )
        } else {
            block()
        }
    }

    if (currentTab != AppTab.DASHBOARD) {
        BackHandler {
            currentTab = AppTab.DASHBOARD
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Keep SuperUserBackgroundNotificationEngine synced with active role, chat sheet visibility,
    // and Android 13+ notification permission without running a persistent foreground service.
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderNotificationHelper.ensureChannel(context)
            SuperUserBackgroundNotificationEngine.refreshRealtimeListeners(context)
        }
    }

    // Floating in-app heads-up alert queue (FIFO, max 10, deduped by id) so rapid alerts are never lost
    var inAppAlertQueue by remember { mutableStateOf<List<InAppSuperUserAlert>>(emptyList()) }
    val activeInAppAlert = inAppAlertQueue.firstOrNull()
    val queuedMoreAlertCount = (inAppAlertQueue.size - 1).coerceAtLeast(0)
    fun popCurrentInAppAlert() {
        if (inAppAlertQueue.isNotEmpty()) {
            inAppAlertQueue = inAppAlertQueue.drop(1)
        }
    }
    var isInAppAlertInteracting by remember { mutableStateOf(false) }
    var promptedAppUpdate by remember { mutableStateOf<com.bukukredit.bukukredit.data.model.AppUpdateRelease?>(null) }
    var dismissedMandatoryUpdateId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        SuperUserBackgroundNotificationEngine.inAppAlerts.collect { alert ->
            if (inAppAlertQueue.none { it.id == alert.id }) {
                val updated = inAppAlertQueue + alert
                inAppAlertQueue = if (updated.size > 10) updated.takeLast(10) else updated
            }
        }
    }
    LaunchedEffect(activeInAppAlert?.id, isInAppAlertInteracting) {
        if (activeInAppAlert != null && !isInAppAlertInteracting) {
            kotlinx.coroutines.delay(7500L)
            if (!isInAppAlertInteracting) {
                popCurrentInAppAlert()
            }
        }
    }

    // Keep SuperUserNotificationStateStore synced with latest Master Owner auto-reply wording
    val latestBillingConfigForSync = (workspaceState as? UiState.Success)?.data?.superUserBillingConfig
    LaunchedEffect(
        googleEmail,
        latestBillingConfigForSync?.autoReplyEnabled,
        latestBillingConfigForSync?.autoReplyMessage
    ) {
        if (StaffAuthConstants.isMasterGoogleAccount(googleEmail) && latestBillingConfigForSync != null) {
            SuperUserNotificationStateStore.setMasterAutoReplyConfig(
                context = context,
                enabled = latestBillingConfigForSync.autoReplyEnabled,
                message = latestBillingConfigForSync.autoReplyMessage
            )
        }
    }

    fun navigateFromNotification(
        dest: String,
        senderEmail: String?,
        autoStartUpdateDownload: Boolean = false
    ) {
        val successData = (workspaceState as? UiState.Success)?.data ?: return
        if (successData.currentRole != WorkspaceRole.SUPER_USER) return
        when (dest) {
            ReminderNotificationHelper.DEST_SUPER_USER_CHAT -> {
                chatInitialRecipientEmail = senderEmail
                showSuperUserChatSheet = true
            }
            ReminderNotificationHelper.DEST_SUPER_USER_RENEWALS -> {
                if (successData.isMasterGoogleOwner) {
                    superAdminInitialTab = SuperAdminTab.BILLING
                    viewModel.setSuperAdminMode(true)
                } else {
                    showSuperUserRenewalSheet = true
                }
            }
            ReminderNotificationHelper.DEST_SUPER_USER_REQUESTS -> {
                if (successData.isMasterGoogleOwner) {
                    superAdminInitialTab = SuperAdminTab.BILLING
                    viewModel.setSuperAdminMode(true)
                } else {
                    currentTab = AppTab.SETTINGS
                }
            }
            ReminderNotificationHelper.DEST_SUPER_USER_LICENSES -> {
                if (successData.isMasterGoogleOwner) {
                    superAdminInitialTab = SuperAdminTab.USERS
                    viewModel.setSuperAdminMode(true)
                }
            }
            ReminderNotificationHelper.DEST_WORKSPACE_INVITES -> {
                viewModel.setSuperAdminMode(false)
                currentTab = AppTab.SETTINGS
            }
            ReminderNotificationHelper.DEST_APP_UPDATE -> {
                if (successData.isMasterGoogleOwner) {
                    superAdminInitialTab = SuperAdminTab.CONTROLS
                    viewModel.setSuperAdminMode(true)
                } else {
                    val latest = successData.latestActiveAppUpdate
                    if (latest != null) {
                        promptedAppUpdate = latest
                        if (autoStartUpdateDownload) {
                            AppUpdateDownloader.startDownload(context, latest)
                        }
                    } else {
                        currentTab = AppTab.SETTINGS
                    }
                }
            }
        }
    }

    fun handleInAppQuickReplyChat(alert: InAppSuperUserAlert, replyText: String) {
        val targetEmail = alert.targetEmail?.ifBlank { null }
            ?: alert.chatSenderEmail?.ifBlank { null }
            ?: StaffAuthConstants.SUPER_USER_ID
        val targetName = alert.targetName?.ifBlank { null } ?: "Admin Utama"
        viewModel.sendSuperUserChat(
            targetEmail = targetEmail,
            targetName = targetName,
            messageText = replyText
        ) {
            viewModel.postMessage("Balasan cepat terkirim ke $targetName")
        }
        if (alert.entityId.isNotBlank()) {
            viewModel.markSuperUserChatsRead(listOf(alert.entityId))
        }
        isInAppAlertInteracting = false
        popCurrentInAppAlert()
    }

    fun handleInAppQuickAction(alert: InAppSuperUserAlert, actionId: String) {
        isInAppAlertInteracting = false
        popCurrentInAppAlert()
        when (actionId) {
            InAppAlertQuickAction.MARK_READ -> {
                if (alert.entityId.isNotBlank()) {
                    viewModel.markSuperUserChatsRead(listOf(alert.entityId))
                    viewModel.postMessage("Pesan ditandai sudah dibaca")
                }
            }
            InAppAlertQuickAction.APPROVE_RENEWAL -> {
                viewModel.quickApproveRenewalById(alert.entityId)
            }
            InAppAlertQuickAction.REJECT_RENEWAL -> {
                viewModel.quickRejectRenewalById(alert.entityId)
            }
            InAppAlertQuickAction.APPROVE_REQUEST -> {
                viewModel.quickApproveRequestById(alert.entityId)
            }
            InAppAlertQuickAction.REJECT_REQUEST -> {
                viewModel.quickRejectRequestById(alert.entityId)
            }
            InAppAlertQuickAction.EXTEND_30 -> {
                viewModel.quickExtendLicenseById(alert.entityId, 30)
            }
            InAppAlertQuickAction.OPEN_CHAT -> {
                navigateFromNotification(ReminderNotificationHelper.DEST_SUPER_USER_CHAT, alert.chatSenderEmail ?: alert.targetEmail)
            }
            InAppAlertQuickAction.ACCEPT_INVITE -> {
                viewModel.quickAcceptInviteById(alert.entityId)
            }
            InAppAlertQuickAction.DOWNLOAD_UPDATE -> {
                val successData = (workspaceState as? UiState.Success)?.data
                val matchedRelease = successData?.appUpdateReleases
                    ?.firstOrNull { it.id == alert.entityId && it.active }
                    ?: successData?.latestActiveAppUpdate
                    ?: alert.actionUrl?.trim()?.takeIf { it.startsWith("https://") }?.let { safeUrl ->
                        com.bukukredit.bukukredit.data.model.AppUpdateRelease(
                            id = alert.entityId.ifBlank { "update_alert" },
                            versionName = alert.title.substringAfter("v", "terbaru").trim(),
                            downloadUrl = safeUrl,
                            apkFileName = "BukuKredit_update.apk",
                            active = true
                        )
                    }
                if (matchedRelease != null) {
                    promptedAppUpdate = matchedRelease
                    AppUpdateDownloader.startDownload(context, matchedRelease)
                } else {
                    navigateFromNotification(alert.destination, alert.chatSenderEmail, autoStartUpdateDownload = true)
                }
            }
        }
    }

    LaunchedEffect(showSuperUserChatSheet) {
        SuperUserBackgroundNotificationEngine.isSuperUserChatSheetOpen = showSuperUserChatSheet
    }

    // Ensure Super User Utama immediately requests notification permission & schedules periodic sync
    // even while on the Role Login Screen (before entering a role session).
    LaunchedEffect(googleEmail) {
        if (StaffAuthConstants.isMasterGoogleAccount(googleEmail) &&
            SuperUserNotificationStateStore.isBackgroundAlertsEnabled(context)
        ) {
            SuperUserBackgroundNotificationEngine.refreshRealtimeListeners(context)
            ReminderNotificationHelper.scheduleSuperUserBackgroundSync(context, true)
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !ReminderNotificationHelper.hasNotificationPermission(context) &&
                !SuperUserNotificationStateStore.hasPromptedNotificationPermission(context)
            ) {
                SuperUserNotificationStateStore.markPromptedNotificationPermission(context)
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val activeRoleForAlerts = (workspaceState as? UiState.Success)?.data?.currentRole
    val isMasterOwnerForAlerts = (workspaceState as? UiState.Success)?.data?.isMasterGoogleOwner == true
    LaunchedEffect(activeRoleForAlerts, isMasterOwnerForAlerts) {
        val role = activeRoleForAlerts ?: return@LaunchedEffect
        val isSuperUser = role == WorkspaceRole.SUPER_USER
        SuperUserNotificationStateStore.setActiveRoleSuperUser(context, isSuperUser)
        SuperUserBackgroundNotificationEngine.refreshRealtimeListeners(context)
        val eligible = (isMasterOwnerForAlerts || isSuperUser) &&
            SuperUserNotificationStateStore.isBackgroundAlertsEnabled(context)
        if (eligible) {
            ReminderNotificationHelper.scheduleSuperUserBackgroundSync(context, true)
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !ReminderNotificationHelper.hasNotificationPermission(context) &&
                !SuperUserNotificationStateStore.hasPromptedNotificationPermission(context)
            ) {
                SuperUserNotificationStateStore.markPromptedNotificationPermission(context)
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Handle tap on any Super User system notification to open the relevant section directly
    LaunchedEffect(
        pendingNotificationDestination,
        pendingNotificationChatSender,
        pendingAutoStartUpdateDownload,
        workspaceState
    ) {
        val dest = pendingNotificationDestination ?: return@LaunchedEffect
        val successData = (workspaceState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (successData.staffSession.isLoggedIn && successData.staffSession.firebaseUid == currentUserId) {
            navigateFromNotification(dest, pendingNotificationChatSender, pendingAutoStartUpdateDownload)
            onConsumeNotificationDestination()
        }
    }

    // Automatically generate & store agreement PDF inside backup folder "Buku Kredit" upon credit creation
    LaunchedEffect(lastCreatedCreditForPdf) {
        val createdContract = lastCreatedCreditForPdf ?: return@LaunchedEffect
        val successData = (workspaceState as? UiState.Success)?.data
        val profile = successData?.profile
        val linkedCustomer = successData?.customers?.let { customers ->
            val targetKtp = FormatUtils.normalizeKtp(createdContract.customerKtpNumber)
            val targetName = createdContract.customerName.trim()
            customers.firstOrNull { createdContract.customerId.isNotBlank() && it.id == createdContract.customerId }
                ?: customers.firstOrNull { targetKtp.isNotBlank() && FormatUtils.normalizeKtp(it.ktpNumber) == targetKtp }
                ?: customers.firstOrNull { targetName.isNotBlank() && it.name.trim().equals(targetName, ignoreCase = true) }
        }
        val linkedCustSig = linkedCustomer?.signatureBase64.orEmpty()
        val effectiveContract = createdContract.copy(
            customerSignatureBase64 = linkedCustSig.ifBlank { createdContract.customerSignatureBase64 },
            firstPartySignatureBase64 = profile?.firstPartySignatureBase64.orEmpty()
                .ifBlank { createdContract.firstPartySignatureBase64 },
            witness1Name = createdContract.witness1Name.ifBlank { profile?.defaultWitness1Name.orEmpty().trim() },
            witness1SignatureBase64 = createdContract.witness1SignatureBase64
                .ifBlank { profile?.defaultWitness1SignatureBase64.orEmpty() },
            witness2Name = createdContract.witness2Name.ifBlank { profile?.defaultWitness2Name.orEmpty().trim() },
            witness2SignatureBase64 = createdContract.witness2SignatureBase64
                .ifBlank { profile?.defaultWitness2SignatureBase64.orEmpty() }
        )
        withContext(Dispatchers.IO) {
            runCatching {
                val resolvedText = CreditAgreementHelper.renderFallbackFromContract(effectiveContract, profile)
                val pdfBytes = CreditAgreementPdfGenerator.generatePdfBytes(
                    credit = effectiveContract,
                    profile = profile,
                    resolvedAgreementText = resolvedText,
                    customerFacePhotoBase64 = linkedCustomer?.facePhotoBase64.orEmpty(),
                    customerKtpPhotoBase64 = linkedCustomer?.ktpPhotoBase64.orEmpty()
                )
                val fileName = CreditAgreementPdfGenerator.buildSuggestedFileName(effectiveContract)
                sdCardManager.saveAgreementPdf(fileName, pdfBytes)
            }
        }
        viewModel.clearLastCreatedCreditForPdf()
    }

    // Automatic background local SD card / storage backup: JSON + Excel in "Buku Kredit", photos in separate folder
    LaunchedEffect(localBackupCounter, sdBackupPrefs.autoBackupEnabled) {
        if (localBackupCounter > 0 && sdBackupPrefs.autoBackupEnabled) {
            // Debounce rapid consecutive edits so we never stall or trigger duplicate full exports
            kotlinx.coroutines.delay(900L)
            val photoHint = when {
                sdBackupPrefs.customTreeUri.isNotBlank() ->
                    "${sdBackupPrefs.customFolderLabel.substringBefore(" / ").ifBlank { "SD Card" }} / ${SdCardBackupManager.PHOTO_FOLDER_NAME}"
                sdCardManager.supportsDirectMediaStoreFolder() ->
                    "Pictures / ${SdCardBackupManager.PHOTO_FOLDER_NAME}"
                else -> SdCardBackupManager.PHOTO_FOLDER_NAME
            }
            val bundle = withContext(Dispatchers.Default) {
                viewModel.buildBackupBundle(photoHint)
            }
            if (bundle != null) {
                sdCardManager.saveBackupBundle(bundle, isAutoBackup = true)
            }
        }
    }

    // Gate on Role Login Screen (Super User / User / Kolektor).
    val successState = workspaceState as? UiState.Success
    val hasValidRoleSession = successState != null &&
        successState.data.staffSession.isLoggedIn &&
        successState.data.staffSession.firebaseUid == currentUserId
    if (successState != null && !hasValidRoleSession) {
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientBlurBackdrop(appearance)
            RoleLoginScreen(
                profile = successState.data.profile,
                googleEmail = googleEmail,
                isMasterGoogleOwner = successState.data.isMasterGoogleOwner,
                registeredLoginRole = successState.data.registeredLoginRole,
                linkedStaffUsernameHint = successState.data.linkedStaffUsernameHint,
                isLinkingGoogleInvite = successState.data.isLinkingGoogleInvite,
                ownSuperUserLicense = successState.data.ownSuperUserLicense,
                ownLatestSuperUserRequest = successState.data.ownLatestSuperUserRequest,
                billingConfig = successState.data.superUserBillingConfig,
                masterSecurityPrefs = masterSecurityPrefs,
                staffCount = successState.data.registeredStaffCount,
                onLogin = { role, userId, password, onResult ->
                    viewModel.loginWithRole(role, userId, password) { ok, msg ->
                        if (ok) {
                            currentTab = AppTab.DASHBOARD
                            viewModel.postMessage(msg)
                        }
                        onResult(ok, msg)
                    }
                },
                onSetupInitialMasterPassword = { newPass, onResult ->
                    viewModel.setupInitialMasterPassword(newPass) { ok, msg ->
                        if (ok) {
                            currentTab = AppTab.DASHBOARD
                            viewModel.postMessage(msg)
                        }
                        onResult(ok, msg)
                    }
                },
                onResetPasswordWithEmailOtp = { role, targetId, newPass, onResult ->
                    viewModel.resetPasswordWithVerifiedEmailOtp(role, targetId, newPass) { ok, msg ->
                        if (ok) viewModel.postMessage(msg)
                        onResult(ok, msg)
                    }
                },
                onSubmitSuperUserRequest = { email, name, password, days, wa, storeName, businessType, businessLocation, fullAddress, additionalNotes, onResult ->
                    viewModel.submitSuperUserRegistration(
                        emailInput = email,
                        displayName = name,
                        passwordPlain = password,
                        requestedDays = days,
                        whatsappNumber = wa,
                        storeName = storeName,
                        businessType = businessType,
                        businessLocation = businessLocation,
                        fullAddress = fullAddress,
                        additionalNotes = additionalNotes,
                        autoLoginAfterRegister = true,
                        onResult = onResult
                    )
                },
                onOpenRenewalSheet = { showSuperUserRenewalSheet = true },
                onSwitchGoogleAccount = {
                    viewModel.logoutStaffSession()
                    AuthManager.signOut(credentialManager, coroutineScope)
                    onSwitchToGoogleAuth()
                }
            )
            if (showSuperUserRenewalSheet && !successState.data.isMasterGoogleOwner) {
                SuperUserRenewalSheet(
                    billingConfig = successState.data.superUserBillingConfig,
                    ownLicense = successState.data.ownSuperUserLicense,
                    ownRenewals = successState.data.ownSuperUserRenewals,
                    defaultDisplayName = successState.data.ownSuperUserLicense?.displayName?.ifBlank { null }
                        ?: successState.data.profile?.storeName?.ifBlank { null }
                        ?: googleEmail.substringBefore("@"),
                    isSubmitting = isMutating,
                    onSubmitRenewal = { name, days, amount, method, sender, notes, proofPhoto, onResult ->
                        viewModel.submitSuperUserRenewal(
                            displayName = name,
                            requestedDays = days,
                            amountPaid = amount,
                            paymentMethod = method,
                            senderAccountName = sender,
                            notes = notes,
                            proofPhotoBase64 = proofPhoto,
                            onResult = onResult
                        )
                    },
                    onDeleteRenewal = { req -> viewModel.deleteSuperUserRenewal(req) },
                    onMessage = { msg -> viewModel.postMessage(msg) },
                    onDismiss = { showSuperUserRenewalSheet = false }
                )
            }
            val loginPromptRelease = promptedAppUpdate
            if (loginPromptRelease != null && !successState.data.isMasterGoogleOwner) {
                AppUpdatePromptDialog(
                    release = loginPromptRelease,
                    onDismiss = { promptedAppUpdate = null },
                    onMessage = { msg -> viewModel.postMessage(msg) }
                )
            }
            InAppSuperUserAlertOverlay(
                alert = activeInAppAlert,
                isMasterOwner = StaffAuthConstants.isMasterGoogleAccount(googleEmail),
                queuedMoreCount = queuedMoreAlertCount,
                onOpen = {
                    isInAppAlertInteracting = false
                    popCurrentInAppAlert()
                    viewModel.postMessage("Silakan masuk sebagai Super User untuk membuka: ${it.title}")
                },
                onQuickReplyChat = { alert, reply ->
                    isInAppAlertInteracting = false
                    popCurrentInAppAlert()
                    viewModel.postMessage("Masuk sebagai Super User terlebih dahulu untuk membalas: $reply")
                },
                onQuickAction = { alert, actionId ->
                    if (actionId == InAppAlertQuickAction.DOWNLOAD_UPDATE) {
                        handleInAppQuickAction(alert, actionId)
                    } else {
                        isInAppAlertInteracting = false
                        popCurrentInAppAlert()
                        viewModel.postMessage("Masuk sebagai Super User terlebih dahulu untuk memproses notifikasi ini.")
                    }
                },
                onInteractionChanged = { isInAppAlertInteracting = it },
                onDismiss = {
                    isInAppAlertInteracting = false
                    popCurrentInAppAlert()
                },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
        return
    }

    // Exclusive Mode Super Admin full-screen workspace — lazily mounted in WorkspaceModeHosts.kt
    if (successState != null &&
        hasValidRoleSession &&
        successState.data.isSuperAdminModeActive &&
        successState.data.isMasterGoogleOwner &&
        successState.data.currentRole == WorkspaceRole.SUPER_USER
    ) {
        SuperAdminWorkspaceHost(
            adminData = successState.data,
            googleEmail = googleEmail,
            appearance = appearance,
            masterSecurityPrefs = masterSecurityPrefs,
            isMutating = isMutating,
            snackbarHostState = snackbarHostState,
            initialTab = superAdminInitialTab,
            viewModel = viewModel,
            playAppSound = playAppSound,
            showSuperUserChatSheet = showSuperUserChatSheet,
            chatInitialRecipientEmail = chatInitialRecipientEmail,
            onOpenChat = { recipientEmail ->
                chatInitialRecipientEmail = recipientEmail
                showSuperUserChatSheet = true
            },
            onDismissChat = {
                showSuperUserChatSheet = false
                chatInitialRecipientEmail = null
            },
            pendingPinProtectedAction = pendingPinProtectedAction,
            onRunWithMasterPinGuard = ::runWithMasterPinGuard,
            onClearPendingPinAction = { pendingPinProtectedAction = null },
            isMasterVaultLocked = isMasterVaultLocked,
            onUnlockVault = {
                isMasterVaultLocked = false
                lastBackgroundAtMillis = 0L
            },
            activeInAppAlert = activeInAppAlert,
            queuedMoreAlertCount = queuedMoreAlertCount,
            onOpenNotificationAlert = { clicked ->
                isInAppAlertInteracting = false
                popCurrentInAppAlert()
                navigateFromNotification(clicked.destination, clicked.chatSenderEmail)
            },
            onQuickReplyChat = ::handleInAppQuickReplyChat,
            onQuickAction = ::handleInAppQuickAction,
            onAlertInteractionChanged = { isInAppAlertInteracting = it },
            onDismissAlert = {
                isInAppAlertInteracting = false
                popCurrentInAppAlert()
            }
        )
        return
    }

    // Dedicated Mode Bagi Data ke Wilayah — lazily mounted in WorkspaceModeHosts.kt
    val regionModeData = (workspaceState as? UiState.Success)?.data
    if (isRegionDivisionModeActive &&
        regionModeData != null &&
        regionModeData.currentRole == WorkspaceRole.SUPER_USER
    ) {
        RegionDivisionWorkspaceHost(
            regionModeData = regionModeData,
            appearance = appearance,
            initialTab = regionDivisionInitialTab,
            snackbarHostState = snackbarHostState,
            viewModel = viewModel,
            playAppSound = playAppSound,
            onExitMode = { isRegionDivisionModeActive = false },
            onSelectFilterAndReturnDashboard = { filterId ->
                viewModel.setSuperUserTenantFilter(filterId)
                isRegionDivisionModeActive = false
                currentTab = AppTab.DASHBOARD
            }
        )
        return
    }

    val haptic = LocalHapticFeedback.current
    val isGlassTheme = appearance.themeMode == AppThemeMode.GLASS ||
        appearance.themeMode == AppThemeMode.GLASS_LIGHT ||
        appearance.themeMode == AppThemeMode.GLASS_DARK ||
        appearance.themeMode == AppThemeMode.AURORA_GLASS
    val useGlassBackdrop = appearance.blurBackdropEnabled && (
        appearance.blurRadiusDp > 0f ||
            isGlassTheme ||
            appearance.cardStyle == CardStylePreset.GLASS ||
            appearance.cardStyle == CardStylePreset.FROSTED_GLASS ||
            appearance.cardStyle == CardStylePreset.GRADIENT_GLASS ||
            appearance.ambientMotion != AmbientMotionStyle.OFF
        )
    val barContainerColor = if (
        appearance.blurNavBarEnabled &&
        (appearance.blurRadiusDp > 0f || isGlassTheme || appearance.cardStyle == CardStylePreset.GLASS || appearance.cardStyle == CardStylePreset.FROSTED_GLASS || appearance.cardStyle == CardStylePreset.GRADIENT_GLASS)
    ) {
        MaterialTheme.colorScheme.background.copy(alpha = appearance.glassSurfaceAlpha.coerceIn(0.50f, 0.95f))
    } else {
        MaterialTheme.colorScheme.background
    }

    fun selectTab(tab: AppTab) {
        if (currentTab != tab) {
            currentTab = tab
            if (appearance.hapticFeedbackEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            playAppSound(SoundEvent.NAVIGATION)
        }
    }

    val activeAppMode = (workspaceState as? UiState.Success)?.data?.appMode ?: AppOperatingMode.KREDIT
    val isHutangMode = activeAppMode == AppOperatingMode.HUTANG_PIUTANG

    val activeWorkspaceData = (workspaceState as? UiState.Success)?.data
    CompositionLocalProvider(
        LocalAppSoundPlayer provides playAppSound,
        LocalRegisteredIdentities provides activeWorkspaceData?.registeredIdentities.orEmpty()
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (useGlassBackdrop) Color.Transparent else MaterialTheme.colorScheme.background)
    ) {
        AmbientBlurBackdrop(appearance)

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp
            val showBottomNav = !useRail && !appearance.hideBottomNavBar
            val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val bottomOverlayClearance = if (showBottomNav) bottomBarOverlayClearanceFor(appearance) + navBarBottomDp else navBarBottomDp
            val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val topCurvedClearance = topCurvedBoundaryClearanceFor(statusBarTopDp)

            CompositionLocalProvider(
                LocalBottomNavOverlayClearance provides bottomOverlayClearance,
                LocalTopCurvedBoundaryClearance provides topCurvedClearance,
                LocalOpenTopNavigation provides {
                    playAppSound(SoundEvent.NAVIGATION)
                    showTopNavMenu = true
                },
                LocalOpenBadDebtRegistry provides {
                    playAppSound(SoundEvent.NAVIGATION)
                    badDebtPreselectedCustomer = null
                    showBadDebtRegistryModal = true
                },
                LocalBadDebtCount provides (activeWorkspaceData?.totalBadDebtBadgeCount ?: 0)
            ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = barContainerColor,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val tabLabel = tab.labelForMode(isHutangMode)
                                TactileNavItem(
                                    selected = selected,
                                    onClick = { selectTab(tab) },
                                    icon = AppIconPackResolver.navIcon(
                                        pack = appearance.iconPack,
                                        tab = tab.tabKey,
                                        selected = selected,
                                        isHutangMode = isHutangMode
                                    ),
                                    label = tabLabel,
                                    modifier = Modifier
                                        .padding(vertical = 4.dp, horizontal = 4.dp)
                                        .testTag("main_rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (val state = workspaceState) {
                            is UiState.Loading -> {
                                WorkspaceLoadingSkeleton(
                                    onRetrySync = { viewModel.syncNow() }
                                )
                            }

                            is UiState.Error -> {
                                WorkspaceErrorFallbackCard(
                                    message = state.message,
                                    onRetrySync = { viewModel.syncNow() },
                                    onClearCacheAndRecover = {
                                        GlobalCrashRecoveryManager.manualClearVolatileCaches(context)
                                        viewModel.runLocalSelfHealPass()
                                        viewModel.syncNow()
                                    },
                                    onOpenSettings = { currentTab = AppTab.SETTINGS },
                                    onContinueOfflineMode = {
                                        viewModel.toggleManualOfflineMode(true)
                                    }
                                )
                            }

                            is UiState.Success -> {
                                val data = remember(state.data, liveManualOffline) {
                                    if (state.data.syncStatus.isManualOfflineMode == liveManualOffline) {
                                        state.data
                                    } else {
                                        val baseSync = state.data.syncStatus
                                        val updatedConnState = when {
                                            liveManualOffline || !baseSync.isNetworkOnline -> SyncConnectionState.OFFLINE_LOCAL
                                            baseSync.pendingWritesCount > 0 -> SyncConnectionState.SYNCING
                                            else -> SyncConnectionState.ONLINE_SYNCED
                                        }
                                        state.data.copy(
                                            syncState = updatedConnState,
                                            syncStatus = baseSync.copy(
                                                connectionState = updatedConnState,
                                                isManualOfflineMode = liveManualOffline
                                            )
                                        )
                                    }
                                }
                                KeepAliveTabHost(
                                    currentTab = currentTab,
                                    onTabSelected = ::selectTab
                                ) { tab ->
                                    when (tab) {
                                        AppTab.DASHBOARD -> DashboardScreen(
                                            data = data,
                                            onOpenCredits = { selectTab(AppTab.CREDITS) },
                                            onOpenReports = { selectTab(AppTab.REPORTS) },
                                            onOpenSettings = { selectTab(AppTab.SETTINGS) },
                                            onQuickPayCredit = { credit ->
                                                initialPayCredit = credit
                                                selectTab(AppTab.CREDITS)
                                            },
                                            onOpenNewCredit = {
                                                createCreditInitialType = if (data.appMode == AppOperatingMode.HUTANG_PIUTANG) {
                                                    ContractType.HUTANG
                                                } else {
                                                    ContractType.KREDIT
                                                }
                                                preselectedCustomerId = null
                                                preselectedProductId = null
                                                openNewCreditOnCredits = true
                                                selectTab(AppTab.CREDITS)
                                            },
                                            onOpenNewHutang = {
                                                createCreditInitialType = ContractType.HUTANG
                                                preselectedCustomerId = null
                                                preselectedProductId = null
                                                openNewCreditOnCredits = true
                                                selectTab(AppTab.CREDITS)
                                            },
                                            onOpenReceipt = { entry -> viewModel.openReceipt(entry) },
                                            onAcceptInvite = { invite -> viewModel.acceptInvite(invite) },
                                            onOpenCalculator = { showCalculatorSheet = true },
                                            onSelectSuperUserTenantFilter = { filterId ->
                                                viewModel.setSuperUserTenantFilter(filterId)
                                            },
                                            onSyncNow = { viewModel.syncNow() },
                                            onToggleManualOfflineMode = { offline ->
                                                viewModel.toggleManualOfflineMode(offline)
                                            },
                                            onToggleHideBalances = { hide ->
                                                coroutineScope.launch {
                                                    customizationStore.toggleHideBalances(hide)
                                                }
                                            },
                                            onOpenSuperAdminMode = {
                                                superAdminInitialTab = SuperAdminTab.OVERVIEW
                                                viewModel.setSuperAdminMode(true)
                                            },
                                            onOpenSuperAdminRequests = {
                                                superAdminInitialTab = SuperAdminTab.BILLING
                                                viewModel.setSuperAdminMode(true)
                                            },
                                            onApproveSuperUserRequest = { req, config ->
                                                runWithMasterPinGuard("Setujui Pendaftaran Super User") {
                                                    viewModel.approveSuperUserRequest(
                                                        request = req,
                                                        overrideDays = config.days,
                                                        allowedAppMode = config.allowedAppMode,
                                                        maxStaffAccounts = config.maxStaffAccounts,
                                                        canExportBackup = config.canExportBackup,
                                                        canUseCalculator = config.canUseCalculator,
                                                        adminTag = config.adminTag,
                                                        adminNotes = config.adminNotes
                                                    )
                                                }
                                            },
                                            onRejectSuperUserRequest = { req, reason ->
                                                runWithMasterPinGuard("Tolak Pendaftaran Super User") {
                                                    viewModel.rejectSuperUserRequest(req, reason)
                                                }
                                            },
                                            onOpenRenewalSheet = {
                                                showSuperUserRenewalSheet = true
                                            },
                                            onOpenSuperUserChat = {
                                                chatInitialRecipientEmail = null
                                                showSuperUserChatSheet = true
                                            },
                                            onOpenDailyRemittance = {
                                                showDailyRemittanceDialog = true
                                            },
                                            onOpenRegionDivisionMode = { tab ->
                                                regionDivisionInitialTab = tab
                                                isRegionDivisionModeActive = true
                                            },
                                            onOpenRegionAssignment = {
                                                regionDivisionInitialTab = RegionDivisionTab.TRANSFER
                                                isRegionDivisionModeActive = true
                                            },
                                            onOpenManageRegions = {
                                                regionDivisionInitialTab = RegionDivisionTab.OVERVIEW
                                                isRegionDivisionModeActive = true
                                            },
                                            onMessage = { msg -> viewModel.postMessage(msg) }
                                        )

                                        AppTab.CREDITS -> CreditsScreen(
                                            data = data,
                                            showNewCreditInitial = openNewCreditOnCredits,
                                            initialCreateContractType = createCreditInitialType,
                                            initialPayCredit = initialPayCredit,
                                            preselectedCustomerId = preselectedCustomerId,
                                            preselectedProductId = preselectedProductId,
                                            draftPrefill = creditDraftPrefill,
                                            calculatorRates = calculatorRates,
                                            onOpenCalculator = { showCalculatorSheet = true },
                                            onClearInitialActions = {
                                                openNewCreditOnCredits = false
                                                createCreditInitialType = ContractType.KREDIT
                                                initialPayCredit = null
                                                preselectedCustomerId = null
                                                preselectedProductId = null
                                                creditDraftPrefill = null
                                            },
                                            onCreateCredit = { cust, ktp, prod, total, dp, freq, tenor, start, method, firstDue, finalDue, customInst, handoverPhoto, tmplId, agreementText, custSig, firstSig, w1Name, w1Sig, w2Name, w2Sig, assignedColId, contractType, regionCode ->
                                                viewModel.createCreditContract(
                                                    customer = cust,
                                                    customerKtpNumber = ktp,
                                                    product = prod,
                                                    totalPrice = total,
                                                    downPayment = dp,
                                                    frequency = freq,
                                                    totalInstallments = tenor,
                                                    startDateMillis = start,
                                                    dpMethod = method,
                                                    firstDueDateMillis = firstDue,
                                                    finalDueDateMillis = finalDue,
                                                    customInstallmentAmount = customInst,
                                                    handoverPhotoBase64 = handoverPhoto,
                                                    agreementTemplateId = tmplId,
                                                    agreementText = agreementText,
                                                    customerSignatureBase64 = custSig,
                                                    firstPartySignatureBase64 = firstSig,
                                                    witness1Name = w1Name,
                                                    witness1SignatureBase64 = w1Sig,
                                                    witness2Name = w2Name,
                                                    witness2SignatureBase64 = w2Sig,
                                                    assignedCollectorId = assignedColId,
                                                    contractType = contractType,
                                                    regionCode = regionCode
                                                )
                                            },
                                            onUpdateCreditAgreement = { id, text, custSig, firstSig, w1Name, w1Sig, w2Name, w2Sig ->
                                                viewModel.updateCreditAgreement(
                                                    creditId = id,
                                                    agreementText = text,
                                                    customerSignatureBase64 = custSig,
                                                    firstPartySignatureBase64 = firstSig,
                                                    witness1Name = w1Name,
                                                    witness1SignatureBase64 = w1Sig,
                                                    witness2Name = w2Name,
                                                    witness2SignatureBase64 = w2Sig
                                                )
                                            },
                                            onSaveDefaultAgreementTemplate = { tmpl ->
                                                viewModel.updateAgreementTemplate(tmpl)
                                            },
                                            onQuickAddCustomerFull = { name, ktp, phone, address, notes, face, ktpPhoto, sig, regionCode, onDone ->
                                                viewModel.saveCustomer(
                                                    customerId = null,
                                                    name = name,
                                                    ktpNumber = ktp,
                                                    phone = phone,
                                                    address = address,
                                                    notes = notes,
                                                    facePhotoBase64 = face,
                                                    ktpPhotoBase64 = ktpPhoto,
                                                    signatureBase64 = sig,
                                                    regionCode = regionCode
                                                ) { newId ->
                                                    onDone(
                                                        Customer(
                                                            id = newId,
                                                            userId = currentUserId,
                                                            name = name,
                                                            ktpNumber = ktp,
                                                            phone = phone,
                                                            address = address,
                                                            notes = notes,
                                                            facePhotoBase64 = face,
                                                            ktpPhotoBase64 = ktpPhoto,
                                                            signatureBase64 = sig,
                                                            regionCode = regionCode
                                                        )
                                                    )
                                                }
                                            },
                                            onQuickAddProduct = { name, cashPrice, marginPercent, creditPrice, photoBase64, onDone ->
                                                val defaultCat = if (data.appMode == AppOperatingMode.HUTANG_PIUTANG) "Bulanan" else "Umum"
                                                viewModel.saveProduct(
                                                    productId = null,
                                                    name = name,
                                                    category = defaultCat,
                                                    cashPrice = cashPrice,
                                                    creditMarginPercent = marginPercent,
                                                    defaultCreditPrice = creditPrice,
                                                    stock = 1L,
                                                    photoBase64 = photoBase64
                                                ) { newId ->
                                                    onDone(
                                                        ProductItem(
                                                            id = newId,
                                                            userId = currentUserId,
                                                            name = name,
                                                            category = defaultCat,
                                                            cashPrice = cashPrice,
                                                            creditMarginPercent = marginPercent,
                                                            defaultCreditPrice = creditPrice,
                                                            stock = 1L,
                                                            photoBase64 = photoBase64,
                                                            appMode = data.appMode.name
                                                        )
                                                    )
                                                }
                                            },
                                            onPayInstallment = { credit, amount, method, notes ->
                                                viewModel.recordInstallmentPayment(credit, amount, method, notes) { receipt ->
                                                    val targetPrinter = printerSettings.savedPrinter
                                                    if (printerSettings.autoPrintOnPayment &&
                                                        targetPrinter != null &&
                                                        printerManager.hasPermissions()
                                                    ) {
                                                        coroutineScope.launch {
                                                            printerManager.printReceipt(
                                                                printerAddress = targetPrinter.address,
                                                                entry = receipt,
                                                                profile = data.profile,
                                                                relatedCredit = credit,
                                                                nextDueDateMillis = receipt.nextDueDateMillis,
                                                                receiptPrefs = receiptPrefs
                                                            ).onSuccess {
                                                                viewModel.postMessage("Struk cicilan dicetak otomatis ke ${targetPrinter.name}")
                                                            }.onFailure { err ->
                                                                viewModel.postMessage("Auto-cetak gagal: ${err.localizedMessage}")
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            onCancelInstallment = { credit, payment ->
                                                runWithSensitiveTransactionPinGuard("Batalkan Pembayaran Cicilan") {
                                                    viewModel.cancelInstallmentPayment(credit, payment)
                                                }
                                            },
                                            onUpdateCreditDetail = { credit, prodName, phone, ktp, total, dp, freq, tenor, instAmt, nextDue, finalDue, regCode, colId, onDone ->
                                                runWithSensitiveTransactionPinGuard("Ubah Detail / Nominal Kredit") {
                                                    viewModel.updateCreditDetail(
                                                        credit = credit,
                                                        productName = prodName,
                                                        customerPhone = phone,
                                                        customerKtpNumber = ktp,
                                                        totalPrice = total,
                                                        downPayment = dp,
                                                        frequency = freq,
                                                        totalInstallments = tenor,
                                                        customInstallmentAmount = instAmt,
                                                        nextDueDateMillis = nextDue,
                                                        finalDueDateMillis = finalDue,
                                                        regionCode = regCode,
                                                        assignedCollectorId = colId,
                                                        onDone = onDone
                                                    )
                                                }
                                            },
                                            onSaveAgreementPdf = { fileName, pdfBytes ->
                                                coroutineScope.launch {
                                                    sdCardManager.saveAgreementPdf(fileName, pdfBytes)
                                                        .onSuccess { saved ->
                                                            viewModel.postMessage("PDF Perjanjian disimpan: ${saved.name} (${saved.locationLabel})")
                                                        }
                                                        .onFailure { err ->
                                                            viewModel.postMessage(err.localizedMessage ?: "Gagal menyimpan PDF ke folder backup")
                                                        }
                                                }
                                            },
                                            onDeleteCredit = { id ->
                                                runWithSensitiveTransactionPinGuard("Hapus Kontrak Kredit") {
                                                    viewModel.deleteCredit(id)
                                                }
                                            },
                                            onOpenReceipt = { entry -> viewModel.openReceipt(entry) },
                                            onSyncNow = { viewModel.syncNow() },
                                            initialFilterOverdue = filterOverdueOnCredits,
                                            onConsumeInitialFilterOverdue = { filterOverdueOnCredits = false },
                                            onMessage = { msg -> viewModel.postMessage(msg) }
                                        )

                                        AppTab.CATALOG -> CatalogScreen(
                                            data = data,
                                            calculatorRates = calculatorRates,
                                            onSaveCustomer = { id, name, ktp, phone, address, notes, face, ktpPhoto, sig, regionCode, custGoogleEmail, custLimitRp ->
                                                viewModel.saveCustomer(
                                                    customerId = id,
                                                    name = name,
                                                    ktpNumber = ktp,
                                                    phone = phone,
                                                    address = address,
                                                    notes = notes,
                                                    facePhotoBase64 = face,
                                                    ktpPhotoBase64 = ktpPhoto,
                                                    signatureBase64 = sig,
                                                    regionCode = regionCode,
                                                    googleEmail = custGoogleEmail,
                                                    creditLimitRupiah = custLimitRp,
                                                    updatePortalFields = true
                                                )
                                            },
                                            onDeleteCustomer = { id ->
                                                runWithSensitiveTransactionPinGuard("Hapus Data Pelanggan") {
                                                    viewModel.deleteCustomer(id)
                                                }
                                            },
                                            onSaveProduct = { id, name, category, cash, marginPercent, creditPrice, stock, photoBase64 ->
                                                viewModel.saveProduct(
                                                    productId = id,
                                                    name = name,
                                                    category = category,
                                                    cashPrice = cash,
                                                    creditMarginPercent = marginPercent,
                                                    defaultCreditPrice = creditPrice,
                                                    stock = stock,
                                                    photoBase64 = photoBase64
                                                )
                                            },
                                            onDeleteProduct = { id ->
                                                runWithSensitiveTransactionPinGuard("Hapus Data Barang / Paket") {
                                                    viewModel.deleteProduct(id)
                                                }
                                            },
                                            onStartCreditForCustomer = { customer ->
                                                createCreditInitialType = if (data.appMode == AppOperatingMode.HUTANG_PIUTANG) {
                                                    ContractType.HUTANG
                                                } else {
                                                    ContractType.KREDIT
                                                }
                                                preselectedCustomerId = customer.id
                                                preselectedProductId = null
                                                openNewCreditOnCredits = true
                                                currentTab = AppTab.CREDITS
                                            },
                                            onStartCreditForProduct = { product ->
                                                createCreditInitialType = if (data.appMode == AppOperatingMode.HUTANG_PIUTANG) {
                                                    ContractType.HUTANG
                                                } else {
                                                    ContractType.KREDIT
                                                }
                                                preselectedCustomerId = null
                                                preselectedProductId = product.id
                                                openNewCreditOnCredits = true
                                                currentTab = AppTab.CREDITS
                                            },
                                            onReportCustomerBadDebt = { customer ->
                                                badDebtPreselectedCustomer = customer
                                                showBadDebtRegistryModal = true
                                            }
                                        )

                                        AppTab.REPORTS -> ReportsScreen(
                                            data = data,
                                            onRecordGeneralCashflow = { type, title, amount, method, notes ->
                                                viewModel.recordGeneralCashflow(type, title, amount, method, notes)
                                            },
                                            onCancelInstallment = { credit, payment ->
                                                runWithSensitiveTransactionPinGuard("Batalkan Pembayaran Cicilan") {
                                                    viewModel.cancelInstallmentPayment(credit, payment)
                                                }
                                            },
                                            onOpenReceipt = { entry -> viewModel.openReceipt(entry) },
                                            onOpenDailyRemittance = { showDailyRemittanceDialog = true },
                                            onMessage = { msg -> viewModel.postMessage(msg) }
                                        )

                                        AppTab.SETTINGS -> {
                                            LaunchedEffect(data.profile?.storeName) {
                                                data.profile?.storeName?.takeIf { it.isNotBlank() }?.let(onActiveStoreNameChanged)
                                            }
                                            SettingsScreen(
                                                data = data,
                                                printerManager = printerManager,
                                                sdCardManager = sdCardManager,
                                                appearancePrefs = appearance,
                                                soundPrefs = soundPrefs,
                                                receiptPrefs = receiptPrefs,
                                                calculatorRates = calculatorRates,
                                                masterSecurityPrefs = masterSecurityPrefs,
                                                screenCoverPrefs = screenCoverPrefs,
                                                onSaveCalculatorRates = { updated, onDone ->
                                                    runWithSensitiveTransactionPinGuard("Ubah Bunga Kalkulator (Harian/Mingguan/Bulanan)") {
                                                        coroutineScope.launch {
                                                            customizationStore.saveCalculatorRates(updated)
                                                            playAppSound(SoundEvent.RECORD_SAVED)
                                                            viewModel.postMessage("Bunga Kalkulator Harian, Mingguan & Bulanan berhasil disimpan")
                                                            onDone()
                                                        }
                                                    }
                                                },
                                                onConfigureTransactionPin = { enable, newPin, requireForSensitive, onResult ->
                                                    val mustGuardExisting = masterSecurityPrefs.pinEnabled &&
                                                        masterSecurityPrefs.pinHash.isNotBlank() &&
                                                        masterSecurityPrefs.requirePinForSensitiveActions &&
                                                        (!enable || !requireForSensitive || !newPin.isNullOrBlank())
                                                    if (mustGuardExisting) {
                                                        runWithSensitiveTransactionPinGuard("Ubah Pengaturan PIN Transaksi Sensitif") {
                                                            viewModel.configureTransactionPin(
                                                                enable = enable,
                                                                newPin = newPin,
                                                                requireForSensitive = requireForSensitive,
                                                                onResult = onResult
                                                            )
                                                        }
                                                    } else {
                                                        viewModel.configureTransactionPin(
                                                            enable = enable,
                                                            newPin = newPin,
                                                            requireForSensitive = requireForSensitive,
                                                            onResult = onResult
                                                        )
                                                    }
                                                },
                                                onToggleKeepScreenOn = { enabled ->
                                                    coroutineScope.launch {
                                                        customizationStore.saveAppearance(
                                                            appearance.copy(keepScreenOn = enabled)
                                                        )
                                                        playAppSound(SoundEvent.RECORD_SAVED)
                                                        viewModel.postMessage(
                                                            if (enabled) "Layar tetap menyala diaktifkan"
                                                            else "Layar tetap menyala dimatikan (hemat baterai)"
                                                        )
                                                    }
                                                },
                                                onToggleFullScreenAntiScreenshot = { enabled ->
                                                    viewModel.setFullScreenAntiScreenshot(enabled)
                                                },
                                                onSaveScreenCover = { updated ->
                                                    coroutineScope.launch {
                                                        customizationStore.saveScreenCover(updated)
                                                        playAppSound(SoundEvent.RECORD_SAVED)
                                                    }
                                                },
                                                onLaunchScreenCoverNow = onLaunchScreenCoverNow,
                                                onPreviewScreenCoverTheme = onPreviewScreenCoverTheme,
                                                onSaveAppearance = { updated ->
                                                    coroutineScope.launch {
                                                        customizationStore.saveAppearance(updated)
                                                        playAppSound(SoundEvent.RECORD_SAVED)
                                                        viewModel.postMessage("Tampilan warna, blur & animasi diperbarui")
                                                    }
                                                },
                                            onResetAppearance = {
                                                resetAppearanceToDefault()
                                            },
                                            onPickGalleryBackground = {
                                                galleryBgPickerLauncher.launch("image/*")
                                            },
                                            onSaveSoundPrefs = { updated ->
                                                coroutineScope.launch {
                                                    customizationStore.saveSoundPreferences(updated)
                                                    if (updated.enabled) {
                                                        AppSoundEngine.play(SoundEvent.RECORD_SAVED, updated, data.appMode)
                                                    }
                                                    viewModel.postMessage("Pengaturan efek suara disimpan")
                                                }
                                            },
                                            onResetSoundPrefs = {
                                                coroutineScope.launch {
                                                    customizationStore.resetSoundPreferences()
                                                    viewModel.postMessage("Efek suara dikembalikan ke bawaan")
                                                }
                                            },
                                            onSaveReceiptPrefs = { updated ->
                                                coroutineScope.launch {
                                                    customizationStore.saveReceiptDisplay(updated)
                                                    playAppSound(SoundEvent.RECORD_SAVED)
                                                    viewModel.postMessage("Pengaturan kwitansi digital disimpan")
                                                }
                                            },
                                            onLogoutStaffSession = {
                                                viewModel.logoutStaffSession()
                                            },
                                            onSignOutGoogleAccount = {
                                                onSwitchToGoogleAuth()
                                            },
                                            onSwitchAppMode = { mode ->
                                                viewModel.setAppOperatingMode(mode)
                                            },
                                            onOpenSuperAdminMode = {
                                                superAdminInitialTab = SuperAdminTab.OVERVIEW
                                                viewModel.setSuperAdminMode(true)
                                            },
                                            onOpenRegionDivisionMode = { tab ->
                                                regionDivisionInitialTab = tab
                                                isRegionDivisionModeActive = true
                                            },
                                            onToggleManualOfflineMode = { offline ->
                                                viewModel.toggleManualOfflineMode(offline)
                                            },
                                            onSyncNow = {
                                                viewModel.syncNow()
                                            },
                                            onEditOwnAccount = { displayName, phone, ktpNumber, address, face, ktpPhoto, newPass, onDone ->
                                                viewModel.editOwnAccountProfile(
                                                    displayName = displayName,
                                                    phone = phone,
                                                    ktpNumber = ktpNumber,
                                                    address = address,
                                                    facePhotoBase64 = face,
                                                    ktpPhotoBase64 = ktpPhoto,
                                                    newPasswordPlain = newPass,
                                                    onDone = onDone
                                                )
                                            },
                                            onSaveDirectStaffAccount = { accountId, username, staffGoogleEmail, passwordPlain, existingHash, displayName, role, phone, ktp, address, face, ktpPhoto, active, canCreateCust, canEditCust, canCreateProd, canCreateCred, canEditAgr, canCancelPay, canViewRep, canExpBak, canAddCol, allowedAppMode, parentOverride, regionCode, allowedRegionCodes, syncExistingDataToRegion, onDone ->
                                                viewModel.saveDirectStaffAccount(
                                                    accountId = accountId,
                                                    username = username,
                                                    googleEmail = staffGoogleEmail,
                                                    passwordPlain = passwordPlain,
                                                    existingPasswordHash = existingHash,
                                                    displayName = displayName,
                                                    role = role,
                                                    phone = phone,
                                                    ktpNumber = ktp,
                                                    address = address,
                                                    facePhotoBase64 = face,
                                                    ktpPhotoBase64 = ktpPhoto,
                                                    active = active,
                                                    canCreateCustomer = canCreateCust,
                                                    canEditCustomer = canEditCust,
                                                    canCreateProduct = canCreateProd,
                                                    canCreateCredit = canCreateCred,
                                                    canEditAgreement = canEditAgr,
                                                    canCancelPayment = canCancelPay,
                                                    canViewReports = canViewRep,
                                                    canExportBackup = canExpBak,
                                                    canAddCollector = canAddCol,
                                                    allowedAppMode = allowedAppMode,
                                                    parentOverride = parentOverride,
                                                    regionCode = regionCode,
                                                    allowedRegionCodes = allowedRegionCodes,
                                                    syncExistingDataToRegion = syncExistingDataToRegion,
                                                    onDone = onDone
                                                )
                                            },
                                            onDeleteDirectStaffAccount = { accId ->
                                                runWithSensitiveTransactionPinGuard("Hapus Akun Admin / Kolektor") {
                                                    viewModel.deleteDirectStaffAccount(accId)
                                                }
                                            },
                                            onOpenRegionAssignment = {
                                                showRegionAssignmentDialog = true
                                            },
                                            onOpenManageRegions = {
                                                showManageRegionsDialog = true
                                            },
                                            onOpenRenewalSheet = {
                                                showSuperUserRenewalSheet = true
                                            },
                                            onUpdateStoreProfile = { name, phone, addr, logoBase64, footerNote, firstPartySig, w1Name, w1Sig, w2Name, w2Sig ->
                                                viewModel.updateStoreProfile(
                                                    storeName = name,
                                                    storePhone = phone,
                                                    storeAddress = addr,
                                                    storeLogoBase64 = logoBase64,
                                                    receiptFooterNote = footerNote,
                                                    firstPartySignatureBase64 = firstPartySig,
                                                    defaultWitness1Name = w1Name,
                                                    defaultWitness1SignatureBase64 = w1Sig,
                                                    defaultWitness2Name = w2Name,
                                                    defaultWitness2SignatureBase64 = w2Sig
                                                )
                                            },
                                            onUpdateAgreementTemplate = { tmpl ->
                                                viewModel.updateAgreementTemplate(tmpl)
                                            },
                                            onToggleReminder = { enabled ->
                                                viewModel.updateReminderPreference(enabled)
                                            },
                                            onBuildBackupBundle = { photoHint ->
                                                viewModel.buildBackupBundle(photoHint)
                                            },
                                            onRestoreJson = { json ->
                                                runWithSensitiveTransactionPinGuard("Pulihkan / Timpa Data Backup") {
                                                    viewModel.restoreFromJson(json)
                                                }
                                            },
                                            onSwitchWorkspace = { wsId -> viewModel.switchWorkspace(wsId) },
                                            onInviteMember = { email, name, role, onDone ->
                                                viewModel.inviteMember(email, name, role, onDone)
                                            },
                                            onAcceptInvite = { invite -> viewModel.acceptInvite(invite) },
                                            onRevokeInvite = { inviteId -> viewModel.revokeInvite(inviteId) },
                                            onUpdateMemberRole = { uid, role -> viewModel.updateMemberRole(uid, role) },
                                            onToggleMemberActive = { uid, active -> viewModel.toggleMemberActive(uid, active) },
                                            onRemoveMember = { uid -> viewModel.removeMember(uid) },
                                             onLeaveWorkspace = { wsId -> viewModel.leaveWorkspace(wsId) },
                                             onMessage = { msg -> viewModel.postMessage(msg) }
                                         )
                                        }
                                     }
                                }
                            }
                        }
                    }
                }

                if (showBottomNav) {
                    val latestSelectTab by rememberUpdatedState(::selectTab)
                    val bottomNavTabs = remember(currentTab, appearance.iconPack, isHutangMode) {
                        AppTab.entries.map { tab ->
                            val selected = currentTab == tab
                            StyledNavTabSpec(
                                id = tab.name,
                                label = tab.labelForMode(isHutangMode),
                                icon = AppIconPackResolver.navIcon(
                                    pack = appearance.iconPack,
                                    tab = tab.tabKey,
                                    selected = selected,
                                    isHutangMode = isHutangMode
                                ),
                                selected = selected,
                                testTag = "main_nav_${tab.name.lowercase()}",
                                onClick = { latestSelectTab(tab) }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        StyledBottomNavBar(
                            tabs = bottomNavTabs,
                            appearance = appearance,
                            baseContainerColor = barContainerColor
                        )
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (showBottomNav) bottomOverlayClearance + 12.dp else navBarBottomDp + 12.dp)
                )

                val topNavData = (workspaceState as? UiState.Success)?.data
                val activeCreditsCountForMenu = remember(topNavData?.credits) {
                    topNavData?.credits?.count { it.statusEnum() == CreditStatus.ACTIVE } ?: 0
                }
                val overdueCustomersCountForMenu = topNavData?.totalBadDebtBadgeCount ?: 0
                val isDarkModeSelected = appearance.themeMode == AppThemeMode.DARK ||
                    appearance.themeMode == AppThemeMode.GLASS_DARK ||
                    appearance.themeMode == AppThemeMode.AMOLED ||
                    appearance.themeMode == AppThemeMode.MIDNIGHT ||
                    appearance.themeMode == AppThemeMode.FOREST ||
                    appearance.themeMode == AppThemeMode.NEON_CYBER ||
                    appearance.themeMode == AppThemeMode.AURORA_GLASS
                BackHandler(enabled = showTopNavMenu) {
                    showTopNavMenu = false
                }
                TopNavigationMenuOverlay(
                    visible = showTopNavMenu,
                    storeName = topNavData?.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit",
                    roleLabel = topNavData?.currentRole?.labelId ?: "Super User",
                    appMode = activeAppMode,
                    activeTabId = currentTab.name,
                    activeCreditsCount = activeCreditsCountForMenu,
                    overdueCustomersCount = overdueCustomersCountForMenu,
                    isDarkMode = isDarkModeSelected,
                    hideBottomNavBar = appearance.hideBottomNavBar,
                    canOpenRegionDivision = topNavData?.currentRole == WorkspaceRole.SUPER_USER,
                    canOpenSuperAdmin = topNavData?.isMasterGoogleOwner == true &&
                        topNavData.currentRole == WorkspaceRole.SUPER_USER,
                    onDismiss = { showTopNavMenu = false },
                    onSelectTab = { tabId ->
                        AppTab.entries.firstOrNull { it.name == tabId }?.let(::selectTab)
                    },
                    onOpenOverdueCustomers = {
                        badDebtPreselectedCustomer = null
                        showBadDebtRegistryModal = true
                    },
                    onOpenCalculator = {
                        if (topNavData?.permissions?.canUseCalculator == true) {
                            showCalculatorSheet = true
                        } else {
                            viewModel.postMessage("Kalkulator tidak tersedia untuk peran ini")
                        }
                    },
                    onOpenDailyRemittance = {
                        showDailyRemittanceDialog = true
                    },
                    onOpenRegionDivision = {
                        regionDivisionInitialTab = RegionDivisionTab.OVERVIEW
                        isRegionDivisionModeActive = true
                    },
                    onOpenSoundSettings = {
                        showSoundSettingsModal = true
                    },
                    onPickGalleryBackground = {
                        galleryBgPickerLauncher.launch("image/*")
                    },
                    onResetDefaultAppearance = {
                        resetAppearanceToDefault()
                    },
                    onOpenSuperAdmin = {
                        superAdminInitialTab = SuperAdminTab.OVERVIEW
                        viewModel.setSuperAdminMode(true)
                    },
                    onToggleDarkMode = { dark ->
                        coroutineScope.launch {
                            customizationStore.saveAppearance(
                                appearance.copy(
                                    themeMode = if (dark) AppThemeMode.GLASS_DARK else AppThemeMode.GLASS_LIGHT
                                )
                            )
                            playAppSound(SoundEvent.NAVIGATION)
                        }
                    },
                    onToggleHideBottomNavBar = { hide ->
                        coroutineScope.launch {
                            customizationStore.saveAppearance(
                                appearance.copy(hideBottomNavBar = hide)
                            )
                            playAppSound(SoundEvent.NAVIGATION)
                            viewModel.postMessage(
                                if (hide) "Navigasi bawah disembunyikan — gunakan Navigasi Atas"
                                else "Navigasi bawah ditampilkan kembali"
                            )
                        }
                    }
                )

                if (showSoundSettingsModal) {
                    SoundSettingsModalDialog(
                        soundPrefs = soundPrefs,
                        activeAppMode = activeAppMode,
                        onSaveSoundPrefs = { updated ->
                            coroutineScope.launch {
                                customizationStore.saveSoundPreferences(updated)
                            }
                        },
                        onResetSoundPrefs = {
                            coroutineScope.launch {
                                customizationStore.resetSoundPreferences()
                                viewModel.postMessage("Pengaturan suara dikembalikan ke default")
                            }
                        },
                        onDismiss = { showSoundSettingsModal = false }
                    )
                }

                if (showBadDebtRegistryModal && topNavData != null) {
                    BadDebtCustomersModal(
                        records = topNavData.sharedBadDebtCustomers,
                        unreportedAutoOverdue = topNavData.unreportedAutoOverdueMacet,
                        workspaceCustomers = topNavData.customers,
                        workspaceCredits = topNavData.credits,
                        activeAppMode = activeAppMode,
                        canDelete = topNavData.canDeleteSharedBadDebt,
                        isMutating = isMutating,
                        preselectedCustomerForReport = badDebtPreselectedCustomer,
                        onReportBadDebt = { name, ktp, phone, address, faceB64, ktpB64, product, amount, overdueDays, reason, sourceType, mode, onDone ->
                            viewModel.reportSharedBadDebtCustomer(
                                customerName = name,
                                ktpNumber = ktp,
                                phone = phone,
                                address = address,
                                facePhotoBase64 = faceB64,
                                ktpPhotoBase64 = ktpB64,
                                productOrLoanInfo = product,
                                outstandingAmount = amount,
                                overdueDays = overdueDays,
                                reason = reason,
                                sourceType = sourceType,
                                contractMode = mode
                            ) { ok, _ ->
                                onDone(ok)
                            }
                        },
                        onDeleteBadDebt = { recordId, custName ->
                            viewModel.deleteSharedBadDebtCustomer(recordId, custName)
                        },
                        onDismiss = {
                            showBadDebtRegistryModal = false
                            badDebtPreselectedCustomer = null
                        }
                    )
                }

                val receipt = selectedReceipt
                val successData = (workspaceState as? UiState.Success)?.data
                val currentProfile = successData?.profile
                val relatedCredit = receipt?.creditId?.takeIf { it.isNotBlank() }?.let { cid ->
                    successData?.credits?.find { it.id == cid }
                }
                val canCancelThisReceipt = receipt != null &&
                    receipt.entryTypeEnum() == EntryType.INSTALLMENT &&
                    relatedCredit != null &&
                    successData != null &&
                    successData.currentRole != WorkspaceRole.COLEKTOR &&
                    successData.permissions.canCancelPayment

                if (receipt != null) {
                    ReceiptBottomSheet(
                        entry = receipt,
                        profile = currentProfile,
                        printerManager = printerManager,
                        relatedCredit = relatedCredit,
                        receiptPrefs = receiptPrefs,
                        onSaveReceiptPrefs = { updated ->
                            coroutineScope.launch {
                                customizationStore.saveReceiptDisplay(updated)
                                viewModel.postMessage("Tampilan kwitansi digital diperbarui")
                            }
                        },
                        canCancelInstallment = canCancelThisReceipt,
                        onCancelInstallment = if (canCancelThisReceipt) {
                            {
                                runWithSensitiveTransactionPinGuard("Batalkan Pembayaran Cicilan") {
                                    viewModel.cancelInstallmentPayment(relatedCredit, receipt)
                                }
                            }
                        } else {
                            null
                        },
                        onDismiss = { viewModel.closeReceipt() },
                        onMessage = { msg -> viewModel.postMessage(msg) }
                    )
                }
                if (showCalculatorSheet && successData != null && successData.permissions.canUseCalculator) {
                    CreditCalculatorSheet(
                        products = successData.products,
                        storeName = currentProfile?.storeName.orEmpty(),
                        canCreateCredit = successData.permissions.canCreateCredit,
                        appMode = successData.appMode,
                        calculatorRates = calculatorRates,
                        onSaveCalculatorRates = { updated ->
                            coroutineScope.launch {
                                customizationStore.saveCalculatorDisplayOptions(
                                    selectedFrequency = updated.selectedFrequency,
                                    marginBasis = updated.marginBasis,
                                    roundToThousand = updated.roundToThousand
                                )
                            }
                        },
                        onDismiss = { showCalculatorSheet = false },
                        onCreateCreditFromQuote = { prefill ->
                            showCalculatorSheet = false
                            createCreditInitialType = if (successData.appMode == AppOperatingMode.HUTANG_PIUTANG) {
                                ContractType.HUTANG
                            } else {
                                ContractType.KREDIT
                            }
                            creditDraftPrefill = prefill
                            preselectedCustomerId = null
                            preselectedProductId = prefill.productId
                            openNewCreditOnCredits = true
                            currentTab = AppTab.CREDITS
                        },
                        onMessage = { msg -> viewModel.postMessage(msg) }
                    )
                }
                if (showSuperUserChatSheet &&
                    successData != null &&
                    successData.currentRole == WorkspaceRole.SUPER_USER
                ) {
                    SuperUserChatSheet(
                        data = successData,
                        currentGoogleEmail = googleEmail,
                        initialRecipientEmail = chatInitialRecipientEmail,
                        onSendMessage = { targetEmail, targetName, text, media, onSent ->
                            viewModel.sendSuperUserChat(
                                targetEmail = targetEmail,
                                targetName = targetName,
                                messageText = text,
                                mediaType = media?.mediaType ?: ChatMediaType.NONE,
                                mediaBase64 = media?.mediaBase64.orEmpty(),
                                videoThumbBase64 = media?.videoThumbBase64.orEmpty(),
                                mediaFileName = media?.fileName.orEmpty(),
                                mediaDurationMs = media?.durationMs ?: 0L,
                                onSent = onSent
                            )
                        },
                        onMarkMessagesRead = { ids ->
                            viewModel.markSuperUserChatsRead(ids)
                        },
                        onDeleteMessage = { msgId ->
                            viewModel.deleteSuperUserChat(msgId)
                        },
                        onMessage = { msg -> viewModel.postMessage(msg) },
                        onDismiss = {
                            showSuperUserChatSheet = false
                            chatInitialRecipientEmail = null
                        }
                    )
                }
                if (showSuperUserRenewalSheet &&
                    successData != null &&
                    !successData.isMasterGoogleOwner
                ) {
                    SuperUserRenewalSheet(
                        billingConfig = successData.superUserBillingConfig,
                        ownLicense = successData.ownSuperUserLicense,
                        ownRenewals = successData.ownSuperUserRenewals,
                        defaultDisplayName = successData.ownSuperUserLicense?.displayName?.ifBlank { null }
                            ?: currentProfile?.storeName?.ifBlank { null }
                            ?: googleEmail.substringBefore("@"),
                        isSubmitting = isMutating,
                        onSubmitRenewal = { name, days, amount, method, sender, notes, proofPhoto, onResult ->
                            viewModel.submitSuperUserRenewal(
                                displayName = name,
                                requestedDays = days,
                                amountPaid = amount,
                                paymentMethod = method,
                                senderAccountName = sender,
                                notes = notes,
                                proofPhotoBase64 = proofPhoto,
                                onResult = onResult
                            )
                        },
                        onDeleteRenewal = { req -> viewModel.deleteSuperUserRenewal(req) },
                        onMessage = { msg -> viewModel.postMessage(msg) },
                        onDismiss = { showSuperUserRenewalSheet = false }
                    )
                }
                if (showDailyRemittanceDialog && successData != null) {
                    DailyRemittanceDialog(
                        data = successData,
                        onSubmitRemittance = { amountSubmitted, paymentMethod, notes, proofPhoto, onDone ->
                            viewModel.submitDailyRemittance(
                                amountSubmitted = amountSubmitted,
                                paymentMethod = paymentMethod,
                                notes = notes,
                                proofPhotoBase64 = proofPhoto,
                                onSubmitted = onDone
                            )
                        },
                        onVerifyRemittance = { rem ->
                            viewModel.verifyDailyRemittance(rem)
                        },
                        onRejectRemittance = { rem, reason ->
                            viewModel.rejectDailyRemittance(rem, reason)
                        },
                        onDeleteRemittance = { rem ->
                            viewModel.deleteDailyRemittance(rem)
                        },
                        onDismiss = { showDailyRemittanceDialog = false }
                    )
                }
                if (showRegionAssignmentDialog &&
                    successData != null &&
                    successData.currentRole == WorkspaceRole.SUPER_USER
                ) {
                    RegionDataAssignmentDialog(
                        data = successData,
                        onAssignData = { targetRegionCode, customerIds, productIds, creditIds, includeLinked, onDone ->
                            viewModel.assignDataToRegion(
                                targetRegionCode = targetRegionCode,
                                customerIds = customerIds,
                                productIds = productIds,
                                creditIds = creditIds,
                                includeLinkedCustomerData = includeLinked,
                                onDone = onDone
                            )
                        },
                        onOpenManageRegions = {
                            showRegionAssignmentDialog = false
                            showManageRegionsDialog = true
                        },
                        onDismiss = { showRegionAssignmentDialog = false }
                    )
                }
                if (showManageRegionsDialog &&
                    successData != null &&
                    successData.currentRole == WorkspaceRole.SUPER_USER
                ) {
                    ManageRegionsDialog(
                        data = successData,
                        onSaveRegion = { editingRegion, name, shortLabel, description, colorIndex, onDone ->
                            viewModel.saveCustomRegion(
                                editingRegion = editingRegion,
                                name = name,
                                shortLabel = shortLabel,
                                description = description,
                                colorIndex = colorIndex,
                                onDone = onDone
                            )
                        },
                        onDeleteRegion = { region, reassignToCode, onDone ->
                            viewModel.deleteCustomRegion(
                                region = region,
                                reassignToRegionCode = reassignToCode,
                                onDone = onDone
                            )
                        },
                        onDismiss = { showManageRegionsDialog = false }
                    )
                }

                // App Update Prompt Dialog for non-master Super Users (mandatory auto-prompt or notification tap)
                if (successData != null && !successData.isMasterGoogleOwner && successData.currentRole == WorkspaceRole.SUPER_USER) {
                    val latestActiveForPrompt = successData.latestActiveAppUpdate
                    val autoMandatoryRelease = if (
                        latestActiveForPrompt != null &&
                        latestActiveForPrompt.mandatory &&
                        latestActiveForPrompt.isNewerThan(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME) &&
                        dismissedMandatoryUpdateId != latestActiveForPrompt.id
                    ) {
                        latestActiveForPrompt
                    } else {
                        null
                    }
                    val releaseToShowDialog = promptedAppUpdate ?: autoMandatoryRelease
                    if (releaseToShowDialog != null) {
                        AppUpdatePromptDialog(
                            release = releaseToShowDialog,
                            onDismiss = {
                                if (promptedAppUpdate?.id == releaseToShowDialog.id) {
                                    promptedAppUpdate = null
                                }
                                if (releaseToShowDialog.mandatory) {
                                    dismissedMandatoryUpdateId = releaseToShowDialog.id
                                }
                            },
                            onMessage = { msg -> viewModel.postMessage(msg) }
                        )
                    }
                }

                // Master Super User Sensitive Action PIN Confirmation Dialog
                val pendingAction = pendingPinProtectedAction
                if (pendingAction != null) {
                    MasterPinPromptDialog(
                        title = "Verifikasi PIN Keamanan",
                        subtitle = "Masukkan PIN Keamanan 6 digit untuk melanjutkan: ${pendingAction.first}",
                        allowCancel = true,
                        onVerifyPin = { pin, onResult ->
                            viewModel.verifyMasterPin(pin) { ok, err ->
                                if (ok) {
                                    val runBlock = pendingAction.second
                                    pendingPinProtectedAction = null
                                    runBlock()
                                }
                                onResult(ok, err)
                            }
                        },
                        onBiometricVerified = {
                            val runBlock = pendingAction.second
                            pendingPinProtectedAction = null
                            runBlock()
                        },
                        onDismiss = { pendingPinProtectedAction = null }
                    )
                }

                // Master Super User Auto-Lock Vault Screen
                if (isMasterVaultLocked && masterSecurityPrefs.pinEnabled && StaffAuthConstants.isMasterGoogleAccount(googleEmail)) {
                    MasterPinPromptDialog(
                        title = "Brankas Super User Terkunci",
                        subtitle = "Aplikasi dikunci otomatis demi keamanan. Masukkan PIN 6 digit Anda untuk membuka kembali.",
                        allowCancel = false,
                        onVerifyPin = { pin, onResult ->
                            viewModel.verifyMasterPin(pin) { ok, err ->
                                if (ok) {
                                    isMasterVaultLocked = false
                                    lastBackgroundAtMillis = 0L
                                }
                                onResult(ok, err)
                            }
                        },
                        onBiometricVerified = {
                            isMasterVaultLocked = false
                            lastBackgroundAtMillis = 0L
                        },
                        onDismiss = {}
                    )
                }
            }
            }
        }

        // Play-Compliant Server-Driven UI (SDUI) Remote Banner (driven safely via Firebase Remote Config JSON)
        val sduiBanner = remoteConfigState.sduiBanner
        val showSduiBanner = guardianSnapshot.settings.remoteConfigSduiEnabled &&
            (sduiBanner.enabled || remoteConfigState.hotfixMaintenanceMode) &&
            dismissedSduiBannerId != (if (remoteConfigState.hotfixMaintenanceMode) "maintenance" else sduiBanner.id)
        if (showSduiBanner && activeInAppAlert == null) {
            val isCritical = remoteConfigState.hotfixMaintenanceMode || sduiBanner.severity == "critical"
            val bannerTitle = if (remoteConfigState.hotfixMaintenanceMode) {
                "Pemeliharaan Sistem"
            } else {
                sduiBanner.title.ifBlank { "Informasi Sistem" }
            }
            val bannerMessage = if (remoteConfigState.hotfixMaintenanceMode) {
                remoteConfigState.hotfixMaintenanceMessage.ifBlank { "Sedang dilakukan penyesuaian layanan berkala." }
            } else {
                sduiBanner.message
            }
            Surface(
                color = if (isCritical) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    if (isCritical) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                ),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .fillMaxWidth()
                    .testTag("remote_sdui_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = "Pengumuman sistem",
                        tint = if (isCritical) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bannerTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isCritical) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        if (bannerMessage.isNotBlank()) {
                            Text(
                                text = bannerMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCritical) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    if (!remoteConfigState.hotfixMaintenanceMode && sduiBanner.dismissible) {
                        IconButton(
                            onClick = { dismissedSduiBannerId = sduiBanner.id },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Tutup informasi",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        InAppSuperUserAlertOverlay(
            alert = activeInAppAlert,
            isMasterOwner = StaffAuthConstants.isMasterGoogleAccount(googleEmail),
            queuedMoreCount = queuedMoreAlertCount,
            onOpen = { clicked ->
                isInAppAlertInteracting = false
                popCurrentInAppAlert()
                navigateFromNotification(clicked.destination, clicked.chatSenderEmail)
            },
            onQuickReplyChat = ::handleInAppQuickReplyChat,
            onQuickAction = ::handleInAppQuickAction,
            onInteractionChanged = { isInAppAlertInteracting = it },
            onDismiss = {
                isInAppAlertInteracting = false
                popCurrentInAppAlert()
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
    }
}


