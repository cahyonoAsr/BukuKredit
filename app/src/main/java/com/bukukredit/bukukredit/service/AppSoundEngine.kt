package com.bukukredit.bukukredit.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.util.Log
import androidx.compose.runtime.staticCompositionLocalOf
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class SoundClipCategory(val labelId: String) {
    SENTUHAN("Sentuhan & Klik"),
    KASIR("Kasir & Keuangan"),
    SUKSES("Sukses & Lunas"),
    LONCENG("Lonceng & Notif"),
    INSTRUMEN("Instrumen & Musik"),
    TRANSISI("Transisi & Peringatan")
}

enum class SoundPackPreset(val labelId: String, val description: String) {
    MODERN_CHIME("Modern Chime", "Nada lembut modern & profesional"),
    CASH_REGISTER("Kasir & Koin", "Efek mesin kasir, koin & lonceng"),
    SOFT_POP("Soft Pop Halus", "Ketukan pop ringan & nyaman"),
    BANK_BELL("Lonceng Bank", "Nada lonceng finansial elegan"),
    MINIMAL_CLICK("Minimalis Ringan", "Klik singkat cepat & hemat fokus"),
    CUSTOM("Kustom Per Fitur", "Atur 50 suara tiap fitur secara bebas")
}

/**
 * 50 completely distinct synthesized audio effects (plus [NONE] for mute).
 * Every playable clip has a mathematically unique acoustic recipe & PCM signature.
 */
enum class SoundClip(
    val labelId: String,
    val shortHint: String,
    val category: SoundClipCategory
) {
    NONE("Senyap (Mati)", "Tidak ada suara", SoundClipCategory.SENTUHAN),

    // 1. Sentuhan & Klik (10 suara)
    TAP_SOFT("Ketuk Halus", "Sentuhan lembut hangat", SoundClipCategory.SENTUHAN),
    TAP_TICK("Klik Presisi", "Klik cepat responsif", SoundClipCategory.SENTUHAN),
    POP_BUBBLE("Pop Lembut", "Gelembung udara modern", SoundClipCategory.SENTUHAN),
    CALCULATOR_KEY("Tombol Kalkulator", "Klik tombol angka tegas", SoundClipCategory.SENTUHAN),
    WOOD_KNOCK("Ketuk Kayu Jati", "Resonansi kayu hangat", SoundClipCategory.SENTUHAN),
    BAMBOO_TAP("Ketuk Bambu", "Ketukan bambu berongga", SoundClipCategory.SENTUHAN),
    WATER_DROP("Tetes Air Jernih", "Plink tetesan air naik", SoundClipCategory.SENTUHAN),
    TYPEWRITER_CLICK("Klik Mesin Ketik", "Klik mekanik ganda tajam", SoundClipCategory.SENTUHAN),
    GLASS_CLINK("Dentang Kaca Tipis", "Kristal kaca jernih singkat", SoundClipCategory.SENTUHAN),
    PEBBLE_SNAP("Jentik Batu Halus", "Ketukan batu alami redam", SoundClipCategory.SENTUHAN),

    // 2. Kasir & Keuangan (10 suara)
    CASH_CHA_CHING("Kasir Cha-Ching", "Suara mesin kasir klasik", SoundClipCategory.KASIR),
    COIN_DROP("Koin Masuk", "Dentingan koin logam", SoundClipCategory.KASIR),
    COIN_CASCADE("Hujan Koin Emas", "Rentetan 4 koin beruntun", SoundClipCategory.KASIR),
    REGISTER_DRAWER("Laci Kasir Terbuka", "Kait laci + lonceng terang", SoundClipCategory.KASIR),
    VAULT_UNLOCK("Brankas Terbuka", "Kunci baja + akord aman", SoundClipCategory.KASIR),
    STAMP_APPROVED("Stempel Lunas", "Hentakan stempel tegas", SoundClipCategory.KASIR),
    SCANNER_BEEP("Scanner Barcode", "Bip pemindai toko cepat", SoundClipCategory.KASIR),
    POS_PAYMENT_OK("EDC Tap Sukses", "Nada bayar kartu modern", SoundClipCategory.KASIR),
    SILVER_BELL("Lonceng Kasir Perak", "Bel meja logam perak nyaring", SoundClipCategory.KASIR),
    GOLD_CHIME("Dentang Koin Emas", "Resonansi perunggu emas hangat", SoundClipCategory.KASIR),

    // 3. Sukses & Lunas (8 suara)
    SUCCESS_CHIME("Chime Sukses", "Akord berhasil jernih", SoundClipCategory.SUKSES),
    LUNAS_FANFARE("Fanfare Lunas", "Melodi pelunasan meriah", SoundClipCategory.SUKSES),
    HARP_VICTORY("Harpa Kemenangan", "Arpeggio harpa 5 nada", SoundClipCategory.SUKSES),
    TRIUMPH_BRASS("Terompet Prestasi", "Fanfare kuningan gagah", SoundClipCategory.SUKSES),
    SPARKLE_ASCEND("Kilau Naik", "6 nada kilau kristal naik", SoundClipCategory.SUKSES),
    CROWN_CHORD("Akord Mahkota", "Akord Cmaj7 megah lembut", SoundClipCategory.SUKSES),
    CHECKMARK_BLING("Centang Berkilau", "Interval kuin naik berkilau", SoundClipCategory.SUKSES),
    LEVEL_UP_GLIDE("Naik Level Halus", "Melodi naik 4 langkah ceria", SoundClipCategory.SUKSES),

    // 4. Lonceng & Notifikasi (8 suara)
    NOTIFICATION_DING("Lonceng Notif", "Dentang pemberitahuan", SoundClipCategory.LONCENG),
    CRYSTAL_BELL("Bel Kristal", "Bel FM kristal panjang", SoundClipCategory.LONCENG),
    TEMPLE_GONG("Gong Lembut", "Dentang gong dalam menenangkan", SoundClipCategory.LONCENG),
    DOOR_CHIME("Bel Toko Ramah", "Nada bel pintu toko klasik", SoundClipCategory.LONCENG),
    WIND_CHIME("Lonceng Angin", "Gugus lonceng angin halus", SoundClipCategory.LONCENG),
    CELESTA_PING("Celesta Jernih", "Ping celesta orkestra tinggi", SoundClipCategory.LONCENG),
    SONAR_PING("Sonar Jernih", "Sinyal sonar gema halus", SoundClipCategory.LONCENG),
    RADIO_PULSE("Sinyal Pesan", "3 pulsa digital ringkas", SoundClipCategory.LONCENG),

    // 5. Instrumen & Musik (8 suara)
    MARIMBA_UP("Marimba Naik", "3 nada kayu marimba ceria", SoundClipCategory.INSTRUMEN),
    KALIMBA_PLUCK("Petik Kalimba", "Petikan kalimba resonan", SoundClipCategory.INSTRUMEN),
    PIANO_WARM("Piano Hangat", "Akord piano elektrik lembut", SoundClipCategory.INSTRUMEN),
    GUITAR_HARMONIC("Harmonik Gitar", "Petikan harmonik senar nilon", SoundClipCategory.INSTRUMEN),
    FLUTE_BREATH("Seruling Halus", "Tiupan seruling bervibrato", SoundClipCategory.INSTRUMEN),
    XYLOPHONE_BRIGHT("Silofon Cerah", "Ketukan ganda silofon terang", SoundClipCategory.INSTRUMEN),
    VIBRAPHONE_DREAM("Vibrafon Lembut", "Akord vibrafon bergetar halus", SoundClipCategory.INSTRUMEN),
    SYNTH_PLUCK("Synth Modern", "Petikan synth analog bersih", SoundClipCategory.INSTRUMEN),

    // 6. Transisi & Peringatan (6 suara)
    SWITCH_SWOOSH("Swoosh Mode", "Transisi beralih mode", SoundClipCategory.TRANSISI),
    WARNING_BEEP("Peringatan Halus", "Nada gagal / validasi", SoundClipCategory.TRANSISI),
    WHOOSH_DOWN("Geser Turun", "Luncuran nada halus menurun", SoundClipCategory.TRANSISI),
    PORTAL_GLIDE("Transisi Kaca", "Geseran harmonik kristal ganda", SoundClipCategory.TRANSISI),
    SOFT_BUZZ_ERROR("Getar Peringatan", "Pulsa ganda peringatan redam", SoundClipCategory.TRANSISI),
    ALARM_URGENT("Pengingat Jatuh Tempo", "3 nada perhatian jatuh tempo", SoundClipCategory.TRANSISI);

    companion object {
        val playableClips: List<SoundClip> by lazy {
            entries.filter { it != NONE }
        }
    }
}

