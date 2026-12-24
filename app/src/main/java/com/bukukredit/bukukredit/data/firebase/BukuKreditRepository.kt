package com.bukukredit.bukukredit.data.firebase

import android.content.Context
import android.os.SystemClock
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashDirection
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.CustomerIdentityValidator
import com.bukukredit.bukukredit.data.model.RegisteredIdentityEntry
import com.bukukredit.bukukredit.data.model.RegisteredIdentityRole
import com.bukukredit.bukukredit.data.model.DailyRemittance
import com.bukukredit.bukukredit.data.model.EntryType
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.RemittanceStatus
import com.bukukredit.bukukredit.data.model.StaffAccount
import com.bukukredit.bukukredit.data.model.StaffAllowedAppMode
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.bukukredit.bukukredit.data.model.computeDefaultFinalDueDateMillis
import com.bukukredit.bukukredit.data.model.computeNextDueDateMillis
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

data class CreatedCreditResult(
    val contract: CreditContract,
    val dpReceipt: CashflowEntry?
)

data class PendingSyncDetails(
    val totalPending: Int = 0,
    val summary: String = ""
)

class BukuKreditRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val isOnlineProvider: () -> Boolean = { true },
    private val fallbackLocalUid: String? = null,
    private val fallbackLocalEmail: String? = null
) {
    @Volatile
    private var manualOfflineEnabled: Boolean =
        com.bukukredit.bukukredit.service.OfflineAiConnectivity.isManualOffline()

    private fun isLocalOfflineOnlySession(): Boolean =
        auth.currentUser == null && !fallbackLocalUid.isNullOrBlank()

    init {
        if (manualOfflineEnabled || isLocalOfflineOnlySession()) {
            runCatching { db.disableNetwork() }
        } else if (!com.bukukredit.bukukredit.service.OfflineAiConnectivity.isManualOffline() &&
            !com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhausted()
        ) {
            runCatching { db.enableNetwork() }
        }
    }

    constructor(context: Context) : this(
        db = FirestoreProvider.getDatabase(context)
    )

    private fun isEffectivelyOnline(): Boolean =
        !isLocalOfflineOnlySession() &&
            !manualOfflineEnabled &&
            !com.bukukredit.bukukredit.service.OfflineAiConnectivity.isManualOffline() &&
            !com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhausted() &&
            isOnlineProvider()

    private suspend fun <T> Task<T>.awaitOfflineSafe(): T? {
        // Local-First Optimistic Write: Firestore SDK enqueues writes synchronously in local LevelDB
        // and updates local delta listeners in <5ms, then syncs to server in background.
        LocalFirstDeltaSyncEngine.recordOptimisticWrite()
        if (!isEffectivelyOnline()) {
            withTimeoutOrNull(60L) { this@awaitOfflineSafe.await() }
            return null
        }
        // Short ACK window for fast networks; returns promptly without stalling UI on slow cellular
        return withTimeoutOrNull(220L) { this@awaitOfflineSafe.await() }
    }

    suspend fun setManualOfflineMode(offline: Boolean): Result<Unit> {
        manualOfflineEnabled = offline
        return try {
            val effectiveOffline = offline || isLocalOfflineOnlySession()
            // Firestore SDK queues disableNetwork()/enableNetwork() synchronously in <1ms on its
            // internal AsyncQueue. Do NOT block unconditionally on .await() because active gRPC
            // streams on slow/offline networks can stall socket teardown for 10-30+ seconds.
            val task = if (effectiveOffline) {
                db.disableNetwork()
            } else {
                db.enableNetwork()
            }
            runCatching {
                withTimeoutOrNull(90L) { task.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Even if underlying socket state throws while tearing down, keep manualOfflineEnabled applied
            Result.success(Unit)
        }
    }

    suspend fun syncPendingWritesNow(): Result<Unit> {
        return try {
            if (isLocalOfflineOnlySession()) {
                return Result.failure(IllegalStateException("Sedang dalam Mode Lokal Super User Utama. Hubungkan akun Google terlebih dahulu untuk sinkronisasi cloud."))
            }
            if (manualOfflineEnabled || com.bukukredit.bukukredit.service.OfflineAiConnectivity.isManualOffline()) {
                return Result.failure(IllegalStateException("Matikan Mode Offline Manual terlebih dahulu untuk menyinkronkan."))
            }
            if (!isOnlineProvider()) {
                return Result.failure(IllegalStateException("Perangkat sedang offline. Data akan otomatis tersinkron saat internet tersambung."))
            }
            runCatching {
                withTimeoutOrNull(1200L) { db.enableNetwork().await() }
            }
            val completed = withTimeoutOrNull(8000L) {
                db.waitForPendingWrites().await()
                true
            } ?: false
            if (completed) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Sinkronisasi berjalan di latar belakang, mohon tunggu koneksi stabil."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(e)) {
                manualOfflineEnabled = true
                com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
                return Result.failure(
                    IllegalStateException(
                        com.bukukredit.bukukredit.service.OfflineAiConnectivity.formatFriendlyErrorMessage(e.message)
                    )
                )
            }
            Result.failure(e)
        }
    }

    private fun requireSignedInUid(): String {
        return auth.currentUser?.uid
            ?: fallbackLocalUid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = requireSignedInUid()
        if (expectedUid != null) {
            check(uid == expectedUid) { "Sesi pengguna berubah; menolak operasi lintas akun." }
        }
        return uid
    }

    private fun currentActorEmail(): String {
        return (auth.currentUser?.email ?: fallbackLocalEmail).orEmpty().trim()
    }

    private fun currentActorName(overrideName: String = ""): String {
        if (overrideName.isNotBlank()) return overrideName.trim().take(80)
        val u = auth.currentUser
        return (u?.displayName?.takeIf { it.isNotBlank() }
            ?: u?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: fallbackLocalEmail?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Petugas").take(80)
    }

    private fun <T> Flow<T>.logAndRethrowFirestoreErrors(actorUid: String, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == actorUid) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
        }

    fun observePendingSyncDetails(workspaceId: String): Flow<PendingSyncDetails> = flow {
        requireSignedInUid()
        require(workspaceId.isNotBlank())
        // Local-First Delta Optimization: piggy-back pending write counters directly off
        // the primary delta listeners (eliminates 6 duplicate full-collection Firestore listeners).
        emitAll(LocalFirstDeltaSyncEngine.observePendingSyncDetails(workspaceId))
    }

    /**
     * Generic Local-First + Delta Sync collection observer:
     * 1. Hydrates immediately from warm RAM mirror or Firestore persistent disk cache (`Source.CACHE`).
     * 2. Streams real-time deltas (`snapshot.documentChanges`) patching ONLY ADDED/MODIFIED/REMOVED docs
     *    into a `LinkedHashMap` (0% re-deserialization on unchanged docs and metadata-only ACK events).
     * 3. Updates piggy-backed pending-write counts in `LocalFirstDeltaSyncEngine`.
     */
    private fun <T : Any> observeCollectionDelta(
        workspaceId: String,
        collectionName: String,
        path: String,
        actorUid: String,
        query: Query,
        modelClass: Class<T>,
        getMirror: (String) -> List<T>?,
        putMirror: (String, List<T>) -> Unit,
        trackPending: Boolean = true,
        comparator: Comparator<T>
    ): Flow<List<T>> = channelFlow {
        val startElapsed = SystemClock.elapsedRealtime()
        var lastEmitted: List<T>? = null

        // Phase 1: Instant Local-First Hydration (warm RAM mirror -> persistent LevelDB Source.CACHE)
        val warmRam = getMirror(workspaceId)
        if (warmRam != null && (warmRam.isNotEmpty() || !isEffectivelyOnline())) {
            lastEmitted = warmRam
            LocalFirstDeltaSyncEngine.recordLocalFirstHydration(
                workspaceId = workspaceId,
                elapsedMs = SystemClock.elapsedRealtime() - startElapsed
            )
            send(warmRam)
        } else {
            val cacheSnap = withTimeoutOrNull(1_500L) {
                runCatching { query.get(Source.CACHE).await() }.getOrNull()
            }
            if (cacheSnap != null) {
                val cachedList = cacheSnap.documents
                    .mapNotNull { it.toObject(modelClass, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    .sortedWith(comparator)
                if (cachedList.isNotEmpty() || !isEffectivelyOnline()) {
                    putMirror(workspaceId, cachedList)
                    lastEmitted = cachedList
                    LocalFirstDeltaSyncEngine.recordLocalFirstHydration(
                        workspaceId = workspaceId,
                        elapsedMs = SystemClock.elapsedRealtime() - startElapsed
                    )
                    send(cachedList)
                }
            }
        }

        // Safety timer: guarantees WorkspaceLoadingSkeleton never hangs indefinitely on stalled/0 kB/s networks
        val safetyFallbackJob = if (lastEmitted == null) {
            launch {
                delay(2_200L)
                if (lastEmitted == null) {
                    val fallback = getMirror(workspaceId).orEmpty()
                    lastEmitted = fallback
                    send(fallback)
                }
            }
        } else {
            null
        }

        // Phase 2: Real-Time Incremental Delta Patching via DocumentChange
        val docMap = LinkedHashMap<String, T>()
        var initialized = false

        query.snapshots(MetadataChanges.INCLUDE)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(error)) {
                    manualOfflineEnabled = true
                    com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
                }
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == actorUid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                // Keep local cached mirror active instead of crashing workspaceState into UiState.Error
                if (lastEmitted == null) {
                    val fallback = getMirror(workspaceId).orEmpty()
                    lastEmitted = fallback
                    safetyFallbackJob?.cancel()
                    send(fallback)
                }
            }
            .collect { snapshot ->
                if (trackPending) {
                    val pendingCount = if (!snapshot.metadata.hasPendingWrites()) {
                        0
                    } else {
                        snapshot.documents.count { it.metadata.hasPendingWrites() }
                    }
                    LocalFirstDeltaSyncEngine.updatePendingCount(workspaceId, collectionName, pendingCount)
                }

                // Avoid flashing "Belum ada kontrak kredit" on an initial empty cache-only snapshot while server is fetching
                val isInitialEmptyCacheWhileOnline = !initialized &&
                    snapshot.isEmpty &&
                    snapshot.metadata.isFromCache &&
                    isEffectivelyOnline()
                if (isInitialEmptyCacheWhileOnline) {
                    return@collect
                }

                if (!initialized) {
                    docMap.clear()
                    for (doc in snapshot.documents) {
                        val parsed = doc.toObject(modelClass, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        if (parsed != null) {
                            docMap[doc.id] = parsed
                        }
                    }
                    initialized = true
                    val sorted = docMap.values.sortedWith(comparator)
                    putMirror(workspaceId, sorted)
                    LocalFirstDeltaSyncEngine.recordDeltaPatch(
                        workspaceId = workspaceId,
                        changedDocs = docMap.size,
                        totalDocsInCollection = docMap.size
                    )
                    safetyFallbackJob?.cancel()
                    if (lastEmitted == null || lastEmitted != sorted) {
                        lastEmitted = sorted
                        send(sorted)
                    } else {
                        LocalFirstDeltaSyncEngine.recordSkippedRedundantSnapshot(docMap.size)
                    }
                } else {
                    val changes = snapshot.documentChanges
                    if (changes.isEmpty()) {
                        // Metadata-only event (e.g., server ACK confirming local write): zero re-parse!
                        LocalFirstDeltaSyncEngine.recordSkippedRedundantSnapshot(docMap.size)
                        return@collect
                    }
                    for (change in changes) {
                        val doc = change.document
                        when (change.type) {
                            DocumentChange.Type.ADDED,
                            DocumentChange.Type.MODIFIED -> {
                                runCatching {
                                    doc.toObject(modelClass, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                }.getOrNull()?.let { parsed ->
                                    docMap[doc.id] = parsed
                                }
                            }
                            DocumentChange.Type.REMOVED -> {
                                docMap.remove(doc.id)
                            }
                        }
                    }
                    val sorted = docMap.values.sortedWith(comparator)
                    putMirror(workspaceId, sorted)
                    LocalFirstDeltaSyncEngine.recordDeltaPatch(
                        workspaceId = workspaceId,
                        changedDocs = changes.size,
                        totalDocsInCollection = docMap.size
                    )
                    safetyFallbackJob?.cancel()
                    if (lastEmitted != sorted) {
                        lastEmitted = sorted
                        send(sorted)
                    }
                }
            }
    }

    fun observeProfile(workspaceId: String): Flow<UserProfile?> = channelFlow {
        val actorUid = requireSignedInUid()
        require(workspaceId.isNotBlank())
        val path = "users/$workspaceId"
        val docRef = db.collection("users").document(workspaceId)
        val startElapsed = SystemClock.elapsedRealtime()
        var hasEmitted = false
        var lastEmitted: UserProfile? = null

        val warmProfile = LocalFirstDeltaSyncEngine.getCachedProfile(workspaceId)
        if (warmProfile != null) {
            hasEmitted = true
            lastEmitted = warmProfile
            LocalFirstDeltaSyncEngine.recordLocalFirstHydration(
                workspaceId = workspaceId,
                elapsedMs = SystemClock.elapsedRealtime() - startElapsed
            )
            send(warmProfile)
        } else {
            val cacheSnap = withTimeoutOrNull(1_500L) {
                runCatching { docRef.get(Source.CACHE).await() }.getOrNull()
            }
            val cached = if (cacheSnap != null && cacheSnap.exists()) {
                cacheSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            if (cached != null) {
                LocalFirstDeltaSyncEngine.putCachedProfile(workspaceId, cached)
                hasEmitted = true
                lastEmitted = cached
                LocalFirstDeltaSyncEngine.recordLocalFirstHydration(
                    workspaceId = workspaceId,
                    elapsedMs = SystemClock.elapsedRealtime() - startElapsed
                )
                send(cached)
            } else if (!isEffectivelyOnline()) {
                hasEmitted = true
                lastEmitted = null
                send(null)
            }
        }

        val safetyFallbackJob = if (!hasEmitted) {
            launch {
                delay(2_200L)
                if (!hasEmitted) {
                    hasEmitted = true
                    send(lastEmitted)
                }
            }
        } else {
            null
        }

        var fallbackToPublicStoreConfig = false
        docRef.snapshots(MetadataChanges.INCLUDE)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    fallbackToPublicStoreConfig = true
                    return@catch
                }
                if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(error)) {
                    manualOfflineEnabled = true
                    com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
                }
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == actorUid) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                }
                if (!hasEmitted) {
                    hasEmitted = true
                    safetyFallbackJob?.cancel()
                    send(lastEmitted)
                }
            }
            .collect { snapshot ->
                LocalFirstDeltaSyncEngine.updatePendingCount(
                    workspaceId = workspaceId,
                    collection = LocalFirstDeltaSyncEngine.COLLECTION_PROFILE,
                    pendingCount = if (snapshot.metadata.hasPendingWrites()) 1 else 0
                )
                val parsed = if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
                if (parsed == null && snapshot.metadata.isFromCache && isEffectivelyOnline() && !hasEmitted) {
                    return@collect
                }
                if (parsed != null) {
                    LocalFirstDeltaSyncEngine.putCachedProfile(workspaceId, parsed)
                }
                safetyFallbackJob?.cancel()
                if (hasEmitted && parsed == lastEmitted) {
                    LocalFirstDeltaSyncEngine.recordSkippedRedundantSnapshot(1)
                } else {
                    hasEmitted = true
                    lastEmitted = parsed
                    LocalFirstDeltaSyncEngine.recordDeltaPatch(
                        workspaceId = workspaceId,
                        changedDocs = 1,
                        totalDocsInCollection = 1
                    )
                    send(parsed)
                }
            }

        if (fallbackToPublicStoreConfig) {
            val publicConfigRef = db.collection("users").document(workspaceId)
                .collection("storeConfig").document("public")
            publicConfigRef.snapshots(MetadataChanges.INCLUDE)
                .catch {
                    if (!hasEmitted) {
                        hasEmitted = true
                        safetyFallbackJob?.cancel()
                        send(lastEmitted)
                    }
                }
                .collect { cfgSnap ->
                    val cfgProfile = if (cfgSnap.exists()) {
                        UserProfile(
                            id = workspaceId,
                            userId = workspaceId,
                            storeName = cfgSnap.getString("storeName").orEmpty().ifBlank { "Usaha Kredit Saya" },
                            storePhone = cfgSnap.getString("storePhone").orEmpty(),
                            storeAddress = cfgSnap.getString("storeAddress").orEmpty(),
                            storeLogoBase64 = cfgSnap.getString("storeLogoBase64").orEmpty(),
                            receiptFooterNote = cfgSnap.getString("receiptFooterNote").orEmpty()
                                .ifBlank { "Simpan kwitansi ini sebagai bukti sah" },
                            agreementTemplate = cfgSnap.getString("agreementTemplate").orEmpty(),
                            defaultRegionCodeForNewData = cfgSnap.getString("defaultRegionCodeForNewData").orEmpty(),
                            kolektorFollowsParentRegion = cfgSnap.getBoolean("kolektorFollowsParentRegion") ?: true,
                            allowSharedUnassignedProducts = cfgSnap.getBoolean("allowSharedUnassignedProducts") ?: false,
                            strictRegionIsolation = cfgSnap.getBoolean("strictRegionIsolation") ?: true
                        )
                    } else null
                    safetyFallbackJob?.cancel()
                    if (cfgProfile != null) {
                        LocalFirstDeltaSyncEngine.putCachedProfile(workspaceId, cfgProfile)
                    }
                    if (!hasEmitted || cfgProfile != lastEmitted) {
                        hasEmitted = true
                        lastEmitted = cfgProfile
                        send(cfgProfile)
                    }
                }
        }
    }

    fun observeStaffAccounts(workspaceId: String): Flow<List<StaffAccount>> = flow {
        val actorUid = requireSignedInUid()
        require(workspaceId.isNotBlank())
        emitAll(
            observeCollectionDelta(
                workspaceId = workspaceId,
                collectionName = LocalFirstDeltaSyncEngine.COLLECTION_STAFF,
                path = "users/$workspaceId/staffAccounts",
                actorUid = actorUid,
                query = db.collection("users").document(workspaceId).collection("staffAccounts"),
                modelClass = StaffAccount::class.java,
                getMirror = LocalFirstDeltaSyncEngine::getCachedStaffAccounts,
                putMirror = LocalFirstDeltaSyncEngine::putCachedStaffAccounts,
                trackPending = true,
                comparator = compareBy<StaffAccount> { it.role != WorkspaceRole.USER.name }
                    .thenBy { it.displayName.lowercase() }
            )
        )
    }

    fun observeCustomers(workspaceId: String): Flow<List<Customer>> = flow {
        val actorUid = requireSignedInUid()
        require(workspaceId.isNotBlank())
        emitAll(
            observeCollectionDelta(
                workspaceId = workspaceId,
                collectionName = LocalFirstDeltaSyncEngine.COLLECTION_CUSTOMERS,
                path = "users/$workspaceId/customers",
                actorUid = actorUid,
                query = db.collection("users").document(workspaceId).collection("customers"),
                modelClass = Customer::class.java,
                getMirror = LocalFirstDeltaSyncEngine::getCachedCustomers,
                putMirror = LocalFirstDeltaSyncEngine::putCachedCustomers,
                trackPending = true,
                comparator = compareBy { it.name.lowercase() }
            )
        )
    }

    fun observeProducts(workspaceId: String): Flow<List<ProductItem>> = flow {
        val actorUid = requireSignedInUid()
        require(workspaceId.isNotBlank())
        emitAll(
            observeCollectionDelta(
                workspaceId = workspaceId,
                collectionName = LocalFirstDeltaSyncEngine.COLLECTION_PRODUCTS,
                path = "users/$workspaceId/products",
                actorUid = actorUid,
                query = db.collection("users").document(workspaceId).collection("products"),
                modelClass = ProductItem::class.java,
                getMirror = LocalFirstDeltaSyncEngine::getCachedProducts,
                putMirror = LocalFirstDeltaSyncEngine::putCachedProducts,
                trackPending = true,
                comparator = compareBy { it.name.lowercase() }
            )
        )
    }

    fun observeCredits(workspaceId: String): Flow<List<CreditContract>> = flow {
        val actorUid = requireSignedInUid()
        require(workspaceId.isNotBlank())
        emitAll(
            observeCollectionDelta(
                workspaceId = workspaceId,
                collectionName = LocalFirstDeltaSyncEngine.COLLECTION_CREDITS,
                path = "users/$workspaceId/credits",
                actorUid = actorUid,
                query = db.collection("users").document(workspaceId).collection("credits"),
                modelClass = CreditContract::class.java,
                getMirror = LocalFirstDeltaSyncEngine::getCachedCredits,
                putMirror = LocalFirstDeltaSyncEngine::putCachedCredits,
                trackPending = true,
                comparator = compareBy<CreditContract> { it.statusEnum() == CreditStatus.PAID_OFF }
                    .thenBy { it.nextDueDateMillis }
            )
        )
    }

    fun observePayments(workspaceId: String): Flow<List<CashflowEntry>> = flow {
        val actorUid = requireSignedInUid()
        require(workspaceId.isNotBlank())
        emitAll(
            observeCollectionDelta(
                workspaceId = workspaceId,
                collectionName = LocalFirstDeltaSyncEngine.COLLECTION_PAYMENTS,
                path = "users/$workspaceId/payments",
                actorUid = actorUid,
                query = db.collection("users").document(workspaceId).collection("payments"),
                modelClass = CashflowEntry::class.java,
                getMirror = LocalFirstDeltaSyncEngine::getCachedPayments,
                putMirror = LocalFirstDeltaSyncEngine::putCachedPayments,
                trackPending = true,
                comparator = compareByDescending { it.paidAtMillis }
            )
        )
    }

    fun observeDailyRemittances(workspaceId: String): Flow<List<DailyRemittance>> = flow {
        val actorUid = requireSignedInUid()
        require(workspaceId.isNotBlank())
        emitAll(
            observeCollectionDelta(
                workspaceId = workspaceId,
                collectionName = LocalFirstDeltaSyncEngine.COLLECTION_REMITTANCES,
                path = "users/$workspaceId/dailyRemittances",
                actorUid = actorUid,
                query = db.collection("users").document(workspaceId).collection("dailyRemittances"),
                modelClass = DailyRemittance::class.java,
                getMirror = LocalFirstDeltaSyncEngine::getCachedRemittances,
                putMirror = LocalFirstDeltaSyncEngine::putCachedRemittances,
                trackPending = false,
                comparator = compareByDescending { it.submittedAtMillis }
            )
        )
    }

    fun observeRegions(workspaceId: String): Flow<List<RegionItem>> = flow {
        val actorUid = requireSignedInUid()
        require(workspaceId.isNotBlank())
        emitAll(
            observeCollectionDelta(
                workspaceId = workspaceId,
                collectionName = LocalFirstDeltaSyncEngine.COLLECTION_REGIONS,
                path = "users/$workspaceId/regions",
                actorUid = actorUid,
                query = db.collection("users").document(workspaceId).collection("regions"),
                modelClass = RegionItem::class.java,
                getMirror = LocalFirstDeltaSyncEngine::getCachedRegions,
                putMirror = LocalFirstDeltaSyncEngine::putCachedRegions,
                trackPending = false,
                comparator = compareBy<RegionItem> { it.sortOrder }
                    .thenBy { it.name.lowercase() }
            )
        )
    }

    suspend fun ensureUserProfile(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            if (LocalFirstDeltaSyncEngine.getCachedProfile(uid) != null) {
                return Result.success(Unit)
            }
            val docRef = db.collection("users").document(uid)
            val cacheSnap = withTimeoutOrNull(200L) {
                runCatching { docRef.get(Source.CACHE).await() }.getOrNull()
            }
            if (cacheSnap != null && cacheSnap.exists()) {
                return Result.success(Unit)
            }
            if (isLocalOfflineOnlySession()) {
                val safeDisplay = "Super User Utama"
                val safeEmail = currentActorEmail().take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeDisplay,
                    "email" to safeEmail,
                    "storeName" to "BukuKredit",
                    "storePhone" to "",
                    "storeAddress" to "",
                    "storeLogoBase64" to "",
                    "receiptFooterNote" to "Simpan kwitansi ini sebagai bukti sah",
                    "agreementTemplate" to "",
                    "firstPartySignatureBase64" to "",
                    "defaultWitness1Name" to "",
                    "defaultWitness1SignatureBase64" to "",
                    "defaultWitness2Name" to "",
                    "defaultWitness2SignatureBase64" to "",
                    "superUserPasswordHash" to "",
                    "superUserPhone" to "",
                    "superUserKtpNumber" to "",
                    "superUserAddress" to "",
                    "superUserFacePhotoBase64" to "",
                    "superUserKtpPhotoBase64" to "",
                    "activeWorkspaceId" to "",
                    "autoBackupEnabled" to false,
                    "reminderEnabled" to true,
                    "lastBackupAtMillis" to 0L,
                    "lastBackupFileName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).awaitOfflineSafe()
                return Result.success(Unit)
            }
            if (!isEffectivelyOnline() || com.bukukredit.bukukredit.service.OfflineAiConnectivity.isOfflineNow()) {
                return Result.success(Unit)
            }
            val user = auth.currentUser
            val snap = withTimeoutOrNull(2500L) {
                runCatching { docRef.get().await() }.getOrNull()
            }
            if (snap != null && !snap.exists()) {
                val safeDisplay = (user?.displayName?.takeIf { it.isNotBlank() } ?: "Pemilik Usaha").take(80)
                val safeEmail = (user?.email ?: "").take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeDisplay,
                    "email" to safeEmail,
                    "storeName" to "Toko $safeDisplay".take(80),
                    "storePhone" to "",
                    "storeAddress" to "",
                    "storeLogoBase64" to "",
                    "receiptFooterNote" to "Simpan kwitansi ini sebagai bukti sah",
                    "agreementTemplate" to "",
                    "firstPartySignatureBase64" to "",
                    "defaultWitness1Name" to "",
                    "defaultWitness1SignatureBase64" to "",
                    "defaultWitness2Name" to "",
                    "defaultWitness2SignatureBase64" to "",
                    "superUserPasswordHash" to "",
                    "superUserPhone" to "",
                    "superUserKtpNumber" to "",
                    "superUserAddress" to "",
                    "superUserFacePhotoBase64" to "",
                    "superUserKtpPhotoBase64" to "",
                    "activeWorkspaceId" to "",
                    "autoBackupEnabled" to false,
                    "reminderEnabled" to true,
                    "lastBackupAtMillis" to 0L,
                    "lastBackupFileName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).awaitOfflineSafe()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(e)) {
                manualOfflineEnabled = true
                com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
                return Result.success(Unit)
            }
            if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isNetworkFailure(e) ||
                (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE)
            ) {
                return Result.success(Unit)
            }
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStoreProfile(
        workspaceId: String,
        storeName: String,
        storePhone: String,
        storeAddress: String,
        storeLogoBase64: String? = null,
        receiptFooterNote: String? = null,
        firstPartySignatureBase64: String? = null,
        defaultWitness1Name: String? = null,
        defaultWitness1SignatureBase64: String? = null,
        defaultWitness2Name: String? = null,
        defaultWitness2SignatureBase64: String? = null
    ): Result<Unit> {
        val path = "users/$workspaceId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank())
            val cleanName = storeName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Nama toko tidak boleh kosong." }
            val updates = mutableMapOf<String, Any>(
                "storeName" to cleanName,
                "storePhone" to storePhone.trim().take(30),
                "storeAddress" to storeAddress.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (storeLogoBase64 != null) {
                updates["storeLogoBase64"] = storeLogoBase64.take(220_000)
            }
            if (receiptFooterNote != null) {
                updates["receiptFooterNote"] = receiptFooterNote.trim().take(200)
            }
            if (firstPartySignatureBase64 != null) {
                updates["firstPartySignatureBase64"] = firstPartySignatureBase64.take(120_000)
            }
            if (defaultWitness1Name != null) {
                updates["defaultWitness1Name"] = defaultWitness1Name.trim().take(80)
            }
            if (defaultWitness1SignatureBase64 != null) {
                updates["defaultWitness1SignatureBase64"] = defaultWitness1SignatureBase64.take(120_000)
            }
            if (defaultWitness2Name != null) {
                updates["defaultWitness2Name"] = defaultWitness2Name.trim().take(80)
            }
            if (defaultWitness2SignatureBase64 != null) {
                updates["defaultWitness2SignatureBase64"] = defaultWitness2SignatureBase64.take(120_000)
            }
            db.collection("users").document(workspaceId).update(updates).awaitOfflineSafe()
            // Best-effort sync of non-sensitive store metadata for non-Super-User workspace members
            runCatching {
                val publicRef = db.collection("users").document(workspaceId)
                    .collection("storeConfig").document("public")
                val existingPublic = publicRef.get().await()
                if (existingPublic.exists()) {
                    val pubUpdates = mutableMapOf<String, Any>(
                        "storeName" to cleanName,
                        "storePhone" to storePhone.trim().take(30),
                        "storeAddress" to storeAddress.trim().take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (storeLogoBase64 != null) pubUpdates["storeLogoBase64"] = storeLogoBase64.take(220_000)
                    if (receiptFooterNote != null) pubUpdates["receiptFooterNote"] = receiptFooterNote.trim().take(200)
                    publicRef.update(pubUpdates).awaitOfflineSafe()
                } else {
                    publicRef.set(
                        mapOf(
                            "userId" to workspaceId,
                            "storeName" to cleanName,
                            "storePhone" to storePhone.trim().take(30),
                            "storeAddress" to storeAddress.trim().take(200),
                            "storeLogoBase64" to storeLogoBase64.orEmpty().take(220_000),
                            "receiptFooterNote" to (receiptFooterNote?.trim()?.take(200) ?: "Simpan kwitansi ini sebagai bukti sah"),
                            "agreementTemplate" to "",
                            "defaultRegionCodeForNewData" to "",
                            "kolektorFollowsParentRegion" to true,
                            "allowSharedUnassignedProducts" to false,
                            "strictRegionIsolation" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).awaitOfflineSafe()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSuperUserAccountProfile(
        workspaceId: String,
        phone: String,
        ktpNumber: String,
        address: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        newPasswordPlain: String? = null
    ): Result<Unit> {
        val path = "users/$workspaceId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank())
            val updates = mutableMapOf<String, Any>(
                "superUserPhone" to phone.trim().take(30),
                "superUserKtpNumber" to ktpNumber.trim().take(32),
                "superUserAddress" to address.trim().take(200),
                "superUserFacePhotoBase64" to facePhotoBase64.take(250_000),
                "superUserKtpPhotoBase64" to ktpPhotoBase64.take(300_000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!newPasswordPlain.isNullOrBlank()) {
                require(newPasswordPlain.length >= 6) { "Sandi minimal 6 karakter." }
                updates["superUserPasswordHash"] = com.bukukredit.bukukredit.util.MasterSecurityManager.hashSecretPbkdf2(newPasswordPlain)
            }
            db.collection("users").document(workspaceId).update(updates).awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Persists a newly created or OTP-reset Super User password hash (PBKDF2-SHA256, <=128 chars)
     * into the user's own profile document (`users/{workspaceId}`).
     */
    suspend fun updateOwnSuperUserPasswordHash(
        workspaceId: String,
        passwordHash: String
    ): Result<Unit> {
        val path = "users/$workspaceId"
        return try {
            val uid = requireSignedInUid()
            require(workspaceId.isNotBlank() && passwordHash.length in 16..128)
            val docRef = db.collection("users").document(workspaceId)
            val snap = runCatching { docRef.get().await() }.getOrNull()
            if (snap != null && snap.exists()) {
                docRef.update(
                    mapOf(
                        "superUserPasswordHash" to passwordHash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitOfflineSafe()
            } else if (workspaceId == uid) {
                val email = fallbackLocalEmail ?: com.google.firebase.Firebase.auth.currentUser?.email.orEmpty()
                val name = com.google.firebase.Firebase.auth.currentUser?.displayName
                    ?.takeIf { it.isNotBlank() }
                    ?: email.substringBefore("@").ifBlank { "Pemilik Usaha" }
                docRef.set(
                    mapOf(
                        "userId" to workspaceId,
                        "displayName" to name.take(80),
                        "email" to email.take(120),
                        "storeName" to "BukuKredit",
                        "storePhone" to "",
                        "storeAddress" to "",
                        "superUserPasswordHash" to passwordHash,
                        "autoBackupEnabled" to false,
                        "reminderEnabled" to true,
                        "lastBackupAtMillis" to 0L,
                        "lastBackupFileName" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitOfflineSafe()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Applies store name, contact, address, and PBKDF2 password hash from the Super User self-registration
     * form into the newly signed-in user's own `users/{uid}` document.
     */
    suspend fun applySelfRegistrationStoreProfile(
        workspaceId: String,
        email: String,
        displayName: String,
        storeName: String,
        phone: String,
        address: String,
        passwordHash: String
    ): Result<Unit> {
        val path = "users/$workspaceId"
        return try {
            requireSignedInUid()
            val cleanName = displayName.trim().ifBlank { email.substringBefore("@").ifBlank { "Super User" } }.take(80)
            val cleanStore = storeName.trim().ifBlank { cleanName }.take(80)
            val cleanPhone = phone.trim().take(30)
            val cleanAddress = address.trim().take(200)
            val cleanHash = passwordHash.take(128)
            val docRef = db.collection("users").document(workspaceId)
            val snap = runCatching { docRef.get().await() }.getOrNull()
            if (snap != null && snap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "email" to email.trim().lowercase().take(120),
                        "storeName" to cleanStore,
                        "storePhone" to cleanPhone,
                        "storeAddress" to cleanAddress,
                        "superUserPhone" to cleanPhone,
                        "superUserAddress" to cleanAddress,
                        "superUserPasswordHash" to cleanHash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitOfflineSafe()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to workspaceId,
                        "displayName" to cleanName,
                        "email" to email.trim().lowercase().take(120),
                        "storeName" to cleanStore,
                        "storePhone" to cleanPhone,
                        "storeAddress" to cleanAddress,
                        "superUserPhone" to cleanPhone,
                        "superUserAddress" to cleanAddress,
                        "superUserPasswordHash" to cleanHash,
                        "autoBackupEnabled" to false,
                        "reminderEnabled" to true,
                        "lastBackupAtMillis" to 0L,
                        "lastBackupFileName" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitOfflineSafe()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStaffAccount(
        workspaceId: String,
        accountId: String?,
        username: String,
        passwordPlainOrEmpty: String,
        existingPasswordHash: String,
        displayName: String,
        role: WorkspaceRole,
        parentAccountId: String,
        phone: String,
        ktpNumber: String,
        address: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        active: Boolean,
        canCreateCustomer: Boolean,
        canEditCustomer: Boolean,
        canCreateProduct: Boolean,
        canCreateCredit: Boolean,
        canEditAgreement: Boolean,
        canCancelPayment: Boolean,
        canViewReports: Boolean,
        canExportBackup: Boolean,
        canAddCollector: Boolean,
        allowedAppMode: StaffAllowedAppMode = StaffAllowedAppMode.KREDIT,
        regionCode: String = RegionCatalog.UNASSIGNED_CODE,
        allowedRegionCodes: List<String> = emptyList(),
        googleEmail: String = ""
    ): Result<String> {
        val path = "users/$workspaceId/staffAccounts"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank())
            require(role == WorkspaceRole.USER || role == WorkspaceRole.COLEKTOR) {
                "Akun langsung hanya untuk peran User atau Kolektor."
            }
            val cleanUser = username.trim().take(60)
            require(cleanUser.length >= 2) { "User ID minimal 2 karakter." }
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Nama pengguna wajib diisi." }

            val finalHash = if (passwordPlainOrEmpty.isNotBlank()) {
                require(passwordPlainOrEmpty.length >= 4) { "Sandi minimal 4 karakter." }
                StaffAuthConstants.sha256(passwordPlainOrEmpty)
            } else {
                require(existingPasswordHash.length >= 16) { "Sandi wajib diisi untuk akun baru." }
                existingPasswordHash
            }

            val normalizedRegions = RegionCatalog.normalizeCodeList(allowedRegionCodes, regionCode)
            val primaryRegion = normalizedRegions.firstOrNull().orEmpty()

            val col = db.collection("users").document(workspaceId).collection("staffAccounts")
            val docRef = if (accountId.isNullOrBlank()) col.document() else col.document(accountId)

            val cleanGoogleEmail = googleEmail.trim().lowercase().take(120)
            val commonMap = mapOf(
                "username" to cleanUser,
                "googleEmail" to cleanGoogleEmail,
                "passwordHash" to finalHash,
                "displayName" to cleanName,
                "role" to role.name,
                "parentAccountId" to parentAccountId.take(128),
                "phone" to phone.trim().take(30),
                "ktpNumber" to ktpNumber.trim().take(32),
                "address" to address.trim().take(200),
                "facePhotoBase64" to facePhotoBase64.take(250_000),
                "ktpPhotoBase64" to ktpPhotoBase64.take(300_000),
                "active" to active,
                "canCreateCustomer" to canCreateCustomer,
                "canEditCustomer" to canEditCustomer,
                "canCreateProduct" to canCreateProduct,
                "canCreateCredit" to canCreateCredit,
                "canEditAgreement" to canEditAgreement,
                "canCancelPayment" to canCancelPayment,
                "canViewReports" to canViewReports,
                "canExportBackup" to canExportBackup,
                "canAddCollector" to canAddCollector,
                "allowedAppMode" to allowedAppMode.name,
                "regionCode" to primaryRegion,
                "allowedRegionCodes" to normalizedRegions,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (accountId.isNullOrBlank()) {
                docRef.set(
                    commonMap + mapOf(
                        "userId" to workspaceId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).awaitOfflineSafe()
            } else {
                docRef.update(commonMap).awaitOfflineSafe()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStaffAccount(workspaceId: String, accountId: String): Result<Unit> {
        val path = "users/$workspaceId/staffAccounts/$accountId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank() && accountId.isNotBlank())
            db.collection("users").document(workspaceId).collection("staffAccounts")
                .document(accountId).delete().awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAgreementTemplate(
        workspaceId: String,
        templateText: String
    ): Result<Unit> {
        val path = "users/$workspaceId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank())
            db.collection("users").document(workspaceId).update(
                mapOf(
                    "agreementTemplate" to templateText.trim().take(5000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        userId: String,
        autoBackupEnabled: Boolean? = null,
        reminderEnabled: Boolean? = null,
        lastBackupAtMillis: Long? = null,
        lastBackupFileName: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (autoBackupEnabled != null) updates["autoBackupEnabled"] = autoBackupEnabled
            if (reminderEnabled != null) updates["reminderEnabled"] = reminderEnabled
            if (lastBackupAtMillis != null) updates["lastBackupAtMillis"] = lastBackupAtMillis.coerceAtLeast(0L)
            if (lastBackupFileName != null) updates["lastBackupFileName"] = lastBackupFileName.take(120)
            db.collection("users").document(uid).update(updates).awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomer(
        workspaceId: String,
        ownerAccountId: String,
        customerId: String?,
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        notes: String,
        facePhotoBase64: String = "",
        ktpPhotoBase64: String = "",
        signatureBase64: String = "",
        appMode: AppOperatingMode = AppOperatingMode.KREDIT,
        regionCode: String = "",
        updateRegionCode: Boolean = false,
        googleEmail: String = "",
        creditLimitRupiah: Long = 0L,
        onlinePortalEnabled: Boolean = true,
        updatePortalFields: Boolean = false
    ): Result<String> {
        val path = "users/$workspaceId/customers"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank())
            val cleanName = name.trim().take(80)
            val cleanKtp = FormatUtils.normalizeKtp(ktpNumber).take(32)
            val cleanPhone = phone.trim().take(30)
            val cleanAddr = address.trim().take(200)
            val cleanNotes = notes.trim().take(200)
            val cleanGoogleEmail = googleEmail.trim().lowercase().take(120)
            val cleanLimit = creditLimitRupiah.coerceIn(0L, 10_000_000_000L)
            val personWord = if (appMode == AppOperatingMode.HUTANG_PIUTANG) "debitur" else "pelanggan"
            require(cleanName.isNotEmpty()) { "Nama $personWord wajib diisi." }
            require(cleanKtp.length >= 8) { "Nomor KTP wajib diisi minimal 8 digit." }
            require(cleanPhone.isNotEmpty()) { "No. Telepon/WhatsApp wajib diisi." }
            require(cleanAddr.isNotEmpty()) { "Alamat $personWord wajib diisi." }
            require(facePhotoBase64.isNotBlank() && ktpPhotoBase64.isNotBlank() && signatureBase64.isNotBlank()) {
                "Berkas verifikasi (Foto Wajah, Foto KTP & Tanda Tangan) wajib dilengkapi."
            }
            val safeFace = facePhotoBase64.take(250_000)
            val safeKtp = ktpPhotoBase64.take(300_000)
            val safeSig = signatureBase64.take(120_000)
            val safeRegion = RegionCatalog.normalizeCode(regionCode)
            val col = db.collection("users").document(workspaceId).collection("customers")
            val docRef = if (customerId.isNullOrBlank()) col.document() else col.document(customerId)

            val existingSnap = if (!customerId.isNullOrBlank()) {
                runCatching { docRef.get().await() }.getOrNull()
            } else null
            val previousGoogleEmail = existingSnap?.getString("googleEmail").orEmpty().trim().lowercase()
            val previousGoogleUid = existingSnap?.getString("googleUid").orEmpty().trim()
            val previousRegion = RegionCatalog.normalizeCode(existingSnap?.getString("regionCode").orEmpty())
            val previousLimit = (existingSnap?.getLong("creditLimitRupiah") ?: 0L).coerceIn(0L, 10_000_000_000L)
            val previousPortalEnabled = existingSnap?.getBoolean("onlinePortalEnabled") ?: true

            val effectiveGoogleEmail = if (updatePortalFields || customerId.isNullOrBlank()) {
                cleanGoogleEmail
            } else {
                cleanGoogleEmail.ifBlank { previousGoogleEmail }
            }
            val effectiveLimit = if (updatePortalFields || customerId.isNullOrBlank()) {
                cleanLimit
            } else {
                if (cleanLimit > 0L) cleanLimit else previousLimit
            }
            val effectivePortalEnabled = if (updatePortalFields || customerId.isNullOrBlank()) {
                onlinePortalEnabled
            } else {
                previousPortalEnabled
            }
            val effectiveRegion = safeRegion.ifBlank { previousRegion }

            // Resolve linked portal account UID if email already exists in customerPortalAccounts for this workspace
            val matchingPortalsByEmail = if (effectiveGoogleEmail.isNotBlank()) {
                runCatching {
                    db.collection("customerPortalAccounts")
                        .whereEqualTo("workspaceId", workspaceId)
                        .whereEqualTo("email", effectiveGoogleEmail)
                        .get()
                        .await()
                        .documents
                }.getOrDefault(emptyList())
            } else emptyList()
            val effectiveGoogleUid = previousGoogleUid
                .ifBlank { matchingPortalsByEmail.firstOrNull()?.id.orEmpty() }
                .take(128)

            // Tahap 1 & Tahap 2: Validate that Nama, NIK, Nomor HP, and Email do not duplicate
            // an existing Pelanggan/Debitur or belong to Super User Utama, Super User, User, or Kolektor.
            val editingCustomerModel = existingSnap?.takeIf { it.exists() }?.let { snap ->
                Customer(
                    id = snap.id,
                    userId = snap.getString("userId").orEmpty(),
                    ownerAccountId = snap.getString("ownerAccountId").orEmpty(),
                    appMode = snap.getString("appMode") ?: AppOperatingMode.KREDIT.name,
                    regionCode = snap.getString("regionCode").orEmpty(),
                    name = snap.getString("name").orEmpty(),
                    ktpNumber = snap.getString("ktpNumber").orEmpty(),
                    phone = snap.getString("phone").orEmpty(),
                    address = snap.getString("address").orEmpty(),
                    notes = snap.getString("notes").orEmpty(),
                    googleEmail = previousGoogleEmail,
                    googleUid = previousGoogleUid
                )
            }
            // Local-First Cache-First Identity Lookups: read live RAM delta mirrors first
            // (fallback to Source.CACHE -> network only if cold), avoiding 3 redundant network round-trips!
            val workspaceOwnerProfile = LocalFirstDeltaSyncEngine.getCachedProfile(workspaceId)
                ?: runCatching {
                    val snap = withTimeoutOrNull(180L) {
                        db.collection("users").document(workspaceId).get(Source.CACHE).await()
                    } ?: withTimeoutOrNull(1200L) {
                        db.collection("users").document(workspaceId).get().await()
                    }
                    snap?.takeIf { it.exists() }?.let { s ->
                        UserProfile(
                            id = s.id,
                            userId = s.getString("userId").orEmpty().ifBlank { s.id },
                            displayName = s.getString("displayName").orEmpty(),
                            email = s.getString("email").orEmpty(),
                            storePhone = s.getString("storePhone").orEmpty(),
                            superUserPhone = s.getString("superUserPhone").orEmpty(),
                            superUserKtpNumber = s.getString("superUserKtpNumber").orEmpty()
                        )
                    }
                }.getOrNull()

            val existingCustomerModels = LocalFirstDeltaSyncEngine.getCachedCustomers(workspaceId)
                ?: runCatching {
                    val snap = withTimeoutOrNull(180L) { col.get(Source.CACHE).await() }
                        ?.takeIf { it.documents.isNotEmpty() }
                        ?: withTimeoutOrNull(1500L) { col.get().await() }
                    snap?.documents?.map { s ->
                        Customer(
                            id = s.id,
                            userId = s.getString("userId").orEmpty(),
                            ownerAccountId = s.getString("ownerAccountId").orEmpty(),
                            appMode = s.getString("appMode") ?: AppOperatingMode.KREDIT.name,
                            regionCode = s.getString("regionCode").orEmpty(),
                            name = s.getString("name").orEmpty(),
                            ktpNumber = s.getString("ktpNumber").orEmpty(),
                            phone = s.getString("phone").orEmpty(),
                            googleEmail = s.getString("googleEmail").orEmpty(),
                            googleUid = s.getString("googleUid").orEmpty()
                        )
                    } ?: emptyList()
                }.getOrDefault(emptyList())

            val existingStaffModels = LocalFirstDeltaSyncEngine.getCachedStaffAccounts(workspaceId)
                ?: runCatching {
                    val staffCol = db.collection("users").document(workspaceId).collection("staffAccounts")
                    val snap = withTimeoutOrNull(180L) { staffCol.get(Source.CACHE).await() }
                        ?.takeIf { it.documents.isNotEmpty() }
                        ?: withTimeoutOrNull(1500L) { staffCol.get().await() }
                    snap?.documents?.map { s ->
                        StaffAccount(
                            id = s.id,
                            userId = workspaceId,
                            role = s.getString("role") ?: WorkspaceRole.USER.name,
                            username = s.getString("username").orEmpty(),
                            displayName = s.getString("displayName").orEmpty(),
                            phone = s.getString("phone").orEmpty(),
                            ktpNumber = s.getString("ktpNumber").orEmpty(),
                            googleEmail = s.getString("googleEmail").orEmpty()
                        )
                    } ?: emptyList()
                }.getOrDefault(emptyList())
            val repoIdentities = CustomerIdentityValidator.buildRegisteredIdentityDirectory(
                workspaceProfile = workspaceOwnerProfile,
                personalProfile = null,
                activeGoogleEmail = currentActorEmail(),
                isMasterGoogleOwner = StaffAuthConstants.isMasterGoogleAccount(currentActorEmail()),
                currentRole = WorkspaceRole.SUPER_USER,
                superUserLicenses = emptyList(),
                ownSuperUserLicense = null,
                superUserRequests = emptyList(),
                billingConfig = null,
                staffAccounts = existingStaffModels,
                members = emptyList(),
                invites = emptyList(),
                allCustomers = existingCustomerModels
            )
            val repoValidation = CustomerIdentityValidator.validateCustomerInput(
                name = cleanName,
                ktpNumber = cleanKtp,
                phone = cleanPhone,
                email = effectiveGoogleEmail,
                registeredIdentities = repoIdentities,
                editingCustomer = editingCustomerModel
            )
            require(!repoValidation.hasConflict) {
                repoValidation.summaryNotificationMessage()
            }

            if (customerId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to workspaceId,
                        "ownerAccountId" to ownerAccountId.take(128),
                        "appMode" to appMode.name,
                        "regionCode" to effectiveRegion,
                        "name" to cleanName,
                        "ktpNumber" to cleanKtp,
                        "phone" to cleanPhone,
                        "address" to cleanAddr,
                        "notes" to cleanNotes,
                        "facePhotoBase64" to safeFace,
                        "ktpPhotoBase64" to safeKtp,
                        "signatureBase64" to safeSig,
                        "googleEmail" to effectiveGoogleEmail,
                        "googleUid" to effectiveGoogleUid,
                        "creditLimitRupiah" to effectiveLimit,
                        "onlinePortalEnabled" to effectivePortalEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitOfflineSafe()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "ktpNumber" to cleanKtp,
                    "phone" to cleanPhone,
                    "address" to cleanAddr,
                    "notes" to cleanNotes,
                    "facePhotoBase64" to safeFace,
                    "ktpPhotoBase64" to safeKtp,
                    "signatureBase64" to safeSig,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (updateRegionCode || safeRegion.isNotEmpty()) {
                    updates["regionCode"] = effectiveRegion
                }
                if (updatePortalFields) {
                    updates["googleEmail"] = effectiveGoogleEmail
                    updates["creditLimitRupiah"] = effectiveLimit
                    updates["onlinePortalEnabled"] = effectivePortalEnabled
                    if (effectiveGoogleUid.isNotBlank()) {
                        updates["googleUid"] = effectiveGoogleUid
                    }
                }
                docRef.update(updates).awaitOfflineSafe()
            }

            // Tahap 6, 7 & 8: Auto-sync counterpart mode (KREDIT <-> HUTANG_PIUTANG) whenever Email Portal Online
            // is filled, OR when editing an already paired customer/debitur record across both modes.
            val oppositeMode = if (appMode == AppOperatingMode.HUTANG_PIUTANG) {
                AppOperatingMode.KREDIT
            } else {
                AppOperatingMode.HUTANG_PIUTANG
            }
            val candidateOppositeIds = linkedSetOf<String>()
            if (effectiveGoogleUid.isNotBlank()) {
                val expectedPortalId = if (oppositeMode == AppOperatingMode.HUTANG_PIUTANG) {
                    "portal_hutang_$effectiveGoogleUid"
                } else {
                    "portal_kredit_$effectiveGoogleUid"
                }
                runCatching {
                    if (col.document(expectedPortalId).get().await().exists()) {
                        candidateOppositeIds.add(expectedPortalId)
                    }
                }
                runCatching {
                    col.whereEqualTo("googleUid", effectiveGoogleUid).get().await().documents
                        .filter { it.id != docRef.id && (it.getString("appMode") ?: AppOperatingMode.KREDIT.name) == oppositeMode.name }
                        .forEach { candidateOppositeIds.add(it.id) }
                }
            }
            val lookupEmails = linkedSetOf<String>().apply {
                if (effectiveGoogleEmail.isNotBlank()) add(effectiveGoogleEmail)
                if (previousGoogleEmail.isNotBlank()) add(previousGoogleEmail)
            }
            lookupEmails.forEach { lookupEmail ->
                runCatching {
                    col.whereEqualTo("googleEmail", lookupEmail).get().await().documents
                        .filter { it.id != docRef.id && (it.getString("appMode") ?: AppOperatingMode.KREDIT.name) == oppositeMode.name }
                        .forEach { candidateOppositeIds.add(it.id) }
                }
            }
            if (candidateOppositeIds.isEmpty() && cleanKtp.length >= 8) {
                runCatching {
                    col.whereEqualTo("ktpNumber", cleanKtp).get().await().documents
                        .filter { it.id != docRef.id && (it.getString("appMode") ?: AppOperatingMode.KREDIT.name) == oppositeMode.name }
                        .forEach { candidateOppositeIds.add(it.id) }
                }
            }

            if (candidateOppositeIds.isNotEmpty()) {
                val syncUpdates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "ktpNumber" to cleanKtp,
                    "phone" to cleanPhone,
                    "address" to cleanAddr,
                    "notes" to cleanNotes,
                    "facePhotoBase64" to safeFace,
                    "ktpPhotoBase64" to safeKtp,
                    "signatureBase64" to safeSig,
                    "googleEmail" to effectiveGoogleEmail,
                    "creditLimitRupiah" to effectiveLimit,
                    "onlinePortalEnabled" to effectivePortalEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (effectiveRegion.isNotEmpty()) {
                    syncUpdates["regionCode"] = effectiveRegion
                }
                if (effectiveGoogleUid.isNotBlank()) {
                    syncUpdates["googleUid"] = effectiveGoogleUid
                }
                candidateOppositeIds.forEach { oppositeId ->
                    runCatching {
                        col.document(oppositeId).update(syncUpdates).awaitOfflineSafe()
                    }
                }
            } else if (effectiveGoogleEmail.isNotBlank()) {
                // Tahap 8: Email Portal Online filled -> automatically create counterpart record in opposite mode
                val oppositeRef = col.document()
                runCatching {
                    oppositeRef.set(
                        mapOf(
                            "userId" to workspaceId,
                            "ownerAccountId" to ownerAccountId.take(128),
                            "appMode" to oppositeMode.name,
                            "regionCode" to effectiveRegion,
                            "name" to cleanName,
                            "ktpNumber" to cleanKtp,
                            "phone" to cleanPhone,
                            "address" to cleanAddr,
                            "notes" to cleanNotes,
                            "facePhotoBase64" to safeFace,
                            "ktpPhotoBase64" to safeKtp,
                            "signatureBase64" to safeSig,
                            "googleEmail" to effectiveGoogleEmail,
                            "googleUid" to effectiveGoogleUid,
                            "creditLimitRupiah" to effectiveLimit,
                            "onlinePortalEnabled" to effectivePortalEnabled,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).awaitOfflineSafe()
                }
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomer(workspaceId: String, customerId: String): Result<Unit> {
        val path = "users/$workspaceId/customers/$customerId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank() && customerId.isNotBlank())
            val wsRef = db.collection("users").document(workspaceId)
            val customersCol = wsRef.collection("customers")
            val targetRef = customersCol.document(customerId)
            val existingSnap = runCatching { targetRef.get().await() }.getOrNull()
            val existingGoogleUid = existingSnap?.getString("googleUid").orEmpty().trim()
            val existingGoogleEmail = existingSnap?.getString("googleEmail").orEmpty().trim().lowercase()
            val existingKtpNumber = FormatUtils.normalizeKtp(existingSnap?.getString("ktpNumber").orEmpty())

            // Collect ALL linked customer doc IDs across KREDIT & HUTANG_PIUTANG and emails
            val allCustomerIds = linkedSetOf(customerId)
            val allEmails = linkedSetOf<String>()
            if (existingGoogleEmail.isNotBlank()) allEmails.add(existingGoogleEmail)

            if (existingGoogleUid.isNotBlank()) {
                runCatching {
                    customersCol.whereEqualTo("googleUid", existingGoogleUid).get().await()
                        .documents.forEach { doc ->
                            allCustomerIds.add(doc.id)
                            doc.getString("googleEmail").orEmpty().trim().lowercase()
                                .takeIf { it.isNotBlank() }?.let { allEmails.add(it) }
                        }
                }
            }
            if (existingGoogleEmail.isNotBlank()) {
                runCatching {
                    customersCol.whereEqualTo("googleEmail", existingGoogleEmail).get().await()
                        .documents.forEach { doc -> allCustomerIds.add(doc.id) }
                }
            }
            if (existingKtpNumber.length >= 8) {
                runCatching {
                    customersCol.whereEqualTo("ktpNumber", existingKtpNumber).get().await()
                        .documents.forEach { doc ->
                            allCustomerIds.add(doc.id)
                            doc.getString("googleEmail").orEmpty().trim().lowercase()
                                .takeIf { it.isNotBlank() }?.let { allEmails.add(it) }
                        }
                }
            }

            // 1. Delete primary customer doc + ALL sibling KREDIT / HUTANG_PIUTANG customer docs
            targetRef.delete().awaitOfflineSafe()
            allCustomerIds.filter { it != customerId }.forEach { siblingId ->
                runCatching {
                    customersCol.document(siblingId).delete().awaitOfflineSafe()
                }
            }

            // 2. Delete ALL credit & loan contracts linked to this customer
            val creditsCol = wsRef.collection("credits")
            val creditIdsToDelete = linkedSetOf<String>()
            allCustomerIds.forEach { cid ->
                runCatching {
                    creditsCol.whereEqualTo("customerId", cid).get().await()
                        .documents.forEach { creditIdsToDelete.add(it.id) }
                }
            }
            allEmails.forEach { email ->
                runCatching {
                    creditsCol.whereEqualTo("customerGoogleEmail", email).get().await()
                        .documents.forEach { creditIdsToDelete.add(it.id) }
                }
            }
            creditIdsToDelete.forEach { creditId ->
                runCatching { creditsCol.document(creditId).delete().awaitOfflineSafe() }
            }

            // 3. Delete ALL payment / cashflow history linked to this customer or deleted contracts
            val paymentsCol = wsRef.collection("payments")
            val paymentIdsToDelete = linkedSetOf<String>()
            allCustomerIds.forEach { cid ->
                runCatching {
                    paymentsCol.whereEqualTo("customerId", cid).get().await()
                        .documents.forEach { paymentIdsToDelete.add(it.id) }
                }
            }
            creditIdsToDelete.forEach { creditId ->
                runCatching {
                    paymentsCol.whereEqualTo("creditId", creditId).get().await()
                        .documents.forEach { paymentIdsToDelete.add(it.id) }
                }
            }
            allEmails.forEach { email ->
                runCatching {
                    paymentsCol.whereEqualTo("customerGoogleEmail", email).get().await()
                        .documents.forEach { paymentIdsToDelete.add(it.id) }
                }
            }
            paymentIdsToDelete.forEach { paymentId ->
                runCatching { paymentsCol.document(paymentId).delete().awaitOfflineSafe() }
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(
        workspaceId: String,
        ownerAccountId: String,
        productId: String?,
        name: String,
        category: String,
        cashPrice: Long,
        creditMarginPercent: Double,
        defaultCreditPrice: Long,
        stock: Long,
        photoBase64: String = "",
        appMode: AppOperatingMode = AppOperatingMode.KREDIT,
        regionCode: String = ""
    ): Result<String> {
        val path = "users/$workspaceId/products"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank())
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) {
                if (appMode == AppOperatingMode.HUTANG_PIUTANG) "Nama paket pinjaman wajib diisi."
                else "Nama barang wajib diisi."
            }
            require(cashPrice >= 0L && defaultCreditPrice >= 0L && stock >= 0L) { "Nominal tidak valid." }
            val safePct = creditMarginPercent.coerceIn(0.0, 1000.0)
            val safePhoto = photoBase64.take(250_000)
            val safeRegion = RegionCatalog.normalizeCode(regionCode)
            val col = db.collection("users").document(workspaceId).collection("products")
            val docRef = if (productId.isNullOrBlank()) col.document() else col.document(productId)
            if (productId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to workspaceId,
                        "ownerAccountId" to ownerAccountId.take(128),
                        "appMode" to appMode.name,
                        "regionCode" to safeRegion,
                        "name" to cleanName,
                        "category" to category.trim().ifEmpty { "Umum" }.take(60),
                        "cashPrice" to cashPrice,
                        "creditMarginPercent" to safePct,
                        "defaultCreditPrice" to defaultCreditPrice,
                        "stock" to stock,
                        "photoBase64" to safePhoto,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitOfflineSafe()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "category" to category.trim().ifEmpty { "Umum" }.take(60),
                    "cashPrice" to cashPrice,
                    "creditMarginPercent" to safePct,
                    "defaultCreditPrice" to defaultCreditPrice,
                    "stock" to stock,
                    "photoBase64" to safePhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (regionCode.isNotEmpty()) {
                    updates["regionCode"] = safeRegion
                }
                docRef.update(updates).awaitOfflineSafe()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(workspaceId: String, productId: String): Result<Unit> {
        val path = "users/$workspaceId/products/$productId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank() && productId.isNotBlank())
            db.collection("users").document(workspaceId).collection("products").document(productId).delete().awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createCreditContract(
        userId: String,
        ownerAccountId: String,
        customer: Customer,
        customerKtpNumber: String,
        product: ProductItem,
        totalPrice: Long,
        downPayment: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        startDateMillis: Long,
        dpMethod: PaymentMethod = PaymentMethod.TUNAI,
        firstDueDateMillis: Long? = null,
        finalDueDateMillis: Long? = null,
        customInstallmentAmount: Long? = null,
        handoverPhotoBase64: String = "",
        agreementTemplateId: String = "FIDUSIA_KUHPERDATA",
        agreementText: String = "",
        customerSignatureBase64: String = "",
        firstPartySignatureBase64: String = "",
        witness1Name: String = "",
        witness1SignatureBase64: String = "",
        witness2Name: String = "",
        witness2SignatureBase64: String = "",
        assignedCollectorId: String = "",
        recordedByAccountId: String = "",
        actorNameOverride: String = "",
        contractType: ContractType = ContractType.KREDIT,
        appMode: AppOperatingMode = if (contractType == ContractType.HUTANG) AppOperatingMode.HUTANG_PIUTANG else AppOperatingMode.KREDIT,
        regionCode: String = ""
    ): Result<CreatedCreditResult> {
        val path = "users/$userId/credits"
        return try {
            val actorUid = requireSignedInUid()
            val actorName = currentActorName(actorNameOverride)
            require(userId.isNotBlank())
            val effectiveAppMode = if (contractType == ContractType.HUTANG) AppOperatingMode.HUTANG_PIUTANG else appMode
            val isHutang = contractType == ContractType.HUTANG || effectiveAppMode == AppOperatingMode.HUTANG_PIUTANG
            val effectiveContractType = if (isHutang) ContractType.HUTANG else ContractType.KREDIT
            val cleanKtp = FormatUtils.normalizeKtp(customerKtpNumber).take(32)
            require(cleanKtp.length >= 8) {
                if (isHutang) "Nomor KTP wajib diisi untuk pengajuan hutang."
                else "Nomor KTP wajib diisi untuk pengajuan kredit."
            }
            require(totalPrice > 0L) {
                if (isHutang) "Nominal hutang harus lebih dari Rp 0."
                else "Harga kredit harus lebih dari Rp 0."
            }
            require(downPayment in 0L..totalPrice) {
                if (isHutang) "Potongan / bayar awal tidak boleh melebihi total hutang."
                else "Uang muka tidak boleh melebihi harga kredit."
            }
            require(totalInstallments in 1L..3650L) { "Tenor cicilan harus antara 1 s/d 3650." }

            val principal = (totalPrice - downPayment).coerceAtLeast(0L)
            val autoInstallment = if (principal == 0L) 1L else kotlin.math.ceil(principal.toDouble() / totalInstallments.toDouble()).toLong()
            val installmentAmount = when {
                principal == 0L -> 1L
                customInstallmentAmount != null && customInstallmentAmount > 0L ->
                    customInstallmentAmount.coerceAtMost(principal)
                else -> autoInstallment
            }
            val status = if (principal == 0L) CreditStatus.PAID_OFF else CreditStatus.ACTIVE
            val firstDueMillis = (firstDueDateMillis?.takeIf { it > 0L }
                ?: computeNextDueDateMillis(startDateMillis, frequency, 1))
            val resolvedFinalDueMillis = (finalDueDateMillis?.takeIf { it > 0L }
                ?: computeDefaultFinalDueDateMillis(firstDueMillis, frequency, totalInstallments))
            val cleanAgreement = agreementText.trim().take(6000)
            val safeSignature = customerSignatureBase64.take(120_000)
            val safeFirstSig = firstPartySignatureBase64.take(120_000)
            val safeW1Sig = witness1SignatureBase64.take(120_000)
            val safeW2Sig = witness2SignatureBase64.take(120_000)
            val safeHandover = handoverPhotoBase64.take(250_000)
            val signedAt = if (safeSignature.isNotBlank()) System.currentTimeMillis() else 0L

            val userRef = db.collection("users").document(userId)
            val creditRef = userRef.collection("credits").document()
            val batch = db.batch()

            val safeRegion = RegionCatalog.normalizeCode(regionCode.ifBlank { customer.regionCode })
            val cleanCustomerEmail = customer.googleEmail.trim().lowercase().take(120)
            val cleanCustomerUid = customer.googleUid.trim().take(128)

            batch.set(
                creditRef,
                mapOf(
                    "userId" to userId,
                    "ownerAccountId" to ownerAccountId.take(128),
                    "assignedCollectorId" to assignedCollectorId.take(128),
                    "customerId" to customer.id,
                    "customerName" to customer.name.take(80),
                    "customerPhone" to customer.phone.take(30),
                    "customerKtpNumber" to cleanKtp,
                    "customerGoogleEmail" to cleanCustomerEmail,
                    "customerGoogleUid" to cleanCustomerUid,
                    "productId" to product.id,
                    "productName" to product.name.take(100),
                    "contractType" to effectiveContractType.name,
                    "appMode" to effectiveAppMode.name,
                    "regionCode" to safeRegion,
                    "totalPrice" to totalPrice,
                    "downPayment" to downPayment,
                    "principalFinanced" to principal,
                    "frequency" to frequency.name,
                    "totalInstallments" to totalInstallments,
                    "installmentAmount" to installmentAmount,
                    "paidInstallments" to 0L,
                    "paidInstallmentsAmount" to 0L,
                    "remainingBalance" to principal,
                    "startDateMillis" to startDateMillis,
                    "nextDueDateMillis" to firstDueMillis,
                    "finalDueDateMillis" to resolvedFinalDueMillis,
                    "status" to status.name,
                    "handoverPhotoBase64" to safeHandover,
                    "agreementTemplateId" to agreementTemplateId.take(60),
                    "agreementText" to cleanAgreement,
                    "customerSignatureBase64" to safeSignature,
                    "firstPartySignatureBase64" to safeFirstSig,
                    "witness1Name" to witness1Name.trim().take(80),
                    "witness1SignatureBase64" to safeW1Sig,
                    "witness2Name" to witness2Name.trim().take(80),
                    "witness2SignatureBase64" to safeW2Sig,
                    "agreementSignedAtMillis" to signedAt,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (!isHutang && product.id != ContractType.HUTANG_SYNTHETIC_PRODUCT_ID && product.stock > 0L) {
                val productRef = userRef.collection("products").document(product.id)
                batch.update(
                    productRef,
                    mapOf(
                        "stock" to (product.stock - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            var dpReceipt: CashflowEntry? = null
            if (downPayment > 0L) {
                val paymentRef = userRef.collection("payments").document()
                val receiptNo = FormatUtils.generateReceiptNumber(if (isHutang) "HP" else "DP")
                val paidAt = System.currentTimeMillis()
                val dpNote = if (isHutang) {
                    "Potongan / Bayar Awal ${product.name}".take(200)
                } else {
                    "Uang Muka (DP) ${product.name}".take(200)
                }
                batch.set(
                    paymentRef,
                    mapOf(
                        "userId" to userId,
                        "ownerAccountId" to ownerAccountId.take(128),
                        "appMode" to effectiveAppMode.name,
                        "regionCode" to safeRegion,
                        "receiptNumber" to receiptNo,
                        "entryType" to EntryType.DOWN_PAYMENT.name,
                        "direction" to CashDirection.IN.name,
                        "creditId" to creditRef.id,
                        "customerId" to customer.id,
                        "customerName" to customer.name.take(80),
                        "customerGoogleEmail" to cleanCustomerEmail,
                        "customerGoogleUid" to cleanCustomerUid,
                        "productName" to product.name.take(100),
                        "installmentNumber" to 0L,
                        "totalInstallments" to totalInstallments,
                        "amount" to downPayment,
                        "remainingAfterPayment" to principal,
                        "paymentMethod" to dpMethod.name,
                        "notes" to dpNote,
                        "paidAtMillis" to paidAt,
                        "nextDueDateMillis" to if (principal > 0L) firstDueMillis else 0L,
                        "finalDueDateMillis" to resolvedFinalDueMillis,
                        "recordedByUid" to actorUid,
                        "recordedByAccountId" to recordedByAccountId.take(128),
                        "recordedByName" to actorName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                dpReceipt = CashflowEntry(
                    id = paymentRef.id,
                    userId = userId,
                    ownerAccountId = ownerAccountId,
                    appMode = effectiveAppMode.name,
                    regionCode = safeRegion,
                    receiptNumber = receiptNo,
                    entryType = EntryType.DOWN_PAYMENT.name,
                    direction = CashDirection.IN.name,
                    creditId = creditRef.id,
                    customerId = customer.id,
                    customerName = customer.name,
                    customerGoogleEmail = cleanCustomerEmail,
                    customerGoogleUid = cleanCustomerUid,
                    productName = product.name,
                    installmentNumber = 0L,
                    totalInstallments = totalInstallments,
                    amount = downPayment,
                    remainingAfterPayment = principal,
                    paymentMethod = dpMethod.name,
                    notes = dpNote,
                    paidAtMillis = paidAt,
                    nextDueDateMillis = if (principal > 0L) firstDueMillis else 0L,
                    finalDueDateMillis = resolvedFinalDueMillis,
                    recordedByUid = actorUid,
                    recordedByAccountId = recordedByAccountId,
                    recordedByName = actorName
                )
            }

            batch.commit().awaitOfflineSafe()

            val createdContract = CreditContract(
                id = creditRef.id,
                userId = userId,
                ownerAccountId = ownerAccountId,
                assignedCollectorId = assignedCollectorId,
                customerId = customer.id,
                customerName = customer.name,
                customerPhone = customer.phone,
                customerKtpNumber = cleanKtp,
                customerGoogleEmail = cleanCustomerEmail,
                customerGoogleUid = cleanCustomerUid,
                productId = product.id,
                productName = product.name,
                contractType = effectiveContractType.name,
                appMode = effectiveAppMode.name,
                regionCode = safeRegion,
                totalPrice = totalPrice,
                downPayment = downPayment,
                principalFinanced = principal,
                frequency = frequency.name,
                totalInstallments = totalInstallments,
                installmentAmount = installmentAmount,
                paidInstallments = 0L,
                paidInstallmentsAmount = 0L,
                remainingBalance = principal,
                startDateMillis = startDateMillis,
                nextDueDateMillis = firstDueMillis,
                finalDueDateMillis = resolvedFinalDueMillis,
                status = status.name,
                handoverPhotoBase64 = safeHandover,
                agreementTemplateId = agreementTemplateId,
                agreementText = cleanAgreement,
                customerSignatureBase64 = safeSignature,
                firstPartySignatureBase64 = safeFirstSig,
                witness1Name = witness1Name.trim(),
                witness1SignatureBase64 = safeW1Sig,
                witness2Name = witness2Name.trim(),
                witness2SignatureBase64 = safeW2Sig,
                agreementSignedAtMillis = signedAt
            )
            Result.success(CreatedCreditResult(createdContract, dpReceipt))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordInstallmentPayment(
        userId: String,
        ownerAccountId: String,
        credit: CreditContract,
        amountPaid: Long,
        paymentMethod: PaymentMethod,
        notes: String,
        recordedByAccountId: String = "",
        actorNameOverride: String = ""
    ): Result<CashflowEntry> {
        val path = "users/$userId/credits/${credit.id}"
        return try {
            val actorUid = requireSignedInUid()
            val actorName = currentActorName(actorNameOverride)
            require(userId.isNotBlank())
            require(credit.statusEnum() != CreditStatus.PAID_OFF) { "Kredit ini sudah lunas." }
            require(amountPaid > 0L) { "Nominal pembayaran harus lebih dari Rp 0." }

            val effectiveAmount = amountPaid.coerceAtMost(credit.remainingBalance.coerceAtLeast(1L))
            val newPaidAmount = credit.paidInstallmentsAmount + effectiveAmount
            val newRemaining = (credit.remainingBalance - effectiveAmount).coerceAtLeast(0L)
            val newPaidCount = (credit.paidInstallments + 1L).coerceAtMost(credit.totalInstallments)
            val newStatus = if (newRemaining == 0L) CreditStatus.PAID_OFF else CreditStatus.ACTIVE
            val nextDue = if (newStatus == CreditStatus.PAID_OFF) {
                credit.nextDueDateMillis
            } else {
                val baseDue = maxOf(credit.nextDueDateMillis, System.currentTimeMillis() - 86400000L)
                computeNextDueDateMillis(baseDue, credit.frequencyEnum(), 1)
            }

            val userRef = db.collection("users").document(userId)
            val creditRef = userRef.collection("credits").document(credit.id)
            val paymentRef = userRef.collection("payments").document()
            val creditMode = credit.appModeEnum()
            val isHutang = credit.isHutang() || creditMode == AppOperatingMode.HUTANG_PIUTANG
            val receiptNo = FormatUtils.generateReceiptNumber(if (isHutang) "HP" else "KW")
            val paidAt = System.currentTimeMillis()
            val cleanNotes = notes.trim().take(200)
            val resolvedFinalDue = credit.effectiveFinalDueDateMillis()
            val effectiveOwner = credit.ownerAccountId.ifBlank { ownerAccountId }
            val effectiveRegion = RegionCatalog.normalizeCode(credit.regionCode)

            val batch = db.batch()
            batch.update(
                creditRef,
                mapOf(
                    "paidInstallments" to newPaidCount,
                    "paidInstallmentsAmount" to newPaidAmount,
                    "remainingBalance" to newRemaining,
                    "nextDueDateMillis" to nextDue,
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                paymentRef,
                mapOf(
                    "userId" to userId,
                    "ownerAccountId" to effectiveOwner.take(128),
                    "appMode" to creditMode.name,
                    "regionCode" to effectiveRegion,
                    "receiptNumber" to receiptNo,
                    "entryType" to EntryType.INSTALLMENT.name,
                    "direction" to CashDirection.IN.name,
                    "creditId" to credit.id,
                    "customerId" to credit.customerId,
                    "customerName" to credit.customerName.take(80),
                    "customerGoogleEmail" to credit.customerGoogleEmail.trim().lowercase().take(120),
                    "customerGoogleUid" to credit.customerGoogleUid.trim().take(128),
                    "productName" to credit.productName.take(100),
                    "installmentNumber" to newPaidCount,
                    "totalInstallments" to credit.totalInstallments,
                    "amount" to effectiveAmount,
                    "remainingAfterPayment" to newRemaining,
                    "paymentMethod" to paymentMethod.name,
                    "notes" to cleanNotes,
                    "paidAtMillis" to paidAt,
                    "nextDueDateMillis" to if (newRemaining > 0L) nextDue else 0L,
                    "finalDueDateMillis" to resolvedFinalDue,
                    "recordedByUid" to actorUid,
                    "recordedByAccountId" to recordedByAccountId.take(128),
                    "recordedByName" to actorName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().awaitOfflineSafe()

            Result.success(
                CashflowEntry(
                    id = paymentRef.id,
                    userId = userId,
                    ownerAccountId = effectiveOwner,
                    appMode = creditMode.name,
                    regionCode = effectiveRegion,
                    receiptNumber = receiptNo,
                    entryType = EntryType.INSTALLMENT.name,
                    direction = CashDirection.IN.name,
                    creditId = credit.id,
                    customerId = credit.customerId,
                    customerName = credit.customerName,
                    customerGoogleEmail = credit.customerGoogleEmail.trim().lowercase(),
                    customerGoogleUid = credit.customerGoogleUid.trim(),
                    productName = credit.productName,
                    installmentNumber = newPaidCount,
                    totalInstallments = credit.totalInstallments,
                    amount = effectiveAmount,
                    remainingAfterPayment = newRemaining,
                    paymentMethod = paymentMethod.name,
                    notes = cleanNotes,
                    paidAtMillis = paidAt,
                    nextDueDateMillis = if (newRemaining > 0L) nextDue else 0L,
                    finalDueDateMillis = resolvedFinalDue,
                    recordedByUid = actorUid,
                    recordedByAccountId = recordedByAccountId,
                    recordedByName = actorName
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelInstallmentPayment(
        userId: String,
        credit: CreditContract,
        payment: CashflowEntry
    ): Result<Unit> {
        val path = "users/$userId/payments/${payment.id}"
        return try {
            requireSignedInUid()
            require(userId.isNotBlank() && credit.id.isNotBlank() && payment.id.isNotBlank())
            require(payment.entryTypeEnum() == EntryType.INSTALLMENT) {
                "Hanya transaksi cicilan kredit yang dapat dibatalkan melalui fitur ini."
            }
            val newPaidCount = (credit.paidInstallments - 1L).coerceAtLeast(0L)
            val newPaidAmount = (credit.paidInstallmentsAmount - payment.amount).coerceAtLeast(0L)
            val newRemaining = (credit.remainingBalance + payment.amount).coerceAtMost(credit.principalFinanced)
            val newStatus = if (newRemaining > 0L) CreditStatus.ACTIVE else CreditStatus.PAID_OFF
            val revertedDue = if (credit.nextDueDateMillis > 0L) {
                computeNextDueDateMillis(credit.nextDueDateMillis, credit.frequencyEnum(), -1)
                    .coerceAtLeast(credit.startDateMillis)
            } else {
                credit.startDateMillis
            }

            val userRef = db.collection("users").document(userId)
            val batch = db.batch()
            batch.update(
                userRef.collection("credits").document(credit.id),
                mapOf(
                    "paidInstallments" to newPaidCount,
                    "paidInstallmentsAmount" to newPaidAmount,
                    "remainingBalance" to newRemaining,
                    "nextDueDateMillis" to revertedDue,
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(userRef.collection("payments").document(payment.id))
            batch.commit().awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordGeneralCashflow(
        userId: String,
        ownerAccountId: String,
        entryType: EntryType,
        title: String,
        amount: Long,
        paymentMethod: PaymentMethod,
        notes: String,
        paidAtMillis: Long = System.currentTimeMillis(),
        recordedByAccountId: String = "",
        actorNameOverride: String = "",
        appMode: AppOperatingMode = AppOperatingMode.KREDIT,
        regionCode: String = ""
    ): Result<CashflowEntry> {
        val path = "users/$userId/payments"
        return try {
            val actorUid = requireSignedInUid()
            val actorName = currentActorName(actorNameOverride)
            require(userId.isNotBlank())
            require(amount > 0L) { "Nominal harus lebih dari Rp 0." }
            val direction = if (entryType == EntryType.EXPENSE) CashDirection.OUT else CashDirection.IN
            val prefix = if (direction == CashDirection.OUT) "KL" else "MS"
            val receiptNo = FormatUtils.generateReceiptNumber(prefix)
            val cleanTitle = title.trim().ifEmpty { entryType.labelId }.take(100)
            val cleanNotes = notes.trim().take(200)
            val safeRegion = RegionCatalog.normalizeCode(regionCode)
            val docRef = db.collection("users").document(userId).collection("payments").document()

            docRef.set(
                mapOf(
                    "userId" to userId,
                    "ownerAccountId" to ownerAccountId.take(128),
                    "appMode" to appMode.name,
                    "regionCode" to safeRegion,
                    "receiptNumber" to receiptNo,
                    "entryType" to entryType.name,
                    "direction" to direction.name,
                    "creditId" to "",
                    "customerId" to "",
                    "customerName" to "",
                    "productName" to cleanTitle,
                    "installmentNumber" to 0L,
                    "totalInstallments" to 0L,
                    "amount" to amount,
                    "remainingAfterPayment" to 0L,
                    "paymentMethod" to paymentMethod.name,
                    "notes" to cleanNotes,
                    "paidAtMillis" to paidAtMillis,
                    "recordedByUid" to actorUid,
                    "recordedByAccountId" to recordedByAccountId.take(128),
                    "recordedByName" to actorName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitOfflineSafe()

            Result.success(
                CashflowEntry(
                    id = docRef.id,
                    userId = userId,
                    ownerAccountId = ownerAccountId,
                    appMode = appMode.name,
                    regionCode = safeRegion,
                    receiptNumber = receiptNo,
                    entryType = entryType.name,
                    direction = direction.name,
                    productName = cleanTitle,
                    amount = amount,
                    paymentMethod = paymentMethod.name,
                    notes = cleanNotes,
                    paidAtMillis = paidAtMillis,
                    recordedByUid = actorUid,
                    recordedByAccountId = recordedByAccountId,
                    recordedByName = actorName
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDailyRemittance(
        workspaceId: String,
        ownerAccountId: String,
        appMode: AppOperatingMode,
        regionCode: String,
        senderAccountId: String,
        senderName: String,
        senderRole: WorkspaceRole,
        remittanceDateMillis: Long,
        expectedCollectionAmount: Long,
        amountSubmitted: Long,
        paymentMethod: PaymentMethod,
        notes: String,
        proofPhotoBase64: String = ""
    ): Result<DailyRemittance> {
        val path = "users/$workspaceId/dailyRemittances"
        return try {
            val actorUid = requireSignedInUid()
            require(workspaceId.isNotBlank())
            require(senderRole == WorkspaceRole.USER || senderRole == WorkspaceRole.COLEKTOR) {
                "Setoran harian hanya dikirim oleh User atau Kolektor."
            }
            require(senderAccountId.isNotBlank()) { "Identitas pengirim setoran tidak valid." }
            require(amountSubmitted > 0L) { "Nominal setoran harus lebih dari Rp 0." }
            val safeExpected = expectedCollectionAmount.coerceAtLeast(0L)
            val diff = amountSubmitted - safeExpected
            val cleanSenderName = senderName.trim().ifEmpty { senderRole.labelId }.take(80)
            val cleanNotes = notes.trim().take(300)
            val safeProof = proofPhotoBase64.take(300_000)
            val safeRegionCode = RegionCatalog.normalizeCode(regionCode)
            val nowMillis = System.currentTimeMillis()
            val safeRemitDate = if (remittanceDateMillis > 0L) remittanceDateMillis else nowMillis

            val docRef = db.collection("users").document(workspaceId)
                .collection("dailyRemittances").document()
            docRef.set(
                mapOf(
                    "userId" to workspaceId,
                    "ownerAccountId" to ownerAccountId.take(128),
                    "appMode" to appMode.name,
                    "regionCode" to safeRegionCode,
                    "senderAccountId" to senderAccountId.take(128),
                    "senderName" to cleanSenderName,
                    "senderRole" to senderRole.name,
                    "remittanceDateMillis" to safeRemitDate,
                    "submittedAtMillis" to nowMillis,
                    "expectedCollectionAmount" to safeExpected,
                    "amountSubmitted" to amountSubmitted,
                    "differenceAmount" to diff,
                    "paymentMethod" to paymentMethod.name,
                    "notes" to cleanNotes,
                    "proofPhotoBase64" to safeProof,
                    "status" to RemittanceStatus.PENDING.name,
                    "verifiedByName" to "",
                    "verifiedAtMillis" to 0L,
                    "rejectionNote" to "",
                    "recordedByUid" to actorUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitOfflineSafe()

            Result.success(
                DailyRemittance(
                    id = docRef.id,
                    userId = workspaceId,
                    ownerAccountId = ownerAccountId,
                    appMode = appMode.name,
                    regionCode = safeRegionCode,
                    senderAccountId = senderAccountId,
                    senderName = cleanSenderName,
                    senderRole = senderRole.name,
                    remittanceDateMillis = safeRemitDate,
                    submittedAtMillis = nowMillis,
                    expectedCollectionAmount = safeExpected,
                    amountSubmitted = amountSubmitted,
                    differenceAmount = diff,
                    paymentMethod = paymentMethod.name,
                    notes = cleanNotes,
                    proofPhotoBase64 = safeProof,
                    status = RemittanceStatus.PENDING.name,
                    recordedByUid = actorUid
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewDailyRemittance(
        workspaceId: String,
        remittanceId: String,
        approve: Boolean,
        reviewerName: String,
        rejectionNote: String = ""
    ): Result<Unit> {
        val path = "users/$workspaceId/dailyRemittances/$remittanceId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank() && remittanceId.isNotBlank())
            val status = if (approve) RemittanceStatus.VERIFIED else RemittanceStatus.REJECTED
            val cleanReviewer = reviewerName.trim().ifEmpty { "Super User" }.take(80)
            val cleanRejectNote = if (approve) "" else rejectionNote.trim().take(300)
            db.collection("users").document(workspaceId)
                .collection("dailyRemittances").document(remittanceId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "verifiedByName" to cleanReviewer,
                        "verifiedAtMillis" to System.currentTimeMillis(),
                        "rejectionNote" to cleanRejectNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyRemittance(workspaceId: String, remittanceId: String): Result<Unit> {
        val path = "users/$workspaceId/dailyRemittances/$remittanceId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank() && remittanceId.isNotBlank())
            db.collection("users").document(workspaceId)
                .collection("dailyRemittances").document(remittanceId)
                .delete().awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Batch-updates multi-region `allowedRegionCodes` (and primary `regionCode`) on Staff Accounts.
     */
    suspend fun updateStaffAllowedRegions(
        workspaceId: String,
        staffAllowedRegionsById: Map<String, List<String>>
    ): Result<Int> {
        val path = "users/$workspaceId/staffAccounts"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank())
            val entries = staffAllowedRegionsById.entries
                .filter { it.key.isNotBlank() }
                .map { (staffId, rawList) ->
                    val normalized = RegionCatalog.normalizeCodeList(rawList)
                    staffId to normalized
                }
            if (entries.isEmpty()) return Result.success(0)
            val staffCol = db.collection("users").document(workspaceId).collection("staffAccounts")
            entries.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (staffId, normalized) ->
                    batch.update(
                        staffCol.document(staffId),
                        mapOf(
                            "regionCode" to normalized.firstOrNull().orEmpty(),
                            "allowedRegionCodes" to normalized,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().awaitOfflineSafe()
            }
            Result.success(entries.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Batch-assigns selected Staff Accounts, Customers, Products, Credits, Payments, and Remittances to a target regionCode.
     */
    suspend fun assignRecordsToRegion(
        workspaceId: String,
        regionCode: String,
        staffAccountIds: List<String> = emptyList(),
        customerIds: List<String> = emptyList(),
        productIds: List<String> = emptyList(),
        creditIds: List<String> = emptyList(),
        paymentIds: List<String> = emptyList(),
        remittanceIds: List<String> = emptyList()
    ): Result<Int> {
        val path = "users/$workspaceId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank())
            val safeRegionCode = RegionCatalog.normalizeCode(regionCode)
            val userRef = db.collection("users").document(workspaceId)
            val cleanStaffIds = staffAccountIds.distinct().filter { it.isNotBlank() }
            val recordRefs = buildList {
                customerIds.distinct().filter { it.isNotBlank() }.forEach {
                    add(userRef.collection("customers").document(it))
                }
                productIds.distinct().filter { it.isNotBlank() }.forEach {
                    add(userRef.collection("products").document(it))
                }
                creditIds.distinct().filter { it.isNotBlank() }.forEach {
                    add(userRef.collection("credits").document(it))
                }
                paymentIds.distinct().filter { it.isNotBlank() }.forEach {
                    add(userRef.collection("payments").document(it))
                }
                remittanceIds.distinct().filter { it.isNotBlank() }.forEach {
                    add(userRef.collection("dailyRemittances").document(it))
                }
            }
            if (cleanStaffIds.isEmpty() && recordRefs.isEmpty()) return Result.success(0)

            if (cleanStaffIds.isNotEmpty()) {
                val staffRegionsList = if (safeRegionCode.isNotEmpty()) listOf(safeRegionCode) else emptyList()
                val staffUpdateMap = mapOf(
                    "regionCode" to safeRegionCode,
                    "allowedRegionCodes" to staffRegionsList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                cleanStaffIds.chunked(350).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { staffId ->
                        batch.update(userRef.collection("staffAccounts").document(staffId), staffUpdateMap)
                    }
                    batch.commit().awaitOfflineSafe()
                }
            }

            if (recordRefs.isNotEmpty()) {
                val updateMap = mapOf(
                    "regionCode" to safeRegionCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                recordRefs.chunked(350).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { ref -> batch.update(ref, updateMap) }
                    batch.commit().awaitOfflineSafe()
                }
            }
            Result.success(cleanStaffIds.size + recordRefs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Creates or updates a custom Wilayah (RegionItem) for the workspace.
     * Automatically materializes default Wilayah 1..4 on the first Super User mutation so edits/deletions persist.
     */
    suspend fun saveCustomRegion(
        workspaceId: String,
        editingRegion: RegionItem?,
        name: String,
        shortLabel: String,
        description: String,
        colorIndex: Int,
        existingStoredRegions: List<RegionItem>,
        customRegionsInitialized: Boolean
    ): Result<RegionItem> {
        val path = "users/$workspaceId/regions"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank())
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Nama wilayah wajib diisi." }
            val cleanShort = shortLabel.trim().ifBlank { RegionCatalog.suggestShortLabel(cleanName) }.take(16)
            val cleanDesc = description.trim().take(200)
            val safeColor = colorIndex.coerceIn(0, 7)

            val userRef = db.collection("users").document(workspaceId)
            val regionsCol = userRef.collection("regions")
            val shouldMaterializeDefaults = !customRegionsInitialized && existingStoredRegions.isEmpty()
            val effectiveRegions = RegionCatalog.resolveRegions(existingStoredRegions, customRegionsInitialized)
            val batch = db.batch()

            val resultItem: RegionItem
            if (editingRegion == null) {
                val existingCodes = effectiveRegions.map { it.effectiveCode() }.toSet()
                val newCode = RegionCatalog.generateCodeFromName(cleanName, existingCodes)
                val nextSortOrder = ((effectiveRegions.maxOfOrNull { it.sortOrder } ?: -1) + 1).coerceIn(0, 9999)

                if (shouldMaterializeDefaults) {
                    RegionCatalog.defaultRegions.forEach { def ->
                        val defCode = def.effectiveCode()
                        batch.set(
                            regionsCol.document(defCode),
                            mapOf(
                                "userId" to workspaceId,
                                "code" to defCode,
                                "name" to def.name,
                                "shortLabel" to def.shortLabel,
                                "description" to def.description,
                                "colorIndex" to def.colorIndex.coerceIn(0, 7),
                                "sortOrder" to def.sortOrder.coerceIn(0, 9999),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                if (!customRegionsInitialized) {
                    batch.update(
                        userRef,
                        mapOf(
                            "customRegionsInitialized" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                batch.set(
                    regionsCol.document(newCode),
                    mapOf(
                        "userId" to workspaceId,
                        "code" to newCode,
                        "name" to cleanName,
                        "shortLabel" to cleanShort,
                        "description" to cleanDesc,
                        "colorIndex" to safeColor,
                        "sortOrder" to nextSortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                resultItem = RegionItem(
                    id = newCode,
                    userId = workspaceId,
                    code = newCode,
                    name = cleanName,
                    shortLabel = cleanShort,
                    description = cleanDesc,
                    colorIndex = safeColor,
                    sortOrder = nextSortOrder
                )
            } else {
                val targetCode = editingRegion.effectiveCode()
                require(targetCode.isNotEmpty()) { "Kode wilayah tidak valid." }
                val targetDocId = editingRegion.id.ifBlank { targetCode }
                val targetSortOrder = editingRegion.sortOrder.coerceIn(0, 9999)

                if (shouldMaterializeDefaults) {
                    RegionCatalog.defaultRegions.forEach { def ->
                        val defCode = def.effectiveCode()
                        val isEdited = defCode.equals(targetCode, ignoreCase = true)
                        batch.set(
                            regionsCol.document(defCode),
                            mapOf(
                                "userId" to workspaceId,
                                "code" to defCode,
                                "name" to if (isEdited) cleanName else def.name,
                                "shortLabel" to if (isEdited) cleanShort else def.shortLabel,
                                "description" to if (isEdited) cleanDesc else def.description,
                                "colorIndex" to if (isEdited) safeColor else def.colorIndex.coerceIn(0, 7),
                                "sortOrder" to if (isEdited) targetSortOrder else def.sortOrder.coerceIn(0, 9999),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.update(
                        userRef,
                        mapOf(
                            "customRegionsInitialized" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val existsInFirestore = existingStoredRegions.any {
                        it.id == targetDocId || it.effectiveCode().equals(targetCode, ignoreCase = true)
                    }
                    if (existsInFirestore) {
                        batch.update(
                            regionsCol.document(targetDocId),
                            mapOf(
                                "name" to cleanName,
                                "shortLabel" to cleanShort,
                                "description" to cleanDesc,
                                "colorIndex" to safeColor,
                                "sortOrder" to targetSortOrder,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        batch.set(
                            regionsCol.document(targetCode),
                            mapOf(
                                "userId" to workspaceId,
                                "code" to targetCode,
                                "name" to cleanName,
                                "shortLabel" to cleanShort,
                                "description" to cleanDesc,
                                "colorIndex" to safeColor,
                                "sortOrder" to targetSortOrder,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (!customRegionsInitialized) {
                        batch.update(
                            userRef,
                            mapOf(
                                "customRegionsInitialized" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                resultItem = editingRegion.copy(
                    id = targetDocId,
                    userId = workspaceId,
                    code = targetCode,
                    name = cleanName,
                    shortLabel = cleanShort,
                    description = cleanDesc,
                    colorIndex = safeColor,
                    sortOrder = targetSortOrder
                )
            }

            batch.commit().awaitOfflineSafe()
            Result.success(resultItem)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Deletes a custom Wilayah (RegionItem) and safely reassigns all linked staff accounts and records
     * to either Belum Diatur ("") or another target region code.
     */
    suspend fun deleteCustomRegion(
        workspaceId: String,
        region: RegionItem,
        reassignToRegionCode: String,
        existingStoredRegions: List<RegionItem>,
        customRegionsInitialized: Boolean,
        affectedStaffAccountIds: List<String> = emptyList(),
        affectedCustomerIds: List<String> = emptyList(),
        affectedProductIds: List<String> = emptyList(),
        affectedCreditIds: List<String> = emptyList(),
        affectedPaymentIds: List<String> = emptyList(),
        affectedRemittanceIds: List<String> = emptyList()
    ): Result<Int> {
        val targetCode = region.effectiveCode()
        val path = "users/$workspaceId/regions/$targetCode"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank() && targetCode.isNotEmpty())
            val safeReassign = RegionCatalog.normalizeCode(reassignToRegionCode)
                .takeUnless { it.equals(targetCode, ignoreCase = true) }
                ?: RegionCatalog.UNASSIGNED_CODE

            val userRef = db.collection("users").document(workspaceId)
            val regionsCol = userRef.collection("regions")
            val shouldMaterializeDefaults = !customRegionsInitialized && existingStoredRegions.isEmpty()

            val regionBatch = db.batch()
            if (shouldMaterializeDefaults) {
                RegionCatalog.defaultRegions
                    .filterNot { it.effectiveCode().equals(targetCode, ignoreCase = true) }
                    .forEach { def ->
                        val defCode = def.effectiveCode()
                        regionBatch.set(
                            regionsCol.document(defCode),
                            mapOf(
                                "userId" to workspaceId,
                                "code" to defCode,
                                "name" to def.name,
                                "shortLabel" to def.shortLabel,
                                "description" to def.description,
                                "colorIndex" to def.colorIndex.coerceIn(0, 7),
                                "sortOrder" to def.sortOrder.coerceIn(0, 9999),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                regionBatch.update(
                    userRef,
                    mapOf(
                        "customRegionsInitialized" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val docId = region.id.ifBlank { targetCode }
                regionBatch.delete(regionsCol.document(docId))
                if (!customRegionsInitialized) {
                    regionBatch.update(
                        userRef,
                        mapOf(
                            "customRegionsInitialized" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            regionBatch.commit().awaitOfflineSafe()

            val migratedCount = assignRecordsToRegion(
                workspaceId = workspaceId,
                regionCode = safeReassign,
                staffAccountIds = affectedStaffAccountIds,
                customerIds = affectedCustomerIds,
                productIds = affectedProductIds,
                creditIds = affectedCreditIds,
                paymentIds = affectedPaymentIds,
                remittanceIds = affectedRemittanceIds
            ).getOrThrow()

            Result.success(migratedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCreditAgreement(
        userId: String,
        creditId: String,
        agreementText: String,
        customerSignatureBase64: String? = null,
        firstPartySignatureBase64: String? = null,
        witness1Name: String? = null,
        witness1SignatureBase64: String? = null,
        witness2Name: String? = null,
        witness2SignatureBase64: String? = null
    ): Result<Unit> {
        val path = "users/$userId/credits/$creditId"
        return try {
            requireSignedInUid()
            require(userId.isNotBlank() && creditId.isNotBlank())
            val updates = mutableMapOf<String, Any>(
                "agreementText" to agreementText.trim().take(6000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (customerSignatureBase64 != null) {
                val safeSig = customerSignatureBase64.take(120_000)
                updates["customerSignatureBase64"] = safeSig
                updates["agreementSignedAtMillis"] = if (safeSig.isNotBlank()) System.currentTimeMillis() else 0L
            }
            if (firstPartySignatureBase64 != null) {
                updates["firstPartySignatureBase64"] = firstPartySignatureBase64.take(120_000)
            }
            if (witness1Name != null) {
                updates["witness1Name"] = witness1Name.trim().take(80)
            }
            if (witness1SignatureBase64 != null) {
                updates["witness1SignatureBase64"] = witness1SignatureBase64.take(120_000)
            }
            if (witness2Name != null) {
                updates["witness2Name"] = witness2Name.trim().take(80)
            }
            if (witness2SignatureBase64 != null) {
                updates["witness2SignatureBase64"] = witness2SignatureBase64.take(120_000)
            }
            db.collection("users").document(userId).collection("credits").document(creditId)
                .update(updates)
                .awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Updates workspace-level region division policy controls (EXCLUSIVELY Super User).
     */
    suspend fun updateRegionPolicySettings(
        workspaceId: String,
        defaultRegionCodeForNewData: String,
        kolektorFollowsParentRegion: Boolean,
        allowSharedUnassignedProducts: Boolean,
        strictRegionIsolation: Boolean
    ): Result<Unit> {
        val path = "users/$workspaceId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank())
            val safeDefaultRegion = RegionCatalog.normalizeCode(defaultRegionCodeForNewData)
            db.collection("users").document(workspaceId)
                .update(
                    mapOf(
                        "defaultRegionCodeForNewData" to safeDefaultRegion,
                        "kolektorFollowsParentRegion" to kolektorFollowsParentRegion,
                        "allowSharedUnassignedProducts" to allowSharedUnassignedProducts,
                        "strictRegionIsolation" to strictRegionIsolation,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Updates financial, schedule, contact, collector, and region details of an existing credit/debt contract.
     * Enforced strictly for SUPER_USER in ViewModel and Firestore security rules.
     */
    suspend fun updateCreditDetail(
        userId: String,
        credit: CreditContract,
        productName: String,
        customerPhone: String,
        customerKtpNumber: String,
        totalPrice: Long,
        downPayment: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        customInstallmentAmount: Long?,
        nextDueDateMillis: Long,
        finalDueDateMillis: Long,
        regionCode: String,
        assignedCollectorId: String
    ): Result<Unit> {
        val path = "users/$userId/credits/${credit.id}"
        return try {
            requireSignedInUid()
            require(userId.isNotBlank() && credit.id.isNotBlank())
            val cleanProductName = productName.trim().take(100)
            require(cleanProductName.isNotEmpty()) { "Nama barang / keterangan wajib diisi." }
            val safeTotal = totalPrice.coerceAtLeast(1L)
            val safeDp = downPayment.coerceIn(0L, safeTotal)
            val newPrincipal = (safeTotal - safeDp).coerceAtLeast(0L)
            val safeTenor = totalInstallments.coerceIn(1L, 3650L)
            val autoInstallment = if (newPrincipal <= 0L) {
                1L
            } else {
                kotlin.math.ceil(newPrincipal.toDouble() / safeTenor.toDouble())
                    .toLong()
                    .coerceAtLeast(1L)
            }
            val safeInstallment = (customInstallmentAmount?.takeIf { it > 0L } ?: autoInstallment)
                .coerceAtLeast(1L)
            val newRemaining = (newPrincipal - credit.paidInstallmentsAmount).coerceAtLeast(0L)
            val newStatus = if (newRemaining <= 0L) CreditStatus.PAID_OFF.name else CreditStatus.ACTIVE.name
            val safeNextDue = if (newStatus == CreditStatus.PAID_OFF.name) 0L else nextDueDateMillis.coerceAtLeast(0L)
            val safeFinalDue = finalDueDateMillis.coerceAtLeast(0L)
            val safeRegion = RegionCatalog.normalizeCode(regionCode)

            val updates = mapOf<String, Any>(
                "productName" to cleanProductName,
                "customerPhone" to customerPhone.trim().take(30),
                "customerKtpNumber" to FormatUtils.normalizeKtp(customerKtpNumber).take(32),
                "totalPrice" to safeTotal,
                "downPayment" to safeDp,
                "principalFinanced" to newPrincipal,
                "frequency" to frequency.name,
                "totalInstallments" to safeTenor,
                "installmentAmount" to safeInstallment,
                "remainingBalance" to newRemaining,
                "nextDueDateMillis" to safeNextDue,
                "finalDueDateMillis" to safeFinalDue,
                "status" to newStatus,
                "regionCode" to safeRegion,
                "assignedCollectorId" to assignedCollectorId.trim().take(128),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId).collection("credits").document(credit.id)
                .update(updates)
                .awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Merapikan metadata teks kontrak kredit (nama pelanggan, HP, NIK, nama barang, nama saksi)
     * tanpa mengubah nominal cicilan, saldo, atau jadwal jatuh tempo.
     */
    suspend fun cleanCreditContractMetadata(
        userId: String,
        credit: CreditContract,
        customerName: String,
        customerPhone: String,
        customerKtpNumber: String,
        productName: String,
        witness1Name: String,
        witness2Name: String
    ): Result<Unit> {
        val path = "users/$userId/credits/${credit.id}"
        return try {
            requireSignedInUid()
            require(userId.isNotBlank() && credit.id.isNotBlank())
            val safeCustomerName = customerName.trim().take(80).ifBlank { credit.customerName }
            val safeProductName = productName.trim().take(100).ifBlank { credit.productName }
            val updates = mapOf<String, Any>(
                "customerName" to safeCustomerName,
                "customerPhone" to customerPhone.trim().take(30),
                "customerKtpNumber" to FormatUtils.normalizeKtp(customerKtpNumber).take(32),
                "productName" to safeProductName,
                "witness1Name" to witness1Name.trim().take(80),
                "witness2Name" to witness2Name.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId).collection("credits").document(credit.id)
                .update(updates)
                .awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCredit(userId: String, creditId: String): Result<Unit> {
        val path = "users/$userId/credits/$creditId"
        return try {
            requireSignedInUid()
            require(userId.isNotBlank() && creditId.isNotBlank())
            db.collection("users").document(userId).collection("credits").document(creditId).delete().awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePayment(userId: String, paymentId: String): Result<Unit> {
        val path = "users/$userId/payments/$paymentId"
        return try {
            requireSignedInUid()
            require(userId.isNotBlank() && paymentId.isNotBlank())
            db.collection("users").document(userId).collection("payments").document(paymentId).delete().awaitOfflineSafe()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun serializeBackupJson(
        profile: UserProfile?,
        customers: List<Customer>,
        products: List<ProductItem>,
        credits: List<CreditContract>,
        payments: List<CashflowEntry>,
        staffAccounts: List<StaffAccount> = emptyList(),
        workspaceId: String = ""
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", 3)
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("workspaceId", workspaceId.ifBlank { profile?.userId.orEmpty() })
        root.put("storeName", profile?.storeName ?: "BukuKredit")
        root.put("storePhone", profile?.storePhone ?: "")
        root.put("storeAddress", profile?.storeAddress ?: "")
        root.put("storeLogoBase64", profile?.storeLogoBase64 ?: "")
        root.put("receiptFooterNote", profile?.receiptFooterNote ?: "")
        root.put("agreementTemplate", profile?.agreementTemplate ?: "")
        root.put("firstPartySignatureBase64", profile?.firstPartySignatureBase64 ?: "")
        root.put("defaultWitness1Name", profile?.defaultWitness1Name ?: "")
        root.put("defaultWitness1SignatureBase64", profile?.defaultWitness1SignatureBase64 ?: "")
        root.put("defaultWitness2Name", profile?.defaultWitness2Name ?: "")
        root.put("defaultWitness2SignatureBase64", profile?.defaultWitness2SignatureBase64 ?: "")
        root.put(
            "recordCounts",
            JSONObject().apply {
                put("customers", customers.size)
                put("products", products.size)
                put("credits", credits.size)
                put("payments", payments.size)
                put("staffAccounts", staffAccounts.size)
            }
        )

        val custArr = JSONArray()
        customers.forEach { c ->
            custArr.put(JSONObject().apply {
                put("id", c.id)
                put("ownerAccountId", c.ownerAccountId)
                put("appMode", c.appModeEnum().name)
                put("regionCode", RegionCatalog.normalizeCode(c.regionCode))
                put("name", c.name)
                put("ktpNumber", c.ktpNumber)
                put("phone", c.phone)
                put("address", c.address)
                put("notes", c.notes)
                put("facePhotoBase64", c.facePhotoBase64)
                put("ktpPhotoBase64", c.ktpPhotoBase64)
                put("signatureBase64", c.signatureBase64)
            })
        }
        root.put("customers", custArr)

        val prodArr = JSONArray()
        products.forEach { p ->
            prodArr.put(JSONObject().apply {
                put("id", p.id)
                put("ownerAccountId", p.ownerAccountId)
                put("appMode", p.appModeEnum().name)
                put("regionCode", RegionCatalog.normalizeCode(p.regionCode))
                put("name", p.name)
                put("category", p.category)
                put("cashPrice", p.cashPrice)
                put("creditMarginPercent", p.creditMarginPercent)
                put("defaultCreditPrice", p.defaultCreditPrice)
                put("stock", p.stock)
                put("photoBase64", p.photoBase64)
            })
        }
        root.put("products", prodArr)

        val credArr = JSONArray()
        credits.forEach { cr ->
            credArr.put(JSONObject().apply {
                put("id", cr.id)
                put("ownerAccountId", cr.ownerAccountId)
                put("assignedCollectorId", cr.assignedCollectorId)
                put("customerId", cr.customerId)
                put("customerName", cr.customerName)
                put("customerPhone", cr.customerPhone)
                put("customerKtpNumber", cr.customerKtpNumber)
                put("productId", cr.productId)
                put("productName", cr.productName)
                put("contractType", cr.contractTypeEnum().name)
                put("appMode", cr.appModeEnum().name)
                put("regionCode", RegionCatalog.normalizeCode(cr.regionCode))
                put("totalPrice", cr.totalPrice)
                put("downPayment", cr.downPayment)
                put("principalFinanced", cr.principalFinanced)
                put("frequency", cr.frequency)
                put("totalInstallments", cr.totalInstallments)
                put("installmentAmount", cr.installmentAmount)
                put("paidInstallments", cr.paidInstallments)
                put("paidInstallmentsAmount", cr.paidInstallmentsAmount)
                put("remainingBalance", cr.remainingBalance)
                put("startDateMillis", cr.startDateMillis)
                put("nextDueDateMillis", cr.nextDueDateMillis)
                put("finalDueDateMillis", cr.effectiveFinalDueDateMillis())
                put("status", cr.status)
                put("handoverPhotoBase64", cr.handoverPhotoBase64)
                put("agreementTemplateId", cr.agreementTemplateId)
                put("agreementText", cr.agreementText)
                put("customerSignatureBase64", cr.customerSignatureBase64)
                put("firstPartySignatureBase64", cr.firstPartySignatureBase64)
                put("witness1Name", cr.witness1Name)
                put("witness1SignatureBase64", cr.witness1SignatureBase64)
                put("witness2Name", cr.witness2Name)
                put("witness2SignatureBase64", cr.witness2SignatureBase64)
                put("agreementSignedAtMillis", cr.agreementSignedAtMillis)
            })
        }
        root.put("credits", credArr)

        val payArr = JSONArray()
        payments.forEach { py ->
            payArr.put(JSONObject().apply {
                put("id", py.id)
                put("ownerAccountId", py.ownerAccountId)
                put("appMode", py.appModeEnum().name)
                put("regionCode", RegionCatalog.normalizeCode(py.regionCode))
                put("recordedByUid", py.recordedByUid)
                put("recordedByAccountId", py.recordedByAccountId)
                put("recordedByName", py.recordedByName)
                put("receiptNumber", py.receiptNumber)
                put("entryType", py.entryType)
                put("direction", py.direction)
                put("creditId", py.creditId)
                put("customerId", py.customerId)
                put("customerName", py.customerName)
                put("productName", py.productName)
                put("installmentNumber", py.installmentNumber)
                put("totalInstallments", py.totalInstallments)
                put("amount", py.amount)
                put("remainingAfterPayment", py.remainingAfterPayment)
                put("paymentMethod", py.paymentMethod)
                put("notes", py.notes)
                put("paidAtMillis", py.paidAtMillis)
                put("nextDueDateMillis", py.nextDueDateMillis)
                put("finalDueDateMillis", py.finalDueDateMillis)
            })
        }
        root.put("payments", payArr)

        val staffArr = JSONArray()
        staffAccounts.forEach { st ->
            staffArr.put(JSONObject().apply {
                put("id", st.id)
                put("username", st.username)
                put("passwordHash", st.passwordHash)
                put("displayName", st.displayName)
                put("role", st.role)
                put("parentAccountId", st.parentAccountId)
                put("phone", st.phone)
                put("ktpNumber", st.ktpNumber)
                put("address", st.address)
                put("facePhotoBase64", st.facePhotoBase64)
                put("ktpPhotoBase64", st.ktpPhotoBase64)
                put("active", st.active)
                put("canCreateCustomer", st.canCreateCustomer)
                put("canEditCustomer", st.canEditCustomer)
                put("canCreateProduct", st.canCreateProduct)
                put("canCreateCredit", st.canCreateCredit)
                put("canEditAgreement", st.canEditAgreement)
                put("canCancelPayment", st.canCancelPayment)
                put("canViewReports", st.canViewReports)
                put("canExportBackup", st.canExportBackup)
                put("canAddCollector", st.canAddCollector)
                put("allowedAppMode", st.allowedAppModeEnum().name)
                val normalizedAllowed = st.effectiveAllowedRegionCodes()
                put("regionCode", normalizedAllowed.firstOrNull().orEmpty())
                put("allowedRegionCodes", JSONArray(normalizedAllowed))
            })
        }
        root.put("staffAccounts", staffArr)
        return root.toString(2)
    }

    suspend fun restoreFromBackupJson(userId: String, jsonText: String): Result<Int> {
        val path = "users/$userId"
        return try {
            requireSignedInUid()
            require(userId.isNotBlank())
            val root = JSONObject(jsonText)
            val userRef = db.collection("users").document(userId)

            val pendingOps = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

            val custArr = root.optJSONArray("customers") ?: JSONArray()
            for (i in 0 until custArr.length()) {
                val obj = custArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) } ?: continue
                pendingOps.add(
                    userRef.collection("customers").document(id) to mapOf(
                        "userId" to userId,
                        "ownerAccountId" to obj.optString("ownerAccountId", "").take(128),
                        "appMode" to AppOperatingMode.fromRaw(obj.optString("appMode", AppOperatingMode.KREDIT.name)).name,
                        "regionCode" to RegionCatalog.normalizeCode(obj.optString("regionCode", "")),
                        "name" to obj.optString("name", "Pelanggan").ifBlank { "Pelanggan" }.take(80),
                        "ktpNumber" to obj.optString("ktpNumber", "").take(32),
                        "phone" to obj.optString("phone", "").take(30),
                        "address" to obj.optString("address", "").take(200),
                        "notes" to obj.optString("notes", "").take(200),
                        "facePhotoBase64" to obj.optString("facePhotoBase64", "").take(250_000),
                        "ktpPhotoBase64" to obj.optString("ktpPhotoBase64", "").take(300_000),
                        "signatureBase64" to obj.optString("signatureBase64", "").take(120_000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val prodArr = root.optJSONArray("products") ?: JSONArray()
            for (i in 0 until prodArr.length()) {
                val obj = prodArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) } ?: continue
                pendingOps.add(
                    userRef.collection("products").document(id) to mapOf(
                        "userId" to userId,
                        "ownerAccountId" to obj.optString("ownerAccountId", "").take(128),
                        "appMode" to AppOperatingMode.fromRaw(obj.optString("appMode", AppOperatingMode.KREDIT.name)).name,
                        "regionCode" to RegionCatalog.normalizeCode(obj.optString("regionCode", "")),
                        "name" to obj.optString("name", "Barang").ifBlank { "Barang" }.take(100),
                        "category" to obj.optString("category", "Umum").take(60),
                        "cashPrice" to obj.optLong("cashPrice", 0L).coerceAtLeast(0L),
                        "creditMarginPercent" to obj.optDouble("creditMarginPercent", 20.0).coerceIn(0.0, 1000.0),
                        "defaultCreditPrice" to obj.optLong("defaultCreditPrice", 0L).coerceAtLeast(0L),
                        "stock" to obj.optLong("stock", 0L).coerceAtLeast(0L),
                        "photoBase64" to obj.optString("photoBase64", "").take(250_000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val credArr = root.optJSONArray("credits") ?: JSONArray()
            for (i in 0 until credArr.length()) {
                val obj = credArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) } ?: continue
                val totalPrice = obj.optLong("totalPrice", 1L).coerceAtLeast(1L)
                val dp = obj.optLong("downPayment", 0L).coerceIn(0L, totalPrice)
                val restoredType = ContractType.fromRaw(obj.optString("contractType", ContractType.KREDIT.name))
                val restoredModeRaw = obj.optString("appMode", "")
                val restoredMode = if (restoredModeRaw.isNotBlank()) {
                    AppOperatingMode.fromRaw(restoredModeRaw)
                } else if (restoredType == ContractType.HUTANG) {
                    AppOperatingMode.HUTANG_PIUTANG
                } else {
                    AppOperatingMode.KREDIT
                }
                pendingOps.add(
                    userRef.collection("credits").document(id) to mapOf(
                        "userId" to userId,
                        "ownerAccountId" to obj.optString("ownerAccountId", "").take(128),
                        "assignedCollectorId" to obj.optString("assignedCollectorId", "").take(128),
                        "customerId" to obj.optString("customerId", "unknown").ifBlank { "unknown" }.take(128),
                        "customerName" to obj.optString("customerName", "Pelanggan").ifBlank { "Pelanggan" }.take(80),
                        "customerPhone" to obj.optString("customerPhone", "").take(30),
                        "customerKtpNumber" to obj.optString("customerKtpNumber", "").take(32),
                        "productId" to obj.optString("productId", "unknown").ifBlank { "unknown" }.take(128),
                        "productName" to obj.optString("productName", "Barang").ifBlank { "Barang" }.take(100),
                        "contractType" to restoredType.name,
                        "appMode" to restoredMode.name,
                        "regionCode" to RegionCatalog.normalizeCode(obj.optString("regionCode", "")),
                        "totalPrice" to totalPrice,
                        "downPayment" to dp,
                        "principalFinanced" to obj.optLong("principalFinanced", totalPrice - dp).coerceAtLeast(0L),
                        "frequency" to InstallmentFrequency.fromRaw(obj.optString("frequency")).name,
                        "totalInstallments" to obj.optLong("totalInstallments", 1L).coerceIn(1L, 3650L),
                        "installmentAmount" to obj.optLong("installmentAmount", 1L).coerceAtLeast(1L),
                        "paidInstallments" to obj.optLong("paidInstallments", 0L).coerceAtLeast(0L),
                        "paidInstallmentsAmount" to obj.optLong("paidInstallmentsAmount", 0L).coerceAtLeast(0L),
                        "remainingBalance" to obj.optLong("remainingBalance", 0L).coerceAtLeast(0L),
                        "startDateMillis" to obj.optLong("startDateMillis", System.currentTimeMillis()).coerceAtLeast(1L),
                        "nextDueDateMillis" to obj.optLong("nextDueDateMillis", 0L).coerceAtLeast(0L),
                        "finalDueDateMillis" to obj.optLong("finalDueDateMillis", 0L).coerceAtLeast(0L),
                        "status" to CreditStatus.fromRaw(obj.optString("status")).name,
                        "handoverPhotoBase64" to obj.optString("handoverPhotoBase64", "").take(250_000),
                        "agreementTemplateId" to obj.optString("agreementTemplateId", "FIDUSIA_KUHPERDATA").take(60),
                        "agreementText" to obj.optString("agreementText", "").take(6000),
                        "customerSignatureBase64" to obj.optString("customerSignatureBase64", "").take(120_000),
                        "firstPartySignatureBase64" to obj.optString("firstPartySignatureBase64", "").take(120_000),
                        "witness1Name" to obj.optString("witness1Name", "").take(80),
                        "witness1SignatureBase64" to obj.optString("witness1SignatureBase64", "").take(120_000),
                        "witness2Name" to obj.optString("witness2Name", "").take(80),
                        "witness2SignatureBase64" to obj.optString("witness2SignatureBase64", "").take(120_000),
                        "agreementSignedAtMillis" to obj.optLong("agreementSignedAtMillis", 0L).coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val payArr = root.optJSONArray("payments") ?: JSONArray()
            for (i in 0 until payArr.length()) {
                val obj = payArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) } ?: continue
                pendingOps.add(
                    userRef.collection("payments").document(id) to mapOf(
                        "userId" to userId,
                        "ownerAccountId" to obj.optString("ownerAccountId", "").take(128),
                        "appMode" to AppOperatingMode.fromRaw(obj.optString("appMode", AppOperatingMode.KREDIT.name)).name,
                        "regionCode" to RegionCatalog.normalizeCode(obj.optString("regionCode", "")),
                        "recordedByUid" to obj.optString("recordedByUid", "").take(128),
                        "recordedByAccountId" to obj.optString("recordedByAccountId", "").take(128),
                        "recordedByName" to obj.optString("recordedByName", "").take(80),
                        "receiptNumber" to obj.optString("receiptNumber", FormatUtils.generateReceiptNumber()).take(40),
                        "entryType" to EntryType.fromRaw(obj.optString("entryType")).name,
                        "direction" to CashDirection.fromRaw(obj.optString("direction")).name,
                        "creditId" to obj.optString("creditId", "").take(128),
                        "customerId" to obj.optString("customerId", "").take(128),
                        "customerName" to obj.optString("customerName", "").take(80),
                        "productName" to obj.optString("productName", "").take(100),
                        "installmentNumber" to obj.optLong("installmentNumber", 0L).coerceAtLeast(0L),
                        "totalInstallments" to obj.optLong("totalInstallments", 0L).coerceAtLeast(0L),
                        "amount" to obj.optLong("amount", 1L).coerceAtLeast(1L),
                        "remainingAfterPayment" to obj.optLong("remainingAfterPayment", 0L).coerceAtLeast(0L),
                        "paymentMethod" to PaymentMethod.fromRaw(obj.optString("paymentMethod")).name,
                        "notes" to obj.optString("notes", "").take(200),
                        "paidAtMillis" to obj.optLong("paidAtMillis", System.currentTimeMillis()).coerceAtLeast(1L),
                        "nextDueDateMillis" to obj.optLong("nextDueDateMillis", 0L).coerceAtLeast(0L),
                        "finalDueDateMillis" to obj.optLong("finalDueDateMillis", 0L).coerceAtLeast(0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val staffArr = root.optJSONArray("staffAccounts") ?: JSONArray()
            for (i in 0 until staffArr.length()) {
                val obj = staffArr.getJSONObject(i)
                val id = obj.optString("id").takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) } ?: continue
                val username = obj.optString("username", "").trim().take(80)
                val passwordHash = obj.optString("passwordHash", "").trim().take(128)
                if (username.isBlank() || passwordHash.isBlank()) continue
                pendingOps.add(
                    userRef.collection("staffAccounts").document(id) to mapOf(
                        "userId" to userId,
                        "username" to username,
                        "passwordHash" to passwordHash,
                        "displayName" to obj.optString("displayName", username).ifBlank { username }.take(80),
                        "role" to WorkspaceRole.fromRaw(obj.optString("role")).name,
                        "parentAccountId" to obj.optString("parentAccountId", StaffAuthConstants.SUPER_USER_ACCOUNT_ID).take(128),
                        "phone" to obj.optString("phone", "").take(30),
                        "ktpNumber" to obj.optString("ktpNumber", "").take(32),
                        "address" to obj.optString("address", "").take(200),
                        "facePhotoBase64" to obj.optString("facePhotoBase64", "").take(250_000),
                        "ktpPhotoBase64" to obj.optString("ktpPhotoBase64", "").take(300_000),
                        "active" to obj.optBoolean("active", true),
                        "canCreateCustomer" to obj.optBoolean("canCreateCustomer", true),
                        "canEditCustomer" to obj.optBoolean("canEditCustomer", true),
                        "canCreateProduct" to obj.optBoolean("canCreateProduct", true),
                        "canCreateCredit" to obj.optBoolean("canCreateCredit", true),
                        "canEditAgreement" to obj.optBoolean("canEditAgreement", true),
                        "canCancelPayment" to obj.optBoolean("canCancelPayment", false),
                        "canViewReports" to obj.optBoolean("canViewReports", true),
                        "canExportBackup" to obj.optBoolean("canExportBackup", false),
                        "canAddCollector" to obj.optBoolean("canAddCollector", true),
                        "allowedAppMode" to StaffAllowedAppMode.fromRaw(obj.optString("allowedAppMode", StaffAllowedAppMode.KREDIT.name)).name,
                        "regionCode" to run {
                            val rawList = mutableListOf<String>()
                            val arr = obj.optJSONArray("allowedRegionCodes")
                            if (arr != null) {
                                for (idx in 0 until arr.length()) {
                                    rawList.add(arr.optString(idx, ""))
                                }
                            }
                            RegionCatalog.normalizeCodeList(rawList, obj.optString("regionCode", "")).firstOrNull().orEmpty()
                        },
                        "allowedRegionCodes" to run {
                            val rawList = mutableListOf<String>()
                            val arr = obj.optJSONArray("allowedRegionCodes")
                            if (arr != null) {
                                for (idx in 0 until arr.length()) {
                                    rawList.add(arr.optString(idx, ""))
                                }
                            }
                            RegionCatalog.normalizeCodeList(rawList, obj.optString("regionCode", ""))
                        },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Restore store profile metadata if present
            val profileUpdates = mutableMapOf<String, Any>()
            root.optString("storeName", "").take(80).takeIf { it.isNotBlank() }?.let {
                profileUpdates["storeName"] = it
            }
            root.optString("storePhone", "").take(30).takeIf { it.isNotBlank() }?.let {
                profileUpdates["storePhone"] = it
            }
            root.optString("storeAddress", "").take(200).takeIf { it.isNotBlank() }?.let {
                profileUpdates["storeAddress"] = it
            }
            root.optString("receiptFooterNote", "").take(300).takeIf { it.isNotBlank() }?.let {
                profileUpdates["receiptFooterNote"] = it
            }
            root.optString("agreementTemplate", "").take(6000).takeIf { it.isNotBlank() }?.let {
                profileUpdates["agreementTemplate"] = it
            }
            root.optString("storeLogoBase64", "").take(250_000).takeIf { it.isNotBlank() }?.let {
                profileUpdates["storeLogoBase64"] = it
            }
            root.optString("firstPartySignatureBase64", "").take(120_000).takeIf { it.isNotBlank() }?.let {
                profileUpdates["firstPartySignatureBase64"] = it
            }
            root.optString("defaultWitness1Name", "").take(80).takeIf { it.isNotBlank() }?.let {
                profileUpdates["defaultWitness1Name"] = it
            }
            root.optString("defaultWitness1SignatureBase64", "").take(120_000).takeIf { it.isNotBlank() }?.let {
                profileUpdates["defaultWitness1SignatureBase64"] = it
            }
            root.optString("defaultWitness2Name", "").take(80).takeIf { it.isNotBlank() }?.let {
                profileUpdates["defaultWitness2Name"] = it
            }
            root.optString("defaultWitness2SignatureBase64", "").take(120_000).takeIf { it.isNotBlank() }?.let {
                profileUpdates["defaultWitness2SignatureBase64"] = it
            }
            if (profileUpdates.isNotEmpty()) {
                profileUpdates["updatedAt"] = FieldValue.serverTimestamp()
                userRef.update(profileUpdates).awaitOfflineSafe()
            }

            // Commit in safe chunks of 350 to stay well below Firestore's 500-write batch limit
            pendingOps.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) ->
                    batch.set(ref, payload)
                }
                batch.commit().awaitOfflineSafe()
            }

            Result.success(pendingOps.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
