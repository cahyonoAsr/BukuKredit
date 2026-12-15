package com.bukukredit.bukukredit.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.firebase.getSavedManualDebugAppCheckToken
import com.bukukredit.bukukredit.data.firebase.isValidAppCheckDebugUuid
import com.bukukredit.bukukredit.data.model.AiAccessPreset
import com.bukukredit.bukukredit.data.model.AiFeatureCategory
import com.bukukredit.bukukredit.data.model.AiFeatureTier
import com.bukukredit.bukukredit.data.model.AiManagedFeature
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.service.AiAccessPlanProposal
import com.bukukredit.bukukredit.service.BusinessAiResult
import com.bukukredit.bukukredit.service.GeminiAiAccessManagerService
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import kotlinx.coroutines.launch

private enum class AiFeatureFilterMode(val label: String) {
    ALL("Semua"),
    ENABLED("Diizinkan"),
    HIDDEN("Sembunyi")
}

private const val BULK_TARGET_KEY = "__BULK_ALL_ACTIVE__"

/**
 * Tab khusus AI Studio di Mode Super Admin:
 * 1. "Izin Akses AI": Pengaturan izin seluruh fitur AI yang sangat lengkap, detail,
 *    mudah dipahami, dilengkapi Kecerdasan AI, Self-Healing & Keamanan serta Asisten Gemini AI.
 * 2. "Fitur AI (Super Admin)": Menampilkan dan membuka langsung seluruh fitur AI
 *    yang disembunyikan dari Super User lain agar dapat langsung dipakai di Mode Super Admin.
 */
