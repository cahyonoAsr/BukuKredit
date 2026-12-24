package com.bukukredit.bukukredit.service

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.bukukredit.bukukredit.R
import com.bukukredit.bukukredit.data.firebase.WorkspaceAccessRepository
import com.bukukredit.bukukredit.data.model.FormatUtils
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles quick-reply and quick-response actions tapped directly from Android heads-up
 * notifications (Balas Cepat, Tandai Dibaca, Setujui/Tolak Sewa, Terima/Tolak Pendaftaran,
 * +30 Hari Lisensi, Terima Undangan) without requiring the user to open the full app.
 */
class SuperUserNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appCtx = context.applicationContext
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val entityId = intent.getStringExtra(EXTRA_ENTITY_ID).orEmpty()
        val targetEmail = intent.getStringExtra(EXTRA_TARGET_EMAIL).orEmpty()
        val targetName = intent.getStringExtra(EXTRA_TARGET_NAME).orEmpty()
        val extraDays = intent.getIntExtra(EXTRA_DAYS, 30)
        val remoteReply = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(KEY_TEXT_REPLY)
            ?.toString()
            ?.trim()
            .orEmpty()

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val user = Firebase.auth.currentUser
                if (user == null) {
                    postStatusUpdate(
                        context = appCtx,
                        notificationId = notificationId,
                        title = "Aksi Gagal",
                        body = "Silakan masuk ke akun Google terlebih dahulu di BukuKredit."
                    )
                    return@launch
                }
                val db = com.bukukredit.bukukredit.data.firebase.FirestoreProvider.getDatabase(appCtx)
                val repo = WorkspaceAccessRepository(db)
                val selfEmail = user.email?.trim()?.lowercase().orEmpty()
                val isMaster = StaffAuthConstants.isMasterGoogleAccount(selfEmail)
                val senderName = if (isMaster) {
                    "Admin Utama"
                } else {
                    user.displayName?.trim().takeUnless { it.isNullOrBlank() }
                        ?: selfEmail.substringBefore("@")
                }

                when (action) {
                    ACTION_QUICK_REPLY_CHAT -> {
                        if (remoteReply.isBlank()) {
                            ReminderNotificationHelper.clearChatThreadHistory(notificationId)
                            cancelNotification(appCtx, notificationId)
                            return@launch
                        }
                        val resolvedTargetEmail = if (isMaster) targetEmail else StaffAuthConstants.SUPER_USER_ID
                        val resolvedTargetName = if (isMaster) targetName else "Admin Utama"
                        val sendResult = repo.sendSuperUserChat(
                            targetEmail = resolvedTargetEmail,
                            targetName = resolvedTargetName,
                            senderDisplayName = senderName,
                            messageText = remoteReply
                        )
                        if (entityId.isNotBlank()) {
                            runCatching { repo.markSuperUserChatsRead(listOf(entityId)) }
                        }
                        if (sendResult.isSuccess) {
                            ReminderNotificationHelper.appendQuickReplyToChatNotification(
                                context = appCtx,
                                notificationId = notificationId,
                                targetEmail = resolvedTargetEmail,
                                targetName = resolvedTargetName,
                                replyText = remoteReply,
                                originalEntityId = entityId
                            )
                        } else {
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Gagal Mengirim Balasan",
                                body = sendResult.exceptionOrNull()?.localizedMessage ?: "Periksa koneksi internet."
                            )
                        }
                    }

                    ACTION_MARK_CHAT_READ -> {
                        if (entityId.isNotBlank()) {
                            runCatching { repo.markSuperUserChatsRead(listOf(entityId)) }
                        }
                        ReminderNotificationHelper.clearChatThreadHistory(notificationId)
                        cancelNotification(appCtx, notificationId)
                    }

                    ACTION_APPROVE_RENEWAL -> {
                        if (entityId.isBlank()) {
                            cancelNotification(appCtx, notificationId)
                            return@launch
                        }
                        val result = repo.approveSuperUserRenewalById(entityId)
                        if (result.isSuccess) {
                            val newExpiry = result.getOrNull() ?: 0L
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Perpanjangan Sewa Disetujui",
                                body = "Aktif sampai ${FormatUtils.formatDate(newExpiry)}."
                            )
                        } else {
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Gagal Menyetujui Sewa",
                                body = result.exceptionOrNull()?.localizedMessage ?: "Buka aplikasi untuk memeriksa."
                            )
                        }
                    }

                    ACTION_REJECT_RENEWAL -> {
                        if (entityId.isBlank()) {
                            cancelNotification(appCtx, notificationId)
                            return@launch
                        }
                        val result = repo.rejectSuperUserRenewalRequest(entityId)
                        if (result.isSuccess) {
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Perpanjangan Sewa Ditolak",
                                body = "Pengajuan telah ditandai ditolak."
                            )
                        } else {
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Gagal Menolak Sewa",
                                body = result.exceptionOrNull()?.localizedMessage ?: "Buka aplikasi untuk memeriksa."
                            )
                        }
                    }

                    ACTION_APPROVE_REQUEST -> {
                        if (entityId.isBlank()) {
                            cancelNotification(appCtx, notificationId)
                            return@launch
                        }
                        val result = repo.approveSuperUserRequestById(entityId)
                        if (result.isSuccess) {
                            val newExpiry = result.getOrNull() ?: 0L
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Pendaftaran Super User Diterima",
                                body = "Akun diaktifkan sampai ${FormatUtils.formatDate(newExpiry)}."
                            )
                        } else {
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Gagal Menerima Pendaftaran",
                                body = result.exceptionOrNull()?.localizedMessage ?: "Buka aplikasi untuk memeriksa."
                            )
                        }
                    }

                    ACTION_REJECT_REQUEST -> {
                        if (entityId.isBlank()) {
                            cancelNotification(appCtx, notificationId)
                            return@launch
                        }
                        val result = repo.rejectSuperUserRequest(entityId)
                        if (result.isSuccess) {
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Pendaftaran Super User Ditolak",
                                body = "Pengajuan pendaftaran telah ditolak."
                            )
                        } else {
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Gagal Menolak Pendaftaran",
                                body = result.exceptionOrNull()?.localizedMessage ?: "Buka aplikasi untuk memeriksa."
                            )
                        }
                    }

                    ACTION_EXTEND_LICENSE_30 -> {
                        if (entityId.isBlank()) {
                            cancelNotification(appCtx, notificationId)
                            return@launch
                        }
                        val days = extraDays.coerceIn(1, 3650)
                        val result = repo.extendSuperUserLicenseById(entityId, days)
                        if (result.isSuccess) {
                            val newExpiry = result.getOrNull() ?: 0L
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Masa Aktif Diperpanjang (+$days Hr)",
                                body = "Berlaku sampai ${FormatUtils.formatDate(newExpiry)}."
                            )
                        } else {
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Gagal Memperpanjang Masa Aktif",
                                body = result.exceptionOrNull()?.localizedMessage ?: "Buka aplikasi untuk memeriksa."
                            )
                        }
                    }

                    ACTION_ACCEPT_INVITE -> {
                        if (entityId.isBlank()) {
                            cancelNotification(appCtx, notificationId)
                            return@launch
                        }
                        val result = repo.acceptWorkspaceInviteById(entityId)
                        if (result.isSuccess) {
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Undangan Workspace Diterima",
                                body = "Anda sekarang bergabung ke workspace tujuan."
                            )
                        } else {
                            postStatusUpdate(
                                context = appCtx,
                                notificationId = notificationId,
                                title = "Gagal Menerima Undangan",
                                body = result.exceptionOrNull()?.localizedMessage ?: "Buka aplikasi untuk memeriksa."
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Notification quick action failed ($action): ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun cancelNotification(context: Context, notificationId: Int) {
        if (notificationId == 0) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(notificationId)
    }

    private fun postStatusUpdate(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (notificationId == 0 || !ReminderNotificationHelper.hasNotificationPermission(context)) return
        ReminderNotificationHelper.ensureChannel(context)
        val channelId = context.getString(R.string.reminder_channel_id)
        val updated = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setTimeoutAfter(4_500L)
            .setAutoCancel(true)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notificationId, updated)
    }

    companion object {
        private const val TAG = "SuperUserNotifAction"
        const val KEY_TEXT_REPLY = "key_super_user_chat_quick_reply"

        const val ACTION_QUICK_REPLY_CHAT = "com.bukukredit.bukukredit.action.QUICK_REPLY_CHAT"
        const val ACTION_MARK_CHAT_READ = "com.bukukredit.bukukredit.action.MARK_CHAT_READ"
        const val ACTION_APPROVE_RENEWAL = "com.bukukredit.bukukredit.action.APPROVE_RENEWAL"
        const val ACTION_REJECT_RENEWAL = "com.bukukredit.bukukredit.action.REJECT_RENEWAL"
        const val ACTION_APPROVE_REQUEST = "com.bukukredit.bukukredit.action.APPROVE_REQUEST"
        const val ACTION_REJECT_REQUEST = "com.bukukredit.bukukredit.action.REJECT_REQUEST"
        const val ACTION_EXTEND_LICENSE_30 = "com.bukukredit.bukukredit.action.EXTEND_LICENSE_30"
        const val ACTION_ACCEPT_INVITE = "com.bukukredit.bukukredit.action.ACCEPT_INVITE"

        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_ENTITY_ID = "extra_entity_id"
        const val EXTRA_TARGET_EMAIL = "extra_target_email"
        const val EXTRA_TARGET_NAME = "extra_target_name"
        const val EXTRA_DAYS = "extra_days"
    }
}
