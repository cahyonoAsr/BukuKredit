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
import androidx.compose.material3.TextButton
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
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
import com.bukukredit.bukukredit.data.firebase.SyncConnectionState
import com.bukukredit.bukukredit.data.firebase.FirestoreProvider
import com.bukukredit.bukukredit.data.firebase.NetworkSyncMonitor
import com.bukukredit.bukukredit.data.firebase.WorkspaceAccessRepository
import com.bukukredit.bukukredit.data.firebase.configureAppCheck
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.data.preferences.AmbientMotionStyle
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.AppCustomizationStore
import com.bukukredit.bukukredit.data.preferences.AppThemeMode
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.data.preferences.CardStylePreset
import com.bukukredit.bukukredit.data.preferences.NavBarStylePreset
import com.bukukredit.bukukredit.data.preferences.ReceiptDisplayPreferences
import com.bukukredit.bukukredit.data.preferences.ScreenCoverPreferencesStore
import com.bukukredit.bukukredit.data.preferences.ScreenCoverRuntimeController
import com.bukukredit.bukukredit.ui.components.FullScreenIdleCoverOverlay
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
import com.bukukredit.bukukredit.service.GlobalCrashRecoveryManager
import com.bukukredit.bukukredit.service.InAppSuperUserAlert
import com.bukukredit.bukukredit.service.MidtransPaymentService
import com.bukukredit.bukukredit.service.InternalMemoryCacheEngine
import com.bukukredit.bukukredit.service.LocalAppSoundPlayer
import com.bukukredit.bukukredit.service.PrinterSettings
import com.bukukredit.bukukredit.service.ReminderNotificationHelper
import com.bukukredit.bukukredit.service.SoundEvent
import com.bukukredit.bukukredit.service.SuperUserBackgroundNotificationEngine
import com.bukukredit.bukukredit.service.SuperUserNotificationStateStore
import com.bukukredit.bukukredit.ui.MainViewModel
import com.bukukredit.bukukredit.ui.UiState
import com.bukukredit.bukukredit.ui.components.WorkspaceLoadingSkeleton
import com.bukukredit.bukukredit.ui.screens.AppUpdatePromptDialog
import com.bukukredit.bukukredit.ui.screens.AuthScreen
import com.bukukredit.bukukredit.ui.screens.CatalogScreen
import com.bukukredit.bukukredit.ui.screens.CreditCalculatorSheet
import com.bukukredit.bukukredit.ui.screens.CreditDraftPrefill
import com.bukukredit.bukukredit.ui.screens.CreditsScreen
import com.bukukredit.bukukredit.ui.screens.DashboardScreen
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
import com.bukukredit.bukukredit.ui.screens.SuperAdminTab
import com.bukukredit.bukukredit.ui.screens.SuperAdminWorkspaceHost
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
import com.bukukredit.bukukredit.util.CreditAgreementPdfGenerator
import com.bukukredit.bukukredit.util.CustomerMediaUtils
import com.bukukredit.bukukredit.util.GeneratedAgreementPdf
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

data class MidtransRedirectPayload(
    val pathSegment: String,
    val orderId: String,
    val transactionStatus: String
)

class MainActivity : FragmentActivity() {
    private var pendingNotificationDestination by mutableStateOf<String?>(null)
    private var pendingNotificationChatSender by mutableStateOf<String?>(null)
    private var pendingAutoStartUpdateDownload by mutableStateOf(false)
    private var pendingMidtransRedirect by mutableStateOf<MidtransRedirectPayload?>(null)
    private var lastAppliedScreenSecure: Boolean = false
    private var lastAppliedPrivacyCurtain: Boolean = true
    private var lastAppliedRecentsEnabled: Boolean? = null
    private var hasAppliedScreenSecureOnce: Boolean = false

