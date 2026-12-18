package com.bukukredit.bukukredit.service

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import com.bukukredit.bukukredit.MainActivity
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

data class CrashRecoveryStatus(
    val installed: Boolean = false,
    val totalRecoveredCrashes: Int = 0,
    val lastCrashSummary: String? = null,
    val lastCrashAtMillis: Long = 0L,
    val lastRecoveryClearedCache: Boolean = false
)

/**
 * Application-level Global Exception Handler & Crash-Loop Self-Healing engine.
 * - Captures fatal uncaught exceptions right from Application.onCreate().
 * - Automatically purges corrupted local temp caches if rapid consecutive crashes (crash loop) occur.
 * - Safely performs a rate-limited one-shot restart to MainActivity so users are never stuck on a blank screen.
 * - Strictly Google Play compliant (zero dynamic code loading / DEX execution).
 */
object GlobalCrashRecoveryManager {
    private const val TAG = "GlobalCrashRecovery"
    private const val PREFS_NAME = "buku_kredit_crash_recovery"
    private const val KEY_LAST_CRASH_AT = "last_crash_at"
    private const val KEY_LAST_CRASH_SUMMARY = "last_crash_summary"
    private const val KEY_TOTAL_RECOVERED = "total_recovered_crashes"
    private const val KEY_LAST_RESTART_AT = "last_auto_restart_at"
    private const val KEY_LAST_CLEARED_CACHE = "last_cleared_cache"
    private const val KEY_ENABLED = "auto_recovery_enabled"

    private const val CRASH_LOOP_WINDOW_MS = 18_000L
    private const val AUTO_RESTART_COOLDOWN_MS = 35_000L

    private val installedFlag = AtomicBoolean(false)
    private val startedActivitiesCount = AtomicInteger(0)
    @Volatile
    private var installed = false

