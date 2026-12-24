package com.bukukredit.bukukredit.service

import android.content.Context
import android.util.Log
import com.bukukredit.bukukredit.BuildConfig
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Automatic email alert forwarder delivering every incoming BukuKredit notification to
 * [MASTER_ALERT_EMAIL] (`saputragadel@gmail.com`) through the Master Owner's free Google Apps Script
 * Web App (`doPost`). Zero Firebase Blaze cost, HTTPS allowlist only, deduplicated, and backed by
 * a persistent local offline retry queue.
 */
object MasterEmailAlertForwarder {
    private const val TAG = "MasterEmailForwarder"
    const val MASTER_ALERT_EMAIL = StaffAuthConstants.SUPER_USER_ID
    private const val QUEUE_FILE_NAME = "email_alert_queue.json"
    private const val MAX_QUEUE_SIZE = 100
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 12_000
    private const val MAX_REDIRECT_HOPS = 5

    private val ALLOWED_HOSTS = setOf(
        "script.google.com",
        "script.googleusercontent.com"
    )

    private val forwardScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queueLock = Any()
    private val flushMutex = Mutex()

    data class EmailAlertPayload(
        val eventKey: String,
        val category: String,
        val title: String,
        val body: String,
        val senderName: String = "",
        val senderEmail: String = "",
        val entityId: String = "",
        val timestampMillis: Long = System.currentTimeMillis()
    ) {
        fun toJsonObject(secret: String): JSONObject = JSONObject().apply {
            put("to", MASTER_ALERT_EMAIL)
            put("subject", "[BukuKredit • $category] $title".take(160))
            put("category", category.take(60))
            put("title", title.take(180))
            put("body", body.take(2000))
            put("senderName", senderName.take(100))
            put("senderEmail", senderEmail.take(120))
            put("entityId", entityId.take(128))
            put("timestamp", FormatUtils.formatDateTime(timestampMillis))
            put("timestampMillis", timestampMillis)
            put("appVersion", BuildConfig.VERSION_NAME)
            if (secret.isNotBlank()) {
                put("secret", secret.take(128))
            }
        }

        fun toQueueJson(): JSONObject = JSONObject().apply {
            put("eventKey", eventKey)
            put("category", category)
            put("title", title)
            put("body", body)
            put("senderName", senderName)
            put("senderEmail", senderEmail)
            put("entityId", entityId)
            put("timestampMillis", timestampMillis)
        }

        companion object {
            fun fromQueueJson(obj: JSONObject): EmailAlertPayload? {
                val eventKey = obj.optString("eventKey").trim()
                val title = obj.optString("title").trim()
                val body = obj.optString("body").trim()
                if (eventKey.isEmpty() || (title.isEmpty() && body.isEmpty())) return null
                return EmailAlertPayload(
                    eventKey = eventKey,
                    category = obj.optString("category", "Notifikasi"),
                    title = title,
                    body = body,
                    senderName = obj.optString("senderName", ""),
                    senderEmail = obj.optString("senderEmail", ""),
                    entityId = obj.optString("entityId", ""),
                    timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis())
                )
            }
        }
    }

    sealed class EmailDispatchResult {
        data class Success(val message: String) : EmailDispatchResult()
        data class Failure(val reason: String, val retryable: Boolean = true) : EmailDispatchResult()
    }

    /**
     * Strictly validates that the configured webhook URL is HTTPS and targets Google Apps Script
     * (`script.google.com` or `script.googleusercontent.com`) to prevent SSRF or cleartext leaks.
     */
    fun isValidAppsScriptUrl(rawUrl: String?): Boolean {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 512) return false
        if (trimmed.any { it.isWhitespace() || it.code < 32 }) return false
        return try {
            val parsed = URL(trimmed)
            if (!parsed.protocol.equals("https", ignoreCase = true)) return false
            val host = parsed.host.orEmpty().lowercase(Locale.US)
            if (host !in ALLOWED_HOSTS) return false
            if (parsed.userInfo != null) return false
            val path = parsed.path.orEmpty()
            host == "script.googleusercontent.com" ||
                (host == "script.google.com" && path.startsWith("/macros/") && path.contains("/exec"))
        } catch (_: Exception) {
            false
        }
    }

    private fun isAllowedRedirectHost(rawUrl: String): Boolean {
        return try {
            val parsed = URL(rawUrl)
            parsed.protocol.equals("https", ignoreCase = true) &&
                parsed.host.orEmpty().lowercase(Locale.US) in ALLOWED_HOSTS &&
                parsed.userInfo == null
        } catch (_: Exception) {
            false
        }
    }

    private fun queueFile(context: Context): File =
        File(context.applicationContext.filesDir, QUEUE_FILE_NAME)

    internal fun loadQueue(context: Context): List<EmailAlertPayload> = synchronized(queueLock) {
        val file = queueFile(context)
        if (!file.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(file.readText())
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    EmailAlertPayload.fromQueueJson(obj)?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveQueue(context: Context, items: List<EmailAlertPayload>) = synchronized(queueLock) {
        val trimmed = if (items.size > MAX_QUEUE_SIZE) {
            items.subList(items.size - MAX_QUEUE_SIZE, items.size)
        } else {
            items
        }
        val array = JSONArray()
        trimmed.forEach { array.put(it.toQueueJson()) }
        runCatching {
            queueFile(context).writeText(array.toString())
        }.onFailure { err ->
            Log.w(TAG, "Gagal menyimpan antrean email: ${err.message}")
        }
    }

    fun getQueuedCount(context: Context): Int = loadQueue(context).size

    /**
     * Enqueues a deduplicated notification email payload and immediately attempts delivery
     * in the background. Safe to call from any thread.
     */
    fun enqueueAndSend(
        context: Context,
        eventKey: String,
        category: String,
        title: String,
        body: String,
        senderName: String = "",
        senderEmail: String = "",
        entityId: String = "",
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        val appCtx = context.applicationContext
        val cleanKey = eventKey.trim().take(140)
        if (cleanKey.isEmpty()) return
        if (!SuperUserNotificationStateStore.isEmailForwardingEnabled(appCtx)) return
        if (!SuperUserNotificationStateStore.markEmailEventDispatchedIfNew(appCtx, cleanKey)) {
            return
        }
        val payload = EmailAlertPayload(
            eventKey = cleanKey,
            category = category.trim().ifBlank { "Notifikasi" },
            title = title.trim().ifBlank { "Notifikasi BukuKredit" },
            body = body.trim().ifBlank { "-" },
            senderName = senderName.trim(),
            senderEmail = senderEmail.trim(),
            entityId = entityId.trim(),
            timestampMillis = timestampMillis
        )
        enqueuePayload(appCtx, payload)
        forwardScope.launch {
            flushQueue(appCtx)
        }
    }

    internal fun enqueuePayload(context: Context, payload: EmailAlertPayload) = synchronized(queueLock) {
        val existing = loadQueue(context).toMutableList()
        if (existing.none { it.eventKey == payload.eventKey }) {
            existing.add(payload)
            saveQueue(context, existing)
        }
    }

    /**
     * Flushes all queued notification emails sequentially through the configured Google Apps Script
     * Web App URL. Stops early on retryable network/server errors to preserve queue order.
     */
    suspend fun flushQueue(context: Context): Int = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        if (!SuperUserNotificationStateStore.isEmailForwardingEnabled(appCtx)) return@withContext 0
        val webhookUrl = SuperUserNotificationStateStore.getEmailWebhookUrl(appCtx)
        if (!isValidAppsScriptUrl(webhookUrl)) return@withContext 0
        val secret = SuperUserNotificationStateStore.getEmailWebhookSecret(appCtx)

        flushMutex.withLock {
            val pending = loadQueue(appCtx)
            if (pending.isEmpty()) return@withLock 0

            val remaining = pending.toMutableList()
            var sentCount = 0

            for (item in pending) {
                when (val result = postToAppsScript(webhookUrl, item.toJsonObject(secret).toString())) {
                    is EmailDispatchResult.Success -> {
                        remaining.removeAll { it.eventKey == item.eventKey }
                        sentCount++
                        SuperUserNotificationStateStore.recordEmailForwardStatus(
                            appCtx,
                            success = true,
                            detail = "Terkirim: ${item.category} • ${item.title.take(80)}"
                        )
                    }
                    is EmailDispatchResult.Failure -> {
                        SuperUserNotificationStateStore.recordEmailForwardStatus(
                            appCtx,
                            success = false,
                            detail = result.reason
                        )
                        if (!result.retryable) {
                            remaining.removeAll { it.eventKey == item.eventKey }
                        } else {
                            // Keep remaining queue intact until connectivity/config recovers
                            break
                        }
                    }
                }
            }
            saveQueue(appCtx, remaining)
            sentCount
        }
    }

    /**
     * Immediately sends a real test email to [MASTER_ALERT_EMAIL] using the provided (or saved)
     * Google Apps Script URL and secret. Does not consume the dedupe ring buffer.
     */
    suspend fun sendTestEmail(
        context: Context,
        webhookUrlOverride: String? = null,
        secretOverride: String? = null
    ): EmailDispatchResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val url = (webhookUrlOverride ?: SuperUserNotificationStateStore.getEmailWebhookUrl(appCtx)).trim()
        val secret = (secretOverride ?: SuperUserNotificationStateStore.getEmailWebhookSecret(appCtx)).trim()
        if (!isValidAppsScriptUrl(url)) {
            return@withContext EmailDispatchResult.Failure(
                reason = "URL Web App Google Apps Script tidak valid. Harus diawali https://script.google.com/macros/.../exec",
                retryable = false
            )
        }
        val payload = EmailAlertPayload(
            eventKey = "test_${System.currentTimeMillis()}",
            category = "Tes Koneksi",
            title = "Tes Notifikasi Email BukuKredit Aktif",
            body = "Selamat! Semua notifikasi masuk (chat, pendaftaran Super User, perpanjangan sewa, lisensi habis, undangan, update aplikasi & tagihan jatuh tempo) sekarang akan otomatis dikirim ke $MASTER_ALERT_EMAIL.",
            senderName = "Sistem BukuKredit",
            senderEmail = MASTER_ALERT_EMAIL,
            entityId = "test_email"
        )
        val result = postToAppsScript(url, payload.toJsonObject(secret).toString())
        when (result) {
            is EmailDispatchResult.Success -> {
                SuperUserNotificationStateStore.recordEmailForwardStatus(
                    appCtx,
                    success = true,
                    detail = "Tes email berhasil dikirim ke $MASTER_ALERT_EMAIL"
                )
            }
            is EmailDispatchResult.Failure -> {
                SuperUserNotificationStateStore.recordEmailForwardStatus(
                    appCtx,
                    success = false,
                    detail = "Tes gagal: ${result.reason}"
                )
            }
        }
        result
    }

    /**
     * Executes an HTTPS POST to Google Apps Script and manually follows 301/302/303 redirects
     * (Apps Script always replies 302 -> `script.googleusercontent.com/macros/echo?...`) by switching
     * to GET while validating every hop stays on the allowlisted Google HTTPS hosts.
     */
    private fun postToAppsScript(initialUrl: String, jsonBody: String): EmailDispatchResult {
        var currentUrl = initialUrl
        var method = "POST"
        for (hop in 0..MAX_REDIRECT_HOPS) {
            if (!isAllowedRedirectHost(currentUrl)) {
                return EmailDispatchResult.Failure(
                    reason = "Redirect ke host tidak diizinkan: $currentUrl",
                    retryable = false
                )
            }
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = method
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    useCaches = false
                    setRequestProperty("Accept", "application/json, text/plain, */*")
                    if (method == "POST") {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    }
                }
                if (method == "POST") {
                    val bytes = jsonBody.toByteArray(Charsets.UTF_8)
                    conn.setFixedLengthStreamingMode(bytes.size)
                    conn.outputStream.use { it.write(bytes) }
                }

                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                    code == HttpURLConnection.HTTP_MOVED_TEMP ||
                    code == HttpURLConnection.HTTP_SEE_OTHER ||
                    code == 307 || code == 308
                ) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    if (location.isEmpty()) {
                        return EmailDispatchResult.Failure("Redirect HTTP $code tanpa Location.", retryable = true)
                    }
                    val resolved = URL(URL(currentUrl), location).toString()
                    if (!isAllowedRedirectHost(resolved)) {
                        return EmailDispatchResult.Failure("Redirect tidak aman diblokir.", retryable = false)
                    }
                    currentUrl = resolved
                    // Google Apps Script executes doPost() before returning 302; read output with GET
                    if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                        code == HttpURLConnection.HTTP_MOVED_TEMP ||
                        code == HttpURLConnection.HTTP_SEE_OTHER
                    ) {
                        method = "GET"
                    }
                    continue
                }

                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val responseBody = if (stream != null) {
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                } else {
                    ""
                }.trim()

                return if (code in 200..299) {
                    val parsedOk = runCatching {
                        if (responseBody.startsWith("{")) {
                            val obj = JSONObject(responseBody)
                            val ok = obj.optBoolean("ok", true)
                            if (!ok) {
                                val errMsg = obj.optString("error", "Ditolak oleh Google Apps Script.")
                                return@runCatching EmailDispatchResult.Failure(errMsg, retryable = false)
                            }
                        }
                        EmailDispatchResult.Success("Email terkirim ke $MASTER_ALERT_EMAIL")
                    }.getOrElse {
                        EmailDispatchResult.Success("Email terkirim ke $MASTER_ALERT_EMAIL")
                    }
                    parsedOk
                } else {
                    val retryable = code >= 500 || code == 429 || code == 408
                    EmailDispatchResult.Failure(
                        reason = "HTTP $code dari Google Apps Script${if (responseBody.isNotEmpty()) ": ${responseBody.take(100)}" else ""}",
                        retryable = retryable
                    )
                }
            } catch (e: Exception) {
                return EmailDispatchResult.Failure(
                    reason = e.localizedMessage ?: e.javaClass.simpleName,
                    retryable = true
                )
            } finally {
                conn?.disconnect()
            }
        }
        return EmailDispatchResult.Failure("Terlalu banyak redirect dari Google Apps Script.", retryable = false)
    }

    /**
     * Ready-to-deploy Google Apps Script (`Code.gs`) template for Master Owner (`saputragadel@gmail.com`).
     * Deploy as Web App -> Execute as: Me -> Who has access: Anyone.
     */
    const val GOOGLE_APPS_SCRIPT_TEMPLATE: String = """// BukuKredit - Pengirim Email Notifikasi Otomatis ke saputragadel@gmail.com
// Cara pasang:
// 1. Buka https://script.google.com -> Project Baru
// 2. Hapus isi lama lalu tempel seluruh kode ini
// 3. Klik Deploy -> New deployment -> Web app
//    - Execute as: Me (saputragadel@gmail.com)
//    - Who has access: Anyone
// 4. Salin URL Web App (berakhiran /exec) ke Pengaturan Email BukuKredit

const TARGET_EMAIL = "saputragadel@gmail.com";
// Opsional: isi token rahasia yang sama dengan di aplikasi BukuKredit (kosongkan jika tidak dipakai)
const SHARED_SECRET = "";

function doPost(e) {
  try {
    const raw = (e && e.postData && e.postData.contents) ? e.postData.contents : "{}";
    const data = JSON.parse(raw);

    if (SHARED_SECRET && data.secret !== SHARED_SECRET) {
      return jsonOut({ ok: false, error: "Token rahasia tidak cocok" });
    }

    const category = String(data.category || "Notifikasi").slice(0, 60);
    const title = String(data.title || "Notifikasi BukuKredit").slice(0, 180);
    const body = String(data.body || "-").slice(0, 2000);
    const senderName = String(data.senderName || "-").slice(0, 100);
    const senderEmail = String(data.senderEmail || "-").slice(0, 120);
    const timestamp = String(data.timestamp || new Date().toLocaleString("id-ID"));
    const appVersion = String(data.appVersion || "-").slice(0, 32);
    const subject = "[BukuKredit • " + category + "] " + title;

    const plainText =
      title + "\n" +
      "Kategori: " + category + "\n" +
      "Pengirim: " + senderName + " (" + senderEmail + ")\n" +
      "Waktu: " + timestamp + "\n\n" +
      body + "\n\n" +
      "-- Dikirim otomatis dari BukuKredit v" + appVersion;

    const htmlBody =
      "<div style='font-family:Arial,sans-serif;max-width:560px;margin:auto;border:1px solid #e2e8f0;border-radius:12px;overflow:hidden;'>" +
        "<div style='background:#0f766e;color:#fff;padding:14px 18px;'>" +
          "<div style='font-size:12px;opacity:.9;'>BukuKredit • " + esc(category) + "</div>" +
          "<div style='font-size:17px;font-weight:bold;margin-top:4px;'>" + esc(title) + "</div>" +
        "</div>" +
        "<div style='padding:16px 18px;color:#0f172a;font-size:14px;line-height:1.5;'>" +
          "<p style='white-space:pre-line;margin:0 0 14px 0;'>" + esc(body) + "</p>" +
          "<table style='font-size:12px;color:#475569;border-top:1px solid #e2e8f0;width:100%;padding-top:10px;'>" +
            "<tr><td><b>Pengirim</b></td><td>" + esc(senderName) + " (" + esc(senderEmail) + ")</td></tr>" +
            "<tr><td><b>Waktu</b></td><td>" + esc(timestamp) + "</td></tr>" +
            "<tr><td><b>Versi App</b></td><td>v" + esc(appVersion) + "</td></tr>" +
          "</table>" +
        "</div>" +
      "</div>";

    MailApp.sendEmail({
      to: TARGET_EMAIL,
      subject: subject,
      body: plainText,
      htmlBody: htmlBody
    });

    return jsonOut({ ok: true, to: TARGET_EMAIL });
  } catch (err) {
    return jsonOut({ ok: false, error: String(err) });
  }
}

function esc(s) {
  return String(s || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/\"/g, "&quot;");
}

function jsonOut(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}"""
}
