package com.bukukredit.bukukredit.data.firebase

import com.bukukredit.bukukredit.data.model.AppUpdateRelease
import com.bukukredit.bukukredit.data.model.ChatMediaType
import com.bukukredit.bukukredit.data.model.CustomerIdentityValidator
import com.bukukredit.bukukredit.data.model.InviteStatus
import com.bukukredit.bukukredit.data.model.JoinedWorkspace
import com.bukukredit.bukukredit.data.model.SharedBadDebtCustomer
import com.bukukredit.bukukredit.data.model.StaffAllowedAppMode
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.SuperUserBillingConfig
import com.bukukredit.bukukredit.data.model.SuperUserChatMessage
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest
import com.bukukredit.bukukredit.data.model.SuperUserRenewalRequest
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.data.model.WorkspaceInvite
import com.bukukredit.bukukredit.data.model.WorkspaceMember
import com.bukukredit.bukukredit.data.model.WorkspaceRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class WorkspaceAccessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val fallbackLocalUid: String? = null,
    private val fallbackLocalEmail: String? = null
) {
    private fun requireSignedInUid(): String {
        return auth.currentUser?.uid
            ?: fallbackLocalUid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    companion object {
        internal const val GLOBAL_BILLING_CONFIG_TTL_MS = 6L * 60L * 60L * 1000L
        internal const val GLOBAL_APP_UPDATE_TTL_MS = 6L * 60L * 60L * 1000L
        internal const val GLOBAL_SHARED_BAD_DEBT_TTL_MS = 30L * 60L * 1000L
        internal const val MASTER_LICENSES_TTL_MS = 15L * 60L * 1000L
        internal const val MASTER_REQUESTS_TTL_MS = 10L * 60L * 1000L
        internal const val MASTER_RENEWALS_TTL_MS = 10L * 60L * 1000L
        internal const val MASTER_LIST_LIMIT = 200L
        internal const val MASTER_LICENSES_LIMIT = 500L

        @Volatile
        private var lastBillingConfigFetchMs: Long = 0L

        @Volatile
        private var lastAppUpdateFetchMs: Long = 0L

        @Volatile
        private var lastSharedBadDebtFetchMs: Long = 0L

        @Volatile
        private var lastMasterLicensesFetchMs: Long = 0L

        @Volatile
        private var lastMasterRequestsFetchMs: Long = 0L

        @Volatile
        private var lastMasterRenewalsFetchMs: Long = 0L

        fun invalidateGlobalTtlCaches() {
            lastBillingConfigFetchMs = 0L
            lastAppUpdateFetchMs = 0L
            lastSharedBadDebtFetchMs = 0L
            lastMasterLicensesFetchMs = 0L
            lastMasterRequestsFetchMs = 0L
            lastMasterRenewalsFetchMs = 0L
        }
    }

    private fun currentEmailNormalized(): String {
        return (auth.currentUser?.email ?: fallbackLocalEmail).orEmpty().trim().lowercase()
    }

    private fun <T : Any> Flow<List<T>>.catchListWithLocalFallback(
        uid: String,
        path: String,
        query: Query? = null,
        modelClass: Class<T>? = null,
        postProcess: ((List<T>) -> List<T>)? = null
    ): Flow<List<T>> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(error)) {
            com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
        }
        if (firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
        }
        val cached = if (query != null && modelClass != null) {
            withTimeoutOrNull(220L) {
                runCatching {
                    query.get(Source.CACHE).await()
                        .toObjects(modelClass, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrNull()
            }.orEmpty()
        } else {
            emptyList()
        }
        emit(if (postProcess != null) postProcess(cached) else cached)
    }

    private fun <T : Any> Flow<T?>.catchSingleWithLocalFallback(
        uid: String,
        path: String,
        docRef: DocumentReference? = null,
        query: Query? = null,
        modelClass: Class<T>? = null
    ): Flow<T?> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(error)) {
            com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
        }
        if (firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.GET, path)
            }
        }
        val cached: T? = if (modelClass != null) {
            withTimeoutOrNull(220L) {
                runCatching {
                    when {
                        docRef != null -> {
                            val snap = docRef.get(Source.CACHE).await()
                            if (snap.exists()) {
                                snap.toObject(modelClass, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            } else null
                        }
                        query != null -> {
                            query.get(Source.CACHE).await()
                                .toObjects(modelClass, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                                .firstOrNull()
                        }
                        else -> null
                    }
                }.getOrNull()
            }
        } else null
        emit(cached)
    }

    fun observeSelfMembership(workspaceId: String, personalUid: String): Flow<WorkspaceMember?> = flow {
        val uid = requireSignedInUid()
        check(uid == personalUid) { "Sesi pengguna berubah; menolak pembacaan keanggotaan." }
        if (workspaceId == personalUid) {
            emit(
                WorkspaceMember(
                    id = personalUid,
                    workspaceId = workspaceId,
                    memberUid = personalUid,
                    email = currentEmailNormalized(),
                    displayName = auth.currentUser?.displayName.orEmpty().ifBlank { "Pemilik Usaha" },
                    role = WorkspaceRole.SUPER_USER.name,
                    inviteId = "",
                    active = true
                )
            )
            return@flow
        }
        val path = "users/$workspaceId/members/$personalUid"
        val docRef = db.collection("users").document(workspaceId)
            .collection("members").document(personalUid)
        val cachedSnap = withTimeoutOrNull(1_200L) {
            runCatching { docRef.get(Source.CACHE).await() }.getOrNull()
        }
        if (cachedSnap != null && cachedSnap.exists()) {
            val cachedMember = cachedSnap.toObject(WorkspaceMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (cachedMember != null) {
                emit(cachedMember)
            }
        }
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(WorkspaceMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catchSingleWithLocalFallback(uid, path, docRef = docRef, modelClass = WorkspaceMember::class.java)
        )
    }

    fun observeWorkspaceMembers(workspaceId: String, canViewMembers: Boolean): Flow<List<WorkspaceMember>> {
        if (!canViewMembers) return flowOf(emptyList())
        return flow {
            val uid = requireSignedInUid()
            val path = "users/$workspaceId/members"
            val colRef = db.collection("users").document(workspaceId).collection("members")
            emitAll(
                colRef.snapshots()
                    .map { snap ->
                        snap.toObjects(WorkspaceMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.displayName.lowercase() }
                    }
                    .catchListWithLocalFallback(
                        uid = uid,
                        path = path,
                        query = colRef,
                        modelClass = WorkspaceMember::class.java,
                        postProcess = { list -> list.sortedBy { it.displayName.lowercase() } }
                    )
            )
        }
    }

    fun observeJoinedWorkspaces(personalUid: String): Flow<List<JoinedWorkspace>> = flow {
        val uid = requireSignedInUid()
        check(uid == personalUid)
        val path = "users/$personalUid/joinedWorkspaces"
        val colRef = db.collection("users").document(personalUid).collection("joinedWorkspaces")
        emitAll(
            colRef.snapshots()
                .map { snap ->
                    snap.toObjects(JoinedWorkspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.workspaceName.lowercase() }
                }
                .catchListWithLocalFallback(
                    uid = uid,
                    path = path,
                    query = colRef,
                    modelClass = JoinedWorkspace::class.java,
                    postProcess = { list -> list.sortedBy { it.workspaceName.lowercase() } }
                )
        )
    }

    fun observePendingInvitesForCurrentUser(): Flow<List<WorkspaceInvite>> {
        val email = currentEmailNormalized()
        if (email.isBlank()) return flowOf(emptyList())
        return flow {
            val uid = requireSignedInUid()
            val path = "workspaceInvites"
            val query = db.collection("workspaceInvites").whereEqualTo("targetEmail", email)
            emitAll(
                query.snapshots()
                    .map { snap ->
                        snap.toObjects(WorkspaceInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .filter { it.statusEnum() == InviteStatus.PENDING }
                    }
                    .catchListWithLocalFallback(
                        uid = uid,
                        path = path,
                        query = query,
                        modelClass = WorkspaceInvite::class.java,
                        postProcess = { list -> list.filter { it.statusEnum() == InviteStatus.PENDING } }
                    )
            )
        }
    }

    fun observeSentInvites(workspaceId: String, canViewInvites: Boolean): Flow<List<WorkspaceInvite>> {
        if (!canViewInvites) return flowOf(emptyList())
        return flow {
            val uid = requireSignedInUid()
            val path = "workspaceInvites"
            val query = db.collection("workspaceInvites").whereArrayContains("adminUids", uid)
            emitAll(
                query.snapshots()
                    .map { snap ->
                        snap.toObjects(WorkspaceInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .filter { it.workspaceId == workspaceId && it.statusEnum() == InviteStatus.PENDING }
                            .sortedBy { it.targetName.lowercase() }
                    }
                    .catchListWithLocalFallback(
                        uid = uid,
                        path = path,
                        query = query,
                        modelClass = WorkspaceInvite::class.java,
                        postProcess = { list ->
                            list.filter { it.workspaceId == workspaceId && it.statusEnum() == InviteStatus.PENDING }
                                .sortedBy { it.targetName.lowercase() }
                        }
                    )
            )
        }
    }

    suspend fun setActiveWorkspace(personalUid: String, targetWorkspaceId: String): Result<Unit> {
        val path = "users/$personalUid"
        return try {
            val uid = requireSignedInUid()
            check(uid == personalUid)
            val normalized = if (targetWorkspaceId == personalUid) "" else targetWorkspaceId.trim().take(128)
            db.collection("users").document(uid).update(
                mapOf(
                    "activeWorkspaceId" to normalized,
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

    suspend fun inviteMember(
        workspaceId: String,
        workspaceName: String,
        targetEmail: String,
        targetName: String,
        role: WorkspaceRole
    ): Result<Unit> {
        val path = "workspaceInvites"
        return try {
            val uid = requireSignedInUid()
            val cleanEmail = targetEmail.trim().lowercase().take(120)
            val cleanName = targetName.trim().ifEmpty { cleanEmail.substringBefore("@") }.take(80)
            require(cleanEmail.contains("@") && cleanEmail.length >= 3) { "Format email Google tidak valid." }
            val selfEmail = currentEmailNormalized()
            require(cleanEmail != selfEmail) { "Tidak dapat mengundang email Anda sendiri." }

            val adminUids = listOf(workspaceId, uid).distinct().take(20)
            val inviteRef = db.collection("workspaceInvites").document()
            inviteRef.set(
                mapOf(
                    "workspaceId" to workspaceId,
                    "workspaceName" to workspaceName.trim().ifEmpty { "Usaha Kredit" }.take(80),
                    "invitedByUid" to uid,
                    "invitedByEmail" to selfEmail.take(120),
                    "adminUids" to adminUids,
                    "targetEmail" to cleanEmail,
                    "targetName" to cleanName,
                    "role" to role.name,
                    "status" to InviteStatus.PENDING.name,
                    "acceptedUid" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptInvite(invite: WorkspaceInvite): Result<Unit> {
        val path = "users/${invite.workspaceId}/members"
        return try {
            val uid = requireSignedInUid()
            val user = auth.currentUser
            val userEmail = (user?.email ?: invite.targetEmail).trim().lowercase().take(120)
            val displayName = (user?.displayName?.takeIf { it.isNotBlank() } ?: invite.targetName).take(80)

            val batch = db.batch()
            val inviteRef = db.collection("workspaceInvites").document(invite.id)
            val memberRef = db.collection("users").document(invite.workspaceId)
                .collection("members").document(uid)
            val joinedRef = db.collection("users").document(uid)
                .collection("joinedWorkspaces").document(invite.workspaceId)
            val profileRef = db.collection("users").document(uid)

            batch.update(
                inviteRef,
                mapOf(
                    "status" to InviteStatus.ACCEPTED.name,
                    "acceptedUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                memberRef,
                mapOf(
                    "workspaceId" to invite.workspaceId,
                    "memberUid" to uid,
                    "email" to userEmail,
                    "displayName" to displayName,
                    "role" to invite.roleEnum().name,
                    "inviteId" to invite.id,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                joinedRef,
                mapOf(
                    "userId" to uid,
                    "workspaceId" to invite.workspaceId,
                    "workspaceName" to invite.workspaceName.take(80),
                    "role" to invite.roleEnum().name,
                    "inviteId" to invite.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                profileRef,
                mapOf(
                    "activeWorkspaceId" to invite.workspaceId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeInvite(inviteId: String): Result<Unit> {
        val path = "workspaceInvites/$inviteId"
        return try {
            requireSignedInUid()
            db.collection("workspaceInvites").document(inviteId).update(
                mapOf(
                    "status" to InviteStatus.REVOKED.name,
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

    suspend fun updateMemberRole(workspaceId: String, memberUid: String, role: WorkspaceRole): Result<Unit> {
        val path = "users/$workspaceId/members/$memberUid"
        return try {
            requireSignedInUid()
            db.collection("users").document(workspaceId)
                .collection("members").document(memberUid)
                .update(
                    mapOf(
                        "role" to role.name,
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

    suspend fun toggleMemberActive(workspaceId: String, memberUid: String, active: Boolean): Result<Unit> {
        val path = "users/$workspaceId/members/$memberUid"
        return try {
            requireSignedInUid()
            db.collection("users").document(workspaceId)
                .collection("members").document(memberUid)
                .update(
                    mapOf(
                        "active" to active,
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

    suspend fun removeMember(workspaceId: String, memberUid: String): Result<Unit> {
        val path = "users/$workspaceId/members/$memberUid"
        return try {
            requireSignedInUid()
            db.collection("users").document(workspaceId)
                .collection("members").document(memberUid)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveWorkspace(personalUid: String, workspaceId: String): Result<Unit> {
        val path = "users/$personalUid/joinedWorkspaces/$workspaceId"
        return try {
            val uid = requireSignedInUid()
            check(uid == personalUid)
            val batch = db.batch()
            batch.delete(db.collection("users").document(workspaceId).collection("members").document(uid))
            batch.delete(db.collection("users").document(uid).collection("joinedWorkspaces").document(workspaceId))
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "activeWorkspaceId" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Master-Only Super User Licenses & Day-Based Expiry Management ---

    fun observeAllSuperUserLicenses(isMasterOwner: Boolean, forceRefresh: Boolean = false): Flow<List<SuperUserLicense>> {
        if (!isMasterOwner) return flowOf(emptyList())
        return flow {
            val uid = requireSignedInUid()
            val path = "superUserLicenses"
            val query = db.collection("superUserLicenses").limit(MASTER_LICENSES_LIMIT)
            val sortLicenses: (List<SuperUserLicense>) -> List<SuperUserLicense> = { list ->
                list.sortedWith(compareBy<SuperUserLicense> { it.expiresAtMillis }.thenBy { it.displayName.lowercase() })
            }

            val cached = withTimeoutOrNull(400L) {
                runCatching {
                    query.get(Source.CACHE).await()
                        .toObjects(SuperUserLicense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .let(sortLicenses)
                }.getOrNull()
            }.orEmpty()
            emit(cached)

            val now = System.currentTimeMillis()
            val expired = forceRefresh ||
                cached.isEmpty() ||
                lastMasterLicensesFetchMs <= 0L ||
                (now - lastMasterLicensesFetchMs) >= MASTER_LICENSES_TTL_MS
            if (!expired) return@flow

            runCatching {
                val snap = query.get(Source.SERVER).await()
                lastMasterLicensesFetchMs = System.currentTimeMillis()
                snap.toObjects(SuperUserLicense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .let(sortLicenses)
            }.onSuccess { emit(it) }
                .onFailure { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(error)) {
                        com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
                    }
                    if (firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                    }
                }
        }
    }

    fun observeOwnSuperUserLicense(email: String): Flow<SuperUserLicense?> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || StaffAuthConstants.isMasterGoogleAccount(cleanEmail)) {
            return flowOf(null)
        }
        return flow {
            val uid = requireSignedInUid()
            val path = "superUserLicenses"
            val query = db.collection("superUserLicenses").whereEqualTo("email", cleanEmail)
            emitAll(
                query.snapshots()
                    .map { snap ->
                        snap.toObjects(SuperUserLicense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .firstOrNull()
                    }
                    .catchSingleWithLocalFallback(
                        uid = uid,
                        path = path,
                        query = query,
                        modelClass = SuperUserLicense::class.java
                    )
            )
        }
    }

    suspend fun saveSuperUserLicense(
        existingLicenseId: String?,
        email: String,
        displayName: String,
        passwordPlainOrEmpty: String,
        existingPasswordHash: String,
        phone: String,
        notes: String,
        durationDays: Int,
        expiresAtMillis: Long,
        active: Boolean,
        allowedAppMode: StaffAllowedAppMode = StaffAllowedAppMode.BOTH,
        maxStaffAccounts: Int = 0,
        canExportBackup: Boolean = true,
        canUseCalculator: Boolean = true,
        suspendReason: String = "",
        adminTag: String = ""
    ): Result<Unit> {
        val cleanEmail = email.trim().lowercase().take(120)
        val docId = existingLicenseId?.takeIf { it.isNotBlank() }
            ?: StaffAuthConstants.licenseDocumentIdForEmail(cleanEmail)
        val path = "superUserLicenses/$docId"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat mengelola Super User."
            }
            require(cleanEmail.contains("@") && cleanEmail.length >= 3) {
                "Format email Google Super User tidak valid."
            }
            require(!StaffAuthConstants.isMasterGoogleAccount(cleanEmail)) {
                "Akun admin utama sudah memiliki akses permanen tanpa batas waktu."
            }
            val cleanName = displayName.trim().ifEmpty { cleanEmail.substringBefore("@") }.take(80)
            val safeDays = durationDays.coerceIn(1, 3650)
            val safeExpiry = expiresAtMillis.coerceAtLeast(1L)
            val safeMaxStaff = maxStaffAccounts.coerceIn(0, 500)
            val cleanSuspendReason = if (active) "" else suspendReason.trim().take(200)
            val cleanAdminTag = adminTag.trim().take(40)
            val resolvedPasswordHash = when {
                passwordPlainOrEmpty.isNotBlank() -> StaffAuthConstants.sha256(passwordPlainOrEmpty)
                else -> existingPasswordHash.take(128)
            }
            val docRef = db.collection("superUserLicenses").document(docId)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "passwordHash" to resolvedPasswordHash,
                        "phone" to phone.trim().take(30),
                        "notes" to notes.trim().take(200),
                        "durationDays" to safeDays,
                        "expiresAtMillis" to safeExpiry,
                        "active" to active,
                        "allowedAppMode" to allowedAppMode.name,
                        "maxStaffAccounts" to safeMaxStaff,
                        "canExportBackup" to canExportBackup,
                        "canUseCalculator" to canUseCalculator,
                        "suspendReason" to cleanSuspendReason,
                        "adminTag" to cleanAdminTag,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "email" to cleanEmail,
                        "displayName" to cleanName,
                        "passwordHash" to resolvedPasswordHash,
                        "phone" to phone.trim().take(30),
                        "notes" to notes.trim().take(200),
                        "durationDays" to safeDays,
                        "expiresAtMillis" to safeExpiry,
                        "active" to active,
                        "managedByEmail" to StaffAuthConstants.SUPER_USER_ID,
                        "allowedAppMode" to allowedAppMode.name,
                        "maxStaffAccounts" to safeMaxStaff,
                        "canExportBackup" to canExportBackup,
                        "canUseCalculator" to canUseCalculator,
                        "suspendReason" to cleanSuspendReason,
                        "adminTag" to cleanAdminTag,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSuperUserFirebaseAppCheckToken(
        licenseId: String,
        rawToken: String
    ): Result<String> {
        val cleanId = licenseId.trim()
        val cleanToken = rawToken.trim()
        val path = "superUserLicenses/$cleanId"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat mengatur Token Firebase App Check Super User."
            }
            require(cleanId.isNotBlank()) { "ID lisensi Super User tidak valid." }
            if (cleanToken.isNotEmpty()) {
                require(isValidAppCheckDebugUuid(cleanToken)) {
                    "Format token tidak valid. Gunakan UUID 36 karakter dari Firebase Console -> App Check -> Manage debug tokens (bukan Token FCM)."
                }
            }
            db.collection("superUserLicenses").document(cleanId).update(
                mapOf(
                    "firebaseAppCheckDebugToken" to cleanToken,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(cleanToken)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun bulkUpdateSuperUserFirebaseAppCheckToken(
        licenses: List<SuperUserLicense>,
        rawToken: String,
        onlyActive: Boolean
    ): Result<Int> {
        val cleanToken = rawToken.trim()
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat membagikan Token Firebase App Check ke semua Super User."
            }
            if (cleanToken.isNotEmpty()) {
                require(isValidAppCheckDebugUuid(cleanToken)) {
                    "Format token tidak valid. Gunakan UUID 36 karakter dari Firebase Console -> App Check -> Manage debug tokens (bukan Token FCM)."
                }
            }
            val now = System.currentTimeMillis()
            val targets = licenses.filter { lic ->
                lic.id.isNotBlank() && (!onlyActive || lic.isUsable(now))
            }
            if (targets.isEmpty()) return Result.success(0)
            var updated = 0
            targets.forEach { lic ->
                db.collection("superUserLicenses").document(lic.id).update(
                    mapOf(
                        "firebaseAppCheckDebugToken" to cleanToken,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                updated++
            }
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "superUserLicenses")
            Result.failure(e)
        }
    }

    suspend fun extendSuperUserLicenseDays(
        license: SuperUserLicense,
        addDays: Int
    ): Result<Long> {
        val path = "superUserLicenses/${license.id}"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat menambah waktu Super User."
            }
            val safeAdd = addDays.coerceIn(1, 3650)
            val now = System.currentTimeMillis()
            val newExpiry = StaffAuthConstants.computeExtendedExpiryMillis(
                currentExpiresAtMillis = license.expiresAtMillis,
                addDays = safeAdd,
                nowMillis = now
            )
            val newDurationDays = ((newExpiry - now) / StaffAuthConstants.MILLIS_PER_DAY)
                .toInt()
                .coerceIn(1, 3650)
            db.collection("superUserLicenses").document(license.id).update(
                mapOf(
                    "durationDays" to newDurationDays,
                    "expiresAtMillis" to newExpiry,
                    "active" to true,
                    "suspendReason" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(newExpiry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustSuperUserLicenseExpiry(
        licenseId: String,
        newExpiresAtMillis: Long,
        newDurationDays: Int,
        active: Boolean
    ): Result<Long> {
        val path = "superUserLicenses/$licenseId"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat mengatur masa aktif Super User."
            }
            val safeExpiry = newExpiresAtMillis.coerceAtLeast(1L)
            val safeDays = newDurationDays.coerceIn(1, 3650)
            db.collection("superUserLicenses").document(licenseId).update(
                mapOf(
                    "durationDays" to safeDays,
                    "expiresAtMillis" to safeExpiry,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(safeExpiry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resetSuperUserLicensePassword(
        licenseId: String,
        newPasswordPlain: String
    ): Result<Unit> {
        val path = "superUserLicenses/$licenseId"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat mereset sandi Super User."
            }
            require(newPasswordPlain.length >= 4) { "Sandi baru minimal 4 karakter." }
            db.collection("superUserLicenses").document(licenseId).update(
                mapOf(
                    "passwordHash" to StaffAuthConstants.sha256(newPasswordPlain),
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

    suspend fun toggleSuperUserLicenseActive(
        licenseId: String,
        active: Boolean,
        suspendReason: String = ""
    ): Result<Unit> {
        val path = "superUserLicenses/$licenseId"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat mengubah status Super User."
            }
            val cleanReason = if (active) "" else suspendReason.trim().take(200)
            db.collection("superUserLicenses").document(licenseId).update(
                mapOf(
                    "active" to active,
                    "suspendReason" to cleanReason,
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

    suspend fun bulkExtendSuperUserLicenses(
        licenses: List<SuperUserLicense>,
        addDays: Int
    ): Result<Int> {
        val path = "superUserLicenses"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama yang dapat melakukan perpanjangan massal."
            }
            val safeAdd = addDays.coerceIn(1, 3650)
            val targets = licenses.filter { it.id.isNotBlank() }
            if (targets.isEmpty()) return Result.success(0)
            val now = System.currentTimeMillis()
            targets.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { lic ->
                    val newExpiry = StaffAuthConstants.computeExtendedExpiryMillis(
                        currentExpiresAtMillis = lic.expiresAtMillis,
                        addDays = safeAdd,
                        nowMillis = now
                    )
                    val newDurationDays = ((newExpiry - now) / StaffAuthConstants.MILLIS_PER_DAY)
                        .toInt()
                        .coerceIn(1, 3650)
                    val ref = db.collection("superUserLicenses").document(lic.id)
                    batch.update(
                        ref,
                        mapOf(
                            "durationDays" to newDurationDays,
                            "expiresAtMillis" to newExpiry,
                            "active" to true,
                            "suspendReason" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun bulkDeactivateExpiredSuperUsers(licenses: List<SuperUserLicense>): Result<Int> {
        val path = "superUserLicenses"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama yang dapat menonaktifkan akun habis massal."
            }
            val now = System.currentTimeMillis()
            val targets = licenses.filter { it.id.isNotBlank() && it.active && it.isExpired(now) }
            if (targets.isEmpty()) return Result.success(0)
            targets.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { lic ->
                    val ref = db.collection("superUserLicenses").document(lic.id)
                    batch.update(
                        ref,
                        mapOf(
                            "active" to false,
                            "suspendReason" to "Dinonaktifkan otomatis karena masa aktif habis.",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSuperUserLicense(licenseId: String): Result<Unit> {
        val path = "superUserLicenses/$licenseId"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat menghapus Super User."
            }
            db.collection("superUserLicenses").document(licenseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Super User Registration Requests (Login Form -> Master Owner saputragadel@gmail.com) ---

    fun observeAllSuperUserRequests(isMasterOwner: Boolean, forceRefresh: Boolean = false): Flow<List<SuperUserRegistrationRequest>> {
        if (!isMasterOwner) return flowOf(emptyList())
        return flow {
            val uid = requireSignedInUid()
            val path = "superUserRequests"
            val query = db.collection("superUserRequests").limit(MASTER_LIST_LIMIT)
            val sortRequests: (List<SuperUserRegistrationRequest>) -> List<SuperUserRegistrationRequest> = { list ->
                list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

            val cached = withTimeoutOrNull(400L) {
                runCatching {
                    query.get(Source.CACHE).await()
                        .toObjects(
                            SuperUserRegistrationRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).let(sortRequests)
                }.getOrNull()
            }.orEmpty()
            emit(cached)

            val now = System.currentTimeMillis()
            val expired = forceRefresh ||
                cached.isEmpty() ||
                lastMasterRequestsFetchMs <= 0L ||
                (now - lastMasterRequestsFetchMs) >= MASTER_REQUESTS_TTL_MS
            if (!expired) return@flow

            runCatching {
                val snap = query.get(Source.SERVER).await()
                lastMasterRequestsFetchMs = System.currentTimeMillis()
                snap.toObjects(
                    SuperUserRegistrationRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).let(sortRequests)
            }.onSuccess { emit(it) }
                .onFailure { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(error)) {
                        com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
                    }
                    if (firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                    }
                }
        }
    }

    fun observeOwnSuperUserRequests(
        personalUid: String,
        isMasterOwner: Boolean
    ): Flow<List<SuperUserRegistrationRequest>> {
        if (isMasterOwner || personalUid.isBlank()) return flowOf(emptyList())
        return flow {
            val uid = requireSignedInUid()
            check(uid == personalUid)
            val path = "superUserRequests"
            val query = db.collection("superUserRequests").whereEqualTo("requesterUid", uid)
            emitAll(
                query.snapshots()
                    .map { snap ->
                        snap.toObjects(
                            SuperUserRegistrationRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }
                    .catchListWithLocalFallback(
                        uid = uid,
                        path = path,
                        query = query,
                        modelClass = SuperUserRegistrationRequest::class.java,
                        postProcess = { list -> list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } }
                    )
            )
        }
    }

    suspend fun submitSuperUserRequest(
        emailInput: String,
        displayName: String,
        passwordPlain: String,
        requestedDays: Int,
        whatsappNumber: String
    ): Result<Unit> {
        val path = "superUserRequests"
        return try {
            val uid = requireSignedInUid()
            val signedInEmail = currentEmailNormalized()
            val cleanInputEmail = emailInput.trim().lowercase()
            require(signedInEmail.contains("@") && signedInEmail.length >= 3) {
                "Email akun Google aktif tidak ditemukan."
            }
            require(!StaffAuthConstants.isMasterGoogleAccount(signedInEmail)) {
                "Akun admin utama sudah aktif permanen dan tidak perlu mendaftar."
            }
            require(cleanInputEmail.isEmpty() || cleanInputEmail == signedInEmail) {
                "Email pendaftaran harus sama dengan akun Google yang sedang login ($signedInEmail)."
            }
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Nama wajib diisi." }
            require(passwordPlain.length >= 4) { "Sandi minimal 4 karakter." }
            val safeDays = requestedDays.coerceIn(1, 3650)
            val cleanWa = whatsappNumber.trim().take(30)
            require(cleanWa.length >= 4) { "Nomor WhatsApp wajib diisi dengan benar." }

            // Bersihkan pengajuan PENDING sebelumnya milik akun yang sama agar tidak menumpuk duplikat di antrean
            runCatching {
                val existingPending = db.collection("superUserRequests")
                    .whereEqualTo("requesterUid", uid)
                    .get()
                    .await()
                val stalePendingDocs = existingPending.documents.filter { doc ->
                    doc.getString("status").equals(SuperUserRequestStatus.PENDING.name, ignoreCase = true)
                }
                if (stalePendingDocs.isNotEmpty()) {
                    val cleanupBatch = db.batch()
                    stalePendingDocs.forEach { cleanupBatch.delete(it.reference) }
                    cleanupBatch.commit().await()
                }
            }

            val reqRef = db.collection("superUserRequests").document()
            reqRef.set(
                mapOf(
                    "requesterUid" to uid,
                    "email" to signedInEmail.take(120),
                    "displayName" to cleanName,
                    "passwordHash" to StaffAuthConstants.sha256(passwordPlain),
                    "requestedDays" to safeDays,
                    "whatsappNumber" to cleanWa,
                    "status" to SuperUserRequestStatus.PENDING.name,
                    "reviewedByEmail" to "",
                    "reviewedAtMillis" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveSuperUserRequest(
        request: SuperUserRegistrationRequest,
        overrideDays: Int? = null,
        allowedAppMode: StaffAllowedAppMode = StaffAllowedAppMode.BOTH,
        maxStaffAccounts: Int = 0,
        canExportBackup: Boolean = true,
        canUseCalculator: Boolean = true,
        adminTag: String = "",
        adminNotes: String = ""
    ): Result<Long> {
        val cleanEmail = request.email.trim().lowercase().take(120)
        val licenseDocId = StaffAuthConstants.licenseDocumentIdForEmail(cleanEmail)
        val path = "superUserRequests/${request.id}"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat menerima pendaftaran Super User."
            }
            val grantedDays = (overrideDays ?: request.requestedDays).coerceIn(1, 3650)
            val safeMaxStaff = maxStaffAccounts.coerceIn(0, 500)
            val cleanTag = adminTag.trim().take(40)
            val defaultNote = "Disetujui dari pendaftaran Super User ($grantedDays hari)"
            val finalNotes = adminNotes.trim().ifBlank { defaultNote }.take(200)
            val now = System.currentTimeMillis()
            val licenseRef = db.collection("superUserLicenses").document(licenseDocId)
            val existingLicenseSnap = licenseRef.get().await()
            val existingExpiry = if (existingLicenseSnap.exists()) {
                (existingLicenseSnap.get("expiresAtMillis") as? Number)?.toLong() ?: 0L
            } else 0L
            val newExpiry = StaffAuthConstants.computeExtendedExpiryMillis(
                currentExpiresAtMillis = existingExpiry,
                addDays = grantedDays,
                nowMillis = now
            )
            val effectiveDurationDays = ((newExpiry - now) / StaffAuthConstants.MILLIS_PER_DAY)
                .toInt()
                .coerceIn(1, 3650)

            val batch = db.batch()
            if (existingLicenseSnap.exists()) {
                batch.update(
                    licenseRef,
                    mapOf(
                        "displayName" to request.displayName.trim().ifEmpty { cleanEmail.substringBefore("@") }.take(80),
                        "passwordHash" to request.passwordHash.take(128),
                        "phone" to request.whatsappNumber.trim().take(30),
                        "notes" to finalNotes,
                        "durationDays" to effectiveDurationDays,
                        "expiresAtMillis" to newExpiry,
                        "active" to true,
                        "allowedAppMode" to allowedAppMode.name,
                        "maxStaffAccounts" to safeMaxStaff,
                        "canExportBackup" to canExportBackup,
                        "canUseCalculator" to canUseCalculator,
                        "suspendReason" to "",
                        "adminTag" to cleanTag,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    licenseRef,
                    mapOf(
                        "email" to cleanEmail,
                        "displayName" to request.displayName.trim().ifEmpty { cleanEmail.substringBefore("@") }.take(80),
                        "passwordHash" to request.passwordHash.take(128),
                        "phone" to request.whatsappNumber.trim().take(30),
                        "notes" to finalNotes,
                        "durationDays" to grantedDays,
                        "expiresAtMillis" to newExpiry,
                        "active" to true,
                        "allowedAppMode" to allowedAppMode.name,
                        "maxStaffAccounts" to safeMaxStaff,
                        "canExportBackup" to canExportBackup,
                        "canUseCalculator" to canUseCalculator,
                        "suspendReason" to "",
                        "adminTag" to cleanTag,
                        "managedByEmail" to StaffAuthConstants.SUPER_USER_ID,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (request.id.isNotBlank() && request.statusEnum() == SuperUserRequestStatus.PENDING) {
                val reqRef = db.collection("superUserRequests").document(request.id)
                batch.update(
                    reqRef,
                    mapOf(
                        "status" to SuperUserRequestStatus.APPROVED.name,
                        "reviewedByEmail" to StaffAuthConstants.SUPER_USER_ID,
                        "reviewedAtMillis" to now,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(newExpiry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectSuperUserRequest(requestId: String): Result<Unit> {
        val path = "superUserRequests/$requestId"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat menolak pendaftaran Super User."
            }
            db.collection("superUserRequests").document(requestId).update(
                mapOf(
                    "status" to SuperUserRequestStatus.REJECTED.name,
                    "reviewedByEmail" to StaffAuthConstants.SUPER_USER_ID,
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

    /**
     * Blocks a newly registered (auto-active 7-day) Super User immediately by BOTH marking the
     * registration request as REJECTED and writing an inactive (`active = false`) license document
     * under `superUserLicenses/{emailHash}` so they cannot re-register to bypass the block.
     */
    suspend fun blockSuperUserRequest(
        request: SuperUserRegistrationRequest,
        reason: String = ""
    ): Result<Unit> {
        val cleanEmail = request.email.trim().lowercase().take(120)
        val licenseDocId = StaffAuthConstants.licenseDocumentIdForEmail(cleanEmail)
        val path = "superUserRequests/${request.id}"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat memblokir Super User."
            }
            val now = System.currentTimeMillis()
            val cleanReason = reason.trim().ifBlank { "Akses diblokir oleh Super User Utama" }.take(200)
            val licenseRef = db.collection("superUserLicenses").document(licenseDocId)
            val existingLicSnap = licenseRef.get().await()
            val batch = db.batch()
            if (existingLicSnap.exists()) {
                batch.update(
                    licenseRef,
                    mapOf(
                        "active" to false,
                        "suspendReason" to cleanReason,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val createdMs = request.createdAt?.toDate()?.time?.takeIf { it > 0L } ?: now
                val autoExpiry = createdMs + StaffAuthConstants.AUTO_TRIAL_SUPER_USER_DAYS.toLong() * StaffAuthConstants.MILLIS_PER_DAY
                batch.set(
                    licenseRef,
                    mapOf(
                        "email" to cleanEmail,
                        "displayName" to request.displayName.trim().ifEmpty { cleanEmail.substringBefore("@") }.take(80),
                        "passwordHash" to request.passwordHash.take(128),
                        "phone" to request.whatsappNumber.trim().take(30),
                        "notes" to "Diblokir dari pendaftaran otomatis 7 hari",
                        "durationDays" to StaffAuthConstants.AUTO_TRIAL_SUPER_USER_DAYS,
                        "expiresAtMillis" to autoExpiry.coerceAtLeast(1L),
                        "active" to false,
                        "allowedAppMode" to StaffAllowedAppMode.BOTH.name,
                        "maxStaffAccounts" to 0,
                        "canExportBackup" to true,
                        "canUseCalculator" to true,
                        "suspendReason" to cleanReason,
                        "adminTag" to "DIBLOKIR",
                        "managedByEmail" to StaffAuthConstants.SUPER_USER_ID,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (request.id.isNotBlank() && request.statusEnum() == SuperUserRequestStatus.PENDING) {
                val reqRef = db.collection("superUserRequests").document(request.id)
                batch.update(
                    reqRef,
                    mapOf(
                        "status" to SuperUserRequestStatus.REJECTED.name,
                        "reviewedByEmail" to StaffAuthConstants.SUPER_USER_ID,
                        "reviewedAtMillis" to now,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSuperUserRegistrationRequest(requestId: String): Result<Unit> {
        val path = "superUserRequests/$requestId"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya admin utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat menghapus riwayat pendaftaran."
            }
            require(requestId.isNotBlank()) { "ID pendaftaran tidak valid." }
            db.collection("superUserRequests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Super User Chat (Master-Only Broadcast & Direct Chat with All Super Users) ---

    fun observeSuperUserChats(
        isMasterOwner: Boolean,
        currentEmail: String
    ): Flow<List<SuperUserChatMessage>> {
        val cleanEmail = currentEmail.trim().lowercase()
        if (!isMasterOwner && (cleanEmail.length < 3 || !cleanEmail.contains("@"))) {
            return flowOf(emptyList())
        }
        return flow {
            val uid = requireSignedInUid()
            val path = "superUserChats"
            if (isMasterOwner) {
                val query = db.collection("superUserChats")
                    .orderBy("sentAtMillis", Query.Direction.DESCENDING)
                    .limit(MASTER_LIST_LIMIT)
                val sortChats: (List<SuperUserChatMessage>) -> List<SuperUserChatMessage> = { list ->
                    list.sortedBy { it.effectiveTimestampMillis() }
                }
                emitAll(
                    query.snapshots()
                        .map { snap ->
                            snap.toObjects(
                                SuperUserChatMessage::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            ).let(sortChats)
                        }
                        .catchListWithLocalFallback(
                            uid = uid,
                            path = path,
                            query = query,
                            modelClass = SuperUserChatMessage::class.java,
                            postProcess = sortChats
                        )
                )
            } else {
                val broadcastQuery = db.collection("superUserChats")
                    .whereArrayContains("visibleToEmails", StaffAuthConstants.SUPER_USER_CHAT_ALL)
                val broadcastFlow = broadcastQuery
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(
                            SuperUserChatMessage::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catchListWithLocalFallback(
                        uid = uid,
                        path = path,
                        query = broadcastQuery,
                        modelClass = SuperUserChatMessage::class.java
                    )

                val directQuery = db.collection("superUserChats")
                    .whereArrayContains("visibleToEmails", cleanEmail)
                val directFlow = directQuery
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(
                            SuperUserChatMessage::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catchListWithLocalFallback(
                        uid = uid,
                        path = path,
                        query = directQuery,
                        modelClass = SuperUserChatMessage::class.java
                    )

                emitAll(
                    combine(broadcastFlow, directFlow) { broadcasts, directs ->
                        (broadcasts + directs)
                            .associateBy { it.id }
                            .values
                            .sortedBy { it.effectiveTimestampMillis() }
                    }
                )
            }
        }
    }

    suspend fun sendSuperUserChat(
        targetEmail: String,
        targetName: String,
        senderDisplayName: String,
        messageText: String,
        mediaType: ChatMediaType = ChatMediaType.NONE,
        mediaBase64: String = "",
        videoThumbBase64: String = "",
        mediaFileName: String = "",
        mediaDurationMs: Long = 0L,
        isAutoReply: Boolean = false
    ): Result<Unit> {
        val path = "superUserChats"
        return try {
            val uid = requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(selfEmail.length >= 3 && selfEmail.contains("@")) {
                "Email akun Google tidak valid."
            }
            val cleanText = messageText.trim().take(1000)
            val cleanMediaBase64 = if (mediaType == ChatMediaType.NONE) "" else mediaBase64.trim().take(700_000)
            val cleanThumbBase64 = if (mediaType == ChatMediaType.VIDEO) videoThumbBase64.trim().take(100_000) else ""
            val cleanFileName = if (mediaType == ChatMediaType.NONE) "" else mediaFileName.trim().take(120)
            val safeDurationMs = if (mediaType == ChatMediaType.VIDEO) mediaDurationMs.coerceIn(0L, 3_600_000L) else 0L
            val hasMedia = mediaType != ChatMediaType.NONE && cleanMediaBase64.length >= 16
            require(cleanText.isNotEmpty() || hasMedia) { "Pesan atau media tidak boleh kosong." }

            val isMaster = StaffAuthConstants.isMasterGoogleAccount(selfEmail)
            val resolvedTargetEmail: String
            val resolvedTargetName: String
            val visibleTo: List<String>

            if (isMaster) {
                val rawTarget = targetEmail.trim()
                if (rawTarget.isEmpty() || rawTarget.equals(StaffAuthConstants.SUPER_USER_CHAT_ALL, ignoreCase = true)) {
                    resolvedTargetEmail = StaffAuthConstants.SUPER_USER_CHAT_ALL
                    resolvedTargetName = "Semua Super User"
                    visibleTo = listOf(StaffAuthConstants.SUPER_USER_ID, StaffAuthConstants.SUPER_USER_CHAT_ALL)
                } else {
                    val cleanTarget = rawTarget.lowercase().take(120)
                    require(cleanTarget.length >= 3 && cleanTarget.contains("@")) {
                        "Email Super User tujuan tidak valid."
                    }
                    resolvedTargetEmail = cleanTarget
                    resolvedTargetName = targetName.trim().ifEmpty { cleanTarget.substringBefore("@") }.take(80)
                    visibleTo = listOf(StaffAuthConstants.SUPER_USER_ID, cleanTarget)
                }
            } else {
                // Non-master Super Users can NEVER broadcast or message other Super Users — only private reply to master
                val requested = targetEmail.trim()
                require(
                    requested.isEmpty() ||
                        requested.equals(StaffAuthConstants.SUPER_USER_ID, ignoreCase = true)
                ) {
                    "Hanya Admin Utama yang dapat mengirim chat ke semua Super User."
                }
                resolvedTargetEmail = StaffAuthConstants.SUPER_USER_ID
                resolvedTargetName = "Admin Utama"
                visibleTo = listOf(StaffAuthConstants.SUPER_USER_ID, selfEmail)
            }

            val cleanSenderName = senderDisplayName.trim()
                .ifEmpty { if (isMaster) "Admin Utama" else selfEmail.substringBefore("@") }
                .take(80)
            val now = System.currentTimeMillis().coerceAtLeast(1L)

            val docRef = db.collection("superUserChats").document()
            docRef.set(
                mapOf(
                    "senderUid" to uid,
                    "senderEmail" to selfEmail.take(120),
                    "senderName" to cleanSenderName,
                    "targetEmail" to resolvedTargetEmail,
                    "targetName" to resolvedTargetName,
                    "visibleToEmails" to visibleTo,
                    "messageText" to cleanText,
                    "mediaType" to (if (hasMedia) mediaType.name else ChatMediaType.NONE.name),
                    "mediaBase64" to cleanMediaBase64,
                    "videoThumbBase64" to cleanThumbBase64,
                    "mediaFileName" to cleanFileName,
                    "mediaDurationMs" to safeDurationMs,
                    "readByEmails" to emptyList<String>(),
                    "readAtMillis" to 0L,
                    "isAutoReply" to (isMaster && isAutoReply),
                    "sentAtMillis" to now,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markSuperUserChatsRead(messageIds: List<String>): Result<Unit> {
        val cleanIds = messageIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return Result.success(Unit)
        val path = "superUserChats"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            if (selfEmail.length < 3 || !selfEmail.contains("@")) return Result.success(Unit)
            val now = System.currentTimeMillis()
            cleanIds.chunked(300).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { msgId ->
                    val ref = db.collection("superUserChats").document(msgId)
                    batch.update(
                        ref,
                        mapOf(
                            "readByEmails" to FieldValue.arrayUnion(selfEmail),
                            "readAtMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSuperUserChat(messageId: String): Result<Unit> {
        val path = "superUserChats/$messageId"
        return try {
            requireSignedInUid()
            db.collection("superUserChats").document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Super User Rental Payment Settings & Extension Proof Submissions ---

    fun observeSuperUserBillingConfig(forceRefresh: Boolean = false): Flow<SuperUserBillingConfig?> = flow {
        val uid = requireSignedInUid()
        val path = "superUserBillingConfig/default"
        val docRef = db.collection("superUserBillingConfig").document("default")

        val cached = withTimeoutOrNull(400L) {
            runCatching {
                val snap = docRef.get(Source.CACHE).await()
                if (snap.exists()) {
                    snap.toObject(
                        SuperUserBillingConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else null
            }.getOrNull()
        }
        emit(cached)

        val now = System.currentTimeMillis()
        val cacheExpired = forceRefresh ||
            cached == null ||
            lastBillingConfigFetchMs <= 0L ||
            (now - lastBillingConfigFetchMs) >= GLOBAL_BILLING_CONFIG_TTL_MS
        if (!cacheExpired) return@flow

        runCatching {
            val serverSnap = docRef.get(Source.SERVER).await()
            lastBillingConfigFetchMs = System.currentTimeMillis()
            if (serverSnap.exists()) {
                serverSnap.toObject(
                    SuperUserBillingConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null
        }.onSuccess { serverValue ->
            emit(serverValue)
        }.onFailure { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(error)) {
                com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
            }
            if (firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                }
            }
        }
    }

    suspend fun saveSuperUserBillingConfig(
        bankName: String,
        accountNumber: String,
        accountHolderName: String,
        otherPaymentMethods: String,
        priceNote: String,
        dailyPriceRupiah: Long,
        whatsappContact: String,
        qrisPhotoBase64: String
    ): Result<Unit> {
        val path = "superUserBillingConfig/default"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya Admin Utama yang dapat mengubah pengaturan pembayaran sewa Super User."
            }
            val cleanBank = bankName.trim().take(80)
            val cleanAccNo = accountNumber.trim().take(60)
            val cleanHolder = accountHolderName.trim().take(80)
            val cleanOther = otherPaymentMethods.trim().take(600)
            val cleanPrice = priceNote.trim().take(600)
            val safeDailyPrice = dailyPriceRupiah.coerceIn(0L, 100_000_000L)
            val cleanWa = whatsappContact.trim().take(30)
            val cleanQris = qrisPhotoBase64.take(250_000)
            require(safeDailyPrice > 0L || cleanAccNo.isNotEmpty() || cleanOther.isNotEmpty() || cleanQris.isNotEmpty()) {
                "Isi minimal Harga Sewa Per Hari, Nomor Rekening, Metode Pembayaran Lainnya, atau Foto QRIS."
            }

            val docRef = db.collection("superUserBillingConfig").document("default")
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "bankName" to cleanBank,
                        "accountNumber" to cleanAccNo,
                        "accountHolderName" to cleanHolder,
                        "otherPaymentMethods" to cleanOther,
                        "priceNote" to cleanPrice,
                        "dailyPriceRupiah" to safeDailyPrice,
                        "whatsappContact" to cleanWa,
                        "qrisPhotoBase64" to cleanQris,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "bankName" to cleanBank,
                        "accountNumber" to cleanAccNo,
                        "accountHolderName" to cleanHolder,
                        "otherPaymentMethods" to cleanOther,
                        "priceNote" to cleanPrice,
                        "dailyPriceRupiah" to safeDailyPrice,
                        "whatsappContact" to cleanWa,
                        "qrisPhotoBase64" to cleanQris,
                        "managedByEmail" to StaffAuthConstants.SUPER_USER_ID,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSuperUserGlobalControls(
        allowNewRegistrations: Boolean,
        defaultTrialDays: Int,
        maintenanceMode: Boolean,
        maintenanceMessage: String,
        globalAnnouncement: String,
        expiryWarningDays: Int
    ): Result<Unit> {
        val path = "superUserBillingConfig/default"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya Admin Utama yang dapat mengubah kebijakan global Super User."
            }
            val safeTrialDays = defaultTrialDays.coerceIn(1, 365)
            val safeWarningDays = expiryWarningDays.coerceIn(1, 30)
            val cleanMaintMsg = maintenanceMessage.trim().take(300)
            val cleanAnnouncement = globalAnnouncement.trim().take(400)
            val docRef = db.collection("superUserBillingConfig").document("default")
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "allowNewRegistrations" to allowNewRegistrations,
                        "defaultTrialDays" to safeTrialDays,
                        "maintenanceMode" to maintenanceMode,
                        "maintenanceMessage" to cleanMaintMsg,
                        "globalAnnouncement" to cleanAnnouncement,
                        "expiryWarningDays" to safeWarningDays,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "bankName" to "",
                        "accountNumber" to "",
                        "accountHolderName" to "",
                        "otherPaymentMethods" to "",
                        "priceNote" to "",
                        "dailyPriceRupiah" to 0L,
                        "whatsappContact" to "",
                        "qrisPhotoBase64" to "",
                        "managedByEmail" to StaffAuthConstants.SUPER_USER_ID,
                        "allowNewRegistrations" to allowNewRegistrations,
                        "defaultTrialDays" to safeTrialDays,
                        "maintenanceMode" to maintenanceMode,
                        "maintenanceMessage" to cleanMaintMsg,
                        "globalAnnouncement" to cleanAnnouncement,
                        "expiryWarningDays" to safeWarningDays,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMasterAutoReplyConfig(
        enabled: Boolean,
        message: String
    ): Result<Unit> {
        val path = "superUserBillingConfig/default"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya Super User Utama yang dapat mengatur balas otomatis chat."
            }
            val cleanMsg = message.trim()
                .ifEmpty { SuperUserBillingConfig.DEFAULT_MASTER_AUTO_REPLY }
                .take(500)
            val docRef = db.collection("superUserBillingConfig").document("default")
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "autoReplyEnabled" to enabled,
                        "autoReplyMessage" to cleanMsg,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "bankName" to "",
                        "accountNumber" to "",
                        "accountHolderName" to "",
                        "otherPaymentMethods" to "",
                        "priceNote" to "",
                        "dailyPriceRupiah" to 0L,
                        "whatsappContact" to "",
                        "qrisPhotoBase64" to "",
                        "managedByEmail" to StaffAuthConstants.SUPER_USER_ID,
                        "autoReplyEnabled" to enabled,
                        "autoReplyMessage" to cleanMsg,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun approveSuperUserRenewalById(renewalId: String): Result<Long> {
        val path = "superUserRenewalRequests/$renewalId"
        return try {
            requireSignedInUid()
            val snap = db.collection("superUserRenewalRequests").document(renewalId).get().await()
            val req = snap.toObject(SuperUserRenewalRequest::class.java)
                ?: return Result.failure(IllegalStateException("Pengajuan perpanjangan tidak ditemukan."))
            if (req.statusEnum() != SuperUserRequestStatus.PENDING) {
                return Result.failure(IllegalStateException("Pengajuan ini sudah diproses sebelumnya."))
            }
            approveSuperUserRenewalRequest(req, null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun approveSuperUserRequestById(requestId: String): Result<Long> {
        val path = "superUserRequests/$requestId"
        return try {
            requireSignedInUid()
            val snap = db.collection("superUserRequests").document(requestId).get().await()
            val req = snap.toObject(SuperUserRegistrationRequest::class.java)
                ?: return Result.failure(IllegalStateException("Pendaftaran Super User tidak ditemukan."))
            if (req.statusEnum() != SuperUserRequestStatus.PENDING) {
                return Result.failure(IllegalStateException("Pendaftaran ini sudah diproses sebelumnya."))
            }
            approveSuperUserRequest(req, null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun extendSuperUserLicenseById(licenseId: String, addDays: Int = 30): Result<Long> {
        val path = "superUserLicenses/$licenseId"
        return try {
            requireSignedInUid()
            val snap = db.collection("superUserLicenses").document(licenseId).get().await()
            val lic = snap.toObject(SuperUserLicense::class.java)
                ?: return Result.failure(IllegalStateException("Lisensi Super User tidak ditemukan."))
            extendSuperUserLicenseDays(lic, addDays)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun acceptWorkspaceInviteById(inviteId: String): Result<Unit> {
        val path = "workspaceInvites/$inviteId"
        return try {
            requireSignedInUid()
            val snap = db.collection("workspaceInvites").document(inviteId).get().await()
            val invite = snap.toObject(WorkspaceInvite::class.java)
                ?: return Result.failure(IllegalStateException("Undangan workspace tidak ditemukan."))
            if (invite.statusEnum() != InviteStatus.PENDING) {
                return Result.failure(IllegalStateException("Undangan ini sudah tidak berlaku."))
            }
            acceptInvite(invite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeAllSuperUserRenewals(isMasterOwner: Boolean): Flow<List<SuperUserRenewalRequest>> {
        if (!isMasterOwner) return flowOf(emptyList())
        return flow {
            val uid = requireSignedInUid()
            val path = "superUserRenewalRequests"
            val colRef = db.collection("superUserRenewalRequests")
            emitAll(
                colRef.snapshots()
                    .map { snap ->
                        snap.toObjects(
                            SuperUserRenewalRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }
                    .catchListWithLocalFallback(
                        uid = uid,
                        path = path,
                        query = colRef,
                        modelClass = SuperUserRenewalRequest::class.java,
                        postProcess = { list -> list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } }
                    )
            )
        }
    }

    fun observeOwnSuperUserRenewals(
        personalUid: String,
        isMasterOwner: Boolean
    ): Flow<List<SuperUserRenewalRequest>> {
        if (isMasterOwner || personalUid.isBlank()) return flowOf(emptyList())
        return flow {
            val uid = requireSignedInUid()
            check(uid == personalUid)
            val path = "superUserRenewalRequests"
            val query = db.collection("superUserRenewalRequests").whereEqualTo("requesterUid", uid)
            emitAll(
                query.snapshots()
                    .map { snap ->
                        snap.toObjects(
                            SuperUserRenewalRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }
                    .catchListWithLocalFallback(
                        uid = uid,
                        path = path,
                        query = query,
                        modelClass = SuperUserRenewalRequest::class.java,
                        postProcess = { list -> list.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L } }
                    )
            )
        }
    }

    suspend fun submitSuperUserRenewalRequest(
        displayName: String,
        requestedDays: Int,
        amountPaid: Long,
        paymentMethod: String,
        senderAccountName: String,
        notes: String,
        proofPhotoBase64: String
    ): Result<Unit> {
        val path = "superUserRenewalRequests"
        return try {
            val uid = requireSignedInUid()
            val signedInEmail = currentEmailNormalized()
            require(signedInEmail.contains("@") && signedInEmail.length >= 3) {
                "Email akun Google aktif tidak ditemukan."
            }
            require(!StaffAuthConstants.isMasterGoogleAccount(signedInEmail)) {
                "Akun Admin Utama sudah aktif permanen tanpa batas sewa."
            }
            val cleanProof = proofPhotoBase64.trim().take(300_000)
            require(cleanProof.length >= 10) {
                "Foto bukti pembayaran wajib diunggah terlebih dahulu."
            }
            val cleanName = displayName.trim()
                .ifEmpty { auth.currentUser?.displayName?.trim().orEmpty() }
                .ifEmpty { signedInEmail.substringBefore("@") }
                .take(80)
            val safeDays = requestedDays.coerceIn(1, 3650)
            val safeAmount = amountPaid.coerceAtLeast(0L)
            val cleanMethod = paymentMethod.trim().ifEmpty { "Transfer Bank" }.take(60)

            val docRef = db.collection("superUserRenewalRequests").document()
            docRef.set(
                mapOf(
                    "requesterUid" to uid,
                    "email" to signedInEmail.take(120),
                    "displayName" to cleanName,
                    "requestedDays" to safeDays,
                    "amountPaid" to safeAmount,
                    "paymentMethod" to cleanMethod,
                    "senderAccountName" to senderAccountName.trim().take(80),
                    "notes" to notes.trim().take(300),
                    "proofPhotoBase64" to cleanProof,
                    "status" to SuperUserRequestStatus.PENDING.name,
                    "reviewedByEmail" to "",
                    "reviewedAtMillis" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveSuperUserRenewalRequest(
        request: SuperUserRenewalRequest,
        overrideDays: Int? = null
    ): Result<Long> {
        val cleanEmail = request.email.trim().lowercase().take(120)
        val licenseDocId = StaffAuthConstants.licenseDocumentIdForEmail(cleanEmail)
        val path = "superUserRenewalRequests/${request.id}"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya Admin Utama yang dapat menyetujui perpanjangan sewa Super User."
            }
            val grantedDays = (overrideDays ?: request.requestedDays).coerceIn(1, 3650)
            val now = System.currentTimeMillis()
            val licenseRef = db.collection("superUserLicenses").document(licenseDocId)
            val existingLicenseSnap = licenseRef.get().await()
            val existingExpiry = if (existingLicenseSnap.exists()) {
                (existingLicenseSnap.get("expiresAtMillis") as? Number)?.toLong() ?: 0L
            } else 0L
            val newExpiry = StaffAuthConstants.computeExtendedExpiryMillis(
                currentExpiresAtMillis = existingExpiry,
                addDays = grantedDays,
                nowMillis = now
            )
            val effectiveDurationDays = ((newExpiry - now) / StaffAuthConstants.MILLIS_PER_DAY)
                .toInt()
                .coerceIn(1, 3650)

            val batch = db.batch()
            if (existingLicenseSnap.exists()) {
                batch.update(
                    licenseRef,
                    mapOf(
                        "notes" to "Perpanjangan sewa +$grantedDays hari (${request.paymentMethod})".take(200),
                        "durationDays" to effectiveDurationDays,
                        "expiresAtMillis" to newExpiry,
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    licenseRef,
                    mapOf(
                        "email" to cleanEmail,
                        "displayName" to request.displayName.trim().ifEmpty { cleanEmail.substringBefore("@") }.take(80),
                        "passwordHash" to "",
                        "phone" to "",
                        "notes" to "Perpanjangan sewa +$grantedDays hari (${request.paymentMethod})".take(200),
                        "durationDays" to grantedDays,
                        "expiresAtMillis" to newExpiry,
                        "active" to true,
                        "managedByEmail" to StaffAuthConstants.SUPER_USER_ID,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val reqRef = db.collection("superUserRenewalRequests").document(request.id)
            batch.update(
                reqRef,
                mapOf(
                    "status" to SuperUserRequestStatus.APPROVED.name,
                    "reviewedByEmail" to StaffAuthConstants.SUPER_USER_ID,
                    "reviewedAtMillis" to now,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(newExpiry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectSuperUserRenewalRequest(renewalId: String): Result<Unit> {
        val path = "superUserRenewalRequests/$renewalId"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya Admin Utama yang dapat menolak perpanjangan sewa Super User."
            }
            db.collection("superUserRenewalRequests").document(renewalId).update(
                mapOf(
                    "status" to SuperUserRequestStatus.REJECTED.name,
                    "reviewedByEmail" to StaffAuthConstants.SUPER_USER_ID,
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

    suspend fun deleteSuperUserRenewalRequest(renewalId: String): Result<Unit> {
        val path = "superUserRenewalRequests/$renewalId"
        return try {
            requireSignedInUid()
            require(renewalId.isNotBlank()) { "ID riwayat perpanjangan tidak valid." }
            db.collection("superUserRenewalRequests").document(renewalId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProcessedSuperUserRenewals(renewals: List<SuperUserRenewalRequest>): Result<Int> {
        val path = "superUserRenewalRequests"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya Admin Utama yang dapat membersihkan riwayat sewa massal."
            }
            val targets = renewals.filter {
                it.id.isNotBlank() && it.statusEnum() != SuperUserRequestStatus.PENDING
            }
            if (targets.isEmpty()) return Result.success(0)
            targets.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { req ->
                    batch.delete(db.collection("superUserRenewalRequests").document(req.id))
                }
                batch.commit().await()
            }
            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- App Update Releases (Published & Managed Exclusively by Super User Utama) ---

    fun observeAppUpdateReleases(forceRefresh: Boolean = false): Flow<List<AppUpdateRelease>> = flow {
        val uid = requireSignedInUid()
        val path = "appUpdateReleases"
        val colRef = db.collection("appUpdateReleases")
        val sortReleases: (List<AppUpdateRelease>) -> List<AppUpdateRelease> = { list ->
            list.sortedWith(
                compareByDescending<AppUpdateRelease> { it.effectivePublishedMillis() }
                    .thenByDescending { it.versionCode }
            )
        }

        val cached = withTimeoutOrNull(400L) {
            runCatching {
                colRef.get(Source.CACHE).await()
                    .toObjects(
                        AppUpdateRelease::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).let(sortReleases)
            }.getOrNull()
        }.orEmpty()
        emit(cached)

        val now = System.currentTimeMillis()
        val cacheExpired = forceRefresh ||
            cached.isEmpty() ||
            lastAppUpdateFetchMs <= 0L ||
            (now - lastAppUpdateFetchMs) >= GLOBAL_APP_UPDATE_TTL_MS
        if (!cacheExpired) return@flow

        runCatching {
            val serverSnap = colRef.get(Source.SERVER).await()
            lastAppUpdateFetchMs = System.currentTimeMillis()
            serverSnap.toObjects(
                AppUpdateRelease::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).let(sortReleases)
        }.onSuccess { serverList ->
            emit(serverList)
        }.onFailure { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(error)) {
                com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
            }
            if (firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
            }
        }
    }

    suspend fun publishAppUpdateRelease(
        versionName: String,
        versionCode: Int,
        apkFileName: String,
        apkFileSizeBytes: Long,
        downloadUrl: String,
        releaseNotes: String,
        mandatory: Boolean,
        active: Boolean
    ): Result<String> {
        val path = "appUpdateReleases"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya Super User Utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat mengirim update APK."
            }
            val cleanVersion = versionName.trim().take(40)
            require(cleanVersion.isNotEmpty()) { "Nama versi (mis. 1.1.0) wajib diisi." }
            val safeVersionCode = versionCode.coerceIn(1, 1_000_000)
            val cleanFileName = apkFileName.trim().ifEmpty { "BukuKredit-v$cleanVersion.apk" }.take(160)
            val safeSize = apkFileSizeBytes.coerceIn(0L, Int.MAX_VALUE.toLong())
            val cleanUrl = downloadUrl.trim().take(1200)
            require(cleanUrl.startsWith("https://") && cleanUrl.length >= 10) {
                "Tautan unduh APK wajib menggunakan HTTPS yang valid (https://...)."
            }
            val cleanNotes = releaseNotes.trim().take(1500)
            val now = System.currentTimeMillis()
            val newDocRef = db.collection("appUpdateReleases").document()
            newDocRef.set(
                mapOf(
                    "versionName" to cleanVersion,
                    "versionCode" to safeVersionCode,
                    "apkFileName" to cleanFileName,
                    "apkFileSizeBytes" to safeSize,
                    "downloadUrl" to cleanUrl,
                    "releaseNotes" to cleanNotes,
                    "mandatory" to mandatory,
                    "active" to active,
                    "publishedByEmail" to StaffAuthConstants.SUPER_USER_ID,
                    "publishedAtMillis" to now,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(newDocRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppUpdateReleaseStatus(
        releaseId: String,
        active: Boolean,
        mandatory: Boolean
    ): Result<Unit> {
        val path = "appUpdateReleases/$releaseId"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya Super User Utama yang dapat mengubah status rilis APK."
            }
            require(releaseId.isNotBlank()) { "ID rilis APK tidak valid." }
            db.collection("appUpdateReleases").document(releaseId).update(
                mapOf(
                    "active" to active,
                    "mandatory" to mandatory,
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

    suspend fun deleteAppUpdateRelease(releaseId: String): Result<Unit> {
        val path = "appUpdateReleases/$releaseId"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya Super User Utama yang dapat menghapus riwayat APK."
            }
            require(releaseId.isNotBlank()) { "ID riwayat APK tidak valid." }
            db.collection("appUpdateReleases").document(releaseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Global Shared Bad-Debt Customers (Pelanggan Macet Bersama) ---
    // Readable by ALL signed-in Super Users, Users, and Kolektors across all workspaces.
    // Reportable (create) by any signed-in Super User, User, or Kolektor.
    // Deletable STRICTLY ONLY by Super User Utama (saputragadel@gmail.com).

    fun observeSharedBadDebtCustomers(forceRefresh: Boolean = false): Flow<List<SharedBadDebtCustomer>> = flow {
        val uid = requireSignedInUid()
        val path = "sharedBadDebtCustomers"
        val colRef = db.collection("sharedBadDebtCustomers")

        val cached = withTimeoutOrNull(400L) {
            runCatching {
                colRef.get(Source.CACHE).await()
                    .toObjects(
                        SharedBadDebtCustomer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.effectiveReportedAtMillis() }
            }.getOrNull()
        }.orEmpty()
        emit(cached)

        val now = System.currentTimeMillis()
        val cacheExpired = forceRefresh ||
            cached.isEmpty() ||
            lastSharedBadDebtFetchMs <= 0L ||
            (now - lastSharedBadDebtFetchMs) >= GLOBAL_SHARED_BAD_DEBT_TTL_MS
        if (!cacheExpired) return@flow

        runCatching {
            val serverSnap = colRef.get(Source.SERVER).await()
            lastSharedBadDebtFetchMs = System.currentTimeMillis()
            serverSnap.toObjects(
                SharedBadDebtCustomer::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedByDescending { it.effectiveReportedAtMillis() }
        }.onSuccess { serverList ->
            emit(serverList)
        }.onFailure { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhaustedError(error)) {
                com.bukukredit.bukukredit.service.OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
            }
            if (firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
            }
        }
    }

    suspend fun reportSharedBadDebtCustomer(
        customerName: String,
        ktpNumber: String,
        phone: String,
        address: String,
        facePhotoBase64: String,
        ktpPhotoBase64: String,
        productOrLoanInfo: String,
        outstandingAmount: Long,
        overdueDays: Int,
        reason: String,
        sourceType: String,
        contractMode: String,
        reportedByName: String,
        reportedByRole: WorkspaceRole,
        reportedByStoreName: String
    ): Result<String> {
        val path = "sharedBadDebtCustomers"
        return try {
            val uid = requireSignedInUid()
            val selfEmail = currentEmailNormalized().take(120)
            val cleanName = customerName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Nama pelanggan macet wajib diisi." }
            val cleanKtp = ktpNumber.trim().take(32)
            val normalizedKtp = CustomerIdentityValidator.normalizeNik(cleanKtp).take(32)
            val cleanPhone = phone.trim().take(30)
            val normalizedPhone = CustomerIdentityValidator.normalizePhone(cleanPhone).take(30)
            val cleanAddress = address.trim().take(240)
            val cleanFace = facePhotoBase64.trim().takeIf { it.length <= 180_000 }.orEmpty()
            val cleanKtpPhoto = ktpPhotoBase64.trim().takeIf { it.length <= 220_000 }.orEmpty()
            val cleanProduct = productOrLoanInfo.trim().take(120)
            val safeOutstanding = outstandingAmount.coerceIn(0L, 10_000_000_000L)
            val safeOverdueDays = overdueDays.coerceIn(0, 36_500)
            val cleanReason = reason.trim().take(500)
            val safeSourceType = if (sourceType == "AUTO_OVERDUE_90D") "AUTO_OVERDUE_90D" else "MANUAL"
            val safeContractMode = if (contractMode.equals("HUTANG", ignoreCase = true)) "HUTANG" else "KREDIT"
            val cleanReporterName = reportedByName.trim().ifEmpty { selfEmail.substringBefore("@").ifBlank { "Petugas" } }.take(80)
            val cleanStoreName = reportedByStoreName.trim().take(100)
            val now = System.currentTimeMillis()
            val docRef = db.collection("sharedBadDebtCustomers").document()
            docRef.set(
                mapOf(
                    "customerName" to cleanName,
                    "ktpNumber" to cleanKtp,
                    "ktpNormalized" to normalizedKtp,
                    "phone" to cleanPhone,
                    "phoneNormalized" to normalizedPhone,
                    "address" to cleanAddress,
                    "facePhotoBase64" to cleanFace,
                    "ktpPhotoBase64" to cleanKtpPhoto,
                    "productOrLoanInfo" to cleanProduct,
                    "outstandingAmount" to safeOutstanding,
                    "overdueDays" to safeOverdueDays,
                    "reason" to cleanReason,
                    "sourceType" to safeSourceType,
                    "contractMode" to safeContractMode,
                    "reportedByUid" to uid,
                    "reportedByEmail" to selfEmail,
                    "reportedByName" to cleanReporterName,
                    "reportedByRole" to reportedByRole.name,
                    "reportedByStoreName" to cleanStoreName,
                    "reportedAtMillis" to now,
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

    suspend fun deleteSharedBadDebtCustomer(recordId: String): Result<Unit> {
        val path = "sharedBadDebtCustomers/$recordId"
        return try {
            requireSignedInUid()
            val selfEmail = currentEmailNormalized()
            require(StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                "Hanya Super User Utama (${StaffAuthConstants.SUPER_USER_ID}) yang dapat menghapus data pelanggan macet."
            }
            require(recordId.isNotBlank()) { "ID data pelanggan macet tidak valid." }
            db.collection("sharedBadDebtCustomers").document(recordId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Silently ensures the signed-in operator's `/authorizedOperators/{uid}` record exists and
     * stays synchronized with their unforgeable proof (`MASTER`, `LICENSE`, or `MEMBER`) so they
     * pass strict Firestore Security Rules on `sharedBadDebtCustomers` and `superUserChats`.
     */
    suspend fun ensureAuthorizedOperatorRegistration(
        workspaceId: String,
        googleWorkspaceRole: WorkspaceRole,
        ownLicense: SuperUserLicense?
    ): Result<Unit> {
        return try {
            val uid = requireSignedInUid()
            val selfEmail = currentEmailNormalized().take(120)
            if (selfEmail.isBlank()) return Result.success(Unit)

            val resolvedProof: Triple<String, String, WorkspaceRole> = when {
                StaffAuthConstants.isMasterGoogleAccount(selfEmail) ->
                    Triple("MASTER", uid, WorkspaceRole.SUPER_USER)
                ownLicense != null && ownLicense.isUsable() ->
                    Triple("LICENSE", StaffAuthConstants.licenseDocumentIdForEmail(selfEmail), WorkspaceRole.SUPER_USER)
                workspaceId.isNotBlank() && workspaceId != uid ->
                    Triple("MEMBER", workspaceId, googleWorkspaceRole)
                else -> return Result.success(Unit)
            }

            val (proofType, proofId, resolvedRole) = resolvedProof
            val docRef = db.collection("authorizedOperators").document(uid)
            val snap = runCatching { docRef.get().await() }.getOrNull()
            if (snap != null && snap.exists()) {
                val existingActive = snap.getBoolean("active") ?: false
                if (!existingActive && !StaffAuthConstants.isMasterGoogleAccount(selfEmail)) {
                    return Result.success(Unit)
                }
                val sameProof = snap.getString("proofType") == proofType &&
                    snap.getString("proofId") == proofId &&
                    snap.getString("role") == resolvedRole.name &&
                    existingActive
                if (sameProof) return Result.success(Unit)

                val updateFields = mutableMapOf<String, Any>(
                    "role" to resolvedRole.name,
                    "proofType" to proofType,
                    "proofId" to proofId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (StaffAuthConstants.isMasterGoogleAccount(selfEmail) && !existingActive) {
                    updateFields["active"] = true
                }
                docRef.update(updateFields).await()
            } else {
                docRef.set(
                    mapOf(
                        "uid" to uid,
                        "email" to selfEmail,
                        "role" to resolvedRole.name,
                        "proofType" to proofType,
                        "proofId" to proofId,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Non-blocking best-effort sync (e.g., offline or trial user awaiting license)
            Result.failure(e)
        }
    }
}