    private fun extractMidtransRedirect(intent: Intent?): MidtransRedirectPayload? {
        val data: Uri = intent?.data ?: return null
        val scheme = data.scheme?.lowercase().orEmpty()
        val host = data.host?.lowercase().orEmpty()
        val pathSeg = when {
            scheme == "bukukredit" && host == "payment" -> {
                data.pathSegments.firstOrNull().orEmpty()
            }
            scheme == "https" && host == "bukukredit.app" -> {
                val segs = data.pathSegments
                if (segs.firstOrNull()?.equals("midtrans", ignoreCase = true) == true) {
                    segs.getOrNull(1).orEmpty()
                } else {
                    ""
                }
            }
            else -> ""
        }
        if (pathSeg !in setOf("finish", "unfinish", "error")) return null
        val safeOrderId = data.getQueryParameter("order_id")
            .orEmpty()
            .filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            .take(80)
        val safeStatus = data.getQueryParameter("transaction_status")
            .orEmpty()
            .lowercase()
            .filter { it in 'a'..'z' || it == '_' }
            .take(32)
        return MidtransRedirectPayload(
            pathSegment = pathSeg,
            orderId = safeOrderId,
            transactionStatus = safeStatus
        )
    }

    private var initialSystemBarsBehavior: Int? = null
    private var isSystemNavBarHiddenByApp: Boolean = false
    private var lastNavBarHideUptimeMs: Long = 0L
    private var lastTouchBoostUptimeMs: Long = 0L

    private fun isDevicePowerSaveMode(): Boolean {
        return runCatching {
            val pm = getSystemService(POWER_SERVICE) as? android.os.PowerManager
            pm?.isPowerSaveMode == true
        }.getOrDefault(false)
    }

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
        pendingMidtransRedirect = extractMidtransRedirect(intent)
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
        // Defer system navigation bar hiding until the window is attached & focused
        // (avoids colliding with Android 14-16 initial SurfaceSyncGroup before first frame).
        window.decorView.post {
            if (!isFinishing && !isDestroyed && hasWindowFocus()) {
                hideSystemNavigationBarAutomatically()
            }
        }
        // Warm internal memory & turbo image cache immediately on IO thread while deferring
        // non-critical network monitors past the first Compose frame for instant cold-start response.
        val appCtx = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            AppIntelligenceGuardian.init(appCtx)
            AdaptivePerformanceAiEngine.initialize(appCtx)
            delay(320L)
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

            val screenCoverPrefs by remember {
                ScreenCoverPreferencesStore.ensureLoaded(applicationContext)
            }.collectAsStateWithLifecycle()
            val previewCoverTheme by ScreenCoverRuntimeController.previewTheme.collectAsStateWithLifecycle()
            var isAutoCoverShowing by remember { mutableStateOf(false) }

            val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
            val isKeyboardOpen = imeBottomPx > 0
            val currentKeyboardOpen by rememberUpdatedState(isKeyboardOpen)
            val currentAutoCoverShowing by rememberUpdatedState(isAutoCoverShowing)

            LaunchedEffect(isKeyboardOpen, screenCoverPrefs.pauseWhenKeyboardOpen) {
                if (isKeyboardOpen && screenCoverPrefs.pauseWhenKeyboardOpen) {
                    ScreenCoverRuntimeController.recordUserActivity()
                    if (isAutoCoverShowing) {
                        isAutoCoverShowing = false
                    }
                }
            }

            LaunchedEffect(screenCoverPrefs.enabled) {
                if (!screenCoverPrefs.enabled) {
                    isAutoCoverShowing = false
                } else {
                    ScreenCoverRuntimeController.recordUserActivity()
                }
            }

