package com.bukukredit.bukukredit.service

import android.content.Context
import android.util.Log
import com.bukukredit.bukukredit.BuildConfig
import com.bukukredit.bukukredit.R
import com.bukukredit.bukukredit.data.firebase.FirebaseConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.FirebaseMessaging
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

/**
 * Mengelola pendaftaran token Firebase Cloud Messaging (FCM) per perangkat dan menyinkronkannya
 * ke Firestore (`users/{uid}/fcmTokens/{deviceId}`) menggunakan named database aplikasi.
 *
 * Seluruh pemanggilan IPC Google Play Services (`FirebaseMessaging.getInstance().token`)
 * diserialisasi melalui [tokenFetchMutex] pada [appScope] tingkat proses agar tidak pernah
 * dibatalkan di tengah transaksi Binder oleh recomposition atau perpindahan layar.
 */
object FcmTokenSyncManager {
    private const val TAG = "FcmTokenSyncManager"
    private const val PREFS_NAME = "bukukredit_fcm_token_prefs"
    private const val KEY_DEVICE_ID = "fcm_device_id"
    private const val KEY_LAST_TOKEN = "fcm_last_token"
    private const val KEY_LAST_SYNCED_UID = "fcm_last_synced_uid"
    private const val MIN_AUTO_SYNC_INTERVAL_MS = 60_000L

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val tokenFetchMutex = Mutex()
    private val _tokenFlow = MutableStateFlow("")
    val tokenFlow: StateFlow<String> = _tokenFlow.asStateFlow()

    @Volatile
    private var lastAutoSyncAtMillis: Long = 0L

    @Volatile
    private var lastAutoSyncUid: String = ""

    @Volatile
    private var hasSubscribedBroadcastTopic: Boolean = false

