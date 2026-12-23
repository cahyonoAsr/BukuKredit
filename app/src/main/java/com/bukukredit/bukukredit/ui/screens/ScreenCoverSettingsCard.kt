package com.bukukredit.bukukredit.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bukukredit.bukukredit.data.preferences.ScreenCoverPreferences
import com.bukukredit.bukukredit.data.preferences.ScreenCoverSpeed
import com.bukukredit.bukukredit.data.preferences.ScreenCoverTheme
import com.bukukredit.bukukredit.data.preferences.ScreenCoverUnlockMode
import com.bukukredit.bukukredit.ui.components.ScreenCoverThemeMiniPreview
import kotlin.math.roundToInt

/**
 * Interactive settings panel for Full-Screen Animated Cover (Animasi Penutup Layar Penuh):
 * - 5 completely distinct animation themes + 1 pure black AMOLED Digital Clock theme
 * - Idle timeout duration, unlock gesture, animation speed, night dimming, clock/HUD options,
 *   full-screen bar hiding, desk-clock keep-awake, PIN unlock guard, and instant launch button.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreenCoverSettingsContent(
    prefs: ScreenCoverPreferences,
    isTransactionPinConfigured: Boolean,
    onUpdatePrefs: (ScreenCoverPreferences) -> Unit,
    onLaunchNow: () -> Unit,
    onLaunchThemePreview: (ScreenCoverTheme) -> Unit
) {
    val swipeShield = Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                event.changes.forEach { change ->
                    if (change.positionChanged()) change.consume()
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Auto-enable toggle + Instant Launch button
        Surface(
            onClick = { onUpdatePrefs(prefs.copy(enabled = !prefs.enabled)) },
            color = if (prefs.enabled) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
            },
            border = BorderStroke(
                1.dp,
                if (prefs.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(swipeShield)
                .testTag("settings_screen_cover_enable_row")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Aktifkan Penutup Layar Otomatis",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (prefs.enabled && prefs.idleTimeoutSeconds > 0) {
                            "Otomatis menutup layar penuh setelah diam ${ScreenCoverPreferences.formatTimeoutLabel(prefs.idleTimeoutSeconds)}"
                        } else if (prefs.enabled) {
                            "Mode manual aktif — ketuk tombol di bawah untuk menutup layar penuh"
                        } else {
                            "Nonaktif — Anda tetap bisa mencoba pratinjau layar penuh kapan saja"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = prefs.enabled,
                    onCheckedChange = { onUpdatePrefs(prefs.copy(enabled = it)) },
                    modifier = Modifier.testTag("settings_screen_cover_enable_switch")
                )
            }
        }

        Button(
            onClick = onLaunchNow,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .testTag("settings_screen_cover_launch_now_btn")
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Tampilkan Penutup Layar Penuh Sekarang", fontWeight = FontWeight.Bold, maxLines = 1)
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // 2. Theme Selector (5 distinct animations + 1 pure black AMOLED digital clock)
        Text(
            text = "Pilih Tema (5 Animasi Unik + 1 Jam Digital Hitam)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ScreenCoverTheme.entries.forEachIndexed { index, theme ->
                val selected = prefs.theme == theme
                Surface(
                    onClick = { onUpdatePrefs(prefs.copy(theme = theme)) },
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("screen_cover_theme_${theme.name}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ScreenCoverThemeMiniPreview(
                            theme = theme,
                            modifier = Modifier.size(width = 62.dp, height = 44.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (theme.isPureBlackClock) "AMOLED" else "Tema ${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = theme.labelId,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            Text(
                                text = theme.subtitleId,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selected) {
                            Surface(
                                onClick = { onLaunchThemePreview(theme) },
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Coba",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // 3. Waktu Diam Otomatis (Idle Timeout)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.AccessTime, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(
                text = "Waktu Aktif Otomatis Saat Diam",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ScreenCoverPreferences.IDLE_TIMEOUT_OPTIONS.forEach { sec ->
                FilterChip(
                    selected = prefs.idleTimeoutSeconds == sec,
                    onClick = { onUpdatePrefs(prefs.copy(idleTimeoutSeconds = sec)) },
                    label = { Text(ScreenCoverPreferences.formatTimeoutLabel(sec)) },
                    modifier = Modifier.testTag("screen_cover_timeout_$sec")
                )
            }
        }

        // 4. Cara Membuka Layar (Unlock Gesture)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text(
                text = "Cara Membuka Penutup Layar",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ScreenCoverUnlockMode.entries.forEach { mode ->
                FilterChip(
                    selected = prefs.unlockMode == mode,
                    onClick = { onUpdatePrefs(prefs.copy(unlockMode = mode)) },
                    label = { Text(mode.labelId) },
                    modifier = Modifier.testTag("screen_cover_unlock_${mode.name}")
                )
            }
        }

        // 5. Kecepatan Animasi (for the 5 animated themes)
        if (!prefs.theme.isPureBlackClock) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Kecepatan Animasi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ScreenCoverSpeed.entries.forEach { spd ->
                    FilterChip(
                        selected = prefs.animationSpeed == spd,
                        onClick = { onUpdatePrefs(prefs.copy(animationSpeed = spd)) },
                        label = { Text(spd.labelId) },
                        modifier = Modifier.testTag("screen_cover_speed_${spd.name}")
                    )
                }
            }
        }

        // 6. Peredupan / Kecerahan Layar Malam
        val brightnessPercent = ((1f - prefs.brightnessDimLevel) * 100f).roundToInt().coerceIn(25, 100)
        Column(modifier = Modifier.fillMaxWidth().then(swipeShield)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Kecerahan Penutup Layar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "$brightnessPercent%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = 1f - prefs.brightnessDimLevel,
                onValueChange = { bright ->
                    onUpdatePrefs(prefs.copy(brightnessDimLevel = (1f - bright).coerceIn(0f, 0.75f)))
                },
                valueRange = 0.25f..1.0f,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Geser ke kiri untuk meredupkan layar malam & menghemat daya layar AMOLED.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        // 7. Pengaturan Jam, Info, Full-Screen & Keamanan
        Text(
            text = "Tampilan Jam, Layar Penuh & Keamanan",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        if (!prefs.theme.isPureBlackClock) {
            ScreenCoverToggleRow(
                title = "Tampilkan Jam di Tema Animasi",
                subtitle = "Menampilkan jam digital transparan di tengah layar animasi",
                checked = prefs.showClockOverlay,
                onCheckedChange = { onUpdatePrefs(prefs.copy(showClockOverlay = it)) },
                modifier = swipeShield
            )
        }
        ScreenCoverToggleRow(
            title = "Format Waktu 24 Jam",
            subtitle = if (prefs.use24HourFormat) "Contoh: 21:30" else "Contoh: 09:30 PM",
            checked = prefs.use24HourFormat,
            onCheckedChange = { onUpdatePrefs(prefs.copy(use24HourFormat = it)) },
            modifier = swipeShield
        )
        ScreenCoverToggleRow(
            title = "Tampilkan Detik",
            subtitle = "Menampilkan hitungan detik berjalan secara real-time",
            checked = prefs.showSeconds,
            onCheckedChange = { onUpdatePrefs(prefs.copy(showSeconds = it)) },
            modifier = swipeShield
        )
        ScreenCoverToggleRow(
            title = "Tampilkan Hari & Tanggal",
            subtitle = "Menampilkan hari dan tanggal Indonesia lengkap",
            checked = prefs.showDateInfo,
            onCheckedChange = { onUpdatePrefs(prefs.copy(showDateInfo = it)) },
            modifier = swipeShield
        )
        ScreenCoverToggleRow(
            title = "Tampilkan Indikator Baterai",
            subtitle = "Menampilkan persentase baterai & status pengisian daya",
            checked = prefs.showBatteryInfo,
            onCheckedChange = { onUpdatePrefs(prefs.copy(showBatteryInfo = it)) },
            modifier = swipeShield
        )
        ScreenCoverToggleRow(
            title = "Tampilkan Nama Usaha",
            subtitle = "Menampilkan nama toko Anda di bagian atas jam",
            checked = prefs.showStoreName,
            onCheckedChange = { onUpdatePrefs(prefs.copy(showStoreName = it)) },
            modifier = swipeShield
        )
        ScreenCoverToggleRow(
            title = "Full Layar Penuh (Sembunyikan Bar Sistem)",
            subtitle = "Menyembunyikan bilah status & navigasi Android saat penutup layar tampil",
            checked = prefs.hideSystemBars,
            leadingIcon = Icons.Rounded.Fullscreen,
            onCheckedChange = { onUpdatePrefs(prefs.copy(hideSystemBars = it)) },
            modifier = swipeShield
        )
        ScreenCoverToggleRow(
            title = "Layar Tetap Menyala Saat Tertutup",
            subtitle = "Cocok untuk mode Jam Meja Digital Hitam AMOLED (tetap aman dari panas berlebih)",
            checked = prefs.keepScreenAwakeWhileCovered,
            leadingIcon = Icons.Rounded.WbSunny,
            onCheckedChange = { onUpdatePrefs(prefs.copy(keepScreenAwakeWhileCovered = it)) },
            modifier = swipeShield
        )
        ScreenCoverToggleRow(
            title = "Minta PIN Sensitif Saat Membuka",
            subtitle = if (isTransactionPinConfigured) {
                "Wajib memasukkan PIN 6 digit sebelum kembali ke data aplikasi"
            } else {
                "Aktifkan PIN Transaksi 6 Digit di kartu PIN terlebih dahulu agar fitur ini bekerja"
            },
            checked = prefs.requirePinToUnlock && isTransactionPinConfigured,
            enabled = isTransactionPinConfigured,
            leadingIcon = Icons.Rounded.Lock,
            onCheckedChange = { onUpdatePrefs(prefs.copy(requirePinToUnlock = it)) },
            modifier = swipeShield
        )
    }
}

@Composable
private fun ScreenCoverToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}
