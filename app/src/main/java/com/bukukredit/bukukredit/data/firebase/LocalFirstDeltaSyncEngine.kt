package com.bukukredit.bukukredit.data.firebase

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.DailyRemittance
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.StaffAccount
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.preferences.MmkvEngine
import com.bukukredit.bukukredit.data.preferences.MmkvKvBucket
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

@Immutable
data class LocalFirstDeltaStats(
    val activeWorkspaceId: String = "",
    val hydratedFromLocalCache: Boolean = false,
    val localBootLatencyMs: Long = 0L,
    val totalDeltaEventsApplied: Long = 0L,
    val totalDeltaDocsProcessed: Long = 0L,
    val skippedRedundantSnapshots: Long = 0L,
    val documentsSavedFromReparse: Long = 0L,
    val duplicateListenersEliminated: Int = 6,
    val optimisticWritesCount: Long = 0L,
    val lastDeltaSyncedAtMillis: Long = 0L
)

/**
 * Local-First + Delta Sync Coordinator for BukuKredit (2-database architecture: Cloud Firestore + MMKV).
 */
object LocalFirstDeltaSyncEngine {

    private const val MMKV_DELTA_SYNC_ID = "bukukredit_local_first_delta_mmkv"
    private const val KEY_LAST_WORKSPACE_PREFIX = "last_ws_"
    private const val KEY_WORKSPACE_SYNCED_PREFIX = "ws_synced_"
    private const val KEY_LAST_DELTA_AT_PREFIX = "last_delta_at_"

    const val COLLECTION_PROFILE = "profile"
    const val COLLECTION_CUSTOMERS = "customers"
    const val COLLECTION_PRODUCTS = "products"
    const val COLLECTION_CREDITS = "credits"
    const val COLLECTION_PAYMENTS = "payments"
    const val COLLECTION_STAFF = "staffAccounts"
    const val COLLECTION_REMITTANCES = "dailyRemittances"
    const val COLLECTION_REGIONS = "regions"

    @Volatile
    private var kvBucket: MmkvKvBucket? = null

    private val _stats = MutableStateFlow(LocalFirstDeltaStats())
    val stats: StateFlow<LocalFirstDeltaStats> = _stats.asStateFlow()

    // Per-workspace piggy-backed pending writes tracker (replaces 6 duplicate Firestore listeners!)
    private val pendingByWorkspace = ConcurrentHashMap<String, ConcurrentHashMap<String, Int>>()
    private val pendingFlowByWorkspace = ConcurrentHashMap<String, MutableStateFlow<PendingSyncDetails>>()

    // Warm in-memory Local-First mirrors keyed by workspaceId
    private val profileMirror = ConcurrentHashMap<String, UserProfile?>()
    private val customersMirror = ConcurrentHashMap<String, List<Customer>>()
    private val productsMirror = ConcurrentHashMap<String, List<ProductItem>>()
    private val creditsMirror = ConcurrentHashMap<String, List<CreditContract>>()
    private val paymentsMirror = ConcurrentHashMap<String, List<CashflowEntry>>()
    private val staffMirror = ConcurrentHashMap<String, List<StaffAccount>>()
    private val remittancesMirror = ConcurrentHashMap<String, List<DailyRemittance>>()
    private val regionsMirror = ConcurrentHashMap<String, List<RegionItem>>()

    private val bootStartedElapsedMs = AtomicLong(SystemClock.elapsedRealtime())

    fun initialize(context: Context) {
        if (kvBucket != null) return
        synchronized(this) {
            if (kvBucket != null) return
            kvBucket = MmkvEngine.bucket(context.applicationContext, MMKV_DELTA_SYNC_ID)
            bootStartedElapsedMs.set(SystemClock.elapsedRealtime())
        }
    }

    fun getLastResolvedWorkspaceId(userId: String): String {
        if (userId.isBlank()) return ""
        return kvBucket?.getString("$KEY_LAST_WORKSPACE_PREFIX$userId", "").orEmpty()
    }

    fun saveLastResolvedWorkspaceId(userId: String, workspaceId: String) {
        if (userId.isBlank() || workspaceId.isBlank()) return
        kvBucket?.write {
            putString("$KEY_LAST_WORKSPACE_PREFIX$userId", workspaceId)
        }
        _stats.update { it.copy(activeWorkspaceId = workspaceId) }
    }

    fun hasWorkspaceSyncedLocallyBefore(workspaceId: String): Boolean {
        if (workspaceId.isBlank()) return false
        return kvBucket?.getBoolean("$KEY_WORKSPACE_SYNCED_PREFIX$workspaceId", false) ?: false
    }

    fun markWorkspaceSyncedLocally(workspaceId: String) {
        if (workspaceId.isBlank()) return
        val now = System.currentTimeMillis()
        kvBucket?.write {
            putBoolean("$KEY_WORKSPACE_SYNCED_PREFIX$workspaceId", true)
            putLong("$KEY_LAST_DELTA_AT_PREFIX$workspaceId", now)
        }
        _stats.update {
            it.copy(
                activeWorkspaceId = workspaceId,
                lastDeltaSyncedAtMillis = now
            )
        }
    }

    fun recordLocalFirstHydration(workspaceId: String, elapsedMs: Long) {
        val clamped = elapsedMs.coerceAtLeast(1L)
        _stats.update { current ->
            current.copy(
                activeWorkspaceId = workspaceId,
                hydratedFromLocalCache = true,
                localBootLatencyMs = if (current.localBootLatencyMs == 0L) clamped else minOf(current.localBootLatencyMs, clamped)
            )
        }
    }

