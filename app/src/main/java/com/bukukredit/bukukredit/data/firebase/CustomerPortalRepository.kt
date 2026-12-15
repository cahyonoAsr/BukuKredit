package com.bukukredit.bukukredit.data.firebase

import android.content.Context
import com.bukukredit.bukukredit.data.model.AppOperatingMode
import com.bukukredit.bukukredit.data.model.CashflowEntry
import com.bukukredit.bukukredit.data.model.ContractType
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.Customer
import com.bukukredit.bukukredit.data.model.CustomerPortalAccount
import com.bukukredit.bukukredit.data.model.CustomerPortalStatus
import com.bukukredit.bukukredit.data.model.CustomerProfileChangeRequest
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InstallmentFrequency
import com.bukukredit.bukukredit.data.model.OnlineApplicationStatus
import com.bukukredit.bukukredit.data.model.OnlineCreditApplication
import com.bukukredit.bukukredit.data.model.OnlineStoreCodeUtils
import com.bukukredit.bukukredit.data.model.OnlineStoreDirectoryEntry
import com.bukukredit.bukukredit.data.model.PaymentMethod
import com.bukukredit.bukukredit.data.model.ProductItem
import com.bukukredit.bukukredit.data.model.ProfileChangeRequestStatus
import com.bukukredit.bukukredit.data.model.RegionCatalog
import com.bukukredit.bukukredit.data.model.RegionItem
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.UserProfile
import com.bukukredit.bukukredit.data.preferences.CalculatorRatePreferences
import com.bukukredit.bukukredit.ui.screens.CreditAgreementHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.ceil

data class LinkedCustomersSnapshot(
    val customers: List<Customer> = emptyList(),
    val isServerConfirmed: Boolean = false
)

