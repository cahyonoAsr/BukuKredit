package com.bukukredit.bukukredit.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.preferences.AppAppearancePreferences
import com.bukukredit.bukukredit.data.preferences.CuratedThemePackages
import com.bukukredit.bukukredit.data.preferences.GestureScrollPresetManager
import com.bukukredit.bukukredit.data.preferences.ThemePackage
import com.bukukredit.bukukredit.data.preferences.ThemePackageLibraryState
import com.bukukredit.bukukredit.data.preferences.ThemePackageManager
import com.bukukredit.bukukredit.service.AppSoundPreferences
import com.bukukredit.bukukredit.service.BusinessAiResult
import com.bukukredit.bukukredit.service.GeminiUxStudioAiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Unified one-click "Paket Tema" settings section.
 * Bundles all visual settings (backdrop blur/glass, floating surfaces, floating shapes,
 * automatic floating vs docked bottom navigation bar, color palettes, top boundary, icons,
 * animations, and sound) into single-click Theme Packages.
 *
 * - Built-in "Terang (Sistem Otomatis)" and "Gelap (Sistem Otomatis)" are permanent and cannot be deleted.
 * - All 28 curated extra packages and any user-imported packages can be permanently deleted individually
 *   or cleared all at once.
 */
@Composable
fun ThemePackageSettingsSection(
    libraryState: ThemePackageLibraryState,
    currentAppearance: AppAppearancePreferences = AppAppearancePreferences(),
    currentSound: AppSoundPreferences = AppSoundPreferences(),
    isGestureAiActive: Boolean = false,
    onInstallPackage: (ThemePackage) -> Unit,
    onUninstallPackage: (ThemePackage) -> Unit,
    onDeleteAllNonBuiltInPackages: () -> Unit = {},
    onImportAndInstallPackage: (ThemePackage) -> Unit,
    onRestoreBuiltInPackages: () -> Unit = {},
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingExportPackage by remember { mutableStateOf<ThemePackage?>(null) }
    var confirmUninstallPackage by remember { mutableStateOf<ThemePackage?>(null) }
    var confirmDeleteAllOthers by remember { mutableStateOf(false) }

    // AI Prompt Theme Package Builder state (di dalam dropdown Paket Tema)
    var aiThemePrompt by remember { mutableStateOf("") }
    var autoApplyAiTheme by remember { mutableStateOf(true) }
    var isGeneratingAiTheme by remember { mutableStateOf(false) }
    var lastGeneratedAiPackage by remember { mutableStateOf<ThemePackage?>(null) }
    var aiThemeError by remember { mutableStateOf<String?>(null) }

    // SAF zero-permission export (.bktheme.json)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val pkg = pendingExportPackage
        pendingExportPackage = null
        if (uri == null || pkg == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = ThemePackageManager.exportToJson(pkg)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Tidak dapat membuka tujuan file ekspor.")
                }
            }
            if (result.isSuccess) {
                onMessage("Paket tema \"${pkg.name}\" berhasil diekspor keluar aplikasi")
            } else {
                onMessage("Gagal mengekspor paket tema: ${result.exceptionOrNull()?.message ?: "kesalahan berkas"}")
            }
        }
    }

    // SAF zero-permission import (.bktheme.json) -> validate & immediately install/apply
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("File paket tema tidak dapat dibaca.")
                    ThemePackageManager.importFromJson(raw).getOrThrow()
                }
            }
            parsed.onSuccess { importedPkg ->
                onImportAndInstallPackage(importedPkg)
            }.onFailure { err ->
                onMessage("Impor gagal: ${err.message ?: "format paket tema tidak valid"}")
            }
        }
    }

    val activeTitle = libraryState.activePackage?.name ?: "Tema AI"
    var selectedFilter by remember { mutableStateOf(ThemePackageFilter.SEMUA) }

    val hasExtraPackages = remember(libraryState.packages) {
        libraryState.packages.any { !it.isBuiltIn }
    }
    val hasImportedOnly = remember(libraryState.packages) {
        libraryState.packages.any { !it.isBuiltIn && it.id !in CuratedThemePackages.EXTRA_PACKAGE_IDS }
    }
    val availableFilters = remember(hasExtraPackages, hasImportedOnly) {
        if (!hasExtraPackages) {
            listOf(ThemePackageFilter.SEMUA, ThemePackageFilter.TERANG, ThemePackageFilter.GELAP)
        } else {
            ThemePackageFilter.entries.filter { filter ->
                filter != ThemePackageFilter.IMPOR || hasImportedOnly
            }
        }
    }
    val effectiveFilter = if (selectedFilter in availableFilters) selectedFilter else ThemePackageFilter.SEMUA

    val filteredPackages = remember(libraryState.packages, effectiveFilter) {
        when (effectiveFilter) {
            ThemePackageFilter.SEMUA -> libraryState.packages
            ThemePackageFilter.BAWAAN -> libraryState.packages.filter { it.isBuiltIn }
            ThemePackageFilter.TERANG -> libraryState.packages.filter { !it.previewIsDark }
            ThemePackageFilter.GELAP -> libraryState.packages.filter { it.previewIsDark }
            ThemePackageFilter.GAYA_OS -> libraryState.packages.filter { pkg ->
                pkg.id.startsWith("curated_ios_") ||
                    pkg.id.startsWith("curated_oneui_") ||
                    pkg.id.startsWith("curated_hyperos_") ||
                    pkg.id.startsWith("curated_pixelos_")
            }
            ThemePackageFilter.KACA_BENING -> libraryState.packages.filter { pkg ->
                pkg.id.startsWith("curated_trans_") ||
                    pkg.id.startsWith("curated_liquid_")
            }
            ThemePackageFilter.KACA_BLUR -> libraryState.packages.filter { pkg ->
                pkg.id.startsWith("curated_trans_") ||
                    pkg.id.startsWith("curated_liquid_") ||
                    pkg.id.startsWith("curated_kaca_bening_") ||
                    pkg.id.startsWith("curated_blur_halus_") ||
                    pkg.id.startsWith("curated_pelangi_") ||
                    pkg.id.startsWith("curated_putih_susu_")
            }
            ThemePackageFilter.ALAM_BUNGA -> libraryState.packages.filter { pkg ->
                pkg.id.startsWith("curated_hijau_daun_") ||
                    pkg.id.startsWith("curated_apel_merah_") ||
                    pkg.id.startsWith("curated_mawar_") ||
                    pkg.id.startsWith("curated_bunga_tulip_")
            }
            ThemePackageFilter.IMPOR -> libraryState.packages.filter { pkg ->
                !pkg.isBuiltIn && pkg.id !in CuratedThemePackages.EXTRA_PACKAGE_IDS
            }
        }
    }

    CollapsibleSettingsDropdownCard(
        title = "Paket Tema",
        subtitle = "Aktif: $activeTitle • ${libraryState.packages.size} paket siap 1 klik",
        icon = Icons.Rounded.Palette,
        badgeText = activeTitle,
        headerTestTag = "settings_dropdown_theme_packages"
    ) {
        val showNewAiFeatures = LocalAiFeatureAccess.current.isEnabled(
            com.bukukredit.bukukredit.data.model.AiManagedFeature.AI_THEME_PACKAGE_CREATOR
        )
        Text(
            text = if (showNewAiFeatures) {
                "Semua tampilan mengambang, latar belakang blur & kaca, bentuk kartu, palet warna, animasi, dan dok otomatis tergabung dalam 1 klik. Anda juga bisa membuat paket tema kustom langsung memakai Prompt AI di bawah ini."
            } else {
                "Semua tampilan mengambang, latar belakang blur & kaca, bentuk kartu, palet warna, animasi, dan dok otomatis tergabung dalam 1 klik."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // === PRESET SPESIAL PERMANEN & DEFAULT: "TEMA AI" (AUTO-HARDWARE + SINERGI GESTUR AI) ===
        val liveHardwareTelemetry = remember(libraryState.activePackageId, isGestureAiActive) {
            GestureScrollPresetManager.detectLiveHardwareTelemetry(context)
        }
        val isTemaAiActive = libraryState.activePackageId == ThemePackageManager.ID_TEMA_AI
        val isFullAiSynergy = isTemaAiActive && isGestureAiActive
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isTemaAiActive) {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
            },
            border = BorderStroke(
                width = if (isTemaAiActive) 1.6.dp else 1.dp,
                color = if (isTemaAiActive) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_special_tema_ai_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Tema AI Spesial",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Tema AI (Default • Auto-Hardware Maksimal)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Hardware Terdeteksi: ${liveHardwareTelemetry.hardwareSummary}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Spesial • Permanen",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                Text(
                    text = "Preset spesial permanen (tidak bisa dihapus) yang mengatur seluruh tampilan, animasi 120Hz, dan beban GPU secara otomatis ke performa tertinggi, paling lancar, halus & mulus sesuai kemampuan maksimal hardware perangkat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isFullAiSynergy) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_ai_synergy_status_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = if (isFullAiSynergy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isFullAiSynergy) {
                                "Sinergi Maksimal Aktif: Tema AI × Gestur AI tersinkron penuh di puncak Hz hardware"
                            } else {
                                "Optimalisasi Sinergi: aktifkan bersama Gestur AI untuk performa paling mulus maksimal"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isFullAiSynergy) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                Button(
                    onClick = {
                        val calibratedTemaAi = ThemePackageManager.buildHardwareAdaptedTemaAiPackage(
                            context = context,
                            isGestureAiActive = isGestureAiActive,
                            basePreferences = currentAppearance
                        )
                        onInstallPackage(calibratedTemaAi)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("theme_activate_tema_ai_button")
                ) {
                    Icon(
                        imageVector = if (isTemaAiActive) Icons.Rounded.Refresh else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isTemaAiActive) {
                            "Tema AI Aktif • Kalibrasi Ulang Performa Hardware Maksimal"
                        } else {
                            "Aktifkan Tema AI (Otomatis Performa Maksimal Hardware)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // === BUAT PAKET TEMA DENGAN PROMPT AI (DI DALAM DROPDOWN PAKET TEMA) ===
        if (showNewAiFeatures) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("theme_package_ai_creator_box")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Buat Paket Tema AI",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Buat Paket Tema Baru dengan AI",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ketik nuansa warna/gaya yang diinginkan, AI merakit paket tema lengkap & siap langsung diterapkan.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Kaca iOS biru cerah minimalis",
                        "Mewah hitam AMOLED aksen emas",
                        "Hijau bisnis bersih elegan terang",
                        "Kertas sepia hangat nyaman mata",
                        "Neon cyber futuristik gelap"
                    ).forEach { sample ->
                        FilterChip(
                            selected = aiThemePrompt == sample,
                            onClick = {
                                aiThemePrompt = sample
                                aiThemeError = null
                            },
                            label = { Text(sample, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                        )
                    }
                }

                OutlinedTextField(
                    value = aiThemePrompt,
                    onValueChange = {
                        aiThemePrompt = it
                        aiThemeError = null
                    },
                    label = { Text("Prompt Paket Tema AI") },
                    placeholder = { Text("Misal: tema kaca biru laut segar, huruf rapi, tombol agak besar") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_package_ai_prompt_input")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = autoApplyAiTheme,
                        onCheckedChange = { autoApplyAiTheme = it },
                        modifier = Modifier.testTag("theme_package_ai_auto_apply_checkbox")
                    )
                    Text(
                        text = "Simpan ke Paket Tema & langsung terapkan otomatis",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        isGeneratingAiTheme = true
                        aiThemeError = null
                        scope.launch {
                            when (
                                val res = GeminiUxStudioAiService.generateFullThemePackageFromPrompt(
                                    promptText = aiThemePrompt,
                                    baseAppearance = currentAppearance,
                                    baseSound = currentSound
                                )
                            ) {
                                is BusinessAiResult.Success -> {
                                    val generatedPkg = res.data
                                    lastGeneratedAiPackage = generatedPkg
                                    if (autoApplyAiTheme) {
                                        onImportAndInstallPackage(generatedPkg)
                                    } else {
                                        onMessage("Paket tema \"${generatedPkg.name}\" siap! Ketuk Terapkan di bawah.")
                                    }
                                }
                                is BusinessAiResult.Error -> {
                                    aiThemeError = res.message
                                }
                            }
                            isGeneratingAiTheme = false
                        }
                    },
                    enabled = !isGeneratingAiTheme && aiThemePrompt.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("theme_package_ai_generate_button")
                ) {
                    if (isGeneratingAiTheme) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Merakit Paket Tema AI...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (autoApplyAiTheme) "Buat & Langsung Terapkan (AI)" else "Buat Pratinjau Paket Tema (AI)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                aiThemeError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                lastGeneratedAiPackage?.let { genPkg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(genPkg.previewPrimaryHex))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(genPkg.previewSurfaceHex))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = genPkg.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${genPkg.appearance.themeMode.labelId} • ${genPkg.appearance.colorPalette.labelId} • ${genPkg.appearance.fontChoice.labelId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = genPkg.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val isAlreadyActive = libraryState.activePackageId == genPkg.id
                            FilledTonalButton(
                                onClick = { onImportAndInstallPackage(genPkg) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("theme_package_ai_apply_generated_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isAlreadyActive) "Aktif Terpasang (Terapkan Ulang)" else "Simpan & Terapkan Paket Ini")
                            }
                        }
                    }
                }
            }
        }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            availableFilters.forEach { filter ->
                FilterChip(
                    selected = effectiveFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label, maxLines = 1) },
                    modifier = Modifier.testTag("theme_filter_${filter.name.lowercase()}")
                )
            }
        }

        if (filteredPackages.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Tidak ada paket di kategori \"${effectiveFilter.label}\"",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Pilih kategori lain atau impor file paket tema (.bktheme.json).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredPackages.forEach { pkg ->
                    val isInstalledActive = pkg.id == libraryState.activePackageId
                    ThemePackageCard(
                        pkg = pkg,
                        isActive = isInstalledActive,
                        onInstall = { onInstallPackage(pkg) },
                        onRequestUninstall = {
                            if (!pkg.isBuiltIn) {
                                confirmUninstallPackage = pkg
                            }
                        },
                        onExport = {
                            pendingExportPackage = pkg
                            exportLauncher.launch(ThemePackageManager.suggestedExportFileName(pkg))
                        }
                    )
                }
            }
        }

        // Import & Bulk Permanent Delete actions
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("import_theme_package_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Impor Paket Tema",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Impor & Pasang Paket Tema", maxLines = 1)
            }

            if (libraryState.removablePackageCount > 0) {
                OutlinedButton(
                    onClick = { confirmDeleteAllOthers = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_all_non_builtin_themes_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = "Hapus Permanen Selain Bawaan",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Hapus Permanen Selain Bawaan (${libraryState.removablePackageCount})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    val uninstallTarget = confirmUninstallPackage
    if (uninstallTarget != null && !uninstallTarget.isBuiltIn) {
        AlertDialog(
            onDismissRequest = { confirmUninstallPackage = null },
            title = { Text("Hapus Permanen Paket Tema?") },
            text = {
                Text(
                    if (uninstallTarget.id == libraryState.activePackageId) {
                        "Paket tema \"${uninstallTarget.name}\" akan dihapus permanen dari aplikasi dan tidak dapat dipulihkan. Tampilan akan otomatis kembali ke tema bawaan."
                    } else {
                        "Paket tema \"${uninstallTarget.name}\" akan dihapus permanen dari aplikasi dan tidak dapat dipulihkan. Ekspor terlebih dahulu jika ingin menyimpannya."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmUninstallPackage = null
                        onUninstallPackage(uninstallTarget)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_uninstall_theme_button")
                ) {
                    Text("Hapus Permanen")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmUninstallPackage = null }) {
                    Text("Batal")
                }
            }
        )
    }

    if (confirmDeleteAllOthers) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAllOthers = false },
            title = { Text("Hapus Permanen Semua Tema Lain?") },
            text = {
                Text(
                    "${libraryState.removablePackageCount} paket tema selain Tema AI, Terang & Gelap bawaan akan dihapus secara permanen dari aplikasi dan tidak dapat dipulihkan. Hanya paket tema bawaan permanen yang akan tersisa."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteAllOthers = false
                        onDeleteAllNonBuiltInPackages()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_all_non_builtin_themes_button")
                ) {
                    Text("Hapus Permanen")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAllOthers = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ThemePackageCard(
    pkg: ThemePackage,
    isActive: Boolean,
    onInstall: () -> Unit,
    onRequestUninstall: () -> Unit,
    onExport: () -> Unit
) {
    val previewSurface = Color(pkg.previewSurfaceHex)
    val previewAccent = Color(pkg.previewPrimaryHex)
    val previewCardColor = if (pkg.previewIsDark) Color(0xFF1A252A) else Color.White
    val previewTextColor = if (pkg.previewIsDark) Color(0xFFE6F1EF) else Color(0xFF14211D)
    val isAutoFloatingDock = pkg.appearance.isAutoFloatingNavDock
    val isCuratedExtra = !pkg.isBuiltIn && pkg.id in CuratedThemePackages.EXTRA_PACKAGE_IDS

    val borderStroke = if (isActive) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme_package_card_${pkg.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Compact visual theme swatch preview (surface + floating card + floating vs docked bottom bar)
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(previewSurface)
                        .border(
                            width = 1.dp,
                            color = previewAccent.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(
                            start = if (isAutoFloatingDock) 6.dp else 0.dp,
                            end = if (isAutoFloatingDock) 6.dp else 0.dp,
                            top = 6.dp,
                            bottom = if (isAutoFloatingDock) 6.dp else 0.dp
                        )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (isAutoFloatingDock) 0.dp else 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 22.dp, height = 5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(previewTextColor.copy(alpha = 0.72f))
                            )
                            Icon(
                                imageVector = if (pkg.previewIsDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                contentDescription = null,
                                tint = previewAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (isAutoFloatingDock) 0.dp else 6.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(previewCardColor)
                                .border(0.7.dp, previewAccent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        )
                        Spacer(modifier = Modifier.height(if (isAutoFloatingDock) 6.dp else 10.dp))
                        // Mini bottom nav preview reflecting Tahap 3 auto-floating vs docked geometry
                        val miniDockShape = if (isAutoFloatingDock) {
                            RoundedCornerShape(99.dp)
                        } else if (pkg.appearance.navDockCurved) {
                            RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                        } else {
                            RoundedCornerShape(0.dp)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(11.dp)
                                .clip(miniDockShape)
                                .background(previewCardColor)
                                .border(0.7.dp, previewAccent.copy(alpha = 0.40f), miniDockShape),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .size(width = 16.dp, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(previewAccent)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = pkg.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (isActive) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                } else if (pkg.isBuiltIn) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                                Text(
                                    text = when {
                                        isActive && pkg.id == ThemePackageManager.ID_TEMA_AI -> "AI Default"
                                        isActive -> "Terpasang"
                                        pkg.id == ThemePackageManager.ID_TEMA_AI -> "AI • Permanen"
                                        pkg.isBuiltIn -> "Bawaan"
                                        isCuratedExtra -> "Paket"
                                        else -> "Impor"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                    Text(
                        text = pkg.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Compact badges showing Tahap 3 dock auto-behavior & Tahap 7 floating shape
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = if (isAutoFloatingDock) "Dok Mengambang" else "Dok Menempel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = pkg.appearance.floatingSurfaceShape.labelId,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isActive) {
                    if (pkg.isBuiltIn) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("builtin_permanent_badge_${pkg.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Bawaan Permanen",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Aktif • Bawaan Permanen",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onRequestUninstall,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("uninstall_theme_${pkg.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = "Hapus permanen ${pkg.name}",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hapus Permanen", maxLines = 1)
                        }
                    }
                } else {
                    Button(
                        onClick = onInstall,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("install_theme_${pkg.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Pasang ${pkg.name}",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pasang", maxLines = 1)
                    }

                    if (!pkg.isBuiltIn) {
                        FilledTonalIconButton(
                            onClick = onRequestUninstall,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("uninstall_theme_${pkg.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = "Hapus permanen ${pkg.name}",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onExport,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("export_theme_${pkg.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = "Ekspor ${pkg.name}",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ekspor", maxLines = 1)
                }
            }
        }
    }
}

private enum class ThemePackageFilter(val label: String) {
    SEMUA("Semua"),
    KACA_BENING("Kaca Bening"),
    BAWAAN("Bawaan"),
    TERANG("Terang"),
    GELAP("Gelap"),
    GAYA_OS("Gaya OS"),
    KACA_BLUR("Kaca & Blur"),
    ALAM_BUNGA("Alam & Bunga"),
    IMPOR("AI & Impor")
}