    fun getOrCreateDeviceId(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_DEVICE_ID, null)?.trim().orEmpty()
        if (existing.isNotBlank()) return existing
        val created = "android_${UUID.randomUUID().toString().replace("-", "").take(24)}"
        prefs.edit().putString(KEY_DEVICE_ID, created).apply()
        return created
    }

    fun getCachedToken(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cached = prefs.getString(KEY_LAST_TOKEN, "").orEmpty().trim()
        if (cached.isNotBlank() && _tokenFlow.value.isBlank()) {
            _tokenFlow.value = cached
        }
        return cached
    }

    fun cacheToken(context: Context, token: String) {
        val clean = token.trim().take(512)
        if (clean.isEmpty()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LAST_TOKEN, clean).apply()
        _tokenFlow.value = clean
    }

    /**
     * Mengambil token FCM aktif dari perangkat lalu menyimpannya ke Firestore
     * apabila pengguna sudah masuk dengan Google Sign-In. Pemanggilan otomatis yang
     * berdekatan akan dideduplikasi untuk menghindari penumpukan IPC Binder GMS.
     */
    suspend fun syncCurrentToken(context: Context) {
        val appCtx = context.applicationContext
        if (!FirebaseConfig.isMessagingReady(appCtx)) return
        val currentUid = Firebase.auth.currentUser?.uid?.trim().orEmpty()
        val now = System.currentTimeMillis()
        val cached = getCachedToken(appCtx)
        if (cached.isNotBlank() &&
            currentUid == lastAutoSyncUid &&
            (now - lastAutoSyncAtMillis) < MIN_AUTO_SYNC_INTERVAL_MS
        ) {
            return
        }
        // Jalankan di appScope agar tidak memutus IPC Binder Play Services bila lifecycle caller berakhir
        appScope.async {
            tokenFetchMutex.withLock {
                val refreshedNow = System.currentTimeMillis()
                val existing = getCachedToken(appCtx)
                if (existing.isNotBlank() &&
                    currentUid == lastAutoSyncUid &&
                    (refreshedNow - lastAutoSyncAtMillis) < MIN_AUTO_SYNC_INTERVAL_MS
                ) {
                    return@withLock
                }
                try {
                    @Suppress("DEPRECATION")
                    val token = FirebaseMessaging.getInstance().token.await().trim()
                    if (token.isNotBlank()) {
                        cacheToken(appCtx, token)
                        uploadTokenToFirestore(appCtx, token)
                        lastAutoSyncAtMillis = System.currentTimeMillis()
                        lastAutoSyncUid = currentUid
                    }
                    if (!hasSubscribedBroadcastTopic && SuperUserNotificationStateStore.isBackgroundAlertsEnabled(appCtx)) {
                        runCatching {
                            FirebaseMessaging.getInstance()
                                .subscribeToTopic(FirebaseConfig.SUPER_USER_BROADCAST_TOPIC)
                                .await()
                            hasSubscribedBroadcastTopic = true
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Gagal menyinkronkan token FCM: ${e.message}")
                }
            }
        }.await()
    }

    /**
     * Mengambil token FCM aktif dari perangkat secara langsung untuk ditampilkan atau disalin,
     * sekaligus menyimpannya di cache lokal dan menyinkronkannya ke Firestore.
     */
    suspend fun fetchCurrentToken(
        context: Context,
        forceSyncToFirestore: Boolean = true
    ): Result<String> {
        val appCtx = context.applicationContext
        if (!FirebaseConfig.isMessagingReady(appCtx)) {
            return Result.failure(IllegalStateException("Konfigurasi Firebase Cloud Messaging belum siap."))
        }
        return appScope.async {
            tokenFetchMutex.withLock {
                try {
                    @Suppress("DEPRECATION")
                    val token = FirebaseMessaging.getInstance().token.await().trim()
                    if (token.isBlank()) {
                        Result.failure(IllegalStateException("Token Firebase (FCM) belum tersedia dari perangkat."))
                    } else {
                        cacheToken(appCtx, token)
                        if (forceSyncToFirestore) {
                            uploadTokenToFirestore(appCtx, token)
                            lastAutoSyncAtMillis = System.currentTimeMillis()
                            lastAutoSyncUid = Firebase.auth.currentUser?.uid?.trim().orEmpty()
                        }
                        Result.success(token)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Gagal mengambil token FCM: ${e.message}")
                    Result.failure(e)
                }
            }
        }.await()
    }

    suspend fun uploadTokenToFirestore(context: Context, token: String) {
        val appCtx = context.applicationContext
        val cleanToken = token.trim().take(512)
        if (cleanToken.isEmpty()) return

        val user = Firebase.auth.currentUser ?: return
        val uid = user.uid.trim()
        if (uid.isEmpty()) return

        val deviceId = getOrCreateDeviceId(appCtx).take(128)
        val email = user.email?.trim()?.lowercase().orEmpty().take(120)
        val notificationsEnabled = ReminderNotificationHelper.hasNotificationPermission(appCtx) &&
            SuperUserNotificationStateStore.isBackgroundAlertsEnabled(appCtx)
        val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
        val docRef = db.collection("users")
            .document(uid)
            .collection(FirebaseConfig.FCM_TOKENS_SUBCOLLECTION)
            .document(deviceId)

        try {
            // Update terlebih dahulu agar `createdAt` tetap immutable sesuai Firestore Security Rules
            docRef.update(
                mapOf(
                    "email" to email,
                    "token" to cleanToken,
                    "appVersion" to BuildConfig.VERSION_NAME.take(32),
                    "notificationsEnabled" to notificationsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            markSyncedUid(appCtx, uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                try {
                    docRef.set(
                        mapOf(
                            "userId" to uid,
                            "deviceId" to deviceId,
                            "email" to email,
                            "token" to cleanToken,
                            "platform" to "ANDROID",
                            "appVersion" to BuildConfig.VERSION_NAME.take(32),
                            "notificationsEnabled" to notificationsEnabled,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    markSyncedUid(appCtx, uid)
                } catch (createErr: CancellationException) {
                    throw createErr
                } catch (createErr: Exception) {
                    Log.w(TAG, "Gagal membuat dokumen token FCM: ${createErr.message}")
                }
            } else {
                Log.w(TAG, "Gagal memperbarui token FCM (${e.code}): ${e.message}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gagal menyimpan token FCM: ${e.message}")
        }
    }

    private fun markSyncedUid(context: Context, uid: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LAST_SYNCED_UID, uid).apply()
    }
}
