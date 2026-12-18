package com.bukukredit.bukukredit.service

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import com.bukukredit.bukukredit.data.model.AppUpdateRelease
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
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.coroutineContext

sealed interface AppUpdateDownloadState {
    data object Idle : AppUpdateDownloadState

    data class Connecting(
        val releaseId: String,
        val versionName: String,
        val fileName: String,
        val statusText: String = "Menghubungkan ke server..."
    ) : AppUpdateDownloadState

    data class Downloading(
        val releaseId: String,
        val versionName: String,
        val fileName: String,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progress: Float?,
        val speedBytesPerSec: Long
    ) : AppUpdateDownloadState

    data class Completed(
        val releaseId: String,
        val versionName: String,
        val fileName: String,
        val apkFilePath: String,
        val fileSizeBytes: Long,
        val savedToDownloadsName: String?,
        val completionNonce: Long
    ) : AppUpdateDownloadState

    data class Error(
        val releaseId: String,
        val versionName: String,
        val fileName: String,
        val message: String
    ) : AppUpdateDownloadState
}

sealed interface ApkInstallLaunchResult {
    data object Launched : ApkInstallLaunchResult
    data object NeedsUnknownSourcesPermission : ApkInstallLaunchResult
    data object FileMissing : ApkInstallLaunchResult
    data class Failed(val message: String) : ApkInstallLaunchResult
}

/**
 * In-app APK update downloader with real-time progress bar state, automatic Google Drive
 * confirmation-page bypass, ZIP/APK binary validation, and local FileProvider installation.
 * Runs entirely inside the app without redirecting the user to Google Drive or an external browser.
 */
object AppUpdateDownloader {
    private const val UPDATE_CACHE_DIR = "app_updates"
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
    private val _state = MutableStateFlow<AppUpdateDownloadState>(AppUpdateDownloadState.Idle)
    val state: StateFlow<AppUpdateDownloadState> = _state.asStateFlow()

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    private var activeConnection: HttpURLConnection? = null

    @Volatile
    private var activeTempFile: File? = null

    @Volatile
    private var lastAutoInstalledNonce: Long = 0L

    @Synchronized
    fun consumeAutoInstallNonce(nonce: Long): Boolean {
        if (nonce <= 0L || nonce == lastAutoInstalledNonce) return false
        lastAutoInstalledNonce = nonce
        return true
    }

    fun extractGoogleDriveFileId(rawUrl: String): String? {
        val clean = rawUrl.trim()
        return DRIVE_FILE_REGEX.find(clean)?.groupValues?.getOrNull(1)
            ?: DRIVE_OPEN_REGEX.find(clean)?.groupValues?.getOrNull(1)
            ?: DRIVE_UC_REGEX.find(clean)?.groupValues?.getOrNull(1)
            ?: DRIVE_USERCONTENT_REGEX.find(clean)?.groupValues?.getOrNull(1)
    }

    /**
     * Converts Google Drive / Dropbox share links into direct HTTPS download endpoints
     * so downloading works inside the app without opening Drive or an external browser.
     */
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

