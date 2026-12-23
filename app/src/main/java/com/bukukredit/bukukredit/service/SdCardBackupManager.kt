package com.bukukredit.bukukredit.service

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.bukukredit.bukukredit.data.preferences.MmkvEngine
import com.bukukredit.bukukredit.data.preferences.MmkvKvBucket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SdCardBackupPreferences(
    val customTreeUri: String = "",
    val customFolderLabel: String = "",
    val autoBackupEnabled: Boolean = false,
    val lastBackupAtMillis: Long = 0L,
    val lastBackupFileName: String = "",
    val lastBackupLocationLabel: String = "",
    val lastExcelFileName: String = "",
    val lastPhotoFolderLabel: String = "",
    val lastPhotoCount: Int = 0
)

data class LocalBackupFile(
    val uri: Uri,
    val name: String,
    val modifiedAtMillis: Long,
    val sizeBytes: Long,
    val locationLabel: String
)

data class LocalBackupBundleResult(
    val jsonFile: LocalBackupFile,
    val excelFileName: String,
    val photoCount: Int,
    val photoFolderLabel: String
)

private data class SafFolderTarget(
    val treeUri: Uri,
    val folderDocId: String,
    val folderUri: Uri,
    val displayLabel: String
)

class SdCardBackupManager(private val context: Context) {
    private val kv: MmkvKvBucket = MmkvEngine.bucket(context.applicationContext, MMKV_SD_BACKUP_ID)
    private val sharedPrefsState: MutableStateFlow<SdCardBackupPreferences> = getOrCreatePrefsState(kv)

    companion object {
        const val FOLDER_NAME = "Buku Kredit"
        const val PHOTO_FOLDER_NAME = "Foto Buku Kredit"
        private const val MMKV_SD_BACKUP_ID = "bukukredit_sdcard_backup_mmkv"
        private const val AUTO_BACKUP_JSON_NAME = "BukuKredit_Auto_Terbaru.json"
        private const val AUTO_BACKUP_EXCEL_NAME = "BukuKredit_Auto_Terbaru.xlsx"
        private const val MIME_JSON = "application/json"
        const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        const val MIME_PDF = "application/pdf"

        private const val KEY_TREE_URI = "sd_tree_uri"
        private const val KEY_FOLDER_LABEL = "sd_folder_label"
        private const val KEY_AUTO_BACKUP = "sd_auto_backup_enabled"
        private const val KEY_LAST_AT = "sd_last_backup_at"
        private const val KEY_LAST_NAME = "sd_last_backup_name"
        private const val KEY_LAST_LOCATION = "sd_last_backup_location"
        private const val KEY_LAST_EXCEL = "sd_last_excel_name"
        private const val KEY_LAST_PHOTO_FOLDER = "sd_last_photo_folder"
        private const val KEY_LAST_PHOTO_COUNT = "sd_last_photo_count"

        @Volatile
        private var prefsStateInstance: MutableStateFlow<SdCardBackupPreferences>? = null

        private fun getOrCreatePrefsState(kv: MmkvKvBucket): MutableStateFlow<SdCardBackupPreferences> {
            prefsStateInstance?.let { return it }
            return synchronized(this) {
                prefsStateInstance?.let { return it }
                MutableStateFlow(readPrefsFromBucket(kv)).also { prefsStateInstance = it }
            }
        }

        private fun readPrefsFromBucket(kv: MmkvKvBucket): SdCardBackupPreferences {
            return SdCardBackupPreferences(
                customTreeUri = kv.getString(KEY_TREE_URI, ""),
                customFolderLabel = kv.getString(KEY_FOLDER_LABEL, ""),
                autoBackupEnabled = kv.getBoolean(KEY_AUTO_BACKUP, false),
                lastBackupAtMillis = kv.getLong(KEY_LAST_AT, 0L),
                lastBackupFileName = kv.getString(KEY_LAST_NAME, ""),
                lastBackupLocationLabel = kv.getString(KEY_LAST_LOCATION, ""),
                lastExcelFileName = kv.getString(KEY_LAST_EXCEL, ""),
                lastPhotoFolderLabel = kv.getString(KEY_LAST_PHOTO_FOLDER, ""),
                lastPhotoCount = kv.getInt(KEY_LAST_PHOTO_COUNT, 0)
            )
        }
    }

    val preferencesFlow: StateFlow<SdCardBackupPreferences> = sharedPrefsState.asStateFlow()

