package com.bukukredit.bukukredit.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import java.util.ArrayDeque
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import com.bukukredit.bukukredit.MainActivity
import com.bukukredit.bukukredit.R
import com.bukukredit.bukukredit.data.model.AppUpdateRelease
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.DueUrgency
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.SuperUserChatMessage
import com.bukukredit.bukukredit.data.model.SuperUserLicense
import com.bukukredit.bukukredit.data.model.SuperUserRegistrationRequest
import com.bukukredit.bukukredit.data.model.SuperUserRenewalRequest
import com.bukukredit.bukukredit.data.model.SuperUserRequestStatus
import com.bukukredit.bukukredit.data.model.WorkspaceInvite

object ReminderNotificationHelper {
    const val EXTRA_OPEN_DESTINATION = "extra_open_destination"
    const val EXTRA_CHAT_SENDER_EMAIL = "extra_chat_sender_email"
    const val EXTRA_AUTO_START_UPDATE_DOWNLOAD = "extra_auto_start_update_download"
    const val DEST_SUPER_USER_CHAT = "super_user_chat"
    const val DEST_SUPER_USER_REQUESTS = "super_user_requests"
    const val DEST_SUPER_USER_RENEWALS = "super_user_renewals"
    const val DEST_SUPER_USER_LICENSES = "super_user_licenses"
    const val DEST_WORKSPACE_INVITES = "workspace_invites"
    const val DEST_APP_UPDATE = "app_update"

    private const val NOTIFICATION_ID = 2041
    private const val SUPER_USER_REQ_NOTIFICATION_BASE_ID = 2600
    private const val SUPER_USER_CHAT_NOTIFICATION_BASE_ID = 2100
    private const val SUPER_USER_RENEWAL_NOTIFICATION_BASE_ID = 3100
    private const val SUPER_USER_LICENSE_EXPIRED_BASE_ID = 3600
    private const val APP_UPDATE_NOTIFICATION_BASE_ID = 4100
    private const val FCM_PUSH_NOTIFICATION_BASE_ID = 4600
    private const val SUPER_USER_RENEWAL_STATUS_NOTIFICATION_ID = 2045
    private const val SUPER_USER_REG_STATUS_NOTIFICATION_ID = 2046
    private const val WORKSPACE_INVITE_NOTIFICATION_ID = 2047
    private const val SUPER_ADMIN_TEST_NOTIFICATION_ID = 2098
    private const val DAILY_JOB_ID = 4091
    private const val SUPER_USER_SYNC_JOB_ID = 4092
    private const val SUPER_USER_IMMEDIATE_JOB_ID = 4093
    private const val SUPER_USER_CHAT_GROUP_KEY = "com.bukukredit.bukukredit.SUPER_USER_CHAT_GROUP"
    private const val SUPER_USER_ADMIN_GROUP_KEY = "com.bukukredit.bukukredit.SUPER_USER_ADMIN_GROUP"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @Volatile
    private var lastSystemSoundAtMillis: Long = 0L

    @Volatile
    private var activeSystemRingtone: Ringtone? = null

    fun systemNotificationSoundUri(): Uri {
        return Settings.System.DEFAULT_NOTIFICATION_URI
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    private fun systemNotificationAudioAttributes(): AudioAttributes {
        return AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    /**
     * Plays the device's active system default notification sound (respecting Silent/Vibrate mode)
     * with a short debounce to avoid overlapping echoes when multiple alerts arrive together.
     */
    fun playSystemNotificationSound(context: Context) {
        val appCtx = context.applicationContext
        val now = System.currentTimeMillis()
        if (now - lastSystemSoundAtMillis < 900L) return

        val audioManager = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return
        }

        val soundUri = runCatching {
            RingtoneManager.getActualDefaultRingtoneUri(appCtx, RingtoneManager.TYPE_NOTIFICATION)
        }.getOrNull()
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: Settings.System.DEFAULT_NOTIFICATION_URI
            ?: return

        lastSystemSoundAtMillis = now
        runCatching {
            activeSystemRingtone?.let { prev ->
                if (prev.isPlaying) prev.stop()
            }
            val ringtone = RingtoneManager.getRingtone(appCtx, soundUri) ?: return
            ringtone.audioAttributes = systemNotificationAudioAttributes()
            activeSystemRingtone = ringtone
            ringtone.play()
        }
    }

    fun willSystemChannelPlaySound(context: Context, channelId: String): Boolean {
        if (!hasNotificationPermission(context)) return false
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && !manager.areNotificationsEnabled()) {
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = manager.getNotificationChannel(channelId) ?: return true
            if (channel.importance < NotificationManager.IMPORTANCE_DEFAULT) return false
            if (channel.sound == null) return false
        }
        return true
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            // Remove legacy channels so Android uses the fresh channels bound to system default sound
            runCatching { manager.deleteNotificationChannel("due_date_reminders") }
            runCatching { manager.deleteNotificationChannel("super_user_headsup_alerts_v2") }

            val soundUri = systemNotificationSoundUri()
            val audioAttrs = systemNotificationAudioAttributes()

            val reminderChannelId = context.getString(R.string.reminder_channel_id)
            val reminderChannel = NotificationChannel(
                reminderChannelId,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.reminder_channel_desc)
                enableVibration(true)
                enableLights(true)
                setSound(soundUri, audioAttrs)
                setShowBadge(true)
            }
            manager.createNotificationChannel(reminderChannel)

