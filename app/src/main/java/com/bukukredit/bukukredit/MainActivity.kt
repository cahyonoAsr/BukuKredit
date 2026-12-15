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
import com.bukukredit.bukukredit.data.cache.StartupSnapshotCache
import com.bukukredit.bukukredit.data.firebase.AuthManager
import com.bukukredit.bukukredit.data.firebase.BukuKreditRepository
import com.bukukredit.bukukredit.data.firebase.CustomerPortalRepository
import com.bukukredit.bukukredit.data.firebase.SyncConnectionState
import com.bukukredit.bukukredit.data.firebase.FirestoreProvider
import com.bukukredit.bukukredit.data.firebase.NetworkSyncMonitor
import com.bukukredit.bukukredit.data.firebase.WorkspaceAccessRepository
import com.bukukredit.bukukredit.data.firebase.configureAppCheck
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.CustomerPortalStatus
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.OnlineApplicationStatus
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
import com.bukukredit.bukukredit.data.preferences.ThemePackageLibraryState
import com.bukukredit.bukukredit.ui.screens.AiPasteWhatsAppTransactionDialog
import com.bukukredit.bukukredit.ui.screens.AiSmartHeatCalendarDialog
import com.bukukredit.bukukredit.data.model.AiFeatureAccessPolicy
import com.bukukredit.bukukredit.data.model.AiManagedFeature
import com.bukukredit.bukukredit.ui.screens.AiUxStudioDialog
import com.bukukredit.bukukredit.ui.screens.AiUxStudioTab
import com.bukukredit.bukukredit.data.model.OnlineStoreCodeUtils
import com.bukukredit.bukukredit.ui.screens.LocalActivePortalStoreCode
import com.bukukredit.bukukredit.ui.screens.LocalRegisteredIdentities
import com.bukukredit.bukukredit.ui.screens.LocalWorkspacePortalAccounts
import com.bukukredit.bukukredit.ui.screens.LocalAiFeatureAccess
import com.bukukredit.bukukredit.ui.screens.LocalNewAiFeaturesVisible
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
import com.bukukredit.bukukredit.service.InternalMemoryCacheEngine
import com.bukukredit.bukukredit.service.LocalAppSoundPlayer
import com.bukukredit.bukukredit.service.PrinterSettings
import com.bukukredit.bukukredit.service.ReminderNotificationHelper
import com.bukukredit.bukukredit.service.RemoteConfigSduiEngine
import com.bukukredit.bukukredit.service.SdCardBackupManager
import com.bukukredit.bukukredit.service.SdCardBackupPreferences
import com.bukukredit.bukukredit.service.SoundEvent
import com.bukukredit.bukukredit.service.SuperUserBackgroundNotificationEngine
import com.bukukredit.bukukredit.service.SuperUserNotificationStateStore
import com.bukukredit.bukukredit.ui.CustomerPortalViewModel
import com.bukukredit.bukukredit.ui.MainViewModel
import com.bukukredit.bukukredit.ui.UiState
import com.bukukredit.bukukredit.ui.components.WorkspaceLoadingSkeleton
import com.bukukredit.bukukredit.ui.screens.AiBusinessHubTab
import com.bukukredit.bukukredit.ui.screens.AiBusinessSuiteHubDialog
import com.bukukredit.bukukredit.ui.screens.AppUpdatePromptDialog
import com.bukukredit.bukukredit.ui.screens.AuthScreen
import com.bukukredit.bukukredit.ui.screens.CatalogScreen
import com.bukukredit.bukukredit.ui.screens.CreditAgreementHelper
import com.bukukredit.bukukredit.ui.screens.CreditCalculatorSheet
import com.bukukredit.bukukredit.ui.screens.CreditDraftPrefill
import com.bukukredit.bukukredit.ui.screens.CreditsScreen
import com.bukukredit.bukukredit.ui.screens.CustomerAccountRemovedNoticeScreen
import com.bukukredit.bukukredit.ui.screens.CustomerPortalAuthScreen
import com.bukukredit.bukukredit.ui.screens.CustomerPortalScreen
import com.bukukredit.bukukredit.ui.screens.CustomerPortalTab
import com.bukukredit.bukukredit.ui.screens.PortalCustomerPreviewOption
import com.bukukredit.bukukredit.ui.screens.RemovedCustomerPortalNotice
import com.bukukredit.bukukredit.ui.screens.DashboardScreen
import com.bukukredit.bukukredit.data.model.ChatMediaType
import com.bukukredit.bukukredit.ui.screens.DailyRemittanceDialog
import com.bukukredit.bukukredit.ui.screens.InAppAlertQuickAction
import com.bukukredit.bukukredit.ui.screens.InAppSuperUserAlertOverlay
import com.bukukredit.bukukredit.ui.screens.ManageRegionsDialog
import com.bukukredit.bukukredit.ui.screens.MasterPinPromptDialog
import com.bukukredit.bukukredit.ui.screens.ReceiptBottomSheet
import com.bukukredit.bukukredit.ui.screens.RegionDataAssignmentDialog
import com.bukukredit.bukukredit.ui.screens.RegionDivisionTab
import com.bukukredit.bukukredit.ui.screens.RegionDivisionWorkspaceHost
import com.bukukredit.bukukredit.ui.screens.ReportsScreen
import com.bukukredit.bukukredit.ui.screens.RoleLoginScreen
import com.bukukredit.bukukredit.ui.screens.SettingsScreen
import com.bukukredit.bukukredit.ui.screens.StoreOnlinePortalManagementDialog
import com.bukukredit.bukukredit.ui.screens.SuperAdminTab
import com.bukukredit.bukukredit.ui.screens.SuperAdminWorkspaceHost
import com.bukukredit.bukukredit.ui.screens.SuperUserChatSheet
import com.bukukredit.bukukredit.ui.screens.SuperUserRenewalSheet
import com.bukukredit.bukukredit.ui.screens.FloatingVoicePayOverlay
import com.bukukredit.bukukredit.ui.screens.VoicePayLaunchRequest
import com.bukukredit.bukukredit.ui.screens.WorkspaceErrorFallbackCard
import com.bukukredit.bukukredit.ui.theme.AnimatedAmbientBackdrop
import com.bukukredit.bukukredit.ui.theme.AnimatedNavIcon
import com.bukukredit.bukukredit.ui.theme.AppIconPackResolver
import com.bukukredit.bukukredit.ui.theme.AppNavTabKey
import com.bukukredit.bukukredit.ui.theme.BukuKreditTheme
import com.bukukredit.bukukredit.ui.theme.DisplayRefreshCoordinator
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.SmoothKeepAliveTabHost
import com.bukukredit.bukukredit.ui.theme.ScrollPerformanceGate
import com.bukukredit.bukukredit.ui.theme.StyledBottomNavBar
import com.bukukredit.bukukredit.ui.theme.StyledNavTabSpec
import com.bukukredit.bukukredit.ui.theme.TactileNavItem
import com.bukukredit.bukukredit.ui.theme.bottomBarOverlayClearanceFor
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import com.bukukredit.bukukredit.util.MasterSecurityPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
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

    private fun hideSystemNavigationBarAutomatically(force: Boolean = false) {
        if (isFinishing || isDestroyed) return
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
        val initialSyncAppearance = InternalMemoryCacheEngine.readSyncAppearance(applicationContext)
        val initialSyncSound = InternalMemoryCacheEngine.readSyncSoundPrefs(applicationContext)
        val initialSyncMode = InternalMemoryCacheEngine.readSyncAppMode(applicationContext)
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.navigationBarDividerColor = android.graphics.Color.TRANSPARENT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        hideSystemNavigationBarAutomatically(force = true)
        // Warm internal memory & turbo image cache immediately on IO thread while deferring
        // non-critical network monitors past the first Compose frame for instant cold-start response.
        val appCtx = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            InternalMemoryCacheEngine.prewarmColdStartAsync(appCtx)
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
            val gestureScrollLibrary by customizationStore.gestureScrollLibraryFlow.collectAsStateWithLifecycle()
            val themePackageLibraryRoot by customizationStore.themePackageLibraryFlow.collectAsStateWithLifecycle()
            LaunchedEffect(appearance, soundPrefs, activeModePref, receiptPrefs, calculatorRates) {
                InternalMemoryCacheEngine.saveUiMotionMirror(
                    context = applicationContext,
                    appearance = appearance,
                    soundPrefs = soundPrefs,
                    appMode = activeModePref,
                    receiptPrefs = receiptPrefs,
                    calculatorRates = calculatorRates
                )
            }
            val rootAuthFlow = remember { AuthManager.authStateFlow(Firebase.auth) }
            val authUser by rootAuthFlow
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
            val isMasterAccountLoggedIn = StaffAuthConstants.isMasterGoogleAccount(authUser?.email)
            var isSuperUserScreenAwake by remember { mutableStateOf(false) }

            // Keep screen awake automatically for all Super Users (including Super User Utama)
            // whenever the app is open, plus when manually enabled in appearance settings.
            val shouldKeepScreenOn = appearance.keepScreenOn || isMasterAccountLoggedIn || isSuperUserScreenAwake
            LaunchedEffect(shouldKeepScreenOn) {
                if (shouldKeepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val guardianSnapshot by AppIntelligenceGuardian.snapshot.collectAsStateWithLifecycle()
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
                (isCreditScreenActive && guardianSnapshot.settings.creditScreenAntiScreenshot)
            val privacyCurtainEnabled = guardianSnapshot.settings.autoPrivacyCurtainEnabled
            LaunchedEffect(shouldSecureScreen, privacyCurtainEnabled) {
                // Defer clearing FLAG_SECURE past the tab-exit slide animation so WindowManager
                // surface sync never drops frames when tapping/swiping away from Kredit.
                if (!shouldSecureScreen && hasAppliedScreenSecureOnce) {
                    delay(210L)
                }
                applyWindowScreenSecurity(shouldSecureScreen, privacyCurtainEnabled)
            }

            // Automatic real-time hardware max calibration & synergy whenever "Tema AI" or "Gestur AI" is active
            val perfAiSnap by com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine.snapshot.collectAsStateWithLifecycle()
            LaunchedEffect(
                themePackageLibraryRoot.activePackageId,
                gestureScrollLibrary.activePresetId,
                perfAiSnap.displayRefreshRateHz,
                perfAiSnap.totalRamMb,
                perfAiSnap.hardwareTier
            ) {
                val isTemaAiActive = themePackageLibraryRoot.activePackageId == com.bukukredit.bukukredit.data.preferences.ThemePackageManager.ID_TEMA_AI
                val isGesturAiActive = gestureScrollLibrary.activePresetId == com.bukukredit.bukukredit.data.preferences.GestureScrollPresetManager.ID_GESTUR_AI
                if (isTemaAiActive || isGesturAiActive) {
                    customizationStore.syncAiPerformanceSynergy()
                    if (isGesturAiActive && !isTemaAiActive &&
                        (!appearance.highFrameRateEnabled ||
                            appearance.smoothnessPreset != com.bukukredit.bukukredit.data.preferences.AnimationSmoothnessPreset.ULTRA_SILK)
                    ) {
                        customizationStore.saveAppearance(
                            appearance.copy(
                                highFrameRateEnabled = true,
                                smoothnessPreset = com.bukukredit.bukukredit.data.preferences.AnimationSmoothnessPreset.ULTRA_SILK
                            )
                        )
                    }
                }
            }

            // Stable refresh rate preference honoring both appearance.highFrameRateEnabled
            // and deep gestureScrollLibrary.activeConfig.refreshRateMode without SurfaceSyncGroup stalls
            val activeRefreshMode = gestureScrollLibrary.activeConfig.refreshRateMode
            LaunchedEffect(appearance.highFrameRateEnabled, activeRefreshMode) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val currentLp = window.attributes
                    if (appearance.highFrameRateEnabled &&
                        activeRefreshMode == com.bukukredit.bukukredit.data.preferences.ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO &&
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

                        val targetModeId = when {
                            !appearance.highFrameRateEnabled ||
                                activeRefreshMode == com.bukukredit.bukukredit.data.preferences.ScreenRefreshRateMode.LOCKED_60HZ -> {
                                sameResModes.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }?.modeId ?: 0
                            }
                            activeRefreshMode == com.bukukredit.bukukredit.data.preferences.ScreenRefreshRateMode.LOCKED_90HZ -> {
                                sameResModes.minByOrNull { kotlin.math.abs(it.refreshRate - 90f) }?.modeId ?: 0
                            }
                            activeRefreshMode == com.bukukredit.bukukredit.data.preferences.ScreenRefreshRateMode.LOCKED_120HZ -> {
                                sameResModes.minByOrNull { kotlin.math.abs(it.refreshRate - 120f) }?.modeId ?: 0
                            }
                            activeRefreshMode == com.bukukredit.bukukredit.data.preferences.ScreenRefreshRateMode.MAX_HARDWARE -> {
                                sameResModes.maxByOrNull { it.refreshRate }?.modeId ?: 0
                            }
                            else -> 0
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
            val sduiEnabled = guardianSnapshot.settings.remoteConfigSduiEnabled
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
                CompositionLocalProvider(
                    LocalScreenSecurityEnabled provides shouldSecureScreen,
                    com.bukukredit.bukukredit.data.preferences.LocalGestureScrollPreferences provides gestureScrollLibrary.activeConfig
                ) {
                    AppNavigation(
                        customizationStore = customizationStore,
                        appearance = effectiveAppearance,
                        soundPrefs = soundPrefs,
                        masterSecurityPrefs = masterSecurityPrefs,
                        receiptPrefs = receiptPrefs,
                        calculatorRates = calculatorRates,
                        pendingNotificationDestination = pendingNotificationDestination,
                        pendingNotificationChatSender = pendingNotificationChatSender,
                        pendingAutoStartUpdateDownload = pendingAutoStartUpdateDownload,
                        onSuperUserScreenAwakeChanged = { isSuperUserScreenAwake = it },
                        onCreditScreenVisibilityChanged = { isCreditScreenActive = it },
                        onConsumeNotificationDestination = {
                            pendingNotificationDestination = null
                            pendingNotificationChatSender = null
                            pendingAutoStartUpdateDownload = false
                        }
                    )
                }
            }
        }
    }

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
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onStart() {
        super.onStart()
        applyWindowScreenSecurity(lastAppliedScreenSecure)
        AdaptivePerformanceAiEngine.startFrameMonitor(this)
        val appCtx = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            AdaptivePerformanceAiEngine.sampleDeviceTelemetry(appCtx)
            SuperUserBackgroundNotificationEngine.onAppForegrounded(appCtx)
            com.bukukredit.bukukredit.service.FcmTokenSyncManager.syncCurrentToken(appCtx)
        }
    }

    override fun onResume() {
        super.onResume()
        AdaptivePerformanceAiEngine.startFrameMonitor(this)
        AppIntelligenceGuardian.attachForegroundWatchdog()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemNavigationBarAutomatically()
        }
    }

    override fun onPause() {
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
    pendingNotificationDestination: String? = null,
    pendingNotificationChatSender: String? = null,
    pendingAutoStartUpdateDownload: Boolean = false,
    onSuperUserScreenAwakeChanged: (Boolean) -> Unit = {},
    onCreditScreenVisibilityChanged: (Boolean) -> Unit = {},
    onConsumeNotificationDestination: () -> Unit = {}
) {
    val context = LocalContext.current
    val auth = Firebase.auth
    val authFlow = remember(auth) { AuthManager.authStateFlow(auth) }
    val currentUser by authFlow
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var removedCustomerNotice by remember { mutableStateOf<RemovedCustomerPortalNotice?>(null) }

    val activeRemovedNotice = removedCustomerNotice
    val user = currentUser
    when {
        activeRemovedNotice != null -> {
            LaunchedEffect(Unit) {
                onSuperUserScreenAwakeChanged(false)
                onCreditScreenVisibilityChanged(false)
            }
            CustomerAccountRemovedNoticeScreen(
                notice = activeRemovedNotice,
                onExitApp = {
                    var ctx = context
                    while (ctx is ContextWrapper && ctx !is Activity) {
                        ctx = ctx.baseContext
                    }
                    (ctx as? Activity)?.finishAffinity()
                },
                onBackToLogin = {
                    removedCustomerNotice = null
                }
            )
        }

        user == null -> {
            LaunchedEffect(Unit) {
                onSuperUserScreenAwakeChanged(false)
                onCreditScreenVisibilityChanged(false)
            }
            AuthScreen(
                onBeforeGoogleSignIn = { customizationStore.clearStaffSession() },
                onAuthSuccess = {}
            )
        }

        else -> {
            key(user.uid) {
                BukuKreditWorkspace(
                    currentUserId = user.uid,
                    googleEmail = user.email.orEmpty(),
                    customizationStore = customizationStore,
                    appearance = appearance,
                    soundPrefs = soundPrefs,
                    masterSecurityPrefs = masterSecurityPrefs,
                    receiptPrefs = receiptPrefs,
                    calculatorRates = calculatorRates,
                    pendingNotificationDestination = pendingNotificationDestination,
                    pendingNotificationChatSender = pendingNotificationChatSender,
                    pendingAutoStartUpdateDownload = pendingAutoStartUpdateDownload,
                    onSuperUserScreenAwakeChanged = onSuperUserScreenAwakeChanged,
                    onCreditScreenVisibilityChanged = onCreditScreenVisibilityChanged,
                    onConsumeNotificationDestination = onConsumeNotificationDestination,
                    onCustomerRemovedFromStoreData = { notice ->
                        removedCustomerNotice = notice
                    }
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
    customizationStore: AppCustomizationStore,
    appearance: AppAppearancePreferences,
    soundPrefs: AppSoundPreferences,
    masterSecurityPrefs: MasterSecurityPreferences,
    receiptPrefs: ReceiptDisplayPreferences,
    calculatorRates: CalculatorRatePreferences,
    pendingNotificationDestination: String? = null,
    pendingNotificationChatSender: String? = null,
    pendingAutoStartUpdateDownload: Boolean = false,
    onSuperUserScreenAwakeChanged: (Boolean) -> Unit = {},
    onCreditScreenVisibilityChanged: (Boolean) -> Unit = {},
    onConsumeNotificationDestination: () -> Unit = {},
    onCustomerRemovedFromStoreData: (RemovedCustomerPortalNotice) -> Unit = {}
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
                MainViewModel(
                    repository = BukuKreditRepository(
                        db = db,
                        isOnlineProvider = { netMonitor.checkCurrentlyOnline() }
                    ),
                    accessRepository = WorkspaceAccessRepository(db),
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
    val themePackageLibrary by customizationStore.themePackageLibraryFlow.collectAsStateWithLifecycle(
        initialValue = ThemePackageLibraryState()
    )
    val gestureScrollLibrary by customizationStore.gestureScrollLibraryFlow.collectAsStateWithLifecycle()
    val cachedBootSnapshot = remember(currentUserId) {
        StartupSnapshotCache.readDashboardSnapshot(context, currentUserId)
    }
    LaunchedEffect(workspaceState, currentUserId) {
        val loaded = (workspaceState as? UiState.Success)?.data ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            StartupSnapshotCache.saveDashboardSnapshot(context, currentUserId, loaded)
            InternalMemoryCacheEngine.autoSyncWorkspaceIfEnabled(
                context = context,
                userId = currentUserId,
                data = loaded,
                appearance = appearance,
                soundPrefs = soundPrefs,
                receiptPrefs = receiptPrefs,
                calculatorRates = calculatorRates
            )
        }
    }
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
    var voicePayRequest by remember { mutableStateOf<VoicePayLaunchRequest?>(null) }
    var preselectedCustomerId by remember { mutableStateOf<String?>(null) }
    var preselectedProductId by remember { mutableStateOf<String?>(null) }
    var creditDraftPrefill by remember { mutableStateOf<CreditDraftPrefill?>(null) }
    var showCalculatorSheet by remember { mutableStateOf(false) }
    var showSuperUserChatSheet by remember { mutableStateOf(false) }
    var chatInitialRecipientEmail by remember { mutableStateOf<String?>(null) }
    var superAdminInitialTab by remember { mutableStateOf(SuperAdminTab.OVERVIEW) }
    var showSuperUserRenewalSheet by remember { mutableStateOf(false) }
    var showDailyRemittanceDialog by remember { mutableStateOf(false) }
    var showAiBusinessHubDialog by remember { mutableStateOf(false) }
    var aiBusinessHubInitialTab by remember { mutableStateOf(AiBusinessHubTab.ASSISTANT) }
    var showAiUxStudioDialog by remember { mutableStateOf(false) }
    var aiUxStudioInitialTab by remember { mutableStateOf(AiUxStudioTab.THEME_COMFORT) }
    var showHeatCalendarDialog by remember { mutableStateOf(false) }
    var showPasteWaDialog by remember { mutableStateOf(false) }
    var showRegionAssignmentDialog by remember { mutableStateOf(false) }
    var showManageRegionsDialog by remember { mutableStateOf(false) }
    var isRegionDivisionModeActive by remember { mutableStateOf(false) }
    var regionDivisionInitialTab by remember { mutableStateOf(RegionDivisionTab.OVERVIEW) }
    val customerPortalRepository = remember(context) { CustomerPortalRepository(context.applicationContext) }
    val bukuKreditRepositoryForPortal = remember(context) {
        BukuKreditRepository(db = FirestoreProvider.getDatabase(context.applicationContext))
    }
    var forceSuperUserLoginMode by remember(currentUserId) { mutableStateOf(false) }
    var isCustomerPortalModeActive by remember(currentUserId) { mutableStateOf(false) }
    var inspectedPortalCustomer by remember(currentUserId) { mutableStateOf<com.bukukredit.bukukredit.data.model.Customer?>(null) }
    var showStoreOnlinePortalDialog by remember { mutableStateOf(false) }
    var pendingOnlineAppsCount by remember { mutableIntStateOf(0) }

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
        voicePayRequest != null ||
        showDailyRemittanceDialog ||
        showAiBusinessHubDialog ||
        showHeatCalendarDialog ||
        showPasteWaDialog ||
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

    // Floating in-app heads-up alert when a chat / renewal / registration arrives while app is open
    var activeInAppAlert by remember { mutableStateOf<InAppSuperUserAlert?>(null) }
    var isInAppAlertInteracting by remember { mutableStateOf(false) }
    var promptedAppUpdate by remember { mutableStateOf<com.bukukredit.bukukredit.data.model.AppUpdateRelease?>(null) }
    var dismissedMandatoryUpdateId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        SuperUserBackgroundNotificationEngine.inAppAlerts.collect { alert ->
            activeInAppAlert = alert
        }
    }
    LaunchedEffect(activeInAppAlert?.id, isInAppAlertInteracting) {
        if (activeInAppAlert != null && !isInAppAlertInteracting) {
            kotlinx.coroutines.delay(7500L)
            if (!isInAppAlertInteracting) {
                activeInAppAlert = null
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
        activeInAppAlert = null
    }

    fun handleInAppQuickAction(alert: InAppSuperUserAlert, actionId: String) {
        isInAppAlertInteracting = false
        activeInAppAlert = null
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

    // Keep screen awake automatically for all Super Users (including Super User Utama)
    val shouldKeepAwakeForSuperUser = remember(workspaceState, googleEmail, currentUserId) {
        if (StaffAuthConstants.isMasterGoogleAccount(googleEmail)) {
            true
        } else {
            val data = (workspaceState as? UiState.Success)?.data
            val loggedInSession = data != null &&
                data.staffSession.isLoggedIn &&
                data.staffSession.firebaseUid == currentUserId
            when {
                data == null -> SuperUserNotificationStateStore.isActiveRoleSuperUser(context)
                data.isMasterGoogleOwner -> true
                loggedInSession -> data.currentRole == WorkspaceRole.SUPER_USER
                else -> data.ownSuperUserLicense != null ||
                    SuperUserNotificationStateStore.isActiveRoleSuperUser(context)
            }
        }
    }
    LaunchedEffect(shouldKeepAwakeForSuperUser) {
        onSuperUserScreenAwakeChanged(shouldKeepAwakeForSuperUser)
    }
    DisposableEffect(Unit) {
        onDispose { onSuperUserScreenAwakeChanged(false) }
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
        val linkedCustSig = successData?.customers
            ?.firstOrNull { it.id == createdContract.customerId }
            ?.signatureBase64
            .orEmpty()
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
                val pdfBytes = CreditAgreementPdfGenerator.generatePdfBytes(effectiveContract, profile, resolvedText)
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

    // Gate on Customer Online Portal (for unregistered Google accounts) or Role Login Screen (Super User / User / Kolektor).
    val successState = workspaceState as? UiState.Success
    val hasValidRoleSession = successState != null &&
        successState.data.staffSession.isLoggedIn &&
        successState.data.staffSession.firebaseUid == currentUserId
    if (successState != null && !hasValidRoleSession) {
        val isRegisteredWorkspaceAccount = successState.data.isMasterGoogleOwner ||
            successState.data.ownSuperUserLicense != null ||
            successState.data.registeredLoginRole != WorkspaceRole.SUPER_USER ||
            successState.data.ownLatestSuperUserRequest?.statusEnum() == SuperUserRequestStatus.PENDING

        if ((!isRegisteredWorkspaceAccount && !forceSuperUserLoginMode) || isCustomerPortalModeActive) {
            if (isCustomerPortalModeActive) {
                BackHandler { isCustomerPortalModeActive = false }
            }
            CustomerOnlinePortalHost(
                currentUserId = currentUserId,
                googleEmail = googleEmail,
                appearance = appearance,
                calculatorRates = calculatorRates,
                customerPortalRepository = customerPortalRepository,
                onSwitchToSuperUserLogin = {
                    isCustomerPortalModeActive = false
                    forceSuperUserLoginMode = true
                },
                onSignOutGoogle = {
                    isCustomerPortalModeActive = false
                    viewModel.logoutStaffSession()
                    AuthManager.signOut(credentialManager, coroutineScope)
                },
                onAccountRemovedFromCustomerData = { notice ->
                    isCustomerPortalModeActive = false
                    viewModel.logoutStaffSession()
                    onCustomerRemovedFromStoreData(notice)
                    AuthManager.signOut(credentialManager, coroutineScope)
                }
            )
            return
        }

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
                onSubmitSuperUserRequest = { email, name, password, days, wa, onResult ->
                    viewModel.submitSuperUserRegistration(
                        emailInput = email,
                        displayName = name,
                        passwordPlain = password,
                        requestedDays = days,
                        whatsappNumber = wa,
                        onResult = onResult
                    )
                },
                onOpenRenewalSheet = { showSuperUserRenewalSheet = true },
                onOpenCustomerOnlinePortal = {
                    if (!isRegisteredWorkspaceAccount) {
                        forceSuperUserLoginMode = false
                    } else {
                        isCustomerPortalModeActive = true
                    }
                },
                onSwitchGoogleAccount = {
                    viewModel.logoutStaffSession()
                    AuthManager.signOut(credentialManager, coroutineScope)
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
                onOpen = {
                    isInAppAlertInteracting = false
                    activeInAppAlert = null
                    viewModel.postMessage("Silakan masuk sebagai Super User untuk membuka: ${it.title}")
                },
                onQuickReplyChat = { alert, reply ->
                    isInAppAlertInteracting = false
                    activeInAppAlert = null
                    viewModel.postMessage("Masuk sebagai Super User terlebih dahulu untuk membalas: $reply")
                },
                onQuickAction = { alert, actionId ->
                    if (actionId == InAppAlertQuickAction.DOWNLOAD_UPDATE) {
                        handleInAppQuickAction(alert, actionId)
                    } else {
                        isInAppAlertInteracting = false
                        activeInAppAlert = null
                        viewModel.postMessage("Masuk sebagai Super User terlebih dahulu untuk memproses notifikasi ini.")
                    }
                },
                onInteractionChanged = { isInAppAlertInteracting = it },
                onDismiss = {
                    isInAppAlertInteracting = false
                    activeInAppAlert = null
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
            onOpenNotificationAlert = { clicked ->
                isInAppAlertInteracting = false
                activeInAppAlert = null
                navigateFromNotification(clicked.destination, clicked.chatSenderEmail)
            },
            onQuickReplyChat = ::handleInAppQuickReplyChat,
            onQuickAction = ::handleInAppQuickAction,
            onAlertInteractionChanged = { isInAppAlertInteracting = it },
            onDismissAlert = {
                isInAppAlertInteracting = false
                activeInAppAlert = null
            },
            receiptPrefs = receiptPrefs,
            onSaveAppearance = { updated ->
                coroutineScope.launch {
                    customizationStore.saveAppearance(updated)
                    playAppSound(SoundEvent.RECORD_SAVED)
                }
            },
            onSaveReceiptPrefs = { updated ->
                coroutineScope.launch {
                    customizationStore.saveReceiptDisplay(updated)
                    playAppSound(SoundEvent.RECORD_SAVED)
                }
            }
        )
        return
    }

    var workspacePortalAccounts by remember(currentUserId) {
        mutableStateOf<List<com.bukukredit.bukukredit.data.model.CustomerPortalAccount>>(emptyList())
    }
    var portalActiveTab by remember(currentUserId) {
        mutableStateOf(CustomerPortalTab.HOME)
    }
    LaunchedEffect(
        currentUserId,
        successState?.data?.activeWorkspaceId,
        hasValidRoleSession,
        successState?.data?.currentRole
    ) {
        val wsData = successState?.data
        val wsId = wsData?.activeWorkspaceId.orEmpty()
        val canReadPortalAccounts = hasValidRoleSession &&
            Firebase.auth.currentUser?.uid == currentUserId &&
            wsId.isNotBlank() &&
            (wsData?.currentRole == WorkspaceRole.SUPER_USER || wsData?.currentRole == WorkspaceRole.USER)
        if (!canReadPortalAccounts) {
            workspacePortalAccounts = emptyList()
            return@LaunchedEffect
        }
        customerPortalRepository.observeWorkspacePortalAccounts(wsId).collectLatest { accounts ->
            workspacePortalAccounts = accounts
        }
    }

    // Dedicated Mode Pengajuan Kredit & Hutang Online (Tampilan Pelanggan) launched from Akun tab OR by clicking a customer name in Data Pelanggan (Tahap 1 & 2)
    if (successState != null && hasValidRoleSession && (isCustomerPortalModeActive || inspectedPortalCustomer != null)) {
        val targetPreviewCustomer = inspectedPortalCustomer
        val previewCustomerOptions = remember(
            successState.data.allWorkspaceCustomersForSuperUser,
            successState.data.customers,
            successState.data.personalProfile?.displayName,
            workspacePortalAccounts,
            googleEmail,
            currentUserId,
            targetPreviewCustomer == null
        ) {
            val rawCustomers = successState.data.allWorkspaceCustomersForSuperUser.ifEmpty {
                successState.data.customers
            }
            val activePortalAccounts = workspacePortalAccounts.filter {
                it.portalStatusEnum() != CustomerPortalStatus.REMOVED
            }
            val dedupMap = linkedMapOf<String, Customer>()
            rawCustomers.forEach { customer ->
                val emailNorm = customer.googleEmail.trim().lowercase()
                val ktpNorm = FormatUtils.normalizeKtp(customer.ktpNumber)
                val dedupKey = when {
                    emailNorm.isNotBlank() -> "email:$emailNorm"
                    ktpNorm.length >= 8 -> "ktp:$ktpNorm"
                    else -> "id:${customer.id}"
                }
                val existing = dedupMap[dedupKey]
                if (existing == null) {
                    dedupMap[dedupKey] = customer
                } else {
                    val existingScore = (if (existing.googleEmail.isNotBlank()) 4 else 0) +
                        (if (existing.googleUid.isNotBlank()) 2 else 0) +
                        (if (existing.creditLimitRupiah > 0L) 1 else 0)
                    val candidateScore = (if (customer.googleEmail.isNotBlank()) 4 else 0) +
                        (if (customer.googleUid.isNotBlank()) 2 else 0) +
                        (if (customer.creditLimitRupiah > 0L) 1 else 0)
                    if (candidateScore > existingScore ||
                        (candidateScore == existingScore && customer.creditLimitRupiah > existing.creditLimitRupiah)
                    ) {
                        dedupMap[dedupKey] = customer
                    }
                }
            }
            activePortalAccounts.forEach { acc ->
                val accEmailNorm = acc.email.trim().lowercase()
                val accKtpNorm = FormatUtils.normalizeKtp(acc.ktpNumber)
                val alreadyPresent = dedupMap.values.any { c ->
                    (acc.linkedCustomerId.isNotBlank() && c.id == acc.linkedCustomerId) ||
                        (acc.uid.isNotBlank() && (c.googleUid == acc.uid || c.id == "portal_kredit_${acc.uid}" || c.id == "portal_hutang_${acc.uid}")) ||
                        (accEmailNorm.isNotBlank() && c.googleEmail.trim().lowercase() == accEmailNorm) ||
                        (accKtpNorm.length >= 8 && FormatUtils.normalizeKtp(c.ktpNumber) == accKtpNorm)
                }
                if (!alreadyPresent) {
                    val syntheticCustomer = Customer(
                        id = acc.linkedCustomerId.ifBlank { "portal_kredit_${acc.uid}" },
                        userId = acc.workspaceId,
                        ownerAccountId = acc.workspaceId,
                        regionCode = acc.regionCode,
                        name = acc.name,
                        ktpNumber = acc.ktpNumber,
                        phone = acc.phone,
                        address = acc.address,
                        notes = acc.notes,
                        facePhotoBase64 = acc.facePhotoBase64,
                        ktpPhotoBase64 = acc.ktpPhotoBase64,
                        signatureBase64 = acc.signatureBase64,
                        googleEmail = acc.email,
                        googleUid = acc.uid,
                        creditLimitRupiah = acc.creditLimitRupiah,
                        onlinePortalEnabled = true
                    )
                    val dedupKey = when {
                        accEmailNorm.isNotBlank() -> "email:$accEmailNorm"
                        accKtpNorm.length >= 8 -> "ktp:$accKtpNorm"
                        else -> "id:${syntheticCustomer.id}"
                    }
                    dedupMap[dedupKey] = syntheticCustomer
                }
            }

            val selfEmailNorm = googleEmail.trim().lowercase()
            val hasSelfPortalAccount = activePortalAccounts.any {
                it.uid == currentUserId || (selfEmailNorm.isNotBlank() && it.email.trim().lowercase() == selfEmailNorm)
            } || targetPreviewCustomer == null

            var hasSelfEntry = false
            val options = mutableListOf<PortalCustomerPreviewOption>()
            dedupMap.values.forEach { customer ->
                val cEmailNorm = customer.googleEmail.trim().lowercase()
                val cKtpNorm = FormatUtils.normalizeKtp(customer.ktpNumber)
                val matchedPortal = activePortalAccounts.firstOrNull { acc ->
                    (acc.linkedCustomerId.isNotBlank() && acc.linkedCustomerId == customer.id) ||
                        (acc.uid.isNotBlank() && (acc.uid == customer.googleUid || customer.id == "portal_kredit_${acc.uid}" || customer.id == "portal_hutang_${acc.uid}")) ||
                        (cEmailNorm.isNotBlank() && acc.email.trim().lowercase() == cEmailNorm) ||
                        (cKtpNorm.length >= 8 && FormatUtils.normalizeKtp(acc.ktpNumber) == cKtpNorm)
                }
                val effectiveEmail = customer.googleEmail.ifBlank { matchedPortal?.email.orEmpty() }.trim()
                val effectiveName = customer.name.ifBlank { matchedPortal?.name.orEmpty() }
                    .ifBlank { effectiveEmail.substringBefore("@").ifBlank { "Pelanggan" } }
                val isOnline = matchedPortal != null || (effectiveEmail.isNotBlank() && customer.onlinePortalEnabled)
                val isSelfMatch = selfEmailNorm.isNotBlank() && effectiveEmail.equals(selfEmailNorm, ignoreCase = true)
                if (isSelfMatch) hasSelfEntry = true
                val useSelfMode = isSelfMatch && hasSelfPortalAccount
                val subtitle = buildList {
                    if (isSelfMatch) add("Akun Anda")
                    add(if (isOnline) "Online" else "Data Toko")
                    if (customer.regionCode.isNotBlank()) add(customer.regionCode)
                }.joinToString(" • ")

                options += PortalCustomerPreviewOption(
                    key = if (useSelfMode) "SELF_ACCOUNT" else "customer_${customer.id}",
                    displayName = effectiveName,
                    email = effectiveEmail,
                    subtitle = subtitle,
                    isSelfAccount = useSelfMode,
                    isOnlineRegistered = isOnline,
                    customer = customer
                )
            }

            if (!hasSelfEntry && selfEmailNorm.isNotBlank() && hasSelfPortalAccount) {
                val operatorDisplayName = successState.data.personalProfile?.displayName
                    ?.takeIf { it.isNotBlank() }
                    ?: Firebase.auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
                    ?: googleEmail.substringBefore("@").replace('.', ' ')
                options += PortalCustomerPreviewOption(
                    key = "SELF_ACCOUNT",
                    displayName = operatorDisplayName,
                    email = googleEmail,
                    subtitle = "Akun Google Anda",
                    isSelfAccount = true,
                    isOnlineRegistered = true,
                    customer = null
                )
            }

            options.sortedWith(
                compareByDescending<PortalCustomerPreviewOption> { it.isSelfAccount }
                    .thenByDescending { it.isOnlineRegistered }
                    .thenBy { it.displayName.lowercase() }
            )
        }
        val selectedPreviewCustomerKey = remember(previewCustomerOptions, targetPreviewCustomer, googleEmail) {
            if (targetPreviewCustomer == null) {
                previewCustomerOptions.firstOrNull { it.isSelfAccount }?.key
                    ?: previewCustomerOptions.firstOrNull {
                        googleEmail.isNotBlank() && it.email.equals(googleEmail, ignoreCase = true)
                    }?.key
            } else {
                val targetEmail = targetPreviewCustomer.googleEmail.trim().lowercase()
                val targetKtp = FormatUtils.normalizeKtp(targetPreviewCustomer.ktpNumber)
                previewCustomerOptions.firstOrNull { it.customer?.id == targetPreviewCustomer.id }?.key
                    ?: previewCustomerOptions.firstOrNull {
                        targetEmail.isNotBlank() && it.email.equals(targetEmail, ignoreCase = true)
                    }?.key
                    ?: previewCustomerOptions.firstOrNull {
                        targetKtp.length >= 8 && FormatUtils.normalizeKtp(it.customer?.ktpNumber.orEmpty()) == targetKtp
                    }?.key
            }
        }
        val exitPortalToDataPelanggan: () -> Unit = {
            inspectedPortalCustomer = null
            isCustomerPortalModeActive = false
            portalActiveTab = CustomerPortalTab.HOME
            currentTab = AppTab.CATALOG
        }
        BackHandler { exitPortalToDataPelanggan() }
        CustomerOnlinePortalHost(
            currentUserId = currentUserId,
            googleEmail = googleEmail,
            appearance = appearance,
            calculatorRates = calculatorRates,
            customerPortalRepository = customerPortalRepository,
            previewWorkspaceId = if (targetPreviewCustomer != null) successState.data.activeWorkspaceId else "",
            previewCustomer = targetPreviewCustomer,
            initialTab = portalActiveTab,
            onActiveTabChanged = { portalActiveTab = it },
            previewCustomerOptions = previewCustomerOptions,
            selectedPreviewCustomerKey = selectedPreviewCustomerKey,
            onSelectPreviewCustomer = { option ->
                if (option.isSelfAccount || option.customer == null) {
                    inspectedPortalCustomer = null
                    isCustomerPortalModeActive = true
                } else {
                    inspectedPortalCustomer = option.customer
                }
            },
            onBackToCustomerList = exitPortalToDataPelanggan,
            onSwitchToSuperUserLogin = exitPortalToDataPelanggan,
            onSignOutGoogle = {
                inspectedPortalCustomer = null
                isCustomerPortalModeActive = false
                portalActiveTab = CustomerPortalTab.HOME
                viewModel.logoutStaffSession()
                AuthManager.signOut(credentialManager, coroutineScope)
            },
            onAccountRemovedFromCustomerData = { notice ->
                inspectedPortalCustomer = null
                isCustomerPortalModeActive = false
                portalActiveTab = CustomerPortalTab.HOME
                viewModel.logoutStaffSession()
                onCustomerRemovedFromStoreData(notice)
                AuthManager.signOut(credentialManager, coroutineScope)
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
    LaunchedEffect(currentUserId, activeWorkspaceData?.activeWorkspaceId, hasValidRoleSession, activeWorkspaceData?.currentRole) {
        val wsId = activeWorkspaceData?.activeWorkspaceId.orEmpty()
        val canManageOnlinePortal = hasValidRoleSession &&
            Firebase.auth.currentUser?.uid == currentUserId &&
            wsId.isNotBlank() &&
            (activeWorkspaceData?.currentRole == WorkspaceRole.SUPER_USER || activeWorkspaceData?.currentRole == WorkspaceRole.USER)
        if (!canManageOnlinePortal) {
            pendingOnlineAppsCount = 0
            return@LaunchedEffect
        }
        customerPortalRepository.observeWorkspaceOnlineApplications(wsId).collectLatest { apps ->
            pendingOnlineAppsCount = apps.count { it.statusEnum() == OnlineApplicationStatus.PENDING }
        }
    }
    val activePortalStoreCode = activeWorkspaceData?.activePortalStoreCode.orEmpty()
    val aiAccessPolicy = remember(
        activeWorkspaceData?.isMasterGoogleOwner,
        activeWorkspaceData?.currentRole,
        activeWorkspaceData?.ownSuperUserLicense?.allowedAiFeatures
    ) {
        if (activeWorkspaceData == null) {
            AiFeatureAccessPolicy.ALL_HIDDEN
        } else {
            AiFeatureAccessPolicy.fromWorkspace(
                isMasterOwner = activeWorkspaceData.isMasterGoogleOwner,
                role = activeWorkspaceData.currentRole,
                ownLicense = activeWorkspaceData.ownSuperUserLicense
            )
        }
    }
    LaunchedEffect(
        activeWorkspaceData?.isMasterGoogleOwner,
        activeWorkspaceData?.currentRole,
        activeWorkspaceData?.ownSuperUserLicense?.firebaseAppCheckDebugToken
    ) {
        val ws = activeWorkspaceData ?: return@LaunchedEffect
        if (ws.isMasterGoogleOwner || ws.currentRole != WorkspaceRole.SUPER_USER) return@LaunchedEffect
        val assignedToken = ws.ownSuperUserLicense?.firebaseAppCheckDebugToken?.trim().orEmpty()
        if (assignedToken.isBlank()) return@LaunchedEffect
        when (com.bukukredit.bukukredit.data.firebase.syncAssignedAppCheckTokenFromSuperAdmin(context, assignedToken)) {
            is com.bukukredit.bukukredit.data.firebase.SaveManualDebugTokenResult.AppliedImmediately -> {
                viewModel.postMessage("Token Firebase AI dari Super Admin aktif otomatis — fitur AI siap dipakai!")
            }
            is com.bukukredit.bukukredit.data.firebase.SaveManualDebugTokenResult.SavedRequiresRestart -> {
                viewModel.postMessage("Token Firebase AI dari Super Admin tersimpan — mulai ulang aplikasi 1x agar langsung aktif.")
            }
            else -> Unit
        }
    }
    CompositionLocalProvider(
        LocalAppSoundPlayer provides playAppSound,
        LocalAiFeatureAccess provides aiAccessPolicy,
        LocalNewAiFeaturesVisible provides aiAccessPolicy.hasAnyEnabled(),
        LocalActivePortalStoreCode provides activePortalStoreCode,
        LocalWorkspacePortalAccounts provides workspacePortalAccounts,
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
            val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val bottomOverlayClearance = if (useRail) navBarBottomDp else bottomBarOverlayClearanceFor(appearance) + navBarBottomDp
            val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val topCurvedClearance = topCurvedBoundaryClearanceFor(statusBarTopDp)

            CompositionLocalProvider(
                LocalBottomNavOverlayClearance provides bottomOverlayClearance,
                LocalTopCurvedBoundaryClearance provides topCurvedClearance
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
                                    cachedSnapshot = cachedBootSnapshot,
                                    onRetrySync = { viewModel.syncNow() }
                                )
                            }

                            is UiState.Error -> {
                                WorkspaceErrorFallbackCard(
                                    message = state.message,
                                    onRetrySync = { viewModel.syncNow() },
                                    onClearCacheAndRecover = {
                                        GlobalCrashRecoveryManager.manualClearVolatileCaches(context)
                                        StartupSnapshotCache.clearAll(context)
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
                                            onOpenAiBusinessHub = { tab ->
                                                aiBusinessHubInitialTab = tab
                                                showAiBusinessHubDialog = true
                                            },
                                            onOpenUxStudio = { tab ->
                                                aiUxStudioInitialTab = tab
                                                showAiUxStudioDialog = true
                                            },
                                            onOpenHeatCalendar = {
                                                showHeatCalendarDialog = true
                                            },
                                            onOpenPasteWaTransaction = {
                                                showPasteWaDialog = true
                                            },
                                            pendingOnlineApplicationsCount = pendingOnlineAppsCount,
                                            onOpenOnlinePortalManager = {
                                                showStoreOnlinePortalDialog = true
                                            },
                                            onMessage = { msg -> viewModel.postMessage(msg) }
                                        )

                                        AppTab.CREDITS -> CreditsScreen(
                                            data = data,
                                            showNewCreditInitial = openNewCreditOnCredits,
                                            initialCreateContractType = createCreditInitialType,
                                            initialPayCredit = initialPayCredit,
                                            voicePayRequest = voicePayRequest,
                                            onConsumeVoicePayRequest = { voicePayRequest = null },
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
                                            onOpenCustomerInPortal = { clickedCustomer ->
                                                inspectedPortalCustomer = clickedCustomer
                                            },
                                            onOpenAiBusinessHub = { tab ->
                                                aiBusinessHubInitialTab = tab
                                                showAiBusinessHubDialog = true
                                            },
                                            onOpenUxStudio = { tab ->
                                                aiUxStudioInitialTab = tab
                                                showAiUxStudioDialog = true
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
                                            onOpenAiBusinessHub = { tab ->
                                                aiBusinessHubInitialTab = tab
                                                showAiBusinessHubDialog = true
                                            },
                                            onMessage = { msg -> viewModel.postMessage(msg) }
                                        )

                                        AppTab.SETTINGS -> SettingsScreen(
                                            data = data,
                                            printerManager = printerManager,
                                            sdCardManager = sdCardManager,
                                            appearancePrefs = appearance,
                                            soundPrefs = soundPrefs,
                                            themePackageLibrary = themePackageLibrary,
                                            gestureScrollLibrary = gestureScrollLibrary,
                                            receiptPrefs = receiptPrefs,
                                            calculatorRates = calculatorRates,
                                            masterSecurityPrefs = masterSecurityPrefs,
                                            onSaveCalculatorRates = { updated, onDone ->
                                                runWithSensitiveTransactionPinGuard("Ubah Bunga Kalkulator (Harian/Mingguan/Bulanan)") {
                                                    coroutineScope.launch {
                                                        customizationStore.saveCalculatorRates(updated)
                                                        if (data.currentRole == WorkspaceRole.SUPER_USER && data.activeWorkspaceId.isNotBlank()) {
                                                            customerPortalRepository.syncStoreCalculatorRatesIfPublished(
                                                                workspaceId = data.activeWorkspaceId,
                                                                calculatorRates = updated
                                                            )
                                                        }
                                                        playAppSound(SoundEvent.RECORD_SAVED)
                                                        viewModel.postMessage("Bunga Kalkulator Harian, Mingguan & Bulanan berhasil disimpan & disinkronkan")
                                                        onDone()
                                                    }
                                                }
                                            },
                                            onRunLocalSelfHeal = { viewModel.runLocalSelfHealPass() },
                                            onConfigureTransactionPin = { enable, newPin, requireForSensitive, onResult ->
                                                viewModel.configureTransactionPin(
                                                    enable = enable,
                                                    newPin = newPin,
                                                    requireForSensitive = requireForSensitive,
                                                    onResult = onResult
                                                )
                                            },
                                            onToggleFullScreenAntiScreenshot = { enabled ->
                                                viewModel.setFullScreenAntiScreenshot(enabled)
                                            },
                                            onInstallThemePackage = { pkg ->
                                                coroutineScope.launch {
                                                    customizationStore.installAndApplyThemePackage(pkg)
                                                    if (pkg.sound.enabled) {
                                                        AppSoundEngine.play(SoundEvent.RECORD_SAVED, pkg.sound, data.appMode)
                                                    }
                                                    if (pkg.id == com.bukukredit.bukukredit.data.preferences.ThemePackageManager.ID_TEMA_AI) {
                                                        val hw = com.bukukredit.bukukredit.data.preferences.GestureScrollPresetManager.detectLiveHardwareTelemetry(context)
                                                        val synergyActive = gestureScrollLibrary.activePresetId == com.bukukredit.bukukredit.data.preferences.GestureScrollPresetManager.ID_GESTUR_AI
                                                        val synergyText = if (synergyActive) " • Sinergi Gestur AI Maksimal Aktif" else ""
                                                        viewModel.postMessage("Tema AI diaktifkan: kalibrasi otomatis performa hardware maksimal (${hw.hardwareSummary}$synergyText)")
                                                    } else {
                                                        viewModel.postMessage("Paket tema \"${pkg.name}\" berhasil dipasang")
                                                    }
                                                }
                                            },
                                            onUninstallThemePackage = { pkg ->
                                                if (pkg.isBuiltIn ||
                                                    com.bukukredit.bukukredit.data.preferences.ThemePackageManager.isPermanentBuiltIn(pkg.id)
                                                ) {
                                                    viewModel.postMessage("Paket tema bawaan \"${pkg.name}\" bersifat permanen dan tidak bisa dihapus")
                                                } else {
                                                    coroutineScope.launch {
                                                        customizationStore.uninstallThemePackage(pkg.id)
                                                        viewModel.postMessage("Paket tema \"${pkg.name}\" dihapus permanen")
                                                    }
                                                }
                                            },
                                            onDeleteAllNonBuiltInThemePackages = {
                                                coroutineScope.launch {
                                                    customizationStore.deleteAllNonBuiltInThemePackages()
                                                    viewModel.postMessage("Semua paket tema selain Tema AI, Terang & Gelap bawaan berhasil dihapus permanen")
                                                }
                                            },
                                            onImportAndInstallThemePackage = { pkg ->
                                                coroutineScope.launch {
                                                    customizationStore.importThemePackage(pkg, applyImmediately = true)
                                                    if (pkg.sound.enabled) {
                                                        AppSoundEngine.play(SoundEvent.RECORD_SAVED, pkg.sound, data.appMode)
                                                    }
                                                    viewModel.postMessage("Paket tema \"${pkg.name}\" berhasil diimpor & dipasang")
                                                }
                                            },
                                            onRestoreBuiltInThemePackages = {
                                                coroutineScope.launch {
                                                    customizationStore.restoreBuiltInThemePackages()
                                                    viewModel.postMessage("Paket tema bawaan (Tema AI, Terang & Gelap) berhasil dipulihkan")
                                                }
                                            },
                                            onApplyGesturePreset = { preset ->
                                                coroutineScope.launch {
                                                    customizationStore.applyGestureScrollPreset(preset)
                                                    if (preset.id == com.bukukredit.bukukredit.data.preferences.GestureScrollPresetManager.ID_GESTUR_AI) {
                                                        val isTemaAiActive = themePackageLibrary.activePackageId == com.bukukredit.bukukredit.data.preferences.ThemePackageManager.ID_TEMA_AI
                                                        if (!isTemaAiActive) {
                                                            customizationStore.saveAppearance(
                                                                appearance.copy(
                                                                    highFrameRateEnabled = true,
                                                                    smoothnessPreset = com.bukukredit.bukukredit.data.preferences.AnimationSmoothnessPreset.ULTRA_SILK
                                                                )
                                                            )
                                                        }
                                                        val hw = com.bukukredit.bukukredit.data.preferences.GestureScrollPresetManager.detectLiveHardwareTelemetry(context)
                                                        val synergyText = if (isTemaAiActive) " • Sinergi Tema AI Maksimal Aktif" else ""
                                                        playAppSound(SoundEvent.RECORD_SAVED)
                                                        viewModel.postMessage("Gestur AI diaktifkan: pengaturan dikalibrasi otomatis ke performa maksimal hardware (${hw.hardwareSummary}$synergyText)")
                                                    } else {
                                                        playAppSound(SoundEvent.RECORD_SAVED)
                                                        viewModel.postMessage("Preset gestur & scroll \"${preset.name}\" diaktifkan")
                                                    }
                                                }
                                            },
                                            onUpdateGestureConfig = { updatedConfig ->
                                                coroutineScope.launch {
                                                    customizationStore.saveCustomGestureScrollConfig(updatedConfig)
                                                }
                                            },
                                            onSaveNamedGesturePreset = { name, subtitle, _, cfg ->
                                                coroutineScope.launch {
                                                    val created = customizationStore.saveNamedCustomGestureScrollPreset(
                                                        name = name,
                                                        description = subtitle,
                                                        config = cfg
                                                    )
                                                    playAppSound(SoundEvent.RECORD_SAVED)
                                                    viewModel.postMessage("Preset baru \"${created.name}\" berhasil disimpan & diaktifkan")
                                                }
                                            },
                                            onImportAndApplyGesturePreset = { imported ->
                                                coroutineScope.launch {
                                                    customizationStore.applyGestureScrollPreset(imported)
                                                    playAppSound(SoundEvent.RECORD_SAVED)
                                                    viewModel.postMessage("Preset \"${imported.name}\" berhasil diimpor & diaktifkan")
                                                }
                                            },
                                            onDeleteGesturePreset = { preset ->
                                                if (preset.isBuiltIn ||
                                                    com.bukukredit.bukukredit.data.preferences.GestureScrollPresetManager.isPermanentBuiltIn(preset.id)
                                                ) {
                                                    viewModel.postMessage("Preset \"${preset.name}\" bersifat permanen dan tidak bisa dihapus")
                                                } else {
                                                    coroutineScope.launch {
                                                        customizationStore.deleteGestureScrollPreset(preset.id)
                                                        viewModel.postMessage("Preset \"${preset.name}\" berhasil dihapus")
                                                    }
                                                }
                                            },
                                            onDeleteAllNonBuiltInGesturePresets = {
                                                coroutineScope.launch {
                                                    customizationStore.deleteAllNonBuiltInGestureScrollPresets()
                                                    viewModel.postMessage("Semua preset selain \"Gestur AI\" & \"Gestur Standart\" berhasil dihapus")
                                                }
                                            },
                                            onRestoreCuratedGesturePresets = {
                                                coroutineScope.launch {
                                                    customizationStore.restoreAllCuratedGestureScrollPresets()
                                                    playAppSound(SoundEvent.RECORD_SAVED)
                                                    viewModel.postMessage("Seluruh preset gestur & scroll berhasil dipulihkan")
                                                }
                                            },
                                            onSaveAppearance = { updated ->
                                                coroutineScope.launch {
                                                    customizationStore.saveAppearance(updated)
                                                    playAppSound(SoundEvent.RECORD_SAVED)
                                                    viewModel.postMessage("Tampilan warna, blur & animasi diperbarui")
                                                }
                                            },
                                            onResetAppearance = {
                                                coroutineScope.launch {
                                                    customizationStore.resetAppearance()
                                                    playAppSound(SoundEvent.RECORD_SAVED)
                                                    viewModel.postMessage("Tampilan aplikasi dikembalikan ke standar")
                                                }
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
                                            onSwitchAppMode = { mode ->
                                                viewModel.setAppOperatingMode(mode)
                                            },
                                            onOpenSuperAdminMode = {
                                                superAdminInitialTab = SuperAdminTab.OVERVIEW
                                                viewModel.setSuperAdminMode(true)
                                            },
                                            onOpenUxStudio = { tab ->
                                                aiUxStudioInitialTab = tab
                                                showAiUxStudioDialog = true
                                            },
                                            onOpenRegionDivisionMode = { tab ->
                                                regionDivisionInitialTab = tab
                                                isRegionDivisionModeActive = true
                                            },
                                            pendingOnlineApplicationsCount = pendingOnlineAppsCount,
                                            onOpenOnlinePortalManager = {
                                                showStoreOnlinePortalDialog = true
                                            },
                                            onOpenCustomerPortalMode = {
                                                isCustomerPortalModeActive = true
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
                                                viewModel.deleteDirectStaffAccount(accId)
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

                                // Asisten Suara AI Bayar (100% Offline) mengambang di seluruh tab
                                // (Beranda, Kredit, Data, Laporan, Akun), sejajar tepat di atas tombol `+`
                                FloatingVoicePayOverlay(
                                    data = data,
                                    bottomOverlayClearance = bottomOverlayClearance,
                                    onExecuteVoicePay = { req ->
                                        selectTab(AppTab.CREDITS)
                                        voicePayRequest = req
                                        if (req.targetCredit != null) {
                                            playAppSound(SoundEvent.NOTIFICATION)
                                        }
                                    },
                                    onMessage = { msg -> viewModel.postMessage(msg) }
                                )
                            }
                        }
                    }
                }

                if (!useRail) {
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
                        .padding(bottom = if (!useRail) bottomOverlayClearance + 8.dp else 16.dp)
                )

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
                        onCancelInstallment = if (canCancelThisReceipt && relatedCredit != null) {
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
                                if (successData.currentRole == WorkspaceRole.SUPER_USER && successData.activeWorkspaceId.isNotBlank()) {
                                    customerPortalRepository.syncStoreCalculatorRatesIfPublished(
                                        workspaceId = successData.activeWorkspaceId,
                                        calculatorRates = updated
                                    )
                                }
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
                if (showAiBusinessHubDialog && successData != null && aiAccessPolicy.isAnyEnabled(
                        AiManagedFeature.AI_BUSINESS_HUB,
                        AiManagedFeature.AI_CASHFLOW_FRAUD,
                        AiManagedFeature.AI_LOYALTY_PRICING
                    )
                ) {
                    AiBusinessSuiteHubDialog(
                        data = successData,
                        initialTab = aiBusinessHubInitialTab,
                        onDismiss = { showAiBusinessHubDialog = false },
                        onQuickPayCredit = { credit ->
                            showAiBusinessHubDialog = false
                            initialPayCredit = credit
                            selectTab(AppTab.CREDITS)
                        },
                        onDirectRecordPayment = { credit, amount, method, notes ->
                            viewModel.recordInstallmentPayment(
                                credit = credit,
                                amountPaid = amount,
                                paymentMethod = method,
                                notes = notes
                            )
                        },
                        onOpenDailyRemittance = {
                            showAiBusinessHubDialog = false
                            showDailyRemittanceDialog = true
                        },
                        onStartCreditForCustomer = { customer ->
                            showAiBusinessHubDialog = false
                            createCreditInitialType = if (successData.appMode == AppOperatingMode.HUTANG_PIUTANG) {
                                ContractType.HUTANG
                            } else {
                                ContractType.KREDIT
                            }
                            preselectedCustomerId = customer.id
                            preselectedProductId = null
                            openNewCreditOnCredits = true
                            selectTab(AppTab.CREDITS)
                        },
                        onMessage = { msg -> viewModel.postMessage(msg) }
                    )
                }
                if (showAiUxStudioDialog && successData != null && aiAccessPolicy.isEnabled(AiManagedFeature.AI_UX_STUDIO_HUB)) {
                    AiUxStudioDialog(
                        data = successData,
                        appearancePrefs = appearance,
                        receiptPrefs = receiptPrefs,
                        initialTab = aiUxStudioInitialTab,
                        onDismiss = { showAiUxStudioDialog = false },
                        onSaveAppearance = { updated ->
                            coroutineScope.launch {
                                customizationStore.saveAppearance(updated)
                                playAppSound(SoundEvent.RECORD_SAVED)
                            }
                        },
                        onSaveReceiptPrefs = { updated ->
                            coroutineScope.launch {
                                customizationStore.saveReceiptDisplay(updated)
                                playAppSound(SoundEvent.RECORD_SAVED)
                            }
                        },
                        onApplyCustomerFix = { orig, fix ->
                            viewModel.saveCustomer(
                                customerId = orig.id,
                                name = fix.cleanedName,
                                ktpNumber = orig.ktpNumber,
                                phone = fix.cleanedPhone,
                                address = fix.cleanedAddress,
                                notes = orig.notes,
                                facePhotoBase64 = orig.facePhotoBase64,
                                ktpPhotoBase64 = orig.ktpPhotoBase64,
                                signatureBase64 = orig.signatureBase64,
                                regionCode = orig.regionCode
                            )
                        },
                        onApplyProductFix = { orig, fix ->
                            viewModel.saveProduct(
                                productId = orig.id,
                                name = fix.cleanedName,
                                category = fix.cleanedCategory,
                                cashPrice = orig.cashPrice,
                                creditMarginPercent = orig.creditMarginPercent,
                                defaultCreditPrice = orig.defaultCreditPrice,
                                stock = orig.stock,
                                photoBase64 = orig.photoBase64
                            )
                        },
                        onApplyCreditFix = { orig, fix ->
                            viewModel.applyCreditCleanup(
                                credit = orig,
                                customerName = fix.cleanedCustomerName,
                                customerPhone = fix.cleanedCustomerPhone,
                                customerKtpNumber = fix.cleanedCustomerKtp,
                                productName = fix.cleanedProductName,
                                witness1Name = fix.cleanedWitness1Name,
                                witness2Name = fix.cleanedWitness2Name
                            )
                        },
                        onNavigateGuideAction = { actionKey ->
                            when (actionKey) {
                                "NEW_CREDIT" -> {
                                    createCreditInitialType = if (successData.appMode == AppOperatingMode.HUTANG_PIUTANG) {
                                        ContractType.HUTANG
                                    } else {
                                        ContractType.KREDIT
                                    }
                                    preselectedCustomerId = null
                                    preselectedProductId = null
                                    openNewCreditOnCredits = true
                                    selectTab(AppTab.CREDITS)
                                }
                                "CREDITS" -> selectTab(AppTab.CREDITS)
                                "REPORTS" -> selectTab(AppTab.REPORTS)
                                "CATALOG" -> selectTab(AppTab.CATALOG)
                                "REMITTANCE" -> showDailyRemittanceDialog = true
                                "RECEIPT_STYLE" -> {
                                    aiUxStudioInitialTab = AiUxStudioTab.RECEIPT_STYLE
                                    showAiUxStudioDialog = true
                                }
                                "SETTINGS" -> selectTab(AppTab.SETTINGS)
                            }
                        },
                        onMessage = { msg -> viewModel.postMessage(msg) }
                    )
                }
                if (showHeatCalendarDialog && successData != null && aiAccessPolicy.isEnabled(AiManagedFeature.AI_HEAT_CALENDAR)) {
                    AiSmartHeatCalendarDialog(
                        data = successData,
                        onQuickPayCredit = { credit ->
                            showHeatCalendarDialog = false
                            initialPayCredit = credit
                            selectTab(AppTab.CREDITS)
                        },
                        onDismiss = { showHeatCalendarDialog = false }
                    )
                }
                if (showPasteWaDialog && successData != null && aiAccessPolicy.isEnabled(AiManagedFeature.AI_PASTE_WA_TRANSACTION)) {
                    AiPasteWhatsAppTransactionDialog(
                        data = successData,
                        onDirectRecordPayment = { credit, amount, method, notes ->
                            viewModel.recordInstallmentPayment(
                                credit = credit,
                                amountPaid = amount,
                                paymentMethod = method,
                                notes = notes
                            )
                        },
                        onDismiss = { showPasteWaDialog = false }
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

                LaunchedEffect(
                    successData?.activeWorkspaceId,
                    successData?.currentRole,
                    calculatorRates.dailyPercentPerDay,
                    calculatorRates.weeklyPercentPer7Days,
                    calculatorRates.monthlyPercentPer30Days,
                    calculatorRates.marginBasis,
                    calculatorRates.roundToThousand
                ) {
                    val wsId = successData?.activeWorkspaceId.orEmpty()
                    if (successData?.currentRole == WorkspaceRole.SUPER_USER && wsId.isNotBlank()) {
                        customerPortalRepository.syncStoreCalculatorRatesIfPublished(
                            workspaceId = wsId,
                            calculatorRates = calculatorRates
                        )
                    }
                }

                if (showStoreOnlinePortalDialog &&
                    successData != null &&
                    (successData.currentRole == WorkspaceRole.SUPER_USER || successData.currentRole == WorkspaceRole.USER)
                ) {
                    StoreOnlinePortalManagementDialog(
                        data = successData,
                        calculatorRates = calculatorRates,
                        portalRepository = customerPortalRepository,
                        bukuKreditRepository = bukuKreditRepositoryForPortal,
                        onSwitchAppMode = { mode -> viewModel.setAppOperatingMode(mode) },
                        onMessage = { msg -> viewModel.postMessage(msg) },
                        onDismiss = { showStoreOnlinePortalDialog = false }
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
            onOpen = { clicked ->
                isInAppAlertInteracting = false
                activeInAppAlert = null
                navigateFromNotification(clicked.destination, clicked.chatSenderEmail)
            },
            onQuickReplyChat = ::handleInAppQuickReplyChat,
            onQuickAction = ::handleInAppQuickAction,
            onInteractionChanged = { isInAppAlertInteracting = it },
            onDismiss = {
                isInAppAlertInteracting = false
                activeInAppAlert = null
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
    }
}

@Composable
private fun CustomerOnlinePortalHost(
    currentUserId: String,
    googleEmail: String,
    appearance: AppAppearancePreferences,
    calculatorRates: CalculatorRatePreferences,
    customerPortalRepository: CustomerPortalRepository,
    previewWorkspaceId: String = "",
    previewCustomer: com.bukukredit.bukukredit.data.model.Customer? = null,
    initialTab: CustomerPortalTab = CustomerPortalTab.HOME,
    onActiveTabChanged: (CustomerPortalTab) -> Unit = {},
    previewCustomerOptions: List<PortalCustomerPreviewOption> = emptyList(),
    selectedPreviewCustomerKey: String? = null,
    onSelectPreviewCustomer: (PortalCustomerPreviewOption) -> Unit = {},
    onBackToCustomerList: (() -> Unit)? = null,
    onSwitchToSuperUserLogin: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onAccountRemovedFromCustomerData: (RemovedCustomerPortalNotice) -> Unit
) {
    val vmKey = if (previewCustomer != null) {
        "customer_portal_preview_${previewWorkspaceId}_${previewCustomer.id}"
    } else {
        "customer_portal_$currentUserId"
    }
    val portalViewModel: CustomerPortalViewModel = viewModel(
        key = vmKey,
        factory = CustomerPortalViewModel.Factory(
            repository = customerPortalRepository,
            googleUid = currentUserId,
            googleEmail = googleEmail,
            previewWorkspaceId = previewWorkspaceId,
            previewCustomer = previewCustomer
        )
    )
    val portalState by portalViewModel.uiState.collectAsStateWithLifecycle()
    val portalMessage by portalViewModel.message.collectAsStateWithLifecycle()
    val registrationStoreRegions by portalViewModel.registrationStoreRegions.collectAsStateWithLifecycle()
    val defaultGoogleDisplayName = remember(currentUserId, googleEmail) {
        Firebase.auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: googleEmail.substringBefore("@").replace('.', ' ')
    }
    var hasTriggeredRemovalSignOut by remember(currentUserId, previewCustomer?.id) { mutableStateOf(false) }

    LaunchedEffect(portalState.isAccountRemovedFromStoreData, portalState.isOperatorPreview) {
        if (!portalState.isOperatorPreview && portalState.isAccountRemovedFromStoreData && !hasTriggeredRemovalSignOut) {
            hasTriggeredRemovalSignOut = true
            onAccountRemovedFromCustomerData(
                RemovedCustomerPortalNotice(
                    email = googleEmail,
                    customerName = portalState.removedCustomerName,
                    storeName = portalState.removedStoreName
                )
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBlurBackdrop(appearance)
        when {
            portalState.isLoading || (!portalState.isOperatorPreview && portalState.isAccountRemovedFromStoreData) -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (portalState.isAccountRemovedFromStoreData) {
                            "Mengakhiri sesi Mode Pelanggan..."
                        } else {
                            "Memuat portal pengajuan kredit & hutang online..."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            portalState.account != null -> {
                CustomerPortalScreen(
                    state = portalState,
                    fallbackCalculatorRates = calculatorRates,
                    snackbarMessage = portalMessage,
                    onConsumeMessage = { portalViewModel.consumeMessage() },
                    onPostMessage = { msg -> portalViewModel.postMessage(msg) },
                    onSubmitApplication = { contractType, productId, productName, reqPrice, dp, freq, tenor, estInstallment, note, sig, onResult ->
                        portalViewModel.submitApplication(
                            contractType = contractType,
                            productId = productId,
                            productName = productName,
                            requestedPrice = reqPrice,
                            downPayment = dp,
                            frequency = freq,
                            totalInstallments = tenor,
                            estimatedInstallmentAmount = estInstallment,
                            purposeNote = note,
                            signatureBase64 = sig,
                            onResult = onResult
                        )
                    },
                    onCancelApplication = { appId -> portalViewModel.cancelApplication(appId) },
                    onDeleteApplication = { appId -> portalViewModel.deleteApplication(appId) },
                    onUpdateProfile = { name, ktp, phone, address, regionCode, notes, face, ktpPhoto, sig, onResult ->
                        portalViewModel.updateProfile(
                            name = name,
                            ktpNumber = ktp,
                            phone = phone,
                            address = address,
                            regionCode = regionCode,
                            notes = notes,
                            facePhotoBase64 = face,
                            ktpPhotoBase64 = ktpPhoto,
                            signatureBase64 = sig,
                            onResult = onResult
                        )
                    },
                    onCancelProfileChangeRequest = { reqId -> portalViewModel.cancelProfileChangeRequest(reqId) },
                    onDeleteProfileChangeRequest = { reqId -> portalViewModel.deleteProfileChangeRequest(reqId) },
                    onSwitchStore = { targetStore -> portalViewModel.switchStore(targetStore) },
                    onSwitchToSuperUserLogin = onSwitchToSuperUserLogin,
                    onSignOutGoogle = onSignOutGoogle,
                    onBackToCustomerList = onBackToCustomerList,
                    initialTab = initialTab,
                    onActiveTabChanged = onActiveTabChanged,
                    previewCustomerOptions = previewCustomerOptions,
                    selectedPreviewCustomerKey = selectedPreviewCustomerKey,
                    onSelectPreviewCustomer = onSelectPreviewCustomer
                )
            }

            else -> {
                CustomerPortalAuthScreen(
                    googleEmail = googleEmail,
                    defaultDisplayName = defaultGoogleDisplayName,
                    publishedStores = portalState.publishedStores,
                    storeRegions = registrationStoreRegions,
                    onSelectedStoreChanged = { wsId -> portalViewModel.selectRegistrationStore(wsId) },
                    isBusy = portalState.isBusy,
                    onRegisterCustomer = { store, name, ktp, phone, address, regionCode, notes, face, ktpPhoto, sig, onResult ->
                        portalViewModel.registerAccount(
                            store = store,
                            name = name,
                            ktpNumber = ktp,
                            phone = phone,
                            address = address,
                            regionCode = regionCode,
                            notes = notes,
                            facePhotoBase64 = face,
                            ktpPhotoBase64 = ktpPhoto,
                            signatureBase64 = sig,
                            onResult = onResult
                        )
                    },
                    onSwitchToSuperUserLogin = onSwitchToSuperUserLogin,
                    onSwitchGoogleAccount = onSignOutGoogle
                )
            }
        }
    }
}

