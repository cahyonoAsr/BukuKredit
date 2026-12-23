package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.service.AppSoundEngine
import com.bukukredit.bukukredit.service.AppSoundPreferences
import com.bukukredit.bukukredit.service.SoundClip
import com.bukukredit.bukukredit.service.SoundClipCategory
import com.bukukredit.bukukredit.service.SoundEvent
import com.bukukredit.bukukredit.service.SoundPackPreset
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog
import com.bukukredit.bukukredit.ui.theme.rememberSmoothVerticalFlingBehavior
import kotlin.math.roundToInt

/**
 * Full interactive Sound Settings card for [SettingsScreen], exposing all 50 completely unique
 * offline synthesized audio effects, live one-tap auditioning, packs, volume, and per-event bindings.
 */
@Composable
fun SoundSettingsCard(
    soundPrefs: AppSoundPreferences,
    activeAppMode: AppOperatingMode,
    onSaveSoundPrefs: (AppSoundPreferences) -> Unit,
    onResetSoundPrefs: () -> Unit,
    modifier: Modifier = Modifier
) {
    CollapsibleSettingsDropdownCard(
        title = "Pengaturan Suara & 50 Efek Unik",
        subtitle = if (soundPrefs.enabled) {
            "${soundPrefs.soundPack.labelId} • Volume ${(soundPrefs.volume * 100).roundToInt()}% • 50 suara berbeda"
        } else {
            "Efek suara aplikasi sedang dimatikan"
        },
        icon = if (soundPrefs.enabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
        badgeText = "${SoundClip.playableClips.size} Suara",
        headerTestTag = "settings_sound_dropdown_header",
        modifier = modifier
    ) {
        SoundSettingsEditorBody(
            soundPrefs = soundPrefs,
            activeAppMode = activeAppMode,
            onSaveSoundPrefs = onSaveSoundPrefs,
            onResetSoundPrefs = onResetSoundPrefs
        )
    }
}

/**
 * Standalone frosted glass modal dialog for quick Sound Settings access from the Nova Studio Top Navigation Menu.
 */
@Composable
fun SoundSettingsModalDialog(
    soundPrefs: AppSoundPreferences,
    activeAppMode: AppOperatingMode,
    onSaveSoundPrefs: (AppSoundPreferences) -> Unit,
    onResetSoundPrefs: () -> Unit,
    onDismiss: () -> Unit
) {
    MonetAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        icon = {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Pengaturan Suara",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${SoundClip.playableClips.size} efek suara unik tanpa duplikat",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(
                        state = rememberScrollState(),
                        flingBehavior = rememberSmoothVerticalFlingBehavior()
                    )
            ) {
                SoundSettingsEditorBody(
                    soundPrefs = soundPrefs,
                    activeAppMode = activeAppMode,
                    onSaveSoundPrefs = onSaveSoundPrefs,
                    onResetSoundPrefs = onResetSoundPrefs
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("sound_settings_modal_done")
            ) {
                Text("Selesai")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoundSettingsEditorBody(
    soundPrefs: AppSoundPreferences,
    activeAppMode: AppOperatingMode,
    onSaveSoundPrefs: (AppSoundPreferences) -> Unit,
    onResetSoundPrefs: () -> Unit
) {
    val context = LocalContext.current
    var pickingForEvent by remember { mutableStateOf<SoundEvent?>(null) }
    var showBrowseAll50Dialog by remember { mutableStateOf(false) }
    var mediaVolPct by remember { mutableStateOf(AppSoundEngine.getDeviceMediaVolumePercent(context)) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Master Enable Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Aktifkan Efek Suara Aplikasi",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Suara klik, kasir, pelunasan, notifikasi & kalkulator",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = soundPrefs.enabled,
                onCheckedChange = { enabled ->
                    val updated = soundPrefs.copy(enabled = enabled)
                    onSaveSoundPrefs(updated)
                    if (enabled) {
                        AppSoundEngine.previewClip(
                            clip = updated.saveClip,
                            volume = updated.volume,
                            mode = activeAppMode,
                            separateModeTone = updated.separateModeTone
                        )
                    }
                },
                modifier = Modifier.testTag("sound_master_switch")
            )
        }

        if (soundPrefs.enabled && mediaVolPct == 0) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Volume media HP sedang 0%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            mediaVolPct = AppSoundEngine.raiseDeviceMediaVolumeIfMuted(context)
                            AppSoundEngine.previewClip(
                                clip = soundPrefs.paymentClip,
                                volume = soundPrefs.volume,
                                mode = activeAppMode,
                                separateModeTone = soundPrefs.separateModeTone
                            )
                        }
                    ) {
                        Text("Naikkan")
                    }
                }
            }
        }

        // Volume Slider
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Volume Efek Suara",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${(soundPrefs.volume * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = soundPrefs.volume,
                onValueChange = { v -> onSaveSoundPrefs(soundPrefs.copy(volume = v.coerceIn(0f, 1f))) },
                onValueChangeFinished = {
                    if (soundPrefs.enabled) {
                        AppSoundEngine.previewClip(
                            clip = soundPrefs.saveClip,
                            volume = soundPrefs.volume,
                            mode = activeAppMode,
                            separateModeTone = soundPrefs.separateModeTone
                        )
                    }
                },
                valueRange = 0.05f..1.0f,
                enabled = soundPrefs.enabled,
                modifier = Modifier.testTag("sound_volume_slider")
            )
        }

        // Separate Mode Tone Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bedakan Nada Kredit vs Hutang",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Mode Hutang Piutang memakai tala nada sedikit lebih hangat",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = soundPrefs.separateModeTone,
                enabled = soundPrefs.enabled,
                onCheckedChange = { separate ->
                    val updated = soundPrefs.copy(separateModeTone = separate)
                    onSaveSoundPrefs(updated)
                    AppSoundEngine.previewClip(
                        clip = updated.modeSwitchClip,
                        volume = updated.volume,
                        mode = activeAppMode,
                        separateModeTone = separate
                    )
                }
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Sound Pack Quick Presets
        Text(
            text = "Paket Suara Cepat",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SoundPackPreset.entries.forEach { pack ->
                val selected = soundPrefs.soundPack == pack
                FilterChip(
                    selected = selected,
                    enabled = soundPrefs.enabled,
                    onClick = {
                        val updated = soundPrefs.applyPack(pack)
                        onSaveSoundPrefs(updated)
                        AppSoundEngine.previewClip(
                            clip = updated.paymentClip,
                            volume = updated.volume,
                            mode = activeAppMode,
                            separateModeTone = updated.separateModeTone
                        )
                    },
                    label = { Text(pack.labelId, maxLines = 1) },
                    modifier = Modifier.testTag("sound_pack_${pack.name.lowercase()}")
                )
            }
        }

        // Browse All 50 Unique Sounds CTA
        OutlinedButton(
            onClick = { showBrowseAll50Dialog = true },
            enabled = soundPrefs.enabled,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sound_browse_50_button")
        ) {
            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Jelajahi & Coba Semua ${SoundClip.playableClips.size} Suara Unik")
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Per-Event Sound Assignment List
        Text(
            text = "Suara Per Aktivitas Aplikasi",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SoundEvent.entries.forEach { event ->
                val isEventOn = soundPrefs.isEventEnabled(event)
                val assignedClip = soundPrefs.clipForEvent(event)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = event.labelId,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = event.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = isEventOn,
                                enabled = soundPrefs.enabled,
                                onCheckedChange = { checked ->
                                    onSaveSoundPrefs(soundPrefs.withEventEnabled(event, checked))
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.60f),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = soundPrefs.enabled && isEventOn) {
                                        pickingForEvent = event
                                    }
                                    .testTag("sound_pick_event_${event.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${assignedClip.labelId} (Ganti)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    AppSoundEngine.previewClip(
                                        clip = assignedClip,
                                        volume = soundPrefs.volume,
                                        mode = activeAppMode,
                                        separateModeTone = soundPrefs.separateModeTone
                                    )
                                },
                                enabled = soundPrefs.enabled && isEventOn && assignedClip != SoundClip.NONE,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Putar ${assignedClip.labelId}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Reset Button
        OutlinedButton(
            onClick = {
                onResetSoundPrefs()
                AppSoundEngine.previewClip(
                    clip = SoundClip.SUCCESS_CHIME,
                    volume = 0.85f,
                    mode = activeAppMode,
                    separateModeTone = true
                )
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sound_reset_default_button")
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Kembalikan Pengaturan Suara Default")
        }
    }

    pickingForEvent?.let { targetEvent ->
        SoundClipPickerDialog(
            title = "Pilih Suara: ${targetEvent.labelId}",
            selectedClip = soundPrefs.clipForEvent(targetEvent),
            volume = soundPrefs.volume,
            activeAppMode = activeAppMode,
            separateModeTone = soundPrefs.separateModeTone,
            allowNoneOption = true,
            onSelectClip = { chosen ->
                onSaveSoundPrefs(soundPrefs.withEventClip(targetEvent, chosen))
                pickingForEvent = null
            },
            onDismiss = { pickingForEvent = null }
        )
    }

    if (showBrowseAll50Dialog) {
        SoundClipPickerDialog(
            title = "Katalog ${SoundClip.playableClips.size} Suara Unik",
            selectedClip = null,
            volume = soundPrefs.volume,
            activeAppMode = activeAppMode,
            separateModeTone = soundPrefs.separateModeTone,
            allowNoneOption = false,
            onSelectClip = { chosen ->
                AppSoundEngine.previewClip(
                    clip = chosen,
                    volume = soundPrefs.volume,
                    mode = activeAppMode,
                    separateModeTone = soundPrefs.separateModeTone
                )
            },
            onDismiss = { showBrowseAll50Dialog = false }
        )
    }
}