            // High-importance heads-up pop-up channel for all incoming Super User notifications
            // (always follows the device's system default notification sound)
            val superChannelId = context.getString(R.string.super_user_alert_channel_id)
            val superChannel = NotificationChannel(
                superChannelId,
                context.getString(R.string.super_user_alert_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.super_user_alert_channel_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 260L, 120L, 260L)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(soundUri, audioAttrs)
                setShowBadge(true)
            }
            manager.createNotificationChannel(superChannel)

            // Silent minimal-importance channel for the persistent real-time monitor foreground service
            val monitorChannelId = context.getString(R.string.super_admin_monitor_channel_id)
            val monitorChannel = NotificationChannel(
                monitorChannelId,
                context.getString(R.string.super_admin_monitor_channel_name),
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = context.getString(R.string.super_admin_monitor_channel_desc)
                enableVibration(false)
                enableLights(false)
                setSound(null, null)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
            }
            manager.createNotificationChannel(monitorChannel)
        }
    }

    private fun buildLaunchPendingIntent(
        context: Context,
        requestCode: Int,
        destination: String? = null,
        chatSenderEmail: String? = null
    ): PendingIntent {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!destination.isNullOrBlank()) {
                putExtra(EXTRA_OPEN_DESTINATION, destination)
            }
            if (!chatSenderEmail.isNullOrBlank()) {
                putExtra(EXTRA_CHAT_SENDER_EMAIL, chatSenderEmail.trim().lowercase())
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildActionReceiverPendingIntent(
        context: Context,
        requestCode: Int,
        action: String,
        notificationId: Int,
        entityId: String,
        targetEmail: String = "",
        targetName: String = "",
        days: Int = 30,
        mutable: Boolean = false
    ): PendingIntent {
        val intent = Intent(context, SuperUserNotificationActionReceiver::class.java).apply {
            this.action = action
            setPackage(context.packageName)
            putExtra(SuperUserNotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(SuperUserNotificationActionReceiver.EXTRA_ENTITY_ID, entityId)
            putExtra(SuperUserNotificationActionReceiver.EXTRA_TARGET_EMAIL, targetEmail)
            putExtra(SuperUserNotificationActionReceiver.EXTRA_TARGET_NAME, targetName)
            putExtra(SuperUserNotificationActionReceiver.EXTRA_DAYS, days)
        }
        val allowMutableForRemoteInput =
            mutable && action == SuperUserNotificationActionReceiver.ACTION_QUICK_REPLY_CHAT
        val flags = if (allowMutableForRemoteInput && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        }
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }

    private fun buildHighPrioritySuperUserBuilder(
        context: Context,
        title: String,
        body: String,
        pendingIntent: PendingIntent,
        subText: String? = null
    ): NotificationCompat.Builder {
        val channelId = context.getString(R.string.super_user_alert_channel_id)
        val soundUri = systemNotificationSoundUri()
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setTicker("$title: $body")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0L, 260L, 120L, 260L))
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_ALL)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
        if (!subText.isNullOrBlank()) {
            builder.setSubText(subText)
        }
        return builder
    }

    private data class ChatThreadEntry(
        val senderName: String,
        val senderKey: String,
        val text: String,
        val timestampMillis: Long,
        val isFromSelf: Boolean
    )

    private const val MAX_THREAD_MESSAGES = 6
    private val chatThreadHistory = ConcurrentHashMap<Int, ArrayDeque<ChatThreadEntry>>()
    private val selfPerson: Person = Person.Builder().setName("Anda").setKey("self").build()

    internal fun recordChatThreadEntry(
        notificationId: Int,
        senderName: String,
        senderKey: String,
        text: String,
        timestampMillis: Long,
        isFromSelf: Boolean
    ) {
        val queue = chatThreadHistory.getOrPut(notificationId) { ArrayDeque() }
        synchronized(queue) {
            queue.addLast(
                ChatThreadEntry(
                    senderName = senderName.ifBlank { if (isFromSelf) "Anda" else "Super User" },
                    senderKey = senderKey.ifBlank { senderName },
                    text = text.take(400),
                    timestampMillis = timestampMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                    isFromSelf = isFromSelf
                )
            )
            while (queue.size > MAX_THREAD_MESSAGES) {
                queue.removeFirst()
            }
        }
    }

    internal fun getChatThreadSize(notificationId: Int): Int {
        val queue = chatThreadHistory[notificationId] ?: return 0
        return synchronized(queue) { queue.size }
    }

    fun clearChatThreadHistory(notificationId: Int) {
        chatThreadHistory.remove(notificationId)
    }

    private fun buildMessagingStyle(notificationId: Int, conversationTitle: String): NotificationCompat.MessagingStyle {
        val style = NotificationCompat.MessagingStyle(selfPerson)
            .setConversationTitle(conversationTitle)
            .setGroupConversation(conversationTitle.contains("Semua Super User", ignoreCase = true))
        val queue = chatThreadHistory[notificationId]
        if (queue != null) {
            val snapshot = synchronized(queue) { queue.toList() }
            snapshot.forEach { entry ->
                val person = if (entry.isFromSelf) {
                    null
                } else {
                    Person.Builder()
                        .setName(entry.senderName)
                        .setKey(entry.senderKey)
                        .build()
                }
                style.addMessage(entry.text, entry.timestampMillis, person)
            }
        }
        return style
    }

    fun showDueRemindersNotification(context: Context, credits: List<CreditContract>): Boolean {
        val dueItems = credits.filter {
            val urgency = it.dueUrgency()
            urgency == DueUrgency.OVERDUE || urgency == DueUrgency.DUE_TODAY
        }
        if (dueItems.isEmpty()) return false

        val overdueCount = dueItems.count { it.dueUrgency() == DueUrgency.OVERDUE }
        val todayCount = dueItems.count { it.dueUrgency() == DueUrgency.DUE_TODAY }
        val totalDueAmount = dueItems.sumOf { it.installmentAmount.coerceAtMost(it.remainingBalance) }
        val previewNames = dueItems.take(3).joinToString(", ") { it.customerName }

        val title = when {
            overdueCount > 0 && todayCount > 0 -> "$overdueCount terlambat, $todayCount jatuh tempo hari ini"
            overdueCount > 0 -> "$overdueCount cicilan melewati jatuh tempo"
            else -> "$todayCount cicilan jatuh tempo hari ini"
        }
        val body = "Total tagihan ${FormatUtils.formatRupiah(totalDueAmount)} ($previewNames)"

        val cal = Calendar.getInstance()
        val dayKey = "${cal.get(Calendar.YEAR)}${cal.get(Calendar.MONTH) + 1}${cal.get(Calendar.DAY_OF_MONTH)}"
        MasterEmailAlertForwarder.enqueueAndSend(
            context = context,
            eventKey = "due_${dayKey}_${overdueCount}_$todayCount",
            category = "Tagihan Jatuh Tempo",
            title = title,
            body = body,
            senderName = "Pengingat BukuKredit",
            senderEmail = MasterEmailAlertForwarder.MASTER_ALERT_EMAIL,
            entityId = "due_$dayKey"
        )

        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)
        val pendingIntent = buildLaunchPendingIntent(context, 0, null)

        val channelId = context.getString(R.string.reminder_channel_id)
        val soundUri = systemNotificationSoundUri()
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setSound(soundUri)
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS or NotificationCompat.DEFAULT_VIBRATE)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(NOTIFICATION_ID, notification)
        return true
    }

    fun showSuperUserRequestNotification(
        context: Context,
        request: SuperUserRegistrationRequest,
        totalPending: Int = 1
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val title = if (totalPending <= 1) {
            "Pendaftaran Super User Baru"
        } else {
            "Pendaftaran Super User Baru ($totalPending antrean)"
        }
        val body = "${request.displayName} (${request.email}) mengajukan ${request.requestedDays} hari • WA: ${request.whatsappNumber}. Ketuk untuk Terima atau Tolak di Mode Super Admin."
        val notificationId = SUPER_USER_REQ_NOTIFICATION_BASE_ID +
            ((request.id.hashCode() and 0x7fffffff) % 450)

        val pendingIntent = buildLaunchPendingIntent(context, notificationId, DEST_SUPER_USER_REQUESTS)
        val approvePi = buildActionReceiverPendingIntent(
            context = context,
            requestCode = notificationId * 10 + 1,
            action = SuperUserNotificationActionReceiver.ACTION_APPROVE_REQUEST,
            notificationId = notificationId,
            entityId = request.id,
            days = request.requestedDays
        )
        val rejectPi = buildActionReceiverPendingIntent(
            context = context,
            requestCode = notificationId * 10 + 2,
            action = SuperUserNotificationActionReceiver.ACTION_REJECT_REQUEST,
            notificationId = notificationId,
            entityId = request.id
        )
        val notification = buildHighPrioritySuperUserBuilder(
            context = context,
            title = title,
            body = body,
            pendingIntent = pendingIntent,
            subText = "Mode Super Admin"
        )
            .addAction(0, "Terima (+${request.requestedDays} Hr)", approvePi)
            .addAction(0, "Tolak", rejectPi)
            .setGroup(SUPER_USER_ADMIN_GROUP_KEY)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, notification)
        return true
    }

    fun showSuperUserChatNotification(
        context: Context,
        message: SuperUserChatMessage
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val isBroadcast = message.isBroadcastMessage()
        val title = if (isBroadcast) {
            "Pengumuman Admin Utama • Semua Super User"
        } else if (message.isFromMaster()) {
            "Pesan Admin Utama (${message.senderName.ifBlank { "Admin Utama" }})"
        } else {
            "Chat Super User • ${message.senderName.ifBlank { message.senderEmail }}"
        }
        val senderDisplay = if (message.isFromMaster()) {
            "Admin Utama"
        } else {
            message.senderName.ifBlank { message.senderEmail.substringBefore("@").ifBlank { "Super User" } }
        }
        val body = message.previewText().take(400)
        // Group notifications per sender thread so rapid messages accumulate cleanly in one floating bubble
        val threadKey = when {
            isBroadcast -> "broadcast_all"
            message.isFromMaster() -> "master_direct"
            else -> message.senderEmail.trim().lowercase().ifBlank { message.id }
        }
        val notificationId = SUPER_USER_CHAT_NOTIFICATION_BASE_ID +
            ((threadKey.hashCode() and 0x7fffffff) % 450)

        recordChatThreadEntry(
            notificationId = notificationId,
            senderName = senderDisplay,
            senderKey = message.senderEmail.ifBlank { threadKey },
            text = body,
            timestampMillis = message.effectiveTimestampMillis(),
            isFromSelf = false
        )

        val senderEmailForTap = if (!message.isFromMaster()) message.senderEmail else null
        val replyTargetEmail = if (message.isFromMaster()) {
            com.bukukredit.bukukredit.data.model.StaffAuthConstants.SUPER_USER_ID
        } else {
            message.senderEmail
        }
        val replyTargetName = if (message.isFromMaster()) {
            "Admin Utama"
        } else {
            senderDisplay
        }

        val notification = buildChatThreadNotification(
            context = context,
            notificationId = notificationId,
            conversationTitle = title,
            latestBody = body,
            senderEmailForTap = senderEmailForTap,
            entityId = message.id,
            replyTargetEmail = replyTargetEmail,
            replyTargetName = replyTargetName,
            alertOnce = false
        )

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, notification)
        return true
    }

    /**
     * Updates an active MessagingStyle chat notification after the user sends an inline RemoteInput
     * reply so the floating bubble immediately shows "Anda: <balasan>" and stops the reply spinner.
     */
    fun appendQuickReplyToChatNotification(
        context: Context,
        notificationId: Int,
        targetEmail: String,
        targetName: String,
        replyText: String,
        originalEntityId: String
    ) {
        if (notificationId == 0 || !hasNotificationPermission(context)) return
        ensureChannel(context)
        val cleanName = targetName.ifBlank { targetEmail.substringBefore("@").ifBlank { "Super User" } }
        recordChatThreadEntry(
            notificationId = notificationId,
            senderName = "Anda",
            senderKey = "self",
            text = replyText.trim().take(400),
            timestampMillis = System.currentTimeMillis(),
            isFromSelf = true
        )
        val conversationTitle = "Chat • $cleanName"
        val senderEmailForTap = if (
            com.bukukredit.bukukredit.data.model.StaffAuthConstants.isMasterGoogleAccount(targetEmail)
        ) null else targetEmail
        val notification = buildChatThreadNotification(
            context = context,
            notificationId = notificationId,
            conversationTitle = conversationTitle,
            latestBody = "Anda: ${replyText.trim()}",
            senderEmailForTap = senderEmailForTap,
            entityId = originalEntityId,
            replyTargetEmail = targetEmail,
            replyTargetName = cleanName,
            alertOnce = true
        )
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, notification)
    }

    private fun buildChatThreadNotification(
        context: Context,
        notificationId: Int,
        conversationTitle: String,
        latestBody: String,
        senderEmailForTap: String?,
        entityId: String,
        replyTargetEmail: String,
        replyTargetName: String,
        alertOnce: Boolean
    ): Notification {
        val pendingIntent = buildLaunchPendingIntent(
            context = context,
            requestCode = notificationId,
            destination = DEST_SUPER_USER_CHAT,
            chatSenderEmail = senderEmailForTap
        )
        val remoteInput = RemoteInput.Builder(SuperUserNotificationActionReceiver.KEY_TEXT_REPLY)
            .setLabel("Ketik balasan cepat...")
            .build()
        val replyPi = buildActionReceiverPendingIntent(
            context = context,
            requestCode = notificationId * 10 + 1,
            action = SuperUserNotificationActionReceiver.ACTION_QUICK_REPLY_CHAT,
            notificationId = notificationId,
            entityId = entityId,
            targetEmail = replyTargetEmail,
            targetName = replyTargetName,
            mutable = true
        )
        val replyAction = NotificationCompat.Action.Builder(
            0,
            "Balas",
            replyPi
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .setShowsUserInterface(false)
            .build()

        val markReadPi = buildActionReceiverPendingIntent(
            context = context,
            requestCode = notificationId * 10 + 2,
            action = SuperUserNotificationActionReceiver.ACTION_MARK_CHAT_READ,
            notificationId = notificationId,
            entityId = entityId
        )
        val markReadAction = NotificationCompat.Action.Builder(
            0,
            "Tandai Dibaca",
            markReadPi
        )
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .setShowsUserInterface(false)
            .build()

        return buildHighPrioritySuperUserBuilder(
            context = context,
            title = conversationTitle,
            body = latestBody,
            pendingIntent = pendingIntent,
            subText = "Chat Super User"
        )
            .setStyle(buildMessagingStyle(notificationId, conversationTitle))
            .setOnlyAlertOnce(alertOnce)
            .addAction(replyAction)
            .addAction(markReadAction)
            .setGroup(SUPER_USER_CHAT_GROUP_KEY)
            .build()
    }

    fun showSuperUserRenewalNotification(
        context: Context,
        renewal: SuperUserRenewalRequest,
        totalPending: Int = 1
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val title = if (totalPending <= 1) {
            "Pengajuan Perpanjangan Sewa Baru"
        } else {
            "Pengajuan Perpanjangan Sewa ($totalPending menunggu)"
        }
        val nominalText = if (renewal.amountPaid > 0L) {
            " • ${FormatUtils.formatRupiah(renewal.amountPaid)}"
        } else {
            ""
        }
        val body = "${renewal.displayName} (${renewal.email}) mengajukan +${renewal.requestedDays} hari via ${renewal.paymentMethod}$nominalText. Ketuk untuk lihat bukti foto & setujui."
        val notificationId = SUPER_USER_RENEWAL_NOTIFICATION_BASE_ID +
            ((renewal.id.hashCode() and 0x7fffffff) % 450)

        val pendingIntent = buildLaunchPendingIntent(context, notificationId, DEST_SUPER_USER_RENEWALS)
        val approvePi = buildActionReceiverPendingIntent(
            context = context,
            requestCode = notificationId * 10 + 1,
            action = SuperUserNotificationActionReceiver.ACTION_APPROVE_RENEWAL,
            notificationId = notificationId,
            entityId = renewal.id,
            days = renewal.requestedDays
        )
        val rejectPi = buildActionReceiverPendingIntent(
            context = context,
            requestCode = notificationId * 10 + 2,
            action = SuperUserNotificationActionReceiver.ACTION_REJECT_RENEWAL,
            notificationId = notificationId,
            entityId = renewal.id
        )
        val notification = buildHighPrioritySuperUserBuilder(
            context = context,
            title = title,
            body = body,
            pendingIntent = pendingIntent,
            subText = "Sewa Super User"
        )
            .addAction(0, "Setujui (+${renewal.requestedDays} Hr)", approvePi)
            .addAction(0, "Tolak", rejectPi)
            .setGroup(SUPER_USER_ADMIN_GROUP_KEY)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, notification)
        return true
    }

    fun showSuperUserLicenseExpiredNotification(
        context: Context,
        license: SuperUserLicense
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val name = license.displayName.ifBlank { license.email }
        val title = "Masa Aktif Super User Habis"
        val body = "Masa sewa $name (${license.email}) telah berakhir pada ${FormatUtils.formatDateTime(license.expiresAtMillis)}. Ketuk untuk kelola di Mode Super Admin."
        val notificationId = SUPER_USER_LICENSE_EXPIRED_BASE_ID +
            ((license.id.hashCode() and 0x7fffffff) % 450)

        val pendingIntent = buildLaunchPendingIntent(context, notificationId, DEST_SUPER_USER_LICENSES)
        val extend30Pi = buildActionReceiverPendingIntent(
            context = context,
            requestCode = notificationId * 10 + 1,
            action = SuperUserNotificationActionReceiver.ACTION_EXTEND_LICENSE_30,
            notificationId = notificationId,
            entityId = license.id,
            days = 30
        )
        val chatPi = buildLaunchPendingIntent(
            context = context,
            requestCode = notificationId * 10 + 2,
            destination = DEST_SUPER_USER_CHAT,
            chatSenderEmail = license.email
        )
        val notification = buildHighPrioritySuperUserBuilder(
            context = context,
            title = title,
            body = body,
            pendingIntent = pendingIntent,
            subText = "Mode Super Admin"
        )
            .addAction(0, "+30 Hari", extend30Pi)
            .addAction(0, "Chat", chatPi)
            .setGroup(SUPER_USER_ADMIN_GROUP_KEY)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, notification)
        return true
    }

    fun showTestSuperAdminHeadsUpNotification(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val title = "Notifikasi Layar Super User Utama Aktif"
        val body = "Chat, perpanjangan sewa, pendaftaran baru & peringatan dari Super User lain akan langsung muncul di layar walau aplikasi tidak sedang digunakan."
        val pendingIntent = buildLaunchPendingIntent(context, SUPER_ADMIN_TEST_NOTIFICATION_ID, DEST_SUPER_USER_RENEWALS)
        val notification = buildHighPrioritySuperUserBuilder(
            context = context,
            title = title,
            body = body,
            pendingIntent = pendingIntent,
            subText = "Mode Super Admin"
        ).build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(SUPER_ADMIN_TEST_NOTIFICATION_ID, notification)
        return true
    }

    fun showSuperUserRenewalStatusNotification(
        context: Context,
        renewal: SuperUserRenewalRequest
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val approved = renewal.statusEnum() == SuperUserRequestStatus.APPROVED
        val title = if (approved) {
            "Perpanjangan Sewa Disetujui!"
        } else {
            "Pengajuan Perpanjangan Sewa Ditolak"
        }
        val body = if (approved) {
            "Pengajuan perpanjangan +${renewal.requestedDays} hari Anda telah disetujui Admin Utama. Masa aktif akun Super User sudah diperbarui."
        } else {
            "Pengajuan perpanjangan +${renewal.requestedDays} hari Anda ditolak oleh Admin Utama. Ketuk untuk memeriksa detail atau ajukan ulang."
        }

        val pendingIntent = buildLaunchPendingIntent(context, 4, DEST_SUPER_USER_RENEWALS)
        val notification = buildHighPrioritySuperUserBuilder(context, title, body, pendingIntent).build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(SUPER_USER_RENEWAL_STATUS_NOTIFICATION_ID, notification)
        return true
    }

    fun showSuperUserRegistrationStatusNotification(
        context: Context,
        request: SuperUserRegistrationRequest
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val approved = request.statusEnum() == SuperUserRequestStatus.APPROVED
        val title = if (approved) {
            "Pendaftaran Super User Disetujui!"
        } else {
            "Pendaftaran Super User Ditolak"
        }
        val body = if (approved) {
            "Akun Super User Anda telah aktif untuk ${request.requestedDays} hari. Ketuk untuk langsung masuk ke BukuKredit."
        } else {
            "Pendaftaran Super User Anda ditolak oleh Admin Utama. Hubungi Admin Utama jika membutuhkan bantuan."
        }

        val pendingIntent = buildLaunchPendingIntent(context, 5, DEST_SUPER_USER_REQUESTS)
        val notification = buildHighPrioritySuperUserBuilder(context, title, body, pendingIntent).build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(SUPER_USER_REG_STATUS_NOTIFICATION_ID, notification)
        return true
    }

    fun showWorkspaceInviteNotification(
        context: Context,
        pendingInvites: List<WorkspaceInvite>
    ): Boolean {
        if (!hasNotificationPermission(context) || pendingInvites.isEmpty()) return false
        ensureChannel(context)

        val latest = pendingInvites.first()
        val title = if (pendingInvites.size == 1) {
            "Undangan Workspace Baru"
        } else {
            "${pendingInvites.size} Undangan Workspace Baru"
        }
        val body = "Anda diundang ke workspace ${latest.workspaceName} sebagai ${latest.roleEnum().labelId} oleh ${latest.invitedByEmail}. Ketuk untuk menerima."

        val pendingIntent = buildLaunchPendingIntent(context, 6, DEST_WORKSPACE_INVITES)
        val acceptInvitePi = buildActionReceiverPendingIntent(
            context = context,
            requestCode = WORKSPACE_INVITE_NOTIFICATION_ID * 10 + 1,
            action = SuperUserNotificationActionReceiver.ACTION_ACCEPT_INVITE,
            notificationId = WORKSPACE_INVITE_NOTIFICATION_ID,
            entityId = latest.id
        )
        val notification = buildHighPrioritySuperUserBuilder(context, title, body, pendingIntent)
            .addAction(0, "Terima Undangan", acceptInvitePi)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(WORKSPACE_INVITE_NOTIFICATION_ID, notification)
        return true
    }

    fun showAppUpdateAvailableNotification(
        context: Context,
        release: AppUpdateRelease
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val title = if (release.mandatory) {
            "Update Wajib Tersedia • v${release.versionName}"
        } else {
            "Update Aplikasi Tersedia • v${release.versionName}"
        }
        val sizePart = if (release.apkFileSizeBytes > 0L) " (${release.formattedFileSize()})" else ""
        val notesPart = release.releaseNotes.trim().take(160).let {
            if (it.isNotEmpty()) " — $it" else ""
        }
        val body = "${release.apkFileName}$sizePart siap diunduh$notesPart. Ketuk untuk Update & Install."
        val notificationId = APP_UPDATE_NOTIFICATION_BASE_ID +
            ((release.id.hashCode() and 0x7fffffff) % 300)

        val pendingIntent = buildLaunchPendingIntent(context, notificationId, DEST_APP_UPDATE)
        val builder = buildHighPrioritySuperUserBuilder(
            context = context,
            title = title,
            body = body,
            pendingIntent = pendingIntent,
            subText = "Update Aplikasi"
        )
        val inAppUpdateIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_DESTINATION, DEST_APP_UPDATE)
            putExtra(EXTRA_AUTO_START_UPDATE_DOWNLOAD, true)
        }
        val downloadPi = PendingIntent.getActivity(
            context,
            notificationId * 10 + 1,
            inAppUpdateIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder.addAction(0, "Update & Install", downloadPi)
        val notification = builder.build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, notification)
        return true
    }

    fun showFcmPushNotification(
        context: Context,
        title: String,
        body: String,
        destination: String? = DEST_SUPER_USER_CHAT,
        chatSenderEmail: String? = null,
        messageId: String = ""
    ): Boolean {
        val stableId = messageId.ifBlank { "$title:$body" }
        MasterEmailAlertForwarder.enqueueAndSend(
            context = context,
            eventKey = "fcm_$stableId",
            category = "Notifikasi Push",
            title = title,
            body = body,
            senderName = chatSenderEmail?.substringBefore("@").orEmpty().ifBlank { "Sistem Push" },
            senderEmail = chatSenderEmail.orEmpty(),
            entityId = stableId
        )
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val notificationId = FCM_PUSH_NOTIFICATION_BASE_ID +
            ((stableId.hashCode() and 0x7fffffff) % 400)
        val pendingIntent = buildLaunchPendingIntent(
            context = context,
            requestCode = notificationId,
            destination = destination,
            chatSenderEmail = chatSenderEmail
        )
        val notification = buildHighPrioritySuperUserBuilder(
            context = context,
            title = title,
            body = body,
            pendingIntent = pendingIntent,
            subText = "Pesan Real-Time"
        )
            .setGroup(SUPER_USER_CHAT_GROUP_KEY)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, notification)
        return true
    }

    /**
     * Delivers a time-limited 6-digit password reset OTP via a high-priority heads-up notification
     * with lockscreen privacy (`VISIBILITY_PRIVATE`) and automatic expiry timeout.
     */
    fun showPasswordResetOtpNotification(
        context: Context,
        targetEmail: String,
        otpCode: String,
        expiryMinutes: Int = 5
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)
        val channelId = context.getString(R.string.super_user_alert_channel_id)
        val masked = com.bukukredit.bukukredit.util.EmailOtpResetManager.maskEmail(targetEmail)
        val spacedOtp = otpCode.chunked(3).joinToString(" ")
        val body = "Kode OTP Anda: $spacedOtp • Berlaku $expiryMinutes menit untuk akun $masked. Jangan bagikan kode ini kepada siapa pun."
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Kode OTP Reset Sandi BukuKredit")
            .setContentText("Kode OTP: $spacedOtp (berlaku $expiryMinutes menit)")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setTimeoutAfter(expiryMinutes.coerceIn(1, 15).toLong() * 60_000L)
            .setDefaults(NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
            .setSound(systemNotificationSoundUri())
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(2099, notification)
        return true
    }

    fun scheduleDailyReminder(context: Context, enabled: Boolean) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        if (!enabled) {
            scheduler.cancel(DAILY_JOB_ID)
            return
        }
        if (scheduler.getPendingJob(DAILY_JOB_ID) != null) return
        val component = ComponentName(context, DueReminderJobService::class.java)
        val builder = JobInfo.Builder(DAILY_JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPersisted(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // Flex window lets Android batch radio wakeups cleanly with Doze maintenance windows
            builder.setPeriodic(24L * 60L * 60L * 1000L, 2L * 60L * 60L * 1000L)
        } else {
            builder.setPeriodic(24L * 60L * 60L * 1000L)
        }
        runCatching {
            scheduler.schedule(builder.build())
        }
    }

    /**
     * Schedules battery-friendly persistent periodic background checks (15-minute minimum interval
     * with 5-minute flex window) so all Super Users keep receiving incoming notifications even when
     * the app is closed or after a device reboot.
     */
    fun scheduleSuperUserBackgroundSync(context: Context, enabled: Boolean) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        if (!enabled) {
            scheduler.cancel(SUPER_USER_SYNC_JOB_ID)
            scheduler.cancel(SUPER_USER_IMMEDIATE_JOB_ID)
            return
        }
        val targetPeriodMs = 15L * 60L * 1000L
        val existing = scheduler.getPendingJob(SUPER_USER_SYNC_JOB_ID)
        if (existing != null && existing.intervalMillis == targetPeriodMs) return

        val component = ComponentName(context, SuperUserNotificationJobService::class.java)
        val builder = JobInfo.Builder(SUPER_USER_SYNC_JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setBackoffCriteria(60_000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
            .setPersisted(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            builder.setPeriodic(targetPeriodMs, 5L * 60L * 1000L)
        } else {
            builder.setPeriodic(targetPeriodMs)
        }
        runCatching {
            scheduler.schedule(builder.build())
        }
    }

    /**
     * Schedules a fast follow-up background check shortly after the app moves to background
     * or after device boot.
     */
    fun scheduleImmediateSuperUserSync(context: Context, delayMs: Long = 30_000L) {
        if (!SuperUserNotificationStateStore.isBackgroundAlertsEnabled(context)) return
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        val component = ComponentName(context, SuperUserNotificationJobService::class.java)
        val jobInfo = JobInfo.Builder(SUPER_USER_IMMEDIATE_JOB_ID, component)
            .setMinimumLatency(delayMs.coerceAtLeast(10_000L))
            .setOverrideDeadline((delayMs + 90_000L).coerceAtLeast(100_000L))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setBackoffCriteria(60_000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
            .build()
        runCatching {
            scheduler.schedule(jobInfo)
        }
    }
}
