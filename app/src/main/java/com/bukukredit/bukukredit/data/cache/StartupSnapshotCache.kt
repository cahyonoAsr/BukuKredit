package com.bukukredit.bukukredit.data.cache

import android.content.Context
import android.content.SharedPreferences
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight cold-start snapshot cache (persistent SharedPreferences + in-memory session cache)
 * so repeat app launches render real cached summary metrics immediately while live Firestore
 * streams synchronize asynchronously in the background.
 */
data class CachedDashboardSnapshot(
    val userId: String,
    val storeName: String,
    val appModeName: String,
    val totalOutstandingReceivables: Long,
    val activeCreditsCount: Int,
    val paidOffCreditsCount: Int,
    val todayInflow: Long,
    val todayOutflow: Long,
    val monthInflow: Long,
    val monthOutflow: Long,
    val overdueCount: Int,
    val dueTodayCount: Int,
    val customersCount: Int,
    val productsCount: Int,
    val savedAtMillis: Long
) {
    val isHutangMode: Boolean
        get() = appModeName == AppOperatingMode.HUTANG_PIUTANG.name
}

data class CachedAiStreamReply(
    val cacheKey: String,
    val text: String,
    val modelUsed: String,
    val savedAtMillis: Long
)

object StartupSnapshotCache {
    private const val PREFS_NAME = "bukukredit_startup_snapshot_cache_v1"
    private const val AI_SESSION_TTL_MS = 5L * 60L * 1000L // 5 minutes session cache
    private const val SNAPSHOT_MAX_AGE_MS = 14L * 24L * 60L * 60L * 1000L // 14 days

    private val memorySnapshots = ConcurrentHashMap<String, CachedDashboardSnapshot>()
    private val aiSessionCache = ConcurrentHashMap<String, CachedAiStreamReply>()

    @Volatile
    private var lastSavedSignatureByUser = ConcurrentHashMap<String, Long>()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readDashboardSnapshot(context: Context, userId: String): CachedDashboardSnapshot? {
        if (userId.isBlank()) return null
        memorySnapshots[userId]?.let { cached ->
            if (System.currentTimeMillis() - cached.savedAtMillis <= SNAPSHOT_MAX_AGE_MS) {
                return cached
            }
        }
        return runCatching {
            val p = prefs(context)
            val prefix = "u_${userId.hashCode()}_"
            val savedAt = p.getLong("${prefix}saved_at", 0L)
            if (savedAt <= 0L || System.currentTimeMillis() - savedAt > SNAPSHOT_MAX_AGE_MS) {
                return@runCatching null
            }
            val storedUid = p.getString("${prefix}uid", "").orEmpty()
            if (storedUid != userId) return@runCatching null

            val snapshot = CachedDashboardSnapshot(
                userId = userId,
                storeName = p.getString("${prefix}store", "BukuKredit").orEmpty().ifBlank { "BukuKredit" },
                appModeName = p.getString("${prefix}mode", AppOperatingMode.KREDIT.name).orEmpty(),
                totalOutstandingReceivables = p.getLong("${prefix}outstanding", 0L),
                activeCreditsCount = p.getInt("${prefix}active_cnt", 0),
                paidOffCreditsCount = p.getInt("${prefix}paid_cnt", 0),
                todayInflow = p.getLong("${prefix}today_in", 0L),
                todayOutflow = p.getLong("${prefix}today_out", 0L),
                monthInflow = p.getLong("${prefix}month_in", 0L),
                monthOutflow = p.getLong("${prefix}month_out", 0L),
                overdueCount = p.getInt("${prefix}overdue", 0),
                dueTodayCount = p.getInt("${prefix}due_today", 0),
                customersCount = p.getInt("${prefix}cust_cnt", 0),
                productsCount = p.getInt("${prefix}prod_cnt", 0),
                savedAtMillis = savedAt
            )
            memorySnapshots[userId] = snapshot
            snapshot
        }.getOrNull()
    }