    fun isEnabled(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun getStatus(context: Context): CrashRecoveryStatus {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return CrashRecoveryStatus(
            installed = installed,
            totalRecoveredCrashes = prefs.getInt(KEY_TOTAL_RECOVERED, 0),
            lastCrashSummary = prefs.getString(KEY_LAST_CRASH_SUMMARY, null),
            lastCrashAtMillis = prefs.getLong(KEY_LAST_CRASH_AT, 0L),
            lastRecoveryClearedCache = prefs.getBoolean(KEY_LAST_CLEARED_CACHE, false)
        )
    }

    fun install(application: Application) {
        if (!installedFlag.compareAndSet(false, true)) return
        installed = true
        val appCtx = application.applicationContext
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) {
                startedActivitiesCount.incrementAndGet()
            }
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) {
                startedActivitiesCount.updateAndGet { current -> (current - 1).coerceAtLeast(0) }
            }
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            var didSelfRestart = false
            try {
                val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                val prevCrashAt = prefs.getLong(KEY_LAST_CRASH_AT, 0L)
                val lastRestartAt = prefs.getLong(KEY_LAST_RESTART_AT, 0L)
                val isCrashLoop = prevCrashAt > 0L && (now - prevCrashAt) <= CRASH_LOOP_WINDOW_MS
                val rawSummary = "${throwable.javaClass.simpleName}: ${throwable.message?.take(140) ?: "unknown"}"
                val summary = sanitizeCrashSummary(rawSummary)
                val recoveryEnabled = prefs.getBoolean(KEY_ENABLED, true)

                var clearedCache = false
                if (recoveryEnabled && (isCrashLoop || isLikelyCacheOrPrefsCorruption(throwable))) {
                    clearedCache = purgeVolatileCachesSafely(appCtx)
                }

                val editor = prefs.edit()
                    .putLong(KEY_LAST_CRASH_AT, now)
                    .putString(KEY_LAST_CRASH_SUMMARY, summary)
                    .putInt(KEY_TOTAL_RECOVERED, prefs.getInt(KEY_TOTAL_RECOVERED, 0) + 1)
                    .putBoolean(KEY_LAST_CLEARED_CACHE, clearedCache)

                // Mirror crash breadcrumb to AppIntelligenceGuardian prefs for next-boot self-heal log
                appCtx.getSharedPreferences("bukukredit_ai_guardian_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putString("pending_crash_recovery_note", summary)
                    .commit()

                Log.e(TAG, "Uncaught exception on ${thread.name} (loop=$isCrashLoop, clearedCache=$clearedCache): $summary", throwable)

                // Rate-limited safe recovery restart (only when app was visible in foreground, max once per 35 seconds)
                val isForeground = startedActivitiesCount.get() > 0
                if (recoveryEnabled && isForeground && !isCrashLoop && (now - lastRestartAt) > AUTO_RESTART_COOLDOWN_MS) {
                    editor.putLong(KEY_LAST_RESTART_AT, now)
                    editor.commit()
                    val restartIntent = Intent(appCtx, MainActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP
                        )
                    }
                    didSelfRestart = runCatching {
                        appCtx.startActivity(restartIntent)
                        true
                    }.getOrDefault(false)
                } else {
                    editor.commit()
                }
            } catch (err: Throwable) {
                Log.e(TAG, "Crash recovery handler internal error", err)
            } finally {
                if (didSelfRestart) {
                    android.os.Process.killProcess(android.os.Process.myPid())
                    kotlin.system.exitProcess(10)
                } else {
                    previousHandler?.uncaughtException(thread, throwable)
                }
            }
        }
    }

    fun manualClearVolatileCaches(context: Context): Int {
        val cacheDir = context.applicationContext.cacheDir ?: return 0
        var removed = 0
        runCatching {
            cacheDir.listFiles()?.forEach { child ->
                if (deleteRecursivelySafe(child)) removed++
            }
        }
        return removed
    }

    /**
     * Computes real disk footprint (in bytes) of the app's volatile temporary cache directory.
     */
    fun measureVolatileCacheBytes(context: Context): Long {
        val cacheDir = context.applicationContext.cacheDir ?: return 0L
        return runCatching { computeDirSizeBytes(cacheDir) }.getOrDefault(0L)
    }

    /**
     * Automatically removes stale temporary files older than [maxAgeHours] from cacheDir
     * without touching Firestore offline data or user preferences.
     */
    fun autoSweepStaleCaches(context: Context, maxAgeHours: Int = 24, maxBudgetBytes: Long = 24L * 1024L * 1024L): Int {
        val cacheDir = context.applicationContext.cacheDir ?: return 0
        val cutoffMillis = System.currentTimeMillis() - maxAgeHours.coerceAtLeast(1) * 3_600_000L
        val turboCutoffMillis = System.currentTimeMillis() - 14L * 24L * 3_600_000L
        var removed = 0
        runCatching {
            cacheDir.listFiles()?.forEach { child ->
                val isTurboDir = child.name == "turbo_image_cache" || child.name == "turbo_fast_cache"
                val effectiveCutoff = if (isTurboDir) turboCutoffMillis else cutoffMillis
                if (child.lastModified() in 1L..effectiveCutoff) {
                    if (deleteRecursivelySafe(child)) removed++
                }
            }
            // Enforce total volatile cache budget by evicting oldest temporary entries first
            val currentSize = computeDirSizeBytes(cacheDir)
            if (currentSize > maxBudgetBytes) {
                var remainingBytes = currentSize
                val candidates = cacheDir.listFiles()
                    .orEmpty()
                    .sortedBy { it.lastModified() }
                for (entry in candidates) {
                    if (remainingBytes <= maxBudgetBytes) break
                    val entryBytes = computeDirSizeBytes(entry)
                    if (deleteRecursivelySafe(entry)) {
                        removed++
                        remainingBytes = (remainingBytes - entryBytes).coerceAtLeast(0L)
                    }
                }
            }
        }
        return removed
    }

    private fun sanitizeCrashSummary(raw: String): String {
        return raw
            .replace(Regex("(?i)(basic|bearer)\\s+[A-Za-z0-9._~+/=-]+"), "$1 [REDACTED]")
            .replace(Regex("(SB-)?Mid-(server|client)-[A-Za-z0-9_-]+"), "[MIDTRANS_KEY_REDACTED]")
            .replace(Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}"), "[EMAIL_REDACTED]")
            .replace(Regex("\\b\\d{12,20}\\b"), "[NUM_REDACTED]")
            .take(160)
    }

    private fun computeDirSizeBytes(file: File, depth: Int = 0): Long {
        if (depth > 16 || !file.exists()) return 0L
        if (file.isFile) return file.length().coerceAtLeast(0L)
        var total = 0L
        file.listFiles()?.forEach { child ->
            total += computeDirSizeBytes(child, depth + 1)
        }
        return total
    }

    private fun isLikelyCacheOrPrefsCorruption(t: Throwable): Boolean {
        val name = t.javaClass.simpleName
        val msg = t.message.orEmpty()
        return name.contains("Corruption", ignoreCase = true) ||
            name.contains("SQLite", ignoreCase = true) ||
            name.contains("Json", ignoreCase = true) ||
            name.contains("OutOfMemory", ignoreCase = true) ||
            msg.contains("corrupt", ignoreCase = true) ||
            msg.contains("Parcel", ignoreCase = true)
    }

    private fun purgeVolatileCachesSafely(context: Context): Boolean {
        return runCatching {
            // Only purge temp caches (image/video/webview/http caches) — NEVER delete Firestore user data or auth!
            context.cacheDir?.listFiles()?.forEach { child ->
                deleteRecursivelySafe(child)
            }
            true
        }.getOrDefault(false)
    }

    private fun deleteRecursivelySafe(file: File): Boolean {
        return runCatching {
            if (file.isDirectory) {
                file.listFiles()?.forEach { deleteRecursivelySafe(it) }
            }
            file.delete()
        }.getOrDefault(false)
    }
}
