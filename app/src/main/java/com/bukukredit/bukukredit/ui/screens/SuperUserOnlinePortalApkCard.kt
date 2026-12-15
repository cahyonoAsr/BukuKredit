package com.bukukredit.bukukredit.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.OnlinePortalApkRelease
import com.bukukredit.bukukredit.service.ApkInstallLaunchResult
import com.bukukredit.bukukredit.service.AppUpdateDownloader
import com.bukukredit.bukukredit.service.LocalSavedPortalApk
import com.bukukredit.bukukredit.service.OnlinePortalApkDownloadState
import com.bukukredit.bukukredit.service.OnlinePortalApkManager
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance

private enum class PortalApkPostDownloadAction {
    SHARE_APK,
    INSTALL_APK
}

/**
 * Shown to non-master Super Users on DashboardScreen and SettingsScreen whenever Super Admin
 * has published an active "APK Pengajuan Online" Google Drive link.
 *
 * Lets other Super Users:
 * - Download the APK directly inside the app (no leaving app/browser) and store it permanently.
 * - Send/share the actual APK file directly (auto-downloads first if not yet saved locally).
 * - Install the APK directly with the "Pasang" button (auto-downloads first if needed).
 * - Delete locally stored APK files to free space, and view active version history.
 */
@Composable
fun SuperUserOnlinePortalApkCard(
    releases: List<OnlinePortalApkRelease>,
    showHistoryToggle: Boolean = false,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val activeReleases = remember(releases) { releases.filter { it.active } }
    val latest = activeReleases.firstOrNull() ?: return

    val downloadState by OnlinePortalApkManager.downloadState.collectAsStateWithLifecycle()
    val savedApks by OnlinePortalApkManager.savedApksByReleaseId.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        OnlinePortalApkManager.refreshSavedApks(context)
    }

    var historyExpanded by remember { mutableStateOf(false) }
    var pendingPostAction by remember { mutableStateOf<Pair<String, PortalApkPostDownloadAction>?>(null) }
    var releasePendingLocalFileDelete by remember { mutableStateOf<Pair<OnlinePortalApkRelease, LocalSavedPortalApk>?>(null) }
    var pendingUnknownSourcesApk by remember { mutableStateOf<LocalSavedPortalApk?>(null) }

    fun launchInstall(savedApk: LocalSavedPortalApk) {
        when (val res = OnlinePortalApkManager.installSavedApk(context, savedApk)) {
            ApkInstallLaunchResult.Launched -> {
                onMessage("Membuka pemasang APK ${savedApk.displayFileName}...")
            }
            ApkInstallLaunchResult.NeedsUnknownSourcesPermission -> {
                pendingUnknownSourcesApk = savedApk
            }
            ApkInstallLaunchResult.FileMissing -> {
                OnlinePortalApkManager.refreshSavedApks(context)
                onMessage("File APK tidak ditemukan. Silakan unduh ulang.")
            }
            is ApkInstallLaunchResult.Failed -> {
                onMessage(res.message)
            }
        }
    }

    fun launchShareApk(rel: OnlinePortalApkRelease, savedApk: LocalSavedPortalApk) {
        OnlinePortalApkManager.shareSavedApk(
            context = context,
            savedApk = savedApk,
            versionLabel = rel.versionName,
            releaseNotes = rel.releaseNotes
        ).onFailure { err ->
            onMessage(err.localizedMessage ?: "Gagal mengirim file APK.")
        }
    }

    // Automatically run queued Share APK or Install APK right when in-app download completes
    LaunchedEffect(downloadState) {
        when (val st = downloadState) {
            is OnlinePortalApkDownloadState.Completed -> {
                val queued = pendingPostAction
                if (queued != null && queued.first == st.releaseId) {
                    pendingPostAction = null
                    val matchedRel = activeReleases.firstOrNull { it.id == st.releaseId } ?: latest
                    when (queued.second) {
                        PortalApkPostDownloadAction.SHARE_APK -> launchShareApk(matchedRel, st.savedApk)
                        PortalApkPostDownloadAction.INSTALL_APK -> launchInstall(st.savedApk)
                    }
                }
            }
            is OnlinePortalApkDownloadState.Error,
            OnlinePortalApkDownloadState.Idle -> {
                if (pendingPostAction != null) {
                    pendingPostAction = null
                }
            }
            else -> Unit
        }
    }

    val activeDownloadReleaseId = when (val st = downloadState) {
        is OnlinePortalApkDownloadState.Connecting -> st.releaseId
        is OnlinePortalApkDownloadState.Downloading -> st.releaseId
        else -> null
    }

    val latestSavedApk = savedApks[latest.id]
    val isDownloadingLatest = activeDownloadReleaseId == latest.id
    val isDownloadingOther = activeDownloadReleaseId != null && !isDownloadingLatest

    val appearance = LocalAppAppearance.current
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (latestSavedApk != null) {
                LedgerTokens.InflowGreen.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
            }
        ),
        border = cardBorderForAppearance(appearance),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("su_online_portal_apk_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = if (latestSavedApk != null) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.tertiary,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = "APK Pengajuan Online",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "APK Pengajuan Online",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (latestSavedApk != null) {
                            Surface(
                                color = LedgerTokens.InflowGreen,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "TERSIMPAN",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "v${latest.versionName} (Kode ${latest.versionCode}) • ${latestSavedApk?.displayFileName ?: latest.apkFileName} • ${latest.formattedFileSize(latestSavedApk?.fileSizeBytes ?: 0L)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (latestSavedApk != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = LedgerTokens.InflowGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Tersimpan di aplikasi (${FormatUtils.formatDateTime(latestSavedApk.savedAtMillis)}) • Siap kirim APK langsung & pasang",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = LedgerTokens.InflowGreen
                    )
                }
            } else {
                Text(
                    text = "Unduh langsung di dalam aplikasi dari link Super Admin, kirim file APK langsung ke pelanggan, atau pasang di HP ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (latest.releaseNotes.isNotBlank()) {
                Text(
                    text = latest.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Live In-App Download Status Panel
            AnimatedVisibility(visible = downloadState !is OnlinePortalApkDownloadState.Idle) {
                OnlinePortalApkDownloadBanner(
                    state = downloadState,
                    onCancel = {
                        pendingPostAction = null
                        OnlinePortalApkManager.cancelDownload()
                        onMessage("Unduhan APK Pengajuan Online dibatalkan.")
                    },
                    onShareCompleted = { completed ->
                        val matchedRel = activeReleases.firstOrNull { it.id == completed.releaseId } ?: latest
                        launchShareApk(matchedRel, completed.savedApk)
                    },
                    onInstallCompleted = { completed ->
                        launchInstall(completed.savedApk)
                    },
                    onDismissBanner = { OnlinePortalApkManager.clearDownloadBanner() }
                )
            }

            // Row 1: Download & Kirim APK Langsung (side by side)
            PortalApkActionButtons(
                rel = latest,
                savedApk = latestSavedApk,
                isThisDownloading = isDownloadingLatest,
                isAnotherDownloading = isDownloadingOther,
                onDownloadClick = {
                    pendingPostAction = null
                    OnlinePortalApkManager.startDownload(context = context, release = latest)
                },
                onShareApkDirectClick = {
                    if (latestSavedApk != null) {
                        launchShareApk(latest, latestSavedApk)
                    } else {
                        pendingPostAction = latest.id to PortalApkPostDownloadAction.SHARE_APK
                        onMessage("Mengunduh APK terlebih dahulu lalu langsung mengirim file APK...")
                        OnlinePortalApkManager.startDownload(context = context, release = latest)
                    }
                },
                onInstallClick = {
                    if (latestSavedApk != null) {
                        launchInstall(latestSavedApk)
                    } else {
                        pendingPostAction = latest.id to PortalApkPostDownloadAction.INSTALL_APK
                        onMessage("Mengunduh APK terlebih dahulu lalu membuka pemasang...")
                        OnlinePortalApkManager.startDownload(context = context, release = latest)
                    }
                },
                onDeleteLocalClick = { apk ->
                    releasePendingLocalFileDelete = latest to apk
                }
            )

            // Expandable History of other active Portal APK versions (SettingsScreen)
            if (showHistoryToggle && activeReleases.size > 1) {
                TextButton(
                    onClick = { historyExpanded = !historyExpanded },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("su_portal_apk_history_toggle")
                ) {
                    Icon(
                        imageVector = if (historyExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (historyExpanded) {
                            "Sembunyikan Riwayat (${activeReleases.size - 1})"
                        } else {
                            "Lihat Riwayat APK Lainnya (${activeReleases.size - 1})"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                AnimatedVisibility(
                    visible = historyExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider()
                        activeReleases.drop(1).forEach { rel ->
                            val savedItem = savedApks[rel.id]
                            val isItemDownloading = activeDownloadReleaseId == rel.id
                            val isOtherDownloading = activeDownloadReleaseId != null && !isItemDownloading

                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (savedItem != null) {
                                        LedgerTokens.InflowGreen.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("su_portal_apk_history_item_${rel.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Android,
                                                contentDescription = null,
                                                tint = if (savedItem != null) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "v${rel.versionName} (Kode ${rel.versionCode})",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (savedItem != null) {
                                            Surface(
                                                color = LedgerTokens.InflowGreen,
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = "TERSIMPAN",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${savedItem?.displayFileName ?: rel.apkFileName} • ${rel.formattedFileSize(savedItem?.fileSizeBytes ?: 0L)} • ${FormatUtils.formatDateTime(rel.effectivePublishedMillis())}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (rel.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = rel.releaseNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    PortalApkActionButtons(
                                        rel = rel,
                                        savedApk = savedItem,
                                        isThisDownloading = isItemDownloading,
                                        isAnotherDownloading = isOtherDownloading,
                                        onDownloadClick = {
                                            pendingPostAction = null
                                            OnlinePortalApkManager.startDownload(context = context, release = rel)
                                        },
                                        onShareApkDirectClick = {
                                            if (savedItem != null) {
                                                launchShareApk(rel, savedItem)
                                            } else {
                                                pendingPostAction = rel.id to PortalApkPostDownloadAction.SHARE_APK
                                                onMessage("Mengunduh APK terlebih dahulu lalu langsung mengirim file APK...")
                                                OnlinePortalApkManager.startDownload(context = context, release = rel)
                                            }
                                        },
                                        onInstallClick = {
                                            if (savedItem != null) {
                                                launchInstall(savedItem)
                                            } else {
                                                pendingPostAction = rel.id to PortalApkPostDownloadAction.INSTALL_APK
                                                onMessage("Mengunduh APK terlebih dahulu lalu membuka pemasang...")
                                                OnlinePortalApkManager.startDownload(context = context, release = rel)
                                            }
                                        },
                                        onDeleteLocalClick = { apk ->
                                            releasePendingLocalFileDelete = rel to apk
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirm Delete Local APK File Only
    val pendingLocalDel = releasePendingLocalFileDelete
    if (pendingLocalDel != null) {
        val (rel, savedApk) = pendingLocalDel
        AlertDialog(
            onDismissRequest = { releasePendingLocalFileDelete = null },
            title = { Text("Hapus File APK Tersimpan?") },
            text = {
                Text(
                    "File \"${savedApk.displayFileName}\" (${AppUpdateDownloader.formatBytes(savedApk.fileSizeBytes)}) akan dihapus dari penyimpanan aplikasi ini. Anda tetap bisa mengunduhnya ulang kapan saja."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        OnlinePortalApkManager.deleteLocalApk(context, rel.id)
                        onMessage("File APK ${savedApk.displayFileName} berhasil dihapus dari aplikasi.")
                        releasePendingLocalFileDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("su_confirm_delete_local_portal_apk_button")
                ) {
                    Text("Hapus File")
                }
            },
            dismissButton = {
                TextButton(onClick = { releasePendingLocalFileDelete = null }) { Text("Batal") }
            }
        )
    }

    // Unknown sources permission helper when tapping Pasang
    val pendingInstallApk = pendingUnknownSourcesApk
    if (pendingInstallApk != null) {
        AlertDialog(
            onDismissRequest = { pendingUnknownSourcesApk = null },
            title = { Text("Izinkan Pemasangan Aplikasi") },
            text = {
                Text(
                    "Untuk memasang file ${pendingInstallApk.displayFileName}, aktifkan izin \"Pasang aplikasi tidak dikenal\" untuk aplikasi ini di Pengaturan Android, lalu ketuk Pasang lagi."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppUpdateDownloader.openUnknownSourcesSettings(context)
                        pendingUnknownSourcesApk = null
                    }
                ) {
                    Text("Buka Pengaturan")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUnknownSourcesApk = null }) { Text("Tutup") }
            }
        )
    }
}

@Composable
private fun PortalApkActionButtons(
    rel: OnlinePortalApkRelease,
    savedApk: LocalSavedPortalApk?,
    isThisDownloading: Boolean,
    isAnotherDownloading: Boolean,
    onDownloadClick: () -> Unit,
    onShareApkDirectClick: () -> Unit,
    onInstallClick: () -> Unit,
    onDeleteLocalClick: (LocalSavedPortalApk) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Row 1: Download + Kirim APK Langsung side by side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (savedApk == null) {
                Button(
                    onClick = onDownloadClick,
                    enabled = !isThisDownloading && !isAnotherDownloading,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("su_download_portal_apk_${rel.id}")
                ) {
                    Icon(
                        Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isThisDownloading) "Mengunduh..." else "Download",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onDownloadClick,
                    enabled = !isThisDownloading && !isAnotherDownloading,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("su_redownload_portal_apk_${rel.id}")
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isThisDownloading) "Mengunduh..." else "Unduh Ulang",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Kirim APK Langsung button right next to Download
            if (savedApk != null) {
                Button(
                    onClick = onShareApkDirectClick,
                    enabled = !isThisDownloading && !isAnotherDownloading,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("su_share_portal_apk_file_${rel.id}")
                ) {
                    Icon(
                        Icons.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Kirim APK",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                FilledTonalButton(
                    onClick = onShareApkDirectClick,
                    enabled = !isThisDownloading && !isAnotherDownloading,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("su_share_portal_apk_file_${rel.id}")
                ) {
                    Icon(
                        Icons.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Kirim APK",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Row 2: Tombol Pasang + Hapus File (jika tersimpan)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = onInstallClick,
                enabled = !isThisDownloading && !isAnotherDownloading,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(if (savedApk != null) 1.35f else 1f)
                    .height(48.dp)
                    .testTag("su_install_portal_apk_${rel.id}")
            ) {
                Icon(
                    Icons.Rounded.InstallMobile,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (savedApk != null) "Pasang APK" else "Download & Pasang",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (savedApk != null) {
                OutlinedButton(
                    onClick = { onDeleteLocalClick(savedApk) },
                    enabled = !isThisDownloading,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(0.65f)
                        .height(48.dp)
                        .testTag("su_delete_local_portal_apk_${rel.id}")
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
