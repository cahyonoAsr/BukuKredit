package com.bukukredit.bukukredit.service

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import com.bukukredit.bukukredit.data.model.OnlinePortalApkRelease
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.coroutineContext

/**
 * Metadata for an Online Application APK file downloaded and persisted inside the app's
 * private storage (`filesDir/online_portal_apks`).
 */
data class LocalSavedPortalApk(
    val releaseId: String,
    val displayFileName: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val savedAtMillis: Long
)

sealed interface OnlinePortalApkDownloadState {
    data object Idle : OnlinePortalApkDownloadState

    data class Connecting(
        val releaseId: String,
        val versionName: String,
        val fileName: String,
        val statusText: String = "Menghubungkan ke Google Drive..."
    ) : OnlinePortalApkDownloadState

    data class Downloading(
        val releaseId: String,
        val versionName: String,
        val fileName: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progress: Float?,
        val speedBytesPerSec: Long
    ) : OnlinePortalApkDownloadState

    data class Completed(
        val releaseId: String,
        val versionName: String,
        val fileName: String,
        val savedApk: LocalSavedPortalApk,
        val completionNonce: Long
    ) : OnlinePortalApkDownloadState

    data class Error(
        val releaseId: String,
        val versionName: String,
        val fileName: String,
        val message: String
    ) : OnlinePortalApkDownloadState
}

/**
 * Persistent in-app downloader, storage manager, and FileProvider sharer for
 * "APK Pengajuan Online".
 *
 * Downloads directly from Google Drive / HTTPS inside the app (zero browser redirect,
 * zero storage permissions), verifies the APK ZIP magic header, saves the file inside
 * `filesDir/online_portal_apks` so it persists across restarts, and lets Super Admin
 * share/send, install, or delete saved APK files cleanly.
 */
object OnlinePortalApkManager {
    private const val STORAGE_DIR_NAME = "online_portal_apks"
    private const val ID_SEPARATOR = "__"
    private const val MAX_REDIRECTS = 10
    private const val MAX_APK_BYTES = 250L * 1024L * 1024L
    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 45_000
    private const val PROGRESS_EMIT_INTERVAL_MS = 120L
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val DRIVE_FILE_REGEX = Regex("https://drive\\.google\\.com/file/d/([a-zA-Z0-9_-]+)")
    private val DRIVE_OPEN_REGEX = Regex("https://drive\\.google\\.com/open\\?[^#]*\\bid=([a-zA-Z0-9_-]+)")
    private val DRIVE_UC_REGEX = Regex("https://drive\\.google\\.com/uc\\?[^#]*\\bid=([a-zA-Z0-9_-]+)")
    private val DRIVE_USERCONTENT_REGEX = Regex("https://drive\\.usercontent\\.google\\.com/download\\?[^#]*\\bid=([a-zA-Z0-9_-]+)")