enum class SoundEvent(val labelId: String, val subtitle: String) {
    NAVIGATION("Navigasi & Tab", "Saat berpindah tab atau menu utama"),
    MODE_SWITCH("Beralih Mode Kredit / Hutang", "Saat mengganti Mode Kredit Barang ↔ Hutang Piutang"),
    PAYMENT_SUCCESS("Pembayaran Cicilan / Angsuran", "Saat setoran atau cicilan berhasil dicatat"),
    PAID_OFF_LUNAS("Pelunasan (LUNAS)", "Saat kontrak kredit atau hutang resmi lunas"),
    RECORD_SAVED("Simpan Data & Kontrak", "Saat menyimpan pelanggan, barang, kontrak, atau kas"),
    CALCULATOR_TAP("Tombol Kalkulator", "Saat menghitung simulasi kredit / pinjaman"),
    NOTIFICATION("Notifikasi & Chat", "Saat ada pesan chat atau pengajuan baru"),
    WARNING_ERROR("Peringatan & Error", "Saat input salah atau aksi ditolak")
}

data class AppSoundPreferences(
    val enabled: Boolean = true,
    val volume: Float = 0.85f,
    val soundPack: SoundPackPreset = SoundPackPreset.MODERN_CHIME,
    val separateModeTone: Boolean = true,
    val navEnabled: Boolean = true,
    val navClip: SoundClip = SoundClip.TAP_SOFT,
    val modeSwitchEnabled: Boolean = true,
    val modeSwitchClip: SoundClip = SoundClip.SWITCH_SWOOSH,
    val paymentEnabled: Boolean = true,
    val paymentClip: SoundClip = SoundClip.CASH_CHA_CHING,
    val lunasEnabled: Boolean = true,
    val lunasClip: SoundClip = SoundClip.LUNAS_FANFARE,
    val saveEnabled: Boolean = true,
    val saveClip: SoundClip = SoundClip.SUCCESS_CHIME,
    val calculatorEnabled: Boolean = true,
    val calculatorClip: SoundClip = SoundClip.CALCULATOR_KEY,
    val notificationEnabled: Boolean = true,
    val notificationClip: SoundClip = SoundClip.NOTIFICATION_DING,
    val warningEnabled: Boolean = true,
    val warningClip: SoundClip = SoundClip.WARNING_BEEP
) {
    fun isEventEnabled(event: SoundEvent): Boolean = when (event) {
        SoundEvent.NAVIGATION -> navEnabled
        SoundEvent.MODE_SWITCH -> modeSwitchEnabled
        SoundEvent.PAYMENT_SUCCESS -> paymentEnabled
        SoundEvent.PAID_OFF_LUNAS -> lunasEnabled
        SoundEvent.RECORD_SAVED -> saveEnabled
        SoundEvent.CALCULATOR_TAP -> calculatorEnabled
        SoundEvent.NOTIFICATION -> notificationEnabled
        SoundEvent.WARNING_ERROR -> warningEnabled
    }

    fun clipForEvent(event: SoundEvent): SoundClip = when (event) {
        SoundEvent.NAVIGATION -> navClip
        SoundEvent.MODE_SWITCH -> modeSwitchClip
        SoundEvent.PAYMENT_SUCCESS -> paymentClip
        SoundEvent.PAID_OFF_LUNAS -> lunasClip
        SoundEvent.RECORD_SAVED -> saveClip
        SoundEvent.CALCULATOR_TAP -> calculatorClip
        SoundEvent.NOTIFICATION -> notificationClip
        SoundEvent.WARNING_ERROR -> warningClip
    }

    fun withEventEnabled(event: SoundEvent, isEnabled: Boolean): AppSoundPreferences = when (event) {
        SoundEvent.NAVIGATION -> copy(navEnabled = isEnabled)
        SoundEvent.MODE_SWITCH -> copy(modeSwitchEnabled = isEnabled)
        SoundEvent.PAYMENT_SUCCESS -> copy(paymentEnabled = isEnabled)
        SoundEvent.PAID_OFF_LUNAS -> copy(lunasEnabled = isEnabled)
        SoundEvent.RECORD_SAVED -> copy(saveEnabled = isEnabled)
        SoundEvent.CALCULATOR_TAP -> copy(calculatorEnabled = isEnabled)
        SoundEvent.NOTIFICATION -> copy(notificationEnabled = isEnabled)
        SoundEvent.WARNING_ERROR -> copy(warningEnabled = isEnabled)
    }

    fun withEventClip(event: SoundEvent, clip: SoundClip): AppSoundPreferences = when (event) {
        SoundEvent.NAVIGATION -> copy(soundPack = SoundPackPreset.CUSTOM, navClip = clip)
        SoundEvent.MODE_SWITCH -> copy(soundPack = SoundPackPreset.CUSTOM, modeSwitchClip = clip)
        SoundEvent.PAYMENT_SUCCESS -> copy(soundPack = SoundPackPreset.CUSTOM, paymentClip = clip)
        SoundEvent.PAID_OFF_LUNAS -> copy(soundPack = SoundPackPreset.CUSTOM, lunasClip = clip)
        SoundEvent.RECORD_SAVED -> copy(soundPack = SoundPackPreset.CUSTOM, saveClip = clip)
        SoundEvent.CALCULATOR_TAP -> copy(soundPack = SoundPackPreset.CUSTOM, calculatorClip = clip)
        SoundEvent.NOTIFICATION -> copy(soundPack = SoundPackPreset.CUSTOM, notificationClip = clip)
        SoundEvent.WARNING_ERROR -> copy(soundPack = SoundPackPreset.CUSTOM, warningClip = clip)
    }

    fun applyPack(pack: SoundPackPreset): AppSoundPreferences = when (pack) {
        SoundPackPreset.MODERN_CHIME -> copy(
            soundPack = pack,
            navClip = SoundClip.TAP_SOFT,
            modeSwitchClip = SoundClip.SWITCH_SWOOSH,
            paymentClip = SoundClip.CASH_CHA_CHING,
            lunasClip = SoundClip.LUNAS_FANFARE,
            saveClip = SoundClip.SUCCESS_CHIME,
            calculatorClip = SoundClip.CALCULATOR_KEY,
            notificationClip = SoundClip.NOTIFICATION_DING,
            warningClip = SoundClip.WARNING_BEEP
        )
        SoundPackPreset.CASH_REGISTER -> copy(
            soundPack = pack,
            navClip = SoundClip.TAP_TICK,
            modeSwitchClip = SoundClip.COIN_DROP,
            paymentClip = SoundClip.CASH_CHA_CHING,
            lunasClip = SoundClip.COIN_CASCADE,
            saveClip = SoundClip.POS_PAYMENT_OK,
            calculatorClip = SoundClip.SCANNER_BEEP,
            notificationClip = SoundClip.SILVER_BELL,
            warningClip = SoundClip.WARNING_BEEP
        )
        SoundPackPreset.SOFT_POP -> copy(
            soundPack = pack,
            navClip = SoundClip.POP_BUBBLE,
            modeSwitchClip = SoundClip.PORTAL_GLIDE,
            paymentClip = SoundClip.CHECKMARK_BLING,
            lunasClip = SoundClip.HARP_VICTORY,
            saveClip = SoundClip.WATER_DROP,
            calculatorClip = SoundClip.BAMBOO_TAP,
            notificationClip = SoundClip.WIND_CHIME,
            warningClip = SoundClip.SOFT_BUZZ_ERROR
        )
        SoundPackPreset.BANK_BELL -> copy(
            soundPack = pack,
            navClip = SoundClip.GLASS_CLINK,
            modeSwitchClip = SoundClip.DOOR_CHIME,
            paymentClip = SoundClip.GOLD_CHIME,
            lunasClip = SoundClip.CROWN_CHORD,
            saveClip = SoundClip.VAULT_UNLOCK,
            calculatorClip = SoundClip.CALCULATOR_KEY,
            notificationClip = SoundClip.CRYSTAL_BELL,
            warningClip = SoundClip.WARNING_BEEP
        )
        SoundPackPreset.MINIMAL_CLICK -> copy(
            soundPack = pack,
            navClip = SoundClip.TAP_TICK,
            modeSwitchClip = SoundClip.PEBBLE_SNAP,
            paymentClip = SoundClip.SUCCESS_CHIME,
            lunasClip = SoundClip.SPARKLE_ASCEND,
            saveClip = SoundClip.WOOD_KNOCK,
            calculatorClip = SoundClip.TYPEWRITER_CLICK,
            notificationClip = SoundClip.CELESTA_PING,
            warningClip = SoundClip.WARNING_BEEP
        )
        SoundPackPreset.CUSTOM -> copy(soundPack = pack)
    }

    /**
     * Resolves the effective sound clip and pitch factor for a given event and app mode.
     * Mode Kredit uses warm bright harmonic tuning (1.0f); Mode Hutang Piutang shifts
     * slightly deeper and crisper (0.88f) when [separateModeTone] is enabled.
     */
    fun resolvePlayback(event: SoundEvent, mode: AppOperatingMode): Pair<SoundClip, Float>? {
        if (!enabled || volume <= 0.01f) return null
        if (!isEventEnabled(event)) return null
        val clip = clipForEvent(event)
        if (clip == SoundClip.NONE) return null
        val pitchFactor = if (separateModeTone && mode == AppOperatingMode.HUTANG_PIUTANG) {
            0.88f
        } else {
            1.0f
        }
        return clip to pitchFactor
    }
}

