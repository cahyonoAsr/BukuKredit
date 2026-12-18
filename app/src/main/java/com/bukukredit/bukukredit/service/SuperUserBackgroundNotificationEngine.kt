package com.bukukredit.bukukredit.service

import android.content.Context
import android.util.Log
import com.bukukredit.bukukredit.BuildConfig
import com.bukukredit.bukukredit.R
import com.bukukredit.bukukredit.data.firebase.WorkspaceAccessRepository
import com.bukukredit.bukukredit.data.model.AppUpdateRelease
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.InviteStatus
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.bukukredit.bukukredit.data.model.SuperUserBillingConfig
import com.bukukredit.bukukredit.data.model.SuperUserChatMessage
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest
import com.bukukredit.bukukredit.data.model.SuperUserRenewalRequest
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.data.model.WorkspaceInvite
import com.bukukredit.bukukredit.ui.LedgerWorkspaceData
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class InAppSuperUserAlert(
    val id: String,
    val title: String,
    val body: String,
    val destination: String,
    val chatSenderEmail: String? = null,
    val entityId: String = "",
    val targetEmail: String? = null,
    val targetName: String? = null,
    val actionDays: Int = 0,
    val actionUrl: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

/**
 * Battery-friendly dual-mode Super User notification engine:
 * 1. Real-time Firestore snapshot monitor active ONLY while the app is open in foreground,
 *    and cleanly detached as soon as the app moves to background so no persistent process stays running.
 * 2. One-shot periodic background check invoked by [SuperUserNotificationJobService] via JobScheduler
 *    so alerts arrive without running any persistent foreground service.
 */
object SuperUserBackgroundNotificationEngine {
    private const val TAG = "SuperUserNotifEngine"
    private const val BUCKET_CHATS = "chats"
    private const val BUCKET_PENDING_REQUESTS = "pending_requests"
    private const val BUCKET_PENDING_RENEWALS = "pending_renewals"
    private const val BUCKET_EXPIRED_LICENSES = "expired_licenses"
    private const val BUCKET_OWN_RENEWAL_STATUS = "own_renewal_status"
    private const val BUCKET_OWN_REQUEST_STATUS = "own_request_status"
    private const val BUCKET_PENDING_INVITES = "pending_invites"
    private const val BUCKET_APP_UPDATES = "app_updates"
    private const val RECENT_CHAT_GRACE_MS = 5L * 60L * 1000L

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()

    private val _inAppAlerts = MutableSharedFlow<InAppSuperUserAlert>(extraBufferCapacity = 16)
    val inAppAlerts: SharedFlow<InAppSuperUserAlert> = _inAppAlerts.asSharedFlow()

    @Volatile
    var isAppInForeground: Boolean = false

    @Volatile
    var isSuperUserChatSheetOpen: Boolean = false

    private var appContext: Context? = null
    private var authListenerRegistered = false
    private var attachedUid: String? = null
    private var attachedEmail: String? = null
    private val activeRegistrations = mutableListOf<ListenerRegistration>()
    @Volatile
    private var lastForegroundFeedSignature: Int = 0
    @Volatile
    private var lastForegroundFeedAtMillis: Long = 0L

    private fun firestore(context: Context): FirebaseFirestore {
        return com.bukukredit.bukukredit.data.firebase.FirestoreProvider.getDatabase(context)
    }

    fun startRealtimeMonitor(context: Context) {
        val appCtx = context.applicationContext
        synchronized(lock) {
            appContext = appCtx
            if (!authListenerRegistered) {
                authListenerRegistered = true
                Firebase.auth.addAuthStateListener(authStateListener)
            }
        }
        engineScope.launch {
            ReminderNotificationHelper.ensureChannel(appCtx)
            refreshRealtimeListeners(appCtx)
        }
    }

    private val authStateListener = FirebaseAuth.AuthStateListener {
        val ctx = appContext ?: return@AuthStateListener
        engineScope.launch {
            refreshRealtimeListeners(ctx)
        }
    }

    fun hasActiveListeners(): Boolean =
        synchronized(lock) { activeRegistrations.isNotEmpty() } ||
            (isAppInForeground && lastForegroundFeedAtMillis > 0L)

    /**
     * Called from MainActivity.onStart().
     */
    fun onAppForegrounded(context: Context) {
        isAppInForeground = true
        startRealtimeMonitor(context)
    }

    /**
     * Called from MainActivity.onStop().
     * Always detaches any live Firestore snapshot listeners when backgrounded so no persistent
     * background process or network connection keeps draining battery
     * (periodic SuperUserNotificationJobService handles background alerts cleanly).
     */
    fun onAppBackgrounded(context: Context) {
        isAppInForeground = false
        synchronized(lock) {
            clearRegistrationsLocked()
            attachedUid = null
            attachedEmail = null
        }
    }

    /**
     * Zero-duplicate-listener foreground notification feeder:
     * Reuses data already synced by [com.bukukredit.bukukredit.ui.MainViewModel] so the app never
     * opens 7-9 redundant duplicate Firestore snapshot listeners while open in the foreground.
     */
    fun processForegroundWorkspaceUpdate(
        context: Context,
        uid: String,
        email: String,
        data: LedgerWorkspaceData
    ) {
        val appCtx = context.applicationContext
        if (uid.isBlank()) return
        if (!SuperUserNotificationStateStore.isBackgroundAlertsEnabled(appCtx)) return
        val cleanEmail = email.trim().lowercase()
        val isMaster = StaffAuthConstants.isMasterGoogleAccount(cleanEmail)
        val roleEligible = isMaster || SuperUserNotificationStateStore.isActiveRoleSuperUser(appCtx)
        if (!roleEligible) return

        // Fast signature check so normal customer/credit/payment edits skip notification work completely
        val sig = listOf(
            uid,
            data.superUserChats.size,
            data.superUserChats.lastOrNull()?.id.orEmpty(),
            data.pendingSuperUserRequests.size,
            data.ownLatestSuperUserRequest?.id.orEmpty(),
            data.ownLatestSuperUserRequest?.status.orEmpty(),
            data.pendingSuperUserRenewals.size,
            data.ownSuperUserRenewals.size,
            data.ownSuperUserRenewals.firstOrNull()?.status.orEmpty(),
            data.superUserLicenses.size,
            data.pendingInvites.size,
            data.appUpdateReleases.size,
            data.appUpdateReleases.firstOrNull()?.versionCode ?: 0,
            data.superUserBillingConfig?.autoReplyEnabled ?: false,
            data.superUserBillingConfig?.autoReplyMessage.orEmpty()
        ).hashCode()
        if (sig == lastForegroundFeedSignature) return
        lastForegroundFeedSignature = sig
        lastForegroundFeedAtMillis = System.currentTimeMillis()

        engineScope.launch(Dispatchers.Default) {
            runCatching {
                if (isMaster) {
                    data.superUserBillingConfig?.let { cfg ->
                        SuperUserNotificationStateStore.setMasterAutoReplyConfig(
                            context = appCtx,
                            enabled = cfg.autoReplyEnabled,
                            message = cfg.autoReplyMessage
                        )
                    }
                    handleIncomingChats(appCtx, uid, cleanEmail, data.superUserChats)
                    handleMasterPendingRequests(appCtx, uid, data.pendingSuperUserRequests)
                    handleMasterPendingRenewals(appCtx, uid, data.pendingSuperUserRenewals)
                    handleMasterExpiredLicenses(appCtx, uid, data.superUserLicenses)
                } else {
                    if (cleanEmail.contains("@")) {
                        handleIncomingChats(appCtx, uid, cleanEmail, data.superUserChats)
                    }
                    data.ownLatestSuperUserRequest?.let { ownReq ->
                        handleOwnRequestStatusUpdates(appCtx, uid, listOf(ownReq))
                    }
                    handleOwnRenewalStatusUpdates(appCtx, uid, data.ownSuperUserRenewals)
                    handleAppUpdateReleases(appCtx, uid, data.appUpdateReleases)
                }
                if (cleanEmail.contains("@")) {
                    handlePendingWorkspaceInvites(appCtx, uid, data.pendingInvites)
                }
            }.onFailure { err ->
                if (err !is CancellationException) {
                    Log.w(TAG, "Foreground notification feed skipped: ${err.message}")
                }
            }
        }
    }

    fun refreshRealtimeListeners(context: Context) {
        val appCtx = context.applicationContext
        OfflineAiConnectivity.init(appCtx)
        val user = Firebase.auth.currentUser
        val uid = user?.uid?.trim().orEmpty()
        val email = user?.email?.trim()?.lowercase().orEmpty()
        val isMaster = StaffAuthConstants.isMasterGoogleAccount(email)
        val alertsEnabled = SuperUserNotificationStateStore.isBackgroundAlertsEnabled(appCtx)
        val roleEligible = isMaster || SuperUserNotificationStateStore.isActiveRoleSuperUser(appCtx)
        val isOfflineOrQuotaProtected = OfflineAiConnectivity.isManualOffline() || OfflineAiConnectivity.isQuotaExhausted()
        val shouldScheduleBackground = uid.isNotBlank() && alertsEnabled && roleEligible && !isOfflineOrQuotaProtected

        // Detach any legacy duplicate foreground listeners — foreground notifications now reuse
        // MainViewModel's live workspace stream via processForegroundWorkspaceUpdate() with zero extra reads.
        synchronized(lock) {
            clearRegistrationsLocked()
            attachedUid = if (shouldScheduleBackground && isAppInForeground) uid else null
            attachedEmail = if (shouldScheduleBackground && isAppInForeground) email else null
        }

        if (shouldScheduleBackground) {
            ReminderNotificationHelper.scheduleSuperUserBackgroundSync(appCtx, true)
        }
    }

    private fun clearRegistrationsLocked() {
        activeRegistrations.forEach { reg ->
            runCatching { reg.remove() }
        }
        activeRegistrations.clear()
    }

    private fun attachListenersLocked(context: Context, uid: String, cleanEmail: String) {
        val db = runCatching { firestore(context) }.getOrNull() ?: return
        val isMaster = StaffAuthConstants.isMasterGoogleAccount(cleanEmail)

        fun handleListenerError(error: Throwable?): Boolean {
            if (error == null) return false
            if (OfflineAiConnectivity.isQuotaExhaustedError(error)) {
                OfflineAiConnectivity.onFirestoreQuotaExhausted(db)
                synchronized(lock) {
                    clearRegistrationsLocked()
                    attachedUid = null
                    attachedEmail = null
                }
            }
            return true
        }

        // 1. Super User Chats (#7) dihapus untuk HP 2 GB — hemat 3 listener Firestore & gambar/video Base64

        // 2. Super User Registration Requests (Master queries PENDING only to cut network & CPU)
        if (isMaster) {
            var seededMasterReqs = false
            activeRegistrations += db.collection("superUserRequests")
                .whereEqualTo("status", SuperUserRequestStatus.PENDING.name)
                .addSnapshotListener { snap, error ->
                    if (handleListenerError(error) || snap == null) return@addSnapshotListener
                    if (seededMasterReqs && snap.documentChanges.isEmpty()) return@addSnapshotListener
                    seededMasterReqs = true
                    engineScope.launch(Dispatchers.Default) {
                        val pending = snap.toObjects(
                            SuperUserRegistrationRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                            .filter { it.statusEnum() == SuperUserRequestStatus.PENDING }
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        handleMasterPendingRequests(context, uid, pending)
                    }
                }
        } else {
            var seededOwnReqs = false
            activeRegistrations += db.collection("superUserRequests")
                .whereEqualTo("requesterUid", uid)
                .addSnapshotListener { snap, error ->
                    if (handleListenerError(error) || snap == null) return@addSnapshotListener
                    if (seededOwnReqs && snap.documentChanges.isEmpty()) return@addSnapshotListener
                    seededOwnReqs = true
                    engineScope.launch(Dispatchers.Default) {
                        val own = snap.toObjects(
                            SuperUserRegistrationRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        handleOwnRequestStatusUpdates(context, uid, own)
                    }
                }
        }

        // 3. Super User Renewal Requests (Master queries PENDING only to cut network & CPU)
        if (isMaster) {
            var seededMasterRenewals = false
            activeRegistrations += db.collection("superUserRenewalRequests")
                .whereEqualTo("status", SuperUserRequestStatus.PENDING.name)
                .addSnapshotListener { snap, error ->
                    if (handleListenerError(error) || snap == null) return@addSnapshotListener
                    if (seededMasterRenewals && snap.documentChanges.isEmpty()) return@addSnapshotListener
                    seededMasterRenewals = true
                    engineScope.launch(Dispatchers.Default) {
                        val pending = snap.toObjects(
                            SuperUserRenewalRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                            .filter { it.statusEnum() == SuperUserRequestStatus.PENDING }
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        handleMasterPendingRenewals(context, uid, pending)
                    }
                }
        } else {
            var seededOwnRenewals = false
            activeRegistrations += db.collection("superUserRenewalRequests")
                .whereEqualTo("requesterUid", uid)
                .addSnapshotListener { snap, error ->
                    if (handleListenerError(error) || snap == null) return@addSnapshotListener
                    if (seededOwnRenewals && snap.documentChanges.isEmpty()) return@addSnapshotListener
                    seededOwnRenewals = true
                    engineScope.launch(Dispatchers.Default) {
                        val own = snap.toObjects(
                            SuperUserRenewalRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        handleOwnRenewalStatusUpdates(context, uid, own)
                    }
                }
        }

        // 4. Master Owner: Super User Licenses newly expired
        if (isMaster) {
            var seededLicenses = false
            activeRegistrations += db.collection("superUserLicenses")
                .addSnapshotListener { snap, error ->
                    if (handleListenerError(error) || snap == null) return@addSnapshotListener
                    if (seededLicenses && snap.documentChanges.isEmpty()) return@addSnapshotListener
                    seededLicenses = true
                    engineScope.launch(Dispatchers.Default) {
                        val licenses = snap.toObjects(
                            SuperUserLicense::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        handleMasterExpiredLicenses(context, uid, licenses)
                    }
                }
        }

        // 5. Incoming Workspace Invitations
        if (cleanEmail.contains("@") && cleanEmail.length >= 3) {
            var seededInvites = false
            activeRegistrations += db.collection("workspaceInvites")
                .whereEqualTo("targetEmail", cleanEmail)
                .addSnapshotListener { snap, error ->
                    if (handleListenerError(error) || snap == null) return@addSnapshotListener
                    if (seededInvites && snap.documentChanges.isEmpty()) return@addSnapshotListener
                    seededInvites = true
                    engineScope.launch(Dispatchers.Default) {
                        val pending = snap.toObjects(
                            WorkspaceInvite::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).filter { it.statusEnum() == InviteStatus.PENDING }
                        handlePendingWorkspaceInvites(context, uid, pending)
                    }
                }
        }

        // 6. Non-Master Super Users: Newly published active App Updates from Super User Utama
        if (!isMaster) {
            var seededUpdates = false
            activeRegistrations += db.collection("appUpdateReleases")
                .whereEqualTo("active", true)
                .addSnapshotListener { snap, error ->
                    if (handleListenerError(error) || snap == null) return@addSnapshotListener
                    if (seededUpdates && snap.documentChanges.isEmpty()) return@addSnapshotListener
                    seededUpdates = true
                    engineScope.launch(Dispatchers.Default) {
                        val releases = snap.toObjects(
                            AppUpdateRelease::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedWith(
                            compareByDescending<AppUpdateRelease> { it.effectivePublishedMillis() }
                                .thenByDescending { it.versionCode }
                        )
                        handleAppUpdateReleases(context, uid, releases)
                    }
                }
        }

        // 7. Master Owner: Sync Auto-Reply Config continuously so background replies always use latest editable text
        if (isMaster) {
            activeRegistrations += db.collection("superUserBillingConfig").document("default")
                .addSnapshotListener { snap, error ->
                    if (handleListenerError(error) || snap == null || !snap.exists()) return@addSnapshotListener
                    engineScope.launch(Dispatchers.Default) {
                        val cfg = snap.toObject(
                            SuperUserBillingConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@launch
                        SuperUserNotificationStateStore.setMasterAutoReplyConfig(
                            context = context,
                            enabled = cfg.autoReplyEnabled,
                            message = cfg.autoReplyMessage
                        )
                    }
                }
        }
    }

    /**
     * One-shot Firestore sync used by [SuperUserNotificationJobService] when the app is closed
     * or the device has restarted. Returns number of notifications posted.
     * Skips redundant network pulls immediately when live realtime listeners are already active.
     */
    suspend fun checkOnceInBackground(context: Context): Int {
        val appCtx = context.applicationContext
        if (!SuperUserNotificationStateStore.isBackgroundAlertsEnabled(appCtx)) return 0
        if (OfflineAiConnectivity.isManualOffline() || OfflineAiConnectivity.isQuotaExhausted()) return 0

        // Skip redundant network radio wakeups if live Firestore snapshot listeners are already active!
        if (isAppInForeground && hasActiveListeners()) {
            return 0
        }

        val user = Firebase.auth.currentUser ?: return 0
        val uid = user.uid.trim()
        val cleanEmail = user.email?.trim()?.lowercase().orEmpty()
        if (uid.isBlank()) return 0

        val isMaster = StaffAuthConstants.isMasterGoogleAccount(cleanEmail)
        if (!isMaster && !SuperUserNotificationStateStore.isActiveRoleSuperUser(appCtx)) return 0

        ReminderNotificationHelper.ensureChannel(appCtx)
        val db = runCatching { firestore(appCtx) }.getOrNull() ?: return 0
        var postedCount = 0

        try {
            // 0. Master Owner: Refresh auto-reply config before evaluating incoming chats
            if (isMaster) {
                withTimeoutOrNull(6_000L) {
                    runCatching {
                        val snap = db.collection("superUserBillingConfig").document("default").get().await()
                        if (snap.exists()) {
                            val cfg = snap.toObject(
                                SuperUserBillingConfig::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                            if (cfg != null) {
                                SuperUserNotificationStateStore.setMasterAutoReplyConfig(
                                    context = appCtx,
                                    enabled = cfg.autoReplyEnabled,
                                    message = cfg.autoReplyMessage
                                )
                            }
                        }
                    }
                }
            }

            // 1. Super User Chats (#7) dihapus untuk HP 2 GB

            // 2. Super User Registration Requests (Master fetches PENDING only)
            withTimeoutOrNull(10_000L) {
                if (isMaster) {
                    val pending = runCatching {
                        db.collection("superUserRequests")
                            .whereEqualTo("status", SuperUserRequestStatus.PENDING.name)
                            .get().await()
                            .toObjects(
                                SuperUserRegistrationRequest::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                            .filter { it.statusEnum() == SuperUserRequestStatus.PENDING }
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }.getOrDefault(emptyList())
                    if (handleMasterPendingRequests(appCtx, uid, pending)) postedCount++
                } else {
                    val own = runCatching {
                        db.collection("superUserRequests")
                            .whereEqualTo("requesterUid", uid)
                            .get().await()
                            .toObjects(
                                SuperUserRegistrationRequest::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                    }.getOrDefault(emptyList())
                    if (handleOwnRequestStatusUpdates(appCtx, uid, own)) postedCount++
                }
            }

            // 3. Super User Renewal Requests (Master fetches PENDING only)
            withTimeoutOrNull(10_000L) {
                if (isMaster) {
                    val pending = runCatching {
                        db.collection("superUserRenewalRequests")
                            .whereEqualTo("status", SuperUserRequestStatus.PENDING.name)
                            .get().await()
                            .toObjects(
                                SuperUserRenewalRequest::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                            .filter { it.statusEnum() == SuperUserRequestStatus.PENDING }
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }.getOrDefault(emptyList())
                    if (handleMasterPendingRenewals(appCtx, uid, pending)) postedCount++
                } else {
                    val own = runCatching {
                        db.collection("superUserRenewalRequests")
                            .whereEqualTo("requesterUid", uid)
                            .get().await()
                            .toObjects(
                                SuperUserRenewalRequest::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                    }.getOrDefault(emptyList())
                    if (handleOwnRenewalStatusUpdates(appCtx, uid, own)) postedCount++
                }
            }

            // 4. Master Owner: Newly expired Super User licenses
            if (isMaster) {
                withTimeoutOrNull(10_000L) {
                    val licenses = runCatching {
                        db.collection("superUserLicenses").get().await()
                            .toObjects(
                                SuperUserLicense::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                    }.getOrDefault(emptyList())
                    if (handleMasterExpiredLicenses(appCtx, uid, licenses)) postedCount++
                }
            }

            // 5. Workspace Invites
            if (cleanEmail.contains("@") && cleanEmail.length >= 3) {
                withTimeoutOrNull(10_000L) {
                    val pendingInvites = runCatching {
                        db.collection("workspaceInvites")
                            .whereEqualTo("targetEmail", cleanEmail)
                            .get().await()
                            .toObjects(
                                WorkspaceInvite::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                            .filter { it.statusEnum() == InviteStatus.PENDING }
                    }.getOrDefault(emptyList())
                    if (handlePendingWorkspaceInvites(appCtx, uid, pendingInvites)) postedCount++
                }
            }

            // 6. Non-Master Super Users: Active App Update Releases only
            if (!isMaster) {
                withTimeoutOrNull(10_000L) {
                    val releases = runCatching {
                        db.collection("appUpdateReleases")
                            .whereEqualTo("active", true)
                            .get().await()
                            .toObjects(
                                AppUpdateRelease::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                            .sortedWith(
                                compareByDescending<AppUpdateRelease> { it.effectivePublishedMillis() }
                                    .thenByDescending { it.versionCode }
                            )
                    }.getOrDefault(emptyList())
                    if (handleAppUpdateReleases(appCtx, uid, releases)) postedCount++
                }
            }

            SuperUserNotificationStateStore.recordLastSyncMillis(appCtx)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Background notification check skipped due to transient error: ${e.message}")
        }
        return postedCount
    }

    private fun handleIncomingChats(
        context: Context,
        uid: String,
        cleanSelfEmail: String,
        messages: List<SuperUserChatMessage>
    ): Boolean {
        val ids = messages.map { it.id }.filter { it.isNotBlank() }
        if (ids.isEmpty()) return false
        val wasSeeded = SuperUserNotificationStateStore.isSeeded(context, uid, BUCKET_CHATS)
        val unseenIds = SuperUserNotificationStateStore.consumeUnseenEntries(
            context = context,
            uid = uid,
            bucket = BUCKET_CHATS,
            currentEntries = ids,
            alertOnFirstSeed = false
        ).toSet()

        val now = System.currentTimeMillis()
        val incomingMessages = if (!wasSeeded) {
            // On very first seed, still surface very recent incoming messages (last 5 minutes)
            messages.filter { msg ->
                !msg.senderEmail.equals(cleanSelfEmail, ignoreCase = true) &&
                    (now - msg.effectiveTimestampMillis()) in 0L..RECENT_CHAT_GRACE_MS
            }
        } else {
            messages.filter { msg ->
                msg.id in unseenIds && !msg.senderEmail.equals(cleanSelfEmail, ignoreCase = true)
            }
        }
        if (incomingMessages.isEmpty()) return false

        // Trigger Master Owner automatic reply whenever Super User Utama is NOT actively viewing the app
        val isMaster = StaffAuthConstants.isMasterGoogleAccount(cleanSelfEmail)
        if (isMaster && !isAppInForeground && SuperUserNotificationStateStore.isMasterAutoReplyEnabled(context)) {
            val autoReplyText = SuperUserNotificationStateStore.getMasterAutoReplyMessage(context)
            incomingMessages
                .filter { msg -> !msg.isFromMaster() && !msg.isAutoReply && msg.senderEmail.contains("@") }
                .distinctBy { it.senderEmail.trim().lowercase() }
                .forEach { msg ->
                    val senderKey = msg.senderEmail.trim().lowercase()
                    if (SuperUserNotificationStateStore.canSendAutoReplyToSender(context, senderKey)) {
                        SuperUserNotificationStateStore.recordAutoReplySentToSender(context, senderKey)
                        val senderLabel = msg.senderName.ifBlank { senderKey.substringBefore("@") }
                        engineScope.launch {
                            runCatching {
                                val db = firestore(context)
                                WorkspaceAccessRepository(db).sendSuperUserChat(
                                    targetEmail = senderKey,
                                    targetName = senderLabel,
                                    senderDisplayName = "Admin Utama",
                                    messageText = autoReplyText,
                                    isAutoReply = true
                                )
                            }.onFailure { err ->
                                Log.w(TAG, "Auto-reply send failed: ${err.message}")
                            }
                        }
                    }
                }
        }

        if (isAppInForeground && isSuperUserChatSheetOpen) {
            ReminderNotificationHelper.playSystemNotificationSound(context)
            return false
        }

        var anyShown = false
        incomingMessages.takeLast(3).forEach { msg ->
            if (ReminderNotificationHelper.showSuperUserChatNotification(context, msg)) {
                anyShown = true
            }
            if (isAppInForeground) {
                val senderTitle = if (msg.isBroadcastMessage()) {
                    "Pengumuman Admin Utama"
                } else if (msg.isFromMaster()) {
                    "Pesan Admin Utama"
                } else {
                    "Chat • ${msg.senderName.ifBlank { msg.senderEmail }}"
                }
                val replyTargetEmail = if (msg.isFromMaster()) {
                    StaffAuthConstants.SUPER_USER_ID
                } else {
                    msg.senderEmail
                }
                val replyTargetName = if (msg.isFromMaster()) {
                    "Admin Utama"
                } else {
                    msg.senderName.ifBlank { msg.senderEmail.substringBefore("@") }
                }
                _inAppAlerts.tryEmit(
                    InAppSuperUserAlert(
                        id = "chat_${msg.id}",
                        title = senderTitle,
                        body = msg.previewText().take(180),
                        destination = ReminderNotificationHelper.DEST_SUPER_USER_CHAT,
                        chatSenderEmail = if (!msg.isFromMaster()) msg.senderEmail else null,
                        entityId = msg.id,
                        targetEmail = replyTargetEmail,
                        targetName = replyTargetName
                    )
                )
            }
        }
        playSystemNotificationSoundIfNeeded(context, systemNotificationPosted = anyShown)
        return anyShown
    }

    private fun handleMasterPendingRequests(
        context: Context,
        uid: String,
        pending: List<SuperUserRegistrationRequest>
    ): Boolean {
        if (pending.isEmpty()) return false
        val ids = pending.map { it.id }.filter { it.isNotBlank() }
        val unseen = SuperUserNotificationStateStore.consumeUnseenEntries(
            context = context,
            uid = uid,
            bucket = BUCKET_PENDING_REQUESTS,
            currentEntries = ids,
            alertOnFirstSeed = true
        ).toSet()
        if (unseen.isEmpty()) return false

        val newRequests = pending.filter { it.id in unseen }
        var anyShown = false
        newRequests.take(3).forEach { req ->
            if (ReminderNotificationHelper.showSuperUserRequestNotification(context, req, pending.size)) {
                anyShown = true
            }
            if (isAppInForeground) {
                _inAppAlerts.tryEmit(
                    InAppSuperUserAlert(
                        id = "req_${req.id}",
                        title = "Pendaftaran Super User Baru",
                        body = "${req.displayName} (${req.email}) mengajukan ${req.requestedDays} hari.",
                        destination = ReminderNotificationHelper.DEST_SUPER_USER_REQUESTS,
                        entityId = req.id,
                        targetEmail = req.email,
                        targetName = req.displayName,
                        actionDays = req.requestedDays
                    )
                )
            }
        }
        playSystemNotificationSoundIfNeeded(context, systemNotificationPosted = anyShown)
        return anyShown
    }

    private fun handleMasterPendingRenewals(
        context: Context,
        uid: String,
        pending: List<SuperUserRenewalRequest>
    ): Boolean {
        if (pending.isEmpty()) return false
        val ids = pending.map { it.id }.filter { it.isNotBlank() }
        val unseen = SuperUserNotificationStateStore.consumeUnseenEntries(
            context = context,
            uid = uid,
            bucket = BUCKET_PENDING_RENEWALS,
            currentEntries = ids,
            alertOnFirstSeed = true
        ).toSet()
        if (unseen.isEmpty()) return false

        val newRenewals = pending.filter { it.id in unseen }
        var anyShown = false
        newRenewals.take(3).forEach { req ->
            if (ReminderNotificationHelper.showSuperUserRenewalNotification(context, req, pending.size)) {
                anyShown = true
            }
            if (isAppInForeground) {
                val nominal = if (req.amountPaid > 0L) " • ${FormatUtils.formatRupiah(req.amountPaid)}" else ""
                _inAppAlerts.tryEmit(
                    InAppSuperUserAlert(
                        id = "ren_${req.id}",
                        title = "Pengajuan Perpanjangan Sewa Baru",
                        body = "${req.displayName} mengajukan +${req.requestedDays} hari (${req.paymentMethod}$nominal).",
                        destination = ReminderNotificationHelper.DEST_SUPER_USER_RENEWALS,
                        entityId = req.id,
                        targetEmail = req.email,
                        targetName = req.displayName,
                        actionDays = req.requestedDays
                    )
                )
            }
        }
        playSystemNotificationSoundIfNeeded(context, systemNotificationPosted = anyShown)
        return anyShown
    }

    private fun handleMasterExpiredLicenses(
        context: Context,
        uid: String,
        licenses: List<SuperUserLicense>
    ): Boolean {
        val now = System.currentTimeMillis()
        val expiredActive = licenses.filter { lic ->
            lic.id.isNotBlank() &&
                !StaffAuthConstants.isMasterGoogleAccount(lic.email) &&
                lic.active &&
                lic.isExpired(now)
        }
        val keys = expiredActive.map { "${it.id}:${it.expiresAtMillis}" }
        if (keys.isEmpty()) return false
        val unseen = SuperUserNotificationStateStore.consumeUnseenEntries(
            context = context,
            uid = uid,
            bucket = BUCKET_EXPIRED_LICENSES,
            currentEntries = keys,
            alertOnFirstSeed = false
        ).toSet()
        if (unseen.isEmpty()) return false

        var anyShown = false
        expiredActive
            .filter { "${it.id}:${it.expiresAtMillis}" in unseen }
            .take(3)
            .forEach { lic ->
                if (ReminderNotificationHelper.showSuperUserLicenseExpiredNotification(context, lic)) {
                    anyShown = true
                }
                if (isAppInForeground) {
                    _inAppAlerts.tryEmit(
                        InAppSuperUserAlert(
                            id = "exp_${lic.id}_${lic.expiresAtMillis}",
                            title = "Masa Aktif Super User Habis",
                            body = "${lic.displayName.ifBlank { lic.email }} telah habis masa sewanya.",
                            destination = ReminderNotificationHelper.DEST_SUPER_USER_LICENSES,
                            chatSenderEmail = lic.email,
                            entityId = lic.id,
                            targetEmail = lic.email,
                            targetName = lic.displayName.ifBlank { lic.email },
                            actionDays = 30
                        )
                    )
                }
            }
        playSystemNotificationSoundIfNeeded(context, systemNotificationPosted = anyShown)
        return anyShown
    }

    private fun handleOwnRenewalStatusUpdates(
        context: Context,
        uid: String,
        ownRenewals: List<SuperUserRenewalRequest>
    ): Boolean {
        val statusKeys = ownRenewals
            .filter { it.id.isNotBlank() }
            .map { "${it.id}:${it.statusEnum().name}" }
        if (statusKeys.isEmpty()) return false
        val unseen = SuperUserNotificationStateStore.consumeUnseenEntries(
            context = context,
            uid = uid,
            bucket = BUCKET_OWN_RENEWAL_STATUS,
            currentEntries = statusKeys,
            alertOnFirstSeed = false
        ).toSet()
        if (unseen.isEmpty()) return false

        val decided = ownRenewals.firstOrNull { req ->
            val st = req.statusEnum()
            (st == SuperUserRequestStatus.APPROVED || st == SuperUserRequestStatus.REJECTED) &&
                "${req.id}:${st.name}" in unseen
        } ?: return false

        val shown = ReminderNotificationHelper.showSuperUserRenewalStatusNotification(context, decided)
        if (isAppInForeground) {
            val approved = decided.statusEnum() == SuperUserRequestStatus.APPROVED
            _inAppAlerts.tryEmit(
                InAppSuperUserAlert(
                    id = "own_ren_${decided.id}_${decided.statusEnum().name}",
                    title = if (approved) "Perpanjangan Sewa Disetujui!" else "Perpanjangan Sewa Ditolak",
                    body = if (approved) {
                        "Pengajuan +${decided.requestedDays} hari Anda telah disetujui Admin Utama."
                    } else {
                        "Pengajuan +${decided.requestedDays} hari Anda ditolak oleh Admin Utama."
                    },
                    destination = ReminderNotificationHelper.DEST_SUPER_USER_RENEWALS,
                    entityId = decided.id
                )
            )
        }
        playSystemNotificationSoundIfNeeded(context, systemNotificationPosted = shown)
        return shown
    }

    private fun handleOwnRequestStatusUpdates(
        context: Context,
        uid: String,
        ownRequests: List<SuperUserRegistrationRequest>
    ): Boolean {
        val statusKeys = ownRequests
            .filter { it.id.isNotBlank() }
            .map { "${it.id}:${it.statusEnum().name}" }
        if (statusKeys.isEmpty()) return false
        val unseen = SuperUserNotificationStateStore.consumeUnseenEntries(
            context = context,
            uid = uid,
            bucket = BUCKET_OWN_REQUEST_STATUS,
            currentEntries = statusKeys,
            alertOnFirstSeed = false
        ).toSet()
        if (unseen.isEmpty()) return false

        val decided = ownRequests.firstOrNull { req ->
            val st = req.statusEnum()
            (st == SuperUserRequestStatus.APPROVED || st == SuperUserRequestStatus.REJECTED) &&
                "${req.id}:${st.name}" in unseen
        } ?: return false

        val shown = ReminderNotificationHelper.showSuperUserRegistrationStatusNotification(context, decided)
        if (isAppInForeground) {
            val approved = decided.statusEnum() == SuperUserRequestStatus.APPROVED
            _inAppAlerts.tryEmit(
                InAppSuperUserAlert(
                    id = "own_req_${decided.id}_${decided.statusEnum().name}",
                    title = if (approved) "Pendaftaran Super User Disetujui!" else "Pendaftaran Super User Ditolak",
                    body = if (approved) {
                        "Akun Super User Anda telah aktif untuk ${decided.requestedDays} hari."
                    } else {
                        "Pendaftaran Super User Anda ditolak oleh Admin Utama."
                    },
                    destination = ReminderNotificationHelper.DEST_SUPER_USER_REQUESTS,
                    entityId = decided.id
                )
            )
        }
        playSystemNotificationSoundIfNeeded(context, systemNotificationPosted = shown)
        return shown
    }

    private fun handlePendingWorkspaceInvites(
        context: Context,
        uid: String,
        pendingInvites: List<WorkspaceInvite>
    ): Boolean {
        if (pendingInvites.isEmpty()) return false
        val ids = pendingInvites.map { it.id }.filter { it.isNotBlank() }
        val unseen = SuperUserNotificationStateStore.consumeUnseenEntries(
            context = context,
            uid = uid,
            bucket = BUCKET_PENDING_INVITES,
            currentEntries = ids,
            alertOnFirstSeed = true
        )
        if (unseen.isEmpty()) return false
        val shown = ReminderNotificationHelper.showWorkspaceInviteNotification(context, pendingInvites)
        if (isAppInForeground) {
            val latest = pendingInvites.first()
            _inAppAlerts.tryEmit(
                InAppSuperUserAlert(
                    id = "inv_${latest.id}",
                    title = "Undangan Workspace Baru",
                    body = "Diundang ke ${latest.workspaceName} oleh ${latest.invitedByEmail}.",
                    destination = ReminderNotificationHelper.DEST_WORKSPACE_INVITES,
                    entityId = latest.id,
                    targetName = latest.workspaceName
                )
            )
        }
        playSystemNotificationSoundIfNeeded(context, systemNotificationPosted = shown)
        return shown
    }

    private fun handleAppUpdateReleases(
        context: Context,
        uid: String,
        releases: List<AppUpdateRelease>
    ): Boolean {
        val availableNewer = releases.filter { rel ->
            rel.id.isNotBlank() &&
                rel.active &&
                rel.isNewerThan(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)
        }
        if (availableNewer.isEmpty()) return false
        val ids = availableNewer.map { it.id }
        val unseen = SuperUserNotificationStateStore.consumeUnseenEntries(
            context = context,
            uid = uid,
            bucket = BUCKET_APP_UPDATES,
            currentEntries = ids,
            alertOnFirstSeed = true
        ).toSet()
        if (unseen.isEmpty()) return false

        val latestNew = availableNewer.firstOrNull { it.id in unseen } ?: return false
        val shown = ReminderNotificationHelper.showAppUpdateAvailableNotification(context, latestNew)
        if (isAppInForeground) {
            _inAppAlerts.tryEmit(
                InAppSuperUserAlert(
                    id = "upd_${latestNew.id}",
                    title = if (latestNew.mandatory) {
                        "Update Wajib • v${latestNew.versionName}"
                    } else {
                        "Update Aplikasi • v${latestNew.versionName}"
                    },
                    body = "${latestNew.apkFileName} tersedia. Ketuk untuk Update & Install.",
                    destination = ReminderNotificationHelper.DEST_APP_UPDATE,
                    entityId = latestNew.id,
                    actionUrl = latestNew.downloadUrl
                )
            )
        }
        playSystemNotificationSoundIfNeeded(context, systemNotificationPosted = shown)
        return shown
    }

    fun emitMidtransPaymentAlert(
        context: Context,
        orderId: String,
        title: String,
        body: String,
        subText: String = "Pembayaran Midtrans"
    ) {
        val appCtx = context.applicationContext
        val posted = ReminderNotificationHelper.showMidtransPaymentResultNotification(
            context = appCtx,
            orderId = orderId,
            title = title,
            body = body,
            subText = subText
        )
        if (isAppInForeground) {
            _inAppAlerts.tryEmit(
                InAppSuperUserAlert(
                    id = "midtrans_${orderId.ifBlank { "redirect" }}_${System.currentTimeMillis() / 1000L}",
                    title = title,
                    body = body,
                    destination = ReminderNotificationHelper.DEST_MIDTRANS_PAYMENT,
                    entityId = orderId
                )
            )
        }
        val midtransChannelId = appCtx.getString(R.string.midtrans_payment_channel_id)
        val osAlreadyPlayed = posted &&
            ReminderNotificationHelper.willSystemChannelPlaySound(appCtx, midtransChannelId)
        if (!osAlreadyPlayed) {
            ReminderNotificationHelper.playSystemNotificationSound(appCtx)
        }
    }

    /**
     * Ensures every incoming notification plays the device's system notification sound.
     * When the Android NotificationChannel itself already rang (app in background or OS channel active),
     * we avoid double-ringing; whenever the OS notification was not posted or silenced while in-app,
     * we play the system default notification ringtone directly.
     */
    private fun playSystemNotificationSoundIfNeeded(
        context: Context,
        systemNotificationPosted: Boolean
    ) {
        val channelId = context.getString(R.string.super_user_alert_channel_id)
        val osAlreadyPlayed = systemNotificationPosted &&
            ReminderNotificationHelper.willSystemChannelPlaySound(context, channelId)
        if (!osAlreadyPlayed) {
            ReminderNotificationHelper.playSystemNotificationSound(context)
        }
    }
}
