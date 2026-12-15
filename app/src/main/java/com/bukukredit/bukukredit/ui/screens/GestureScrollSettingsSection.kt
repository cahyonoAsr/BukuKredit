package com.bukukredit.bukukredit.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.preferences.FramePacingMode
import com.bukukredit.bukukredit.data.preferences.GesturePresetCategory
import com.bukukredit.bukukredit.data.preferences.GestureScrollLibraryState
import com.bukukredit.bukukredit.data.preferences.GestureScrollPreferences
import com.bukukredit.bukukredit.data.preferences.GestureScrollPreset
import com.bukukredit.bukukredit.data.preferences.GestureScrollPresetManager
import com.bukukredit.bukukredit.data.preferences.ScreenRefreshRateMode
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Unified Account Settings Hub for Deep Gesture, Scroll, Screen Refresh, Conflict Resolution,
 * and Bottom Navigation Tap/Swipe physics.
 *
 * - Combines all 5 advanced engineering domains into one unified section & named presets.
 * - Includes 50 100%-unique presets:
 *   - #1 "Gestur Standart" (`isBuiltIn = true`) is permanent and cannot be deleted.
 *   - #2–#50 (49 curated presets) and any user-saved/imported presets can be exported (.bkgesture.json)
 *     and deleted individually or cleared all at once.
 */
