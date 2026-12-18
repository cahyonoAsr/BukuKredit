package com.bukukredit.bukukredit.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.bukukredit.bukukredit.data.preferences.MmkvEngine
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.SSLException

/**
 * Pengelola deteksi koneksi internet & mode offline instan untuk seluruh layanan AI BukuKredit.
 *
 * - Saat perangkat terhubung ke internet (dan Mode Offline Manual mati), seluruh layanan AI
 *   tetap memprioritaskan Firebase AI Logic (`Firebase.ai` Gemini).
 * - Saat perangkat tidak terhubung ke internet, Mode Offline Manual aktif, kuota harian Firestore
 *   habis (`RESOURCE_EXHAUSTED`), atau terjadi gangguan jaringan/DNS/timeout, layanan database & AI
 *   langsung beralih ke Cache Lokal 100 MB & Mesin AI Offline Lokal tanpa macet atau gagal.
 */
object OfflineAiConnectivity {
    const val OFFLINE_MODEL_LABEL = "AI Offline Lokal (Perangkat)"
    const val OFFLINE_MLKIT_MODEL_LABEL = "AI Offline ML Kit (Perangkat)"
    private const val MMKV_BUCKET_ID = "offline_connectivity_prefs"
    private const val KEY_MANUAL_OFFLINE_MODE = "manual_offline_mode_enabled"
    private const val KEY_QUOTA_EXHAUSTED_PT_DAY = "quota_exhausted_pt_day"

    @Volatile
    private var appContext: Context? = null
    private val manualOffline = AtomicBoolean(false)
    private val _manualOfflineFlow = MutableStateFlow(false)
    val manualOfflineFlow: StateFlow<Boolean> = _manualOfflineFlow.asStateFlow()

    private val quotaExhausted = AtomicBoolean(false)
    private val _quotaExhaustedFlow = MutableStateFlow(false)
    val quotaExhaustedFlow: StateFlow<Boolean> = _quotaExhaustedFlow.asStateFlow()

    private val networkAvailable = AtomicBoolean(true)
    private val _networkAvailableFlow = MutableStateFlow(true)
    val networkAvailableFlow: StateFlow<Boolean> = _networkAvailableFlow.asStateFlow()

    fun updateNetworkAvailability(online: Boolean) {
        networkAvailable.set(online)
        if (_networkAvailableFlow.value != online) {
            _networkAvailableFlow.value = online
        }
    }

