package com.bukukredit.bukukredit.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import com.bukukredit.bukukredit.ui.theme.MonetPopupContainer
import com.bukukredit.bukukredit.ui.theme.MonetPopupExitEasing
import com.bukukredit.bukukredit.ui.theme.MonetPopupSilkyEasing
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.window.SecureFlagPolicy
import com.bukukredit.bukukredit.ui.theme.LocalScreenSecurityEnabled
import com.bukukredit.bukukredit.ui.theme.SyncDialogWindowSecureFlag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.BuildConfig
import com.bukukredit.bukukredit.data.model.AppUpdateRelease
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.service.ApkInstallLaunchResult
import com.bukukredit.bukukredit.service.AppUpdateDownloadState
import com.bukukredit.bukukredit.service.AppUpdateDownloader
import com.bukukredit.bukukredit.ui.theme.LedgerTokens
import com.bukukredit.bukukredit.ui.theme.LocalAppAppearance
import com.bukukredit.bukukredit.ui.theme.cardBorderForAppearance

/**
 * Normalizes Google Drive / Dropbox share links into direct HTTPS download endpoints
 * so downloading runs smoothly inside the app without opening Drive or an external browser.
 */
fun normalizeApkDownloadUrl(rawUrl: String): String {
    return AppUpdateDownloader.normalizeDirectApkUrl(rawUrl)
}

/**
 * Opens the verified HTTPS update URL via Android's standard ACTION_VIEW intent so the user can
 * download & install the update safely through the browser, Google Drive, or app store without
 * requesting high-risk REQUEST_INSTALL_PACKAGES privileges.
 */
fun openExternalUpdateLink(
    context: Context,
    release: AppUpdateRelease,
    onMessage: (String) -> Unit
) {
    val cleanUrl = normalizeApkDownloadUrl(release.downloadUrl)
    if (!cleanUrl.startsWith("https://")) {
        onMessage("Tautan update tidak valid (wajib HTTPS).")
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
        onMessage("Membuka tautan update v${release.versionName}...")
    }.onFailure {
        copyUpdateLinkToClipboard(context, cleanUrl, onMessage)
    }
}

fun copyUpdateLinkToClipboard(
    context: Context,
    url: String,
    onMessage: (String) -> Unit
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Link Update APK", url))
    onMessage("Tautan update disalin ke clipboard.")
}

private fun readApkMetadataFromUri(context: Context, uri: Uri): Pair<String, Long> {
    var displayName = ""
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
                if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty()
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
            }
        }
    }
    if (displayName.isBlank()) {
        displayName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "update-aplikasi.apk" }
            ?: "update-aplikasi.apk"
    }
    return displayName to sizeBytes.coerceAtLeast(0L)
}

/**
 * Menghitung versi rilis berikutnya (+1) secara otomatis dari versi aplikasi yang sedang terpasang
 * (`BuildConfig.VERSION_NAME` & `BuildConfig.VERSION_CODE`).
 * Contoh: v2.17.0 (Kode 26) -> v2.18.0 (Kode 27), nama APK: BukuKredit-v2.18.0.apk.
 */
internal data class AutoNextApkVersion(
    val versionName: String,
    val versionCode: Int,
    val apkFileName: String
)

internal fun computeNextVersionFromInstalled(
    installedVersionName: String = BuildConfig.VERSION_NAME,
    installedVersionCode: Int = BuildConfig.VERSION_CODE
): AutoNextApkVersion {
    val nextCode = installedVersionCode.coerceAtLeast(1) + 1
    val trimmed = installedVersionName.trim()
    val suffixIndex = trimmed.indexOfFirst { it == '-' || it == '+' }
    val core = if (suffixIndex >= 0) trimmed.substring(0, suffixIndex) else trimmed
    val suffix = if (suffixIndex >= 0) trimmed.substring(suffixIndex) else ""

    val rawParts = core.split('.')
    val numericParts = rawParts.mapNotNull { it.toIntOrNull() }
    val nextVersionName = when {
        numericParts.size != rawParts.size || numericParts.isEmpty() -> {
            "1.$nextCode.0"
        }
        numericParts.size >= 3 -> {
            val mutable = numericParts.toMutableList()
            if (mutable.last() == 0) {
                mutable[mutable.lastIndex - 1] = mutable[mutable.lastIndex - 1] + 1
            } else {
                mutable[mutable.lastIndex] = mutable[mutable.lastIndex] + 1
            }
            mutable.joinToString(".") + suffix
        }
        else -> {
            val mutable = numericParts.toMutableList()
            mutable[mutable.lastIndex] = mutable[mutable.lastIndex] + 1
            mutable.joinToString(".") + suffix
        }
    }
    return AutoNextApkVersion(
        versionName = nextVersionName,
        versionCode = nextCode,
        apkFileName = "BukuKredit-v$nextVersionName.apk"
    )
}

