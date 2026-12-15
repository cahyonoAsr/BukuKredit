package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.BuildConfig
import com.bukukredit.bukukredit.data.firebase.AppCheckState
import com.bukukredit.bukukredit.data.firebase.AppCheckVerificationResult
import com.bukukredit.bukukredit.data.firebase.FirebaseConfig
import com.bukukredit.bukukredit.data.firebase.SaveManualDebugTokenResult
import com.bukukredit.bukukredit.data.firebase.getOrCreateLocalDeviceDebugUuid
import com.bukukredit.bukukredit.data.firebase.getSavedManualDebugAppCheckToken
import com.bukukredit.bukukredit.data.firebase.hasManualDebugAppCheckToken
import com.bukukredit.bukukredit.data.firebase.restartAppForAppCheck
import com.bukukredit.bukukredit.data.firebase.saveManualDebugAppCheckToken
import com.bukukredit.bukukredit.data.firebase.verifyAppCheckTokenNow
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.preferences.AmbientMotionStyle
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.service.AiMaintenanceReport
import com.bukukredit.bukukredit.service.AppIntelligenceGuardian
import com.bukukredit.bukukredit.service.BiometricAuthHelper
import com.bukukredit.bukukredit.service.BiometricAvailability
import com.bukukredit.bukukredit.service.GeminiAppIntelligenceService
import com.bukukredit.bukukredit.service.GeminiDiagnosticStreamEvent
import com.bukukredit.bukukredit.service.GlobalCrashRecoveryManager
import com.bukukredit.bukukredit.service.GuardianEventCategory
import com.bukukredit.bukukredit.service.GuardianLogEntry
import com.bukukredit.bukukredit.service.MlKitDocumentScanner
import com.bukukredit.bukukredit.service.MlKitScanResult
import com.bukukredit.bukukredit.service.RemoteConfigSduiEngine
import com.bukukredit.bukukredit.service.SelfHealCheckResult
import com.bukukredit.bukukredit.service.TelemetryPrivacySafeDigest
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import com.bukukredit.bukukredit.util.InputSanitizer
import com.bukukredit.bukukredit.util.MasterSecurityPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private sealed interface GeminiDiagnosticUiState {
    data object Idle : GeminiDiagnosticUiState
    data class Streaming(
        val streamedText: String,
        val modelUsed: String = GeminiAppIntelligenceService.FAST_FLASH_MODEL_NAME
    ) : GeminiDiagnosticUiState
    data class Success(
        val report: AiMaintenanceReport,
        val appliedNote: String?,
        val fromCache: Boolean = false
    ) : GeminiDiagnosticUiState
    data class Error(val message: String) : GeminiDiagnosticUiState
}