    private fun currentPacificDayKey(): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = java.util.TimeZone.getTimeZone("America/Los_Angeles")
        return sdf.format(java.util.Date())
    }

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val todayPt = currentPacificDayKey()
        var persistedManualOffline = false
        var persistedQuotaToday = false
        runCatching {
            val bucket = MmkvEngine.bucket(ctx, MMKV_BUCKET_ID)
            persistedManualOffline = bucket.getBoolean(KEY_MANUAL_OFFLINE_MODE, false)
            val savedQuotaDay = bucket.getString(KEY_QUOTA_EXHAUSTED_PT_DAY, "").trim()
            if (savedQuotaDay == todayPt) {
                persistedQuotaToday = true
            } else if (savedQuotaDay.isNotEmpty()) {
                // Kuota harian telah di-reset setelah tengah malam Pacific Time
                bucket.write {
                    putString(KEY_QUOTA_EXHAUSTED_PT_DAY, "")
                }
            }
        }
        val effectiveOffline = persistedManualOffline || persistedQuotaToday
        quotaExhausted.set(persistedQuotaToday)
        _quotaExhaustedFlow.value = persistedQuotaToday
        manualOffline.set(effectiveOffline)
        _manualOfflineFlow.value = effectiveOffline
    }

    fun setManualOffline(offline: Boolean) {
        manualOffline.set(offline)
        _manualOfflineFlow.value = offline
        if (!offline) {
            quotaExhausted.set(false)
            _quotaExhaustedFlow.value = false
        }
        val ctx = appContext
        if (ctx != null) {
            runCatching {
                MmkvEngine.bucket(ctx, MMKV_BUCKET_ID).write {
                    putBoolean(KEY_MANUAL_OFFLINE_MODE, offline)
                    if (!offline) {
                        putString(KEY_QUOTA_EXHAUSTED_PT_DAY, "")
                    }
                }
            }
        }
    }

    fun isManualOffline(): Boolean = manualOffline.get()

    fun isQuotaExhausted(): Boolean = quotaExhausted.get()

    fun isManualOfflineOrQuota(): Boolean = manualOffline.get() || quotaExhausted.get()

    /**
     * Mendeteksi apakah error dari Firestore merupakan `RESOURCE_EXHAUSTED` / batas kuota baca harian habis.
     */
    fun isQuotaExhaustedError(error: Throwable?): Boolean {
        if (error == null) return false
        var cursor: Throwable? = error
        var depth = 0
        while (cursor != null && depth < 8) {
            if (cursor is FirebaseFirestoreException &&
                cursor.code == FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED
            ) {
                return true
            }
            val msg = cursor.message.orEmpty().lowercase(Locale.ROOT)
            if (msg.contains("resource_exhausted") ||
                msg.contains("quota limit exceeded") ||
                msg.contains("quota exceeded") ||
                msg.contains("free daily read units")
            ) {
                return true
            }
            cursor = cursor.cause
            depth++
        }
        return false
    }

    /**
     * Otomatis mengaktifkan proteksi Mode Offline Lokal saat kuota baca harian Firestore habis
     * (`RESOURCE_EXHAUSTED`), sehingga aplikasi tetap berjalan 100% dari cache lokal 100 MB tanpa
     * terjebak di Layar Pemulihan Otomatis.
     */
    fun onFirestoreQuotaExhausted(db: FirebaseFirestore? = null) {
        quotaExhausted.set(true)
        _quotaExhaustedFlow.value = true
        manualOffline.set(true)
        _manualOfflineFlow.value = true
        val ctx = appContext
        if (ctx != null) {
            val todayPt = currentPacificDayKey()
            runCatching {
                MmkvEngine.bucket(ctx, MMKV_BUCKET_ID).write {
                    putString(KEY_QUOTA_EXHAUSTED_PT_DAY, todayPt)
                }
            }
        }
        runCatching { db?.disableNetwork() }
    }

    fun formatFriendlyErrorMessage(rawMessage: String?): String {
        val msg = rawMessage.orEmpty().trim()
        val lower = msg.lowercase(Locale.ROOT)
        if (lower.contains("resource_exhausted") ||
            lower.contains("quota limit exceeded") ||
            lower.contains("quota exceeded") ||
            lower.contains("free daily read units")
        ) {
            return "Kuota baca harian server Cloud telah penuh untuk hari ini. Aplikasi otomatis dialihkan ke Mode Offline Lokal sehingga seluruh data & transaksi di HP tetap aman dan berfungsi penuh."
        }
        return msg.ifBlank {
            "Koneksi terputus atau sesi perlu disegarkan. Data Anda tetap aman tersimpan di memori lokal HP."
        }
    }

    /**
     * Mengecek apakah perangkat memiliki jalur internet aktif saat ini.
     */
    fun isNetworkAvailable(contextOverride: Context? = null): Boolean {
        return runCatching {
            val ctx = contextOverride?.applicationContext ?: appContext ?: return networkAvailable.get()
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return networkAvailable.get()
            val activeNetwork = cm.activeNetwork ?: run {
                updateNetworkAvailability(false)
                return false
            }
            val caps = cm.getNetworkCapabilities(activeNetwork) ?: run {
                updateNetworkAvailability(false)
                return false
            }
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
            ) {
                updateNetworkAvailability(false)
                return false
            }
            val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            updateNetworkAvailability(online)
            online
        }.getOrDefault(networkAvailable.get())
    }

    /**
     * True jika AI atau database harus langsung berjalan dalam mode Offline Lokal (tanpa menunggu timeout jaringan).
     */
    fun isOfflineNow(contextOverride: Context? = null): Boolean {
        if (manualOffline.get() || quotaExhausted.get()) return true
        return !isNetworkAvailable(contextOverride)
    }

    /**
     * Mendeteksi apakah error saat memanggil Firebase AI Logic disebabkan oleh hilangnya koneksi
     * internet, DNS gagal, socket terputus, atau timeout jaringan — sehingga aman dialihkan ke
     * Mesin AI Offline Lokal.
     */
    fun isNetworkFailure(error: Throwable?, contextOverride: Context? = null): Boolean {
        if (isOfflineNow(contextOverride)) return true
        if (error == null) return false

        var cursor: Throwable? = error
        var depth = 0
        while (cursor != null && depth < 8) {
            if (cursor is UnknownHostException ||
                cursor is ConnectException ||
                cursor is NoRouteToHostException ||
                cursor is SocketTimeoutException ||
                cursor is SocketException ||
                cursor is TimeoutCancellationException ||
                cursor is SSLException ||
                cursor is IOException
            ) {
                return true
            }
            val msg = cursor.message.orEmpty().lowercase(Locale.ROOT)
            val isExplicitAppCheckOnlineRejection =
                (msg.contains("403") || msg.contains("app check")) && isNetworkAvailable(contextOverride)
            if (!isExplicitAppCheckOnlineRejection) {
                if (msg.contains("unable to resolve host") ||
                    msg.contains("no address associated") ||
                    msg.contains("failed to connect") ||
                    msg.contains("network is unreachable") ||
                    msg.contains("network error") ||
                    msg.contains("no internet") ||
                    msg.contains("offline") ||
                    msg.contains("connection reset") ||
                    msg.contains("connection refused") ||
                    msg.contains("connection closed") ||
                    msg.contains("software caused connection abort") ||
                    msg.contains("timed out") ||
                    msg.contains("timeout") ||
                    msg.contains("socket") ||
                    msg.contains("unknownhost") ||
                    msg.contains("dns") ||
                    msg.contains("unavailable")
                ) {
                    return true
                }
            }
            cursor = cursor.cause
            depth++
        }
        return false
    }

    /**
     * Parser nominal Rupiah fleksibel Bahasa Indonesia untuk fitur NLP offline
     * (mendukung "250rb", "250 ribu", "1,5jt", "1.5 juta", "Rp 350.000", "50k", dll.).
     */
    fun parseIndonesianRupiah(text: String): Long {
        if (text.isBlank()) return 0L
        val lower = text.lowercase(Locale.ROOT)

        // 1) Format juta: "1,5jt", "2 juta", "1.25 jt"
        val jutaRegex = Regex("(\\d+(?:[.,]\\d{1,2})?)\\s*(?:juta|jt)\\b")
        jutaRegex.find(lower)?.let { m ->
            val num = m.groupValues[1].replace(',', '.').toDoubleOrNull()
            if (num != null && num > 0.0) {
                val valRp = (num * 1_000_000.0).toLong()
                if (valRp in 1_000L..10_000_000_000L) return valRp
            }
        }

        // 2) Format ribu / rb / k: "250rb", "300 ribu", "75k"
        val ribuRegex = Regex("(\\d+(?:[.,]\\d{1,2})?)\\s*(?:ribu|rb|k)\\b")
        ribuRegex.find(lower)?.let { m ->
            val num = m.groupValues[1].replace(',', '.').toDoubleOrNull()
            if (num != null && num > 0.0) {
                val valRp = (num * 1_000.0).toLong()
                if (valRp in 1_000L..10_000_000_000L) return valRp
            }
        }

        // 3) Format ribuan bertitik/berkoma: "Rp 350.000", "1.250.000", "250,000"
        val formattedRegex = Regex("(?:rp\\.?\\s*)?(\\d{1,3}(?:[.,]\\d{3})+)")
        val formattedMax = formattedRegex.findAll(lower)
            .mapNotNull { it.groupValues[1].replace(".", "").replace(",", "").toLongOrNull() }
            .filter { it in 1_000L..10_000_000_000L }
            .maxOrNull()
        if (formattedMax != null) return formattedMax

        // 4) Format angka polos yang diawali Rp atau angka 4-9 digit (hindari nomor HP 08... & NIK 16 digit)
        val rpPlainRegex = Regex("rp\\.?\\s*(\\d{4,10})")
        rpPlainRegex.find(lower)?.groupValues?.getOrNull(1)?.toLongOrNull()?.let {
            if (it in 1_000L..10_000_000_000L) return it
        }

        val plainNumRegex = Regex("(?<!\\d)(\\d{4,9})(?!\\d)")
        return plainNumRegex.findAll(lower)
            .map { it.groupValues[1] }
            .filterNot { it.startsWith("08") || it.startsWith("628") || it.startsWith("202") && it.length == 4 }
            .mapNotNull { it.toLongOrNull() }
            .filter { it in 1_000L..500_000_000L }
            .maxOrNull() ?: 0L
    }

    fun roundToNearest(amount: Long, step: Long = 5_000L): Long {
        if (amount <= 0L || step <= 1L) return amount.coerceAtLeast(0L)
        return ((amount + step / 2) / step) * step
    }
}
