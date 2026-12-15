package com.bukukredit.bukukredit.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.bukukredit.bukukredit.service.ReminderNotificationHelper
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance
import com.bukukredit.bukukredit.util.DevicePermissionGroup
import com.bukukredit.bukukredit.util.DevicePermissionHelper

private fun iconForPermissionGroup(group: DevicePermissionGroup): ImageVector = when (group) {
    DevicePermissionGroup.NOTIFICATIONS -> Icons.Rounded.NotificationsActive
    DevicePermissionGroup.CAMERA -> Icons.Rounded.CameraAlt
    DevicePermissionGroup.BLUETOOTH -> Icons.Rounded.Bluetooth
    DevicePermissionGroup.NETWORK_AND_BACKGROUND -> Icons.Rounded.Wifi
    DevicePermissionGroup.MEDIA_AND_BACKUP -> Icons.Rounded.FolderOpen
}

/**
 * Compact Dashboard prompt shown ONLY when one or more runtime permissions (Notifikasi, Kamera, Bluetooth)
 * are not yet granted. Disappears automatically once all permissions are active.
 */
@Composable
fun DevicePermissionsQuickBanner(
    onPermissionsUpdated: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var hasPaused by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        hasPaused = true
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (hasPaused) {
            hasPaused = false
            refreshTick++
        }
    }

    val summary = remember(refreshTick) {
        DevicePermissionHelper.inspectAll(context, forceRefresh = refreshTick > 0)
    }
    if (summary.allRuntimeGranted) return

    val multiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        refreshTick++
        val updated = DevicePermissionHelper.inspectAll(context, forceRefresh = true)
        if (updated.hasNotificationReady()) {
            ReminderNotificationHelper.ensureChannel(context)
        }
        val msg = if (updated.allRuntimeGranted) {
            "Semua izin perangkat aktif! Aplikasi siap berjalan optimal."
        } else {
            val grantedNow = results.values.count { it }
            if (grantedNow > 0) {
                "Sebagian izin aktif (${updated.missingGroupsCount} izin masih menunggu). Anda dapat mengaktifkannya kapan saja di Pengaturan."
            } else {
                "Beberapa izin belum diberikan. Buka Pengaturan > Izin Perangkat untuk mengaktifkan."
            }
        }
        onPermissionsUpdated(msg)
    }

    val appearance = LocalAppAppearance.current
    Surface(
        color = LedgerTokens.DueSoonAmber.copy(alpha = 0.11f),
        border = cardBorderForAppearance(appearance),
        shape = MaterialTheme.shapes.large,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_device_permissions_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(LedgerTokens.DueSoonAmber.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = "Izin Perangkat",
                    tint = LedgerTokens.DueSoonAmber,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Lengkapi ${summary.missingGroupsCount} Izin Perangkat",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                val missingLabels = summary.items
                    .filter { it.requiresRuntimeRequest && !it.granted }
                    .joinToString(", ") {
                        when (it.group) {
                            DevicePermissionGroup.NOTIFICATIONS -> "Notifikasi"
                            DevicePermissionGroup.CAMERA -> "Kamera"
                            DevicePermissionGroup.BLUETOOTH -> "Bluetooth"
                            else -> it.group.titleId
                        }
                    }
                Text(
                    text = "Aktifkan $missingLabels agar foto, cetak struk & notifikasi berjalan lancar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = {
                    val missing = summary.missingRuntimePermissions
                    if (missing.isNotEmpty()) {
                        multiLauncher.launch(missing.toTypedArray())
                    }
                },
                contentPadding = PaddingValues(horizontal = 12.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("dashboard_grant_all_permissions_button")
            ) {
                Text("Aktifkan", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun com.bukukredit.bukukredit.util.DevicePermissionSummary.hasNotificationReady(): Boolean =
    items.firstOrNull { it.group == DevicePermissionGroup.NOTIFICATIONS }?.granted == true

/**
 * Full Device Permissions management card displayed in SettingsScreen for all roles.
 * Shows live status for Notifications, Camera, Bluetooth Printer, Network/Background, and Safe Media/Backup.
 */
@Composable
fun DevicePermissionsSettingsCard(
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    var hasPaused by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        hasPaused = true
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (hasPaused) {
            hasPaused = false
            refreshTick++
        }
    }

    val summary = remember(refreshTick) {
        DevicePermissionHelper.inspectAll(context, forceRefresh = refreshTick > 0)
    }

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshTick++
        val updated = DevicePermissionHelper.inspectAll(context, forceRefresh = true)
        if (updated.hasNotificationReady()) {
            ReminderNotificationHelper.ensureChannel(context)
        }
        if (updated.allRuntimeGranted) {
            onMessage("Semua izin perangkat sudah aktif dan siap digunakan!")
        } else {
            onMessage("Izin diperbarui (${updated.missingGroupsCount} izin masih belum aktif). Jika ditolak permanen, buka Pengaturan Aplikasi Android.")
        }
    }

    val statusTint = if (summary.allRuntimeGranted) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber

    CollapsibleSettingsDropdownCard(
        title = "Izin Perangkat & Stabilitas",
        subtitle = if (summary.allRuntimeGranted) {
            "Semua izin aktif — kamera, cetak & notifikasi optimal"
        } else {
            "${summary.missingGroupsCount} izin belum aktif — ketuk untuk mengaktifkan"
        },
        icon = if (summary.allRuntimeGranted) Icons.Rounded.VerifiedUser else Icons.Rounded.Security,
        iconTint = statusTint,
        subtitleColor = statusTint,
        badgeText = if (summary.allRuntimeGranted) "Aktif" else "${summary.missingGroupsCount} pending",
        badgeContainerColor = statusTint.copy(alpha = 0.14f),
        badgeContentColor = statusTint,
        borderColor = statusTint.copy(alpha = 0.30f),
        headerTestTag = "settings_dropdown_device_permissions",
        modifier = modifier.testTag("settings_device_permissions_card")
    ) {

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                summary.items.forEachIndexed { idx, item ->
                    if (idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (item.granted) {
                                        LedgerTokens.InflowGreen.copy(alpha = 0.12f)
                                    } else {
                                        LedgerTokens.DueSoonAmber.copy(alpha = 0.14f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconForPermissionGroup(item.group),
                                contentDescription = item.group.titleId,
                                tint = if (item.granted) LedgerTokens.InflowGreen else LedgerTokens.DueSoonAmber,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.group.titleId,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = item.group.descriptionId,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (item.granted) {
                            Surface(
                                color = LedgerTokens.InflowGreen.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Aktif",
                                        tint = LedgerTokens.InflowGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Aktif",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = LedgerTokens.InflowGreen
                                    )
                                }
                            }
                        } else {
                            FilledTonalButton(
                                onClick = {
                                    if (item.runtimePermissions.isNotEmpty()) {
                                        multiPermissionLauncher.launch(item.runtimePermissions.toTypedArray())
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("grant_permission_${item.group.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Izinkan", maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (!summary.allRuntimeGranted) {
                Button(
                    onClick = {
                        val missing = summary.missingRuntimePermissions
                        if (missing.isNotEmpty()) {
                            multiPermissionLauncher.launch(missing.toTypedArray())
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("request_all_device_permissions_button")
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Aktifkan Semua Izin Perangkat")
                }
            }

            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(DevicePermissionHelper.buildAppSettingsIntent(context))
                    }.onFailure {
                        onMessage("Tidak dapat membuka pengaturan aplikasi Android.")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_android_app_settings_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buka Pengaturan Izin Android")
            }
    }
}
