package com.bukukredit.bukukredit.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SdStorage
import com.bukukredit.bukukredit.ui.theme.MonetAlertDialog as AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.service.BackupBundle
import com.bukukredit.bukukredit.service.LocalBackupFile
import com.bukukredit.bukukredit.service.SdCardBackupManager
import com.bukukredit.bukukredit.service.SdCardBackupPreferences
import kotlinx.coroutines.launch

private enum class SdCardPendingAction {
    BACKUP_MANUAL,
    BACKUP_ENABLE_AUTO,
    LIST_RESTORE
}

@Composable
fun SdCardBackupCard(
    sdCardManager: SdCardBackupManager,
    onBuildBackupBundle: (photoFolderHint: String) -> BackupBundle?,
    onRestoreJson: (String) -> Unit,
    onMessage: (String) -> Unit,
    canRestore: Boolean = true
) {
    val scope = rememberCoroutineScope()
    val prefs by sdCardManager.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = SdCardBackupPreferences()
    )

    var isBusy by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<SdCardPendingAction?>(null) }
    var backupListDialog by remember { mutableStateOf<List<LocalBackupFile>?>(null) }
    var confirmRestoreFile by remember { mutableStateOf<LocalBackupFile?>(null) }

    val activePhotoHint = when {
        prefs.customTreeUri.isNotBlank() ->
            if (prefs.customFolderLabel == SdCardBackupManager.FOLDER_NAME) "${SdCardBackupManager.FOLDER_NAME} / Foto"
            else "${prefs.customFolderLabel.substringBefore(" / ").ifBlank { "SD Card" }} / ${SdCardBackupManager.PHOTO_FOLDER_NAME}"
        sdCardManager.supportsDirectMediaStoreFolder() ->
            "Pictures / ${SdCardBackupManager.PHOTO_FOLDER_NAME}"
        else -> SdCardBackupManager.PHOTO_FOLDER_NAME
    }

    fun runSaveBackup(isAutoSnapshot: Boolean) {
        scope.launch {
            isBusy = true
            val bundle = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                onBuildBackupBundle(activePhotoHint)
            }
            if (bundle == null) {
                isBusy = false
                onMessage("Data belum siap dicadangkan")
                return@launch
            }
            val res = sdCardManager.saveBackupBundle(bundle, isAutoBackup = isAutoSnapshot)
            isBusy = false
            res.onSuccess { saved ->
                val photoInfo = if (saved.photoCount > 0) {
                    ", ${saved.photoCount} foto di ${saved.photoFolderLabel}"
                } else {
                    ""
                }
                onMessage(
                    if (isAutoSnapshot) {
                        "Auto-backup aktif: JSON + Excel di ${saved.jsonFile.locationLabel}$photoInfo"
                    } else {
                        "Backup JSON + Excel tersimpan di ${saved.jsonFile.locationLabel}$photoInfo"
                    }
                )
            }.onFailure { err ->
                onMessage(err.localizedMessage ?: "Gagal menyimpan backup ke memori / SD Card")
            }
        }
    }

    fun runListBackups() {
        scope.launch {
            isBusy = true
            val res = sdCardManager.listBackups()
            isBusy = false
            res.onSuccess { files ->
                backupListDialog = files
            }.onFailure { err ->
                onMessage(err.localizedMessage ?: "Gagal membuka daftar backup di memori")
            }
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        val actionToResume = pendingAction
        pendingAction = null
        if (treeUri != null) {
            scope.launch {
                isBusy = true
                val configRes = sdCardManager.configureCustomRootTree(treeUri)
                isBusy = false
                configRes.onSuccess { label ->
                    onMessage("Folder \"$label\" siap digunakan")
                    when (actionToResume) {
                        SdCardPendingAction.BACKUP_MANUAL -> runSaveBackup(isAutoSnapshot = false)
                        SdCardPendingAction.BACKUP_ENABLE_AUTO -> {
                            sdCardManager.setAutoBackupEnabled(true)
                            runSaveBackup(isAutoSnapshot = true)
                        }
                        SdCardPendingAction.LIST_RESTORE -> runListBackups()
                        null -> Unit
                    }
                }.onFailure { err ->
                    onMessage(err.localizedMessage ?: "Gagal membuat folder Buku Kredit")
                }
            }
        } else if (actionToResume != null) {
            onMessage("Pemilihan folder SD Card / memori dibatalkan")
        }
    }

    val manualJsonPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                val readRes = sdCardManager.readBackupContent(uri)
                isBusy = false
                readRes.onSuccess { content ->
                    backupListDialog = null
                    onRestoreJson(content)
                }.onFailure { err ->
                    onMessage(err.localizedMessage ?: "Gagal membaca file backup")
                }
            }
        }
    }

    val activeFolderText = when {
        prefs.customTreeUri.isNotBlank() -> "JSON & Excel: ${prefs.customFolderLabel}"
        sdCardManager.supportsDirectMediaStoreFolder() ->
            "JSON & Excel: Documents / ${SdCardBackupManager.FOLDER_NAME}"
        else -> "Pilih SD Card atau memori perangkat untuk membuat folder \"${SdCardBackupManager.FOLDER_NAME}\""
    }

    val backupSubtitle = when {
        prefs.autoBackupEnabled && prefs.lastBackupAtMillis > 0L ->
            "Auto-backup aktif • ${FormatUtils.formatDateTime(prefs.lastBackupAtMillis)}"
        prefs.autoBackupEnabled ->
            "Auto-backup aktif • JSON, Excel & Foto"
        prefs.lastBackupAtMillis > 0L ->
            "Terakhir: ${FormatUtils.formatDateTime(prefs.lastBackupAtMillis)}"
        else -> "Simpan JSON, Excel (.xlsx) & foto ke SD Card / memori"
    }

    CollapsibleSettingsDropdownCard(
        title = "Backup Memori / SD Card",
        subtitle = backupSubtitle,
        icon = Icons.Rounded.SdStorage,
        badgeText = if (prefs.autoBackupEnabled) "Auto ON" else SdCardBackupManager.FOLDER_NAME,
        headerTestTag = "settings_dropdown_sdcard_backup"
    ) {

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeFolderText,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Foto & TTD terpisah: $activePhotoHint",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (prefs.lastBackupAtMillis > 0L) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append("Terakhir: ${FormatUtils.formatDateTime(prefs.lastBackupAtMillis)}")
                                    if (prefs.lastExcelFileName.isNotBlank()) {
                                        append(" • JSON & Excel")
                                    }
                                    if (prefs.lastPhotoCount > 0) {
                                        append(" • ${prefs.lastPhotoCount} foto")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Otomatis membuat file JSON + Excel (.xlsx) & memisahkan foto di folder tersendiri.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Backup Otomatis (JSON, Excel & Foto)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Simpan otomatis JSON + Excel di \"${SdCardBackupManager.FOLDER_NAME}\" & foto terpisah di \"$activePhotoHint\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = prefs.autoBackupEnabled,
                    onCheckedChange = { checked ->
                        scope.launch {
                            if (checked) {
                                if (sdCardManager.needsCustomFolderSelection()) {
                                    pendingAction = SdCardPendingAction.BACKUP_ENABLE_AUTO
                                    onMessage("Pilih memori / SD Card untuk membuat folder \"${SdCardBackupManager.FOLDER_NAME}\"")
                                    folderPickerLauncher.launch(null)
                                } else {
                                    sdCardManager.setAutoBackupEnabled(true)
                                    runSaveBackup(isAutoSnapshot = true)
                                }
                            } else {
                                sdCardManager.setAutoBackupEnabled(false)
                                onMessage("Backup otomatis memori / SD Card dimatikan")
                            }
                        }
                    },
                    modifier = Modifier.testTag("sd_auto_backup_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            if (sdCardManager.needsCustomFolderSelection()) {
                                pendingAction = SdCardPendingAction.BACKUP_MANUAL
                                onMessage("Pilih memori / SD Card untuk membuat folder \"${SdCardBackupManager.FOLDER_NAME}\"")
                                folderPickerLauncher.launch(null)
                            } else {
                                runSaveBackup(isAutoSnapshot = false)
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("backup_sdcard_now_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup Sekarang", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (canRestore) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                if (sdCardManager.needsCustomFolderSelection()) {
                                    pendingAction = SdCardPendingAction.LIST_RESTORE
                                    onMessage("Pilih lokasi folder \"${SdCardBackupManager.FOLDER_NAME}\" di SD Card")
                                    folderPickerLauncher.launch(null)
                                } else {
                                    runListBackups()
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("restore_sdcard_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pulihkan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    pendingAction = null
                    folderPickerLauncher.launch(null)
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("choose_sdcard_folder_button")
            ) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (prefs.customTreeUri.isBlank()) {
                        "Pilih Lokasi SD Card & Buat Folder ${SdCardBackupManager.FOLDER_NAME}"
                    } else {
                        "Ubah Lokasi SD Card / Memori"
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (prefs.customTreeUri.isNotBlank() && sdCardManager.supportsDirectMediaStoreFolder()) {
                TextButton(
                    onClick = {
                        scope.launch {
                            sdCardManager.resetToDefaultFolder()
                            onMessage("Kembali ke folder default Documents / ${SdCardBackupManager.FOLDER_NAME}")
                        }
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Gunakan Folder Default (Documents/${SdCardBackupManager.FOLDER_NAME})")
                }
            }
    }

    backupListDialog?.let { files ->
        AlertDialog(
            onDismissRequest = { backupListDialog = null },
            title = { Text("Backup di Folder ${SdCardBackupManager.FOLDER_NAME}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (files.isEmpty()) {
                        Text(
                            text = "Belum ada file backup (.json) di folder \"${SdCardBackupManager.FOLDER_NAME}\". Anda dapat membuat backup baru atau mencari file dari penyimpanan lain.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        LazyColumn(modifier = Modifier.height(240.dp)) {
                            items(files, key = { it.uri.toString() }) { file ->
                                val sizeKb = ((file.sizeBytes + 1023L) / 1024L).coerceAtLeast(1L)
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            text = file.name,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    supportingContent = {
                                        Text("${FormatUtils.formatDateTime(file.modifiedAtMillis)} • ${sizeKb} KB")
                                    },
                                    trailingContent = {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    sdCardManager.deleteBackup(file)
                                                        .onSuccess {
                                                            backupListDialog = files.filterNot { it.uri == file.uri }
                                                            onMessage("File ${file.name} dihapus")
                                                        }
                                                        .onFailure { err ->
                                                            onMessage(err.localizedMessage ?: "Gagal menghapus file")
                                                        }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Hapus file backup ${file.name}",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    },
                                    modifier = Modifier.clickable {
                                        confirmRestoreFile = file
                                    }
                                )
                                HorizontalDivider()
                            }
                        }
                    }
                    TextButton(
                        onClick = {
                            manualJsonPickerLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Text("Cari File (.json) di Penyimpanan Lain")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { backupListDialog = null }) {
                    Text("Tutup")
                }
            }
        )
    }

    confirmRestoreFile?.let { file ->
        AlertDialog(
            onDismissRequest = { confirmRestoreFile = null },
            title = { Text("Pulihkan Data Backup?") },
            text = {
                Text("Data dari \"${file.name}\" (${FormatUtils.formatDateTime(file.modifiedAtMillis)}) akan dipulihkan ke buku kredit aktif Anda.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmRestoreFile = null
                        backupListDialog = null
                        scope.launch {
                            isBusy = true
                            val res = sdCardManager.readBackupContent(file.uri)
                            isBusy = false
                            res.onSuccess { json ->
                                onRestoreJson(json)
                            }.onFailure { err ->
                                onMessage(err.localizedMessage ?: "Gagal memulihkan file backup")
                            }
                        }
                    }
                ) {
                    Text("Pulihkan Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestoreFile = null }) {
                    Text("Batal")
                }
            }
        )
    }
}
