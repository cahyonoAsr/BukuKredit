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

        val rawTitle = data["title"]?.trim().takeUnless { it.isNullOrBlank() }
            ?: notif?.title?.trim().orEmpty()
        val rawBody = data["body"]?.trim().takeUnless { it.isNullOrBlank() }
            ?: data["message"]?.trim().takeUnless { it.isNullOrBlank() }
            ?: notif?.body?.trim().orEmpty()

        val safeTitle = rawTitle.replace(Regex("[\\r\\n]+"), " ").take(120)
        val safeBody = rawBody.replace(Regex("[\\r\\n]+"), " ").take(300)

        if (safeTitle.isNotBlank() || safeBody.isNotBlank()) {
            val destination = data["destination"]?.trim()?.take(60)
                .takeUnless { it.isNullOrBlank() }
                ?: ReminderNotificationHelper.DEST_SUPER_USER_RENEWALS
            ReminderNotificationHelper.showFcmPushNotification(
                context = appCtx,
                title = safeTitle.ifBlank { "BukuKredit" },
                body = safeBody.ifBlank { "Ada pembaruan penting pada akun Anda." },
                destination = destination,
                chatSenderEmail = null,
                messageId = remoteMessage.messageId ?: "fcm_${System.currentTimeMillis()}"
            )
        }

        // Jalankan penyegaran latar belakang hanya jika diminta eksplisit dan perangkat online
        if (data["sync"] == "true" && !OfflineAiConnectivity.isOfflineNow(appCtx)) {
            serviceScope.launch {
                runCatching {
                    kotlinx.coroutines.withTimeoutOrNull(12_000L) {
                        SuperUserBackgroundNotificationEngine.checkOnceInBackground(appCtx)
                    }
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