@Composable
fun SuperAdminAiAccessStudioTab(
    data: LedgerWorkspaceData,
    appearancePrefs: AppAppearancePreferences,
    masterSecurityPrefs: com.bukukredit.bukukredit.util.MasterSecurityPreferences,
    isMutating: Boolean,
    preselectedLicenseId: String?,
    onConsumedPreselectedLicense: () -> Unit,
    onUpdateSuperUserAiFeatures: (SuperUserLicense, List<String>, () -> Unit) -> Unit,
    onBulkUpdateSuperUserAiFeatures: (List<String>, Boolean, () -> Unit) -> Unit,
    onUpdateSuperUserFirebaseAppCheckToken: (SuperUserLicense, String, () -> Unit) -> Unit = { _, _, _ -> },
    onBulkUpdateSuperUserFirebaseAppCheckToken: (String, Boolean, () -> Unit) -> Unit = { _, _, _ -> },
    onOpenAiBusinessHub: (AiBusinessHubTab) -> Unit,
    onOpenAiUxStudio: (AiUxStudioTab) -> Unit,
    onOpenHeatCalendar: () -> Unit,
    onOpenPasteWaTransaction: () -> Unit,
    onOpenPhotoToForm: () -> Unit,
    onToggleHideBalances: (Boolean) -> Unit,
    onApplyAppearance: (AppAppearancePreferences) -> Unit,
    onRunLocalSelfHeal: () -> com.bukukredit.bukukredit.service.SelfHealCheckResult,
    onConfigureTransactionPin: (
        enable: Boolean,
        newPin: String?,
        requireForSensitive: Boolean,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onToggleFullScreenAntiScreenshot: (Boolean) -> Unit,
    onOpenChat: (String?) -> Unit,
    onExitToWorkspace: () -> Unit,
    onMessage: (String) -> Unit
) {
    var activeSection by rememberSaveable { mutableIntStateOf(0) } // 0 = Izin Akses, 1 = Semua Fitur AI Tersembunyi
    val licenses = data.superUserLicenses
    val nowMillis = remember(licenses) { System.currentTimeMillis() }

    var selectedTargetKey by rememberSaveable {
        mutableStateOf(licenses.firstOrNull()?.id ?: BULK_TARGET_KEY)
    }

    LaunchedEffect(preselectedLicenseId) {
        if (!preselectedLicenseId.isNullOrBlank()) {
            selectedTargetKey = preselectedLicenseId
            activeSection = 0
            onConsumedPreselectedLicense()
        }
    }

    // Keep selectedTargetKey valid if license list updates
    LaunchedEffect(licenses) {
        if (selectedTargetKey != BULK_TARGET_KEY && licenses.none { it.id == selectedTargetKey }) {
            selectedTargetKey = licenses.firstOrNull()?.id ?: BULK_TARGET_KEY
        }
    }

    val isBulkMode = selectedTargetKey == BULK_TARGET_KEY
    val targetLicense = remember(licenses, selectedTargetKey) {
        licenses.firstOrNull { it.id == selectedTargetKey }
    }
    val baselineIds = remember(targetLicense, isBulkMode) {
        if (isBulkMode || targetLicense == null) emptySet()
        else targetLicense.enabledAiFeatureSet()
    }

    var draftIds by remember(selectedTargetKey, baselineIds) {
        mutableStateOf(baselineIds)
    }
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(AiFeatureFilterMode.ALL) }
    var expandedCategories by remember {
        mutableStateOf(setOf(AiFeatureCategory.BUSINESS, AiFeatureCategory.PRODUCTIVITY))
    }

    // Gemini AI Access Planner state
    val scope = rememberCoroutineScope()
    var aiPrompt by remember { mutableStateOf("") }
    var isPlanningWithAi by remember { mutableStateOf(false) }
    var aiPlanError by remember { mutableStateOf<String?>(null) }
    var aiProposal by remember { mutableStateOf<AiAccessPlanProposal?>(null) }

    val addedCount = remember(draftIds, baselineIds) { (draftIds - baselineIds).size }
    val removedCount = remember(draftIds, baselineIds) { (baselineIds - draftIds).size }
    val hasChanges = isBulkMode || draftIds != baselineIds

    val totalFeatures = AiManagedFeature.entries.size
    val activeLicensesCount = remember(licenses, nowMillis) { licenses.count { it.isUsable(nowMillis) } }
    val licensesWithAiCount = remember(licenses) { licenses.count { it.enabledAiFeatureSet().isNotEmpty() } }
    val licensesWithAppCheckTokenCount = remember(licenses) { licenses.count { it.hasFirebaseAppCheckToken() } }

    val context = LocalContext.current
    var superUserTokenInput by remember(selectedTargetKey, targetLicense?.firebaseAppCheckDebugToken) {
        mutableStateOf(
            targetLicense?.firebaseAppCheckDebugToken?.trim().orEmpty().ifBlank {
                licenses.firstOrNull { it.hasFirebaseAppCheckToken() }?.firebaseAppCheckDebugToken?.trim().orEmpty()
            }
        )
    }
    var superUserTokenError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("super_admin_ai_studio_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top 2-pill Mode Switcher
        item(key = "ai_studio_mode_switcher") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiStudioModePill(
                        selected = activeSection == 0,
                        icon = Icons.Rounded.Tune,
                        label = "Izin Akses AI",
                        badge = "${licenses.size}",
                        onClick = { activeSection = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sa_ai_tab_permissions")
                    )
                    AiStudioModePill(
                        selected = activeSection == 1,
                        icon = Icons.Rounded.AutoAwesome,
                        label = "Fitur AI (${totalFeatures})",
                        badge = "Admin",
                        onClick = { activeSection = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sa_ai_tab_gallery")
                    )
                }
            }
        }

        if (activeSection == 1) {
            item(key = "ai_studio_hidden_gallery_content") {
                SuperAdminHiddenAiGallerySection(
                    data = data,
                    appearancePrefs = appearancePrefs,
                    masterSecurityPrefs = masterSecurityPrefs,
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
                    onExitToWorkspace = onExitToWorkspace,
                    onMessage = onMessage
                )
            }
        } else {
            // Hero Banner
            item(key = "ai_perm_hero") {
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
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "AI Studio • Izin Akses Fitur Super User",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "Atur $totalFeatures fitur AI satu per satu, pakai paket cepat 1 ketukan, atau perintahkan Gemini AI. Perubahan langsung aktif di HP Super User tujuan secara real-time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AiMiniHeroStat("Super User", "$activeLicensesCount/${licenses.size} aktif", Modifier.weight(1f))
                            AiMiniHeroStat("Punya AI", "$licensesWithAiCount akun", Modifier.weight(1f))
                            AiMiniHeroStat("Katalog", "$totalFeatures fitur", Modifier.weight(1f))
                        }
                    }
                }
            }

            // Kecerdasan AI, Self-Healing & Keamanan (Langsung tersedia di Mode Super Admin -> Izin Akses Fitur AI)
            item(key = "ai_perm_guardian_card") {
                AppIntelligenceSettingsCard(
                    data = data,
                    appearancePrefs = appearancePrefs,
                    masterSecurityPrefs = masterSecurityPrefs,
                    onRunLocalSelfHeal = onRunLocalSelfHeal,
                    onApplyOptimizedAppearance = onApplyAppearance,
                    onConfigureTransactionPin = onConfigureTransactionPin,
                    onToggleFullScreenAntiScreenshot = onToggleFullScreenAntiScreenshot,
                    onMessage = onMessage
                )
            }

            // Distribusi Token Firebase App Check ke Semua Super User Lain agar mereka bisa pakai fitur AI
            item(key = "ai_perm_super_user_firebase_token_card") {
                val localMasterToken = remember(context) { getSavedManualDebugAppCheckToken(context) }
                fun validateUuidOrShowError(raw: String): String? {
                    val clean = raw.trim()
                    if (clean.isEmpty()) {
                        superUserTokenError = "Masukkan UUID Debug Token Firebase App Check terlebih dahulu."
                        return null
                    }
                    if (!isValidAppCheckDebugUuid(clean)) {
                        val looksLikeFcm = clean.contains(":") || clean.length > 45
                        superUserTokenError = if (looksLikeFcm) {
                            "Ini terlihat seperti Token FCM (notifikasi), bukan Debug Token App Check. Gunakan UUID 36 karakter dari Firebase Console -> App Check -> Apps -> Manage debug tokens."
                        } else {
                            "Format tidak valid. Gunakan UUID 36 karakter (format 8-4-4-4-12 dengan tanda '-')."
                        }
                        return null
                    }
                    superUserTokenError = null
                    return clean
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sa_distribute_firebase_ai_token_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Key,
                                        contentDescription = "Token Firebase AI Super User",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(7.dp)
                                            .size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Token Firebase AI untuk Super User Lain",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Kirim Debug Token App Check agar Super User lain bisa pakai Gemini AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = if (licensesWithAppCheckTokenCount > 0) {
                                    LedgerTokens.InflowGreen.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "$licensesWithAppCheckTokenCount/${licenses.size} Aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (licensesWithAppCheckTokenCount > 0) {
                                        LedgerTokens.InflowGreen
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Masukkan Debug Token UUID (36 karakter dari Firebase Console -> App Check -> Apps -> Manage debug tokens, BUKAN Token FCM). Setelah dikirim, HP Super User lain akan otomatis menerima & mengaktifkan token tersebut untuk memakai fitur AI yang diizinkan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!isBulkMode && targetLicense != null) {
                            val currentTargetTok = targetLicense.firebaseAppCheckDebugToken.trim()
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = if (currentTargetTok.isNotBlank()) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (currentTargetTok.isNotBlank()) {
                                            "Token ${targetLicense.displayName.ifBlank { targetLicense.email }}: ${currentTargetTok.take(8)}...${currentTargetTok.takeLast(6)}"
                                        } else {
                                            "${targetLicense.displayName.ifBlank { targetLicense.email }} belum memiliki Token Firebase AI"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = if (currentTargetTok.isNotBlank()) FontFamily.Monospace else FontFamily.Default,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = superUserTokenInput,
                            onValueChange = {
                                superUserTokenInput = it
                                superUserTokenError = null
                            },
                            label = { Text("UUID Debug Token App Check Firebase") },
                            placeholder = { Text("xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx") },
                            singleLine = true,
                            isError = !superUserTokenError.isNullOrBlank(),
                            supportingText = superUserTokenError?.let { err ->
                                { Text(err, color = MaterialTheme.colorScheme.error) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sa_super_user_firebase_token_input")
                        )

                        if (localMasterToken.isNotBlank() && !superUserTokenInput.trim().equals(localMasterToken, ignoreCase = true)) {
                            TextButton(
                                onClick = {
                                    superUserTokenInput = localMasterToken
                                    superUserTokenError = null
                                    onMessage("Token App Check HP Admin Utama diisi ke kolom")
                                },
                                modifier = Modifier.testTag("sa_autofill_master_appcheck_token")
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pakai Token App Check HP Admin Ini")
                            }
                        }

                        Button(
                            onClick = {
                                val valid = validateUuidOrShowError(superUserTokenInput) ?: return@Button
                                onBulkUpdateSuperUserFirebaseAppCheckToken(valid, true) {}
                            },
                            enabled = !isMutating && activeLicensesCount > 0 && superUserTokenInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sa_send_firebase_token_all_super_users_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Kirim ke Semua Super User Aktif ($activeLicensesCount akun)",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!isBulkMode && targetLicense != null) {
                                FilledTonalButton(
                                    onClick = {
                                        val valid = validateUuidOrShowError(superUserTokenInput) ?: return@FilledTonalButton
                                        onUpdateSuperUserFirebaseAppCheckToken(targetLicense, valid) {}
                                    },
                                    enabled = !isMutating && superUserTokenInput.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sa_send_firebase_token_single_super_user_button")
                                ) {
                                    Text(
                                        text = "Kirim ke ${targetLicense.displayName.ifBlank { "Dipilih" }}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (licensesWithAppCheckTokenCount > 0) {
                                OutlinedButton(
                                    onClick = {
                                        if (!isBulkMode && targetLicense != null && targetLicense.hasFirebaseAppCheckToken()) {
                                            onUpdateSuperUserFirebaseAppCheckToken(targetLicense, "") {
                                                superUserTokenInput = ""
                                            }
                                        } else {
                                            onBulkUpdateSuperUserFirebaseAppCheckToken("", false) {
                                                superUserTokenInput = ""
                                            }
                                        }
                                    },
                                    enabled = !isMutating,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sa_clear_firebase_token_super_users_button")
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (!isBulkMode && targetLicense != null && targetLicense.hasFirebaseAppCheckToken()) {
                                            "Cabut Token"
                                        } else {
                                            "Hapus Semua Token"
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // STEP 1: Target Super User Selector
            item(key = "ai_perm_step1_target") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StepSectionHeader(
                            stepNumber = "1",
                            title = "Pilih Super User yang Ingin Diatur",
                            subtitle = if (isBulkMode) {
                                "Mode Massal: izin yang dipilih akan diterapkan ke semua Super User aktif ($activeLicensesCount akun)."
                            } else {
                                "Mengatur: ${targetLicense?.displayName?.ifBlank { targetLicense.email } ?: "-"} (${targetLicense?.email.orEmpty()})"
                            }
                        )

                        if (licenses.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Belum ada Super User lain terdaftar. Tambahkan Super User di tab User terlebih dahulu untuk mengatur izin AI mereka.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Bulk option
                                TargetUserSelectorChip(
                                    selected = isBulkMode,
                                    title = "Semua Aktif ($activeLicensesCount)",
                                    subtitle = "Atur Massal",
                                    isActiveStatus = true,
                                    isBulk = true,
                                    onClick = {
                                        selectedTargetKey = BULK_TARGET_KEY
                                        aiProposal = null
                                        aiPlanError = null
                                    },
                                    testTag = "sa_ai_target_bulk"
                                )
                                licenses.forEach { lic ->
                                    val count = lic.enabledAiFeatureSet().size
                                    TargetUserSelectorChip(
                                        selected = selectedTargetKey == lic.id,
                                        title = lic.displayName.ifBlank { lic.email.substringBefore("@") },
                                        subtitle = "$count/$totalFeatures AI",
                                        isActiveStatus = lic.isUsable(nowMillis),
                                        isBulk = false,
                                        onClick = {
                                            selectedTargetKey = lic.id
                                            aiProposal = null
                                            aiPlanError = null
                                        },
                                        testTag = "sa_ai_target_${lic.id}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // STEP 2: Gemini AI Access Planner
            item(key = "ai_perm_step2_gemini") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StepSectionHeader(
                            stepNumber = "2",
                            title = "Asisten AI Pengatur Izin (Bahasa Sehari-hari)",
                            subtitle = "Ketik kebutuhan Anda, Gemini AI akan memilihkan kombinasi fitur AI paling pas & aman."
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Buka fitur penagihan, tagih WA & tempel WA saja",
                                "Paket aman untuk Super User pemula",
                                "Buka semua scan foto, KTP, nota & perjanjian",
                                "Rekomendasikan paket paling cocok untuk akun ini"
                            ).forEach { sample ->
                                FilterChip(
                                    selected = aiPrompt == sample,
                                    onClick = {
                                        aiPrompt = sample
                                        aiPlanError = null
                                    },
                                    label = { Text(sample, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = aiPrompt,
                            onValueChange = {
                                aiPrompt = it
                                aiPlanError = null
                            },
                            label = { Text("Perintah AI Izin Fitur") },
                            placeholder = { Text("Misal: aktifkan fitur harian & KTP, tapi sembunyikan audit fraud dan tema AI") },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sa_ai_perm_prompt_input")
                        )

                        Button(
                            onClick = {
                                isPlanningWithAi = true
                                aiPlanError = null
                                scope.launch {
                                    when (
                                        val res = GeminiAiAccessManagerService.planFeatureAccessFromPrompt(
                                            adminPrompt = aiPrompt,
                                            targetLicense = targetLicense,
                                            isBulkAllActive = isBulkMode,
                                            currentSelectedIds = draftIds
                                        )
                                    ) {
                                        is BusinessAiResult.Success -> {
                                            aiProposal = res.data
                                        }
                                        is BusinessAiResult.Error -> {
                                            aiPlanError = res.message
                                        }
                                    }
                                    isPlanningWithAi = false
                                }
                            },
                            enabled = !isPlanningWithAi && aiPrompt.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sa_ai_perm_generate_button")
                        ) {
                            if (isPlanningWithAi) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Gemini AI Menyusun Izin...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Susun Rekomendasi Izin dengan AI")
                            }
                        }

                        aiPlanError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        aiProposal?.let { prop ->
                            val propSet = prop.recommendedFeatureIds.toSet()
                            val willAdd = (propSet - draftIds).size
                            val willRemove = (draftIds - propSet).size
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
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
                                        Text(
                                            text = prop.planTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = "${propSet.size}/$totalFeatures fitur",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = prop.explanation,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "Perubahan ke draft: +$willAdd dibuka • -$willRemove ditutup",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = LedgerTokens.InflowGreen
                                    )
                                    if (prop.cautionNote.isNotBlank()) {
                                        Text(
                                            text = "Catatan: ${prop.cautionNote}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                draftIds = propSet
                                                aiProposal = null
                                                onMessage("Pilihan AI diterapkan ke draft (${propSet.size}/$totalFeatures fitur). Tekan Simpan untuk mengirim ke Cloud.")
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .testTag("sa_ai_perm_apply_proposal")
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Terapkan ke Draft")
                                        }
                                        OutlinedButton(
                                            onClick = { aiProposal = null },
                                            modifier = Modifier.height(46.dp)
                                        ) {
                                            Text("Tutup")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // STEP 3: 1-Tap Presets
            item(key = "ai_perm_step3_presets") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StepSectionHeader(
                            stepNumber = "3",
                            title = "Paket Cepat 1 Ketukan (Preset)",
                            subtitle = "Pilih paket siap pakai — tetap bisa diubah satu per satu di bawah."
                        )

                        val presets = AiAccessPreset.entries
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.take(2).forEach { preset ->
                                PresetOptionCard(
                                    preset = preset,
                                    isExactMatch = draftIds == preset.featureIdList().toSet(),
                                    onClick = { draftIds = preset.featureIdList().toSet() },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presets.drop(2).forEach { preset ->
                                PresetOptionCard(
                                    preset = preset,
                                    isExactMatch = draftIds == preset.featureIdList().toSet(),
                                    onClick = { draftIds = preset.featureIdList().toSet() },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // STEP 4: Detailed Feature Toggles (Search + Filter + 5 Categories)
            item(key = "ai_perm_step4_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StepSectionHeader(
                        stepNumber = "4",
                        title = "Atur Detail Per Fitur (${draftIds.size}/$totalFeatures Aktif)",
                        subtitle = "Setiap fitur dijelaskan fungsi dan lokasi menunya agar sangat mudah dipahami."
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari fitur AI (mis: KTP, WA, Tema, Fraud, Suara...)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_ai_perm_search")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val enabledCount = draftIds.size
                        val hiddenCount = totalFeatures - enabledCount
                        AiFeatureFilterMode.entries.forEach { mode ->
                            val countSuffix = when (mode) {
                                AiFeatureFilterMode.ALL -> "($totalFeatures)"
                                AiFeatureFilterMode.ENABLED -> "($enabledCount)"
                                AiFeatureFilterMode.HIDDEN -> "($hiddenCount)"
                            }
                            FilterChip(
                                selected = filterMode == mode,
                                onClick = { filterMode = mode },
                                label = { Text("${mode.label} $countSuffix", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // 5 Categorized Accordion Cards
            AiFeatureCategory.entries.forEach { category ->
                val allInCat = AiManagedFeature.byCategory(category)
                val q = searchQuery.trim().lowercase()
                val visibleInCat = allInCat.filter { f ->
                    val matchesQuery = q.isBlank() ||
                        f.title.lowercase().contains(q) ||
                        f.description.lowercase().contains(q) ||
                        f.menuLocation.lowercase().contains(q) ||
                        f.tier.labelId.lowercase().contains(q)
                    val isOn = draftIds.contains(f.id)
                    val matchesFilter = when (filterMode) {
                        AiFeatureFilterMode.ALL -> true
                        AiFeatureFilterMode.ENABLED -> isOn
                        AiFeatureFilterMode.HIDDEN -> !isOn
                    }
                    matchesQuery && matchesFilter
                }

                if (visibleInCat.isNotEmpty()) {
                    item(key = "ai_cat_${category.id}") {
                        val catEnabledCount = allInCat.count { draftIds.contains(it.id) }
                        val isExpanded = q.isNotBlank() || expandedCategories.contains(category)
                        AiFeatureCategoryCard(
                            category = category,
                            features = visibleInCat,
                            totalInCategory = allInCat.size,
                            enabledInCategory = catEnabledCount,
                            expanded = isExpanded,
                            draftIds = draftIds,
                            onToggleExpand = {
                                expandedCategories = if (expandedCategories.contains(category)) {
                                    expandedCategories - category
                                } else {
                                    expandedCategories + category
                                }
                            },
                            onToggleCategoryAll = { enableAll ->
                                val catIds = allInCat.map { it.id }.toSet()
                                draftIds = if (enableAll) draftIds + catIds else draftIds - catIds
                            },
                            onToggleFeature = { feature, checked ->
                                draftIds = if (checked) draftIds + feature.id else draftIds - feature.id
                            }
                        )
                    }
                }
            }

            // Prominent Save Card
            if (licenses.isNotEmpty()) {
                item(key = "ai_perm_save_bar") {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (hasChanges) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        border = BorderStroke(
                            width = if (hasChanges) 1.5.dp else 1.dp,
                            color = if (hasChanges) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (isBulkMode) {
                                    "Terapkan Massal ke $activeLicensesCount Super User Aktif"
                                } else {
                                    "Simpan Izin untuk ${targetLicense?.displayName?.ifBlank { targetLicense.email } ?: "-"}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isBulkMode) {
                                    "Total terpilih: ${draftIds.size}/$totalFeatures fitur AI. Semua Super User aktif akan langsung mengikuti pengaturan ini."
                                } else if (!hasChanges) {
                                    "Semua perubahan sudah tersimpan di Cloud (${draftIds.size}/$totalFeatures fitur AI aktif)."
                                } else {
                                    "Perubahan: +$addedCount dibuka, -$removedCount disembunyikan -> Total ${draftIds.size}/$totalFeatures fitur AI aktif."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!isBulkMode && hasChanges) {
                                    OutlinedButton(
                                        onClick = { draftIds = baselineIds },
                                        enabled = !isMutating,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("sa_ai_perm_reset_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reset")
                                    }
                                }
                                Button(
                                    onClick = {
                                        val sortedList = AiManagedFeature.sanitizeIds(draftIds)
                                        if (isBulkMode) {
                                            onBulkUpdateSuperUserAiFeatures(sortedList, true) {}
                                        } else if (targetLicense != null) {
                                            onUpdateSuperUserAiFeatures(targetLicense, sortedList) {}
                                        }
                                    },
                                    enabled = !isMutating && (isBulkMode && activeLicensesCount > 0 || !isBulkMode && hasChanges && targetLicense != null),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sa_ai_perm_save_button")
                                ) {
                                    if (isMutating) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Menyimpan...")
                                    } else {
                                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (isBulkMode) "Terapkan ke $activeLicensesCount Akun" else "Simpan Izin ke Cloud",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiStudioModePill(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    badge: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(5.dp))
            Surface(
                color = if (selected) Color.White.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun AiMiniHeroStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.16f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StepSectionHeader(
    stepNumber: String,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TargetUserSelectorChip(
    selected: Boolean,
    title: String,
    subtitle: String,
    isActiveStatus: Boolean,
    isBulk: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isBulk) Icons.Rounded.Groups else Icons.Rounded.Person,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    if (!isBulk) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isActiveStatus) LedgerTokens.InflowGreen else LedgerTokens.OutflowRed)
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PresetOptionCard(
    preset: AiAccessPreset,
    isExactMatch: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (preset) {
        AiAccessPreset.LOCKED -> MaterialTheme.colorScheme.outline
        AiAccessPreset.STARTER -> LedgerTokens.InflowGreen
        AiAccessPreset.BUSINESS_PRO -> MaterialTheme.colorScheme.primary
        AiAccessPreset.FULL_VIP -> MaterialTheme.colorScheme.tertiary
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isExactMatch) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isExactMatch) 1.5.dp else 1.dp,
            color = if (isExactMatch) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.testTag("sa_ai_preset_${preset.id.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isExactMatch) accent else MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = accent.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = preset.badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = preset.description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AiFeatureCategoryCard(
    category: AiFeatureCategory,
    features: List<AiManagedFeature>,
    totalInCategory: Int,
    enabledInCategory: Int,
    expanded: Boolean,
    draftIds: Set<String>,
    onToggleExpand: () -> Unit,
    onToggleCategoryAll: (Boolean) -> Unit,
    onToggleFeature: (AiManagedFeature, Boolean) -> Unit
) {
    val icon = when (category) {
        AiFeatureCategory.BUSINESS -> Icons.Rounded.Insights
        AiFeatureCategory.AUTOMATION -> Icons.Rounded.DocumentScanner
        AiFeatureCategory.PRODUCTIVITY -> Icons.Rounded.Bolt
        AiFeatureCategory.STUDIO_UX -> Icons.Rounded.Palette
        AiFeatureCategory.PERFORMANCE -> Icons.Rounded.Speed
    }
    val allOn = enabledInCategory == totalInCategory

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(
            1.dp,
            if (enabledInCategory > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = category.titleId,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = category.subtitleId,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = if (enabledInCategory > 0) {
                        LedgerTokens.InflowGreen.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "$enabledInCategory/$totalInCategory",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (enabledInCategory > 0) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Tutup kategori" else "Buka kategori",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { onToggleCategoryAll(!allOn) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (allOn) "Matikan Semua di Kategori Ini" else "Aktifkan Semua di Kategori Ini",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    features.forEachIndexed { idx, feature ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                        val checked = draftIds.contains(feature.id)
                        val tierColor = when (feature.tier) {
                            AiFeatureTier.HARIAN -> LedgerTokens.InflowGreen
                            AiFeatureTier.BISNIS -> MaterialTheme.colorScheme.primary
                            AiFeatureTier.PRO_VIP -> MaterialTheme.colorScheme.tertiary
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleFeature(feature, !checked) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = feature.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MiniFeatureBadge(
                                        text = feature.menuLocation,
                                        container = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        content = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    MiniFeatureBadge(
                                        text = feature.tier.labelId,
                                        container = tierColor.copy(alpha = 0.14f),
                                        content = tierColor
                                    )
                                    MiniFeatureBadge(
                                        text = if (checked) "Diizinkan" else "Sembunyi",
                                        container = if (checked) LedgerTokens.InflowGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                                        content = if (checked) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = feature.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = checked,
                                onCheckedChange = { onToggleFeature(feature, it) },
                                modifier = Modifier.testTag("sa_ai_toggle_${feature.id.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniFeatureBadge(text: String, container: Color, content: Color) {
    Surface(
        color = container,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
