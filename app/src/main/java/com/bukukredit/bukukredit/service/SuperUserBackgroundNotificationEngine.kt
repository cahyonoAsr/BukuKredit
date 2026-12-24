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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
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
    private const val MASTER_CHAT_LIMIT = 200L

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()

    private val _inAppAlerts = MutableSharedFlow<InAppSuperUserAlert>(extraBufferCapacity = 16)
    val inAppAlerts: SharedFlow<InAppSuperUserAlert> = _inAppAlerts.asSharedFlow()

    @Volatile
    var isAppInForeground: Boolean = false

    @Volatile
    var isForegroundServiceActive: Boolean = false

    @Volatile
    var isSuperUserChatSheetOpen: Boolean = false

    @Volatile
    var activeOpenChatRecipientEmail: String? = null

    private var appContext: Context? = null
    private var authListenerRegistered = false
    private var attachedUid: String? = null
    private var attachedEmail: String? = null
    private val activeRegistrations = mutableListOf<ListenerRegistration>()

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

    fun hasActiveListeners(): Boolean = synchronized(lock) { activeRegistrations.isNotEmpty() }

    /**
     * Called from MainActivity.onStart() so foreground users immediately have live listeners.
     */
    fun onAppForegrounded(context: Context) {
        isAppInForeground = true
        startRealtimeMonitor(context)
    }

    /**
     * Called from MainActivity.onStop().
     * When the lightweight foreground monitor service is enabled, starts or retains live listeners
     * so notifications keep arriving instantaneously even when the app is closed; otherwise detaches
     * listeners and falls back to JobScheduler periodic sync.
     */
    fun onAppBackgrounded(context: Context) {
        val appCtx = context.applicationContext
        isAppInForeground = false
        val alertsOn = SuperUserNotificationStateStore.isBackgroundAlertsEnabled(appCtx)
        val monitorOn = SuperUserNotificationStateStore.isRealtimeForegroundMonitorEnabled(appCtx)
        if (alertsOn && monitorOn) {
            SuperUserRealtimeAlertService.startIfEligible(appCtx)
        }
        if (isForegroundServiceActive) {
            return
        }
        synchronized(lock) {
            clearRegistrationsLocked()
            attachedUid = null
            attachedEmail = null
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

        // Attach live listeners while in foreground OR while the lightweight foreground monitor service runs
        val roleEligible = isMaster || SuperUserNotificationStateStore.isActiveRoleSuperUser(appCtx)
        val processEligible = isAppInForeground || isForegroundServiceActive
        val isOfflineOrQuotaProtected = OfflineAiConnectivity.isManualOffline() || OfflineAiConnectivity.isQuotaExhausted()
        val shouldRun = uid.isNotBlank() && alertsEnabled && roleEligible && processEligible && !isOfflineOrQuotaProtected

        synchronized(lock) {
            if (!shouldRun) {
                clearRegistrationsLocked()
                attachedUid = null
                attachedEmail = null
                return
            }
            if (attachedUid == uid && attachedEmail == email && activeRegistrations.isNotEmpty()) {
                return
            }
            clearRegistrationsLocked()
            attachedUid = uid
            attachedEmail = email
            attachListenersLocked(appCtx, uid, email)
        }

        ReminderNotificationHelper.scheduleSuperUserBackgroundSync(appCtx, true)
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

        // 1. Super User Chats (Broadcasts + Direct Messages from other Super Users)
        if (isMaster) {
            var seededMasterChats = false
            activeRegistrations += db.collection("superUserChats")
                .orderBy("sentAtMillis", Query.Direction.DESCENDING)
                .limit(MASTER_CHAT_LIMIT)
                .addSnapshotListener { snap, error ->
                    if (handleListenerError(error) || snap == null) return@addSnapshotListener
                    if (seededMasterChats && snap.documentChanges.isEmpty()) return@addSnapshotListener
                    seededMasterChats = true
                    engineScope.launch(Dispatchers.Default) {
                        val messages = snap.toObjects(
                            SuperUserChatMessage::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedBy { it.effectiveTimestampMillis() }
                        handleIncomingChats(context, uid, cleanEmail, messages)
                    }
                }
        } else if (cleanEmail.contains("@") && cleanEmail.length >= 3) {
            var seededBroadcastChats = false
            activeRegistrations += db.collection("superUserChats")
                .whereArrayContains("visibleToEmails", StaffAuthConstants.SUPER_USER_CHAT_ALL)
                .addSnapshotListener { snap, error ->
                    if (handleListenerError(error) || snap == null) return@addSnapshotListener
                    if (seededBroadcastChats && snap.documentChanges.isEmpty()) return@addSnapshotListener
                    seededBroadcastChats = true
                    engineScope.launch(Dispatchers.Default) {
                        val messages = snap.toObjects(
                            SuperUserChatMessage::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedBy { it.effectiveTimestampMillis() }
                        handleIncomingChats(context, uid, cleanEmail, messages)
                    }
                }
            var seededDirectChats = false
            activeRegistrations += db.collection("superUserChats")
                .whereArrayContains("visibleToEmails", cleanEmail)
                .addSnapshotListener { snap, error ->
                    if (handleListenerError(error) || snap == null) return@addSnapshotListener
                    if (seededDirectChats && snap.documentChanges.isEmpty()) return@addSnapshotListener
                    seededDirectChats = true
                    engineScope.launch(Dispatchers.Default) {
                        val messages = snap.toObjects(
                            SuperUserChatMessage::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedBy { it.effectiveTimestampMillis() }
                        handleIncomingChats(context, uid, cleanEmail, messages)
                    }
                }
        }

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
            // Flush any previously queued email alerts opportunistically
            runCatching { MasterEmailAlertForwarder.flushQueue(appCtx) }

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

            // 1. Chats
            val chats = withTimeoutOrNull(12_000L) {
                if (isMaster) {
                    runCatching {
                        db.collection("superUserChats")
                            .orderBy("sentAtMillis", Query.Direction.DESCENDING)
                            .limit(MASTER_CHAT_LIMIT)
                            .get().await()
                            .toObjects(
                                SuperUserChatMessage::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                    }.getOrDefault(emptyList())
                } else if (cleanEmail.contains("@") && cleanEmail.length >= 3) {
                    val broadcasts = runCatching {
                        db.collection("superUserChats")
                            .whereArrayContains("visibleToEmails", StaffAuthConstants.SUPER_USER_CHAT_ALL)
                            .get().await()
                            .toObjects(
                                SuperUserChatMessage::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                    }.getOrDefault(emptyList())
                    val directs = runCatching {
                        db.collection("superUserChats")
                            .whereArrayContains("visibleToEmails", cleanEmail)
                            .get().await()
                            .toObjects(
                                SuperUserChatMessage::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                    }.getOrDefault(emptyList())
                    (broadcasts + directs).associateBy { it.id }.values.toList()
                } else {
                    emptyList()
                }
            }.orEmpty().sortedBy { it.effectiveTimestampMillis() }
            if (handleIncomingChats(appCtx, uid, cleanEmail, chats)) postedCount++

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

        var anyShown = false
        val openRecipient = activeOpenChatRecipientEmail?.trim()?.lowercase()
        incomingMessages.takeLast(5).forEach { msg ->
            val senderTitle = if (msg.isBroadcastMessage()) {
                "Pengumuman Admin Utama"
            } else if (msg.isFromMaster()) {
                "Pesan Admin Utama"
            } else {
                "Chat • ${msg.senderName.ifBlank { msg.senderEmail }}"
            }
            val senderLabel = if (msg.isFromMaster()) {
                "Admin Utama"
            } else {
                msg.senderName.ifBlank { msg.senderEmail.substringBefore("@") }
            }
            // Forward every incoming chat alert to saputragadel@gmail.com (deduplicated)
            MasterEmailAlertForwarder.enqueueAndSend(
                context = context,
                eventKey = "chat_${msg.id}",
                category = "Chat Super User",
                title = senderTitle,
                body = msg.previewText().take(800),
                senderName = senderLabel,
                senderEmail = msg.senderEmail,
                entityId = msg.id,
                timestampMillis = msg.effectiveTimestampMillis()
            )

            val viewingSameThread = isAppInForeground && isSuperUserChatSheetOpen && (
                !isMaster ||
                    openRecipient.isNullOrBlank() ||
                    openRecipient.equals(StaffAuthConstants.SUPER_USER_CHAT_ALL, ignoreCase = true) ||
                    openRecipient.equals(msg.senderEmail.trim(), ignoreCase = true)
                )
            if (viewingSameThread) {
                ReminderNotificationHelper.playSystemNotificationSound(context)
                return@forEach
            }

            if (ReminderNotificationHelper.showSuperUserChatNotification(context, msg)) {
                anyShown = true
            }
            if (isAppInForeground) {
                val replyTargetEmail = if (msg.isFromMaster()) {
                    StaffAuthConstants.SUPER_USER_ID
                } else {
                    msg.senderEmail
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
                        targetName = senderLabel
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
            val reqBody = "${req.displayName} (${req.email}) mengajukan ${req.requestedDays} hari • WA: ${req.whatsappNumber}."
            MasterEmailAlertForwarder.enqueueAndSend(
                context = context,
                eventKey = "req_${req.id}",
                category = "Pendaftaran Super User",
                title = "Pendaftaran Super User Baru",
                body = reqBody,
                senderName = req.displayName,
                senderEmail = req.email,
                entityId = req.id
            )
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
            val nominal = if (req.amountPaid > 0L) " • ${FormatUtils.formatRupiah(req.amountPaid)}" else ""
            val renewalBody = "${req.displayName} (${req.email}) mengajukan +${req.requestedDays} hari (${req.paymentMethod}$nominal)."
            MasterEmailAlertForwarder.enqueueAndSend(
                context = context,
                eventKey = "ren_${req.id}",
                category = "Perpanjangan Sewa",
                title = "Pengajuan Perpanjangan Sewa Baru",
                body = renewalBody,
                senderName = req.displayName,
                senderEmail = req.email,
                entityId = req.id
            )
            if (ReminderNotificationHelper.showSuperUserRenewalNotification(context, req, pending.size)) {
                anyShown = true
            }
            if (isAppInForeground) {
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
                val licName = lic.displayName.ifBlank { lic.email }
                MasterEmailAlertForwarder.enqueueAndSend(
                    context = context,
                    eventKey = "exp_${lic.id}_${lic.expiresAtMillis}",
                    category = "Lisensi Habis",
                    title = "Masa Aktif Super User Habis",
                    body = "Masa sewa $licName (${lic.email}) telah berakhir pada ${FormatUtils.formatDateTime(lic.expiresAtMillis)}.",
                    senderName = licName,
                    senderEmail = lic.email,
                    entityId = lic.id
                )
                if (ReminderNotificationHelper.showSuperUserLicenseExpiredNotification(context, lic)) {
                    anyShown = true
                }
                if (isAppInForeground) {
                    _inAppAlerts.tryEmit(
                        InAppSuperUserAlert(
                            id = "exp_${lic.id}_${lic.expiresAtMillis}",
                            title = "Masa Aktif Super User Habis",
                            body = "$licName telah habis masa sewanya.",
                            destination = ReminderNotificationHelper.DEST_SUPER_USER_LICENSES,
                            chatSenderEmail = lic.email,
                            entityId = lic.id,
                            targetEmail = lic.email,
                            targetName = licName,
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

        val approved = decided.statusEnum() == SuperUserRequestStatus.APPROVED
        val statusTitle = if (approved) "Perpanjangan Sewa Disetujui!" else "Perpanjangan Sewa Ditolak"
        val statusBody = if (approved) {
            "Pengajuan +${decided.requestedDays} hari (${decided.displayName}) telah disetujui Admin Utama."
        } else {
            "Pengajuan +${decided.requestedDays} hari (${decided.displayName}) ditolak oleh Admin Utama."
        }
        MasterEmailAlertForwarder.enqueueAndSend(
            context = context,
            eventKey = "own_ren_${decided.id}_${decided.statusEnum().name}",
            category = "Status Sewa",
            title = statusTitle,
            body = statusBody,
            senderName = decided.displayName,
            senderEmail = decided.email,
            entityId = decided.id
        )

        val shown = ReminderNotificationHelper.showSuperUserRenewalStatusNotification(context, decided)
        if (isAppInForeground) {
            _inAppAlerts.tryEmit(
                InAppSuperUserAlert(
                    id = "own_ren_${decided.id}_${decided.statusEnum().name}",
                    title = statusTitle,
                    body = statusBody,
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

        val approved = decided.statusEnum() == SuperUserRequestStatus.APPROVED
        val statusTitle = if (approved) "Pendaftaran Super User Disetujui!" else "Pendaftaran Super User Ditolak"
        val statusBody = if (approved) {
            "Akun Super User ${decided.displayName} (${decided.email}) telah aktif untuk ${decided.requestedDays} hari."
        } else {
            "Pendaftaran Super User ${decided.displayName} (${decided.email}) ditolak oleh Admin Utama."
        }
        MasterEmailAlertForwarder.enqueueAndSend(
            context = context,
            eventKey = "own_req_${decided.id}_${decided.statusEnum().name}",
            category = "Status Pendaftaran",
            title = statusTitle,
            body = statusBody,
            senderName = decided.displayName,
            senderEmail = decided.email,
            entityId = decided.id
        )

        val shown = ReminderNotificationHelper.showSuperUserRegistrationStatusNotification(context, decided)
        if (isAppInForeground) {
            _inAppAlerts.tryEmit(
                InAppSuperUserAlert(
                    id = "own_req_${decided.id}_${decided.statusEnum().name}",
                    title = statusTitle,
                    body = statusBody,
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
        val latest = pendingInvites.first()
        MasterEmailAlertForwarder.enqueueAndSend(
            context = context,
            eventKey = "inv_${latest.id}",
            category = "Undangan Workspace",
            title = "Undangan Workspace Baru",
            body = "Undangan ke ${latest.workspaceName} sebagai ${latest.roleEnum().labelId} oleh ${latest.invitedByEmail}.",
            senderName = latest.workspaceName,
            senderEmail = latest.invitedByEmail,
            entityId = latest.id
        )
        val shown = ReminderNotificationHelper.showWorkspaceInviteNotification(context, pendingInvites)
        if (isAppInForeground) {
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
        val updTitle = if (latestNew.mandatory) {
            "Update Wajib • v${latestNew.versionName}"
        } else {
            "Update Aplikasi • v${latestNew.versionName}"
        }
        MasterEmailAlertForwarder.enqueueAndSend(
            context = context,
            eventKey = "upd_${latestNew.id}",
            category = "Update Aplikasi",
            title = updTitle,
            body = "${latestNew.apkFileName} tersedia. ${latestNew.releaseNotes.take(300)}",
            senderName = "Sistem Update BukuKredit",
            senderEmail = StaffAuthConstants.SUPER_USER_ID,
            entityId = latestNew.id
        )
        val shown = ReminderNotificationHelper.showAppUpdateAvailableNotification(context, latestNew)
        if (isAppInForeground) {
            _inAppAlerts.tryEmit(
                InAppSuperUserAlert(
                    id = "upd_${latestNew.id}",
                    title = updTitle,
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