    fun startDownload(context: Context, release: AppUpdateRelease) {
        val appContext = context.applicationContext
        val releaseId = release.id.ifBlank { "release_${release.versionName}" }
        val versionName = release.versionName.ifBlank { "terbaru" }
        val safeFileName = buildSafeApkFileName(release.apkFileName, versionName)
        val normalizedUrl = normalizeDirectApkUrl(release.downloadUrl)

        if (!normalizedUrl.startsWith("https://", ignoreCase = true)) {
            _state.value = AppUpdateDownloadState.Error(
                releaseId = releaseId,
                versionName = versionName,
                fileName = safeFileName,
                message = "Tautan unduhan APK tidak valid (harus menggunakan HTTPS)."
            )
            return
        }

        cancelActiveDownloadInternal()

        _state.value = AppUpdateDownloadState.Connecting(
            releaseId = releaseId,
            versionName = versionName,
            fileName = safeFileName,
            statusText = "Menghubungkan ke server..."
        )

        activeJob = scope.launch {
            var tempPartFile: File? = null
            try {
                val updatesDir = File(appContext.cacheDir, UPDATE_CACHE_DIR).apply {
                    if (!exists()) mkdirs()
                }
                cleanupOldFiles(updatesDir)

                tempPartFile = File(updatesDir, "${safeFileName.removeSuffix(".apk")}.part")
                activeTempFile = tempPartFile
                if (tempPartFile.exists()) tempPartFile.delete()

                val cookies = LinkedHashMap<String, String>()
                var connection = openWithRedirects(
                    initialUrl = normalizedUrl,
                    cookies = cookies,
                    releaseId = releaseId,
                    versionName = versionName,
                    fileName = safeFileName
                )

                val contentType = connection.contentType.orEmpty().lowercase(Locale.ROOT)
                if (contentType.contains("text/html") || contentType.contains("application/xhtml")) {
                    _state.value = AppUpdateDownloadState.Connecting(
                        releaseId = releaseId,
                        versionName = versionName,
                        fileName = safeFileName,
                        statusText = "Memverifikasi tautan Google Drive..."
                    )
                    val htmlSnippet = readSmallTextBody(connection)
                    val originalDriveId = extractGoogleDriveFileId(release.downloadUrl)
                    val confirmUrl = extractDriveConfirmUrl(htmlSnippet, originalDriveId)
                    connection.disconnect()
                    activeConnection = null

                    if (confirmUrl.isNullOrBlank()) {
                        throw IllegalStateException(
                            "File APK tidak dapat diunduh langsung. Pastikan link Google Drive dibagikan untuk 'Siapa saja yang memiliki link' atau gunakan tautan unduhan langsung APK."
                        )
                    }

                    connection = openWithRedirects(
                        initialUrl = confirmUrl,
                        cookies = cookies,
                        releaseId = releaseId,
                        versionName = versionName,
                        fileName = safeFileName
                    )
                    val secondType = connection.contentType.orEmpty().lowercase(Locale.ROOT)
                    if (secondType.contains("text/html") || secondType.contains("application/xhtml")) {
                        connection.disconnect()
                        activeConnection = null
                        throw IllegalStateException(
                            "Google Drive masih meminta izin akses atau login. Minta Admin Utama mengatur berbagi file menjadi 'Siapa saja yang memiliki link'."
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
                                            "Tautan tidak mengembalikan file APK yang valid (bukan file installer APK). Pastikan tautan Google Drive sudah publik."
                                        )
                                    }
                                    verifiedApkMagic = true
                                }
                            }

                            output.write(buffer, 0, bytesRead)
                            downloadedBytes += bytesRead
                            if (downloadedBytes > MAX_APK_BYTES) {
                                throw IllegalStateException(
                                    "Ukuran file melebihi batas keamanan maksimal (250 MB)."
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

                                _state.value = AppUpdateDownloadState.Downloading(
                                    releaseId = releaseId,
                                    versionName = versionName,
                                    fileName = safeFileName,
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

                if (downloadedBytes < 1024L || !verifiedApkMagic) {
                    throw IllegalStateException(
                        "File yang diunduh terlalu kecil atau bukan file APK yang valid."
                    )
                }

                val finalApkFile = File(updatesDir, safeFileName)
                if (finalApkFile.exists()) finalApkFile.delete()
                if (!tempPartFile.renameTo(finalApkFile)) {
                    tempPartFile.copyTo(finalApkFile, overwrite = true)
                    tempPartFile.delete()
                }
                activeTempFile = null

                // Best-effort zero-permission copy into public Downloads on Android 10+
                val savedDownloadsName = saveCopyToMediaStoreDownloads(appContext, finalApkFile, safeFileName)

                _state.value = AppUpdateDownloadState.Completed(
                    releaseId = releaseId,
                    versionName = versionName,
                    fileName = safeFileName,
                    apkFilePath = finalApkFile.absolutePath,
                    fileSizeBytes = finalApkFile.length(),
                    savedToDownloadsName = savedDownloadsName,
                    completionNonce = System.currentTimeMillis()
                )
            } catch (_: CancellationException) {
                runCatching { tempPartFile?.delete() }
                activeTempFile = null
                if (_state.value !is AppUpdateDownloadState.Idle) {
                    _state.value = AppUpdateDownloadState.Idle
                }
            } catch (e: Exception) {
                runCatching { tempPartFile?.delete() }
                activeTempFile = null
                val friendlyMessage = e.message?.takeIf { it.isNotBlank() }
                    ?: "Gagal mengunduh file APK. Periksa koneksi internet Anda lalu coba lagi."
                _state.value = AppUpdateDownloadState.Error(
                    releaseId = releaseId,
                    versionName = versionName,
                    fileName = safeFileName,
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
        _state.value = AppUpdateDownloadState.Idle
    }

    fun resetError(releaseId: String) {
        val current = _state.value
        if (current is AppUpdateDownloadState.Error && current.releaseId == releaseId) {
            _state.value = AppUpdateDownloadState.Idle
        }
    }

    fun needsUnknownSourcesPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
    }

    fun openUnknownSourcesSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun verifyApkArchiveMatchesApp(context: Context, apkFile: File): Boolean {
        return runCatching {
            val pm = context.packageManager
            val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong())
                )
            } else {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_ACTIVITIES)
            }
            archiveInfo != null && archiveInfo.packageName == context.packageName
        }.getOrDefault(false)
    }