            val rootLifecycleOwner = LocalLifecycleOwner.current
            LaunchedEffect(
                rootLifecycleOwner,
                screenCoverPrefs.enabled,
                screenCoverPrefs.timeoutSeconds,
                screenCoverPrefs.pauseWhenKeyboardOpen,
                previewCoverTheme
            ) {
                if (!screenCoverPrefs.enabled || previewCoverTheme != null) return@LaunchedEffect
                rootLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    while (true) {
                        delay(1000L)
                        if (
                            !currentAutoCoverShowing &&
                            ScreenCoverRuntimeController.previewTheme.value == null &&
                            !(screenCoverPrefs.pauseWhenKeyboardOpen && currentKeyboardOpen) &&
                            ScreenCoverRuntimeController.idleDurationMillis() >= screenCoverPrefs.timeoutMillis
                        ) {
                            isAutoCoverShowing = true
                        }
                    }
                }
            }

            val isCoverVisible = previewCoverTheme != null || isAutoCoverShowing
            val activeCoverTheme = previewCoverTheme ?: screenCoverPrefs.theme

            // Keep screen awake when manually enabled in appearance settings
            // OR while the full-screen idle cover / AMOLED clock is actively displayed (if enabled).
            val shouldKeepScreenOn = appearance.keepScreenOn ||
                (isCoverVisible && screenCoverPrefs.keepScreenOnWhileActive)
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
                // Defer clearing FLAG_SECURE past the tab-exit slide animation and wait for
                // the current frame to commit before mutating Window flags so SurfaceSyncGroup
                // never stalls mid-composition when switching tabs.
                if (!shouldSecureScreen && hasAppliedScreenSecureOnce) {
                    delay(210L)
                }
                androidx.compose.runtime.withFrameNanos { }
                window.decorView.post {
                    if (!isFinishing && !isDestroyed) {
                        applyWindowScreenSecurity(shouldSecureScreen, privacyCurtainEnabled)
                    }
                }
            }

            // Automatic real-time hardware calibration (adapts dynamically to RAM, Hz, battery & thermal state)
            val perfAiSnap by com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine.snapshot.collectAsStateWithLifecycle()
            LaunchedEffect(
                themePackageLibraryRoot.activePackageId,
                gestureScrollLibrary.activePresetId,
                perfAiSnap.displayRefreshRateHz,
                perfAiSnap.totalRamMb,
                perfAiSnap.thermalThrottleActive,
                perfAiSnap.powerSaveModeActive,
                perfAiSnap.hardwareTier
            ) {
                val batteryConstrained = AdaptivePerformanceAiEngine.shouldThrottleHighRefreshRate() || isDevicePowerSaveMode()
                val isTemaAiActive = themePackageLibraryRoot.activePackageId == com.bukukredit.bukukredit.data.preferences.ThemePackageManager.ID_TEMA_AI
                val isGesturAiActive = gestureScrollLibrary.activePresetId == com.bukukredit.bukukredit.data.preferences.GestureScrollPresetManager.ID_GESTUR_AI
                if (isTemaAiActive || isGesturAiActive) {
                    customizationStore.syncAiPerformanceSynergy()
                    if (!batteryConstrained && isGesturAiActive && !isTemaAiActive &&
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

            // Stable refresh rate preference honoring battery saver, thermal guard & Low-RAM 60Hz cap
            val activeRefreshMode = gestureScrollLibrary.activeConfig.refreshRateMode
            LaunchedEffect(
                appearance.highFrameRateEnabled,
                activeRefreshMode,
                perfAiSnap.thermalThrottleActive,
                perfAiSnap.powerSaveModeActive
            ) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val batteryConstrained = AdaptivePerformanceAiEngine.shouldThrottleHighRefreshRate() || isDevicePowerSaveMode()
                    val effectiveHighRefresh = appearance.highFrameRateEnabled && !batteryConstrained
                    val currentLp = window.attributes
                    if (effectiveHighRefresh &&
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

                        // Skip window.attributes relayout completely on single-mode displays (e.g., 60Hz/emulators)
                        // to prevent redundant SurfaceSyncGroup transactions with zero refresh-rate benefit.
                        if (sameResModes.size <= 1) {
                            return@runCatching
                        }

                        val targetModeId = when {
                            !effectiveHighRefresh ||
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
                        val alreadyMatchingCurrentMode = lp.preferredDisplayModeId == 0 &&
                            targetModeId != 0 &&
                            currentMode != null &&
                            targetModeId == currentMode.modeId
                        if (!alreadyMatchingCurrentMode && (lp.preferredDisplayModeId != targetModeId || lp.preferredRefreshRate != 0f)) {
                            lp.preferredDisplayModeId = targetModeId
                            lp.preferredRefreshRate = 0f
                            window.attributes = lp
                        }
                    }
                }
            }

            val isLowRamMode = perfAiSnap.isLowRamDevice
            val effectiveAppearance = remember(appearance, isLowRamMode) {
                if (!isLowRamMode) {
                    appearance
                } else {
                    appearance.copy(
                        blurBackdropEnabled = false,
                        blurNavBarEnabled = false,
                        blurRadiusDp = 0f,
                        ambientMotion = AmbientMotionStyle.OFF,
                        heroShimmerEnabled = false
                    )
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
                val effectiveLightSystemBars = !isCoverVisible && isLightSystemBars
                LaunchedEffect(effectiveLightSystemBars) {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    if (controller.isAppearanceLightStatusBars != effectiveLightSystemBars) {
                        controller.isAppearanceLightStatusBars = effectiveLightSystemBars
                    }
                    if (controller.isAppearanceLightNavigationBars != effectiveLightSystemBars) {
                        controller.isAppearanceLightNavigationBars = effectiveLightSystemBars
                    }
                }
                CompositionLocalProvider(
                    LocalScreenSecurityEnabled provides shouldSecureScreen,
                    com.bukukredit.bukukredit.data.preferences.LocalGestureScrollPreferences provides gestureScrollLibrary.activeConfig
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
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
                            pendingMidtransRedirect = pendingMidtransRedirect,
                            onSuperUserScreenAwakeChanged = { isSuperUserScreenAwake = it },
                            onCreditScreenVisibilityChanged = { isCreditScreenActive = it },
                            onConsumeNotificationDestination = {
                                pendingNotificationDestination = null
                                pendingNotificationChatSender = null
                                pendingAutoStartUpdateDownload = false
                            },
                            onConsumeMidtransRedirect = {
                                pendingMidtransRedirect = null
                            }
                        )

                        FullScreenIdleCoverOverlay(
                            visible = isCoverVisible,
                            activeTheme = activeCoverTheme,
                            prefs = screenCoverPrefs,
                            isPreviewMode = previewCoverTheme != null,
                            onSwitchPreviewTheme = { chosen ->
                                ScreenCoverRuntimeController.startPreview(chosen)
                            },
                            onApplyPreviewTheme = { chosen ->
                                ScreenCoverPreferencesStore.update(applicationContext) {
                                    it.copy(theme = chosen)
                                }
                            },
                            onDismiss = {
                                isAutoCoverShowing = false
                                ScreenCoverRuntimeController.stopPreview()
                                ScreenCoverRuntimeController.recordUserActivity()
                            }
                        )
                    }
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
        extractMidtransRedirect(intent)?.let { redirectPayload ->
            pendingMidtransRedirect = redirectPayload
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev != null) {
            val action = ev.actionMasked
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_UP) {
                ScreenCoverRuntimeController.recordUserActivity()
                if (!AdaptivePerformanceAiEngine.isLowRamModeActive && !isDevicePowerSaveMode()) {
                    lastTouchBoostUptimeMs = SystemClock.uptimeMillis()
                    DisplayRefreshCoordinator.pulseInteractionBoost()
                }
            } else if (action == MotionEvent.ACTION_MOVE) {
                val now = SystemClock.uptimeMillis()
                if (now - lastTouchBoostUptimeMs >= 300L) {
                    lastTouchBoostUptimeMs = now
                    ScreenCoverRuntimeController.recordUserActivity()
                    if (!AdaptivePerformanceAiEngine.isLowRamModeActive && !isDevicePowerSaveMode()) {
                        DisplayRefreshCoordinator.pulseInteractionBoost()
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        ScreenCoverRuntimeController.recordUserActivity()
    }

    override fun onStart() {
        super.onStart()
        if (hasAppliedScreenSecureOnce) {
            applyWindowScreenSecurity(lastAppliedScreenSecure)
        }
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
        ScreenCoverRuntimeController.recordUserActivity()
        val appCtx = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            AdaptivePerformanceAiEngine.sampleDeviceTelemetry(appCtx)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            window.decorView.post {
                if (!isFinishing && !isDestroyed && hasWindowFocus()) {
                    hideSystemNavigationBarAutomatically()
                }
            }
        }
    }

    override fun onPause() {
        AdaptivePerformanceAiEngine.stopFrameMonitor()
        super.onPause()
    }

    override fun onStop() {
        AdaptivePerformanceAiEngine.stopFrameMonitor()
        ReminderNotificationHelper.stopActiveSystemNotificationSound()
        runCatching {
            CustomerMediaUtils.trimRamImageCache(android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
        }
        super.onStop()
        SuperUserBackgroundNotificationEngine.onAppBackgrounded(applicationContext)
        val isMasterSignedIn = StaffAuthConstants.isMasterGoogleAccount(Firebase.auth.currentUser?.email)
        val roleEligible = isMasterSignedIn || SuperUserNotificationStateStore.isActiveRoleSuperUser(applicationContext)
        if (roleEligible && SuperUserNotificationStateStore.isBackgroundAlertsEnabled(applicationContext)) {
            // Rely on Doze-friendly periodic JobScheduler + FCM push (avoid 20s radio wakeups on every minimize)
            ReminderNotificationHelper.scheduleSuperUserBackgroundSync(applicationContext, true)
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
    pendingMidtransRedirect: MidtransRedirectPayload? = null,
    onSuperUserScreenAwakeChanged: (Boolean) -> Unit = {},
    onCreditScreenVisibilityChanged: (Boolean) -> Unit = {},
    onConsumeNotificationDestination: () -> Unit = {},
    onConsumeMidtransRedirect: () -> Unit = {}
) {
    val context = LocalContext.current
    val auth = Firebase.auth
    val authFlow = remember(auth) { AuthManager.authStateFlow(auth) }
    val currentUser by authFlow
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    when {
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
                    pendingMidtransRedirect = pendingMidtransRedirect,
                    onSuperUserScreenAwakeChanged = onSuperUserScreenAwakeChanged,
                    onCreditScreenVisibilityChanged = onCreditScreenVisibilityChanged,
                    onConsumeNotificationDestination = onConsumeNotificationDestination,
                    onConsumeMidtransRedirect = onConsumeMidtransRedirect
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
        prewarmIdleTabs = false,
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
    pendingMidtransRedirect: MidtransRedirectPayload? = null,
    onSuperUserScreenAwakeChanged: (Boolean) -> Unit = {},
    onCreditScreenVisibilityChanged: (Boolean) -> Unit = {},
    onConsumeNotificationDestination: () -> Unit = {},
    onConsumeMidtransRedirect: () -> Unit = {}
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
    val workspaceState by viewModel.workspaceState.collectAsStateWithLifecycle()
    val cachedBootSnapshot = remember(currentUserId) {
        StartupSnapshotCache.readDashboardSnapshot(context, currentUserId)
    }
    var lastSavedBootSnapshotSig by remember(currentUserId) { mutableIntStateOf(0) }
    LaunchedEffect(workspaceState, currentUserId) {
        val loaded = (workspaceState as? UiState.Success)?.data ?: return@LaunchedEffect
        // Reuse already-synced workspace state for foreground Super User alerts (0 duplicate Firestore listeners)
        SuperUserBackgroundNotificationEngine.processForegroundWorkspaceUpdate(
            context = context,
            uid = currentUserId,
            email = googleEmail,
            data = loaded
        )
        val bootSig = listOf(
            loaded.activeWorkspaceId,
            loaded.appMode.name,
            loaded.customers.size,
            loaded.credits.size,
            loaded.payments.size,
            loaded.totalOutstandingReceivables,
            loaded.todayInflow,
            loaded.todayOutflow,
            loaded.activeCreditsCount
        ).hashCode()
        withContext(Dispatchers.IO) {
            if (bootSig != lastSavedBootSnapshotSig) {
                lastSavedBootSnapshotSig = bootSig
                StartupSnapshotCache.saveDashboardSnapshot(context, currentUserId, loaded)
            }
        }
    }
    val selectedReceipt by viewModel.selectedReceipt.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val liveManualOffline by viewModel.manualOfflineMode.collectAsStateWithLifecycle()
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
    var superAdminInitialTab by remember { mutableStateOf(SuperAdminTab.OVERVIEW) }
    var showSuperUserRenewalSheet by remember { mutableStateOf(false) }
    var showDailyRemittanceDialog by remember { mutableStateOf(false) }
    var showRegionAssignmentDialog by remember { mutableStateOf(false) }
    var showManageRegionsDialog by remember { mutableStateOf(false) }
    var isRegionDivisionModeActive by remember { mutableStateOf(false) }
    var regionDivisionInitialTab by remember { mutableStateOf(RegionDivisionTab.OVERVIEW) }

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

    LaunchedEffect(viewModel) {
        viewModel.midtransPaymentAlerts.collect { alert ->
            SuperUserBackgroundNotificationEngine.emitMidtransPaymentAlert(
                context = context.applicationContext,
                orderId = alert.orderId,
                title = alert.title,
                body = alert.body,
                subText = alert.subText
            )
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
        isRegionDivisionModeActive
    LaunchedEffect(isCreditInfoVisibleNow) {
        latestOnCreditVisibilityChanged(isCreditInfoVisibleNow)
    }

    LaunchedEffect(currentTab) {
        DisplayRefreshCoordinator.pulseInteractionBoost()
    }

    DisposableEffect(Unit) {
        onDispose { latestOnCreditVisibilityChanged(false) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val guardianSnapshot by AppIntelligenceGuardian.snapshot.collectAsStateWithLifecycle()

    LaunchedEffect(isMutating) {
        if (isMutating && AppIntelligenceGuardian.snapshot.value.settings.autoAntiLagAndUnstick) {
            delay(14_000L)
            if (viewModel.isMutating.value) {
                viewModel.forceUnstickMutation("Proses simpan/muat melebihi 14 detik — otomatis dipulihkan agar layar tidak macet.")
            }
        }
    }

    DisposableEffect(lifecycleOwner, masterSecurityPrefs.pinEnabled, masterSecurityPrefs.autoLockMinutes, googleEmail, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshExpiryCheck()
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
        if (dest == ReminderNotificationHelper.DEST_MIDTRANS_PAYMENT) {
            if (successData.canUseMidtrans) {
                viewModel.setSuperAdminMode(false)
                isRegionDivisionModeActive = false
                currentTab = AppTab.CREDITS
            }
            return
        }
        if (successData.currentRole != WorkspaceRole.SUPER_USER) return
        when (dest) {
            ReminderNotificationHelper.DEST_SUPER_USER_CHAT -> Unit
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

    // Chat Super User (#7) dihapus untuk HP 2 GB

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
    val canUseMidtransForAlerts = (workspaceState as? UiState.Success)?.data?.canUseMidtrans == true
    LaunchedEffect(activeRoleForAlerts, isMasterOwnerForAlerts, canUseMidtransForAlerts) {
        val role = activeRoleForAlerts ?: return@LaunchedEffect
        val isSuperUser = role == WorkspaceRole.SUPER_USER
        SuperUserNotificationStateStore.setActiveRoleSuperUser(context, isSuperUser)
        SuperUserBackgroundNotificationEngine.refreshRealtimeListeners(context)
        val eligible = ((isMasterOwnerForAlerts || isSuperUser) &&
            SuperUserNotificationStateStore.isBackgroundAlertsEnabled(context)) ||
            canUseMidtransForAlerts
        if (eligible) {
            if (isMasterOwnerForAlerts || isSuperUser) {
                ReminderNotificationHelper.scheduleSuperUserBackgroundSync(context, true)
            }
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

    // Do not force screen wake-lock automatically for Super Users (saves battery & prevents overheating)
    LaunchedEffect(Unit) {
        onSuperUserScreenAwakeChanged(false)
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

    LaunchedEffect(pendingMidtransRedirect, workspaceState) {
        val payload = pendingMidtransRedirect ?: return@LaunchedEffect
        val successData = (workspaceState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (successData.staffSession.isLoggedIn && successData.staffSession.firebaseUid == currentUserId) {
            currentTab = AppTab.CREDITS
            viewModel.handleMidtransRedirectCallback(
                pathSegment = payload.pathSegment,
                orderId = payload.orderId,
                transactionStatus = payload.transactionStatus
            )
            onConsumeMidtransRedirect()
        }
    }

    // Lifecycle-aware real Midtrans settlement sync (runs immediately upon resuming from checkout and polls gently while pending bills exist)
    val pendingMidtransCountForSync = remember(workspaceState) {
        val data = (workspaceState as? UiState.Success)?.data ?: return@remember 0
        if (!data.canUseMidtrans || !data.staffSession.isLoggedIn) return@remember 0
        val now = System.currentTimeMillis()
        data.midtransTransactions.count { tx ->
            tx.isValidRealPending(now)
        }
    }
    LaunchedEffect(canUseMidtransForAlerts, pendingMidtransCountForSync, lifecycleOwner) {
        if (canUseMidtransForAlerts &&
            pendingMidtransCountForSync > 0 &&
            MidtransPaymentService.isConfigured()
        ) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    viewModel.syncAllPendingMidtransTransactions(silent = true)
                    val isDeepEco = AppIntelligenceGuardian.snapshot.value.activeBatteryProfile == AdaptiveBatteryProfile.DEEP_ECO
                    kotlinx.coroutines.delay(if (isDeepEco) 45_000L else 25_000L)
                }
            }
        }
    }

    // Auto-PDF Perjanjian otomatis untuk Mode Kredit Barang & Mode Hutang Piutang (ringan native PdfDocument untuk HP 2 GB)
    val lastCreatedCreditForPdf by viewModel.lastCreatedCreditForPdf.collectAsStateWithLifecycle()
    var autoGeneratedPdfDialog by remember { mutableStateOf<Pair<CreditContract, GeneratedAgreementPdf>?>(null) }
    LaunchedEffect(lastCreatedCreditForPdf?.id) {
        val createdContract = lastCreatedCreditForPdf ?: return@LaunchedEffect
        val successData = (workspaceState as? UiState.Success)?.data
        val matchedCustomer = successData?.customers?.firstOrNull { it.id == createdContract.customerId }
        val result = withContext(Dispatchers.IO) {
            CreditAgreementPdfGenerator.generateAndSavePdf(
                context = context,
                credit = createdContract,
                storeProfile = successData?.profile,
                customerAddress = matchedCustomer?.address.orEmpty(),
                customerFallbackSignatureBase64 = matchedCustomer?.signatureBase64.orEmpty(),
                customerFacePhotoBase64 = matchedCustomer?.facePhotoBase64.orEmpty(),
                customerKtpPhotoBase64 = matchedCustomer?.ktpPhotoBase64.orEmpty()
            )
        }
        viewModel.clearLastCreatedCreditForPdf()
        result.onSuccess { generated ->
            autoGeneratedPdfDialog = createdContract to generated
        }.onFailure { err ->
            viewModel.postMessage("Kontrak tersimpan, namun gagal membuat PDF otomatis: ${err.localizedMessage ?: "error"}")
        }
    }

    val readyPdfPair = autoGeneratedPdfDialog
    if (readyPdfPair != null) {
        val (readyContract, readyPdf) = readyPdfPair
        val isHutangDoc = readyContract.isHutang()
        AlertDialog(
            onDismissRequest = { autoGeneratedPdfDialog = null },
            title = {
                Text(
                    text = if (isHutangDoc) "PDF Perjanjian Hutang Siap!" else "PDF Perjanjian Kredit Siap!",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${readyContract.customerName} • ${readyContract.productName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Total: ${FormatUtils.formatRupiah(readyContract.totalPrice)} • ${readyContract.totalInstallments}x @ ${FormatUtils.formatRupiah(readyContract.installmentAmount)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (!readyPdf.savedToDownloadsName.isNullOrBlank()) {
                        Text(
                            text = "Tersimpan otomatis di folder Downloads/BukuKredit/${readyPdf.savedToDownloadsName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                CreditAgreementPdfGenerator.openPdfInViewer(context, readyPdf.file)
                                    .onFailure { viewModel.postMessage(it.localizedMessage ?: "Tidak ada aplikasi pembuka PDF.") }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auto_pdf_open_btn")
                        ) {
                            Text("Buka PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                CreditAgreementPdfGenerator.sharePdf(context, readyPdf.file, readyContract)
                                    .onFailure { viewModel.postMessage(it.localizedMessage ?: "Gagal membagikan PDF.") }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("auto_pdf_share_btn")
                        ) {
                            Text("Bagikan WA")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { autoGeneratedPdfDialog = null },
                    modifier = Modifier.testTag("auto_pdf_close_btn")
                ) {
                    Text("Tutup")
                }
            }
        )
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
            showSuperUserChatSheet = false,
            chatInitialRecipientEmail = null,
            onOpenChat = {},
            onDismissChat = {},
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
            com.bukukredit.bukukredit.ui.theme.DisplayRefreshCoordinator.pulseInteractionBoost()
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
                                            baseSync.isSyncing || baseSync.pendingWritesCount > 0 -> SyncConnectionState.SYNCING
                                            else -> SyncConnectionState.ONLINE_SYNCED
                                        }
                                        state.data.copy(
                                            syncState = updatedConnState,
                                            syncStatus = baseSync.copy(
                                                connectionState = updatedConnState,
                                                isManualOfflineMode = liveManualOffline,
                                                isSyncing = if (liveManualOffline) false else baseSync.isSyncing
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
                                            isMidtransMutating = isMutating,
                                            onCreateMidtransCharge = { credit, amount, method, channel, notes, onError ->
                                                viewModel.createMidtransInstallmentCharge(
                                                    credit = credit,
                                                    amountPaid = amount,
                                                    paymentMethod = method,
                                                    channel = channel,
                                                    notes = notes,
                                                    onError = onError
                                                )
                                            },
                                            onRefreshMidtransStatus = { tx, credit, silent, onFeedback ->
                                                viewModel.refreshMidtransPaymentStatus(
                                                    tx = tx,
                                                    credit = credit,
                                                    silentIfPending = silent,
                                                    onSettled = { receipt ->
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
                                                                )
                                                            }
                                                        }
                                                    },
                                                    onUpdated = { status, msg ->
                                                        if (!silent && !status.isPaid()) {
                                                            onFeedback(msg)
                                                        }
                                                    }
                                                )
                                            },
                                            onCancelMidtransCharge = { tx ->
                                                viewModel.cancelMidtransInstallmentCharge(tx)
                                            },
                                            onSyncPendingMidtrans = {
                                                viewModel.syncAllPendingMidtransTransactions(silent = false)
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
                                            onSaveAgreementPdf = { _, _ -> },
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
                                            onSaveCustomer = { id, name, ktp, phone, address, notes, face, ktpPhoto, sig, regionCode ->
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
                                                    regionCode = regionCode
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

                                        AppTab.SETTINGS -> SettingsScreen(
                                            data = data,
                                            printerManager = printerManager,
                                            appearancePrefs = appearance,
                                            receiptPrefs = receiptPrefs,
                                            calculatorRates = calculatorRates,
                                            masterSecurityPrefs = masterSecurityPrefs,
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
                                            onToggleFullScreenAntiScreenshot = { enabled ->
                                                viewModel.setFullScreenAntiScreenshot(enabled)
                                            },
                                            onSaveAppearance = { updated ->
                                                coroutineScope.launch {
                                                    customizationStore.saveAppearance(updated)
                                                    playAppSound(SoundEvent.RECORD_SAVED)
                                                    viewModel.postMessage("Pengaturan tampilan diperbarui")
                                                }
                                            },
                                            onResetAppearance = {
                                                coroutineScope.launch {
                                                    customizationStore.resetAppearance()
                                                    playAppSound(SoundEvent.RECORD_SAVED)
                                                    viewModel.postMessage("Tampilan aplikasi dikembalikan ke standar")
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
                                            onToggleReminder = { enabled ->
                                                viewModel.updateReminderPreference(enabled)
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
                                            onTestMidtransRedirectNotification = { isSuccess ->
                                                viewModel.triggerTestMidtransRedirectNotification(isSuccess)
                                            },
                                            onTestMidtransConnection = { cb ->
                                                viewModel.testMidtransConnection(cb)
                                            },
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
                    val tabClickHandlers = remember {
                        AppTab.entries.associateWith { tab -> { latestSelectTab(tab) } }
                    }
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
                                onClick = tabClickHandlers[tab] ?: { latestSelectTab(tab) }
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

