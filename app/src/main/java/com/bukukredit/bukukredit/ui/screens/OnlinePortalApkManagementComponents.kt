package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.OnlinePortalApkRelease
import com.bukukredit.bukukredit.service.AppUpdateDownloader
import com.bukukredit.bukukredit.service.OnlinePortalApkDownloadState
import com.bukukredit.bukukredit.service.OnlinePortalApkManager
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import com.bukukredit.bukukredit.ui.theme.MonetPopupContainer

private data class SuggestedPortalApkVersion(
    val versionName: String,
    val versionCode: Int,
    val apkFileName: String
)

private fun computeNextPortalApkVersion(releases: List<OnlinePortalApkRelease>): SuggestedPortalApkVersion {
    val latest = releases.maxByOrNull { it.versionCode }
    if (latest == null) {
        return SuggestedPortalApkVersion(
            versionName = "1.0.0",
            versionCode = 1,
            apkFileName = "PengajuanOnline-v1.0.0.apk"
        )
    }
    val nextCode = (latest.versionCode + 1).coerceAtLeast(1)
    val base = latest.versionName.trim().substringBefore('-')
    val parts = base.split('.').mapNotNull { it.toIntOrNull() }
    val nextName = when {
        parts.size >= 3 -> "${parts[0]}.${parts[1] + 1}.0"
        parts.size == 2 -> "${parts[0]}.${parts[1] + 1}.0"
        parts.size == 1 -> "${parts[0]}.$nextCode.0"
        else -> "1.$nextCode.0"
    }
    return SuggestedPortalApkVersion(
        versionName = nextName,
        versionCode = nextCode,
        apkFileName = "PengajuanOnline-v$nextName.apk"
    )
}

private fun readPortalApkUriMetadata(context: Context, uri: Uri): Pair<String, Long> {
    var displayName = "PengajuanOnline.apk"
    var sizeBytes = 0L
    runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) {
                    val raw = cursor.getString(nameIdx)?.trim().orEmpty()
                    if (raw.isNotEmpty()) displayName = raw
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    sizeBytes = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                }
            }
        }
    }
    return displayName to sizeBytes
}

/**
 * Super Admin Controls card for publishing/sending "APK Pengajuan Online" Google Drive links
 * to all other Super Users, with release history, active toggle, copy/share link, and delete.
 *
 * Super Admin only sends the link — other Super Users download, store, share the APK file
 * directly, and install it from their own app dashboard/settings.
 */