    fun launchApkInstaller(context: Context, apkFilePath: String): ApkInstallLaunchResult {
        val appContext = context.applicationContext
        val apkFile = File(apkFilePath)
        if (!apkFile.exists() || apkFile.length() < 1024L || !isConfinedApkPath(appContext, apkFile)) {
            return ApkInstallLaunchResult.FileMissing
        }
        if (!verifyApkArchiveMatchesApp(appContext, apkFile)) {
            return ApkInstallLaunchResult.Failed(
                "File APK tidak valid atau bukan pembaruan resmi untuk aplikasi BukuKredit."
            )
        }
        if (needsUnknownSourcesPermission(appContext)) {
            return ApkInstallLaunchResult.NeedsUnknownSourcesPermission
        }
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(installIntent)
            ApkInstallLaunchResult.Launched
        }.getOrElse { err ->
            ApkInstallLaunchResult.Failed(
                err.message ?: "Tidak dapat membuka pemasang APK pada perangkat ini."
            )
        }
    }

    private fun isConfinedApkPath(context: Context, file: File): Boolean {
        return runCatching {
            val canonical = file.canonicalPath
            val allowedUpdatesDir = File(context.cacheDir, UPDATE_CACHE_DIR).canonicalPath + File.separator
            canonical.startsWith(allowedUpdatesDir)
        }.getOrDefault(false)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.2f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return ""
        return "${formatBytes(bytesPerSec)}/dtk"
    }

    private fun cancelActiveDownloadInternal() {
        val jobToCancel = activeJob
        activeJob = null
        val connToClose = activeConnection
        activeConnection = null
        val tempToDelete = activeTempFile
        activeTempFile = null
        runCatching { jobToCancel?.cancel() }
        if (connToClose != null || tempToDelete != null) {
            scope.launch {
                runCatching { connToClose?.disconnect() }
                runCatching { tempToDelete?.delete() }
            }
        }
    }

    private fun validatePublicHttpsUrl(rawUrl: String): URL {
        val parsed = runCatching { URL(rawUrl) }.getOrElse {
            throw IllegalStateException("Format tautan unduhan APK tidak valid.")
        }
        if (!parsed.protocol.equals("https", ignoreCase = true)) {
            throw IllegalStateException("Tautan unduhan wajib menggunakan HTTPS yang aman.")
        }
        val host = parsed.host?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (host.isBlank() ||
            host == "localhost" ||
            host.endsWith(".localhost") ||
            host.endsWith(".local") ||
            host.endsWith(".internal")
        ) {
            throw IllegalStateException("Tautan mengarah ke alamat lokal yang diblokir demi keamanan.")
        }
        val addresses = runCatching { java.net.InetAddress.getAllByName(host) }.getOrNull().orEmpty()
        for (addr in addresses) {
            if (addr.isAnyLocalAddress ||
                addr.isLoopbackAddress ||
                addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress ||
                addr.isMulticastAddress
            ) {
                throw IllegalStateException("Tautan mengarah ke jaringan privat yang diblokir demi keamanan.")
            }
        }
        return parsed
    }

    private fun isSameRootDomain(hostA: String, hostB: String): Boolean {
        val a = hostA.lowercase(Locale.ROOT)
        val b = hostB.lowercase(Locale.ROOT)
        if (a == b) return true
        val partsA = a.split('.')
        val partsB = b.split('.')
        if (partsA.size >= 2 && partsB.size >= 2) {
            return partsA.takeLast(2) == partsB.takeLast(2)
        }
        return false
    }

    private suspend fun openWithRedirects(
        initialUrl: String,
        cookies: MutableMap<String, String>,
        releaseId: String,
        versionName: String,
        fileName: String
    ): HttpURLConnection {
        var currentUrl = initialUrl
        var previousHost: String? = null
        repeat(MAX_REDIRECTS) { hop ->
            coroutineContext.ensureActive()
            val validatedUrl = validatePublicHttpsUrl(currentUrl)
            val currentHost = validatedUrl.host.orEmpty()
            if (previousHost != null && !isSameRootDomain(previousHost!!, currentHost)) {
                cookies.clear()
            }
            previousHost = currentHost
            if (hop > 0) {
                _state.value = AppUpdateDownloadState.Connecting(
                    releaseId = releaseId,
                    versionName = versionName,
                    fileName = fileName,
                    statusText = "Mengikuti tautan unduhan ($hop)..."
                )
            }
            val conn = (validatedUrl.openConnection() as HttpURLConnection).apply {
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

            // Collect cookies across redirects (needed for Google Drive confirm tokens)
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
                currentUrl = URL(validatedUrl, location).toString()
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                activeConnection = null
                throw IllegalStateException(
                    when (code) {
                        401, 403 -> "Akses file ditolak (HTTP $code). Pastikan file APK di Google Drive dibagikan publik."
                        404 -> "File APK tidak ditemukan di server (HTTP 404). Hubungi Admin Utama."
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

    private fun buildSafeApkFileName(rawName: String, versionName: String): String {
        val cleaned = rawName.trim()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('.', '_', '-')
        val safeVersion = versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_").trim('.', '_')
            .ifBlank { "update" }
        val base = when {
            cleaned.isNotBlank() && cleaned.endsWith(".apk", ignoreCase = true) -> cleaned
            cleaned.isNotBlank() -> "$cleaned.apk"
            else -> "BukuKredit_v$safeVersion.apk"
        }
        return base.take(96)
    }

    private fun cleanupOldFiles(dir: File) {
        runCatching {
            dir.listFiles()?.forEach { file ->
                if (file.isFile) file.delete()
            }
        }
    }

    private fun saveCopyToMediaStoreDownloads(
        context: Context,
        sourceApk: File,
        fileName: String
    ): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val uri = resolver.insert(collection, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceApk).use { input ->
                    input.copyTo(out, bufferSize = 32 * 1024)
                }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            fileName
        }.getOrNull()
    }
}
