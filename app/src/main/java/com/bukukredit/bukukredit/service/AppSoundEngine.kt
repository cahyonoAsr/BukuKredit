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
import kotlin.math.roundToInt
import kotlin.math.sin

enum class SoundPackPreset(val labelId: String, val description: String) {
    MODERN_CHIME("Modern Chime", "Nada lembut modern & profesional"),
    CASH_REGISTER("Kasir & Koin", "Efek mesin kasir, koin & lonceng"),
    SOFT_POP("Soft Pop Halus", "Ketukan pop ringan & nyaman"),
    BANK_BELL("Lonceng Bank", "Nada lonceng finansial elegan"),
    MINIMAL_CLICK("Minimalis Ringan", "Klik singkat cepat & hemat fokus"),
    CUSTOM("Kustom Per Fitur", "Atur suara tiap fitur secara bebas")
}

enum class SoundClip(val labelId: String, val shortHint: String) {
    NONE("Senyap (Mati)", "Tidak ada suara"),
    TAP_SOFT("Ketuk Halus", "Sentuhan lembut"),
    TAP_TICK("Klik Presisi", "Klik cepat responsif"),
    POP_BUBBLE("Pop Lembut", "Gelembung modern"),
    CASH_CHA_CHING("Kasir Cha-Ching", "Suara mesin kasir"),
    COIN_DROP("Koin Masuk", "Dentingan koin"),
    SUCCESS_CHIME("Chime Sukses", "Akord berhasil"),
    LUNAS_FANFARE("Fanfare Lunas", "Melodi pelunasan"),
    SWITCH_SWOOSH("Swoosh Mode", "Transisi beralih mode"),
    NOTIFICATION_DING("Lonceng Notif", "Dentang pemberitahuan"),
    WARNING_BEEP("Peringatan Halus", "Nada gagal / validasi"),
    CALCULATOR_KEY("Tombol Kalkulator", "Klik tombol angka")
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
            lunasClip = SoundClip.LUNAS_FANFARE,
            saveClip = SoundClip.COIN_DROP,
            calculatorClip = SoundClip.TAP_TICK,
            notificationClip = SoundClip.NOTIFICATION_DING,
            warningClip = SoundClip.WARNING_BEEP
        )
        SoundPackPreset.SOFT_POP -> copy(
            soundPack = pack,
            navClip = SoundClip.POP_BUBBLE,
            modeSwitchClip = SoundClip.SWITCH_SWOOSH,
            paymentClip = SoundClip.SUCCESS_CHIME,
            lunasClip = SoundClip.LUNAS_FANFARE,
            saveClip = SoundClip.POP_BUBBLE,
            calculatorClip = SoundClip.TAP_SOFT,
            notificationClip = SoundClip.NOTIFICATION_DING,
            warningClip = SoundClip.WARNING_BEEP
        )
        SoundPackPreset.BANK_BELL -> copy(
            soundPack = pack,
            navClip = SoundClip.TAP_SOFT,
            modeSwitchClip = SoundClip.NOTIFICATION_DING,
            paymentClip = SoundClip.COIN_DROP,
            lunasClip = SoundClip.LUNAS_FANFARE,
            saveClip = SoundClip.NOTIFICATION_DING,
            calculatorClip = SoundClip.CALCULATOR_KEY,
            notificationClip = SoundClip.NOTIFICATION_DING,
            warningClip = SoundClip.WARNING_BEEP
        )
        SoundPackPreset.MINIMAL_CLICK -> copy(
            soundPack = pack,
            navClip = SoundClip.TAP_TICK,
            modeSwitchClip = SoundClip.TAP_SOFT,
            paymentClip = SoundClip.SUCCESS_CHIME,
            lunasClip = SoundClip.SUCCESS_CHIME,
            saveClip = SoundClip.TAP_TICK,
            calculatorClip = SoundClip.TAP_TICK,
            notificationClip = SoundClip.TAP_SOFT,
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

/**
 * CompositionLocal callback so any Compose screen can emit app sound events cleanly.
 */
val LocalAppSoundPlayer = staticCompositionLocalOf<(SoundEvent) -> Unit> { {} }

/**
 * Dual-engine, low-latency, offline audio synthesizer & player for BukuKredit:
 * - Primary engine: Android [SoundPool] routed to [AudioAttributes.USAGE_MEDIA] (STREAM_MUSIC)
 *   preloaded from synthesized 16-bit PCM WAV files cached in app cacheDir for instant, polyphonic
 *   playback with native hardware pitch shifting (Mode Kredit vs Mode Hutang Piutang).
 * - Fallback engine: [AudioTrack] in [AudioTrack.MODE_STREAM] with [AudioTrack.WRITE_BLOCKING]
 *   and trailing silence padding so sounds still play cleanly if triggered before SoundPool preload finishes.
 */
object AppSoundEngine {
    private const val TAG = "AppSoundEngine"
    private const val SAMPLE_RATE = 44_100
    private const val CACHE_DIR_NAME = "bukukredit_sfx_v3"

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
    private var soundPool: SoundPool? = null
    private val soundPoolInitialized = AtomicBoolean(false)
    private val clipToSoundId = ConcurrentHashMap<SoundClip, Int>()
    private val loadedSoundIds: MutableSet<Int> = Collections.newSetFromMap(ConcurrentHashMap<Int, Boolean>())

    @Volatile
    private var lastPlayTimestamps = ConcurrentHashMap<SoundEvent, Long>()
    private val pendingFallbackTasks = AtomicInteger(0)
    private const val MAX_PENDING_FALLBACK_SOUNDS = 3

    /**
     * Initializes the low-latency SoundPool and preloads all synthesized WAV clips off the Main thread.
     * Safe to call multiple times (idempotent).
     */
    fun init(context: Context) {
        if (!soundPoolInitialized.compareAndSet(false, true)) return
        val appContext = context.applicationContext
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
                SoundClip.entries.forEach { clip ->
                    if (clip == SoundClip.NONE) return@forEach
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
            }.onFailure { err ->
                Log.w(TAG, "SoundPool init failed; will use AudioTrack fallback", err)
                soundPoolInitialized.set(false)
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

        // Primary path: Instant, zero-latency polyphonic SoundPool routed to USAGE_MEDIA
        val pool = soundPool
        val soundId = clipToSoundId[clip]
        if (pool != null && soundId != null && loadedSoundIds.contains(soundId)) {
            val streamId = runCatching {
                pool.play(soundId, safeVol, safeVol, 1, 0, safePitch)
            }.getOrDefault(0)
            if (streamId != 0) {
                return
            }
        }

        // Fallback path: Streaming AudioTrack (USAGE_MEDIA) with trailing silence padding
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

                    // Add 180ms silence tail so AudioFlinger flushes the entire clip cleanly before release
                    val tailSamples = (SAMPLE_RATE * 0.18).roundToInt()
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
                        Thread.sleep(90L)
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
        writeIntLE(16) // PCM chunk size
        writeShortLE(1) // AudioFormat = PCM
        writeShortLE(1) // NumChannels = Mono
        writeIntLE(sampleRate)
        writeIntLE(byteRate)
        writeShortLE(2) // BlockAlign = NumChannels * BitsPerSample/8
        writeShortLE(16) // BitsPerSample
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

            SoundClip.TAP_SOFT -> renderTones(
                durationSec = 0.080,
                notes = listOf(
                    ToneSpec(620.0 * p, 0.0, 0.072, 0.85, decayRate = 38.0, harmonic2 = 0.22)
                )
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
                notes = listOf(
                    ToneSpec(960.0 * p, 0.0, 0.055, 0.80, decayRate = 55.0, harmonic2 = 0.20)
                )
            )

            SoundClip.CASH_CHA_CHING -> renderTones(
                durationSec = 0.48,
                notes = listOf(
                    // Crisp mechanical click + bright bell double-ring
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

            SoundClip.SWITCH_SWOOSH -> renderSweep(
                durationSec = 0.18,
                startFreq = 320.0 * p,
                endFreq = 880.0 * p,
                gain = 0.85,
                decayRate = 12.0
            )

            SoundClip.NOTIFICATION_DING -> renderTones(
                durationSec = 0.40,
                notes = listOf(
                    ToneSpec(880.0 * p, 0.00, 0.22, 0.72, decayRate = 11.0, harmonic2 = 0.24),
                    ToneSpec(1174.66 * p, 0.10, 0.28, 0.80, decayRate = 9.5, harmonic2 = 0.20)
                )
            )

            SoundClip.WARNING_BEEP -> renderTones(
                durationSec = 0.30,
                notes = listOf(
                    ToneSpec(370.0 * p, 0.00, 0.12, 0.75, decayRate = 16.0, harmonic2 = 0.28),
                    ToneSpec(293.66 * p, 0.13, 0.15, 0.80, decayRate = 14.0, harmonic2 = 0.28)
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

    private fun normalizeToPcm16(mix: DoubleArray): ShortArray {
        var peak = 0.0
        for (v in mix) {
            val a = abs(v)
            if (a > peak) peak = a
        }
        // Normalize peak cleanly to 0.90 so every clip (including short taps) is clearly audible
        val scale = if (peak > 0.0001) 0.90 / peak else 1.0
        val out = ShortArray(mix.size)
        for (i in mix.indices) {
            val clamped = (mix[i] * scale).coerceIn(-1.0, 1.0)
            out[i] = (clamped * Short.MAX_VALUE).roundToInt().toShort()
        }
        return out
    }
}