@Composable
fun SuperAdminOnlinePortalApkCard(
    releases: List<OnlinePortalApkRelease>,
    isMutating: Boolean,
    onPublishRelease: (
        versionName: String,
        versionCode: Int,
        apkFileName: String,
        apkFileSizeBytes: Long,
        downloadUrl: String,
        releaseNotes: String,
        active: Boolean,
        onDone: (OnlinePortalApkRelease) -> Unit
    ) -> Unit,
    onToggleActive: (OnlinePortalApkRelease, Boolean) -> Unit,
    onResolvedFileSize: (releaseId: String, sizeBytes: Long) -> Unit = { _, _ -> },
    onDeleteRelease: (OnlinePortalApkRelease) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showPublishDialog by remember { mutableStateOf(false) }
    var releasePendingHistoryDelete by remember { mutableStateOf<OnlinePortalApkRelease?>(null) }

    val activeCount = remember(releases) { releases.count { it.active } }
    val latestRelease = remember(releases) { releases.firstOrNull { it.active } ?: releases.firstOrNull() }
    val suggestedVersion = remember(releases) { computeNextPortalApkVersion(releases) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sa_online_portal_apk_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = "Kirim Link APK Pengajuan Online",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kirim Link APK Pengajuan Online",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${releases.size} riwayat ($activeCount aktif) • Dikirim ke semua Super User lain",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Super Admin cukup mengirim link Google Drive APK Pengajuan Online di sini. Semua Super User lain akan otomatis menerimanya untuk diunduh di dalam aplikasi, disimpan, dikirim sebagai file APK langsung, atau dipasang.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            // Primary action: Publish / Send Link APK Pengajuan Online to all other Super Users
            Button(
                onClick = { showPublishDialog = true },
                enabled = !isMutating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sa_open_add_portal_apk_button")
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Kirim Link APK Pengajuan Online", fontWeight = FontWeight.Bold)
            }

            HorizontalDivider()

            // History Header (like Menu Update)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Riwayat Link APK Pengajuan Online (${releases.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (latestRelease != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "Terbaru v${latestRelease.versionName}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // History List
            if (releases.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada link APK Pengajuan Online yang dikirim. Tekan \"Kirim Link APK Pengajuan Online\" untuk membagikan tautan Google Drive ke semua Super User lain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    releases.forEach { rel ->
                        Surface(
                            color = if (rel.active) {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (rel.active) {
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sa_portal_apk_history_item_${rel.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Title + Status Badge
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Android,
                                            contentDescription = null,
                                            tint = if (rel.active) {
                                                LedgerTokens.InflowGreen
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "v${rel.versionName} (Kode ${rel.versionCode})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        color = if (rel.active) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = if (rel.active) "AKTIF" else "ARSIP",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (rel.active) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                // File Info & Date
                                Text(
                                    text = "${rel.apkFileName} • ${rel.formattedFileSize()} • ${FormatUtils.formatDateTime(rel.effectivePublishedMillis())}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                // Link Preview
                                Text(
                                    text = rel.downloadUrl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (rel.releaseNotes.isNotBlank()) {
                                    Text(
                                        text = rel.releaseNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                // Link actions: Copy & Share Link
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(
                                                    ClipData.newPlainText("Link APK Pengajuan Online", rel.downloadUrl)
                                                )
                                                onMessage("Link APK v${rel.versionName} disalin ke papan klip.")
                                            }.onFailure {
                                                onMessage("Gagal menyalin link.")
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("sa_copy_portal_apk_link_${rel.id}")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Salin Link", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            OnlinePortalApkManager.shareReleaseLink(context, rel)
                                                .onFailure { err ->
                                                    onMessage(err.localizedMessage ?: "Gagal mengirim link APK.")
                                                }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("sa_share_portal_apk_link_${rel.id}")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Kirim Link", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }

                                // Management & Delete Row (mirrors Menu Update)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilterChip(
                                        selected = rel.active,
                                        onClick = { onToggleActive(rel, !rel.active) },
                                        label = { Text(if (rel.active) "Aktif (Tampil di Super User)" else "Arsip (Disembunyikan)") },
                                        modifier = Modifier.testTag("sa_toggle_portal_apk_active_${rel.id}")
                                    )
                                    Spacer(Modifier.weight(1f))
                                    IconButton(
                                        onClick = { releasePendingHistoryDelete = rel },
                                        modifier = Modifier.testTag("sa_delete_portal_apk_${rel.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Hapus riwayat APK Pengajuan Online",
                                            tint = MaterialTheme.colorScheme.error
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

    if (showPublishDialog) {
        PublishOnlinePortalApkDialog(
            suggestedVersionName = suggestedVersion.versionName,
            suggestedVersionCode = suggestedVersion.versionCode,
            suggestedApkFileName = suggestedVersion.apkFileName,
            isMutating = isMutating,
            onDismiss = { showPublishDialog = false },
            onPublish = { verName, verCode, fileName, fileSize, url, notes, active ->
                onPublishRelease(verName, verCode, fileName, fileSize, url, notes, active) {
                    showPublishDialog = false
                }
            },
            onMessage = onMessage
        )
    }

    // Confirm Delete History Record
    val pendingHistoryDel = releasePendingHistoryDelete
    if (pendingHistoryDel != null) {
        AlertDialog(
            onDismissRequest = { releasePendingHistoryDelete = null },
            title = { Text("Hapus Riwayat APK v${pendingHistoryDel.versionName}?") },
            text = {
                Text(
                    "Riwayat link APK Pengajuan Online \"${pendingHistoryDel.apkFileName}\" akan dihapus permanen dari daftar dan tidak lagi muncul di Super User lain."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        OnlinePortalApkManager.deleteLocalApk(context, pendingHistoryDel.id)
                        onDeleteRelease(pendingHistoryDel)
                        releasePendingHistoryDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("sa_confirm_delete_portal_apk_button")
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { releasePendingHistoryDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
internal fun OnlinePortalApkDownloadBanner(
    state: OnlinePortalApkDownloadState,
    onCancel: () -> Unit,
    onShareCompleted: (OnlinePortalApkDownloadState.Completed) -> Unit,
    onInstallCompleted: (OnlinePortalApkDownloadState.Completed) -> Unit,
    onDismissBanner: () -> Unit
) {
    when (state) {
        OnlinePortalApkDownloadState.Idle -> Unit

        is OnlinePortalApkDownloadState.Connecting -> {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("portal_apk_download_connecting")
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mengunduh di Aplikasi • v${state.versionName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = onCancel,
                            modifier = Modifier.testTag("portal_apk_cancel_download_button")
                        ) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Batal")
                        }
                    }
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        is OnlinePortalApkDownloadState.Downloading -> {
            val animatedProgress by animateFloatAsState(
                targetValue = (state.progress ?: 0f).coerceIn(0f, 1f),
                animationSpec = tween(durationMillis = 180),
                label = "portal_apk_download_progress"
            )
            val pct = state.progress?.let { (it * 100f).toInt().coerceIn(0, 99) }
            val speedLabel = AppUpdateDownloader.formatSpeed(state.speedBytesPerSec)
            val bytesLabel = if (state.totalBytes > 0L) {
                "${AppUpdateDownloader.formatBytes(state.downloadedBytes)} / ${AppUpdateDownloader.formatBytes(state.totalBytes)}"
            } else {
                "${AppUpdateDownloader.formatBytes(state.downloadedBytes)} diunduh"
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("portal_apk_download_progress")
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (pct != null) "Mengunduh ${state.fileName} ($pct%)" else "Mengunduh ${state.fileName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (speedLabel.isNotBlank()) "$bytesLabel • $speedLabel" else bytesLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = onCancel,
                            modifier = Modifier.testTag("portal_apk_cancel_download_button")
                        ) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Batal")
                        }
                    }
                    if (state.progress != null) {
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            strokeCap = StrokeCap.Round
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        is OnlinePortalApkDownloadState.Completed -> {
            Surface(
                color = LedgerTokens.InflowGreen.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, LedgerTokens.InflowGreen.copy(alpha = 0.55f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("portal_apk_download_completed")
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
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = LedgerTokens.InflowGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "APK Berhasil Disimpan di Aplikasi!",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = LedgerTokens.InflowGreen
                            )
                            Text(
                                text = "${state.fileName} (${AppUpdateDownloader.formatBytes(state.savedApk.fileSizeBytes)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(onClick = onDismissBanner) {
                            Text("Tutup")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onShareCompleted(state) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("portal_apk_banner_share_button")
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kirim APK", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { onInstallCompleted(state) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("portal_apk_banner_install_button")
                        ) {
                            Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pasang", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        is OnlinePortalApkDownloadState.Error -> {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("portal_apk_download_error")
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
                            Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Gagal Mengunduh APK Pengajuan Online",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissBanner) {
                            Text("Tutup")
                        }
                    }
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun PublishOnlinePortalApkDialog(
    suggestedVersionName: String,
    suggestedVersionCode: Int,
    suggestedApkFileName: String,
    isMutating: Boolean,
    onDismiss: () -> Unit,
    onPublish: (
        versionName: String,
        versionCode: Int,
        apkFileName: String,
        apkFileSizeBytes: Long,
        downloadUrl: String,
        releaseNotes: String,
        active: Boolean
    ) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var versionName by remember { mutableStateOf(suggestedVersionName) }
    var versionCodeText by remember { mutableStateOf(suggestedVersionCode.toString()) }
    var apkFileName by remember { mutableStateOf(suggestedApkFileName) }
    var isApkNameCustom by remember { mutableStateOf(false) }
    var pickedSourceFileName by remember { mutableStateOf<String?>(null) }
    var apkFileSizeBytes by remember { mutableLongStateOf(0L) }
    var pickedApkUri by remember { mutableStateOf<Uri?>(null) }
    var downloadUrl by remember { mutableStateOf("") }
    var releaseNotes by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedApkUri = uri
            val (name, size) = readPortalApkUriMetadata(context, uri)
            pickedSourceFileName = name
            apkFileSizeBytes = size
            errorText = null
            onMessage("File APK dipilih: $name")
        }
    }

    val isDriveLink = remember(downloadUrl) {
        OnlinePortalApkManager.extractGoogleDriveFileId(downloadUrl) != null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MonetPopupContainer(
            cornerRadiusDp = 24.dp,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(max = 700.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Column {
                        Text(
                            text = "Kirim Link APK Pengajuan Online",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tautan Google Drive dikirim ke semua Super User lain",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Step 1: Optional pick APK from phone & upload to Google Drive
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "1. Upload File APK ke Google Drive (Opsional)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pilih file APK dari HP jika ingin langsung membagikannya ke Google Drive, lalu salin link berbagi publik (Siapa saja yang memiliki link).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        apkPickerLauncher.launch(
                                            arrayOf(
                                                "application/vnd.android.package-archive",
                                                "application/octet-stream",
                                                "*/*"
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sa_pick_portal_apk_file_button")
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pilih APK", maxLines = 1)
                                }
                                if (pickedApkUri != null) {
                                    OutlinedButton(
                                        onClick = {
                                            val uri = pickedApkUri ?: return@OutlinedButton
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/vnd.android.package-archive"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_SUBJECT, apkFileName)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            runCatching {
                                                context.startActivity(
                                                    Intent.createChooser(shareIntent, "Upload APK Pengajuan Online ke Google Drive")
                                                )
                                            }.onFailure {
                                                onMessage("Tidak ada aplikasi tujuan upload ditemukan.")
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("sa_upload_portal_apk_to_drive_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Upload ke Drive", maxLines = 1)
                                    }
                                }
                            }
                            if (pickedApkUri != null) {
                                val sizeLabel = AppUpdateDownloader.formatBytes(apkFileSizeBytes)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = LedgerTokens.InflowGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Sumber: ${pickedSourceFileName ?: apkFileName} ($sizeLabel)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = LedgerTokens.InflowGreen
                                    )
                                }
                            }
                        }
                    }

                    // Step 2: Version & Google Drive Link
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = versionName,
                            onValueChange = { raw ->
                                val next = raw.take(40)
                                versionName = next
                                if (!isApkNameCustom) {
                                    val clean = next.trim()
                                    apkFileName = if (clean.isNotEmpty()) {
                                        "PengajuanOnline-v$clean.apk"
                                    } else {
                                        suggestedApkFileName
                                    }
                                }
                            },
                            label = { Text("Versi APK") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("sa_portal_apk_version_name_input")
                        )
                        OutlinedTextField(
                            value = versionCodeText,
                            onValueChange = { versionCodeText = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = { Text("Kode") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("sa_portal_apk_version_code_input")
                        )
                    }

                    OutlinedTextField(
                        value = apkFileName,
                        onValueChange = {
                            apkFileName = it.take(160)
                            isApkNameCustom = true
                        },
                        label = { Text("Nama File APK") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_portal_apk_name_input")
                    )

                    OutlinedTextField(
                        value = downloadUrl,
                        onValueChange = {
                            downloadUrl = it.take(1200)
                            errorText = null
                        },
                        label = { Text("Link Google Drive / Unduh APK (https://...)") },
                        supportingText = {
                            Text(
                                if (isDriveLink) {
                                    "Link Google Drive terdeteksi — Super User lain bisa langsung unduh di dalam aplikasi, kirim APK, atau pasang!"
                                } else {
                                    "Tempel link berbagi Google Drive (pastikan akses: Siapa saja yang memiliki link) atau tautan HTTPS langsung."
                                },
                                color = if (isDriveLink) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_portal_apk_download_url_input")
                    )

                    OutlinedTextField(
                        value = releaseNotes,
                        onValueChange = { releaseNotes = it.take(1500) },
                        label = { Text("Catatan / Keterangan APK Pengajuan Online") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_portal_apk_notes_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tampilkan ke Semua Super User Lain",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Aktifkan agar link ini langsung muncul di Beranda & Pengaturan Super User lain",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = active,
                            onCheckedChange = { active = it },
                            modifier = Modifier.testTag("sa_portal_apk_active_switch")
                        )
                    }

                    if (!errorText.isNullOrBlank()) {
                        Text(
                            text = errorText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            val cleanVer = versionName.trim()
                            val verCode = versionCodeText.toIntOrNull() ?: 0
                            val cleanUrl = downloadUrl.trim()
                            when {
                                cleanVer.isEmpty() -> errorText = "Versi APK wajib diisi."
                                verCode < 1 -> errorText = "Kode versi harus minimal 1."
                                !cleanUrl.startsWith("https://") || cleanUrl.length < 10 ->
                                    errorText = "Tempel tautan Google Drive / HTTPS yang valid (diawali https://)."
                                else -> {
                                    onPublish(
                                        cleanVer,
                                        verCode,
                                        apkFileName.trim().ifEmpty { "PengajuanOnline-v$cleanVer.apk" },
                                        apkFileSizeBytes,
                                        cleanUrl,
                                        releaseNotes.trim(),
                                        active
                                    )
                                }
                            }
                        },
                        enabled = !isMutating,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("sa_submit_portal_apk_button")
                    ) {
                        Icon(
                            Icons.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Kirim Link",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