@Composable
private fun SoundClipPickerDialog(
    title: String,
    selectedClip: SoundClip?,
    volume: Float,
    activeAppMode: AppOperatingMode,
    separateModeTone: Boolean,
    allowNoneOption: Boolean,
    onSelectClip: (SoundClip) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<SoundClipCategory?>(null) }

    val availableClips = remember(allowNoneOption, selectedCategory, query) {
        val base = if (allowNoneOption) {
            SoundClip.entries.toList()
        } else {
            SoundClip.playableClips
        }
        val trimmed = query.trim()
        base.filter { clip ->
            val catOk = selectedCategory == null || clip == SoundClip.NONE || clip.category == selectedCategory
            val qOk = trimmed.isEmpty() ||
                clip.labelId.contains(trimmed, ignoreCase = true) ||
                clip.shortHint.contains(trimmed, ignoreCase = true) ||
                clip.category.labelId.contains(trimmed, ignoreCase = true)
            catOk && qOk
        }
    }

    MonetAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Ketuk ikon putar untuk dengar, ketuk baris untuk memilih (${SoundClip.playableClips.size} suara unik)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari dari 50 suara...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sound_picker_search")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Semua (${SoundClip.playableClips.size})") }
                    )
                    SoundClipCategory.entries.forEach { cat ->
                        val count = SoundClip.playableClips.count { it.category == cat }
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text("${cat.labelId} ($count)") }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    flingBehavior = rememberSmoothVerticalFlingBehavior()
                ) {
                    itemsIndexed(availableClips, key = { _, clip -> clip.name }) { idx, clip ->
                        val isSelected = selectedClip == clip
                        val badgeNum = if (clip == SoundClip.NONE) "0" else "${SoundClip.playableClips.indexOf(clip) + 1}"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.42f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 0.8.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (clip != SoundClip.NONE) {
                                        AppSoundEngine.previewClip(
                                            clip = clip,
                                            volume = volume,
                                            mode = activeAppMode,
                                            separateModeTone = separateModeTone
                                        )
                                    }
                                    onSelectClip(clip)
                                }
                                .testTag("sound_clip_row_${clip.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = badgeNum,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = clip.labelId,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${clip.category.labelId} • ${clip.shortHint}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Terpilih",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                if (clip != SoundClip.NONE) {
                                    IconButton(
                                        onClick = {
                                            AppSoundEngine.previewClip(
                                                clip = clip,
                                                volume = volume,
                                                mode = activeAppMode,
                                                separateModeTone = separateModeTone
                                            )
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Coba ${clip.labelId}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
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