    fun saveDashboardSnapshot(context: Context, userId: String, data: LedgerWorkspaceData) {
        if (userId.isBlank()) return
        val signature = buildSignature(data)
        if (lastSavedSignatureByUser[userId] == signature && memorySnapshots.containsKey(userId)) {
            return
        }
        val now = System.currentTimeMillis()
        val snapshot = CachedDashboardSnapshot(
            userId = userId,
            storeName = data.profile?.storeName?.ifBlank { "BukuKredit" } ?: "BukuKredit",
            appModeName = data.appMode.name,
            totalOutstandingReceivables = data.totalOutstandingReceivables,
            activeCreditsCount = data.activeCreditsCount,
            paidOffCreditsCount = data.paidOffCreditsCount,
            todayInflow = data.todayInflow,
            todayOutflow = data.todayOutflow,
            monthInflow = data.monthInflow,
            monthOutflow = data.monthOutflow,
            overdueCount = data.overdueCount,
            dueTodayCount = data.dueTodayCount,
            customersCount = data.customers.size,
            productsCount = data.products.size,
            savedAtMillis = now
        )
        memorySnapshots[userId] = snapshot
        lastSavedSignatureByUser[userId] = signature

        runCatching {
            val prefix = "u_${userId.hashCode()}_"
            prefs(context).edit()
                .putString("${prefix}uid", userId)
                .putString("${prefix}store", snapshot.storeName)
                .putString("${prefix}mode", snapshot.appModeName)
                .putLong("${prefix}outstanding", snapshot.totalOutstandingReceivables)
                .putInt("${prefix}active_cnt", snapshot.activeCreditsCount)
                .putInt("${prefix}paid_cnt", snapshot.paidOffCreditsCount)
                .putLong("${prefix}today_in", snapshot.todayInflow)
                .putLong("${prefix}today_out", snapshot.todayOutflow)
                .putLong("${prefix}month_in", snapshot.monthInflow)
                .putLong("${prefix}month_out", snapshot.monthOutflow)
                .putInt("${prefix}overdue", snapshot.overdueCount)
                .putInt("${prefix}due_today", snapshot.dueTodayCount)
                .putInt("${prefix}cust_cnt", snapshot.customersCount)
                .putInt("${prefix}prod_cnt", snapshot.productsCount)
                .putLong("${prefix}saved_at", now)
                .apply()
        }
    }

    fun getCachedAiReply(cacheKey: String): CachedAiStreamReply? {
        val entry = aiSessionCache[cacheKey] ?: return null
        if (System.currentTimeMillis() - entry.savedAtMillis > AI_SESSION_TTL_MS) {
            aiSessionCache.remove(cacheKey)
            return null
        }
        return entry
    }

    fun putCachedAiReply(cacheKey: String, text: String, modelUsed: String) {
        if (cacheKey.isBlank() || text.isBlank()) return
        if (aiSessionCache.size > 24) {
            aiSessionCache.clear()
        }
        aiSessionCache[cacheKey] = CachedAiStreamReply(
            cacheKey = cacheKey,
            text = text,
            modelUsed = modelUsed,
            savedAtMillis = System.currentTimeMillis()
        )
    }

    fun clearAll(context: Context) {
        memorySnapshots.clear()
        aiSessionCache.clear()
        lastSavedSignatureByUser.clear()
        runCatching { prefs(context).edit().clear().apply() }
    }

    private fun buildSignature(data: LedgerWorkspaceData): Long {
        var h = 17L
        h = 31L * h + (data.profile?.storeName?.hashCode() ?: 0)
        h = 31L * h + data.appMode.ordinal
        h = 31L * h + data.totalOutstandingReceivables
        h = 31L * h + data.activeCreditsCount
        h = 31L * h + data.paidOffCreditsCount
        h = 31L * h + data.todayInflow
        h = 31L * h + data.todayOutflow
        h = 31L * h + data.monthInflow
        h = 31L * h + data.overdueCount
        h = 31L * h + data.dueTodayCount
        h = 31L * h + data.customers.size
        h = 31L * h + data.products.size
        return h
    }
}