    private val FORM_ACTION_REGEX = Regex("""<form[^>]*id=["']download-form["'][^>]*action=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val FALLBACK_FORM_ACTION_REGEX = Regex("""<form[^>]*action=["'](https://drive\.usercontent\.google\.com/download[^"']*)["']""", RegexOption.IGNORE_CASE)
    private val HIDDEN_INPUT_REGEX = Regex("""<input[^>]*type=["']hidden["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val ATTR_NAME_REGEX = Regex("""name=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val ATTR_VALUE_REGEX = Regex("""value=["']([^"']*)["']""", RegexOption.IGNORE_CASE)
    private val CONFIRM_HREF_REGEX = Regex("""href=["'](/uc\?export=download[^"']+|https://drive\.usercontent\.google\.com/download[^"']+)["']""", RegexOption.IGNORE_CASE)
    private val CONFIRM_TOKEN_REGEX = Regex("""confirm=([a-zA-Z0-9_-]+)""")
    private val UUID_TOKEN_REGEX = Regex("""uuid=([a-zA-Z0-9_-]+)""")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _downloadState = MutableStateFlow<OnlinePortalApkDownloadState>(OnlinePortalApkDownloadState.Idle)
    val downloadState: StateFlow<OnlinePortalApkDownloadState> = _downloadState.asStateFlow()

    private val _savedApksByReleaseId = MutableStateFlow<Map<String, LocalSavedPortalApk>>(emptyMap())
    val savedApksByReleaseId: StateFlow<Map<String, LocalSavedPortalApk>> = _savedApksByReleaseId.asStateFlow()

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    private var activeConnection: HttpURLConnection? = null

    @Volatile
    private var activeTempFile: File? = null

    private fun storageDir(context: Context): File =
        File(context.applicationContext.filesDir, STORAGE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun extractGoogleDriveFileId(rawUrl: String): String? {
        val clean = rawUrl.trim()
        return DRIVE_FILE_REGEX.find(clean)?.groupValues?.getOrNull(1)
            ?: DRIVE_OPEN_REGEX.find(clean)?.groupValues?.getOrNull(1)
            ?: DRIVE_UC_REGEX.find(clean)?.groupValues?.getOrNull(1)
            ?: DRIVE_USERCONTENT_REGEX.find(clean)?.groupValues?.getOrNull(1)
    }

    fun normalizeDirectApkUrl(rawUrl: String): String {
        val clean = rawUrl.trim()
        if (!clean.startsWith("https://")) return clean

        extractGoogleDriveFileId(clean)?.let { fileId ->
            return "https://drive.usercontent.google.com/download?id=$fileId&export=download&authuser=0&confirm=t"
        }

        if (clean.contains("dropbox.com", ignoreCase = true)) {
            return when {
                clean.contains("dl=0") -> clean.replace("dl=0", "dl=1")
                clean.contains("dl=1") -> clean
                clean.contains("?") -> "$clean&dl=1"
                else -> "$clean?dl=1"
            }
        }

        return clean
    }

    /**
     * Scans `filesDir/online_portal_apks` and refreshes the live StateFlow of locally persisted APKs.
     */
    fun refreshSavedApks(context: Context): Map<String, LocalSavedPortalApk> {
        val dir = storageDir(context)
        val result = LinkedHashMap<String, LocalSavedPortalApk>()
        val now = System.currentTimeMillis()
        val hasActiveDownload = activeJob?.isActive == true
        runCatching {
            dir.listFiles()?.forEach { file ->
                if (!hasActiveDownload &&
                    file.isFile &&
                    file.name.endsWith(".part", ignoreCase = true) &&
                    now - file.lastModified() > 30L * 60L * 1000L
                ) {
                    runCatching { file.delete() }
                }
            }
            dir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".apk", ignoreCase = true) && it.length() >= 1024L }
                ?.sortedByDescending { it.lastModified() }
                ?.forEach { file ->
                    val name = file.name
                    val sepIdx = name.indexOf(ID_SEPARATOR)
                    val releaseId = if (sepIdx > 0) name.substring(0, sepIdx) else name.removeSuffix(".apk")
                    val displayName = if (sepIdx > 0) name.substring(sepIdx + ID_SEPARATOR.length) else name
                    if (releaseId.isNotBlank() && !result.containsKey(releaseId)) {
                        result[releaseId] = LocalSavedPortalApk(
                            releaseId = releaseId,
                            displayFileName = displayName,
                            filePath = file.absolutePath,
                            fileSizeBytes = file.length(),
                            savedAtMillis = file.lastModified()
                        )
                    }
                }
        }
        _savedApksByReleaseId.value = result
        return result
    }

    fun startDownload(
        context: Context,
        release: OnlinePortalApkRelease,
        onSavedSizeResolved: ((Long) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        val releaseId = sanitizeIdSegment(release.id.ifBlank { "portal_${release.versionName}" })
        val versionName = release.versionName.ifBlank { "1.0.0" }
        val safeDisplayName = buildSafeApkFileName(release.apkFileName, versionName)
        val storedFileName = "$releaseId$ID_SEPARATOR$safeDisplayName"
        val normalizedUrl = normalizeDirectApkUrl(release.downloadUrl)

        if (!normalizedUrl.startsWith("https://", ignoreCase = true)) {
            _downloadState.value = OnlinePortalApkDownloadState.Error(
                releaseId = release.id.ifBlank { releaseId },
                versionName = versionName,
                fileName = safeDisplayName,
                message = "Tautan Google Drive / APK tidak valid (harus menggunakan HTTPS)."
            )
            return
        }

        cancelActiveDownloadInternal()

        val stateReleaseId = release.id.ifBlank { releaseId }
        _downloadState.value = OnlinePortalApkDownloadState.Connecting(
            releaseId = stateReleaseId,
            versionName = versionName,
            fileName = safeDisplayName,
            statusText = "Menghubungkan ke Google Drive..."
        )

        activeJob = scope.launch {
            var tempPartFile: File? = null
            try {
                val dir = storageDir(appContext)
                if (!dir.exists()) dir.mkdirs()
                tempPartFile = File(dir, ".tmp_${releaseId}_${System.currentTimeMillis()}.part")
                activeTempFile = tempPartFile
                if (tempPartFile.exists()) tempPartFile.delete()

                val cookies = LinkedHashMap<String, String>()
                var connection = openWithRedirects(
                    initialUrl = normalizedUrl,
                    cookies = cookies,
                    releaseId = stateReleaseId,
                    versionName = versionName,
                    fileName = safeDisplayName
                )

                val contentType = connection.contentType.orEmpty().lowercase(Locale.ROOT)
                if (contentType.contains("text/html") || contentType.contains("application/xhtml")) {
                    _downloadState.value = OnlinePortalApkDownloadState.Connecting(
                        releaseId = stateReleaseId,
                        versionName = versionName,
                        fileName = safeDisplayName,
                        statusText = "Memverifikasi konfirmasi unduhan Google Drive..."
                    )
                    val htmlSnippet = readSmallTextBody(connection)
                    val originalDriveId = extractGoogleDriveFileId(release.downloadUrl)
                    val confirmUrl = extractDriveConfirmUrl(htmlSnippet, originalDriveId)
                    connection.disconnect()
                    activeConnection = null

                    if (confirmUrl.isNullOrBlank()) {
                        throw IllegalStateException(
                            "File APK di Google Drive tidak dapat diunduh langsung. Pastikan izin berbagi diatur ke 'Siapa saja yang memiliki link'."
                        )
                    }

                    connection = openWithRedirects(
                        initialUrl = confirmUrl,
                        cookies = cookies,
                        releaseId = stateReleaseId,
                        versionName = versionName,
                        fileName = safeDisplayName
                    )
                    val secondType = connection.contentType.orEmpty().lowercase(Locale.ROOT)
                    if (secondType.contains("text/html") || secondType.contains("application/xhtml")) {
                        connection.disconnect()
                        activeConnection = null
                        throw IllegalStateException(
                            "Google Drive masih meminta login atau izin akses. Atur file menjadi 'Siapa saja yang memiliki link' terlebih dahulu."
                        )
                    }
                }

                val headerLength = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    connection.contentLengthLong
                } else {
                    connection.contentLength.toLong()
                }
                val totalBytes = when {
                    headerLength > 0L -> headerLength
                    release.apkFileSizeBytes > 0L -> release.apkFileSizeBytes
                    else -> -1L
                }

                var downloadedBytes = 0L
                val startTimeMs = System.currentTimeMillis()
                var lastEmitMs = 0L
                var lastSampleBytes = 0L
                var lastSampleTimeMs = startTimeMs
                var smoothedSpeed = 0L
                var verifiedApkMagic = false
                val magicHeader = ByteArray(4)
                var magicCollected = 0

                BufferedInputStream(connection.inputStream, 32 * 1024).use { input ->
                    FileOutputStream(tempPartFile).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val bytesRead = input.read(buffer)
                            if (bytesRead == -1) break
                            if (bytesRead == 0) continue

                            if (!verifiedApkMagic) {
                                val needed = (4 - magicCollected).coerceAtMost(bytesRead)
                                System.arraycopy(buffer, 0, magicHeader, magicCollected, needed)
                                magicCollected += needed
                                if (magicCollected == 4) {
                                    // APK files are ZIP archives starting with PK\x03\x04
                                    val isZipMagic =
                                        magicHeader[0] == 0x50.toByte() &&
                                            magicHeader[1] == 0x4B.toByte() &&
                                            magicHeader[2] == 0x03.toByte() &&
                                            magicHeader[3] == 0x04.toByte()
                                    if (!isZipMagic) {
                                        throw IllegalStateException(
                                            "Tautan tidak menghasilkan file APK yang valid. Pastikan file di Google Drive adalah file .apk publik."
                                        )
                                    }
                                    verifiedApkMagic = true
                                }
                            }

                            output.write(buffer, 0, bytesRead)
                            downloadedBytes += bytesRead
                            if (downloadedBytes > MAX_APK_BYTES) {
                                throw IllegalStateException(
                                    "Ukuran file APK melebihi batas keamanan maksimal (250 MB)."
                                )
                            }

                            val now = System.currentTimeMillis()
                            if (lastEmitMs == 0L || now - lastEmitMs >= PROGRESS_EMIT_INTERVAL_MS) {
                                val deltaMs = (now - lastSampleTimeMs).coerceAtLeast(1L)
                                val deltaBytes = (downloadedBytes - lastSampleBytes).coerceAtLeast(0L)
                                val instantSpeed = (deltaBytes * 1000L) / deltaMs
                                smoothedSpeed = if (smoothedSpeed == 0L) {
                                    instantSpeed
                                } else {
                                    ((smoothedSpeed * 7L) + (instantSpeed * 3L)) / 10L
                                }
                                if (deltaMs >= 500L) {
                                    lastSampleBytes = downloadedBytes
                                    lastSampleTimeMs = now
                                }
                                lastEmitMs = now

                                val effectiveTotal = if (totalBytes > 0L && downloadedBytes > totalBytes) {
                                    downloadedBytes
                                } else {
                                    totalBytes
                                }
                                val progress = if (effectiveTotal > 0L) {
                                    (downloadedBytes.toFloat() / effectiveTotal.toFloat()).coerceIn(0f, 0.99f)
                                } else {
                                    null
                                }

                                _downloadState.value = OnlinePortalApkDownloadState.Downloading(
                                    releaseId = stateReleaseId,
                                    versionName = versionName,
                                    fileName = safeDisplayName,
                                    downloadedBytes = downloadedBytes,
                                    totalBytes = effectiveTotal,
                                    progress = progress,
                                    speedBytesPerSec = smoothedSpeed
                                )
                            }
                        }
                        output.flush()
                    }
                }

                connection.disconnect()
                activeConnection = null

                if (downloadedBytes < 1024L || !verifiedApkMagic || !tempPartFile.exists() || tempPartFile.length() < 1024L) {
                    throw IllegalStateException(
                        "File yang diunduh terlalu kecil atau bukan file APK yang valid."
                    )
                }

                // Remove any older APK belonging to this same releaseId without touching tempPartFile
                deleteExistingFilesForReleaseId(dir, releaseId, excludeFile = tempPartFile)

                if (!dir.exists()) dir.mkdirs()
                val finalApkFile = File(dir, storedFileName)
                if (finalApkFile.exists()) finalApkFile.delete()
                val moved = tempPartFile.renameTo(finalApkFile)
                if (!moved) {
                    tempPartFile.inputStream().use { input ->
                        FileOutputStream(finalApkFile).use { output ->
                            input.copyTo(output, bufferSize = 32 * 1024)
                            output.flush()
                        }
                    }
                    runCatching { tempPartFile.delete() }
                }
                activeTempFile = null

                val savedApk = LocalSavedPortalApk(
                    releaseId = stateReleaseId,
                    displayFileName = safeDisplayName,
                    filePath = finalApkFile.absolutePath,
                    fileSizeBytes = finalApkFile.length(),
                    savedAtMillis = finalApkFile.lastModified()
                )
                refreshSavedApks(appContext)
                onSavedSizeResolved?.invoke(savedApk.fileSizeBytes)

                _downloadState.value = OnlinePortalApkDownloadState.Completed(
                    releaseId = stateReleaseId,
                    versionName = versionName,
                    fileName = safeDisplayName,
                    savedApk = savedApk,
                    completionNonce = System.currentTimeMillis()
                )
            } catch (_: CancellationException) {
                runCatching { tempPartFile?.delete() }
                activeTempFile = null
                if (_downloadState.value !is OnlinePortalApkDownloadState.Idle) {
                    _downloadState.value = OnlinePortalApkDownloadState.Idle
                }
            } catch (e: Exception) {
                runCatching { tempPartFile?.delete() }
                activeTempFile = null
                val friendlyMessage = e.message?.takeIf { it.isNotBlank() }
                    ?: "Gagal mengunduh file APK dari Google Drive. Periksa koneksi internet Anda lalu coba lagi."
                _downloadState.value = OnlinePortalApkDownloadState.Error(
                    releaseId = stateReleaseId,
                    versionName = versionName,
                    fileName = safeDisplayName,
                    message = friendlyMessage
                )
            } finally {
                runCatching { activeConnection?.disconnect() }
                activeConnection = null
            }
        }
    }

    fun cancelDownload() {
        cancelActiveDownloadInternal()
        _downloadState.value = OnlinePortalApkDownloadState.Idle
    }

    fun clearDownloadBanner() {
        val current = _downloadState.value
        if (current is OnlinePortalApkDownloadState.Completed || current is OnlinePortalApkDownloadState.Error) {
            _downloadState.value = OnlinePortalApkDownloadState.Idle
        }
    }

    /**
     * Deletes the locally saved APK file for a release inside app-private storage.
     */
    fun deleteLocalApk(context: Context, releaseId: String): Boolean {
        val safeId = sanitizeIdSegment(releaseId)
        val dir = storageDir(context)
        val deleted = deleteExistingFilesForReleaseId(dir, safeId)
        val current = _downloadState.value
        if (current is OnlinePortalApkDownloadState.Completed && current.releaseId == releaseId) {
            _downloadState.value = OnlinePortalApkDownloadState.Idle
        }
        refreshSavedApks(context)
        return deleted
    }

    /**
     * Shares/sends the locally stored APK file directly via FileProvider (WhatsApp, Telegram,
     * Bluetooth, Email, etc.) without needing any storage permission.
     */
    fun shareSavedApk(
        context: Context,
        savedApk: LocalSavedPortalApk,
        versionLabel: String,
        releaseNotes: String = ""
    ): Result<Unit> {
        val apkFile = File(savedApk.filePath)
        val isConfined = runCatching {
            val dirPrefix = storageDir(context).canonicalPath + File.separator
            apkFile.canonicalPath.startsWith(dirPrefix)
        }.getOrDefault(false)
        if (!isConfined || !apkFile.exists() || apkFile.length() < 1024L) {
            refreshSavedApks(context)
            return Result.failure(IllegalStateException("File APK belum tersimpan di aplikasi. Silakan unduh terlebih dahulu."))
        }
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val caption = buildString {
                append("APK Pengajuan Online")
                if (versionLabel.isNotBlank()) append(" v$versionLabel")
                append(" (${savedApk.displayFileName} • ${AppUpdateDownloader.formatBytes(savedApk.fileSizeBytes)})")
                if (releaseNotes.isNotBlank()) {
                    append("\n\n")
                    append(releaseNotes.trim())
                }
            }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, savedApk.displayFileName)
                putExtra(Intent.EXTRA_TEXT, caption)
                clipData = ClipData.newUri(context.contentResolver, savedApk.displayFileName, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Kirim APK Pengajuan Online").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    /**
     * Shares the download link & release info via system share sheet when the file isn't downloaded yet.
     */
    fun shareReleaseLink(
        context: Context,
        release: OnlinePortalApkRelease
    ): Result<Unit> {
        val url = release.downloadUrl.trim()
        if (!url.startsWith("https://")) {
            return Result.failure(IllegalStateException("Tautan unduh APK tidak valid."))
        }
        return runCatching {
            val text = buildString {
                append("Download APK Pengajuan Online v${release.versionName}\n")
                append("File: ${release.apkFileName}\n")
                if (release.releaseNotes.isNotBlank()) {
                    append("Catatan: ${release.releaseNotes.trim()}\n")
                }
                append("Link: $url")
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "APK Pengajuan Online v${release.versionName}")
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, "Kirim Link APK Pengajuan Online").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    /**
     * Installs the saved APK file directly via Android Package Installer using FileProvider.
     */
    fun installSavedApk(context: Context, savedApk: LocalSavedPortalApk): ApkInstallLaunchResult {
        return AppUpdateDownloader.launchApkInstaller(context, savedApk.filePath)
    }

    private fun deleteExistingFilesForReleaseId(
        dir: File,
        safeId: String,
        excludeFile: File? = null
    ): Boolean {
        var deletedAny = false
        runCatching {
            val prefix = "$safeId$ID_SEPARATOR"
            val excludedPath = excludeFile?.absolutePath
            dir.listFiles()?.forEach { file ->
                if (excludedPath != null && file.absolutePath == excludedPath) return@forEach
                val isTargetApk = file.isFile &&
                    file.name.endsWith(".apk", ignoreCase = true) &&
                    (file.name.startsWith(prefix) || file.name.removeSuffix(".apk") == safeId)
                if (isTargetApk) {
                    if (file.delete()) deletedAny = true
                }
            }
        }
        return deletedAny
    }

    private fun cancelActiveDownloadInternal() {
        runCatching { activeJob?.cancel() }
        activeJob = null
        runCatching { activeConnection?.disconnect() }
        activeConnection = null
        runCatching { activeTempFile?.delete() }
        activeTempFile = null
    }

    private suspend fun openWithRedirects(
        initialUrl: String,
        cookies: MutableMap<String, String>,
        releaseId: String,
        versionName: String,
        fileName: String
    ): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) { hop ->
            coroutineContext.ensureActive()
            if (!currentUrl.startsWith("https://", ignoreCase = true)) {
                throw IllegalStateException("Redirect mengarah ke tautan non-HTTPS yang tidak aman.")
            }
            if (hop > 0) {
                _downloadState.value = OnlinePortalApkDownloadState.Connecting(
                    releaseId = releaseId,
                    versionName = versionName,
                    fileName = fileName,
                    statusText = "Mengikuti tautan unduhan ($hop)..."
                )
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "*/*")
                if (cookies.isNotEmpty()) {
                    setRequestProperty(
                        "Cookie",
                        cookies.entries.joinToString("; ") { "${it.key}=${it.value}" }
                    )
                }
            }
            activeConnection = conn
            conn.connect()

            conn.headerFields["Set-Cookie"]?.forEach { rawCookie ->
                val pair = rawCookie.substringBefore(';').trim()
                val eqIdx = pair.indexOf('=')
                if (eqIdx > 0) {
                    val key = pair.substring(0, eqIdx).trim()
                    val value = pair.substring(eqIdx + 1).trim()
                    if (key.isNotEmpty()) cookies[key] = value
                }
            }

            val code = conn.responseCode
            if (code in setOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")?.trim().orEmpty()
                conn.disconnect()
                activeConnection = null
                if (location.isBlank()) {
                    throw IllegalStateException("Server mengembalikan redirect kosong (HTTP $code).")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                activeConnection = null
                throw IllegalStateException(
                    when (code) {
                        401, 403 -> "Akses Google Drive ditolak (HTTP $code). Pastikan file APK diatur 'Siapa saja yang memiliki link'."
                        404 -> "File APK tidak ditemukan di tautan tersebut (HTTP 404)."
                        else -> "Server gagal merespons unduhan (HTTP $code)."
                    }
                )
            }
        }
        throw IllegalStateException("Terlalu banyak pengalihan tautan saat mengunduh APK.")
    }

    private fun readSmallTextBody(conn: HttpURLConnection): String {
        val stream = runCatching { conn.inputStream }.getOrNull() ?: return ""
        val maxBytes = 128 * 1024
        val buf = ByteArray(4096)
        val sb = StringBuilder()
        var total = 0
        BufferedInputStream(stream).use { input ->
            while (total < maxBytes) {
                val n = input.read(buf)
                if (n <= 0) break
                sb.append(String(buf, 0, n, Charsets.UTF_8))
                total += n
            }
        }
        return sb.toString()
    }

    private fun extractDriveConfirmUrl(html: String, driveFileId: String?): String? {
        if (html.isBlank()) return null

        val formAction = FORM_ACTION_REGEX.find(html)?.groupValues?.getOrNull(1)
            ?: FALLBACK_FORM_ACTION_REGEX.find(html)?.groupValues?.getOrNull(1)
        if (!formAction.isNullOrBlank()) {
            val cleanAction = decodeHtmlEntities(formAction)
            val params = LinkedHashMap<String, String>()
            HIDDEN_INPUT_REGEX.findAll(html).forEach { match ->
                val tag = match.value
                val name = ATTR_NAME_REGEX.find(tag)?.groupValues?.getOrNull(1)
                val value = ATTR_VALUE_REGEX.find(tag)?.groupValues?.getOrNull(1)
                if (!name.isNullOrBlank() && value != null) {
                    params[name] = decodeHtmlEntities(value)
                }
            }
            if (params.isNotEmpty()) {
                val query = params.entries.joinToString("&") { (k, v) ->
                    "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
                }
                val separator = if (cleanAction.contains("?")) "&" else "?"
                val full = "$cleanAction$separator$query"
                if (full.startsWith("https://")) return full
            }
        }

        CONFIRM_HREF_REGEX.find(html)?.groupValues?.getOrNull(1)?.let { href ->
            val cleanHref = decodeHtmlEntities(href)
            return if (cleanHref.startsWith("/")) {
                "https://drive.google.com$cleanHref"
            } else {
                cleanHref
            }
        }

        if (!driveFileId.isNullOrBlank()) {
            val confirm = CONFIRM_TOKEN_REGEX.find(html)?.groupValues?.getOrNull(1) ?: "t"
            val uuid = UUID_TOKEN_REGEX.find(html)?.groupValues?.getOrNull(1)
            val base = "https://drive.usercontent.google.com/download?id=$driveFileId&export=download&confirm=$confirm"
            return if (!uuid.isNullOrBlank()) "$base&uuid=$uuid" else base
        }

        return null
    }

    private fun decodeHtmlEntities(raw: String): String {
        return raw.replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace("&quot;", "\"")
    }

    private fun sanitizeIdSegment(rawId: String): String {
        return rawId.trim()
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(48)
            .ifBlank { "portal_apk" }
    }

    private fun buildSafeApkFileName(rawName: String, versionName: String): String {
        val cleaned = rawName.trim()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('.', '_', '-')
        val safeVersion = versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_").trim('.', '_')
            .ifBlank { "1.0.0" }
        val base = when {
            cleaned.isNotBlank() && cleaned.endsWith(".apk", ignoreCase = true) -> cleaned
            cleaned.isNotBlank() -> "$cleaned.apk"
            else -> "PengajuanOnline-v$safeVersion.apk"
        }
        return base.take(96)
    }
}
