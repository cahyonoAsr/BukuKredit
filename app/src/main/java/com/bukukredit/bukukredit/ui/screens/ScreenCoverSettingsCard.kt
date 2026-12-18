package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.data.preferences.ScreenCoverPreferencesStore
import com.bukukredit.bukukredit.data.preferences.ScreenCoverRuntimeController
import com.bukukredit.bukukredit.data.preferences.ScreenCoverSpeed
import com.bukukredit.bukukredit.data.preferences.ScreenCoverTheme
import com.bukukredit.bukukredit.ui.components.iconForScreenCoverTheme
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import kotlin.math.roundToInt

/**
 * Collapsible dropdown card in Settings for configuring the Full-Screen Animated Idle Cover:
 * - Enable/disable automatic full-screen cover
 * - Instant full-screen preview launcher (with live 6-theme switcher)
 * - 5 distinct animated themes + 1 pure-black AMOLED digital clock theme
 * - Idle timeout duration (15s to 10m), animation speed, backdrop opacity, clock/seconds,
 *   tap-anywhere unlock, pause while keyboard open, and keep-screen-on desk clock option.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreenCoverSettingsCard(
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs by ScreenCoverPreferencesStore.ensureLoaded(context).collectAsStateWithLifecycle()

    val timeoutOptions = listOf(
        15 to "15 dtk",
        30 to "30 dtk",
        60 to "1 mnt",
        120 to "2 mnt",
        300 to "5 mnt",
        600 to "10 mnt"
    )

    CollapsibleSettingsDropdownCard(
        title = "Penutup Layar Penuh (Animasi & Jam)",
        subtitle = if (prefs.enabled) {
            "${prefs.theme.labelId} • Otomatis ${prefs.formattedTimeoutLabel()}"
        } else {
            "Nonaktif • 5 tema animasi unik + 1 jam digital AMOLED"
        },
        icon = Icons.Rounded.AutoAwesome,
        badgeText = if (prefs.enabled) "Aktif • ${prefs.formattedTimeoutLabel()}" else "Nonaktif",
        badgeContainerColor = if (prefs.enabled) {
            LedgerTokens.InflowGreen.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        badgeContentColor = if (prefs.enabled) {
            LedgerTokens.InflowGreen
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        headerTestTag = "settings_dropdown_screen_cover",
        modifier = modifier
    ) {
        // 1. Master Enable Toggle
        ScreenCoverToggleRow(
            title = "Aktifkan Penutup Layar Otomatis",
            subtitle = "Tutup penuh seluruh layar dengan animasi saat aplikasi tidak disentuh.",
            checked = prefs.enabled,
            onCheckedChange = { on ->
                ScreenCoverPreferencesStore.update(context) { it.copy(enabled = on) }
                ScreenCoverRuntimeController.recordUserActivity()
                onMessage(if (on) "Penutup layar penuh diaktifkan (${prefs.formattedTimeoutLabel()})" else "Penutup layar otomatis dimatikan")
            },
            testTag = "screen_cover_enable_switch"
        )

        // 2. Instant Full-Screen Preview Button
        Button(
            onClick = {
                ScreenCoverRuntimeController.startPreview(prefs.theme)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("screen_cover_preview_now_button")
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Pratinjau Penutup Layar Penuh")
        }

        HorizontalDivider(
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )

        // 3. 5 Distinct Animated Themes + 1 AMOLED Digital Clock
        Text(
            text = "Pilih Tema Penutup Layar (5 Animasi Berbeda + 1 Jam AMOLED)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ScreenCoverTheme.entries.forEach { candidate ->
                val isSelected = prefs.theme == candidate
                val accent = Color(candidate.accentHex)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        if (candidate.isAmoledClock) Color(0xFF0A0A0A)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            ScreenCoverPreferencesStore.update(context) { it.copy(theme = candidate) }
                            onMessage("Tema penutup layar: ${candidate.labelId}")
                        }
                        .testTag("screen_cover_theme_${candidate.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (candidate.isAmoledClock) Color.Black
                                    else accent.copy(alpha = 0.22f)
                                )
                        ) {
                            Icon(
                                imageVector = iconForScreenCoverTheme(candidate),
                                contentDescription = null,
                                tint = if (candidate.isAmoledClock) Color.White else accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = candidate.labelId,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected && candidate.isAmoledClock) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Aktif",
                                        tint = accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = candidate.shortDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected && candidate.isAmoledClock) {
                                    Color.White.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                ScreenCoverPreferencesStore.update(context) { it.copy(theme = candidate) }
                                ScreenCoverRuntimeController.startPreview(candidate)
                            },
                            modifier = Modifier.testTag("screen_cover_preview_item_${candidate.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = "Pratinjau ${candidate.labelId}",
                                tint = if (isSelected && candidate.isAmoledClock) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )

        // 4. Idle Timeout Selector
        Text(
            text = "Waktu Tunggu Otomatis (Idle)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            timeoutOptions.forEach { (sec, label) ->
                FilterChip(
                    selected = prefs.timeoutSeconds == sec,
                    onClick = {
                        ScreenCoverPreferencesStore.update(context) { it.copy(timeoutSeconds = sec) }
                        ScreenCoverRuntimeController.recordUserActivity()
                    },
                    label = { Text(label) },
                    modifier = Modifier.testTag("screen_cover_timeout_$sec")
                )
            }
        }

        // 5. Animation Speed Selector (for the 5 animated themes)
        if (!prefs.theme.isAmoledClock) {
            Text(
                text = "Kecepatan Animasi",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScreenCoverSpeed.entries.forEach { sp ->
                    FilterChip(
                        selected = prefs.animationSpeed == sp,
                        onClick = {
                            ScreenCoverPreferencesStore.update(context) { it.copy(animationSpeed = sp) }
                        },
                        label = { Text(sp.labelId, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("screen_cover_speed_${sp.name.lowercase()}")
                    )
                }
            }

            // 6. Backdrop Opacity / Translucency Slider
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kegelapan Latar Kaca",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${(prefs.backdropOpacity * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = prefs.backdropOpacity,
                    onValueChange = { v ->
                        ScreenCoverPreferencesStore.update(context) { it.copy(backdropOpacity = v) }
                    },
                    valueRange = 0.45f..0.95f,
                    modifier = Modifier.testTag("screen_cover_opacity_slider")
                )
            }
        } else {
            Text(
                text = "Mode Jam Digital AMOLED selalu memakai latar hitam murni (#000000) dengan pergeseran piksel halus otomatis untuk menghemat baterai & mencegah burn-in layar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )

        // 7. Additional Behavior Toggles
        if (!prefs.theme.isAmoledClock) {
            ScreenCoverToggleRow(
                title = "Tampilkan Jam & Tanggal",
                subtitle = "Menampilkan jam real-time & hari pada kartu tengah penutup layar.",
                checked = prefs.showClockAndDate,
                onCheckedChange = { on ->
                    ScreenCoverPreferencesStore.update(context) { it.copy(showClockAndDate = on) }
                },
                testTag = "screen_cover_show_clock_switch"
            )
        }
        if (prefs.theme.isAmoledClock || prefs.showClockAndDate) {
            ScreenCoverToggleRow(
                title = "Tampilkan Detik (:ss)",
                subtitle = "Tampilkan penunjuk detik secara langsung pada jam digital.",
                checked = prefs.showSeconds,
                onCheckedChange = { on ->
                    ScreenCoverPreferencesStore.update(context) { it.copy(showSeconds = on) }
                },
                testTag = "screen_cover_show_seconds_switch"
            )
        }
        ScreenCoverToggleRow(
            title = "Ketuk di Mana Saja untuk Membuka",
            subtitle = "Jika mati, penutup layar hanya terbuka lewat tombol Lanjutkan atau ikon X.",
            checked = prefs.tapAnywhereToDismiss,
            onCheckedChange = { on ->
                ScreenCoverPreferencesStore.update(context) { it.copy(tapAnywhereToDismiss = on) }
            },
            testTag = "screen_cover_tap_anywhere_switch"
        )
        ScreenCoverToggleRow(
            title = "Jeda Saat Mengetik (Keyboard Aktif)",
            subtitle = "Penutup layar tidak akan muncul selama keyboard sedang terbuka.",
            checked = prefs.pauseWhenKeyboardOpen,
            onCheckedChange = { on ->
                ScreenCoverPreferencesStore.update(context) { it.copy(pauseWhenKeyboardOpen = on) }
            },
            testTag = "screen_cover_pause_ime_switch"
        )
        ScreenCoverToggleRow(
            title = "Layar Tetap Menyala Saat Penutup Aktif",
            subtitle = "Cocok untuk mode jam meja (Jam Digital AMOLED) agar layar tidak langsung tidur.",
            checked = prefs.keepScreenOnWhileActive,
            onCheckedChange = { on ->
                ScreenCoverPreferencesStore.update(context) { it.copy(keepScreenOnWhileActive = on) }
            },
            testTag = "screen_cover_keep_awake_switch"
        )
    }
}

@Composable
private fun ScreenCoverToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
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
