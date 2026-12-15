package com.bukukredit.bukukredit.data.firebase

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.bukukredit.bukukredit.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Provides the named FirebaseFirestore instance with persistent offline disk cache enabled
 * so all records work seamlessly offline and automatically synchronize when back online.
 */
object FirestoreProvider {
    private val configured = AtomicBoolean(false)

    fun getDatabase(context: Context): FirebaseFirestore {
        val appContext = context.applicationContext
        com.bukukredit.bukukredit.service.OfflineAiConnectivity.init(appContext)
        val databaseId = appContext.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        if (configured.compareAndSet(false, true)) {
            runCatching {
                db.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(
                        persistentCacheSettings {
                            setSizeBytes(com.google.firebase.firestore.FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                        }
                    )
                }
            }
            if (com.bukukredit.bukukredit.service.OfflineAiConnectivity.isManualOffline() ||
                com.bukukredit.bukukredit.service.OfflineAiConnectivity.isQuotaExhausted()
            ) {
                runCatching { db.disableNetwork() }
            }
        }
        return db
    }
}

enum class SyncConnectionState(val labelId: String) {
    ONLINE_SYNCED("Online • Tersinkron"),
    SYNCING("Menyinkronkan data..."),
    OFFLINE_LOCAL("Mode Offline • Otomatis sinkron saat online")
}

data class SyncStatusInfo(
    val connectionState: SyncConnectionState = SyncConnectionState.ONLINE_SYNCED,
    val isNetworkOnline: Boolean = true,
    val isManualOfflineMode: Boolean = false,
    val pendingWritesCount: Int = 0,
    val pendingSummary: String = "",
    val lastSyncedAtMillis: Long = 0L
)

class NetworkSyncMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isOnline = MutableStateFlow(checkCurrentlyOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    fun checkCurrentlyOnline(): Boolean {
        val cm = connectivityManager ?: return true
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
    }

    fun observeOnlineState(): Flow<Boolean> = callbackFlow {
        val cm = connectivityManager
        if (cm == null) {
            trySend(true)
            close()
            return@callbackFlow
        }

        val initial = checkCurrentlyOnline()
        _isOnline.value = initial
        trySend(initial)

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val online = checkCurrentlyOnline()
                _isOnline.value = online
                trySend(online)
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    (networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                        networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
                _isOnline.value = online
                trySend(online)
            }

            override fun onLost(network: Network) {
                val online = checkCurrentlyOnline()
                _isOnline.value = online
                trySend(online)
            }

            override fun onUnavailable() {
                _isOnline.value = false
                trySend(false)
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        val registered = runCatching {
            cm.registerNetworkCallback(request, callback)
            true
        }.getOrDefault(false)

        awaitClose {
            if (registered) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }.distinctUntilChanged()
}