    fun recordDeltaPatch(
        workspaceId: String,
        changedDocs: Int,
        totalDocsInCollection: Int
    ) {
        val saved = (totalDocsInCollection - changedDocs).coerceAtLeast(0).toLong()
        val now = System.currentTimeMillis()
        kvBucket?.write {
            putBoolean("$KEY_WORKSPACE_SYNCED_PREFIX$workspaceId", true)
            putLong("$KEY_LAST_DELTA_AT_PREFIX$workspaceId", now)
        }
        _stats.update { current ->
            current.copy(
                activeWorkspaceId = workspaceId,
                totalDeltaEventsApplied = current.totalDeltaEventsApplied + 1L,
                totalDeltaDocsProcessed = current.totalDeltaDocsProcessed + changedDocs.coerceAtLeast(0).toLong(),
                documentsSavedFromReparse = current.documentsSavedFromReparse + saved,
                lastDeltaSyncedAtMillis = now
            )
        }
    }

    fun recordSkippedRedundantSnapshot(savedDocsCount: Int) {
        _stats.update { current ->
            current.copy(
                skippedRedundantSnapshots = current.skippedRedundantSnapshots + 1L,
                documentsSavedFromReparse = current.documentsSavedFromReparse + savedDocsCount.coerceAtLeast(0).toLong()
            )
        }
    }

    fun recordOptimisticWrite() {
        _stats.update { current ->
            current.copy(
                optimisticWritesCount = current.optimisticWritesCount + 1L,
                lastDeltaSyncedAtMillis = System.currentTimeMillis()
            )
        }
    }

    fun observePendingSyncDetails(workspaceId: String): StateFlow<PendingSyncDetails> {
        return pendingFlowByWorkspace.getOrPut(workspaceId) {
            MutableStateFlow(PendingSyncDetails())
        }.asStateFlow()
    }

    fun updatePendingCount(workspaceId: String, collection: String, pendingCount: Int) {
        if (workspaceId.isBlank()) return
        val safeCount = pendingCount.coerceAtLeast(0)
        val countsMap = pendingByWorkspace.getOrPut(workspaceId) { ConcurrentHashMap() }
        val prev = countsMap.put(collection, safeCount)
        if (prev == safeCount && pendingFlowByWorkspace.containsKey(workspaceId)) return

        val prof = countsMap[COLLECTION_PROFILE] ?: 0
        val cust = countsMap[COLLECTION_CUSTOMERS] ?: 0
        val prod = countsMap[COLLECTION_PRODUCTS] ?: 0
        val cred = countsMap[COLLECTION_CREDITS] ?: 0
        val pay = countsMap[COLLECTION_PAYMENTS] ?: 0
        val staff = countsMap[COLLECTION_STAFF] ?: 0

        val total = prof + cust + prod + cred + pay + staff
        val parts = buildList {
            if (pay > 0) add("$pay pembayaran")
            if (cred > 0) add("$cred kredit")
            if (cust > 0) add("$cust pelanggan")
            if (prod > 0) add("$prod barang")
            if (staff > 0) add("$staff akun")
            if (prof > 0) add("profil")
        }
        val details = PendingSyncDetails(
            totalPending = total,
            summary = parts.joinToString(", ")
        )
        pendingFlowByWorkspace.getOrPut(workspaceId) {
            MutableStateFlow(details)
        }.value = details
    }

    // --- Fast in-memory Local-First mirror getters/setters ---
    fun getCachedProfile(workspaceId: String): UserProfile? = profileMirror[workspaceId]
    fun putCachedProfile(workspaceId: String, profile: UserProfile?) {
        if (profile == null) profileMirror.remove(workspaceId) else profileMirror[workspaceId] = profile
    }

    fun getCachedCustomers(workspaceId: String): List<Customer>? = customersMirror[workspaceId]
    fun putCachedCustomers(workspaceId: String, list: List<Customer>) {
        customersMirror[workspaceId] = list
    }

    fun getCachedProducts(workspaceId: String): List<ProductItem>? = productsMirror[workspaceId]
    fun putCachedProducts(workspaceId: String, list: List<ProductItem>) {
        productsMirror[workspaceId] = list
    }

    fun getCachedCredits(workspaceId: String): List<CreditContract>? = creditsMirror[workspaceId]
    fun putCachedCredits(workspaceId: String, list: List<CreditContract>) {
        creditsMirror[workspaceId] = list
    }

    fun getCachedPayments(workspaceId: String): List<CashflowEntry>? = paymentsMirror[workspaceId]
    fun putCachedPayments(workspaceId: String, list: List<CashflowEntry>) {
        paymentsMirror[workspaceId] = list
    }

    fun getCachedStaffAccounts(workspaceId: String): List<StaffAccount>? = staffMirror[workspaceId]
    fun putCachedStaffAccounts(workspaceId: String, list: List<StaffAccount>) {
        staffMirror[workspaceId] = list
    }

    fun getCachedRemittances(workspaceId: String): List<DailyRemittance>? = remittancesMirror[workspaceId]
    fun putCachedRemittances(workspaceId: String, list: List<DailyRemittance>) {
        remittancesMirror[workspaceId] = list
    }

    fun getCachedRegions(workspaceId: String): List<RegionItem>? = regionsMirror[workspaceId]
    fun putCachedRegions(workspaceId: String, list: List<RegionItem>) {
        regionsMirror[workspaceId] = list
    }

    fun clearSessionCaches() {
        profileMirror.clear()
        customersMirror.clear()
        productsMirror.clear()
        creditsMirror.clear()
        paymentsMirror.clear()
        staffMirror.clear()
        remittancesMirror.clear()
        regionsMirror.clear()
        pendingByWorkspace.clear()
        pendingFlowByWorkspace.values.forEach { it.value = PendingSyncDetails() }
    }
}