    fun supportsDirectMediaStoreFolder(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    suspend fun needsCustomFolderSelection(): Boolean {
        if (supportsDirectMediaStoreFolder()) return false
        val prefs = preferencesFlow.value
        return !hasPersistedTreePermission(prefs.customTreeUri)
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        val updated = kv.withLock {
            kv.write { putBoolean(KEY_AUTO_BACKUP, enabled) }
            sharedPrefsState.value.copy(autoBackupEnabled = enabled)
        }
        sharedPrefsState.value = updated
    }

    suspend fun configureCustomRootTree(treeUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                resolver.takePersistableUriPermission(treeUri, takeFlags)
            }
            val target = ensureSafSubfolder(treeUri, FOLDER_NAME)
                ?: return@withContext Result.failure(
                    IllegalStateException("Tidak dapat membuat folder \"$FOLDER_NAME\" di lokasi yang dipilih.")
                )
            ensureSafPhotoFolder(treeUri, target)
            val updated = kv.withLock {
                kv.write {
                    putString(KEY_TREE_URI, treeUri.toString())
                    putString(KEY_FOLDER_LABEL, target.displayLabel)
                }
                sharedPrefsState.value.copy(
                    customTreeUri = treeUri.toString(),
                    customFolderLabel = target.displayLabel
                )
            }
            sharedPrefsState.value = updated
            Result.success(target.displayLabel)
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "Gagal mengakses lokasi SD Card / Memori: ${e.localizedMessage ?: "izin tidak tersedia"}"
                )
            )
        }
    }

    suspend fun resetToDefaultFolder() {
        val current = preferencesFlow.value
        if (current.customTreeUri.isNotBlank()) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(current.customTreeUri),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
        }
        val updated = kv.withLock {
            kv.write {
                remove(KEY_TREE_URI)
                remove(KEY_FOLDER_LABEL)
            }
            sharedPrefsState.value.copy(customTreeUri = "", customFolderLabel = "")
        }
        sharedPrefsState.value = updated
    }

    suspend fun saveBackupBundle(
        bundle: BackupBundle,
        isAutoBackup: Boolean = false
    ): Result<LocalBackupBundleResult> = withContext(Dispatchers.IO) {
        try {
            val prefs = preferencesFlow.value
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val jsonName = if (isAutoBackup) AUTO_BACKUP_JSON_NAME else "BukuKredit_Backup_$stamp.json"
            val excelName = if (isAutoBackup) AUTO_BACKUP_EXCEL_NAME else "BukuKredit_Backup_$stamp.xlsx"

            val result = if (hasPersistedTreePermission(prefs.customTreeUri)) {
                val treeUri = Uri.parse(prefs.customTreeUri)
                val dataTarget = ensureSafSubfolder(treeUri, FOLDER_NAME)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Folder \"$FOLDER_NAME\" tidak dapat diakses atau dibuat.")
                    )
                val jsonFile = writeBytesToSafFolder(
                    target = dataTarget,
                    fileName = jsonName,
                    mimeType = MIME_JSON,
                    bytes = bundle.jsonContent.toByteArray(Charsets.UTF_8),
                    overwriteExisting = isAutoBackup
                ).getOrThrow()

                writeBytesToSafFolder(
                    target = dataTarget,
                    fileName = excelName,
                    mimeType = MIME_XLSX,
                    bytes = bundle.excelBytes,
                    overwriteExisting = isAutoBackup
                ).getOrThrow()

                val photoTarget = ensureSafPhotoFolder(treeUri, dataTarget)
                var savedPhotos = 0
                if (photoTarget != null) {
                    bundle.photos.forEach { photo ->
                        if (upsertPhotoToSafFolder(photoTarget, photo)) {
                            savedPhotos++
                        }
                    }
                }
                LocalBackupBundleResult(
                    jsonFile = jsonFile,
                    excelFileName = excelName,
                    photoCount = savedPhotos,
                    photoFolderLabel = photoTarget?.displayLabel ?: "${dataTarget.displayLabel} / Foto"
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val jsonFile = saveToMediaStoreDocumentsFolder(
                    fileName = jsonName,
                    mimeType = MIME_JSON,
                    bytes = bundle.jsonContent.toByteArray(Charsets.UTF_8),
                    overwriteExisting = isAutoBackup
                ).getOrThrow()

                saveToMediaStoreDocumentsFolder(
                    fileName = excelName,
                    mimeType = MIME_XLSX,
                    bytes = bundle.excelBytes,
                    overwriteExisting = isAutoBackup
                ).getOrThrow()

                var savedPhotos = 0
                bundle.photos.forEach { photo ->
                    if (upsertPhotoToMediaStorePicturesFolder(photo)) {
                        savedPhotos++
                    }
                }
                val photoFolderLabel = "${Environment.DIRECTORY_PICTURES}/$PHOTO_FOLDER_NAME"
                LocalBackupBundleResult(
                    jsonFile = jsonFile,
                    excelFileName = excelName,
                    photoCount = savedPhotos,
                    photoFolderLabel = photoFolderLabel
                )
            } else {
                return@withContext Result.failure(
                    IllegalStateException("Pilih lokasi SD Card / Memori terlebih dahulu untuk membuat folder \"$FOLDER_NAME\".")
                )
            }

            val updated = kv.withLock {
                kv.write {
                    putLong(KEY_LAST_AT, result.jsonFile.modifiedAtMillis)
                    putString(KEY_LAST_NAME, result.jsonFile.name)
                    putString(KEY_LAST_LOCATION, result.jsonFile.locationLabel)
                    putString(KEY_LAST_EXCEL, result.excelFileName)
                    putString(KEY_LAST_PHOTO_FOLDER, result.photoFolderLabel)
                    putInt(KEY_LAST_PHOTO_COUNT, result.photoCount)
                }
                sharedPrefsState.value.copy(
                    lastBackupAtMillis = result.jsonFile.modifiedAtMillis,
                    lastBackupFileName = result.jsonFile.name,
                    lastBackupLocationLabel = result.jsonFile.locationLabel,
                    lastExcelFileName = result.excelFileName,
                    lastPhotoFolderLabel = result.photoFolderLabel,
                    lastPhotoCount = result.photoCount
                )
            }
            sharedPrefsState.value = updated

            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveAgreementPdf(
        fileName: String,
        pdfBytes: ByteArray
    ): Result<LocalBackupFile> = withContext(Dispatchers.IO) {
        try {
            val prefs = preferencesFlow.value
            val safeName = if (fileName.endsWith(".pdf", ignoreCase = true)) fileName else "$fileName.pdf"
            if (hasPersistedTreePermission(prefs.customTreeUri)) {
                val treeUri = Uri.parse(prefs.customTreeUri)
                val dataTarget = ensureSafSubfolder(treeUri, FOLDER_NAME)
                    ?: return@withContext Result.failure(
                        IllegalStateException("Folder \"$FOLDER_NAME\" tidak dapat diakses atau dibuat.")
                    )
                writeBytesToSafFolder(
                    target = dataTarget,
                    fileName = safeName,
                    mimeType = MIME_PDF,
                    bytes = pdfBytes,
                    overwriteExisting = true
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToMediaStoreDocumentsFolder(
                    fileName = safeName,
                    mimeType = MIME_PDF,
                    bytes = pdfBytes,
                    overwriteExisting = true
                )
            } else {
                Result.failure(
                    IllegalStateException("Pilih lokasi folder SD Card / Memori terlebih dahulu di Pengaturan Backup.")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun listBackups(): Result<List<LocalBackupFile>> = withContext(Dispatchers.IO) {
        try {
            val prefs = preferencesFlow.value
            if (hasPersistedTreePermission(prefs.customTreeUri)) {
                val treeUri = Uri.parse(prefs.customTreeUri)
                return@withContext listFromSafFolder(treeUri)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                return@withContext listFromMediaStoreDocumentsFolder()
            }
            Result.success(emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun readBackupContent(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (content.isNullOrBlank()) {
                Result.failure(IllegalStateException("File backup kosong atau tidak dapat dibaca."))
            } else {
                Result.success(content)
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Gagal membaca file backup: ${e.localizedMessage ?: "akses ditolak"}")
            )
        }
    }

    suspend fun deleteBackup(file: LocalBackupFile): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val deleted = if (DocumentsContract.isDocumentUri(context, file.uri)) {
                DocumentsContract.deleteDocument(resolver, file.uri)
            } else {
                resolver.delete(file.uri, null, null) > 0
            }
            if (deleted) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("File tidak dapat dihapus."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun hasPersistedTreePermission(uriString: String): Boolean {
        if (uriString.isBlank()) return false
        val target = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        return context.contentResolver.persistedUriPermissions.any { perm ->
            perm.uri == target && perm.isReadPermission && perm.isWritePermission
        }
    }

    private fun ensureSafSubfolder(
        treeUri: Uri,
        folderName: String,
        parentDocIdOverride: String? = null,
        parentDisplayOverride: String? = null
    ): SafFolderTarget? {
        val resolver = context.contentResolver
        val rootDocId = parentDocIdOverride ?: DocumentsContract.getTreeDocumentId(treeUri)
        val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
        val rootName = parentDisplayOverride ?: queryDocumentDisplayName(rootDocUri).ifBlank { "SD Card / Memori" }

        if (parentDocIdOverride == null && rootName.equals(folderName, ignoreCase = true)) {
            return SafFolderTarget(
                treeUri = treeUri,
                folderDocId = rootDocId,
                folderUri = rootDocUri,
                displayLabel = folderName
            )
        }

        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                val docId = if (idIdx >= 0) cursor.getString(idIdx) else null
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                if (!docId.isNullOrBlank() &&
                    mime == DocumentsContract.Document.MIME_TYPE_DIR &&
                    name.equals(folderName, ignoreCase = true)
                ) {
                    val folderUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    return SafFolderTarget(
                        treeUri = treeUri,
                        folderDocId = docId,
                        folderUri = folderUri,
                        displayLabel = "$rootName / $folderName"
                    )
                }
            }
        }

        val createdUri = DocumentsContract.createDocument(
            resolver,
            rootDocUri,
            DocumentsContract.Document.MIME_TYPE_DIR,
            folderName
        ) ?: return null

        val createdDocId = DocumentsContract.getDocumentId(createdUri)
        return SafFolderTarget(
            treeUri = treeUri,
            folderDocId = createdDocId,
            folderUri = createdUri,
            displayLabel = "$rootName / $folderName"
        )
    }

    private fun ensureSafPhotoFolder(treeUri: Uri, dataTarget: SafFolderTarget): SafFolderTarget? {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        return if (dataTarget.folderDocId == rootDocId) {
            // User directly picked "Buku Kredit" folder; keep photos separated inside "Foto" subfolder
            ensureSafSubfolder(
                treeUri = treeUri,
                folderName = "Foto",
                parentDocIdOverride = dataTarget.folderDocId,
                parentDisplayOverride = dataTarget.displayLabel
            )
        } else {
            // Keep photos in a dedicated separate sibling folder "Foto Buku Kredit"
            ensureSafSubfolder(treeUri = treeUri, folderName = PHOTO_FOLDER_NAME)
        }
    }

    private fun queryDocumentDisplayName(docUri: Uri): String {
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        return runCatching {
            context.contentResolver.query(docUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx).orEmpty() else ""
                } else ""
            }.orEmpty()
        }.getOrDefault("")
    }

    private fun writeBytesToSafFolder(
        target: SafFolderTarget,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        overwriteExisting: Boolean
    ): Result<LocalBackupFile> {
        val resolver = context.contentResolver
        var targetDocUri: Uri? = null
        if (overwriteExisting) {
            val existing = findChildDocument(target.treeUri, target.folderDocId, fileName)
            if (existing != null) {
                targetDocUri = existing.first
            }
        }

        if (targetDocUri == null) {
            targetDocUri = DocumentsContract.createDocument(
                resolver,
                target.folderUri,
                mimeType,
                fileName
            )
        }

        val fileUri = targetDocUri
            ?: return Result.failure(IllegalStateException("Gagal membuat file $fileName di \"${target.displayLabel}\"."))

        val mode = if (overwriteExisting) "wt" else "w"
        resolver.openOutputStream(fileUri, mode)?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: return Result.failure(IllegalStateException("Gagal menulis isi file $fileName."))

        return Result.success(
            LocalBackupFile(
                uri = fileUri,
                name = fileName,
                modifiedAtMillis = System.currentTimeMillis(),
                sizeBytes = bytes.size.toLong(),
                locationLabel = target.displayLabel
            )
        )
    }

    private fun upsertPhotoToSafFolder(
        target: SafFolderTarget,
        photo: BackupPhotoAsset
    ): Boolean {
        val existing = findChildDocument(target.treeUri, target.folderDocId, photo.fileName)
        if (existing != null && existing.second == photo.bytes.size.toLong()) {
            return true
        }
        val resolver = context.contentResolver
        val fileUri = existing?.first ?: DocumentsContract.createDocument(
            resolver,
            target.folderUri,
            photo.mimeType,
            photo.fileName
        ) ?: return false
        val mode = if (existing != null) "wt" else "w"
        return runCatching {
            resolver.openOutputStream(fileUri, mode)?.use { out ->
                out.write(photo.bytes)
                out.flush()
            } != null
        }.getOrDefault(false)
    }

    private fun findChildDocument(treeUri: Uri, folderDocId: String, fileName: String): Pair<Uri, Long>? {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, folderDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_SIZE
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            while (cursor.moveToNext()) {
                val id = if (idIdx >= 0) cursor.getString(idIdx) else null
                val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else -1L
                if (!id.isNullOrBlank() && name.equals(fileName, ignoreCase = true)) {
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, id) to size
                }
            }
        }
        return null
    }

    private fun listFromSafFolder(treeUri: Uri): Result<List<LocalBackupFile>> {
        val target = ensureSafSubfolder(treeUri, FOLDER_NAME)
            ?: return Result.success(emptyList())
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, target.folderDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE
        )
        val items = mutableListOf<LocalBackupFile>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            while (cursor.moveToNext()) {
                val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else continue
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                if (!name.endsWith(".json", ignoreCase = true)) continue
                val modified = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                items.add(
                    LocalBackupFile(
                        uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId),
                        name = name,
                        modifiedAtMillis = modified,
                        sizeBytes = size,
                        locationLabel = target.displayLabel
                    )
                )
            }
        }
        return Result.success(items.sortedByDescending { it.modifiedAtMillis })
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToMediaStoreDocumentsFolder(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        overwriteExisting: Boolean
    ): Result<LocalBackupFile> {
        val resolver = context.contentResolver
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val relativeFolder = "${Environment.DIRECTORY_DOCUMENTS}/$FOLDER_NAME"

        if (overwriteExisting) {
            val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
            val selectionArgs = arrayOf("$relativeFolder%", fileName)
            runCatching {
                resolver.delete(collection, selection, selectionArgs)
            }
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativeFolder)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val uri = resolver.insert(collection, values)
            ?: return Result.failure(IllegalStateException("Gagal membuat file $fileName di $relativeFolder"))

        try {
            resolver.openOutputStream(uri, "w")?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: throw IllegalStateException("Tidak dapat membuka file backup untuk ditulis.")

            val commit = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(uri, commit, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            return Result.failure(e)
        }

        return Result.success(
            LocalBackupFile(
                uri = uri,
                name = fileName,
                modifiedAtMillis = System.currentTimeMillis(),
                sizeBytes = bytes.size.toLong(),
                locationLabel = relativeFolder
            )
        )
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun upsertPhotoToMediaStorePicturesFolder(photo: BackupPhotoAsset): Boolean {
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val relativeFolder = "${Environment.DIRECTORY_PICTURES}/$PHOTO_FOLDER_NAME"

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.SIZE
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
        val selectionArgs = arrayOf("$relativeFolder%", photo.fileName)
        var existingSize = -1L
        var existingUri: Uri? = null
        runCatching {
            resolver.query(collection, projection, selection, selectionArgs, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idIdx = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                    val sizeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                    if (idIdx >= 0) {
                        existingUri = ContentUris.withAppendedId(collection, cursor.getLong(idIdx))
                    }
                    if (sizeIdx >= 0) {
                        existingSize = cursor.getLong(sizeIdx)
                    }
                }
            }
        }
        if (existingUri != null && existingSize == photo.bytes.size.toLong()) {
            return true
        }
        existingUri?.let { uriToDelete ->
            runCatching { resolver.delete(uriToDelete, null, null) }
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, photo.fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, photo.mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativeFolder)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: return false
        return try {
            resolver.openOutputStream(uri, "w")?.use { out ->
                out.write(photo.bytes)
                out.flush()
            } ?: throw IllegalStateException("Gagal menulis foto")
            val commit = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(uri, commit, null, null)
            true
        } catch (_: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            false
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun listFromMediaStoreDocumentsFolder(): Result<List<LocalBackupFile>> {
        val resolver = context.contentResolver
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val relativeFolder = "${Environment.DIRECTORY_DOCUMENTS}/$FOLDER_NAME"
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.RELATIVE_PATH
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("$relativeFolder%", "%.json")
        val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"

        val items = mutableListOf<LocalBackupFile>()
        resolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
            val nameIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
            val modIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
            val sizeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
            val pathIdx = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
            while (cursor.moveToNext()) {
                val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else continue
                val modSec = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                val relPath = if (pathIdx >= 0) cursor.getString(pathIdx).orEmpty().trimEnd('/') else "Documents/$FOLDER_NAME"
                items.add(
                    LocalBackupFile(
                        uri = ContentUris.withAppendedId(collection, id),
                        name = name,
                        modifiedAtMillis = modSec * 1000L,
                        sizeBytes = size,
                        locationLabel = relPath
                    )
                )
            }
        }
        return Result.success(items)
    }
}
