package com.bukukredit.bukukredit.data.firebase

import android.content.Context
import com.bukukredit.bukukredit.BuildConfig
import com.bukukredit.bukukredit.R
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

/**
 * Konfigurasi terpusat Firebase & Firebase Cloud Messaging (FCM) untuk fitur Pesan real-time
 * dan push notification latar belakang.
 *
 * Cara menghubungkan proyek Firebase Anda sendiri (Tahap 2):
 * 1. Buka Firebase Console -> Project Settings -> General (salin firebaseConfig) dan
 *    Cloud Messaging -> Web Push certificates (salin VAPID Key).
 * 2. Masukkan kredensial tersebut melalui panel **Secrets** di AI Studio dengan nama variabel:
 *    - FIREBASE_API_KEY
 *    - FIREBASE_AUTH_DOMAIN
 *    - FIREBASE_PROJECT_ID
 *    - FIREBASE_STORAGE_BUCKET
 *    - FIREBASE_MESSAGING_SENDER_ID
 *    - FIREBASE_APP_ID
 *    - FIREBASE_VAPID_KEY
 * 3. Jangan pernah menuliskan kunci API asli langsung di dalam kode sumber.
 *
 * Selama nilai di panel Secrets masih berupa placeholder default, aplikasi otomatis
 * menggunakan konfigurasi proyek Firebase aktif dari google-services.json agar
 * Firestore & FCM tetap langsung berjalan tanpa error.
 */
data class FirebaseProjectConfig(
    val apiKey: String,
    val authDomain: String,
    val projectId: String,
    val storageBucket: String,
    val messagingSenderId: String,
    val appId: String,
    val vapidKey: String,
    val firestoreDatabaseId: String,
    val usesCustomCredentials: Boolean
)

object FirebaseConfig {

    private val PLACEHOLDER_PREFIXES = listOf("YOUR_", "REPLACE_", "PLACEHOLDER")

    const val CHAT_COLLECTION_PATH = "superUserChats"
    const val FCM_TOKENS_SUBCOLLECTION = "fcmTokens"
    const val SUPER_USER_BROADCAST_TOPIC = "bukukredit_super_user_broadcast"

    /**
     * Objek konfigurasi kunci Firebase yang dibaca aman dari BuildConfig (diisi melalui Secrets/.env).
     */
    val firebaseConfig: FirebaseProjectConfig
        get() = resolve(context = null)

    fun resolve(context: Context?): FirebaseProjectConfig {
        val activeOptions: FirebaseOptions? = runCatching {
            FirebaseApp.getInstance().options
        }.getOrNull()

        val customApiKey = sanitizedSecret(BuildConfig.FIREBASE_API_KEY)
        val customAuthDomain = sanitizedSecret(BuildConfig.FIREBASE_AUTH_DOMAIN)
        val customProjectId = sanitizedSecret(BuildConfig.FIREBASE_PROJECT_ID)
        val customStorageBucket = sanitizedSecret(BuildConfig.FIREBASE_STORAGE_BUCKET)
        val customSenderId = sanitizedSecret(BuildConfig.FIREBASE_MESSAGING_SENDER_ID)
        val customAppId = sanitizedSecret(BuildConfig.FIREBASE_APP_ID)
        val customVapidKey = sanitizedSecret(BuildConfig.FIREBASE_VAPID_KEY)

        val resolvedProjectId = customProjectId.ifBlank { activeOptions?.projectId.orEmpty() }
        val resolvedAuthDomain = customAuthDomain.ifBlank {
            if (resolvedProjectId.isNotBlank()) "$resolvedProjectId.firebaseapp.com" else ""
        }
        val resolvedDbId = context?.let { ctx ->
            runCatching { ctx.getString(R.string.firestore_database_id) }.getOrNull()
        }.orEmpty().ifBlank { "(default)" }

        val usesCustom = customApiKey.isNotBlank() &&
            customProjectId.isNotBlank() &&
            customAppId.isNotBlank()

        return FirebaseProjectConfig(
            apiKey = customApiKey.ifBlank { activeOptions?.apiKey.orEmpty() },
            authDomain = resolvedAuthDomain,
            projectId = resolvedProjectId,
            storageBucket = customStorageBucket.ifBlank { activeOptions?.storageBucket.orEmpty() },
            messagingSenderId = customSenderId.ifBlank { activeOptions?.gcmSenderId.orEmpty() },
            appId = customAppId.ifBlank { activeOptions?.applicationId.orEmpty() },
            vapidKey = customVapidKey,
            firestoreDatabaseId = resolvedDbId,
            usesCustomCredentials = usesCustom
        )
    }

    fun hasCustomVapidKey(): Boolean = sanitizedSecret(BuildConfig.FIREBASE_VAPID_KEY).isNotBlank()

    fun isMessagingReady(context: Context? = null): Boolean {
        val cfg = resolve(context)
        return cfg.projectId.isNotBlank() && cfg.messagingSenderId.isNotBlank() && cfg.appId.isNotBlank()
    }

    private fun sanitizedSecret(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val upper = trimmed.uppercase()
        if (PLACEHOLDER_PREFIXES.any { upper.startsWith(it) }) return ""
        return trimmed
    }
}
