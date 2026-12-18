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
            val cacheLimitBytes = if (com.bukukredit.bukukredit.service.AdaptivePerformanceAiEngine.isLowRamModeActive) {
                40L * 1024L * 1024L // 40 MB auto-GC cap on 2 GB RAM devices
            } else {
                100L * 1024L * 1024L // 100 MB auto-GC cap on standard devices
            }
            runCatching {
                db.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(
                        persistentCacheSettings {
                            setSizeBytes(cacheLimitBytes)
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
    val isSyncing: Boolean = false,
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

    private fun isCapabilitiesOnline(caps: NetworkCapabilities?): Boolean {
        if (caps == null) return false
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
        if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)) return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun checkCurrentlyOnline(): Boolean {
        val online = runCatching {
            val cm = connectivityManager ?: return@runCatching true
            val activeNetwork = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(activeNetwork)
            isCapabilitiesOnline(caps)
        }.getOrDefault(true)
        com.bukukredit.bukukredit.service.OfflineAiConnectivity.updateNetworkAvailability(online)
        return online
    }

    fun observeOnlineState(): Flow<Boolean> = callbackFlow {
        val cm = connectivityManager
        if (cm == null) {
            _isOnline.value = true
            com.bukukredit.bukukredit.service.OfflineAiConnectivity.updateNetworkAvailability(true)
            trySend(true)
            close()
            return@callbackFlow
        }

        fun publish(online: Boolean) {
            _isOnline.value = online
            com.bukukredit.bukukredit.service.OfflineAiConnectivity.updateNetworkAvailability(online)
            trySend(online)
        }

        publish(checkCurrentlyOnline())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val caps = runCatching { cm.getNetworkCapabilities(network) }.getOrNull()
                val online = if (caps != null) isCapabilitiesOnline(caps) else checkCurrentlyOnline()
                publish(online)
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val active = runCatching { cm.activeNetwork }.getOrNull()
                if (active == null || active == network) {
                    publish(isCapabilitiesOnline(networkCapabilities))
                } else {
                    publish(checkCurrentlyOnline())
                }
            }

            override fun onLost(network: Network) {
                // On Android 10+, cm.activeNetwork can still briefly point to the dying network
                // during onLost(); treat it as offline unless a DIFFERENT active network is online.
                val active = runCatching { cm.activeNetwork }.getOrNull()
                val online = if (active == null || active == network) {
                    false
                } else {
                    val caps = runCatching { cm.getNetworkCapabilities(active) }.getOrNull()
                    isCapabilitiesOnline(caps)
                }
                publish(online)
            }

            override fun onUnavailable() {
                publish(false)
            }
        }

        val registered = runCatching {
            cm.registerDefaultNetworkCallback(callback)
            true
        }.recoverCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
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
