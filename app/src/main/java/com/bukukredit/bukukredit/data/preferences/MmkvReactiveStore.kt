package com.bukukredit.bukukredit.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.tencent.mmkv.MMKV
import com.tencent.mmkv.MMKVLogLevel
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * High-speed native memory-mapped (mmap) storage engine powered by Tencent MMKV.
 *
 * - Provides microsecond synchronous reads/writes with zero XML serialization overhead and
 *   zero cold-start UI flicker.
 * - Automatically falls back to SharedPreferences if native libmmkv.so is unavailable
 *   (e.g., local JVM/Robolectric unit tests or unsupported legacy ABIs) so the app never crashes.
 */
object MmkvEngine {
    private val initialized = AtomicBoolean(false)
    @Volatile
    var isNativeMmkvActive: Boolean = false
        private set

    private val buckets = ConcurrentHashMap<String, MmkvKvBucket>()

    fun initialize(context: Context) {
        if (initialized.get()) return
        synchronized(this) {
            if (initialized.get()) return
            val appCtx = context.applicationContext
            isNativeMmkvActive = runCatching {
                MMKV.initialize(appCtx, MMKVLogLevel.LevelWarning)
                true
            }.getOrDefault(false)
            initialized.set(true)
        }
    }

    fun bucket(context: Context, mmapId: String): MmkvKvBucket {
        initialize(context)
        return buckets.getOrPut(mmapId) {
            MmkvKvBucket(context.applicationContext, mmapId)
        }
    }
}

/**
 * Thread-safe, type-safe key-value bucket backed by native [MMKV] (mmap) with transparent
 * [SharedPreferences] fallback. Designed to pair with singleton [kotlinx.coroutines.flow.MutableStateFlow]
 * instances for instant reactive Jetpack Compose state.
 */
class MmkvKvBucket internal constructor(
    private val appContext: Context,
    val mmapId: String
) {
    private val writeLock = Any()

    private val nativeMmkv: MMKV? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        if (!MmkvEngine.isNativeMmkvActive) return@lazy null
        runCatching { MMKV.mmkvWithID(mmapId, MMKV.SINGLE_PROCESS_MODE) }.getOrNull()
    }

    private val fallbackPrefs: SharedPreferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences("mmkv_fallback_$mmapId", Context.MODE_PRIVATE)
    }

    fun containsKey(key: String): Boolean {
        val kv = nativeMmkv
        return kv?.containsKey(key) ?: fallbackPrefs.contains(key)
    }

    fun allKeysCount(): Int {
        val kv = nativeMmkv
        return kv?.count()?.toInt() ?: fallbackPrefs.all.size
    }

    fun getString(key: String, default: String = ""): String {
        val kv = nativeMmkv
        return if (kv != null) {
            kv.decodeString(key, default) ?: default
        } else {
            fallbackPrefs.getString(key, default) ?: default
        }
    }

    fun getStringOrNull(key: String): String? {
        val kv = nativeMmkv
        return if (kv != null) {
            if (kv.containsKey(key)) kv.decodeString(key) else null
        } else {
            fallbackPrefs.getString(key, null)
        }
    }

    fun getBoolean(key: String, default: Boolean = false): Boolean {
        val kv = nativeMmkv
        return kv?.decodeBool(key, default) ?: fallbackPrefs.getBoolean(key, default)
    }

    fun getInt(key: String, default: Int = 0): Int {
        val kv = nativeMmkv
        return kv?.decodeInt(key, default) ?: fallbackPrefs.getInt(key, default)
    }

    fun getLong(key: String, default: Long = 0L): Long {
        val kv = nativeMmkv
        return kv?.decodeLong(key, default) ?: fallbackPrefs.getLong(key, default)
    }

    fun getFloat(key: String, default: Float = 0f): Float {
        val kv = nativeMmkv
        return kv?.decodeFloat(key, default) ?: fallbackPrefs.getFloat(key, default)
    }

    fun getDouble(key: String, default: Double = 0.0): Double {
        val kv = nativeMmkv
        return if (kv != null) {
            kv.decodeDouble(key, default)
        } else {
            if (!fallbackPrefs.contains(key)) {
                default
            } else {
                java.lang.Double.longBitsToDouble(
                    fallbackPrefs.getLong(key, java.lang.Double.doubleToRawLongBits(default))
                )
            }
        }
    }

    /**
     * Executes an atomic synchronized write batch directly into memory-mapped storage.
     */
    fun <T> write(block: MmkvEditor.() -> T): T = synchronized(writeLock) {
        val kv = nativeMmkv
        val spEditor = if (kv == null) fallbackPrefs.edit() else null
        val editor = MmkvEditor(kv, spEditor)
        val result = editor.block()
        spEditor?.apply()
        result
    }

    /**
     * Runs a read/write block under this bucket's exclusive lock so read-modify-write
     * transitions (such as security counters, audit logs, and theme library mutations) are atomic.
     */
    fun <T> withLock(block: () -> T): T = synchronized(writeLock) {
        block()
    }

    class MmkvEditor(
        private val kv: MMKV?,
        private val spEditor: SharedPreferences.Editor?
    ) {
        fun putString(key: String, value: String) {
            if (kv != null) kv.encode(key, value) else spEditor?.putString(key, value)
        }

        fun putBoolean(key: String, value: Boolean) {
            if (kv != null) kv.encode(key, value) else spEditor?.putBoolean(key, value)
        }

        fun putInt(key: String, value: Int) {
            if (kv != null) kv.encode(key, value) else spEditor?.putInt(key, value)
        }

        fun putLong(key: String, value: Long) {
            if (kv != null) kv.encode(key, value) else spEditor?.putLong(key, value)
        }

        fun putFloat(key: String, value: Float) {
            if (kv != null) kv.encode(key, value) else spEditor?.putFloat(key, value)
        }

        fun putDouble(key: String, value: Double) {
            if (kv != null) {
                kv.encode(key, value)
            } else {
                spEditor?.putLong(key, java.lang.Double.doubleToRawLongBits(value))
            }
        }

        fun remove(key: String) {
            if (kv != null) kv.removeValueForKey(key) else spEditor?.remove(key)
        }
    }
}