/**
 * Exclusive Super Admin panel (visible ONLY to Super User Utama inside Mode Super Admin -> Kontrol)
 * for publishing APK update releases, reviewing update history, toggling Active/Mandatory flags,
 * and deleting old APK release history.
 */
@Composable
fun SuperAdminAppUpdateCard(
    releases: List<AppUpdateRelease>,
    isMutating: Boolean,
    onPublishRelease: (
        versionName: String,
        versionCode: Int,
        apkFileName: String,
        apkFileSizeBytes: Long,
        downloadUrl: String,
        releaseNotes: String,
        mandatory: Boolean,
        active: Boolean,
        onDone: () -> Unit
    ) -> Unit,
    onToggleActive: (AppUpdateRelease, Boolean) -> Unit,
    onToggleMandatory: (AppUpdateRelease, Boolean) -> Unit,
    onDeleteRelease: (AppUpdateRelease) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showPublishDialog by remember { mutableStateOf(false) }
    var releasePendingDelete by remember { mutableStateOf<AppUpdateRelease?>(null) }

    val activeCount = remember(releases) { releases.count { it.active } }
    val latestRelease = remember(releases) { releases.firstOrNull { it.active } ?: releases.firstOrNull() }
    val autoNextVersion = remember { computeNextVersionFromInstalled() }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sa_app_update_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = "Distribusi Update Aplikasi",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(8.dp).size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Distribusi Update APK",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Terpasang: v${BuildConfig.VERSION_NAME} (Kode ${BuildConfig.VERSION_CODE}) • ${releases.size} riwayat ($activeCount aktif)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Rilis Otomatis +1 Berikutnya: v${autoNextVersion.versionName} (Kode ${autoNextVersion.versionCode})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Nama file otomatis: ${autoNextVersion.apkFileName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Khusus Super User Utama: pilih file APK dari HP, bagikan ke Google Drive/Web, lalu kirim tautan HTTPS agar semua Super User lain langsung menerima notifikasi & tombol Update & Install.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { showPublishDialog = true },
                enabled = !isMutating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sa_open_publish_update_button")
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Kirim Update APK v${autoNextVersion.versionName}", fontWeight = FontWeight.Bold)
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Riwayat Update APK (${releases.size})",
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

            if (releases.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Belum ada riwayat update APK. Tekan \"Kirim Update APK Baru\" untuk merilis pembaruan pertama.",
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
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (rel.active) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sa_update_history_item_${rel.id}")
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
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Android,
                                            contentDescription = null,
                                            tint = if (rel.active) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Surface(
                                            color = if (rel.active) LedgerTokens.InflowGreen else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = if (rel.active) "AKTIF" else "ARSIP",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (rel.active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (rel.mandatory) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.error,
                                                shape = RoundedCornerShape(999.dp)
                                            ) {
                                                Text(
                                                    text = "WAJIB",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "${rel.apkFileName} • ${rel.formattedFileSize()} • ${FormatUtils.formatDateTime(rel.effectivePublishedMillis())}",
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

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilterChip(
                                        selected = rel.active,
                                        onClick = { onToggleActive(rel, !rel.active) },
                                        label = { Text(if (rel.active) "Aktif" else "Arsip") },
                                        modifier = Modifier.testTag("sa_toggle_update_active_${rel.id}")
                                    )
                                    FilterChip(
                                        selected = rel.mandatory,
                                        onClick = { onToggleMandatory(rel, !rel.mandatory) },
                                        label = { Text("Wajib") },
                                        modifier = Modifier.testTag("sa_toggle_update_mandatory_${rel.id}")
                                    )
                                    Spacer(Modifier.weight(1f))
                                    IconButton(
                                        onClick = { openExternalUpdateLink(context, rel, onMessage) },
                                        modifier = Modifier.testTag("sa_open_update_link_${rel.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.OpenInNew,
                                            contentDescription = "Uji buka tautan APK",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { releasePendingDelete = rel },
                                        modifier = Modifier.testTag("sa_delete_update_${rel.id}")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Hapus riwayat APK",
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
        PublishAppUpdateDialog(
            suggestedVersionName = autoNextVersion.versionName,
            suggestedVersionCode = autoNextVersion.versionCode,
            suggestedApkFileName = autoNextVersion.apkFileName,
            isMutating = isMutating,
            onDismiss = { showPublishDialog = false },
            onPublish = { verName, verCode, fileName, fileSize, url, notes, mandatory, active ->
                onPublishRelease(verName, verCode, fileName, fileSize, url, notes, mandatory, active) {
                    showPublishDialog = false
                }
            },
            onMessage = onMessage
        )
    }

    val pendingDel = releasePendingDelete
    if (pendingDel != null) {
        AlertDialog(
            onDismissRequest = { releasePendingDelete = null },
            title = { Text("Hapus Riwayat APK v${pendingDel.versionName}?") },
            text = {
                Text("Riwayat update \"${pendingDel.apkFileName}\" akan dihapus permanen dari cloud dan tidak lagi muncul di aplikasi Super User lain.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRelease(pendingDel)
                        releasePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("sa_confirm_delete_update_button")
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { releasePendingDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun PublishAppUpdateDialog(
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
        mandatory: Boolean,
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
    var releaseNotes by remember {
        mutableStateOf(
            "Pembaruan v$suggestedVersionName: Build lebih ramping & startup jauh lebih cepat (R8 Full Shrinking, ML Kit Unbundled, ProfileInstaller AOT & Compose @Immutable), Arsitektur Database 7 Lapis Ultra-Cepat, serta AI Gemini 4 Neon."
        )
    }
    var mandatory by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedApkUri = uri
            val (name, size) = readApkMetadataFromUri(context, uri)
            pickedSourceFileName = name
            apkFileSizeBytes = size
            errorText = null
            onMessage("File APK dipilih: $name • Nama rilis otomatis tetap $apkFileName")
        }
    }

    val normalizedPreviewUrl = remember(downloadUrl) { normalizeApkDownloadUrl(downloadUrl) }
    val isDriveOptimized = normalizedPreviewUrl != downloadUrl.trim() && downloadUrl.trim().startsWith("https://")

    val isScreenSecure = LocalScreenSecurityEnabled.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            securePolicy = if (isScreenSecure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit
        )
    ) {
        SyncDialogWindowSecureFlag(isScreenSecure)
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
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Kirim Update Aplikasi (APK)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pilih file APK & tautan unduh HTTPS untuk semua Super User",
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
                    // Step 1: Zero-permission APK file picker & share to Google Drive / cloud
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "1. Pilih File APK dari HP (Opsional)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Otomatis membaca nama & ukuran file APK tanpa izin penyimpanan, lalu bagikan ke Google Drive / cloud untuk menyalin link HTTPS.",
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
                                        .testTag("sa_pick_apk_file_button")
                                ) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pilih File APK", maxLines = 1)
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
                                                    Intent.createChooser(shareIntent, "Upload / Bagikan APK ke Drive atau Cloud")
                                                )
                                            }.onFailure {
                                                onMessage("Tidak ada aplikasi tujuan upload ditemukan.")
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("sa_share_apk_to_cloud_button")
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Upload ke Drive", maxLines = 1)
                                    }
                                }
                            }
                            if (pickedApkUri != null) {
                                val sizeLabel = AppUpdateRelease(apkFileSizeBytes = apkFileSizeBytes).formattedFileSize()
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

                    // Auto +1 indicator banner from installed app version
                    val isAutoDefault = versionName == suggestedVersionName &&
                        versionCodeText == suggestedVersionCode.toString() &&
                        apkFileName == suggestedApkFileName
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Otomatis Naik +1 dari Versi Terpasang",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Terpasang: v${BuildConfig.VERSION_NAME} (Kode ${BuildConfig.VERSION_CODE}) → Rilis: v$suggestedVersionName (Kode $suggestedVersionCode)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!isAutoDefault) {
                                TextButton(
                                    onClick = {
                                        versionName = suggestedVersionName
                                        versionCodeText = suggestedVersionCode.toString()
                                        apkFileName = suggestedApkFileName
                                        isApkNameCustom = false
                                    },
                                    modifier = Modifier.testTag("sa_reset_auto_version_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Auto +1", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    // Step 2: Release metadata & HTTPS download URL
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
                                        "BukuKredit-v$clean.apk"
                                    } else {
                                        suggestedApkFileName
                                    }
                                }
                            },
                            label = { Text("Versi (Otomatis +1)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("sa_update_version_name_input")
                        )
                        OutlinedTextField(
                            value = versionCodeText,
                            onValueChange = { versionCodeText = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = { Text("Kode Versi") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("sa_update_version_code_input")
                        )
                    }

                    OutlinedTextField(
                        value = apkFileName,
                        onValueChange = {
                            apkFileName = it.take(160)
                            isApkNameCustom = true
                        },
                        label = { Text("Nama File APK (Otomatis)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_update_apk_name_input")
                    )

                    OutlinedTextField(
                        value = downloadUrl,
                        onValueChange = {
                            downloadUrl = it.take(1200)
                            errorText = null
                        },
                        label = { Text("Link Unduh APK / Update (https://...)") },
                        supportingText = {
                            Text(
                                if (isDriveOptimized) {
                                    "Link Google Drive terdeteksi — otomatis dikonversi ke tautan unduh langsung!"
                                } else {
                                    "Tempel link berbagi Google Drive, GitHub Releases, atau situs resmi (wajib https://)"
                                }
                            )
                        },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_update_download_url_input")
                    )

                    OutlinedTextField(
                        value = releaseNotes,
                        onValueChange = { releaseNotes = it.take(1500) },
                        label = { Text("Catatan Pembaruan / Fitur Baru") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sa_update_notes_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Aktifkan Langsung", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Tampilkan tombol Update & Install di semua Super User",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = active,
                            onCheckedChange = { active = it },
                            modifier = Modifier.testTag("sa_update_active_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tandai Update Wajib", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Munculkan jendela pengingat update saat Super User membuka aplikasi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = mandatory,
                            onCheckedChange = { mandatory = it },
                            modifier = Modifier.testTag("sa_update_mandatory_switch")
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
                        enabled = !isMutating,
                        onClick = {
                            val cleanVer = versionName.trim()
                            val parsedCode = versionCodeText.toIntOrNull() ?: 0
                            val finalUrl = normalizeApkDownloadUrl(downloadUrl)
                            when {
                                cleanVer.isEmpty() -> errorText = "Nama versi wajib diisi."
                                parsedCode < 1 -> errorText = "Kode versi minimal 1."
                                !finalUrl.startsWith("https://") || finalUrl.length < 10 ->
                                    errorText = "Link unduh wajib diawali https:// yang valid."
                                else -> onPublish(
                                    cleanVer,
                                    parsedCode,
                                    apkFileName.trim().ifEmpty { "BukuKredit-v$cleanVer.apk" },
                                    apkFileSizeBytes,
                                    finalUrl,
                                    releaseNotes.trim(),
                                    mandatory,
                                    active
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("sa_submit_publish_update_button")
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kirim Update", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Displays live in-app APK download progress bar, speed, cancel/retry controls, and direct local
 * installer launch without ever leaving the app to Google Drive or an external browser.
 */
@Composable
fun InAppApkDownloadSection(
    release: AppUpdateRelease,
    downloadState: AppUpdateDownloadState,
    autoTriggerInstall: Boolean = true,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val releaseId = remember(release.id, release.versionName) {
        release.id.ifBlank { "release_${release.versionName}" }
    }
    var needsInstallPermission by remember { mutableStateOf(false) }

    fun triggerLocalInstall(apkPath: String) {
        when (val result = AppUpdateDownloader.launchApkInstaller(context, apkPath)) {
            ApkInstallLaunchResult.Launched -> {
                needsInstallPermission = false
                onMessage("Membuka pemasang APK v${release.versionName}...")
            }
            ApkInstallLaunchResult.NeedsUnknownSourcesPermission -> {
                needsInstallPermission = true
                onMessage("Aktifkan 'Izinkan dari sumber ini' lalu kembali dan ketuk Pasang APK Sekarang.")
                AppUpdateDownloader.openUnknownSourcesSettings(context)
            }
            ApkInstallLaunchResult.FileMissing -> {
                needsInstallPermission = false
                onMessage("File APK tidak ditemukan di cache. Memulai unduhan ulang...")
                AppUpdateDownloader.startDownload(context, release)
            }
            is ApkInstallLaunchResult.Failed -> {
                onMessage(result.message)
            }
        }
    }

    LaunchedEffect(downloadState, autoTriggerInstall) {
        if (
            autoTriggerInstall &&
            downloadState is AppUpdateDownloadState.Completed &&
            downloadState.releaseId == releaseId &&
            AppUpdateDownloader.consumeAutoInstallNonce(downloadState.completionNonce)
        ) {
            triggerLocalInstall(downloadState.apkFilePath)
        }
    }

    val matchesThisRelease = when (downloadState) {
        AppUpdateDownloadState.Idle -> false
        is AppUpdateDownloadState.Connecting -> downloadState.releaseId == releaseId
        is AppUpdateDownloadState.Downloading -> downloadState.releaseId == releaseId
        is AppUpdateDownloadState.Completed -> downloadState.releaseId == releaseId
        is AppUpdateDownloadState.Error -> downloadState.releaseId == releaseId
    }

    AnimatedVisibility(
        visible = matchesThisRelease,
        enter = expandVertically(
            animationSpec = tween(durationMillis = 165, easing = MonetPopupSilkyEasing)
        ) + fadeIn(animationSpec = tween(durationMillis = 120, easing = MonetPopupSilkyEasing)),
        exit = shrinkVertically(
            animationSpec = tween(durationMillis = 130, easing = MonetPopupExitEasing)
        ) + fadeOut(animationSpec = tween(durationMillis = 95, easing = MonetPopupExitEasing))
    ) {
        when (downloadState) {
            is AppUpdateDownloadState.Connecting -> {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inapp_update_connecting_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Menghubungkan unduhan",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = downloadState.statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2
                                )
                            }
                            TextButton(
                                onClick = { AppUpdateDownloader.cancelDownload() },
                                modifier = Modifier.testTag("su_cancel_download_button")
                            ) {
                                Text("Batalkan", color = MaterialTheme.colorScheme.error)
                            }
                        }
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

            is AppUpdateDownloadState.Downloading -> {
                val targetProgress = downloadState.progress ?: 0f
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress,
                    label = "apk_download_progress"
                )
                val percentText = downloadState.progress?.let { "${(it * 100f).toInt().coerceIn(0, 100)}%" }
                    ?: "Mengunduh..."
                val bytesText = if (downloadState.totalBytes > 0L) {
                    "${AppUpdateDownloader.formatBytes(downloadState.downloadedBytes)} / ${AppUpdateDownloader.formatBytes(downloadState.totalBytes)}"
                } else {
                    AppUpdateDownloader.formatBytes(downloadState.downloadedBytes)
                }
                val speedText = AppUpdateDownloader.formatSpeed(downloadState.speedBytesPerSec)

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.78f),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inapp_update_progress_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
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
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Mengunduh APK",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Mengunduh APK v${downloadState.versionName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = percentText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (downloadState.progress != null) {
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .testTag("inapp_update_progress_bar"),
                                strokeCap = StrokeCap.Round
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .testTag("inapp_update_progress_bar"),
                                strokeCap = StrokeCap.Round
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = bytesText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (speedText.isNotBlank()) {
                                Text(
                                    text = speedText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                AppUpdateDownloader.cancelDownload()
                                onMessage("Unduhan APK dibatalkan.")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("su_cancel_download_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cancel,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Batalkan Unduhan",
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            is AppUpdateDownloadState.Completed -> {
                Surface(
                    color = LedgerTokens.InflowGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.2.dp, LedgerTokens.InflowGreen.copy(alpha = 0.55f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inapp_update_completed_panel")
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
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Unduhan Selesai",
                                tint = LedgerTokens.InflowGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "APK v${downloadState.versionName} Selesai Diunduh",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = LedgerTokens.InflowGreen
                                )
                                Text(
                                    text = buildString {
                                        append(AppUpdateDownloader.formatBytes(downloadState.fileSizeBytes))
                                        if (!downloadState.savedToDownloadsName.isNullOrBlank()) {
                                            append(" • Tersimpan di Download/${downloadState.savedToDownloadsName}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (needsInstallPermission || AppUpdateDownloader.needsUnknownSourcesPermission(context)) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Perlu izin Android 'Izinkan dari sumber ini' agar pemasang APK dapat dijalankan langsung dari aplikasi.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    FilledTonalButton(
                                        onClick = { AppUpdateDownloader.openUnknownSourcesSettings(context) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("su_open_install_permission_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Security,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Buka Izin Pemasangan", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { triggerLocalInstall(downloadState.apkFilePath) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LedgerTokens.InflowGreen,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(48.dp)
                                    .testTag("su_install_downloaded_apk_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.InstallMobile,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Pasang APK Sekarang", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { AppUpdateDownloader.startDownload(context, release) },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("su_redownload_apk_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Unduh ulang APK",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            is AppUpdateDownloadState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inapp_update_error_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Gagal mengunduh",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = downloadState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = { AppUpdateDownloader.startDownload(context, release) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("su_retry_download_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Coba Unduh Lagi", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            AppUpdateDownloadState.Idle -> Unit
        }
    }
}

/**
 * Shown to non-master Super Users on DashboardScreen (when an active release is newer) and
 * SettingsScreen (whenever any active release exists, with optional expandable history).
 */
@Composable
fun SuperUserAppUpdateCard(
    releases: List<AppUpdateRelease>,
    showHistoryToggle: Boolean = false,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val activeReleases = remember(releases) { releases.filter { it.active } }
    val latest = activeReleases.firstOrNull() ?: return
    val isNewer = remember(latest) {
        latest.isNewerThan(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)
    }
    var historyExpanded by remember { mutableStateOf(false) }
    val downloadState by AppUpdateDownloader.state.collectAsStateWithLifecycle()
    val latestReleaseId = remember(latest.id, latest.versionName) {
        latest.id.ifBlank { "release_${latest.versionName}" }
    }
    val isDownloadingLatest = (downloadState is AppUpdateDownloadState.Connecting &&
        (downloadState as AppUpdateDownloadState.Connecting).releaseId == latestReleaseId) ||
        (downloadState is AppUpdateDownloadState.Downloading &&
            (downloadState as AppUpdateDownloadState.Downloading).releaseId == latestReleaseId)
    val isCompletedLatest = downloadState is AppUpdateDownloadState.Completed &&
        (downloadState as AppUpdateDownloadState.Completed).releaseId == latestReleaseId

    val appearance = LocalAppAppearance.current
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (latest.mandatory && isNewer) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            } else if (isNewer) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = cardBorderForAppearance(appearance),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("su_app_update_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = if (latest.mandatory && isNewer) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = if (isNewer) Icons.Rounded.NewReleases else Icons.Rounded.SystemUpdate,
                        contentDescription = "Update Aplikasi",
                        tint = Color.White,
                        modifier = Modifier.padding(8.dp).size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isNewer) {
                                "Update Aplikasi Tersedia!"
                            } else {
                                "Rilis Aplikasi Terbaru"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (latest.mandatory && isNewer) {
                            Surface(
                                color = MaterialTheme.colorScheme.error,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "WAJIB",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Versi baru: v${latest.versionName} • Terpasang: v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = "${latest.apkFileName} (${latest.formattedFileSize()}) • Rilis ${FormatUtils.formatDate(latest.effectivePublishedMillis())}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (latest.releaseNotes.isNotBlank()) {
                Text(
                    text = latest.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Live in-app download progress / completion / retry panel for latest release
            InAppApkDownloadSection(
                release = latest,
                downloadState = downloadState,
                autoTriggerInstall = true,
                onMessage = onMessage
            )

            if (!isDownloadingLatest && !isCompletedLatest) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { AppUpdateDownloader.startDownload(context, latest) },
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("su_update_install_button")
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Update & Install", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { copyUpdateLinkToClipboard(context, normalizeApkDownloadUrl(latest.downloadUrl), onMessage) },
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                            .testTag("su_copy_update_link_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Salin", maxLines = 1)
                    }
                }
            }

            if (showHistoryToggle && activeReleases.size > 1) {
                TextButton(
                    onClick = { historyExpanded = !historyExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (historyExpanded) "Sembunyikan Riwayat Versi" else "Lihat Riwayat Update (${activeReleases.size})")
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (historyExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (historyExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeReleases.drop(1).forEach { older ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "v${older.versionName} • ${older.apkFileName}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${older.formattedFileSize()} • ${FormatUtils.formatDate(older.effectivePublishedMillis())}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(
                                            onClick = { AppUpdateDownloader.startDownload(context, older) },
                                            modifier = Modifier.testTag("su_history_download_${older.id}")
                                        ) {
                                            Text("Unduh", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    InAppApkDownloadSection(
                                        release = older,
                                        downloadState = downloadState,
                                        autoTriggerInstall = true,
                                        onMessage = onMessage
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

/**
 * Modal alert dialog shown for mandatory updates or when a Super User taps an update notification.
 * Downloads APK directly inside the app with live progress bar — never leaves to Google Drive or browser.
 */
@Composable
fun AppUpdatePromptDialog(
    release: AppUpdateRelease,
    onDismiss: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val downloadState by AppUpdateDownloader.state.collectAsStateWithLifecycle()
    val releaseId = remember(release.id, release.versionName) {
        release.id.ifBlank { "release_${release.versionName}" }
    }
    val isDownloadingThis = (downloadState is AppUpdateDownloadState.Connecting &&
        (downloadState as AppUpdateDownloadState.Connecting).releaseId == releaseId) ||
        (downloadState is AppUpdateDownloadState.Downloading &&
            (downloadState as AppUpdateDownloadState.Downloading).releaseId == releaseId)
    val isCompletedThis = downloadState is AppUpdateDownloadState.Completed &&
        (downloadState as AppUpdateDownloadState.Completed).releaseId == releaseId

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = "Update Aplikasi",
                tint = if (release.mandatory) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (release.mandatory) {
                    "Update Wajib • v${release.versionName}"
                } else {
                    "Update Aplikasi • v${release.versionName}"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Versi terpasang: v${BuildConfig.VERSION_NAME} → Versi baru: v${release.versionName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "File: ${release.apkFileName} (${release.formattedFileSize()})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (release.releaseNotes.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = release.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                InAppApkDownloadSection(
                    release = release,
                    downloadState = downloadState,
                    autoTriggerInstall = true,
                    onMessage = onMessage
                )
                if (!isDownloadingThis && !isCompletedThis) {
                    Text(
                        text = "Tekan \"Update & Install\" untuk mengunduh APK langsung di dalam aplikasi tanpa keluar ke Google Drive atau browser.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (!isDownloadingThis && !isCompletedThis) {
                Button(
                    onClick = {
                        AppUpdateDownloader.startDownload(context, release)
                    },
                    modifier = Modifier.testTag("dialog_update_install_button")
                ) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Update & Install")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!isDownloadingThis) {
                    TextButton(
                        onClick = {
                            copyUpdateLinkToClipboard(context, normalizeApkDownloadUrl(release.downloadUrl), onMessage)
                        }
                    ) {
                        Text("Salin Link")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isDownloadingThis) "Sembunyikan" else "Nanti")
                }
            }
        }
    )
}
