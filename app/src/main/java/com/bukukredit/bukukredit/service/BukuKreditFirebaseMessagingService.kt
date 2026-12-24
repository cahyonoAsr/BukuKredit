package com.bukukredit.bukukredit.service

import android.util.Log
import com.bukukredit.bukukredit.data.model.SuperUserChatMessage
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Layanan latar belakang Firebase Cloud Messaging (padanan native Android dari Service Worker PWA).
 * Memastikan push notification pesan masuk tetap tampil di bilah status perangkat secara real-time
 * meskipun aplikasi sedang ditutup, layar terkunci, atau berjalan di latar belakang.
 */
class BukuKreditFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i(TAG, "Token FCM perangkat diperbarui.")
        val appCtx = applicationContext
        FcmTokenSyncManager.cacheToken(appCtx, token)
        serviceScope.launch {
            FcmTokenSyncManager.uploadTokenToFirestore(appCtx, token)
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val appCtx = applicationContext
        ReminderNotificationHelper.ensureChannel(appCtx)

        val data = remoteMessage.data
        val notif = remoteMessage.notification
        val payloadType = data["type"]?.trim()?.lowercase().orEmpty()

        val title = data["title"]?.trim().takeUnless { it.isNullOrBlank() }
            ?: notif?.title?.trim().orEmpty()
        val body = data["body"]?.trim().takeUnless { it.isNullOrBlank() }
            ?: data["message"]?.trim().takeUnless { it.isNullOrBlank() }
            ?: notif?.body?.trim().orEmpty()

        val isChatPush = payloadType == "chat" ||
            payloadType == "super_user_chat" ||
            data.containsKey("senderEmail") ||
            data.containsKey("chatMessageId")

        if (isChatPush) {
            val messageId = data["chatMessageId"]?.trim().takeUnless { it.isNullOrBlank() }
                ?: data["messageId"]?.trim().takeUnless { it.isNullOrBlank() }
                ?: remoteMessage.messageId?.trim().takeUnless { it.isNullOrBlank() }
                ?: "fcm_${System.currentTimeMillis()}"
            val senderEmail = data["senderEmail"]?.trim()?.lowercase().orEmpty()
            val senderName = data["senderName"]?.trim().orEmpty()
                .ifBlank { title.ifBlank { "Pesan Baru" } }
            val targetEmail = data["targetEmail"]?.trim()?.lowercase()
                .takeUnless { it.isNullOrBlank() }
                ?: data["recipientEmail"]?.trim()?.lowercase().orEmpty()
            val messageText = body.ifBlank { "Anda menerima pesan baru." }

            val chatMsg = SuperUserChatMessage(
                id = messageId,
                senderEmail = senderEmail,
                senderName = senderName,
                targetEmail = targetEmail,
                messageText = messageText,
                sentAtMillis = remoteMessage.sentTime.takeIf { it > 0L } ?: System.currentTimeMillis()
            )
            MasterEmailAlertForwarder.enqueueAndSend(
                context = appCtx,
                eventKey = "chat_$messageId",
                category = "Chat Super User (FCM)",
                title = title.ifBlank { "Chat • $senderName" },
                body = messageText,
                senderName = senderName,
                senderEmail = senderEmail,
                entityId = messageId,
                timestampMillis = chatMsg.sentAtMillis
            )
            val posted = ReminderNotificationHelper.showSuperUserChatNotification(appCtx, chatMsg)
            if (posted) {
                val signedInUid = com.google.firebase.Firebase.auth.currentUser?.uid.orEmpty()
                if (signedInUid.isNotBlank()) {
                    SuperUserNotificationStateStore.consumeUnseenEntries(
                        context = appCtx,
                        uid = signedInUid,
                        bucket = "chats",
                        currentEntries = listOf(messageId),
                        alertOnFirstSeed = false
                    )
                }
                val channelId = appCtx.getString(com.bukukredit.bukukredit.R.string.super_user_alert_channel_id)
                if (!ReminderNotificationHelper.willSystemChannelPlaySound(appCtx, channelId)) {
                    ReminderNotificationHelper.playSystemNotificationSound(appCtx)
                }
            }
        } else if (title.isNotBlank() || body.isNotBlank()) {
            val destination = data["destination"]?.trim().takeUnless { it.isNullOrBlank() }
                ?: ReminderNotificationHelper.DEST_SUPER_USER_CHAT
            val senderEmail = data["senderEmail"]?.trim()?.lowercase()
            ReminderNotificationHelper.showFcmPushNotification(
                context = appCtx,
                title = title.ifBlank { "BukuKredit" },
                body = body.ifBlank { "Ada pembaruan pesan baru." },
                destination = destination,
                chatSenderEmail = senderEmail,
                messageId = remoteMessage.messageId ?: "fcm_${System.currentTimeMillis()}"
            )
        }

        // Jika server mengirim sinyal sync latar belakang, segera segarkan snapshot Firestore
        if (data["sync"] == "true" || isChatPush) {
            serviceScope.launch {
                runCatching {
                    SuperUserBackgroundNotificationEngine.checkOnceInBackground(appCtx)
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "BukuKreditFcmService"
    }
}