val LocalAppSoundPlayer = staticCompositionLocalOf<(SoundEvent) -> Unit> { {} }

/**
 * Dual-engine, low-latency, offline audio synthesizer & player supporting 50 completely unique sounds:
 * - Preloads the core default event sounds immediately on [init] off the Main thread.
 * - Lazily synthesizes, caches to WAV, and loads any of the 50 clips on demand so cold start stays fast.
 */
object AppSoundEngine {
    private const val TAG = "AppSoundEngine"
    private const val SAMPLE_RATE = 44_100
    private const val CACHE_DIR_NAME = "bukukredit_sfx_v4"

    private val CORE_PRELOAD_CLIPS = setOf(
        SoundClip.TAP_SOFT,
        SoundClip.TAP_TICK,
        SoundClip.POP_BUBBLE,
        SoundClip.CALCULATOR_KEY,
        SoundClip.CASH_CHA_CHING,
        SoundClip.COIN_DROP,
        SoundClip.SUCCESS_CHIME,
        SoundClip.LUNAS_FANFARE,
        SoundClip.SWITCH_SWOOSH,
        SoundClip.NOTIFICATION_DING,
        SoundClip.WARNING_BEEP
    )

    private val pcmCache = ConcurrentHashMap<String, ShortArray>()
    private val initExecutor = ThreadPoolExecutor(
        0,
        1,
        15L,
        TimeUnit.SECONDS,
        LinkedBlockingQueue()
    ) { runnable ->
        Thread(runnable, "BukuKredit-AudioInit").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY
        }
    }
    private val fallbackExecutor = ThreadPoolExecutor(
        0,
        1,
        15L,
        TimeUnit.SECONDS,
        LinkedBlockingQueue()
    ) { runnable ->
        Thread(runnable, "BukuKredit-AudioFallback").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY + 1
        }
    }

    @Volatile
    private var appCacheDir: File? = null

    @Volatile
    private var soundPool: SoundPool? = null
    private val soundPoolInitialized = AtomicBoolean(false)
    private val clipToSoundId = ConcurrentHashMap<SoundClip, Int>()
    private val loadedSoundIds: MutableSet<Int> = Collections.newSetFromMap(ConcurrentHashMap<Int, Boolean>())

    @Volatile
    private var lastPlayTimestamps = ConcurrentHashMap<SoundEvent, Long>()
    private val pendingFallbackTasks = AtomicInteger(0)
    private const val MAX_PENDING_FALLBACK_SOUNDS = 3

    fun init(context: Context) {
        val appContext = context.applicationContext
        appCacheDir = appContext.cacheDir
        if (!soundPoolInitialized.compareAndSet(false, true)) return
        initExecutor.execute {
            runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val pool = SoundPool.Builder()
                    .setMaxStreams(6)
                    .setAudioAttributes(attrs)
                    .build()

                pool.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) {
                        loadedSoundIds.add(sampleId)
                    } else {
                        Log.w(TAG, "SoundPool failed to load sampleId=$sampleId status=$status")
                    }
                }
                soundPool = pool

                val sfxDir = File(appContext.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
                CORE_PRELOAD_CLIPS.forEach { clip ->
                    ensureClipLoadedLocked(pool, sfxDir, clip)
                }
            }.onFailure { err ->
                Log.w(TAG, "SoundPool init failed; will use AudioTrack fallback", err)
                soundPoolInitialized.set(false)
            }
        }
    }

    private fun ensureClipLoadedLocked(pool: SoundPool, sfxDir: File, clip: SoundClip) {
        if (clip == SoundClip.NONE || clipToSoundId.containsKey(clip)) return
        val wavFile = File(sfxDir, "${clip.name.lowercase()}.wav")
        if (!wavFile.exists() || wavFile.length() <= 44L) {
            val samples = pcmCache.getOrPut("${clip.name}_100") {
                synthesizeClipPcm(clip, 1.0f)
            }
            if (samples.isNotEmpty()) {
                wavFile.writeBytes(encodeWavBytes(samples, SAMPLE_RATE))
            }
        }
        if (wavFile.exists() && wavFile.length() > 44L) {
            val soundId = pool.load(wavFile.absolutePath, 1)
            if (soundId > 0) {
                clipToSoundId[clip] = soundId
            }
        }
    }

    private fun enqueueLazySoundPoolLoad(clip: SoundClip) {
        val pool = soundPool ?: return
        val baseDir = appCacheDir ?: return
        if (clip == SoundClip.NONE || clipToSoundId.containsKey(clip)) return
        initExecutor.execute {
            runCatching {
                val sfxDir = File(baseDir, CACHE_DIR_NAME).apply { mkdirs() }
                ensureClipLoadedLocked(pool, sfxDir, clip)
            }
        }
    }

    fun getDeviceMediaVolumePercent(context: Context): Int {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 100
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
            ((cur.toFloat() / max.toFloat()) * 100f).roundToInt()
        }.getOrDefault(100)
    }

    fun raiseDeviceMediaVolumeIfMuted(context: Context): Int {
        return runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 100
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (cur == 0) {
                val target = (max * 0.6f).roundToInt().coerceAtLeast(1)
                am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            } else {
                am.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_RAISE,
                    AudioManager.FLAG_SHOW_UI
                )
            }
            getDeviceMediaVolumePercent(context)
        }.getOrDefault(100)
    }

    fun play(
        event: SoundEvent,
        prefs: AppSoundPreferences,
        mode: AppOperatingMode = AppOperatingMode.KREDIT
    ) {
        val resolved = prefs.resolvePlayback(event, mode) ?: return
        val now = System.currentTimeMillis()
        val prev = lastPlayTimestamps[event] ?: 0L
        val throttleMs = if (event == SoundEvent.CALCULATOR_TAP || event == SoundEvent.NAVIGATION) 40L else 100L
        if (now - prev < throttleMs) return
        lastPlayTimestamps[event] = now
        playClipInternal(resolved.first, prefs.volume, resolved.second)
    }

    fun previewClip(
        clip: SoundClip,
        volume: Float,
        mode: AppOperatingMode = AppOperatingMode.KREDIT,
        separateModeTone: Boolean = true
    ) {
        if (clip == SoundClip.NONE || volume <= 0.01f) return
        val pitch = if (separateModeTone && mode == AppOperatingMode.HUTANG_PIUTANG) 0.88f else 1.0f
        playClipInternal(clip, volume, pitch)
    }

    private fun playClipInternal(clip: SoundClip, volume: Float, pitchFactor: Float) {
        val safeVol = volume.coerceIn(0.05f, 1.0f)
        val safePitch = pitchFactor.coerceIn(0.7f, 1.3f)

        val pool = soundPool
        val soundId = clipToSoundId[clip]
        if (pool != null && soundId != null && loadedSoundIds.contains(soundId)) {
            val streamId = runCatching {
                pool.play(soundId, safeVol, safeVol, 1, 0, safePitch)
            }.getOrDefault(0)
            if (streamId != 0) {
                return
            }
        } else if (pool != null && soundId == null) {
            enqueueLazySoundPoolLoad(clip)
        }

        if (pendingFallbackTasks.get() >= MAX_PENDING_FALLBACK_SOUNDS) return
        pendingFallbackTasks.incrementAndGet()
        val pitchKey = (safePitch * 100).roundToInt()
        val cacheKey = "${clip.name}_$pitchKey"

        fallbackExecutor.execute {
            try {
                runCatching {
                    val samples = pcmCache.getOrPut(cacheKey) {
                        synthesizeClipPcm(clip, safePitch)
                    }
                    if (samples.isEmpty()) return@runCatching

                    val tailSamples = (SAMPLE_RATE * 0.16).roundToInt()
                    val padded = ShortArray(samples.size + tailSamples)
                    System.arraycopy(samples, 0, padded, 0, samples.size)

                    val minBuf = AudioTrack.getMinBufferSize(
                        SAMPLE_RATE,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(4096)

                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(minBuf)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()

                    try {
                        if (track.state != AudioTrack.STATE_INITIALIZED) {
                            Log.w(TAG, "AudioTrack failed to initialize (state=${track.state})")
                            return@runCatching
                        }
                        track.setVolume(safeVol)
                        track.play()
                        var offset = 0
                        while (offset < padded.size) {
                            val written = track.write(
                                padded,
                                offset,
                                padded.size - offset,
                                AudioTrack.WRITE_BLOCKING
                            )
                            if (written <= 0) break
                            offset += written
                        }
                        Thread.sleep(70L)
                    } finally {
                        runCatching {
                            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                                track.stop()
                            }
                            track.release()
                        }
                    }
                }.onFailure { err ->
                    Log.w(TAG, "AudioTrack fallback playback error", err)
                }
            } finally {
                pendingFallbackTasks.decrementAndGet()
            }
        }
    }

    internal fun encodeWavBytes(pcm: ShortArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
        val dataSize = pcm.size * 2
        val byteRate = sampleRate * 2
        val out = ByteArrayOutputStream(44 + dataSize)

        fun writeAscii(text: String) {
            out.write(text.toByteArray(Charsets.US_ASCII))
        }
        fun writeIntLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
            out.write((v shr 16) and 0xFF)
            out.write((v shr 24) and 0xFF)
        }
        fun writeShortLE(v: Int) {
            out.write(v and 0xFF)
            out.write((v shr 8) and 0xFF)
        }

        writeAscii("RIFF")
        writeIntLE(36 + dataSize)
        writeAscii("WAVE")
        writeAscii("fmt ")
        writeIntLE(16)
        writeShortLE(1)
        writeShortLE(1)
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(2)
        writeShortLE(16)
        writeAscii("data")
        writeIntLE(dataSize)

        val pcmBytes = ByteArray(dataSize)
        var idx = 0
        for (sample in pcm) {
            val s = sample.toInt()
            pcmBytes[idx++] = (s and 0xFF).toByte()
            pcmBytes[idx++] = ((s shr 8) and 0xFF).toByte()
        }
        out.write(pcmBytes)
        return out.toByteArray()
    }

    internal fun synthesizeClipPcm(clip: SoundClip, pitchFactor: Float): ShortArray {
        val p = pitchFactor.coerceIn(0.7f, 1.3f)
        return when (clip) {
            SoundClip.NONE -> ShortArray(0)

            // === 1. SENTUHAN & KLIK (10 suara unik) ===
            SoundClip.TAP_SOFT -> renderTones(
                durationSec = 0.080,
                notes = listOf(ToneSpec(620.0 * p, 0.0, 0.072, 0.85, decayRate = 38.0, harmonic2 = 0.22))
            )

            SoundClip.TAP_TICK -> renderTones(
                durationSec = 0.055,
                notes = listOf(
                    ToneSpec(1280.0 * p, 0.0, 0.045, 0.80, decayRate = 68.0),
                    ToneSpec(2150.0 * p, 0.0, 0.028, 0.42, decayRate = 95.0)
                )
            )

            SoundClip.POP_BUBBLE -> renderSweep(
                durationSec = 0.095,
                startFreq = 350.0 * p,
                endFreq = 820.0 * p,
                gain = 0.85,
                decayRate = 24.0
            )

            SoundClip.CALCULATOR_KEY -> renderTones(
                durationSec = 0.065,
                notes = listOf(ToneSpec(960.0 * p, 0.0, 0.055, 0.80, decayRate = 55.0, harmonic2 = 0.20))
            )

            SoundClip.WOOD_KNOCK -> renderTones(
                durationSec = 0.110,
                notes = listOf(
                    ToneSpec(412.0 * p, 0.0, 0.095, 0.88, decayRate = 42.0, harmonic2 = 0.34, harmonic3 = 0.18),
                    ToneSpec(888.0 * p, 0.0, 0.055, 0.48, decayRate = 70.0)
                )
            )

            SoundClip.BAMBOO_TAP -> renderFmTone(
                durationSec = 0.130,
                carrierHz = 545.0 * p,
                modulatorHz = 1285.0 * p,
                modIndex = 1.6,
                decayRate = 30.0
            )

            SoundClip.WATER_DROP -> renderExpSweep(
                durationSec = 0.135,
                startFreq = 460.0 * p,
                endFreq = 1360.0 * p,
                decayRate = 19.0
            )

            SoundClip.TYPEWRITER_CLICK -> renderTones(
                durationSec = 0.090,
                notes = listOf(
                    ToneSpec(1820.0 * p, 0.000, 0.024, 0.85, decayRate = 120.0, harmonic2 = 0.45),
                    ToneSpec(910.0 * p, 0.028, 0.042, 0.72, decayRate = 85.0, harmonic3 = 0.32)
                )
            )

            SoundClip.GLASS_CLINK -> renderTones(
                durationSec = 0.220,
                notes = listOf(
                    ToneSpec(2340.0 * p, 0.0, 0.20, 0.75, decayRate = 18.0),
                    ToneSpec(3785.0 * p, 0.0, 0.14, 0.45, decayRate = 24.0)
                )
            )

            SoundClip.PEBBLE_SNAP -> renderTones(
                durationSec = 0.075,
                notes = listOf(
                    ToneSpec(315.0 * p, 0.0, 0.068, 0.90, decayRate = 58.0, harmonic2 = 0.14),
                    ToneSpec(760.0 * p, 0.005, 0.036, 0.42, decayRate = 92.0)
                )
            )

            // === 2. KASIR & KEUANGAN (10 suara unik) ===
            SoundClip.CASH_CHA_CHING -> renderTones(
                durationSec = 0.48,
                notes = listOf(
                    ToneSpec(1046.5 * p, 0.00, 0.08, 0.55, decayRate = 40.0, harmonic2 = 0.35),
                    ToneSpec(1568.0 * p, 0.06, 0.40, 0.78, decayRate = 8.5, harmonic2 = 0.34, harmonic3 = 0.20),
                    ToneSpec(2093.0 * p, 0.09, 0.38, 0.72, decayRate = 7.5, harmonic2 = 0.28)
                )
            )

            SoundClip.COIN_DROP -> renderTones(
                durationSec = 0.38,
                notes = listOf(
                    ToneSpec(1318.5 * p, 0.00, 0.16, 0.65, decayRate = 15.0, harmonic2 = 0.28),
                    ToneSpec(1975.5 * p, 0.07, 0.29, 0.78, decayRate = 10.5, harmonic2 = 0.24, harmonic3 = 0.15)
                )
            )

            SoundClip.COIN_CASCADE -> renderTones(
                durationSec = 0.56,
                notes = listOf(
                    ToneSpec(1396.9 * p, 0.00, 0.14, 0.58, decayRate = 17.0, harmonic2 = 0.30),
                    ToneSpec(1661.2 * p, 0.07, 0.16, 0.66, decayRate = 15.0, harmonic2 = 0.28),
                    ToneSpec(2093.0 * p, 0.14, 0.20, 0.74, decayRate = 12.0, harmonic2 = 0.26),
                    ToneSpec(2637.0 * p, 0.21, 0.32, 0.84, decayRate = 9.0, harmonic2 = 0.24, harmonic3 = 0.18)
                )
            )

            SoundClip.REGISTER_DRAWER -> renderTones(
                durationSec = 0.42,
                notes = listOf(
                    ToneSpec(240.0 * p, 0.00, 0.06, 0.72, decayRate = 50.0, harmonic2 = 0.40),
                    ToneSpec(690.0 * p, 0.04, 0.07, 0.55, decayRate = 48.0),
                    ToneSpec(1760.0 * p, 0.09, 0.31, 0.85, decayRate = 9.5, harmonic2 = 0.32, harmonic3 = 0.22)
                )
            )

            SoundClip.VAULT_UNLOCK -> renderTones(
                durationSec = 0.52,
                notes = listOf(
                    ToneSpec(196.0 * p, 0.00, 0.11, 0.70, decayRate = 28.0, harmonic2 = 0.35),
                    ToneSpec(440.0 * p, 0.10, 0.38, 0.65, decayRate = 8.0, harmonic2 = 0.20),
                    ToneSpec(554.37 * p, 0.14, 0.35, 0.65, decayRate = 8.0, harmonic2 = 0.18),
                    ToneSpec(659.25 * p, 0.18, 0.32, 0.74, decayRate = 7.5, harmonic2 = 0.16)
                )
            )

            SoundClip.STAMP_APPROVED -> renderTones(
                durationSec = 0.24,
                notes = listOf(
                    ToneSpec(155.0 * p, 0.00, 0.09, 0.92, decayRate = 34.0, harmonic2 = 0.28),
                    ToneSpec(480.0 * p, 0.06, 0.14, 0.62, decayRate = 26.0, harmonic2 = 0.20)
                )
            )

            SoundClip.SCANNER_BEEP -> renderTones(
                durationSec = 0.15,
                notes = listOf(
                    ToneSpec(2420.0 * p, 0.00, 0.055, 0.78, decayRate = 14.0),
                    ToneSpec(2860.0 * p, 0.065, 0.075, 0.74, decayRate = 16.0)
                )
            )

            SoundClip.POS_PAYMENT_OK -> renderTones(
                durationSec = 0.34,
                notes = listOf(
                    ToneSpec(1046.5 * p, 0.00, 0.13, 0.70, decayRate = 16.0, harmonic2 = 0.14),
                    ToneSpec(1568.0 * p, 0.11, 0.21, 0.86, decayRate = 11.0, harmonic2 = 0.18)
                )
            )

            SoundClip.SILVER_BELL -> renderFmTone(
                durationSec = 0.46,
                carrierHz = 1860.0 * p,
                modulatorHz = 2790.0 * p,
                modIndex = 2.4,
                decayRate = 7.2
            )

            SoundClip.GOLD_CHIME -> renderFmTone(
                durationSec = 0.50,
                carrierHz = 1180.0 * p,
                modulatorHz = 1770.0 * p,
                modIndex = 1.9,
                decayRate = 6.2
            )

            // === 3. SUKSES & LUNAS (8 suara unik) ===
            SoundClip.SUCCESS_CHIME -> renderTones(
                durationSec = 0.36,
                notes = listOf(
                    ToneSpec(587.33 * p, 0.00, 0.20, 0.68, decayRate = 12.0, harmonic2 = 0.22),
                    ToneSpec(880.00 * p, 0.08, 0.26, 0.82, decayRate = 9.5, harmonic2 = 0.20)
                )
            )

            SoundClip.LUNAS_FANFARE -> renderTones(
                durationSec = 0.65,
                notes = listOf(
                    ToneSpec(523.25 * p, 0.00, 0.22, 0.62, decayRate = 10.0, harmonic2 = 0.22),
                    ToneSpec(659.25 * p, 0.09, 0.24, 0.66, decayRate = 9.5, harmonic2 = 0.22),
                    ToneSpec(783.99 * p, 0.18, 0.26, 0.72, decayRate = 9.0, harmonic2 = 0.24),
                    ToneSpec(1046.50 * p, 0.27, 0.36, 0.86, decayRate = 7.0, harmonic2 = 0.26, harmonic3 = 0.14)
                )
            )

            SoundClip.HARP_VICTORY -> renderTones(
                durationSec = 0.72,
                notes = listOf(
                    ToneSpec(440.0 * p, 0.00, 0.34, 0.56, decayRate = 8.5, harmonic2 = 0.28),
                    ToneSpec(554.37 * p, 0.07, 0.34, 0.60, decayRate = 8.2, harmonic2 = 0.26),
                    ToneSpec(659.25 * p, 0.14, 0.36, 0.66, decayRate = 7.8, harmonic2 = 0.25),
                    ToneSpec(880.0 * p, 0.21, 0.40, 0.74, decayRate = 7.2, harmonic2 = 0.22),
                    ToneSpec(1108.73 * p, 0.28, 0.42, 0.82, decayRate = 6.4, harmonic2 = 0.18)
                )
            )

            SoundClip.TRIUMPH_BRASS -> renderTones(
                durationSec = 0.62,
                notes = listOf(
                    ToneSpec(392.0 * p, 0.00, 0.16, 0.68, decayRate = 7.5, harmonic2 = 0.45, harmonic3 = 0.36),
                    ToneSpec(523.25 * p, 0.14, 0.18, 0.74, decayRate = 7.0, harmonic2 = 0.45, harmonic3 = 0.36),
                    ToneSpec(659.25 * p, 0.28, 0.32, 0.86, decayRate = 5.8, harmonic2 = 0.42, harmonic3 = 0.34)
                )
            )

            SoundClip.SPARKLE_ASCEND -> renderTones(
                durationSec = 0.58,
                notes = listOf(
                    ToneSpec(1046.5 * p, 0.00, 0.16, 0.52, decayRate = 16.0),
                    ToneSpec(1174.66 * p, 0.06, 0.16, 0.56, decayRate = 15.0),
                    ToneSpec(1318.51 * p, 0.12, 0.18, 0.62, decayRate = 14.0),
                    ToneSpec(1567.98 * p, 0.18, 0.20, 0.68, decayRate = 13.0),
                    ToneSpec(1760.0 * p, 0.24, 0.22, 0.74, decayRate = 11.5),
                    ToneSpec(2093.0 * p, 0.30, 0.26, 0.82, decayRate = 9.5, harmonic2 = 0.22)
                )
            )

            SoundClip.CROWN_CHORD -> renderTones(
                durationSec = 0.68,
                notes = listOf(
                    ToneSpec(261.63 * p, 0.00, 0.64, 0.54, decayRate = 4.8, harmonic2 = 0.22),
                    ToneSpec(329.63 * p, 0.02, 0.62, 0.56, decayRate = 5.0, harmonic2 = 0.20),
                    ToneSpec(392.00 * p, 0.04, 0.60, 0.62, decayRate = 5.2, harmonic2 = 0.20),
                    ToneSpec(493.88 * p, 0.06, 0.58, 0.64, decayRate = 5.4, harmonic2 = 0.18),
                    ToneSpec(783.99 * p, 0.08, 0.56, 0.58, decayRate = 6.0)
                )
            )

            SoundClip.CHECKMARK_BLING -> renderTones(
                durationSec = 0.32,
                notes = listOf(
                    ToneSpec(740.0 * p, 0.00, 0.12, 0.68, decayRate = 18.0, harmonic2 = 0.26),
                    ToneSpec(1108.73 * p, 0.08, 0.22, 0.85, decayRate = 11.0, harmonic2 = 0.28, harmonic3 = 0.16)
                )
            )

            SoundClip.LEVEL_UP_GLIDE -> renderTones(
                durationSec = 0.48,
                notes = listOf(
                    ToneSpec(493.88 * p, 0.00, 0.11, 0.62, decayRate = 14.0, harmonic2 = 0.30),
                    ToneSpec(622.25 * p, 0.09, 0.11, 0.68, decayRate = 13.0, harmonic2 = 0.30),
                    ToneSpec(739.99 * p, 0.18, 0.12, 0.74, decayRate = 12.0, harmonic2 = 0.30),
                    ToneSpec(987.77 * p, 0.27, 0.20, 0.86, decayRate = 9.0, harmonic2 = 0.32)
                )
            )

            // === 4. LONCENG & NOTIFIKASI (8 suara unik) ===
            SoundClip.NOTIFICATION_DING -> renderTones(
                durationSec = 0.40,
                notes = listOf(
                    ToneSpec(880.0 * p, 0.00, 0.22, 0.72, decayRate = 11.0, harmonic2 = 0.24),
                    ToneSpec(1174.66 * p, 0.10, 0.28, 0.80, decayRate = 9.5, harmonic2 = 0.20)
                )
            )

            SoundClip.CRYSTAL_BELL -> renderFmTone(
                durationSec = 0.56,
                carrierHz = 1480.0 * p,
                modulatorHz = 2960.0 * p,
                modIndex = 2.8,
                decayRate = 5.8
            )

            SoundClip.TEMPLE_GONG -> renderFmTone(
                durationSec = 0.74,
                carrierHz = 230.0 * p,
                modulatorHz = 345.0 * p,
                modIndex = 3.2,
                decayRate = 3.9
            )

            SoundClip.DOOR_CHIME -> renderTones(
                durationSec = 0.54,
                notes = listOf(
                    ToneSpec(659.25 * p, 0.00, 0.26, 0.76, decayRate = 8.5, harmonic2 = 0.20),
                    ToneSpec(523.25 * p, 0.20, 0.33, 0.82, decayRate = 7.2, harmonic2 = 0.20)
                )
            )

            SoundClip.WIND_CHIME -> renderTones(
                durationSec = 0.62,
                notes = listOf(
                    ToneSpec(1760.0 * p, 0.00, 0.38, 0.54, decayRate = 8.2),
                    ToneSpec(2217.46 * p, 0.05, 0.42, 0.62, decayRate = 7.6),
                    ToneSpec(2637.02 * p, 0.11, 0.44, 0.66, decayRate = 7.2),
                    ToneSpec(3135.96 * p, 0.18, 0.42, 0.58, decayRate = 7.8)
                )
            )

            SoundClip.CELESTA_PING -> renderTones(
                durationSec = 0.36,
                notes = listOf(
                    ToneSpec(1760.0 * p, 0.00, 0.32, 0.76, decayRate = 10.5, harmonic2 = 0.12),
                    ToneSpec(2637.02 * p, 0.02, 0.24, 0.46, decayRate = 14.0)
                )
            )

            SoundClip.SONAR_PING -> renderTones(
                durationSec = 0.58,
                notes = listOf(
                    ToneSpec(1244.51 * p, 0.00, 0.26, 0.85, decayRate = 9.0),
                    ToneSpec(1244.51 * p, 0.25, 0.28, 0.34, decayRate = 10.5)
                )
            )

            SoundClip.RADIO_PULSE -> renderTones(
                durationSec = 0.30,
                notes = listOf(
                    ToneSpec(1580.0 * p, 0.00, 0.055, 0.74, decayRate = 20.0),
                    ToneSpec(1580.0 * p, 0.09, 0.055, 0.74, decayRate = 20.0),
                    ToneSpec(1980.0 * p, 0.18, 0.10, 0.84, decayRate = 15.0)
                )
            )

            // === 5. INSTRUMEN & MUSIK (8 suara unik) ===
            SoundClip.MARIMBA_UP -> renderTones(
                durationSec = 0.38,
                notes = listOf(
                    ToneSpec(392.0 * p, 0.00, 0.13, 0.76, decayRate = 22.0, harmonic3 = 0.16),
                    ToneSpec(493.88 * p, 0.09, 0.14, 0.80, decayRate = 20.0, harmonic3 = 0.16),
                    ToneSpec(587.33 * p, 0.18, 0.19, 0.86, decayRate = 16.0, harmonic3 = 0.18)
                )
            )

            SoundClip.KALIMBA_PLUCK -> renderFmTone(
                durationSec = 0.34,
                carrierHz = 698.46 * p,
                modulatorHz = 1396.92 * p,
                modIndex = 1.15,
                decayRate = 11.0
            )

            SoundClip.PIANO_WARM -> renderTones(
                durationSec = 0.56,
                notes = listOf(
                    ToneSpec(349.23 * p, 0.00, 0.52, 0.64, decayRate = 6.4, harmonic2 = 0.32, harmonic3 = 0.14),
                    ToneSpec(440.00 * p, 0.02, 0.50, 0.62, decayRate = 6.8, harmonic2 = 0.28, harmonic3 = 0.12),
                    ToneSpec(523.25 * p, 0.04, 0.48, 0.66, decayRate = 7.2, harmonic2 = 0.24)
                )
            )

            SoundClip.GUITAR_HARMONIC -> renderTones(
                durationSec = 0.48,
                notes = listOf(
                    ToneSpec(659.25 * p, 0.00, 0.45, 0.80, decayRate = 7.0, harmonic2 = 0.18),
                    ToneSpec(1318.51 * p, 0.00, 0.28, 0.34, decayRate = 12.0)
                )
            )

            SoundClip.FLUTE_BREATH -> renderVibratoTone(
                durationSec = 0.44,
                baseFreqHz = 880.0 * p,
                vibratoRateHz = 6.0,
                vibratoDepthHz = 14.0,
                decayRate = 4.6
            )

            SoundClip.XYLOPHONE_BRIGHT -> renderTones(
                durationSec = 0.26,
                notes = listOf(
                    ToneSpec(1396.91 * p, 0.00, 0.10, 0.80, decayRate = 30.0, harmonic3 = 0.26),
                    ToneSpec(2093.00 * p, 0.09, 0.15, 0.86, decayRate = 24.0, harmonic3 = 0.24)
                )
            )

            SoundClip.VIBRAPHONE_DREAM -> renderTremoloChord(
                durationSec = 0.64,
                freqs = doubleArrayOf(523.25 * p, 659.25 * p, 783.99 * p),
                tremoloHz = 7.5,
                decayRate = 4.4
            )

            SoundClip.SYNTH_PLUCK -> renderSweep(
                durationSec = 0.22,
                startFreq = 860.0 * p,
                endFreq = 430.0 * p,
                gain = 0.86,
                decayRate = 14.0
            )

            // === 6. TRANSISI & PERINGATAN (6 suara unik) ===
            SoundClip.SWITCH_SWOOSH -> renderSweep(
                durationSec = 0.18,
                startFreq = 320.0 * p,
                endFreq = 880.0 * p,
                gain = 0.85,
                decayRate = 12.0
            )

            SoundClip.WARNING_BEEP -> renderTones(
                durationSec = 0.30,
                notes = listOf(
                    ToneSpec(370.0 * p, 0.00, 0.12, 0.75, decayRate = 16.0, harmonic2 = 0.28),
                    ToneSpec(293.66 * p, 0.13, 0.15, 0.80, decayRate = 14.0, harmonic2 = 0.28)
                )
            )

            SoundClip.WHOOSH_DOWN -> renderSweep(
                durationSec = 0.21,
                startFreq = 920.0 * p,
                endFreq = 270.0 * p,
                gain = 0.84,
                decayRate = 11.5
            )

            SoundClip.PORTAL_GLIDE -> renderExpSweep(
                durationSec = 0.28,
                startFreq = 420.0 * p,
                endFreq = 1120.0 * p,
                decayRate = 9.0
            )

            SoundClip.SOFT_BUZZ_ERROR -> renderTones(
                durationSec = 0.32,
                notes = listOf(
                    ToneSpec(210.0 * p, 0.00, 0.11, 0.78, decayRate = 15.0, harmonic2 = 0.42, harmonic3 = 0.35),
                    ToneSpec(185.0 * p, 0.14, 0.16, 0.82, decayRate = 13.0, harmonic2 = 0.42, harmonic3 = 0.35)
                )
            )

            SoundClip.ALARM_URGENT -> renderTones(
                durationSec = 0.46,
                notes = listOf(
                    ToneSpec(987.77 * p, 0.00, 0.10, 0.76, decayRate = 14.0, harmonic2 = 0.24),
                    ToneSpec(1318.51 * p, 0.13, 0.10, 0.80, decayRate = 14.0, harmonic2 = 0.24),
                    ToneSpec(987.77 * p, 0.26, 0.18, 0.84, decayRate = 11.0, harmonic2 = 0.26)
                )
            )
        }
    }

    private data class ToneSpec(
        val freqHz: Double,
        val startSec: Double,
        val lengthSec: Double,
        val amplitude: Double,
        val decayRate: Double,
        val harmonic2: Double = 0.0,
        val harmonic3: Double = 0.0
    )

    private fun renderTones(durationSec: Double, notes: List<ToneSpec>): ShortArray {
        val totalSamples = (durationSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)
        for (note in notes) {
            val startIdx = (note.startSec * SAMPLE_RATE).roundToInt().coerceIn(0, totalSamples - 1)
            val lenSamples = (note.lengthSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
            val endIdx = (startIdx + lenSamples).coerceAtMost(totalSamples)
            val attackSamples = (0.003 * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
            for (i in startIdx until endIdx) {
                val localIdx = i - startIdx
                val t = localIdx.toDouble() / SAMPLE_RATE
                val attack = (localIdx.toDouble() / attackSamples).coerceAtMost(1.0)
                val release = if (i > endIdx - attackSamples) {
                    ((endIdx - i).toDouble() / attackSamples).coerceIn(0.0, 1.0)
                } else 1.0
                val env = attack * release * exp(-note.decayRate * t)
                val base = sin(2.0 * PI * note.freqHz * t)
                val h2 = if (note.harmonic2 > 0.0) note.harmonic2 * sin(4.0 * PI * note.freqHz * t) else 0.0
                val h3 = if (note.harmonic3 > 0.0) note.harmonic3 * sin(6.0 * PI * note.freqHz * t) else 0.0
                mix[i] += (base + h2 + h3) * env * note.amplitude
            }
        }
        return normalizeToPcm16(mix)
    }

    private fun renderSweep(
        durationSec: Double,
        startFreq: Double,
        endFreq: Double,
        gain: Double,
        decayRate: Double
    ): ShortArray {
        val totalSamples = (durationSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)
        var phase = 0.0
        val attackSamples = (0.004 * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        for (i in 0 until totalSamples) {
            val frac = i.toDouble() / totalSamples
            val freq = startFreq + (endFreq - startFreq) * frac
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (i.toDouble() / attackSamples).coerceAtMost(1.0)
            val release = ((totalSamples - i).toDouble() / (attackSamples * 2)).coerceIn(0.0, 1.0)
            val env = attack * release * exp(-decayRate * t)
            mix[i] = (sin(phase) + 0.22 * sin(phase * 2.0)) * env * gain
        }
        return normalizeToPcm16(mix)
    }

    private fun renderExpSweep(
        durationSec: Double,
        startFreq: Double,
        endFreq: Double,
        decayRate: Double
    ): ShortArray {
        val totalSamples = (durationSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)
        var phase = 0.0
        val attackSamples = (0.004 * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val ratio = (endFreq / startFreq.coerceAtLeast(20.0)).coerceAtLeast(0.1)
        for (i in 0 until totalSamples) {
            val frac = i.toDouble() / totalSamples
            val freq = startFreq * ratio.pow(frac)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (i.toDouble() / attackSamples).coerceAtMost(1.0)
            val release = ((totalSamples - i).toDouble() / (attackSamples * 2)).coerceIn(0.0, 1.0)
            val env = attack * release * exp(-decayRate * t)
            mix[i] = (sin(phase) + 0.16 * sin(phase * 3.0)) * env
        }
        return normalizeToPcm16(mix)
    }

    private fun renderFmTone(
        durationSec: Double,
        carrierHz: Double,
        modulatorHz: Double,
        modIndex: Double,
        decayRate: Double
    ): ShortArray {
        val totalSamples = (durationSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)
        val attackSamples = (0.003 * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (i.toDouble() / attackSamples).coerceAtMost(1.0)
            val release = ((totalSamples - i).toDouble() / (attackSamples * 3)).coerceIn(0.0, 1.0)
            val env = attack * release * exp(-decayRate * t)
            val modEnv = exp(-(decayRate * 1.45) * t)
            val mod = modIndex * modEnv * sin(2.0 * PI * modulatorHz * t)
            mix[i] = sin(2.0 * PI * carrierHz * t + mod) * env
        }
        return normalizeToPcm16(mix)
    }

    private fun renderVibratoTone(
        durationSec: Double,
        baseFreqHz: Double,
        vibratoRateHz: Double,
        vibratoDepthHz: Double,
        decayRate: Double
    ): ShortArray {
        val totalSamples = (durationSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)
        var phase = 0.0
        val attackSamples = (0.025 * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = baseFreqHz + vibratoDepthHz * sin(2.0 * PI * vibratoRateHz * t)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (i.toDouble() / attackSamples).coerceAtMost(1.0)
            val release = ((totalSamples - i).toDouble() / (attackSamples * 1.5)).coerceIn(0.0, 1.0)
            val env = attack * release * exp(-decayRate * t)
            mix[i] = (sin(phase) + 0.14 * sin(phase * 2.0)) * env
        }
        return normalizeToPcm16(mix)
    }

    private fun renderTremoloChord(
        durationSec: Double,
        freqs: DoubleArray,
        tremoloHz: Double,
        decayRate: Double
    ): ShortArray {
        val totalSamples = (durationSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val mix = DoubleArray(totalSamples)
        val attackSamples = (0.008 * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (i.toDouble() / attackSamples).coerceAtMost(1.0)
            val release = ((totalSamples - i).toDouble() / (attackSamples * 3)).coerceIn(0.0, 1.0)
            val trem = 0.72 + 0.28 * sin(2.0 * PI * tremoloHz * t)
            val env = attack * release * exp(-decayRate * t) * trem
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t) + 0.12 * sin(4.0 * PI * f * t)
            }
            mix[i] = (sum / freqs.size.coerceAtLeast(1)) * env
        }
        return normalizeToPcm16(mix)
    }

    private fun normalizeToPcm16(mix: DoubleArray): ShortArray {
        var peak = 0.0
        for (v in mix) {
            val a = abs(v)
            if (a > peak) peak = a
        }
        val scale = if (peak > 0.0001) 0.90 / peak else 1.0
        val out = ShortArray(mix.size)
        for (i in mix.indices) {
            val clamped = (mix[i] * scale).coerceIn(-1.0, 1.0)
            out[i] = (clamped * Short.MAX_VALUE).roundToInt().toShort()
        }
        return out
    }
}
