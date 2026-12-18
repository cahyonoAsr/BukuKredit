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
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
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
    const val DEST_MIDTRANS_PAYMENT = "midtrans_payment"

    private const val NOTIFICATION_ID = 2041
    private const val SUPER_USER_REQ_NOTIFICATION_BASE_ID = 2600
    private const val SUPER_USER_CHAT_NOTIFICATION_BASE_ID = 2100
    private const val SUPER_USER_RENEWAL_NOTIFICATION_BASE_ID = 3100
    private const val SUPER_USER_LICENSE_EXPIRED_BASE_ID = 3600
    private const val APP_UPDATE_NOTIFICATION_BASE_ID = 4100
    private const val FCM_PUSH_NOTIFICATION_BASE_ID = 4600
    private const val MIDTRANS_PAYMENT_NOTIFICATION_BASE_ID = 5100
    private const val SUPER_USER_RENEWAL_STATUS_NOTIFICATION_ID = 2045
    private const val SUPER_USER_REG_STATUS_NOTIFICATION_ID = 2046
    private const val WORKSPACE_INVITE_NOTIFICATION_ID = 2047
    private const val SUPER_ADMIN_TEST_NOTIFICATION_ID = 2098
    private const val DAILY_JOB_ID = 4091
    private const val SUPER_USER_SYNC_JOB_ID = 4092
    private const val SUPER_USER_IMMEDIATE_JOB_ID = 4093
    private const val SUPER_USER_CHAT_GROUP_KEY = "com.bukukredit.bukukredit.SUPER_USER_CHAT_GROUP"
    private const val SUPER_USER_ADMIN_GROUP_KEY = "com.bukukredit.bukukredit.SUPER_USER_ADMIN_GROUP"
    private const val MIDTRANS_PAYMENT_GROUP_KEY = "com.bukukredit.bukukredit.MIDTRANS_PAYMENT_GROUP"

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

    fun stopActiveSystemNotificationSound() {
        runCatching {
            activeSystemRingtone?.let { prev ->
                if (prev.isPlaying) prev.stop()
            }
            activeSystemRingtone = null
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

            val midtransChannelId = context.getString(R.string.midtrans_payment_channel_id)
            val midtransChannel = NotificationChannel(
                midtransChannelId,
                context.getString(R.string.midtrans_payment_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.midtrans_payment_channel_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 220L, 100L, 220L)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(soundUri, audioAttrs)
                setShowBadge(true)
            }
            manager.createNotificationChannel(midtransChannel)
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

    fun showDueRemindersNotification(context: Context, credits: List<CreditContract>): Boolean {
        if (!hasNotificationPermission(context)) return false
        val dueItems = credits.filter {
            val urgency = it.dueUrgency()
            urgency == DueUrgency.OVERDUE || urgency == DueUrgency.DUE_TODAY
        }
        if (dueItems.isEmpty()) return false

        ensureChannel(context)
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

        val title = if (message.isBroadcastMessage()) {
            "Pengumuman Admin Utama • Semua Super User"
        } else if (message.isFromMaster()) {
            "Pesan Admin Utama (${message.senderName.ifBlank { "Admin Utama" }})"
        } else {
            "Chat Super User • ${message.senderName.ifBlank { message.senderEmail }}"
        }
        val body = message.previewText().take(240)
        val notificationId = SUPER_USER_CHAT_NOTIFICATION_BASE_ID +
            ((message.id.hashCode() and 0x7fffffff) % 450)

        val senderEmailForTap = if (!message.isFromMaster()) message.senderEmail else null
        val pendingIntent = buildLaunchPendingIntent(
            context = context,
            requestCode = notificationId,
            destination = DEST_SUPER_USER_CHAT,
            chatSenderEmail = senderEmailForTap
        )
        val replyTargetEmail = if (message.isFromMaster()) {
            com.bukukredit.bukukredit.data.model.StaffAuthConstants.SUPER_USER_ID
        } else {
            message.senderEmail
        }
        val replyTargetName = if (message.isFromMaster()) {
            "Admin Utama"
        } else {
            message.senderName.ifBlank { message.senderEmail.substringBefore("@") }
        }
        val remoteInput = RemoteInput.Builder(SuperUserNotificationActionReceiver.KEY_TEXT_REPLY)
            .setLabel("Ketik balasan cepat...")
            .build()
        val replyPi = buildActionReceiverPendingIntent(
            context = context,
            requestCode = notificationId * 10 + 1,
            action = SuperUserNotificationActionReceiver.ACTION_QUICK_REPLY_CHAT,
            notificationId = notificationId,
            entityId = message.id,
            targetEmail = replyTargetEmail,
            targetName = replyTargetName,
            mutable = true
        )
        val replyAction = NotificationCompat.Action.Builder(
            0,
            "Balas Cepat",
            replyPi
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()

        val markReadPi = buildActionReceiverPendingIntent(
            context = context,
            requestCode = notificationId * 10 + 2,
            action = SuperUserNotificationActionReceiver.ACTION_MARK_CHAT_READ,
            notificationId = notificationId,
            entityId = message.id
        )

        val notification = buildHighPrioritySuperUserBuilder(
            context = context,
            title = title,
            body = body,
            pendingIntent = pendingIntent,
            subText = "Chat Super User"
        )
            .addAction(replyAction)
            .addAction(0, "Tandai Dibaca", markReadPi)
            .setGroup(SUPER_USER_CHAT_GROUP_KEY)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, notification)
        return true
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
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val notificationId = FCM_PUSH_NOTIFICATION_BASE_ID +
            ((messageId.ifBlank { "$title:$body" }.hashCode() and 0x7fffffff) % 400)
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

    fun showMidtransPaymentResultNotification(
        context: Context,
        orderId: String,
        title: String,
        body: String,
        subText: String = "Pembayaran Midtrans"
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val key = orderId.ifBlank { "$title:$body" }
        val notificationId = MIDTRANS_PAYMENT_NOTIFICATION_BASE_ID +
            ((key.hashCode() and 0x7fffffff) % 450)
        val pendingIntent = buildLaunchPendingIntent(
            context = context,
            requestCode = notificationId,
            destination = DEST_MIDTRANS_PAYMENT
        )
        val channelId = context.getString(R.string.midtrans_payment_channel_id)
        val soundUri = systemNotificationSoundUri()
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setTicker("$title: $body")
            .setSubText(subText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0L, 220L, 100L, 220L))
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setGroup(MIDTRANS_PAYMENT_GROUP_KEY)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_ALL)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, notification)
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setRequiresBatteryNotLow(true)
        }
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
     * Schedules battery-friendly persistent periodic background checks (with flex window and
     * battery-not-low guard so Android batches cellular/Wi-Fi radio wakeups) so Super Users
     * keep receiving alerts without draining battery.
     */
    fun scheduleSuperUserBackgroundSync(context: Context, enabled: Boolean) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        if (!enabled) {
            scheduler.cancel(SUPER_USER_SYNC_JOB_ID)
            scheduler.cancel(SUPER_USER_IMMEDIATE_JOB_ID)
            return
        }
        val alreadyScheduled = scheduler.getPendingJob(SUPER_USER_SYNC_JOB_ID) != null
        if (alreadyScheduled) return

        val component = ComponentName(context, SuperUserNotificationJobService::class.java)
        val builder = JobInfo.Builder(SUPER_USER_SYNC_JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setBackoffCriteria(60_000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
            .setPersisted(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setRequiresBatteryNotLow(true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            builder.setPeriodic(60L * 60L * 1000L, 20L * 60L * 1000L)
        } else {
            builder.setPeriodic(60L * 60L * 1000L)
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
        if (scheduler.getPendingJob(SUPER_USER_IMMEDIATE_JOB_ID) != null) return
        val component = ComponentName(context, SuperUserNotificationJobService::class.java)
        val builder = JobInfo.Builder(SUPER_USER_IMMEDIATE_JOB_ID, component)
            .setMinimumLatency(delayMs.coerceAtLeast(15_000L))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setBackoffCriteria(60_000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder.setRequiresBatteryNotLow(true)
        }
        runCatching {
            scheduler.schedule(builder.build())
        }
    }
}