@Composable
fun GestureScrollSettingsSection(
    libraryState: GestureScrollLibraryState,
    isTemaAiActive: Boolean = false,
    onApplyPreset: (GestureScrollPreset) -> Unit,
    onUpdateLiveConfig: (GestureScrollPreferences) -> Unit,
    onSaveNamedPreset: (name: String, subtitle: String, category: GesturePresetCategory, config: GestureScrollPreferences) -> Unit,
    onImportAndApplyPreset: (GestureScrollPreset) -> Unit,
    onDeletePreset: (GestureScrollPreset) -> Unit,
    onDeleteAllNonBuiltInPresets: () -> Unit,
    onRestoreCuratedPresets: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeConfig = libraryState.activeConfig
    val activePreset = remember(libraryState.presets, libraryState.activePresetId) {
        libraryState.presets.firstOrNull { it.id == libraryState.activePresetId }
    }

    var selectedCategoryFilter by remember { mutableStateOf<GesturePresetCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var visiblePresetCount by remember(selectedCategoryFilter, searchQuery) { mutableIntStateOf(10) }

    // Deep tuning accordion section states (1..5)
    var showDeepTuningHub by remember { mutableStateOf(false) }
    var expandedDomainIndex by remember { mutableIntStateOf(1) }

    // Dialog states
    var pendingExportPreset by remember { mutableStateOf<GestureScrollPreset?>(null) }
    var confirmDeleteTarget by remember { mutableStateOf<GestureScrollPreset?>(null) }
    var confirmDeleteAllNonStandard by remember { mutableStateOf(false) }
    var showSaveCustomPresetDialog by remember { mutableStateOf(false) }

    // SAF zero-permission export (.bkgesture.json)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val preset = pendingExportPreset
        pendingExportPreset = null
        if (uri == null || preset == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val jsonString = GestureScrollPresetManager.exportToJson(preset)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonString.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Tidak dapat membuka berkas tujuan")
                }
            }
            result.onSuccess {
                onMessage("Preset \"${preset.name}\" berhasil diekspor (.bkgesture.json)")
            }.onFailure { err ->
                onMessage("Gagal mengekspor preset: ${err.localizedMessage ?: "Kesalahan I/O"}")
            }
        }
    }

    // SAF zero-permission import (.bkgesture.json)
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Berkas tidak dapat dibaca")
                    GestureScrollPresetManager.importFromJson(raw).getOrThrow()
                }
            }
            parsed.onSuccess { importedPreset ->
                onImportAndApplyPreset(importedPreset)
            }.onFailure { err ->
                onMessage(err.localizedMessage ?: "Format berkas preset gestur tidak valid")
            }
        }
    }

    val filteredPresets = remember(libraryState.presets, selectedCategoryFilter, searchQuery) {
        val q = searchQuery.trim()
        libraryState.presets.filter { preset ->
            val matchesCategory = selectedCategoryFilter == null || preset.category == selectedCategoryFilter
            val matchesSearch = q.isBlank() ||
                preset.name.contains(q, ignoreCase = true) ||
                preset.description.contains(q, ignoreCase = true) ||
                preset.category.labelId.contains(q, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    val removableCount = libraryState.removablePresetCount
    val activeBadgeLabel = activePreset?.name ?: "Kustom Aktif"

    CollapsibleSettingsDropdownCard(
        title = "Gestur, Scroll & Refresh Layar Mendalam",
        subtitle = "Preset Aktif: $activeBadgeLabel • ${activeConfig.refreshRateMode.shortBadgeLabel()} • ${libraryState.presets.size} Preset Unik",
        icon = Icons.Rounded.Swipe,
        iconTint = MaterialTheme.colorScheme.primary,
        badgeText = "${libraryState.presets.size} Preset",
        badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
        badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        headerTestTag = "settings_dropdown_gesture_scroll_engine",
        modifier = Modifier.testTag("gesture_scroll_settings_section")
    ) {
        Text(
            text = "Pengaturan khusus tingkat lanjut untuk kelancaran, kestabilan, dan transisi layar. Menggabungkan Refresh Layar, Scroll Vertikal, Gestur Layar, Resolusi Konflik Scroll-Gestur, serta Navigasi Ketuk & Geser Bawah menjadi satu sistem preset yang dapat diekspor dan dihapus.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Active Preset Live Telemetry Summary Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gesture_active_preset_banner")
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
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = activePreset?.name ?: "Konfigurasi Kustom (Belum Disimpan)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = activePreset?.description
                                ?: "Hasil gabungan pengaturan mendalam dari 5 modul kelancaran & transisi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (activePreset?.isBuiltIn == true ||
                        (activePreset != null && GestureScrollPresetManager.isPermanentBuiltIn(activePreset.id))
                    ) {
                        val isAiSpecial = activePreset.id == GestureScrollPresetManager.ID_GESTUR_AI
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isAiSpecial) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isAiSpecial) Icons.Rounded.Speed else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (isAiSpecial) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (isAiSpecial) "AI Spesial • Permanen" else "Standart • Permanen",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAiSpecial) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    }
                                )
                            }
                        }
                    }
                }

                // Live 5-Domain Telemetry Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TelemetryBadgeChip("Refresh: ${activeConfig.refreshRateMode.shortBadgeLabel()} (${activeConfig.framePacingMode.labelId.substringBefore(" ")})")
                    TelemetryBadgeChip("Scroll: Friksi ${formatFloat2(activeConfig.scrollFrictionMultiplier)}x • Boost ${formatFloat2(activeConfig.scrollVelocityBoost)}x")
                    TelemetryBadgeChip("Gestur: Snap ${activeConfig.swipeSnapStiffness.toInt()} • Damping ${formatFloat2(activeConfig.swipeDampingRatio)}")
                    TelemetryBadgeChip("Konflik: Sudut ${formatFloat1(activeConfig.directionalAngleRatio)}x • Shield ${activeConfig.horizontalSettleShieldMs}ms")
                    TelemetryBadgeChip(
                        if (activeConfig.instantTapZeroDelay) {
                            "Nav Bawah: Ketuk 0ms • Bloom ${activeConfig.tapBloomDurationMs}ms"
                        } else {
                            "Nav Bawah: Standar • Bloom ${activeConfig.tapBloomDurationMs}ms"
                        }
                    )
                }

                // Quick Action Row: Save Combined Preset / Export Active / Import
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showSaveCustomPresetDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("gesture_save_combined_preset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Simpan Preset",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            val exportTarget = activePreset ?: GestureScrollPreset(
                                id = "custom_export_${System.currentTimeMillis()}",
                                name = "Preset Kustom BukuKredit",
                                description = "Ekspor gabungan 5 pengaturan mendalam gestur & scroll",
                                category = GesturePresetCategory.KUSTOM,
                                isBuiltIn = false,
                                config = activeConfig
                            )
                            pendingExportPreset = exportTarget
                            exportLauncher.launch(
                                GestureScrollPresetManager.suggestedExportFileName(exportTarget)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("gesture_export_active_preset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Ekspor Aktif",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("gesture_import_preset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Impor",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Special Permanent & Default Hardware-Adaptive "Gestur AI" Hero Card
        val liveHardwareTelemetry = remember(libraryState.activePresetId, libraryState.activeConfig, isTemaAiActive) {
            GestureScrollPresetManager.detectLiveHardwareTelemetry(context)
        }
        val isGesturAiActive = libraryState.activePresetId == GestureScrollPresetManager.ID_GESTUR_AI
        val isFullAiSynergy = isGesturAiActive && isTemaAiActive
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isGesturAiActive) {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f)
            },
            border = BorderStroke(
                width = if (isGesturAiActive) 1.6.dp else 1.dp,
                color = if (isGesturAiActive) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gesture_special_ai_preset_card")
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
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "Gestur AI (Default • Auto-Hardware Maksimal)",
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
                    text = "Mengubah dan menyempurnakan seluruh pengaturan Refresh Layar, Scroll Atas-Bawah, Gestur Layar 1:1, Anti-Konflik, dan Ketuk/Geser Bawah secara otomatis ke performa tertinggi, paling lancar, halus & mulus sesuai kemampuan maksimal hardware perangkat Anda.",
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
                        .testTag("gesture_ai_synergy_status_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isFullAiSynergy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isFullAiSynergy) {
                                "Sinergi Maksimal Aktif: Gestur AI × Tema AI membuka profil turbo VSYNC 0-jank"
                            } else {
                                "Tips Sinergi: aktifkan bersama Tema AI untuk kehalusan & responsivitas maksimal"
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
                        val calibratedAiPreset = GestureScrollPresetManager.buildHardwareAdaptedGesturAiPreset(
                            context = context,
                            temaAiSynergyActive = isTemaAiActive
                        )
                        onApplyPreset(calibratedAiPreset)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("gesture_activate_gestur_ai_button")
                ) {
                    Icon(
                        imageVector = if (isGesturAiActive) Icons.Rounded.Refresh else Icons.Rounded.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGesturAiActive) {
                            "Gestur AI Aktif • Kalibrasi Ulang Performa Hardware Maksimal"
                        } else {
                            "Aktifkan Gestur AI (Otomatis Performa Maksimal Hardware)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Toggle Button to Expand/Collapse the 5 Deep & Advanced Engineering Settings Modules
        Surface(
            onClick = { showDeepTuningHub = !showDeepTuningHub },
            shape = RoundedCornerShape(12.dp),
            color = if (showDeepTuningHub) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
            },
            border = BorderStroke(
                1.dp,
                if (showDeepTuningHub) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gesture_toggle_deep_tuning_hub")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Pengaturan Mendalam & Tingkat Lanjut (5 Modul Gabungan)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Refresh Layar • Scroll • Gestur Layar • Konflik Scroll-Gestur • Ketuk & Geser Bawah",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (showDeepTuningHub) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showDeepTuningHub) "Tutup Pengaturan Mendalam" else "Buka Pengaturan Mendalam",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // 5 Deep & Advanced Engineering Settings Modules
        AnimatedVisibility(visible = showDeepTuningHub) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shieldHorizontalDragFromTabSwipe(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Module Selector Tabs (1..5)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val domains = listOf(
                        1 to "1. Refresh Layar",
                        2 to "2. Scroll Mendalam",
                        3 to "3. Gestur Layar",
                        4 to "4. Konflik Scroll & Gestur",
                        5 to "5. Ketuk & Geser Bawah"
                    )
                    domains.forEach { (idx, title) ->
                        FilterChip(
                            selected = expandedDomainIndex == idx,
                            onClick = { expandedDomainIndex = idx },
                            label = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (expandedDomainIndex == idx) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("gesture_domain_tab_$idx")
                        )
                    }
                }

                when (expandedDomainIndex) {
                    1 -> DeepRefreshRateSettingsPanel(
                        config = activeConfig,
                        onUpdate = onUpdateLiveConfig
                    )
                    2 -> DeepScrollPhysicsSettingsPanel(
                        config = activeConfig,
                        onUpdate = onUpdateLiveConfig
                    )
                    3 -> DeepScreenGestureSettingsPanel(
                        config = activeConfig,
                        onUpdate = onUpdateLiveConfig
                    )
                    4 -> DeepScrollGestureConflictSettingsPanel(
                        config = activeConfig,
                        onUpdate = onUpdateLiveConfig
                    )
                    5 -> DeepBottomNavTapSwipeSettingsPanel(
                        config = activeConfig,
                        onUpdate = onUpdateLiveConfig
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showSaveCustomPresetDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("gesture_save_after_tuning_button")
                    ) {
                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gabungkan Jadi Preset Baru", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            onApplyPreset(GestureScrollPresetManager.GESTUR_STANDART)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("gesture_reset_to_standart_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset ke Standart")
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Presets Library Header & Bulk Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Daftar Preset Gestur & Scroll (${libraryState.presets.size} Preset Unik)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "\"Gestur AI\" (Spesial Otomatis Hardware) dan \"Gestur Standart\" bersifat permanen (tidak bisa dihapus). Preset lainnya dapat diekspor (.bkgesture.json) atau dihapus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Bulk Management Row: Restore Presets / Delete All Non-BuiltIn
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (removableCount > 0) {
                OutlinedButton(
                    onClick = { confirmDeleteAllNonStandard = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = LedgerTokens.OutflowRed
                    ),
                    border = BorderStroke(1.dp, LedgerTokens.OutflowRed.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("gesture_delete_all_non_standart_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Hapus Selain Permanen ($removableCount)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (libraryState.hasDeletedCuratedPresets || libraryState.presets.size < 51) {
                FilledTonalButton(
                    onClick = onRestoreCuratedPresets,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("gesture_restore_50_presets_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pulihkan Semua Preset",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Search & Category Filter Bar for the 50 Presets
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Cari dari ${libraryState.presets.size} preset (contoh: Standart, 120Hz, Konflik, Geser)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("gesture_preset_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedCategoryFilter == null,
                onClick = { selectedCategoryFilter = null },
                label = { Text("Semua (${libraryState.presets.size})") },
                modifier = Modifier.testTag("gesture_filter_all")
            )
            GesturePresetCategory.entries
                .filter { it != GesturePresetCategory.SEMUA }
                .forEach { cat ->
                    val count = libraryState.presets.count { it.category == cat }
                    if (count > 0) {
                        FilterChip(
                            selected = selectedCategoryFilter == cat,
                            onClick = {
                                selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                            },
                            label = { Text("${cat.labelId} ($count)") },
                            modifier = Modifier.testTag("gesture_filter_${cat.name.lowercase()}")
                        )
                    }
                }
        }

        // Paginated Preset Cards List
        val displayedPresets = remember(filteredPresets, visiblePresetCount) {
            filteredPresets.take(visiblePresetCount)
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            displayedPresets.forEachIndexed { idx, preset ->
                val isSelected = libraryState.activePresetId == preset.id
                GesturePresetItemCard(
                    indexNumber = idx + 1,
                    preset = preset,
                    isSelected = isSelected,
                    onActivate = { onApplyPreset(preset) },
                    onExport = {
                        pendingExportPreset = preset
                        exportLauncher.launch(
                            GestureScrollPresetManager.suggestedExportFileName(preset)
                        )
                    },
                    onDelete = if (preset.isBuiltIn || GestureScrollPresetManager.isPermanentBuiltIn(preset.id)) {
                        null
                    } else {
                        { confirmDeleteTarget = preset }
                    }
                )
            }
        }

        if (filteredPresets.size > visiblePresetCount) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        visiblePresetCount = (visiblePresetCount + 15).coerceAtMost(filteredPresets.size)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("gesture_load_more_presets_button")
                ) {
                    Text(
                        text = "Tampilkan Lebih Banyak (${displayedPresets.size}/${filteredPresets.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = { visiblePresetCount = filteredPresets.size },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("gesture_show_all_50_presets_button")
                ) {
                    Text(
                        text = "Buka Semua (${filteredPresets.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Confirmation Dialog: Delete Single Preset
    val deleteTarget = confirmDeleteTarget
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteTarget = null },
            title = { Text("Hapus Preset Gestur & Scroll?") },
            text = {
                Text(
                    "Preset \"${deleteTarget.name}\" akan dihapus dari daftar. " +
                        "Jika preset ini sedang aktif, aplikasi otomatis kembali ke \"Gestur AI\" (default)."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = deleteTarget
                        confirmDeleteTarget = null
                        onDeletePreset(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LedgerTokens.OutflowRed),
                    modifier = Modifier.testTag("gesture_confirm_delete_single_button")
                ) {
                    Text("Hapus Preset")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteTarget = null }) {
                    Text("Batal")
                }
            }
        )
    }

    // Confirmation Dialog: Delete All Non-BuiltIn Presets (leaving Gestur AI & Gestur Standart)
    if (confirmDeleteAllNonStandard) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAllNonStandard = false },
            title = { Text("Hapus Semua Selain Preset Permanen?") },
            text = {
                Text(
                    "Sebanyak $removableCount preset tambahan dan kustom akan dihapus sehingga hanya menyisakan " +
                        "\"Gestur AI\" dan \"Gestur Standart\" (keduanya permanen dan tidak bisa dihapus). " +
                        "Anda tetap dapat memulihkan seluruh preset kapan saja."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteAllNonStandard = false
                        onDeleteAllNonBuiltInPresets()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LedgerTokens.OutflowRed),
                    modifier = Modifier.testTag("gesture_confirm_delete_all_button")
                ) {
                    Text("Hapus Semua ($removableCount)")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAllNonStandard = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog: Combine & Save Current 5-Domain Settings as a New Named Preset
    if (showSaveCustomPresetDialog) {
        SaveCombinedGesturePresetDialog(
            currentConfig = activeConfig,
            existingPresetCount = libraryState.presets.size,
            onDismiss = { showSaveCustomPresetDialog = false },
            onSave = { name, subtitle, category ->
                showSaveCustomPresetDialog = false
                onSaveNamedPreset(name, subtitle, category, activeConfig)
            }
        )
    }
}

@Composable
private fun GesturePresetItemCard(
    indexNumber: Int,
    preset: GestureScrollPreset,
    isSelected: Boolean,
    onActivate: () -> Unit,
    onExport: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val cfg = preset.config
    val isPermanentProtected = preset.isBuiltIn || GestureScrollPresetManager.isPermanentBuiltIn(preset.id)
    val isSpecialAi = preset.id == GestureScrollPresetManager.ID_GESTUR_AI

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isSelected) 1.6.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gesture_preset_card_${preset.id}")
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
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        ) {
                            Text(
                                text = "#$indexNumber",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = preset.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                if (isPermanentProtected) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSpecialAi) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isSpecialAi) Icons.Rounded.Speed else Icons.Rounded.Lock,
                                contentDescription = "Preset Permanen",
                                tint = if (isSpecialAi) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isSpecialAi) "AI Spesial • Permanen" else "Permanen",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSpecialAi) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f)
                    ) {
                        Text(
                            text = preset.category.labelId,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Unique Physics Signature Strip (proves every preset has distinct parameters across the 5 domains)
            Text(
                text = "${cfg.refreshRateMode.shortBadgeLabel()} • Friksi ${formatFloat2(cfg.scrollFrictionMultiplier)}x • " +
                    "Boost ${formatFloat2(cfg.scrollVelocityBoost)}x • Fling ${cfg.maxFlingVelocityDpPerSec.toInt()}dp/s • " +
                    "Snap ${cfg.swipeSnapStiffness.toInt()} (ζ=${formatFloat2(cfg.swipeDampingRatio)}) • " +
                    "Sudut ${formatFloat1(cfg.directionalAngleRatio)}x • Mid ${formatFloat2(cfg.midpointLiveCommitRatio)} • " +
                    "Bloom ${cfg.tapBloomDurationMs}ms",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Action Buttons: Activate + Export + Delete (hidden for Gestur Standart)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSelected) {
                    FilledTonalButton(
                        onClick = onActivate,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("gesture_preset_active_btn_${preset.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Terpasang Aktif",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = onActivate,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("gesture_preset_apply_btn_${preset.id}")
                    ) {
                        Text(
                            text = "Pasang Preset",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onExport,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("gesture_preset_export_btn_${preset.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = "Ekspor Preset ${preset.name}",
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (onDelete != null) {
                    FilledTonalIconButton(
                        onClick = onDelete,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = LedgerTokens.OutflowRed.copy(alpha = 0.14f),
                            contentColor = LedgerTokens.OutflowRed
                        ),
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("gesture_preset_delete_btn_${preset.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = "Hapus Preset ${preset.name}",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// DOMAIN 1: Pengaturan Refresh Layar Mendalam Tingkat Lanjut
// ============================================================================
@Composable
private fun DeepRefreshRateSettingsPanel(
    config: GestureScrollPreferences,
    onUpdate: (GestureScrollPreferences) -> Unit
) {
    DeepDomainCardShell(
        icon = Icons.Rounded.Refresh,
        title = "1. Pengaturan Refresh Layar Mendalam Tingkat Lanjut",
        subtitle = "Kontrol penuh kecepatan Hz layar, sinkronisasi VSYNC Choreographer, durasi tahan boost sentuhan, dan pembekuan shader saat scroll."
    ) {
        Text(
            text = "Mode Refresh Layar (Target Hz)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ScreenRefreshRateMode.entries.forEach { mode ->
                FilterChip(
                    selected = config.refreshRateMode == mode,
                    onClick = { onUpdate(config.copy(refreshRateMode = mode)) },
                    label = { Text(mode.labelId) },
                    modifier = Modifier.testTag("gesture_refresh_mode_${mode.name.lowercase()}")
                )
            }
        }

        Text(
            text = "Mode Frame Pacing & VSYNC Pipeline",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FramePacingMode.entries.forEach { pacing ->
                FilterChip(
                    selected = config.framePacingMode == pacing,
                    onClick = { onUpdate(config.copy(framePacingMode = pacing)) },
                    label = { Text(pacing.labelId) },
                    modifier = Modifier.testTag("gesture_frame_pacing_${pacing.name.lowercase()}")
                )
            }
        }

        TuningSliderRow(
            label = "Durasi Tahan Touch-Boost 120Hz",
            valueText = "${config.touchBoostHoldMs} ms",
            description = "Menahan refresh rate puncak setelah jari menyentuh atau melepas fling agar ekor animasi tidak patah.",
            value = config.touchBoostHoldMs.toFloat(),
            valueRange = 200f..2800f,
            onValueChange = { onUpdate(config.copy(touchBoostHoldMs = it.toLong())) }
        )

        TuningSliderRow(
            label = "Batas Turun Refresh Saat Diam (Idle Step-Down)",
            valueText = "${config.idleRefreshStepDownHz} Hz",
            description = "Target penurunan refresh layar otomatis ketika layar tidak disentuh.",
            value = config.idleRefreshStepDownHz.toFloat(),
            valueRange = 1f..120f,
            onValueChange = { onUpdate(config.copy(idleRefreshStepDownHz = it.toInt())) }
        )

        TuningSwitchRow(
            title = "Bekukan Shader & Shimmer Saat Scroll Aktif",
            subtitle = "Menghentikan efek kabut/aurora latar selama jari menggulir agar 100% GPU fokus pada frame scroll 120Hz.",
            checked = config.shaderFreezeDuringScroll,
            onCheckedChange = { onUpdate(config.copy(shaderFreezeDuringScroll = it)) }
        )
    }
}

// ============================================================================
// DOMAIN 2: Pengaturan Scroll Mendalam dan Tingkat Lanjut
// ============================================================================
@Composable
private fun DeepScrollPhysicsSettingsPanel(
    config: GestureScrollPreferences,
    onUpdate: (GestureScrollPreferences) -> Unit
) {
    DeepDomainCardShell(
        icon = Icons.Rounded.Speed,
        title = "2. Pengaturan Scroll Mendalam & Tingkat Lanjut",
        subtitle = "Kalibrasi kurva deselerasi Spline Android (friksi, penguat kecepatan, batas fling maksimum, momentum mikro, dan auto-prefetch daftar panjang)."
    ) {
        TuningSliderRow(
            label = "Pengali Friksi Scroll (Spline Friction)",
            valueText = "${formatFloat2(config.scrollFrictionMultiplier)}x",
            description = "Nilai lebih kecil membuat daftar meluncur lebih jauh & licin seperti aplikasi chat modern; nilai lebih besar membuat berhenti lebih cepat.",
            value = config.scrollFrictionMultiplier,
            valueRange = 0.42f..1.35f,
            onValueChange = { onUpdate(config.copy(scrollFrictionMultiplier = it)) }
        )

        TuningSliderRow(
            label = "Penguat Kecepatan Fling (Velocity Boost)",
            valueText = "${formatFloat2(config.scrollVelocityBoost)}x",
            description = "Mengalikan dorongan awal saat jari dilepas untuk akselerasi gulir atas-bawah yang responsif.",
            value = config.scrollVelocityBoost,
            valueRange = 0.78f..1.48f,
            onValueChange = { onUpdate(config.copy(scrollVelocityBoost = it)) }
        )

        TuningSliderRow(
            label = "Batas Kecepatan Fling Maksimum",
            valueText = "${config.maxFlingVelocityDpPerSec.toInt()} dp/dtk",
            description = "Batas kecepatan luncur vertikal maksimum untuk mencegah lompatan berlebih atau mempercepat daftar panjang.",
            value = config.maxFlingVelocityDpPerSec,
            valueRange = 6000f..26000f,
            onValueChange = { onUpdate(config.copy(maxFlingVelocityDpPerSec = it)) }
        )

        TuningSliderRow(
            label = "Ambang Pramuat Otomatis (Auto-Prefetch)",
            valueText = "${config.autoPrefetchThresholdItems} baris sebelum bawah",
            description = "Memuat halaman berikutnya secara otomatis sebelum scroll mencapai ujung bawah agar gulir tidak pernah membentur batas.",
            value = config.autoPrefetchThresholdItems.toFloat(),
            valueRange = 1f..14f,
            onValueChange = { onUpdate(config.copy(autoPrefetchThresholdItems = it.toInt())) }
        )

        TuningSliderRow(
            label = "Jeda Stabilisasi Pasca-Scroll (Settle Cooldown)",
            valueText = "${config.scrollSettleCooldownMs} ms",
            description = "Waktu tenang setelah daftar berhenti sebelum animasi dekoratif latar kembali dinyalakan.",
            value = config.scrollSettleCooldownMs.toFloat(),
            valueRange = 40f..360f,
            onValueChange = { onUpdate(config.copy(scrollSettleCooldownMs = it.toLong())) }
        )

        TuningSwitchRow(
            title = "Pertahankan Momentum Mikro (Micro-Momentum Preserve)",
            subtitle = "Menjaga ayunan gulir halus bahkan saat jari hanya digeser pelan atau jarak pendek.",
            checked = config.microMomentumPreserve,
            onCheckedChange = { onUpdate(config.copy(microMomentumPreserve = it)) }
        )
    }
}

// ============================================================================
// DOMAIN 3: Pengaturan Gestur Layar Mendalam Tingkat Lanjut
// ============================================================================
@Composable
private fun DeepScreenGestureSettingsPanel(
    config: GestureScrollPreferences,
    onUpdate: (GestureScrollPreferences) -> Unit
) {
    DeepDomainCardShell(
        icon = Icons.Rounded.Swipe,
        title = "3. Pengaturan Gestur Layar Mendalam Tingkat Lanjut",
        subtitle = "Atur fisika pegas 1:1 saat menggeser halaman/tab kiri-kanan, titik komit otomatis, tangkapan halaman di tengah jalan, dan respons flick."
    ) {
        TuningSliderRow(
            label = "Kekakuan Pegas Transisi (Snap Stiffness)",
            valueText = "${config.swipeSnapStiffness.toInt()}",
            description = "Kecepatan halaman mengunci ke tab tujuan setelah jari dilepas.",
            value = config.swipeSnapStiffness,
            valueRange = 900f..4800f,
            onValueChange = { onUpdate(config.copy(swipeSnapStiffness = it)) }
        )

        TuningSliderRow(
            label = "Rasio Redaman Pegas (Damping Ratio ζ)",
            valueText = formatFloat2(config.swipeDampingRatio),
            description = "1.00 = Critically Damped (tanpa pantulan berlebih, paling stabil); < 1.00 = sedikit membal ekspresif.",
            value = config.swipeDampingRatio,
            valueRange = 0.78f..1.15f,
            onValueChange = { onUpdate(config.copy(swipeDampingRatio = it)) }
        )

        TuningSliderRow(
            label = "Ambang Jarak Pindah Halaman (Snap Threshold)",
            valueText = "${(config.positionalSnapThreshold * 100).toInt()}% lebar layar",
            description = "Persentase jarak geser minimum agar halaman berpindah ke tab berikutnya saat jari dilepas pelan.",
            value = config.positionalSnapThreshold,
            valueRange = 0.08f..0.42f,
            onValueChange = { onUpdate(config.copy(positionalSnapThreshold = it)) }
        )

        TuningSliderRow(
            label = "Titik Komit Tab Langsung (Jarak Aman Garis Tengah)",
            valueText = "${(config.midpointLiveCommitRatio.coerceIn(0.62f, 0.78f) * 100).toInt()}% lebar layar",
            description = "Menjaga jarak aman dari garis tengah 50% agar perpindahan tab tidak pernah bolak-balik/berkedip saat jari berhenti atau menggeser pelan di tengah layar.",
            value = config.midpointLiveCommitRatio.coerceIn(0.62f, 0.78f),
            valueRange = 0.62f..0.78f,
            onValueChange = { onUpdate(config.copy(midpointLiveCommitRatio = it)) }
        )

        TuningSliderRow(
            label = "Kecepatan Flick Minimum Pindah Tab",
            valueText = "${config.minFlickVelocityDp.toInt()} dp/dtk",
            description = "Kecepatan jentikan jari minimum untuk berpindah halaman meskipun jarak geser masih pendek.",
            value = config.minFlickVelocityDp,
            valueRange = 110f..560f,
            onValueChange = { onUpdate(config.copy(minFlickVelocityDp = it)) }
        )

        TuningSliderRow(
            label = "Kompensasi Jarak Awal Sentuhan (Seed Catchup)",
            valueText = "${(config.seedCatchupFraction * 100).toInt()}%",
            description = "Mengejar posisi jari pada frame pertama setelah melewati touch-slop agar halaman tidak terasa melompat.",
            value = config.seedCatchupFraction,
            valueRange = 0.10f..0.85f,
            onValueChange = { onUpdate(config.copy(seedCatchupFraction = it)) }
        )

        TuningSwitchRow(
            title = "Tangkap & Hentikan Halaman Saat Sedang Meluncur (Catch-Active-Glide)",
            subtitle = "Memungkinkan jari menangkap halaman yang sedang bertransisi untuk langsung digeser balik tanpa jeda.",
            checked = config.catchActiveGlideEnabled,
            onCheckedChange = { onUpdate(config.copy(catchActiveGlideEnabled = it)) }
        )
    }
}

// ============================================================================
// DOMAIN 4: Pengaturan Konflik Scroll dan Gestur Layar
// ============================================================================
@Composable
private fun DeepScrollGestureConflictSettingsPanel(
    config: GestureScrollPreferences,
    onUpdate: (GestureScrollPreferences) -> Unit
) {
    DeepDomainCardShell(
        icon = Icons.Rounded.CompareArrows,
        title = "4. Pengaturan Konflik Scroll & Gestur Layar",
        subtitle = "Isolasi cerdas antara scroll vertikal (atas-bawah) dan geser tab horizontal (kiri-kanan) agar tidak pernah saling menarik atau salah pindah tab."
    ) {
        TuningSliderRow(
            label = "Rasio Sudut Pemisah Arah (Directional Angle Ratio)",
            valueText = "${formatFloat1(config.directionalAngleRatio)}x Horizontal : Vertikal",
            description = "Semakin tinggi nilainya, semakin ketat syarat sudut horizontal sebelum layar mengizinkan pindah tab.",
            value = config.directionalAngleRatio,
            valueRange = 0.85f..2.20f,
            onValueChange = { onUpdate(config.copy(directionalAngleRatio = it)) }
        )

        TuningSliderRow(
            label = "Rasio Proteksi Pasca-Scroll Vertikal",
            valueText = "${formatFloat1(config.postVerticalScrollRatio)}x",
            description = "Rasio sudut ekstra yang dibutuhkan untuk geser kiri-kanan sesaat setelah pengguna selesai menggulir atas-bawah.",
            value = config.postVerticalScrollRatio,
            valueRange = 0.95f..2.60f,
            onValueChange = { onUpdate(config.copy(postVerticalScrollRatio = it)) }
        )

        TuningSliderRow(
            label = "Faktor Kepekaan Kunci Vertikal (Vertical Lock Slop)",
            valueText = "${formatFloat2(config.verticalLockSlopFactor)}x touch-slop",
            description = "Nilai lebih kecil mengunci jalur scroll vertikal lebih awal sehingga geseran miring tetap mulus menggulir ke bawah.",
            value = config.verticalLockSlopFactor,
            valueRange = 0.45f..1.65f,
            onValueChange = { onUpdate(config.copy(verticalLockSlopFactor = it)) }
        )

        TuningSliderRow(
            label = "Faktor Ambang Izin Horizontal (Horizontal Allow Slop)",
            valueText = "${formatFloat2(config.horizontalAllowSlopFactor)}x touch-slop",
            description = "Jarak minimum horizontal sebelum gestur geser tab mengambil alih event sentuhan.",
            value = config.horizontalAllowSlopFactor,
            valueRange = 0.16f..1.10f,
            onValueChange = { onUpdate(config.copy(horizontalAllowSlopFactor = it)) }
        )

        TuningSliderRow(
            label = "Perisai Anti-Bajak Pasca-Scroll (Vertical Cooldown)",
            valueText = "${config.verticalScrollCooldownMs} ms",
            description = "Durasi perlindungan setelah scroll vertikal aktif agar jentikan jari berikutnya tidak membajak layar ke tab samping.",
            value = config.verticalScrollCooldownMs.toFloat(),
            valueRange = 0f..280f,
            onValueChange = { onUpdate(config.copy(verticalScrollCooldownMs = it.toLong())) }
        )

        TuningSliderRow(
            label = "Perisai Anti-Klik Palsu Saat Tab Mendarat (Settle Shield)",
            valueText = "${config.horizontalSettleShieldMs} ms",
            description = "Mencegah tombol/kartu tertekan secara tidak sengaja saat halaman baru saja selesai bergeser.",
            value = config.horizontalSettleShieldMs.toFloat(),
            valueRange = 0f..160f,
            onValueChange = { onUpdate(config.copy(horizontalSettleShieldMs = it.toLong())) }
        )

        TuningSliderRow(
            label = "Jeda Pelindung Tekan Tombol Saat Mulai Scroll",
            valueText = "${config.prePressScrollGuardMs} ms",
            description = "Menunda animasi penyusutan kartu selama beberapa milidetik untuk memastikan jari benar-benar mengetuk, bukan hendak menggulir.",
            value = config.prePressScrollGuardMs.toFloat(),
            valueRange = 0f..140f,
            onValueChange = { onUpdate(config.copy(prePressScrollGuardMs = it.toLong())) }
        )
    }
}

// ============================================================================
// DOMAIN 5: Pengaturan Navigasi Ketuk dan Geser Bawah Mendalam & Tingkat Lanjut
// ============================================================================
@Composable
private fun DeepBottomNavTapSwipeSettingsPanel(
    config: GestureScrollPreferences,
    onUpdate: (GestureScrollPreferences) -> Unit
) {
    DeepDomainCardShell(
        icon = Icons.Rounded.TouchApp,
        title = "5. Pengaturan Navigasi Ketuk & Geser Bawah Mendalam",
        subtitle = "Atur respons ketuk 0ms pada bilah navigasi bawah, efek mekar kapsul (tap bloom), scrub geser jari di sepanjang bar bawah, dan pramuat 5 tab."
    ) {
        TuningSwitchRow(
            title = "Ketuk Navigasi Bawah Instan 0ms (Zero-Delay Tap)",
            subtitle = "Berpindah ke tab yang diketuk pada frame yang sama tanpa animasi geser melintasi tab perantara.",
            checked = config.instantTapZeroDelay,
            onCheckedChange = { onUpdate(config.copy(instantTapZeroDelay = it)) }
        )

        TuningSwitchRow(
            title = "Geser Jari di Sepanjang Bar Navigasi Bawah (Bottom-Bar Swipe Scrub)",
            subtitle = "Memungkinkan jari menekan dan menggeser langsung di atas tombol navigasi bawah untuk berpindah tab secara mulus.",
            checked = config.bottomBarSwipeTrackEnabled,
            onCheckedChange = { onUpdate(config.copy(bottomBarSwipeTrackEnabled = it)) }
        )

        TuningSwitchRow(
            title = "Pramuat Seluruh 5 Tab di Memori (Keep-Alive Prewarm)",
            subtitle = "Menyiapkan Beranda, Kredit, Data, Laporan, dan Akun di memori sejak awal agar ketuk pertama bebas jeda komposisi.",
            checked = config.prewarmAllTabsOnBoot,
            onCheckedChange = { onUpdate(config.copy(prewarmAllTabsOnBoot = it)) }
        )

        TuningSliderRow(
            label = "Durasi Mekar Kapsul Saat Diketuk (Tap Bloom Duration)",
            valueText = "${config.tapBloomDurationMs} ms",
            description = "Kecepatan kapsul indikator tab mekar penuh saat tombol navigasi bawah diketuk.",
            value = config.tapBloomDurationMs.toFloat(),
            valueRange = 20f..220f,
            onValueChange = { onUpdate(config.copy(tapBloomDurationMs = it.toInt())) }
        )

        TuningSliderRow(
            label = "Skala Awal Mekar Kapsul (Tap Bloom Start Scale)",
            valueText = "${(config.tapBloomStartScale * 100).toInt()}%",
            description = "Ukuran awal kapsul pada milidetik pertama ketukan sebelum mekar ke 100%.",
            value = config.tapBloomStartScale,
            valueRange = 0.72f..0.98f,
            onValueChange = { onUpdate(config.copy(tapBloomStartScale = it)) }
        )

        TuningSliderRow(
            label = "Ambang Jentikan Cepat di Bar Bawah (Bar Flick Threshold)",
            valueText = "${config.bottomBarFlickThresholdDp.toInt()} dp/dtk",
            description = "Kecepatan jentikan jari di atas bar bawah untuk melompat ke tab sebelah.",
            value = config.bottomBarFlickThresholdDp,
            valueRange = 4f..36f,
            onValueChange = { onUpdate(config.copy(bottomBarFlickThresholdDp = it)) }
        )

        TuningSliderRow(
            label = "Kekakuan Pegas Indikator Bar Bawah",
            valueText = "${config.bottomBarSettleStiffness.toInt()}",
            description = "Kecepatan kapsul indikator bar bawah mengunci ke tengah ikon tab tujuan.",
            value = config.bottomBarSettleStiffness,
            valueRange = 450f..2800f,
            onValueChange = { onUpdate(config.copy(bottomBarSettleStiffness = it)) }
        )
    }
}

@Composable
private fun DeepDomainCardShell(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            content()
        }
    }
}

@Composable
private fun TuningSliderRow(
    label: String,
    valueText: String,
    description: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun TuningSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun TelemetryBadgeChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SaveCombinedGesturePresetDialog(
    currentConfig: GestureScrollPreferences,
    existingPresetCount: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, subtitle: String, category: GesturePresetCategory) -> Unit
) {
    var presetName by remember {
        mutableStateOf("Preset Gestur Kustom #${existingPresetCount + 1}")
    }
    var presetSubtitle by remember {
        mutableStateOf(
            "Gabungan ${currentConfig.refreshRateMode.shortBadgeLabel()}, Friksi ${formatFloat2(currentConfig.scrollFrictionMultiplier)}x, Snap ${currentConfig.swipeSnapStiffness.toInt()}"
        )
    }
    var selectedCategory by remember { mutableStateOf(GesturePresetCategory.KUSTOM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Simpan Gabungan Jadi Preset Baru") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Menggabungkan kelima pengaturan mendalam (Refresh Layar, Scroll, Gestur Layar, Konflik Scroll-Gestur, dan Navigasi Ketuk & Geser Bawah) menjadi satu preset bernama yang bisa diekspor dan dihapus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Nama Preset") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gesture_custom_preset_name_input")
                )
                OutlinedTextField(
                    value = presetSubtitle,
                    onValueChange = { presetSubtitle = it },
                    label = { Text("Keterangan Singkat") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gesture_custom_preset_subtitle_input")
                )
                Text(
                    text = "Kategori Preset",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GesturePresetCategory.entries
                        .filter { it != GesturePresetCategory.SEMUA && it != GesturePresetCategory.BAWAAN }
                        .forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.labelId) }
                            )
                        }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = presetName.trim().ifBlank { "Preset Gestur Kustom" }
                    val cleanSub = presetSubtitle.trim().ifBlank {
                        "Preset kustom gabungan 5 pengaturan gestur & scroll"
                    }
                    onSave(cleanName, cleanSub, selectedCategory)
                },
                modifier = Modifier.testTag("gesture_confirm_save_custom_preset_button")
            ) {
                Text("Simpan & Aktifkan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

private fun ScreenRefreshRateMode.shortBadgeLabel(): String = when (this) {
    ScreenRefreshRateMode.AUTO_ADAPTIVE_LTPO -> "LTPO 1–120Hz"
    ScreenRefreshRateMode.LOCKED_120HZ -> "120Hz Ultra"
    ScreenRefreshRateMode.LOCKED_90HZ -> "90Hz Halus"
    ScreenRefreshRateMode.LOCKED_60HZ -> "60Hz Stabil"
    ScreenRefreshRateMode.MAX_HARDWARE -> "144Hz+ Maks"
}

/**
 * Shields horizontal Slider/Switch thumb drags inside the deep tuning panel from being
 * intercepted by the outer tab `HorizontalSwipeNavigationEngine`.
 */
private fun Modifier.shieldHorizontalDragFromTabSwipe(): Modifier = pointerInput(Unit) {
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

private fun formatFloat1(value: Float): String =
    String.format(Locale.US, "%.1f", value)

private fun formatFloat2(value: Float): String =
    String.format(Locale.US, "%.2f", value)