@Composable
fun AppIntelligenceSettingsCard(
    data: LedgerWorkspaceData,
    appearancePrefs: AppAppearancePreferences,
    masterSecurityPrefs: MasterSecurityPreferences,
    onRunLocalSelfHeal: () -> SelfHealCheckResult,
    onApplyOptimizedAppearance: (AppAppearancePreferences) -> Unit,
    onConfigureTransactionPin: (
        enable: Boolean,
        newPin: String?,
        requireForSensitive: Boolean,
        onResult: (Boolean, String) -> Unit
    ) -> Unit = { _, _, _, cb -> cb(false, "") },
    onToggleFullScreenAntiScreenshot: (Boolean) -> Unit = {},
    onMessage: (String) -> Unit
) {
    val snapshot by AppIntelligenceGuardian.snapshot.collectAsStateWithLifecycle()
    val appCheckUi by AppCheckState.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isMasterSuperUser = data.currentRole == com.bukukredit.bukukredit.data.model.WorkspaceRole.SUPER_USER

    var diagnosticState by remember { mutableStateOf<GeminiDiagnosticUiState>(GeminiDiagnosticUiState.Idle) }
    var showLogsDialog by remember { mutableStateOf(false) }
    var showAssistantDialog by remember { mutableStateOf(false) }
    var showAppCheckDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }

    LaunchedEffect(masterSecurityPrefs) {
        AppIntelligenceGuardian.sampleBatteryAndAdapt(context)
        AppIntelligenceGuardian.sampleMemoryAndPeakGuard(context, forceOptimize = false)
        AppIntelligenceGuardian.runSecuritySelfAuditAndUpdate(
            masterSecurity = masterSecurityPrefs,
            forcePolicyRefresh = false
        )
    }

    val scoreColor = when {
        snapshot.healthScore >= 85 -> LedgerTokens.InflowGreen
        snapshot.healthScore >= 70 -> LedgerTokens.DueSoonAmber
        else -> LedgerTokens.OutflowRed
    }

    fun triggerFullGeminiDiagnosis(forceRefresh: Boolean = false) {
        if (diagnosticState is GeminiDiagnosticUiState.Streaming) return
        scope.launch {
            diagnosticState = GeminiDiagnosticUiState.Streaming(
                streamedText = "",
                modelUsed = GeminiAppIntelligenceService.FAST_FLASH_MODEL_NAME
            )
            val localHeal = onRunLocalSelfHeal()
            AppIntelligenceGuardian.runSecuritySelfAuditAndUpdate(
                masterSecurity = masterSecurityPrefs,
                forcePolicyRefresh = true
            )
            val refreshed = AppIntelligenceGuardian.snapshot.value
            val digest = TelemetryPrivacySafeDigest(
                creditsCount = data.credits.size,
                customersCount = data.customers.size,
                pendingSyncWrites = data.syncStatus.pendingWritesCount,
                dataAnomaliesDetected = localHeal.dataAnomaliesDetected,
                isManualOffline = data.syncStatus.isManualOfflineMode,
                blurPresetName = appearancePrefs.blurPreset.labelId,
                highFrameRateEnabled = appearancePrefs.highFrameRateEnabled,
                ambientMotionEnabled = appearancePrefs.ambientMotion != AmbientMotionStyle.OFF,
                heroShimmerEnabled = appearancePrefs.heroShimmerEnabled
            )
            GeminiAppIntelligenceService.streamDeepAiAnalysis(
                snapshot = refreshed,
                digest = digest,
                selfHealResult = localHeal,
                forceRefresh = forceRefresh
            ).collect { event ->
                when (event) {
                    is GeminiDiagnosticStreamEvent.Started -> {
                        diagnosticState = GeminiDiagnosticUiState.Streaming(
                            streamedText = "",
                            modelUsed = event.modelUsed
                        )
                    }
                    is GeminiDiagnosticStreamEvent.StreamingChunk -> {
                        diagnosticState = GeminiDiagnosticUiState.Streaming(
                            streamedText = event.accumulatedText,
                            modelUsed = event.modelUsed
                        )
                    }
                    is GeminiDiagnosticStreamEvent.Completed -> {
                        val report = event.report
                        var appliedNote: String? = null
                        if (refreshed.settings.autoApplyGeminiRecommendations && report.recommendReduceHeavyEffects) {
                            val tuned = AppIntelligenceGuardian.buildOptimizedAppearance(
                                current = appearancePrefs,
                                reduceHeavyEffects = true,
                                batteryProfile = report.recommendedBatteryProfile
                            )
                            if (tuned != appearancePrefs) {
                                onApplyOptimizedAppearance(tuned)
                                appliedNote = "Gemini AI otomatis meringankan efek latar & shimmer (${report.recommendedBatteryProfile.labelId}) demi kelancaran 60fps dan hemat baterai."
                            }
                        }
                        AppIntelligenceGuardian.recordGeminiAnalysisResult(
                            aiHealthScore = report.aiHealthScore,
                            summary = report.summary,
                            appliedNote = appliedNote ?: report.securityPolicyUpdateNote
                        )
                        diagnosticState = GeminiDiagnosticUiState.Success(
                            report = report,
                            appliedNote = appliedNote,
                            fromCache = event.fromCache
                        )
                        val modeTag = if (event.fromCache) "Cache Instan" else report.modelUsed
                        onMessage("Analisa Gemini AI selesai ($modeTag • Skor ${report.aiHealthScore}%)")
                    }
                    is GeminiDiagnosticStreamEvent.Error -> {
                        diagnosticState = GeminiDiagnosticUiState.Error(event.message)
                    }
                }
            }
        }
    }

    CollapsibleSettingsDropdownCard(
        title = "Kecerdasan AI, Self-Healing & Keamanan",
        subtitle = "Skor ${snapshot.healthScore}% • ${snapshot.activeBatteryProfile.labelId} • ${snapshot.securityReport.policyVersion}",
        icon = Icons.Rounded.AutoAwesome,
        iconTint = scoreColor,
        subtitleColor = scoreColor,
        badgeText = "AI ${snapshot.healthScore}%",
        badgeContainerColor = scoreColor.copy(alpha = 0.14f),
        badgeContentColor = scoreColor,
        headerTestTag = "settings_dropdown_ai_guardian"
    ) {
        // 4 live metric tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniHealthMetricTile(
                icon = Icons.Rounded.HealthAndSafety,
                label = "Sehat",
                value = "${snapshot.healthScore}%",
                accent = scoreColor,
                modifier = Modifier.weight(1f)
            )
            MiniHealthMetricTile(
                icon = Icons.Rounded.Security,
                label = "Aman",
                value = "${snapshot.securityScore}%",
                accent = if (snapshot.securityScore >= 80) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber,
                modifier = Modifier.weight(1f)
            )
            MiniHealthMetricTile(
                icon = if (snapshot.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatterySaver,
                label = "Baterai",
                value = "${snapshot.batteryLevelPercent}%",
                accent = if (snapshot.batteryLevelPercent <= 20 && !snapshot.isCharging) LedgerTokens.OutflowRed else MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            MiniHealthMetricTile(
                icon = Icons.Rounded.Speed,
                label = "Lancar",
                value = "${snapshot.smoothnessScore}%",
                accent = if (snapshot.smoothnessScore >= 85) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber,
                modifier = Modifier.weight(1f)
            )
        }

        // Learned user pattern + security posture summary
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Pola Pengguna & Perisai Aktif",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "• Jam aktif utama: ${snapshot.peakHoursSummary} (Menu favorit: ${snapshot.topTabSummary})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "• Mode Baterai AI: ${snapshot.activeBatteryProfile.labelId} — ${snapshot.activeBatteryProfile.descriptionId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "• Keamanan (${snapshot.securityReport.policyVersion}): ${snapshot.securityReport.integrityStatus} • App Check: ${snapshot.securityReport.appCheckMode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "• Rekam Medis Otomatis: ${snapshot.autoFixesTotal} perbaikan otomatis • ${snapshot.bugsBlockedTotal} bug ditutup • ${snapshot.stuckRecoveriesSession} pemulihan stuck",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1 & 2: Proteksi Transaksi Sensitif (PIN 6 Digit) & Anti-Screenshot Halaman Kredit
        val isPinConfigured = masterSecurityPrefs.pinEnabled && masterSecurityPrefs.pinHash.isNotBlank()
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                1.dp,
                if (isPinConfigured) LedgerTokens.InflowGreen.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            ),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Proteksi PIN & Layar",
                            tint = if (isPinConfigured) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Proteksi Transaksi & Anti-Screenshot",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        color = (if (isPinConfigured) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (isPinConfigured) "PIN Aktif" else "PIN Nonaktif",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isPinConfigured) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = if (isPinConfigured) {
                        "PIN Keamanan 6 digit aktif melindungi pembatalan cicilan, edit nominal/hapus kredit, ubah bunga kalkulator, hapus pelanggan/barang, dan pulihkan backup."
                    } else {
                        "Aktifkan PIN Keamanan 6 digit untuk melindungi aksi transaksi sensitif (batal cicilan, edit/hapus kredit, ubah bunga kalkulator, hapus data, pulihkan backup)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = { showPinSetupDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_guardian_setup_pin_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isPinConfigured) "Ubah / Kelola PIN Keamanan 6 Digit" else "Aktifkan PIN Keamanan 6 Digit")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                GuardianToggleRow(
                    title = "Anti-Screenshot Halaman Informasi Kredit",
                    subtitle = "Otomatis blokir tangkapan & rekam layar (FLAG_SECURE) pada halaman Kredit/Piutang, kwitansi, & popup transaksi",
                    checked = snapshot.settings.creditScreenAntiScreenshot,
                    testTag = "ai_toggle_credit_anti_screenshot",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(creditScreenAntiScreenshot = enabled) }
                        AppIntelligenceGuardian.runSecuritySelfAuditAndUpdate(
                            masterSecurity = masterSecurityPrefs,
                            forcePolicyRefresh = false
                        )
                        onMessage(
                            if (enabled) "Anti-screenshot halaman informasi kredit & popup transaksi diaktifkan"
                            else "Anti-screenshot halaman informasi kredit dimatikan"
                        )
                    }
                )

                GuardianToggleRow(
                    title = "Anti-Screenshot Seluruh Aplikasi",
                    subtitle = "Kunci tangkapan, rekam layar & pratinjau Recent Apps di semua halaman dan dialog",
                    checked = masterSecurityPrefs.screenSecurityFlagEnabled,
                    testTag = "ai_toggle_full_anti_screenshot",
                    onCheckedChange = { enabled ->
                        onToggleFullScreenAntiScreenshot(enabled)
                    }
                )

                val isScreenSecureActiveNow = LocalScreenSecurityEnabled.current
                Surface(
                    color = (if (isScreenSecureActiveNow || snapshot.settings.creditScreenAntiScreenshot) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber).copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = "Status Perisai Anti-Screenshot",
                            tint = if (isScreenSecureActiveNow || snapshot.settings.creditScreenAntiScreenshot) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                masterSecurityPrefs.screenSecurityFlagEnabled ->
                                    "Status Layar: FLAG_SECURE AKTIF di seluruh aplikasi, dialog, & Recent Apps"
                                snapshot.settings.creditScreenAntiScreenshot ->
                                    "Status Layar: FLAG_SECURE otomatis aktif saat membuka tab Kredit/Piutang & kwitansi"
                                else ->
                                    "Status Layar: Proteksi anti-screenshot sedang tidak aktif"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 3: Pemantau Memori Menjelang Jam Puncak Transaksi
        val mem = snapshot.memoryTelemetry
        val memAccent = when {
            mem.heapUsagePercent >= 80 || mem.isLowSystemRam -> LedgerTokens.OutflowRed
            mem.heapUsagePercent >= 65 || mem.isApproachingPeakHour -> LedgerTokens.DueSoonAmber
            else -> LedgerTokens.InflowGreen
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, memAccent.copy(alpha = 0.42f)),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = "Pemantau Memori Jam Puncak",
                            tint = memAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Memori & Jam Puncak Transaksi",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        color = memAccent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (mem.isApproachingPeakHour) "Siaga Puncak" else "${mem.heapUsagePercent}% Heap",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = memAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { (mem.heapUsagePercent / 100f).coerceIn(0f, 1f) },
                    color = memAccent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                val cacheLabel = if (mem.cacheSizeKb >= 1024L) {
                    String.format("%.1f MB", mem.cacheSizeKb / 1024.0)
                } else {
                    "${mem.cacheSizeKb} KB"
                }
                Text(
                    text = "• Heap Aplikasi: ${mem.usedHeapMb} / ${mem.maxHeapMb} MB (${mem.heapUsagePercent}%) • RAM Bebas: ${mem.availSystemRamMb} MB • Cache: $cacheLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "• Jam Puncak Berikutnya: ${mem.nextPeakWindowLabel} • Status: ${mem.statusLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                GuardianToggleRow(
                    title = "Pantau Memori Menjelang Jam Puncak",
                    subtitle = "Bersihkan cache otomatis menjelang jam sibuk transaksi agar aplikasi tetap ringan",
                    checked = snapshot.settings.peakMemoryMonitorEnabled,
                    testTag = "ai_toggle_peak_memory_monitor",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(peakMemoryMonitorEnabled = enabled) }
                        if (enabled) {
                            AppIntelligenceGuardian.sampleMemoryAndPeakGuard(context, forceOptimize = false)
                        }
                    }
                )

                OutlinedButton(
                    onClick = {
                        val after = AppIntelligenceGuardian.optimizeMemoryNow()
                        onMessage("Memori dioptimalkan: Heap ${after.usedHeapMb}/${after.maxHeapMb} MB (${after.heapUsagePercent}%)")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_guardian_optimize_memory_button")
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Optimalkan Memori Sekarang")
                }
            }
        }

        // 5 Autonomous AI Toggles
        GuardianToggleRow(
            title = "Perbaikan Fitur & Tutup Bug Otomatis",
            subtitle = "Tangkap error fitur, pulihkan data tidak konsisten & cegah crash berulang",
            checked = snapshot.settings.autoHealFeaturesAndBugs,
            testTag = "ai_toggle_auto_heal",
            onCheckedChange = { enabled ->
                AppIntelligenceGuardian.updateSettings { it.copy(autoHealFeaturesAndBugs = enabled) }
            }
        )
        GuardianToggleRow(
            title = "Anti-Lag & Pulihkan Stuck Otomatis",
            subtitle = "Deteksi frame drop / proses macet >12 dtk lalu ringankan beban layar otomatis",
            checked = snapshot.settings.autoAntiLagAndUnstick,
            testTag = "ai_toggle_anti_lag",
            onCheckedChange = { enabled ->
                AppIntelligenceGuardian.updateSettings { it.copy(autoAntiLagAndUnstick = enabled) }
            }
        )
        GuardianToggleRow(
            title = "Hemat Baterai Adaptif (Pola Pengguna)",
            subtitle = "Pelajari jam sibuk & sepi Anda untuk menghemat daya tanpa mengganggu kerja",
            checked = snapshot.settings.adaptiveBatteryLearning,
            testTag = "ai_toggle_adaptive_battery",
            onCheckedChange = { enabled ->
                AppIntelligenceGuardian.updateSettings { it.copy(adaptiveBatteryLearning = enabled) }
            }
        )
        GuardianToggleRow(
            title = "Auto-Update Audit Keamanan",
            subtitle = "Perbarui kebijakan proteksi, cek App Check, PIN & integritas sesi berkala",
            checked = snapshot.settings.autoSecuritySelfUpdate,
            testTag = "ai_toggle_auto_security",
            onCheckedChange = { enabled ->
                AppIntelligenceGuardian.updateSettings { it.copy(autoSecuritySelfUpdate = enabled) }
            }
        )
        GuardianToggleRow(
            title = "Terapkan Rekomendasi Gemini AI Otomatis",
            subtitle = "Izinkan Gemini AI langsung menyesuaikan efek berat saat terdeteksi lag/boros",
            checked = snapshot.settings.autoApplyGeminiRecommendations,
            testTag = "ai_toggle_auto_apply_gemini",
            onCheckedChange = { enabled ->
                AppIntelligenceGuardian.updateSettings { it.copy(autoApplyGeminiRecommendations = enabled) }
            }
        )

        // 4: Pusat Pengaturan Lanjutan (Biometric, ML Kit OCR, Remote Config SDUI, Crash Recovery, & Sanitasi Input)
        val remoteConfigState by RemoteConfigSduiEngine.state.collectAsStateWithLifecycle()
        val biometricAvailability = remember(context) { BiometricAuthHelper.checkAvailability(context) }
        var crashStatus by remember(context) { mutableStateOf(GlobalCrashRecoveryManager.getStatus(context)) }
        var isRefreshingRemoteConfig by remember { mutableStateOf(false) }
        var isScanningMlKit by remember { mutableStateOf(false) }
        var lastMlKitResult by remember { mutableStateOf<MlKitScanResult?>(null) }

        val mlKitTestPhotoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    isScanningMlKit = true
                    val res = MlKitDocumentScanner.scanFromUri(context, uri)
                    isScanningMlKit = false
                    res.onSuccess { scanned ->
                        lastMlKitResult = scanned
                        onMessage(
                            "ML Kit selesai (${scanned.elapsedMs} md): ${scanned.lineCount} baris terbaca" +
                                (scanned.detectedNik?.let { " • NIK ditemukan" } ?: "")
                        )
                    }.onFailure { err ->
                        onMessage("Gagal memindai teks ML Kit: ${err.localizedMessage ?: "format gambar tidak didukung"}")
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = "Perisai Lanjutan",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Keamanan Biometrik, ML Kit & Pemulihan Mandiri",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                // Biometric Prompt (Sidik Jari / Pemindaian Wajah)
                GuardianToggleRow(
                    title = "Kunci Biometrik (Sidik Jari / Wajah)",
                    subtitle = BiometricAuthHelper.availabilityLabel(biometricAvailability),
                    checked = snapshot.settings.biometricPromptEnabled,
                    testTag = "ai_toggle_biometric_prompt",
                    onCheckedChange = { enabled ->
                        if (enabled && biometricAvailability != BiometricAvailability.AVAILABLE) {
                            onMessage(BiometricAuthHelper.availabilityLabel(biometricAvailability))
                        } else {
                            AppIntelligenceGuardian.updateSettings { it.copy(biometricPromptEnabled = enabled) }
                            onMessage(
                                if (enabled) "Biometric Prompt (Sidik Jari / Wajah) diaktifkan untuk aksi sensitif & brankas"
                                else "Biometric Prompt dimatikan"
                            )
                        }
                    }
                )
                OutlinedButton(
                    onClick = {
                        BiometricAuthHelper.authenticate(
                            context = context,
                            title = "Uji Biometrik BukuKredit",
                            subtitle = "Sentuh sensor sidik jari atau arahkan wajah Anda",
                            onSuccess = { onMessage("Verifikasi Sidik Jari / Wajah berhasil & siap melindungi transaksi") },
                            onError = { err -> onMessage(err) }
                        )
                    },
                    enabled = biometricAvailability == BiometricAvailability.AVAILABLE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_test_biometric_button")
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Uji Sidik Jari / Pemindaian Wajah")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // ML Kit On-Device OCR
                GuardianToggleRow(
                    title = "ML Kit Scan KTP & Struk Offline",
                    subtitle = "Baca NIK 16 digit, nama, alamat & nominal langsung di perangkat tanpa kirim foto ke cloud",
                    checked = snapshot.settings.mlKitOnDeviceOcrEnabled,
                    testTag = "ai_toggle_mlkit_ocr",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(mlKitOnDeviceOcrEnabled = enabled) }
                    }
                )
                OutlinedButton(
                    onClick = {
                        mlKitTestPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isScanningMlKit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_test_mlkit_scan_button")
                ) {
                    if (isScanningMlKit) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Memindai Teks di Perangkat...")
                    } else {
                        Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Uji Scan Foto KTP / Dokumen (ML Kit)")
                    }
                }
                lastMlKitResult?.let { scanned ->
                    Surface(
                        color = LedgerTokens.InflowGreen.copy(alpha = 0.11f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Hasil ML Kit Offline (${scanned.elapsedMs} md • ${scanned.lineCount} baris)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = LedgerTokens.InflowGreen
                            )
                            scanned.detectedNik?.let {
                                Text("• NIK: $it", style = MaterialTheme.typography.bodySmall)
                            }
                            scanned.detectedName?.let {
                                Text("• Nama: $it", style = MaterialTheme.typography.bodySmall)
                            }
                            scanned.detectedAddress?.let {
                                Text("• Alamat: $it", style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            scanned.detectedPhone?.let {
                                Text("• Telepon: $it", style = MaterialTheme.typography.bodySmall)
                            }
                            scanned.detectedAmountRupiah?.let {
                                Text("• Nominal: ${FormatUtils.formatRupiah(it)}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (scanned.detectedNik == null && scanned.detectedName == null && scanned.detectedAmountRupiah == null) {
                                Text(
                                    text = scanned.fullText.take(120).ifBlank { "Tidak ada teks terbaca pada gambar." },
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Firebase Remote Config & Server-Driven UI (SDUI)
                GuardianToggleRow(
                    title = "Remote Config & SDUI Hotfix Instan",
                    subtitle = "Terapkan perbaikan darurat & pengumuman JSON server tanpa menunggu update Play Store",
                    checked = snapshot.settings.remoteConfigSduiEnabled,
                    testTag = "ai_toggle_remote_config_sdui",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(remoteConfigSduiEnabled = enabled) }
                        if (enabled) RemoteConfigSduiEngine.initAndFetchAsync(forceNow = true)
                    }
                )
                Text(
                    text = "• Versi Config: ${remoteConfigState.configVersion} • ${remoteConfigState.lastStatusMessage}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            isRefreshingRemoteConfig = true
                            val result = RemoteConfigSduiEngine.forceRefreshNow()
                            isRefreshingRemoteConfig = false
                            result.onSuccess { st ->
                                onMessage("Remote Config tersinkron (${st.configVersion})")
                            }.onFailure {
                                onMessage("Menggunakan konfigurasi lokal aman (perangkat sedang offline)")
                            }
                        }
                    },
                    enabled = !isRefreshingRemoteConfig,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_sync_remote_config_button")
                ) {
                    if (isRefreshingRemoteConfig) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Menyinkronkan Remote Config...")
                    } else {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sinkron Remote Config & SDUI Sekarang")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Global Exception Handler + Crash-Loop Cache Auto-Recovery
                GuardianToggleRow(
                    title = "Global Crash Handler & Auto-Recovery",
                    subtitle = "Bersihkan cache korup & mulai ulang otomatis bila terjadi error fatal berulang",
                    checked = snapshot.settings.globalCrashAutoRecoveryEnabled,
                    testTag = "ai_toggle_crash_recovery",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(globalCrashAutoRecoveryEnabled = enabled) }
                        GlobalCrashRecoveryManager.setEnabled(context, enabled)
                    }
                )
                Text(
                    text = "• Status Handler: ${if (crashStatus.installed) "Aktif" else "Siaga"} • Pemulihan Crash: ${crashStatus.totalRecoveredCrashes}x",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = {
                        val (removed, freedKb) = AppIntelligenceGuardian.sweepCachesAndMeasure(context)
                        val memAfter = AppIntelligenceGuardian.snapshot.value.memoryTelemetry
                        crashStatus = GlobalCrashRecoveryManager.getStatus(context)
                        onMessage("Cache dibersihkan ($removed item, ${freedKb} KB bebas) • Heap ${memAfter.heapUsagePercent}%")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_clear_volatile_cache_button")
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bersihkan Cache Sementara & Reset Buffer")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                // Battery Lifecycle Pause + Ultra-Light Scroll + Input Sanitizer
                GuardianToggleRow(
                    title = "Jeda Animasi & Polling di Latar Belakang",
                    subtitle = "Hentikan efek grafis & pemindaian saat layar mati atau aplikasi diminimize untuk hemat baterai",
                    checked = snapshot.settings.pauseAnimationsInBackground,
                    testTag = "ai_toggle_pause_background",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(pauseAnimationsInBackground = enabled) }
                    }
                )
                GuardianToggleRow(
                    title = "Ringankan Efek Blur Saat Menggulir Daftar",
                    subtitle = "Nonaktifkan efek visual berat secara otomatis selama gulir cepat agar FPS tetap 100% stabil",
                    checked = snapshot.settings.autoDisableBlurWhileScrolling,
                    testTag = "ai_toggle_scroll_lightweight",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(autoDisableBlurWhileScrolling = enabled) }
                    }
                )
                GuardianToggleRow(
                    title = "Sanitasi Input Ketat (Anti-Injeksi & CSV)",
                    subtitle = "Saring karakter skrip/HTML, NoSQL & rumus berbahaya pada semua formulir dan ekspor laporan (Disaring: ${InputSanitizer.totalSanitizedThreats})",
                    checked = snapshot.settings.strictInputSanitizationEnabled,
                    testTag = "ai_toggle_input_sanitization",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(strictInputSanitizationEnabled = enabled) }
                    }
                )
            }
        }

        // 5: Perisai Transaksi, Cache, Jaringan & Audit 4-Aspek Real-Time
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.38f)),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Perisai Transaksi & Audit 4 Aspek",
                            tint = LedgerTokens.InflowGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Perisai Transaksi, Cache & Hemat Jaringan",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        color = LedgerTokens.InflowGreen.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "4-Aspek",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = LedgerTokens.InflowGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                // Live 4-aspect audit telemetry digest
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "• Keamanan: ${InputSanitizer.totalSanitizedThreats} ancaman input disaring • ${snapshot.nominalAnomaliesBlockedTotal} anomali nominal ditahan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Kelancaran: Debounce pencarian aktif di semua daftar • Blur gulir otomatis diringankan",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Kesehatan: ${snapshot.duplicateTxBlockedTotal} duplikat transaksi dicegah • ${snapshot.staleCacheSweptTotal} cache lama dibersihkan • Antrean offline: ${data.syncStatus.pendingWritesCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Hemat Baterai: Tanpa proses latar permanen • Animasi & polling jeda otomatis saat diminimize",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                GuardianToggleRow(
                    title = "Proteksi Anti-Duplikat Transaksi (12 Detik)",
                    subtitle = "Cegah pencatatan ganda akibat ketukan cepat pada bayar cicilan, kas, setoran, & kontrak baru",
                    checked = snapshot.settings.antiDuplicateTransactionGuard,
                    testTag = "ai_toggle_anti_duplicate_tx",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(antiDuplicateTransactionGuard = enabled) }
                    }
                )
                GuardianToggleRow(
                    title = "Deteksi Anomali Nominal & Salah Ketik Nol",
                    subtitle = "Tahan otomatis nominal di luar batas wajar atau >2x sisa tagihan sebelum tersimpan ke cloud",
                    checked = snapshot.settings.nominalAnomalyGuardEnabled,
                    testTag = "ai_toggle_nominal_anomaly_guard",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(nominalAnomalyGuardEnabled = enabled) }
                    }
                )
                GuardianToggleRow(
                    title = "Pembersih Cache Sampah Otomatis (>24 Jam)",
                    subtitle = "Hapus file sementara lama otomatis saat startup agar penyimpanan tetap lega tanpa hapus data usaha",
                    checked = snapshot.settings.autoSweepStaleCacheEnabled,
                    testTag = "ai_toggle_auto_sweep_cache",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(autoSweepStaleCacheEnabled = enabled) }
                    }
                )
                GuardianToggleRow(
                    title = "Hemat Data & Jaringan Adaptif",
                    subtitle = "Perpanjang interval pemindaian & tunda fetch non-kritis saat mode Hemat Baterai aktif",
                    checked = snapshot.settings.smartNetworkThrottleEnabled,
                    testTag = "ai_toggle_smart_network_throttle",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(smartNetworkThrottleEnabled = enabled) }
                    }
                )
                GuardianToggleRow(
                    title = "Tirai Privasi Recent Apps Otomatis",
                    subtitle = "Sembunyikan pratinjau layar BukuKredit di daftar aplikasi terbaru Android 13+ saat pindah aplikasi",
                    checked = snapshot.settings.autoPrivacyCurtainEnabled,
                    testTag = "ai_toggle_privacy_curtain",
                    onCheckedChange = { enabled ->
                        AppIntelligenceGuardian.updateSettings { it.copy(autoPrivacyCurtainEnabled = enabled) }
                    }
                )

                OutlinedButton(
                    onClick = {
                        val (removed, freedKb) = AppIntelligenceGuardian.sweepCachesAndMeasure(context)
                        val heal = onRunLocalSelfHeal()
                        val secReport = AppIntelligenceGuardian.runSecuritySelfAuditAndUpdate(
                            masterSecurity = masterSecurityPrefs,
                            forcePolicyRefresh = true
                        )
                        val updated = AppIntelligenceGuardian.optimizeSmoothnessAndHealthNow(masterSecurityPrefs)
                        crashStatus = GlobalCrashRecoveryManager.getStatus(context)
                        onMessage(
                            "Audit 4-Aspek selesai • Sehat ${updated.healthScore}% • Aman ${secReport.score}% • Cache -$removed ($freedKb KB) • ${heal.summary}"
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_run_four_aspect_audit_button")
                ) {
                    Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Jalankan Audit & Optimasi 4-Aspek Sekarang")
                }
            }
        }

        if (isMasterSuperUser) {
            // Primary Gemini AI Streaming Diagnose & Auto-Fix button
            Button(
                onClick = { triggerFullGeminiDiagnosis(forceRefresh = diagnosticState is GeminiDiagnosticUiState.Success) },
                enabled = diagnosticState !is GeminiDiagnosticUiState.Streaming,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_guardian_run_gemini_button")
            ) {
                if (diagnosticState is GeminiDiagnosticUiState.Streaming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Streaming Analisa Gemini 4 Neon...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analisa & Perbaiki Sekarang (Gemini 4 Neon)")
                }
            }
        }

        // Quick local repair & Logs (terbuka untuk semua pengguna)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val heal = onRunLocalSelfHeal()
                    val tunedAppearance = AppIntelligenceGuardian.buildOptimizedAppearance(
                        current = appearancePrefs,
                        reduceHeavyEffects = snapshot.smoothnessScore < 95 || snapshot.jankEventsSession > 0
                    )
                    if (tunedAppearance != appearancePrefs) {
                        onApplyOptimizedAppearance(tunedAppearance)
                    }
                    val updated = AppIntelligenceGuardian.optimizeSmoothnessAndHealthNow(masterSecurityPrefs)
                    onMessage("Optimasi selesai • Sehat ${updated.healthScore}% • Lancar ${updated.smoothnessScore}% (${heal.summary})")
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("ai_guardian_quick_heal_button")
            ) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Perbaiki 100%", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = { showLogsDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("ai_guardian_logs_button")
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Log (${snapshot.recentLogs.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (isMasterSuperUser) {
            OutlinedButton(
                onClick = { showAssistantDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_guardian_chat_button")
            ) {
                Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Konsultasi Asisten AI Perawatan & Keamanan")
            }
        }

        if (data.currentRole == com.bukukredit.bukukredit.data.model.WorkspaceRole.SUPER_USER) {
            OutlinedButton(
                onClick = { showAppCheckDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_guardian_appcheck_setup_button")
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Cek & Atur App Check HP (${appCheckUi.providerMode})", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Live Gemini AI Streaming / Diagnostic Result / Error Card
        when (val state = diagnosticState) {
            is GeminiDiagnosticUiState.Streaming -> {
                GeminiStreamingDiagnosticCard(
                    streamedText = state.streamedText,
                    modelUsed = state.modelUsed
                )
            }
            is GeminiDiagnosticUiState.Success -> {
                GeminiDiagnosticResultCard(
                    report = state.report,
                    appliedNote = state.appliedNote,
                    fromCache = state.fromCache
                )
            }
            is GeminiDiagnosticUiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Kesalahan analisa AI",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Analisa Gemini AI Gagal",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        TextButton(
                            onClick = { triggerFullGeminiDiagnosis() },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Coba Lagi")
                        }
                    }
                }
            }
            else -> {
                val lastSummary = snapshot.lastGeminiSummary
                if (!lastSummary.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Analisa Gemini AI Terakhir (${FormatUtils.formatDateTime(snapshot.lastGeminiAuditAtMillis)})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = lastSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLogsDialog) {
        GuardianLogsDialog(
            logs = snapshot.recentLogs,
            securityFindings = snapshot.securityReport.findings,
            onClearLogs = {
                AppIntelligenceGuardian.clearLogs()
                onMessage("Riwayat log perbaikan & audit dibersihkan")
            },
            onDismiss = { showLogsDialog = false }
        )
    }

    if (showAssistantDialog) {
        GeminiCareAssistantDialog(
            appearancePrefs = appearancePrefs,
            onDismiss = { showAssistantDialog = false }
        )
    }

    if (showAppCheckDialog) {
        AppCheckPhoneSetupDialog(
            onMessage = onMessage,
            onDismiss = { showAppCheckDialog = false }
        )
    }

    if (showPinSetupDialog) {
        TransactionPinSetupDialog(
            masterSecurityPrefs = masterSecurityPrefs,
            onConfigureTransactionPin = onConfigureTransactionPin,
            onMessage = onMessage,
            onDismiss = { showPinSetupDialog = false }
        )
    }
}

@Composable
private fun MiniHealthMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.11f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GuardianToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

// GeminiDiagnosticResultCard and GeminiStreamingDiagnosticCard moved to GeminiDiagnosticComponents.kt

@Composable
private fun GuardianLogsDialog(
    logs: List<GuardianLogEntry>,
    securityFindings: List<String>,
    onClearLogs: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Riwayat Perbaikan & Audit AI", style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (securityFindings.isNotEmpty()) {
                    Surface(
                        color = LedgerTokens.DueSoonAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Catatan Audit Keamanan Terkini",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = LedgerTokens.DueSoonAmber
                            )
                            securityFindings.forEach { finding ->
                                Text(
                                    text = "• $finding",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (logs.isEmpty()) {
                    Text(
                        text = "Belum ada catatan kendala. Sistem Guardian memantau stabilitas, baterai, lag, dan keamanan secara otomatis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    logs.forEach { entry ->
                        val badgeColor = when (entry.category) {
                            GuardianEventCategory.SELF_HEAL -> LedgerTokens.InflowGreen
                            GuardianEventCategory.BUG_SHIELD -> LedgerTokens.OutflowRed
                            GuardianEventCategory.ANTI_LAG -> LedgerTokens.DueSoonAmber
                            GuardianEventCategory.BATTERY_AI -> MaterialTheme.colorScheme.tertiary
                            GuardianEventCategory.SECURITY -> MaterialTheme.colorScheme.primary
                            GuardianEventCategory.GEMINI_AI -> MaterialTheme.colorScheme.secondary
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = badgeColor.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = entry.category.labelId,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = FormatUtils.formatDateTime(entry.timestampMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = entry.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        },
        dismissButton = {
            if (logs.isNotEmpty()) {
                TextButton(onClick = onClearLogs) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Bersihkan")
                }
            }
        }
    )
}

// GeminiCareAssistantDialog moved to GeminiDiagnosticComponents.kt

@Composable
internal fun AppCheckPhoneSetupDialog(
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val appCheckUi by AppCheckState.uiState.collectAsStateWithLifecycle()

    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<AppCheckVerificationResult?>(null) }
    var manualTokenInput by remember { mutableStateOf(getSavedManualDebugAppCheckToken(context)) }
    var inputValidationError by remember { mutableStateOf<String?>(null) }
    var pendingRestartNotice by remember { mutableStateOf<String?>(null) }
    var hasManualToken by remember { mutableStateOf(hasManualDebugAppCheckToken(context)) }
    val localDeviceUuid = remember(hasManualToken, appCheckUi.activeManualDebugToken) {
        getOrCreateLocalDeviceDebugUuid(context)
    }
    val firebaseProjectId = remember {
        FirebaseConfig.resolve(context).projectId.ifBlank { "-" }
    }
    val buildLabel = if (BuildConfig.DEBUG) "APK Debug" else "APK Rilis"

    fun runTokenTest(forceRefresh: Boolean) {
        if (isTesting) return
        scope.launch {
            isTesting = true
            testResult = verifyAppCheckTokenNow(forceRefresh = forceRefresh)
            isTesting = false
        }
    }

    fun applyDebugToken(rawToken: String?) {
        inputValidationError = null
        when (val saveRes = saveManualDebugAppCheckToken(context, rawToken)) {
            is SaveManualDebugTokenResult.InvalidFormat -> {
                inputValidationError = saveRes.reason
                onMessage("Format Debug Token App Check tidak valid")
            }
            is SaveManualDebugTokenResult.AppliedImmediately -> {
                hasManualToken = true
                manualTokenInput = saveRes.normalizedUuid
                pendingRestartNotice = null
                onMessage("Debug Token UUID disimpan — menguji koneksi App Check...")
                runTokenTest(forceRefresh = false)
            }
            is SaveManualDebugTokenResult.SavedRequiresRestart -> {
                hasManualToken = true
                manualTokenInput = saveRes.normalizedUuid
                pendingRestartNotice = "Debug Token UUID tersimpan permanen. Memulai ulang aplikasi agar Firebase App Check memuat token baru & mereset batas percobaan..."
                onMessage("Debug Token UUID tersimpan — memulai ulang aplikasi...")
                restartAppForAppCheck(context)
            }
            is SaveManualDebugTokenResult.Cleared -> {
                hasManualToken = false
                manualTokenInput = ""
                if (saveRes.requiresRestart) {
                    pendingRestartNotice = "Kembali ke mode otomatis reCAPTCHA Enterprise — memulai ulang aplikasi..."
                    onMessage("Mode otomatis disimpan — memulai ulang aplikasi...")
                    restartAppForAppCheck(context)
                } else {
                    pendingRestartNotice = null
                    onMessage("Kembali ke mode otomatis reCAPTCHA Enterprise")
                    runTokenTest(forceRefresh = false)
                }
            }
        }
    }

    // Check cached/active status once on open ONLY if not already in rate-limit backoff or known error
    LaunchedEffect(Unit) {
        if (!appCheckUi.isRateLimitedBackoff && appCheckUi.lastTokenError.isNullOrBlank()) {
            runTokenTest(forceRefresh = false)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Diagnostik & Pengaturan App Check HP", style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Status App Check Perangkat Ini",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "• Tipe Build: $buildLabel (v${BuildConfig.VERSION_NAME})",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Paket: ${BuildConfig.APPLICATION_ID}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Proyek Firebase: $firebaseProjectId",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Provider Aktif: ${testResult?.providerMode ?: appCheckUi.providerMode}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        val sha = (testResult?.signingSha256?.ifBlank { appCheckUi.runtimeSigningSha256 }).orEmpty()
                        if (sha.isNotBlank()) {
                            Text(
                                text = "• SHA-256 APK: ${sha.take(29)}...",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(sha))
                                    onMessage("SHA-256 APK disalin ke clipboard")
                                },
                                modifier = Modifier.testTag("copy_apk_sha256_button")
                            ) {
                                Text("Salin SHA-256 Lengkap")
                            }
                        }
                    }
                }

                // Live token verification result / last error card
                val res = testResult
                val activeLastError = appCheckUi.lastTokenError
                val showBackoffRestart = appCheckUi.isRateLimitedBackoff ||
                    (res?.isRateLimited == true) ||
                    !pendingRestartNotice.isNullOrBlank()

                if (isTesting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Menguji verifikasi token App Check ke Firebase...", style = MaterialTheme.typography.bodySmall)
                    }
                } else if (res != null) {
                    Surface(
                        color = if (res.success) {
                            LedgerTokens.InflowGreen.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (res.success) "Token App Check Valid & Aktif" else "Token App Check Ditolak di HP Ini",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (res.success) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = res.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else if (!activeLastError.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (appCheckUi.isRateLimitedBackoff) {
                                    "Batas Percobaan App Check Aktif (Too many attempts)"
                                } else {
                                    "Status Error App Check Terakhir"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = if (appCheckUi.isRateLimitedBackoff) {
                                    "Firebase SDK menahan permintaan baru sementara setelah percobaan sebelumnya ditolak. Pastikan UUID di bawah sudah didaftarkan di Firebase Console -> App Check -> Apps -> Manage debug tokens, lalu ketuk 'Mulai Ulang Aplikasi' untuk mereset."
                                } else {
                                    activeLastError
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (!pendingRestartNotice.isNullOrBlank()) {
                    Text(
                        text = pendingRestartNotice.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { runTokenTest(forceRefresh = false) },
                        enabled = !isTesting,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("test_appcheck_token_button")
                    ) {
                        Text("Tes Koneksi App Check", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (showBackoffRestart) {
                    OutlinedButton(
                        onClick = { restartAppForAppCheck(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("restart_app_for_appcheck_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mulai Ulang Aplikasi (Reset Batas Percobaan)")
                    }
                }

                if (BuildConfig.DEBUG) {
                    HorizontalDivider()
                    Text(
                        text = "Debug Token App Check (Khusus APK Debug di HP)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Penting: Gunakan Debug Token UUID (36 karakter), BUKAN Token FCM notifikasi. Daftarkan UUID ini di Firebase Console -> Proyek '$firebaseProjectId' -> App Check -> Apps -> ${BuildConfig.APPLICATION_ID} -> Manage debug tokens:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Ready-to-copy local device Debug UUID box
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "UUID Debug Perangkat Ini (Siap Didaftarkan di Firebase Console):",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            SelectionContainer {
                                Text(
                                    text = localDeviceUuid,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(localDeviceUuid))
                                        onMessage("UUID Debug App Check disalin! Daftarkan di Firebase Console -> App Check -> Manage debug tokens.")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("copy_local_debug_uuid_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Salin UUID", maxLines = 1)
                                }
                                Button(
                                    onClick = { applyDebugToken(localDeviceUuid) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("activate_local_debug_uuid_button")
                                ) {
                                    Text("Pakai UUID Ini", maxLines = 1)
                                }
                            }
                        }
                    }

                    Text(
                        text = "Atau tempel UUID Debug Token yang sudah Anda buat di Firebase Console:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = manualTokenInput,
                        onValueChange = {
                            manualTokenInput = it
                            inputValidationError = null
                        },
                        placeholder = { Text("xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx") },
                        singleLine = true,
                        isError = !inputValidationError.isNullOrBlank(),
                        supportingText = inputValidationError?.let { err ->
                            { Text(err, color = MaterialTheme.colorScheme.error) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_appcheck_token_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { applyDebugToken(manualTokenInput) },
                            enabled = manualTokenInput.isNotBlank() && !isTesting,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_manual_appcheck_token_button")
                        ) {
                            Text(
                                text = if (appCheckUi.needsProcessRestartForTokenChange) {
                                    "Simpan & Mulai Ulang"
                                } else {
                                    "Simpan & Uji Token"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (hasManualToken) {
                            OutlinedButton(
                                onClick = { applyDebugToken(null) },
                                enabled = !isTesting,
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .testTag("reset_appcheck_auto_button")
                            ) {
                                Text("Mode Otomatis", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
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
                    text = if (isCurrentlyEnabled) "Kelola PIN Keamanan 6 Digit" else "Aktifkan PIN Keamanan 6 Digit",
                    style = MaterialTheme.typography.titleMedium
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
                    label = { Text(if (isCurrentlyEnabled) "PIN Baru 6 Digit (kosongkan jika tidak ubah)" else "Masukkan PIN 6 Digit") },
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

                GuardianToggleRow(
                    title = "Wajib PIN untuk Transaksi Sensitif",
                    subtitle = "Batal cicilan, edit/hapus kredit, ubah bunga kalkulator, hapus data, & restore",
                    checked = requireSensitive,
                    testTag = "transaction_pin_require_sensitive_switch",
                    onCheckedChange = { requireSensitive = it }
                )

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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("transaction_pin_disable_button")
                    ) {
                        Text("Nonaktifkan PIN Keamanan")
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