class CustomerPortalRepository(
    context: Context,
    private val db: FirebaseFirestore = FirestoreProvider.getDatabase(context),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireSignedInUid(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw FirebaseFirestoreException(
                "Sesi Google tidak aktif. Silakan masuk kembali.",
                FirebaseFirestoreException.Code.UNAUTHENTICATED
            )
        }
        return uid
    }

    private fun currentVerifiedEmailLower(): String =
        auth.currentUser?.email.orEmpty().trim().lowercase()

    private fun shouldReportListenerError(expectedUid: String): Boolean {
        val liveUid = auth.currentUser?.uid
        return !liveUid.isNullOrBlank() && liveUid == expectedUid
    }

    private fun attachSignOutCanceller(
        expectedUid: String,
        onSignedOut: () -> Unit
    ): FirebaseAuth.AuthStateListener {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser?.uid != expectedUid) {
                onSignedOut()
            }
        }
        auth.addAuthStateListener(listener)
        return listener
    }

    fun observePublishedStores(): Flow<List<OnlineStoreDirectoryEntry>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (actorUid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "onlineStoreDirectory"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("onlineStoreDirectory")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { doc -> doc.toObject(OnlineStoreDirectoryEntry::class.java, estimate) }
                    ?.filter { it.acceptingOnlineApplications }
                    ?.sortedBy { it.storeName.lowercase() }
                    .orEmpty()
                trySend(list)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    fun observeOwnStoreDirectory(workspaceId: String): Flow<OnlineStoreDirectoryEntry?> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (workspaceId.isBlank() || actorUid.isNullOrBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val path = "onlineStoreDirectory/$workspaceId"
        LocalFirstDeltaSyncEngine.getCachedStoreDirectory(workspaceId)?.let { cached ->
            trySend(cached)
        }
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("onlineStoreDirectory").document(workspaceId)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.GET, path)
                    }
                    // Do not emit null on transient error so active store code never reverts to default
                    return@addSnapshotListener
                }
                val entry = if (snap != null && snap.exists()) {
                    snap.toObject(OnlineStoreDirectoryEntry::class.java, estimate)
                } else null
                if (entry != null) {
                    LocalFirstDeltaSyncEngine.putCachedStoreDirectory(workspaceId, entry)
                    trySend(entry)
                } else if (snap != null && !snap.metadata.isFromCache) {
                    trySend(null)
                }
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    suspend fun saveStoreDirectorySettings(
        workspaceId: String,
        storeCode: String,
        storeName: String,
        storePhone: String,
        storeAddress: String,
        storeDescription: String,
        storeLogoBase64: String,
        acceptingOnlineApplications: Boolean,
        allowCreditOnline: Boolean,
        allowLoanOnline: Boolean,
        defaultCustomerLimitRupiah: Long,
        maxTenorInstallments: Long,
        loanAdminMarginPercent: Double,
        agreementNote: String,
        calculatorRates: CalculatorRatePreferences = CalculatorRatePreferences()
    ): Result<OnlineStoreDirectoryEntry> {
        val path = "onlineStoreDirectory/$workspaceId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank())
            val cleanCode = OnlineStoreCodeUtils.normalizeCode(storeCode)
                .ifBlank { OnlineStoreCodeUtils.generateDefaultCode(storeName, workspaceId) }
            require(cleanCode.length >= 3) { "Kode toko minimal 3 karakter (huruf/angka)." }
            val cleanName = storeName.trim().ifBlank { "Toko BukuKredit" }.take(80)
            val cleanPhone = storePhone.trim().take(30)
            val cleanAddress = storeAddress.trim().take(200)
            val cleanDesc = storeDescription.trim().take(400)
            val cleanLogo = storeLogoBase64.take(220_000)
            val cleanNote = agreementNote.trim().take(1000)
            val cleanLimit = defaultCustomerLimitRupiah.coerceIn(0L, 10_000_000_000L)
            val cleanTenor = maxTenorInstallments.coerceIn(1L, 365L)
            val cleanMargin = loanAdminMarginPercent.coerceIn(0.0, 500.0)
            val cleanDailyRate = calculatorRates.dailyPercentPerDay.coerceIn(0.0, 500.0)
            val cleanWeeklyRate = calculatorRates.weeklyPercentPer7Days.coerceIn(0.0, 500.0)
            val cleanMonthlyRate = calculatorRates.monthlyPercentPer30Days.coerceIn(0.0, 500.0)
            val cleanBasis = calculatorRates.marginBasis.name
            val cleanRound = calculatorRates.roundToThousand
            val ref = db.collection("onlineStoreDirectory").document(workspaceId)

            val updatePayload = mapOf(
                "storeCode" to cleanCode,
                "storeName" to cleanName,
                "storePhone" to cleanPhone,
                "storeAddress" to cleanAddress,
                "storeDescription" to cleanDesc,
                "storeLogoBase64" to cleanLogo,
                "acceptingOnlineApplications" to acceptingOnlineApplications,
                "allowCreditOnline" to allowCreditOnline,
                "allowLoanOnline" to allowLoanOnline,
                "defaultCustomerLimitRupiah" to cleanLimit,
                "maxTenorInstallments" to cleanTenor,
                "loanAdminMarginPercent" to cleanMargin,
                "calcDailyPercentPerDay" to cleanDailyRate,
                "calcWeeklyPercentPer7Days" to cleanWeeklyRate,
                "calcMonthlyPercentPer30Days" to cleanMonthlyRate,
                "calcMarginBasis" to cleanBasis,
                "calcRoundToThousand" to cleanRound,
                "agreementNote" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val createPayload = mapOf(
                "workspaceId" to workspaceId,
                "storeCode" to cleanCode,
                "storeName" to cleanName,
                "storePhone" to cleanPhone,
                "storeAddress" to cleanAddress,
                "storeDescription" to cleanDesc,
                "storeLogoBase64" to cleanLogo,
                "acceptingOnlineApplications" to acceptingOnlineApplications,
                "allowCreditOnline" to allowCreditOnline,
                "allowLoanOnline" to allowLoanOnline,
                "defaultCustomerLimitRupiah" to cleanLimit,
                "maxTenorInstallments" to cleanTenor,
                "loanAdminMarginPercent" to cleanMargin,
                "calcDailyPercentPerDay" to cleanDailyRate,
                "calcWeeklyPercentPer7Days" to cleanWeeklyRate,
                "calcMonthlyPercentPer30Days" to cleanMonthlyRate,
                "calcMarginBasis" to cleanBasis,
                "calcRoundToThousand" to cleanRound,
                "agreementNote" to cleanNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            // Safe existence check: avoid accidentally calling set() with a new createdAt over an existing doc
            val cachedExists = LocalFirstDeltaSyncEngine.getCachedStoreDirectory(workspaceId) != null ||
                (runCatching { ref.get(Source.CACHE).await() }.getOrNull()?.exists() == true)
            val existing = if (cachedExists) {
                null
            } else {
                withTimeoutOrNull(3000L) { runCatching { ref.get().await() }.getOrNull() }
            }
            if (cachedExists || (existing != null && existing.exists())) {
                try {
                    ref.update(updatePayload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        ref.set(createPayload).await()
                    } else {
                        throw e
                    }
                }
            } else {
                try {
                    ref.set(createPayload).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        // Document already existed on server while cache missed -> retry as partial update
                        ref.update(updatePayload).await()
                    } else {
                        throw e
                    }
                }
            }

            val savedEntry = OnlineStoreDirectoryEntry(
                id = workspaceId,
                workspaceId = workspaceId,
                storeCode = cleanCode,
                storeName = cleanName,
                storePhone = cleanPhone,
                storeAddress = cleanAddress,
                storeDescription = cleanDesc,
                storeLogoBase64 = cleanLogo,
                acceptingOnlineApplications = acceptingOnlineApplications,
                allowCreditOnline = allowCreditOnline,
                allowLoanOnline = allowLoanOnline,
                defaultCustomerLimitRupiah = cleanLimit,
                maxTenorInstallments = cleanTenor,
                loanAdminMarginPercent = cleanMargin,
                calcDailyPercentPerDay = cleanDailyRate,
                calcWeeklyPercentPer7Days = cleanWeeklyRate,
                calcMonthlyPercentPer30Days = cleanMonthlyRate,
                calcMarginBasis = cleanBasis,
                calcRoundToThousand = cleanRound,
                agreementNote = cleanNote
            )

            // 1. Update Local-First mirror immediately (0ms propagation on this device across role switches)
            LocalFirstDeltaSyncEngine.putCachedStoreDirectory(workspaceId, savedEntry)
            LocalFirstDeltaSyncEngine.putCachedPortalStoreCode(workspaceId, cleanCode)

            // 2. Mirror activePortalStoreCode onto /users/{workspaceId} so every device & role
            //    (Super User, User, Kolektor) streaming workspace profile follows immediately
            runCatching {
                db.collection("users").document(workspaceId).update(
                    mapOf(
                        "activePortalStoreCode" to cleanCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 3. Propagate updated storeCode & storeName to existing portal customer accounts of this workspace
            runCatching {
                val linkedAccounts = withTimeoutOrNull(3000L) {
                    db.collection("customerPortalAccounts")
                        .whereEqualTo("workspaceId", workspaceId)
                        .get()
                        .await()
                }
                if (linkedAccounts != null && !linkedAccounts.isEmpty) {
                    val staleDocs = linkedAccounts.documents.filter { doc ->
                        doc.getString("storeCode") != cleanCode || doc.getString("storeName") != cleanName
                    }
                    staleDocs.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { doc ->
                            batch.update(
                                doc.reference,
                                mapOf(
                                    "storeCode" to cleanCode,
                                    "storeName" to cleanName,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        batch.commit().await()
                    }
                }
            }

            Result.success(savedEntry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncStoreCalculatorRatesIfPublished(
        workspaceId: String,
        calculatorRates: CalculatorRatePreferences
    ): Result<Boolean> {
        val path = "onlineStoreDirectory/$workspaceId"
        return try {
            val uid = auth.currentUser?.uid
            if (uid.isNullOrBlank() || workspaceId.isBlank()) return Result.success(false)
            if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isOfflineNow()) {
                return Result.success(false)
            }
            val ref = db.collection("onlineStoreDirectory").document(workspaceId)
            val cachedEntry = LocalFirstDeltaSyncEngine.getCachedStoreDirectory(workspaceId)
            val snap = runCatching {
                withTimeoutOrNull(2200L) { ref.get().await() }
            }.getOrElse {
                runCatching { ref.get(Source.CACHE).await() }.getOrNull()
            }
            if (snap == null && cachedEntry == null) return Result.success(false)
            if (snap != null && !snap.exists() && cachedEntry == null) return Result.success(false)

            val existingDaily = (snap?.get("calcDailyPercentPerDay") as? Number)?.toDouble()
                ?: cachedEntry?.calcDailyPercentPerDay
            val existingWeekly = (snap?.get("calcWeeklyPercentPer7Days") as? Number)?.toDouble()
                ?: cachedEntry?.calcWeeklyPercentPer7Days
            val existingMonthly = (snap?.get("calcMonthlyPercentPer30Days") as? Number)?.toDouble()
                ?: cachedEntry?.calcMonthlyPercentPer30Days
            val existingBasis = snap?.getString("calcMarginBasis") ?: cachedEntry?.calcMarginBasis
            val existingRound = snap?.getBoolean("calcRoundToThousand") ?: cachedEntry?.calcRoundToThousand

            val targetDaily = calculatorRates.dailyPercentPerDay.coerceIn(0.0, 500.0)
            val targetWeekly = calculatorRates.weeklyPercentPer7Days.coerceIn(0.0, 500.0)
            val targetMonthly = calculatorRates.monthlyPercentPer30Days.coerceIn(0.0, 500.0)
            val targetBasis = calculatorRates.marginBasis.name
            val targetRound = calculatorRates.roundToThousand

            if (existingDaily == targetDaily &&
                existingWeekly == targetWeekly &&
                existingMonthly == targetMonthly &&
                existingBasis == targetBasis &&
                existingRound == targetRound
            ) {
                return Result.success(false)
            }

            withTimeoutOrNull(2200L) {
                ref.update(
                    mapOf(
                        "calcDailyPercentPerDay" to targetDaily,
                        "calcWeeklyPercentPer7Days" to targetWeekly,
                        "calcMonthlyPercentPer30Days" to targetMonthly,
                        "calcMarginBasis" to targetBasis,
                        "calcRoundToThousand" to targetRound,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (cachedEntry != null) {
                LocalFirstDeltaSyncEngine.putCachedStoreDirectory(
                    workspaceId,
                    cachedEntry.copy(
                        calcDailyPercentPerDay = targetDaily,
                        calcWeeklyPercentPer7Days = targetWeekly,
                        calcMonthlyPercentPer30Days = targetMonthly,
                        calcMarginBasis = targetBasis,
                        calcRoundToThousand = targetRound
                    )
                )
            }
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(e)) {
                com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
                return Result.success(false)
            }
            if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isNetworkFailure(e) ||
                (e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE)
            ) {
                return Result.success(false)
            }
            if (auth.currentUser?.uid != null) {
                handleFirestoreError(e, OperationType.UPDATE, path)
            }
            Result.failure(e)
        }
    }

    fun observeCustomerPortalAccount(uid: String): Flow<CustomerPortalAccount?> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (uid.isBlank() || actorUid.isNullOrBlank() || actorUid != uid) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val path = "customerPortalAccounts/$uid"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("customerPortalAccounts").document(uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.GET, path)
                    }
                    trySend(null)
                    return@addSnapshotListener
                }
                val acc = if (snap != null && snap.exists()) {
                    snap.toObject(CustomerPortalAccount::class.java, estimate)
                } else null
                trySend(acc)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    fun observeStoreRegions(workspaceId: String): Flow<List<RegionItem>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (workspaceId.isBlank() || actorUid.isNullOrBlank()) {
            trySend(RegionCatalog.defaultRegions)
            close()
            return@callbackFlow
        }
        val path = "users/$workspaceId/regions"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("users").document(workspaceId).collection("regions")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(RegionCatalog.defaultRegions)
                    return@addSnapshotListener
                }
                val stored = snap?.documents
                    ?.mapNotNull { it.toObject(RegionItem::class.java, estimate) }
                    .orEmpty()
                val resolved = RegionCatalog.resolveRegions(
                    storedRegions = stored,
                    initialized = stored.isNotEmpty()
                )
                trySend(resolved)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    private suspend fun ensurePortalCustomerRecordsInBothModes(
        workspaceId: String,
        uid: String,
        emailLower: String,
        defaultLimitRupiah: Long,
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        regionCode: String,
        notes: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        signatureBase64: String
    ) {
        if (workspaceId.isBlank() || uid.isBlank() || emailLower.isBlank()) return
        val existingByEmail = runCatching {
            db.collection("users").document(workspaceId)
                .collection("customers")
                .whereEqualTo("googleEmail", emailLower)
                .get()
                .await()
                .documents
                .mapNotNull { it.toObject(Customer::class.java, estimate) }
        }.getOrElse { emptyList() }

        val cleanName = name.trim().take(80)
        val cleanKtp = FormatUtils.normalizeKtp(ktpNumber).take(32)
        val cleanPhone = phone.trim().take(30)
        val cleanAddr = address.trim().take(200)
        val safeRegion = RegionCatalog.normalizeCode(regionCode)
        val safeFace = facePhotoBase64.take(250_000)
        val safeKtpPhoto = ktpPhotoBase64.take(300_000)
        val safeSig = signatureBase64.take(120_000)
        val safeLimit = defaultLimitRupiah.coerceIn(0L, 10_000_000_000L)

        val targets = listOf(
            Triple("portal_kredit_$uid", AppOperatingMode.KREDIT, "Terdaftar otomatis via Mode Pelanggan"),
            Triple("portal_hutang_$uid", AppOperatingMode.HUTANG_PIUTANG, "Debitur terdaftar otomatis via Mode Pelanggan")
        )

        targets.forEach { (docId, mode, defaultNote) ->
            val modeExisting = existingByEmail.firstOrNull { it.appModeEnum() == mode }
            val resolvedNote = notes.trim().ifBlank { defaultNote }.take(200)
            val docRef = db.collection("users").document(workspaceId)
                .collection("customers").document(docId)
            if (modeExisting == null) {
                runCatching {
                    docRef.set(
                        mapOf(
                            "userId" to workspaceId,
                            "ownerAccountId" to StaffAuthConstants.SUPER_USER_ACCOUNT_ID,
                            "appMode" to mode.name,
                            "regionCode" to safeRegion,
                            "name" to cleanName,
                            "ktpNumber" to cleanKtp,
                            "phone" to cleanPhone,
                            "address" to cleanAddr,
                            "notes" to resolvedNote,
                            "facePhotoBase64" to safeFace,
                            "ktpPhotoBase64" to safeKtpPhoto,
                            "signatureBase64" to safeSig,
                            "googleEmail" to emailLower.take(120),
                            "googleUid" to uid.take(128),
                            "creditLimitRupiah" to safeLimit,
                            "onlinePortalEnabled" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
    }

    suspend fun registerCustomerPortalAccount(
        store: OnlineStoreDirectoryEntry,
        name: String,
        ktpNumber: String,
        phone: String,
        address: String,
        regionCode: String = "",
        notes: String = "",
        facePhotoBase64: String = "",
        ktpPhotoBase64: String = "",
        signatureBase64: String = ""
    ): Result<CustomerPortalAccount> {
        val uid = requireSignedInUid()
        val emailLower = currentVerifiedEmailLower()
        val path = "customerPortalAccounts/$uid"
        return try {
            require(emailLower.length >= 3) { "Email akun Google tidak valid." }
            require(store.workspaceId.isNotBlank() && store.acceptingOnlineApplications) {
                "Toko yang dipilih belum membuka layanan pengajuan online."
            }
            val cleanName = name.trim().take(80)
            val cleanKtp = FormatUtils.normalizeKtp(ktpNumber).take(32)
            val cleanPhone = phone.trim().take(30)
            val cleanAddr = address.trim().take(200)
            val safeRegion = RegionCatalog.normalizeCode(regionCode)
            val cleanNotes = notes.trim().take(200)
            val safeFace = facePhotoBase64.take(250_000)
            val safeKtpPhoto = ktpPhotoBase64.take(300_000)
            val safeSig = signatureBase64.take(120_000)
            require(cleanName.length >= 2) { "Nama lengkap wajib diisi minimal 2 karakter." }
            require(cleanKtp.length == 16) { "Nomor KTP / NIK wajib diisi lengkap 16 digit." }
            require(cleanPhone.filter(Char::isDigit).length >= 8) { "Nomor HP/WhatsApp wajib diisi (minimal 8 digit)." }
            require(cleanAddr.length >= 4) { "Alamat domisili lengkap wajib diisi." }
            require(safeRegion.isNotEmpty()) { "Wilayah wajib dipilih terlebih dahulu." }
            require(cleanNotes.length >= 2) { "Pekerjaan / keterangan wajib diisi." }
            require(safeFace.isNotBlank()) { "Foto wajah (selfie) wajib diunggah." }
            require(safeKtpPhoto.isNotBlank()) { "Foto KTP wajib diunggah." }
            require(safeSig.isNotBlank()) { "Tanda tangan digital wajib diisi." }

            val payload = mapOf(
                "uid" to uid,
                "email" to emailLower,
                "workspaceId" to store.workspaceId,
                "storeCode" to store.storeCode.take(24),
                "storeName" to store.storeName.take(80),
                "linkedCustomerId" to "",
                "name" to cleanName,
                "ktpNumber" to cleanKtp,
                "phone" to cleanPhone,
                "address" to cleanAddr,
                "regionCode" to safeRegion,
                "notes" to cleanNotes,
                "facePhotoBase64" to safeFace,
                "ktpPhotoBase64" to safeKtpPhoto,
                "signatureBase64" to safeSig,
                "creditLimitRupiah" to store.defaultCustomerLimitRupiah,
                "portalStatus" to CustomerPortalStatus.ACTIVE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            // Auto-populate customer record in BOTH Mode Kredit and Mode Hutang Piutang first
            // so real-time Data Pelanggan observers always see the customer record immediately
            ensurePortalCustomerRecordsInBothModes(
                workspaceId = store.workspaceId,
                uid = uid,
                emailLower = emailLower,
                defaultLimitRupiah = store.defaultCustomerLimitRupiah,
                name = cleanName,
                ktpNumber = cleanKtp,
                phone = cleanPhone,
                address = cleanAddr,
                regionCode = safeRegion,
                notes = cleanNotes,
                facePhotoBase64 = safeFace,
                ktpPhotoBase64 = safeKtpPhoto,
                signatureBase64 = safeSig
            )

            db.collection("customerPortalAccounts").document(uid).set(payload).await()

            Result.success(
                CustomerPortalAccount(
                    id = uid,
                    uid = uid,
                    email = emailLower,
                    workspaceId = store.workspaceId,
                    storeCode = store.storeCode,
                    storeName = store.storeName,
                    name = cleanName,
                    ktpNumber = cleanKtp,
                    phone = cleanPhone,
                    address = cleanAddr,
                    regionCode = safeRegion,
                    notes = cleanNotes,
                    facePhotoBase64 = safeFace,
                    ktpPhotoBase64 = safeKtpPhoto,
                    signatureBase64 = safeSig,
                    creditLimitRupiah = store.defaultCustomerLimitRupiah,
                    portalStatus = CustomerPortalStatus.ACTIVE.name
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Submits an immutable biodata change request for store approval instead of directly mutating
     * customer biodata. Store operators review the history and can ONLY approve (updating portal
     * account + KREDIT/HUTANG_PIUTANG customer records) or reject.
     */
    suspend fun submitProfileChangeRequest(
        currentAccount: CustomerPortalAccount,
        newName: String,
        newKtpNumber: String,
        newPhone: String,
        newAddress: String,
        newRegionCode: String,
        newNotes: String,
        newFacePhotoBase64: String,
        newKtpPhotoBase64: String,
        newSignatureBase64: String
    ): Result<String> {
        val uid = requireSignedInUid()
        val emailLower = currentVerifiedEmailLower()
        val workspaceId = currentAccount.workspaceId
        val path = "users/$workspaceId/profileChangeRequests"
        return try {
            require(workspaceId.isNotBlank()) { "Toko belum terhubung ke akun Anda." }
            require(emailLower.length >= 3) { "Email akun Google tidak valid." }

            val cleanName = newName.trim().take(80)
            val cleanKtp = FormatUtils.normalizeKtp(newKtpNumber).take(32)
            val cleanPhone = newPhone.trim().take(30)
            val cleanAddr = newAddress.trim().take(200)
            val safeRegion = RegionCatalog.normalizeCode(newRegionCode)
            val cleanNotes = newNotes.trim().take(200)
            val safeFace = newFacePhotoBase64.take(250_000)
            val safeKtpPhoto = newKtpPhotoBase64.take(300_000)
            val safeSig = newSignatureBase64.take(120_000)

            require(cleanName.length >= 2) { "Nama lengkap wajib diisi minimal 2 karakter." }
            require(cleanKtp.length == 16) { "Nomor KTP / NIK wajib diisi lengkap 16 digit." }
            require(cleanPhone.filter(Char::isDigit).length >= 8) { "Nomor HP/WhatsApp wajib diisi (minimal 8 digit)." }
            require(cleanAddr.length >= 4) { "Alamat domisili lengkap wajib diisi." }
            require(safeRegion.isNotEmpty()) { "Wilayah wajib dipilih terlebih dahulu." }
            require(cleanNotes.length >= 2) { "Pekerjaan / keterangan wajib diisi." }
            require(safeFace.isNotBlank()) { "Foto wajah (selfie) wajib dilengkapi." }
            require(safeKtpPhoto.isNotBlank()) { "Foto KTP wajib dilengkapi." }
            require(safeSig.isNotBlank()) { "Tanda tangan digital wajib dilengkapi." }

            val existingPending = runCatching {
                db.collection("users").document(workspaceId)
                    .collection("profileChangeRequests")
                    .whereEqualTo("customerUid", uid)
                    .get()
                    .await()
                    .documents
                    .mapNotNull { it.toObject(CustomerProfileChangeRequest::class.java, estimate) }
                    .any { it.statusEnum() == ProfileChangeRequestStatus.PENDING }
            }.getOrDefault(false)
            require(!existingPending) {
                "Masih ada pengajuan perubahan biodata yang menunggu persetujuan toko. Tunggu keputusan atau batalkan pengajuan sebelumnya."
            }

            val oldRegion = RegionCatalog.normalizeCode(currentAccount.regionCode)
            val faceChanged = safeFace != currentAccount.facePhotoBase64
            val ktpPhotoChanged = safeKtpPhoto != currentAccount.ktpPhotoBase64
            val sigChanged = safeSig != currentAccount.signatureBase64

            val changedLabels = buildList {
                if (cleanName != currentAccount.name.trim()) add("Nama")
                if (cleanKtp != FormatUtils.normalizeKtp(currentAccount.ktpNumber)) add("NIK KTP")
                if (cleanPhone != currentAccount.phone.trim()) add("No. HP")
                if (cleanAddr != currentAccount.address.trim()) add("Alamat")
                if (!safeRegion.equals(oldRegion, ignoreCase = true)) add("Wilayah")
                if (cleanNotes != currentAccount.notes.trim()) add("Pekerjaan/Catatan")
                if (faceChanged) add("Foto Wajah")
                if (ktpPhotoChanged) add("Foto KTP")
                if (sigChanged) add("Tanda Tangan")
            }
            require(changedLabels.isNotEmpty()) {
                "Belum ada perubahan biodata yang dibuat dibanding data saat ini."
            }

            val docRef = db.collection("users").document(workspaceId)
                .collection("profileChangeRequests").document()

            val payload = mapOf(
                "workspaceId" to workspaceId,
                "customerUid" to uid,
                "customerEmail" to emailLower,
                "oldName" to currentAccount.name.trim().take(80),
                "oldKtpNumber" to FormatUtils.normalizeKtp(currentAccount.ktpNumber).take(32),
                "oldPhone" to currentAccount.phone.trim().take(30),
                "oldAddress" to currentAccount.address.trim().take(200),
                "oldRegionCode" to oldRegion,
                "oldNotes" to currentAccount.notes.trim().take(200),
                "oldFacePhotoChanged" to faceChanged,
                "oldKtpPhotoChanged" to ktpPhotoChanged,
                "oldSignatureChanged" to sigChanged,
                "newName" to cleanName,
                "newKtpNumber" to cleanKtp,
                "newPhone" to cleanPhone,
                "newAddress" to cleanAddr,
                "newRegionCode" to safeRegion,
                "newNotes" to cleanNotes,
                "newFacePhotoBase64" to safeFace,
                "newKtpPhotoBase64" to safeKtpPhoto,
                "newSignatureBase64" to safeSig,
                "changeSummary" to changedLabels.joinToString(", ").take(300),
                "status" to ProfileChangeRequestStatus.PENDING.name,
                "reviewNote" to "",
                "reviewedByName" to "",
                "reviewedAtMillis" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeCustomerProfileChangeRequests(
        workspaceId: String,
        customerUid: String
    ): Flow<List<CustomerProfileChangeRequest>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (actorUid.isNullOrBlank() || workspaceId.isBlank() || customerUid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$workspaceId/profileChangeRequests"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("users").document(workspaceId)
            .collection("profileChangeRequests")
            .whereEqualTo("customerUid", customerUid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CustomerProfileChangeRequest::class.java, estimate) }
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    fun observeWorkspaceProfileChangeRequests(
        workspaceId: String
    ): Flow<List<CustomerProfileChangeRequest>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (actorUid.isNullOrBlank() || workspaceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$workspaceId/profileChangeRequests"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("users").document(workspaceId)
            .collection("profileChangeRequests")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CustomerProfileChangeRequest::class.java, estimate) }
                    ?.sortedWith(
                        compareBy<CustomerProfileChangeRequest> {
                            if (it.statusEnum() == ProfileChangeRequestStatus.PENDING) 0 else 1
                        }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    )
                    .orEmpty()
                trySend(list)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    suspend fun cancelProfileChangeRequest(workspaceId: String, requestId: String): Result<Unit> {
        val path = "users/$workspaceId/profileChangeRequests/$requestId"
        return try {
            requireSignedInUid()
            db.collection("users").document(workspaceId)
                .collection("profileChangeRequests").document(requestId)
                .update(
                    mapOf(
                        "status" to ProfileChangeRequestStatus.CANCELLED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProfileChangeRequest(workspaceId: String, requestId: String): Result<Unit> {
        val path = "users/$workspaceId/profileChangeRequests/$requestId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank() && requestId.isNotBlank())
            db.collection("users").document(workspaceId)
                .collection("profileChangeRequests").document(requestId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Store operator approves an immutable profile change request and atomically updates:
     * 1) customerPortalAccounts/{customerUid}
     * 2) ALL matching customer records in users/{workspaceId}/customers (both KREDIT & HUTANG_PIUTANG)
     * 3) profileChangeRequests/{requestId} status -> APPROVED
     */
    suspend fun approveProfileChangeRequest(
        workspaceId: String,
        request: CustomerProfileChangeRequest,
        reviewerName: String,
        reviewNote: String = ""
    ): Result<Unit> {
        val path = "users/$workspaceId/profileChangeRequests/${request.id}"
        return try {
            requireSignedInUid()
            require(request.statusEnum() == ProfileChangeRequestStatus.PENDING) {
                "Permintaan perubahan biodata ini sudah diproses sebelumnya."
            }
            val safeName = request.newName.trim().take(80)
            val safeKtp = FormatUtils.normalizeKtp(request.newKtpNumber).take(32)
            val safePhone = request.newPhone.trim().take(30)
            val safeAddr = request.newAddress.trim().take(200)
            val safeRegion = RegionCatalog.normalizeCode(request.newRegionCode)
            val safeNotes = request.newNotes.trim().take(200)
            val safeFace = request.newFacePhotoBase64.take(250_000)
            val safeKtpPhoto = request.newKtpPhotoBase64.take(300_000)
            val safeSig = request.newSignatureBase64.take(120_000)

            val biodataUpdateMap = mapOf(
                "name" to safeName,
                "ktpNumber" to safeKtp,
                "phone" to safePhone,
                "address" to safeAddr,
                "regionCode" to safeRegion,
                "notes" to safeNotes,
                "facePhotoBase64" to safeFace,
                "ktpPhotoBase64" to safeKtpPhoto,
                "signatureBase64" to safeSig,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            // 1. Update customerPortalAccounts/{customerUid}
            db.collection("customerPortalAccounts")
                .document(request.customerUid)
                .update(biodataUpdateMap)
                .await()

            // 2. Update ALL matching customer records (KREDIT & HUTANG_PIUTANG) in users/{workspaceId}/customers
            val customersCol = db.collection("users").document(workspaceId).collection("customers")
            val targetDocIds = linkedSetOf<String>()
            if (request.customerUid.isNotBlank()) {
                runCatching {
                    customersCol.whereEqualTo("googleUid", request.customerUid).get().await()
                        .documents.forEach { targetDocIds.add(it.id) }
                }
            }
            val normEmail = request.customerEmail.trim().lowercase()
            if (normEmail.isNotBlank()) {
                runCatching {
                    customersCol.whereEqualTo("googleEmail", normEmail).get().await()
                        .documents.forEach { targetDocIds.add(it.id) }
                }
            }
            listOf(
                "portal_kredit_${request.customerUid}",
                "portal_hutang_${request.customerUid}"
            ).forEach { id ->
                if (id !in targetDocIds) {
                    val exists = runCatching { customersCol.document(id).get().await().exists() }.getOrDefault(false)
                    if (exists) targetDocIds.add(id)
                }
            }
            targetDocIds.forEach { docId ->
                runCatching {
                    customersCol.document(docId).update(biodataUpdateMap).await()
                }
            }

            // 3. Mark profile change request APPROVED
            db.collection("users").document(workspaceId)
                .collection("profileChangeRequests").document(request.id)
                .update(
                    mapOf(
                        "status" to ProfileChangeRequestStatus.APPROVED.name,
                        "reviewNote" to reviewNote.trim()
                            .ifBlank { "Disetujui — biodata & data pelanggan Kredit/Hutang Piutang telah diperbarui." }
                            .take(300),
                        "reviewedByName" to reviewerName.trim().ifBlank { "Admin Toko" }.take(80),
                        "reviewedAtMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectProfileChangeRequest(
        workspaceId: String,
        requestId: String,
        reviewerName: String,
        reviewNote: String
    ): Result<Unit> {
        val path = "users/$workspaceId/profileChangeRequests/$requestId"
        return try {
            requireSignedInUid()
            db.collection("users").document(workspaceId)
                .collection("profileChangeRequests").document(requestId)
                .update(
                    mapOf(
                        "status" to ProfileChangeRequestStatus.REJECTED.name,
                        "reviewNote" to reviewNote.trim()
                            .ifBlank { "Perubahan biodata tidak disetujui. Data pelanggan tetap menggunakan data sebelumnya." }
                            .take(300),
                        "reviewedByName" to reviewerName.trim().ifBlank { "Admin Toko" }.take(80),
                        "reviewedAtMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun switchCustomerStore(targetStore: OnlineStoreDirectoryEntry): Result<Unit> {
        val uid = requireSignedInUid()
        val emailLower = currentVerifiedEmailLower()
        val path = "customerPortalAccounts/$uid"
        return try {
            require(targetStore.workspaceId.isNotBlank() && targetStore.acceptingOnlineApplications) {
                "Toko tujuan tidak tersedia untuk pengajuan online."
            }
            val portalRef = db.collection("customerPortalAccounts").document(uid)
            val currentAcc = runCatching {
                portalRef.get().await().toObject(CustomerPortalAccount::class.java, estimate)
            }.getOrNull()
            val targetStoreRegions = runCatching {
                val docs = db.collection("users").document(targetStore.workspaceId)
                    .collection("regions")
                    .get()
                    .await()
                    .documents
                    .mapNotNull { it.toObject(RegionItem::class.java, estimate) }
                RegionCatalog.resolveRegions(docs, initialized = docs.isNotEmpty())
            }.getOrElse { RegionCatalog.defaultRegions }
            val currentRegion = RegionCatalog.normalizeCode(currentAcc?.regionCode.orEmpty())
            val resolvedRegion = targetStoreRegions
                .firstOrNull { it.effectiveCode().equals(currentRegion, ignoreCase = true) }
                ?.effectiveCode()
                ?: targetStoreRegions.firstOrNull()?.effectiveCode().orEmpty()

            if (currentAcc != null && currentAcc.name.isNotBlank()) {
                ensurePortalCustomerRecordsInBothModes(
                    workspaceId = targetStore.workspaceId,
                    uid = uid,
                    emailLower = emailLower,
                    defaultLimitRupiah = targetStore.defaultCustomerLimitRupiah,
                    name = currentAcc.name,
                    ktpNumber = currentAcc.ktpNumber,
                    phone = currentAcc.phone,
                    address = currentAcc.address,
                    regionCode = resolvedRegion,
                    notes = currentAcc.notes,
                    facePhotoBase64 = currentAcc.facePhotoBase64,
                    ktpPhotoBase64 = currentAcc.ktpPhotoBase64,
                    signatureBase64 = currentAcc.signatureBase64
                )
            }

            portalRef.update(
                mapOf(
                    "workspaceId" to targetStore.workspaceId,
                    "storeCode" to targetStore.storeCode.take(24),
                    "storeName" to targetStore.storeName.take(80),
                    "linkedCustomerId" to "",
                    "regionCode" to resolvedRegion,
                    "creditLimitRupiah" to targetStore.defaultCustomerLimitRupiah,
                    "portalStatus" to CustomerPortalStatus.ACTIVE.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeStoreCatalogProducts(workspaceId: String): Flow<List<ProductItem>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (workspaceId.isBlank() || actorUid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$workspaceId/products"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("users").document(workspaceId).collection("products")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(ProductItem::class.java, estimate) }
                    ?.sortedBy { it.name.lowercase() }
                    .orEmpty()
                trySend(list)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    fun observeLinkedCustomerRecordsWithMeta(
        workspaceId: String,
        emailLower: String
    ): Flow<LinkedCustomersSnapshot> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (workspaceId.isBlank() || emailLower.isBlank() || actorUid.isNullOrBlank()) {
            trySend(LinkedCustomersSnapshot(emptyList(), isServerConfirmed = false))
            close()
            return@callbackFlow
        }
        val path = "users/$workspaceId/customers"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("users").document(workspaceId).collection("customers")
            .whereEqualTo("googleEmail", emailLower)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(LinkedCustomersSnapshot(emptyList(), isServerConfirmed = false))
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(Customer::class.java, estimate) }
                    .orEmpty()
                val serverConfirmed = snap != null && !snap.metadata.isFromCache
                trySend(LinkedCustomersSnapshot(customers = list, isServerConfirmed = serverConfirmed))
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    fun observeCustomerContracts(workspaceId: String, emailLower: String): Flow<List<CreditContract>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (workspaceId.isBlank() || emailLower.isBlank() || actorUid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$workspaceId/credits"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("users").document(workspaceId).collection("credits")
            .whereEqualTo("customerGoogleEmail", emailLower)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CreditContract::class.java, estimate) }
                    ?.sortedByDescending { it.startDateMillis }
                    .orEmpty()
                trySend(list)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    fun observeCustomerPayments(workspaceId: String, emailLower: String): Flow<List<CashflowEntry>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (workspaceId.isBlank() || emailLower.isBlank() || actorUid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$workspaceId/payments"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("users").document(workspaceId).collection("payments")
            .whereEqualTo("customerGoogleEmail", emailLower)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CashflowEntry::class.java, estimate) }
                    ?.sortedByDescending { it.paidAtMillis }
                    .orEmpty()
                trySend(list)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    fun observeCustomerApplications(workspaceId: String, uid: String): Flow<List<OnlineCreditApplication>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (workspaceId.isBlank() || uid.isBlank() || actorUid.isNullOrBlank() || actorUid != uid) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$workspaceId/onlineApplications"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("users").document(workspaceId).collection("onlineApplications")
            .whereEqualTo("applicantUid", uid)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(OnlineCreditApplication::class.java, estimate) }
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    suspend fun submitOnlineApplication(
        account: CustomerPortalAccount,
        contractType: ContractType,
        productId: String,
        productName: String,
        requestedPrice: Long,
        downPayment: Long,
        frequency: InstallmentFrequency,
        totalInstallments: Long,
        purposeNote: String,
        signatureBase64: String,
        availableLimitRupiah: Long,
        estimatedInstallmentAmountOverride: Long? = null
    ): Result<String> {
        val uid = requireSignedInUid()
        val emailLower = currentVerifiedEmailLower()
        val workspaceId = account.workspaceId
        val path = "users/$workspaceId/onlineApplications"
        return try {
            require(workspaceId.isNotBlank()) { "Toko belum dipilih." }
            require(account.portalStatusEnum() != CustomerPortalStatus.SUSPENDED) {
                "Akun portal Anda sedang ditangguhkan oleh toko."
            }
            require(account.portalStatusEnum() != CustomerPortalStatus.REMOVED) {
                "Akun Anda belum terdaftar. Silakan hubungi petugas kami di lapangan."
            }
            val cleanKtp = FormatUtils.normalizeKtp(account.ktpNumber).take(32)
            require(cleanKtp.length >= 8) { "Lengkapi NIK KTP (minimal 8 digit) di tab Profil terlebih dahulu." }
            require(account.phone.trim().length >= 4) { "Nomor HP/WA wajib dilengkapi di Profil." }
            require(account.address.trim().length >= 3) { "Alamat lengkap wajib dilengkapi di Profil." }
            require(requestedPrice > 0L) { "Nominal pengajuan harus lebih dari Rp 0." }
            require(downPayment in 0L..requestedPrice) { "Uang muka tidak valid." }
            val principal = (requestedPrice - downPayment).coerceAtLeast(0L)
            require(principal <= availableLimitRupiah) {
                "Nominal pokok (${FormatUtils.formatRupiah(principal)}) melebihi sisa limit Anda (${FormatUtils.formatRupiah(availableLimitRupiah)})."
            }
            require(totalInstallments in 1L..365L) { "Tenor cicilan harus antara 1 s/d 365." }
            val defaultInstallment = if (principal <= 0L) 1L
            else ceil(principal.toDouble() / totalInstallments.toDouble()).toLong().coerceAtLeast(1L)
            val estInstallment = estimatedInstallmentAmountOverride?.takeIf { it > 0L } ?: defaultInstallment
            val resolvedSig = signatureBase64.ifBlank { account.signatureBase64 }.take(120_000)

            val docRef = db.collection("users").document(workspaceId).collection("onlineApplications").document()
            docRef.set(
                mapOf(
                    "workspaceId" to workspaceId,
                    "applicantUid" to uid,
                    "applicantEmail" to emailLower,
                    "linkedCustomerId" to account.linkedCustomerId.take(128),
                    "applicantName" to account.name.trim().take(80),
                    "applicantKtpNumber" to cleanKtp,
                    "applicantPhone" to account.phone.trim().take(30),
                    "applicantAddress" to account.address.trim().take(200),
                    "applicantFacePhotoBase64" to account.facePhotoBase64.take(250_000),
                    "applicantKtpPhotoBase64" to account.ktpPhotoBase64.take(300_000),
                    "applicantSignatureBase64" to resolvedSig,
                    "contractType" to contractType.name,
                    "productId" to productId.ifBlank { ContractType.HUTANG_SYNTHETIC_PRODUCT_ID }.take(128),
                    "productName" to productName.trim().take(100),
                    "requestedPrice" to requestedPrice,
                    "downPayment" to downPayment,
                    "principalFinanced" to principal,
                    "frequency" to frequency.name,
                    "totalInstallments" to totalInstallments,
                    "estimatedInstallmentAmount" to estInstallment,
                    "purposeNote" to purposeNote.trim().take(300),
                    "agreementAccepted" to true,
                    "status" to OnlineApplicationStatus.PENDING.name,
                    "reviewNote" to "",
                    "reviewedByName" to "",
                    "reviewedAtMillis" to 0L,
                    "approvedCreditId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOnlineApplication(workspaceId: String, applicationId: String): Result<Unit> {
        val path = "users/$workspaceId/onlineApplications/$applicationId"
        return try {
            requireSignedInUid()
            db.collection("users").document(workspaceId)
                .collection("onlineApplications").document(applicationId)
                .update(
                    mapOf(
                        "status" to OnlineApplicationStatus.CANCELLED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOnlineApplication(workspaceId: String, applicationId: String): Result<Unit> {
        val path = "users/$workspaceId/onlineApplications/$applicationId"
        return try {
            requireSignedInUid()
            require(workspaceId.isNotBlank() && applicationId.isNotBlank())
            db.collection("users").document(workspaceId)
                .collection("onlineApplications").document(applicationId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ==================== OPERATOR PREVIEW OBSERVERS (Tahap 1) ====================

    fun observeWorkspaceCustomersAllModes(workspaceId: String): Flow<List<Customer>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (workspaceId.isBlank() || actorUid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$workspaceId/customers"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("users").document(workspaceId).collection("customers")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(Customer::class.java, estimate) }
                    .orEmpty()
                trySend(list)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    fun observeWorkspaceContractsAllModes(workspaceId: String): Flow<List<CreditContract>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (workspaceId.isBlank() || actorUid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$workspaceId/credits"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("users").document(workspaceId).collection("credits")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CreditContract::class.java, estimate) }
                    ?.sortedByDescending { it.startDateMillis }
                    .orEmpty()
                trySend(list)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    fun observeWorkspacePaymentsAllModes(workspaceId: String): Flow<List<CashflowEntry>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (workspaceId.isBlank() || actorUid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$workspaceId/payments"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("users").document(workspaceId).collection("payments")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CashflowEntry::class.java, estimate) }
                    ?.sortedByDescending { it.paidAtMillis }
                    .orEmpty()
                trySend(list)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    // ==================== STORE OWNER / OPERATOR SIDE ====================

    fun observeWorkspaceOnlineApplications(workspaceId: String): Flow<List<OnlineCreditApplication>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (workspaceId.isBlank() || actorUid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$workspaceId/onlineApplications"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("users").document(workspaceId).collection("onlineApplications")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(err)) {
                        com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
                    } else if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(OnlineCreditApplication::class.java, estimate) }
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    fun observeWorkspacePortalAccounts(workspaceId: String): Flow<List<CustomerPortalAccount>> = callbackFlow {
        val actorUid = auth.currentUser?.uid
        if (workspaceId.isBlank() || actorUid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "customerPortalAccounts"
        var reg: com.google.firebase.firestore.ListenerRegistration? = null
        val authListener = attachSignOutCanceller(actorUid) {
            reg?.remove()
            close()
        }
        reg = db.collection("customerPortalAccounts")
            .whereEqualTo("workspaceId", workspaceId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(err)) {
                        com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
                    } else if (shouldReportListenerError(actorUid)) {
                        handleFirestoreError(err, OperationType.LIST, path)
                    }
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toObject(CustomerPortalAccount::class.java, estimate) }
                    ?.sortedBy { it.name.lowercase() }
                    .orEmpty()
                trySend(list)
            }
        awaitClose {
            auth.removeAuthStateListener(authListener)
            reg?.remove()
        }
    }

    suspend fun updateCustomerLimitAndStatus(
        workspaceId: String,
        customerPortalUid: String,
        linkedCustomerId: String,
        creditLimitRupiah: Long,
        status: CustomerPortalStatus,
        notes: String = "",
        customerEmail: String = ""
    ): Result<Unit> {
        val path = "customerPortalAccounts/$customerPortalUid"
        return try {
            requireSignedInUid()
            val safeLimit = creditLimitRupiah.coerceIn(0L, 10_000_000_000L)
            val portalEnabled = status != CustomerPortalStatus.SUSPENDED && status != CustomerPortalStatus.REMOVED
            if (customerPortalUid.isNotBlank()) {
                db.collection("customerPortalAccounts").document(customerPortalUid).update(
                    mapOf(
                        "linkedCustomerId" to linkedCustomerId.take(128),
                        "creditLimitRupiah" to safeLimit,
                        "portalStatus" to status.name,
                        "notes" to notes.trim().take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val customersCol = db.collection("users").document(workspaceId).collection("customers")
            val targetCustomerIds = linkedSetOf<String>()
            if (linkedCustomerId.isNotBlank()) targetCustomerIds.add(linkedCustomerId)
            if (customerPortalUid.isNotBlank()) {
                targetCustomerIds.add("portal_kredit_$customerPortalUid")
                targetCustomerIds.add("portal_hutang_$customerPortalUid")
                runCatching {
                    customersCol.whereEqualTo("googleUid", customerPortalUid).get().await()
                        .documents.forEach { targetCustomerIds.add(it.id) }
                }
            }
            val cleanEmail = customerEmail.trim().lowercase()
            if (cleanEmail.isNotBlank()) {
                runCatching {
                    customersCol.whereEqualTo("googleEmail", cleanEmail).get().await()
                        .documents.forEach { targetCustomerIds.add(it.id) }
                }
            }
            val limitUpdatePayload = mapOf(
                "creditLimitRupiah" to safeLimit,
                "onlinePortalEnabled" to portalEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            targetCustomerIds.forEach { docId ->
                runCatching {
                    customersCol.document(docId).update(limitUpdatePayload).await()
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

    suspend fun approveOnlineApplication(
        bukuKreditRepository: BukuKreditRepository,
        workspaceId: String,
        ownerAccountId: String,
        profile: UserProfile?,
        existingCustomers: List<Customer>,
        existingProducts: List<ProductItem>,
        application: OnlineCreditApplication,
        reviewerName: String,
        reviewNote: String,
        defaultLimitFallback: Long = 3_000_000L,
        regionCode: String = ""
    ): Result<String> {
        val path = "users/$workspaceId/onlineApplications/${application.id}"
        return try {
            requireSignedInUid()
            require(application.statusEnum() == OnlineApplicationStatus.PENDING) {
                "Pengajuan ini sudah diproses sebelumnya."
            }
            val cleanEmail = application.applicantEmail.trim().lowercase()
            val cleanKtp = FormatUtils.normalizeKtp(application.applicantKtpNumber)
            val targetAppMode = if (application.isHutang()) {
                AppOperatingMode.HUTANG_PIUTANG
            } else {
                AppOperatingMode.KREDIT
            }
            val resolvedOwnerAccountId = ownerAccountId.trim()
                .ifBlank { StaffAuthConstants.SUPER_USER_ACCOUNT_ID }
                .take(128)

            // 1. Find or create matching Customer / Debitur strictly inside targetAppMode
            val targetModeCustomers = runCatching {
                db.collection("users").document(workspaceId).collection("customers")
                    .whereEqualTo("appMode", targetAppMode.name)
                    .get()
                    .await()
                    .documents
                    .mapNotNull { it.toObject(Customer::class.java, estimate) }
            }.getOrElse {
                existingCustomers.filter { it.appModeEnum() == targetAppMode }
            }.ifEmpty {
                existingCustomers.filter { it.appModeEnum() == targetAppMode }
            }

            var customer = targetModeCustomers.firstOrNull {
                (application.linkedCustomerId.isNotBlank() && it.id == application.linkedCustomerId) ||
                    (cleanEmail.isNotBlank() && it.googleEmail.equals(cleanEmail, ignoreCase = true)) ||
                    (cleanKtp.length >= 8 && FormatUtils.normalizeKtp(it.ktpNumber) == cleanKtp)
            }
            if (customer == null) {
                val custRef = db.collection("users").document(workspaceId).collection("customers").document()
                val initialLimit = defaultLimitFallback.coerceAtLeast(application.principalFinanced)
                val customerNote = if (application.isHutang()) {
                    "Debitur terdaftar via Pinjaman Online"
                } else {
                    "Terdaftar via Portal Pengajuan Online"
                }
                custRef.set(
                    mapOf(
                        "userId" to workspaceId,
                        "ownerAccountId" to resolvedOwnerAccountId,
                        "appMode" to targetAppMode.name,
                        "regionCode" to regionCode,
                        "name" to application.applicantName.trim().take(80),
                        "ktpNumber" to cleanKtp.take(32),
                        "phone" to application.applicantPhone.trim().take(30),
                        "address" to application.applicantAddress.trim().take(200),
                        "notes" to customerNote.take(200),
                        "facePhotoBase64" to application.applicantFacePhotoBase64.take(250_000),
                        "ktpPhotoBase64" to application.applicantKtpPhotoBase64.take(300_000),
                        "signatureBase64" to application.applicantSignatureBase64.take(120_000),
                        "googleEmail" to cleanEmail.take(120),
                        "googleUid" to application.applicantUid.take(128),
                        "creditLimitRupiah" to initialLimit,
                        "onlinePortalEnabled" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                customer = Customer(
                    id = custRef.id,
                    userId = workspaceId,
                    ownerAccountId = resolvedOwnerAccountId,
                    appMode = targetAppMode.name,
                    regionCode = regionCode,
                    name = application.applicantName.trim(),
                    ktpNumber = cleanKtp,
                    phone = application.applicantPhone.trim(),
                    address = application.applicantAddress.trim(),
                    notes = customerNote,
                    facePhotoBase64 = application.applicantFacePhotoBase64,
                    ktpPhotoBase64 = application.applicantKtpPhotoBase64,
                    signatureBase64 = application.applicantSignatureBase64,
                    googleEmail = cleanEmail,
                    googleUid = application.applicantUid,
                    creditLimitRupiah = initialLimit,
                    onlinePortalEnabled = true
                )
            } else {
                // Ensure customer/debitur doc carries googleEmail & googleUid so customer can see contract in portal
                val mergedSignature = customer.signatureBase64.ifBlank { application.applicantSignatureBase64 }
                runCatching {
                    db.collection("users").document(workspaceId)
                        .collection("customers").document(customer.id)
                        .update(
                            mapOf(
                                "googleEmail" to cleanEmail.take(120),
                                "googleUid" to application.applicantUid.take(128),
                                "signatureBase64" to mergedSignature.take(120_000),
                                "onlinePortalEnabled" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }
                customer = customer.copy(
                    googleEmail = cleanEmail,
                    googleUid = application.applicantUid,
                    signatureBase64 = mergedSignature,
                    onlinePortalEnabled = true
                )
            }

            // 2. Resolve product / paket pinjaman across modes
            val rawProductId = application.productId.trim()
            val isSyntheticProduct = rawProductId.isBlank() ||
                rawProductId == "CUSTOM_ONLINE_ITEM" ||
                rawProductId == ContractType.HUTANG_SYNTHETIC_PRODUCT_ID
            val matchedProduct = existingProducts.firstOrNull {
                it.id == rawProductId && it.appModeEnum() == targetAppMode
            } ?: if (!isSyntheticProduct) {
                runCatching {
                    db.collection("users").document(workspaceId)
                        .collection("products").document(rawProductId)
                        .get()
                        .await()
                        .takeIf { it.exists() }
                        ?.toObject(ProductItem::class.java, estimate)
                }.getOrNull()
            } else {
                null
            } ?: ProductItem(
                id = rawProductId.ifBlank { ContractType.HUTANG_SYNTHETIC_PRODUCT_ID },
                appMode = targetAppMode.name,
                name = application.productName.ifBlank {
                    if (application.isHutang()) "Pinjaman Tunai Online" else "Barang Kredit Online"
                },
                cashPrice = application.requestedPrice,
                defaultCreditPrice = application.requestedPrice,
                stock = 0L
            )

            val agreementTemplateId = if (application.isHutang()) {
                "PENGAKUAN_HUTANG_MATERAI"
            } else {
                "FIDUSIA_KUHPERDATA"
            }
            val nowMillis = System.currentTimeMillis()
            val tempContract = CreditContract(
                customerId = customer.id,
                customerName = customer.name,
                customerPhone = customer.phone,
                customerKtpNumber = cleanKtp,
                productId = matchedProduct.id,
                productName = matchedProduct.name,
                contractType = application.contractType,
                appMode = targetAppMode.name,
                agreementTemplateId = agreementTemplateId,
                totalPrice = application.requestedPrice,
                downPayment = application.downPayment,
                principalFinanced = application.principalFinanced,
                frequency = application.frequency,
                totalInstallments = application.totalInstallments,
                installmentAmount = application.estimatedInstallmentAmount,
                startDateMillis = nowMillis,
                nextDueDateMillis = nowMillis
            )
            val generatedAgreement = CreditAgreementHelper.renderFallbackFromContract(tempContract, profile)

            // 3. Create official CreditContract in targetAppMode
            val createRes = bukuKreditRepository.createCreditContract(
                userId = workspaceId,
                ownerAccountId = resolvedOwnerAccountId,
                customer = customer,
                customerKtpNumber = cleanKtp,
                product = matchedProduct,
                totalPrice = application.requestedPrice,
                downPayment = application.downPayment,
                frequency = application.frequencyEnum(),
                totalInstallments = application.totalInstallments,
                startDateMillis = nowMillis,
                dpMethod = PaymentMethod.TRANSFER,
                customInstallmentAmount = application.estimatedInstallmentAmount,
                agreementTemplateId = agreementTemplateId,
                agreementText = generatedAgreement,
                customerSignatureBase64 = application.applicantSignatureBase64.ifBlank { customer.signatureBase64 },
                firstPartySignatureBase64 = profile?.firstPartySignatureBase64.orEmpty(),
                witness1Name = profile?.defaultWitness1Name.orEmpty(),
                witness1SignatureBase64 = profile?.defaultWitness1SignatureBase64.orEmpty(),
                witness2Name = profile?.defaultWitness2Name.orEmpty(),
                witness2SignatureBase64 = profile?.defaultWitness2SignatureBase64.orEmpty(),
                actorNameOverride = reviewerName,
                contractType = application.contractTypeEnum(),
                appMode = targetAppMode,
                regionCode = RegionCatalog.normalizeCode(customer.regionCode)
                    .ifBlank { RegionCatalog.normalizeCode(regionCode) }
            )
            val createdCredit = createRes.getOrElse { return Result.failure(it) }.contract

            // 4. Mark application APPROVED & link portal account
            db.collection("users").document(workspaceId)
                .collection("onlineApplications").document(application.id)
                .update(
                    mapOf(
                        "status" to OnlineApplicationStatus.APPROVED.name,
                        "reviewNote" to reviewNote.trim().ifBlank { "Disetujui & kontrak resmi diterbitkan" }.take(300),
                        "reviewedByName" to reviewerName.trim().ifBlank { "Admin Toko" }.take(80),
                        "reviewedAtMillis" to System.currentTimeMillis(),
                        "approvedCreditId" to createdCredit.id,
                        "linkedCustomerId" to customer.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            val syncedLimit = customer.creditLimitRupiah.coerceAtLeast(defaultLimitFallback)
            runCatching {
                db.collection("customerPortalAccounts").document(application.applicantUid).update(
                    mapOf(
                        "linkedCustomerId" to customer.id,
                        "creditLimitRupiah" to syncedLimit,
                        "portalStatus" to CustomerPortalStatus.ACTIVE.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            // Tahap 6 & 7: Ensure counterpart mode (KREDIT <-> HUTANG_PIUTANG) stays synced with identical limit & portal link
            runCatching {
                val oppositeMode = if (targetAppMode == AppOperatingMode.HUTANG_PIUTANG) {
                    AppOperatingMode.KREDIT
                } else {
                    AppOperatingMode.HUTANG_PIUTANG
                }
                val customersCol = db.collection("users").document(workspaceId).collection("customers")
                val oppositeMatches = customersCol.whereEqualTo("googleEmail", cleanEmail).get().await()
                    .documents.filter { (it.getString("appMode") ?: AppOperatingMode.KREDIT.name) == oppositeMode.name }
                if (oppositeMatches.isNotEmpty()) {
                    oppositeMatches.forEach { oppDoc ->
                        runCatching {
                            oppDoc.reference.update(
                                mapOf(
                                    "googleEmail" to cleanEmail.take(120),
                                    "googleUid" to application.applicantUid.take(128),
                                    "creditLimitRupiah" to syncedLimit,
                                    "onlinePortalEnabled" to true,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                } else if (cleanEmail.isNotBlank()) {
                    val oppRef = customersCol.document()
                    oppRef.set(
                        mapOf(
                            "userId" to workspaceId,
                            "ownerAccountId" to resolvedOwnerAccountId,
                            "appMode" to oppositeMode.name,
                            "regionCode" to RegionCatalog.normalizeCode(customer.regionCode).ifBlank { RegionCatalog.normalizeCode(regionCode) },
                            "name" to customer.name.take(80),
                            "ktpNumber" to cleanKtp.take(32),
                            "phone" to customer.phone.take(30),
                            "address" to customer.address.take(200),
                            "notes" to customer.notes.take(200),
                            "facePhotoBase64" to customer.facePhotoBase64.take(250_000),
                            "ktpPhotoBase64" to customer.ktpPhotoBase64.take(300_000),
                            "signatureBase64" to customer.signatureBase64.take(120_000),
                            "googleEmail" to cleanEmail.take(120),
                            "googleUid" to application.applicantUid.take(128),
                            "creditLimitRupiah" to syncedLimit,
                            "onlinePortalEnabled" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(createdCredit.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectOnlineApplication(
        workspaceId: String,
        applicationId: String,
        reviewerName: String,
        reviewNote: String
    ): Result<Unit> {
        val path = "users/$workspaceId/onlineApplications/$applicationId"
        return try {
            requireSignedInUid()
            db.collection("users").document(workspaceId)
                .collection("onlineApplications").document(applicationId)
                .update(
                    mapOf(
                        "status" to OnlineApplicationStatus.REJECTED.name,
                        "reviewNote" to reviewNote.trim().ifBlank { "Pengajuan belum dapat disetujui saat ini." }.take(300),
                        "reviewedByName" to reviewerName.trim().ifBlank { "Admin Toko" }.take(80),
                        "reviewedAtMillis" to System.currentTimeMillis(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
