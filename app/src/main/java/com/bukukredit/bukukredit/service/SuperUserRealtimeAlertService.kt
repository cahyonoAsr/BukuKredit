package com.bukukredit.bukukredit.service

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.bukukredit.bukukredit.MainActivity
import com.bukukredit.bukukredit.R
import com.bukukredit.bukukredit.data.model.StaffAuthConstants
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Lightweight, silent foreground service (`dataSync`) that keeps real-time Firestore notification
 * listeners attached while the app is closed or minimized so floating interactive alerts and
 * automatic email forwards keep arriving without delay.
 *
 * Gracefully falls back to JobScheduler if Android 12+ blocks background foreground-service start.
 */
class SuperUserRealtimeAlertService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ReminderNotificationHelper.ensureChannel(applicationContext)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        val notification = buildSilentMonitorNotification(applicationContext)
        val startedForeground = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    MONITOR_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(MONITOR_NOTIFICATION_ID, notification)
            }
            true
        }.getOrElse { err ->
            Log.w(TAG, "Gagal masuk mode foreground service: ${err.message}")
            false
        }

        if (!startedForeground) {
            stopSelfCleanly()
            ReminderNotificationHelper.scheduleImmediateSuperUserSync(applicationContext, delayMs = 15_000L)
            return START_NOT_STICKY
        }

        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        val email = user?.email?.trim()?.lowercase().orEmpty()
        val isMaster = StaffAuthConstants.isMasterGoogleAccount(email)
        val eligible = user != null &&
            SuperUserNotificationStateStore.isBackgroundAlertsEnabled(applicationContext) &&
            SuperUserNotificationStateStore.isRealtimeForegroundMonitorEnabled(applicationContext) &&
            (isMaster || SuperUserNotificationStateStore.isActiveRoleSuperUser(applicationContext))

        if (!eligible) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        SuperUserBackgroundNotificationEngine.isForegroundServiceActive = true
        serviceScope.launch {
            runCatching {
                SuperUserBackgroundNotificationEngine.startRealtimeMonitor(applicationContext)
                MasterEmailAlertForwarder.flushQueue(applicationContext)
            }
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Schedule fast fallback check even if the user swipes the app from Recents
        if (SuperUserNotificationStateStore.isBackgroundAlertsEnabled(applicationContext)) {
            ReminderNotificationHelper.scheduleSuperUserBackgroundSync(applicationContext, true)
            ReminderNotificationHelper.scheduleImmediateSuperUserSync(applicationContext, delayMs = 15_000L)
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        SuperUserBackgroundNotificationEngine.isForegroundServiceActive = false
        if (!SuperUserBackgroundNotificationEngine.isAppInForeground) {
            SuperUserBackgroundNotificationEngine.refreshRealtimeListeners(applicationContext)
            if (SuperUserNotificationStateStore.isBackgroundAlertsEnabled(applicationContext)) {
                ReminderNotificationHelper.scheduleImmediateSuperUserSync(applicationContext, delayMs = 15_000L)
            }
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopSelfCleanly() {
        SuperUserBackgroundNotificationEngine.isForegroundServiceActive = false
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun buildSilentMonitorNotification(context: Context): Notification {
        val channelId = context.getString(R.string.super_admin_monitor_channel_id)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            MONITOR_NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(context, SuperUserRealtimeAlertService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            context,
            MONITOR_NOTIFICATION_ID + 1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val isMaster = StaffAuthConstants.isMasterGoogleAccount(
            runCatching { Firebase.auth.currentUser?.email }.getOrNull()
        )
        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(if (isMaster) "Pemantau Notifikasi Utama Aktif" else "Pemantau Chat & Notifikasi Aktif")
            .setContentText("Pesan & notifikasi akan tetap muncul walau aplikasi ditutup")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setContentIntent(pi)
            .addAction(0, "Hentikan", stopPi)
            .build()
    }

    companion object {
        private const val TAG = "SuperUserRealtimeSvc"
        private const val MONITOR_NOTIFICATION_ID = 2095
        private const val ACTION_STOP = "com.bukukredit.bukukredit.action.STOP_REALTIME_MONITOR"

        fun startIfEligible(context: Context) {
            val appCtx = context.applicationContext
            val user = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return
            val email = user.email?.trim()?.lowercase().orEmpty()
            val isMaster = StaffAuthConstants.isMasterGoogleAccount(email)
            val alertsOn = SuperUserNotificationStateStore.isBackgroundAlertsEnabled(appCtx)
            val monitorOn = SuperUserNotificationStateStore.isRealtimeForegroundMonitorEnabled(appCtx)
            val roleOk = isMaster || SuperUserNotificationStateStore.isActiveRoleSuperUser(appCtx)
            val offlineOrQuota = OfflineAiConnectivity.isManualOffline() || OfflineAiConnectivity.isQuotaExhausted()
            if (!alertsOn || !monitorOn || !roleOk || offlineOrQuota) return
            if (SuperUserBackgroundNotificationEngine.isForegroundServiceActive) return

            val intent = Intent(appCtx, SuperUserRealtimeAlertService::class.java)
            try {
                ContextCompat.startForegroundService(appCtx, intent)
            } catch (e: Exception) {
                val blocked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    e is ForegroundServiceStartNotAllowedException
                Log.w(TAG, "Tidak dapat memulai monitor latar belakang (blocked=$blocked): ${e.message}")
                ReminderNotificationHelper.scheduleImmediateSuperUserSync(appCtx, delayMs = 15_000L)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            SuperUserBackgroundNotificationEngine.isForegroundServiceActive = false
            runCatching {
                appCtx.stopService(Intent(appCtx, SuperUserRealtimeAlertService::class.java))
            }
        }
    }
}
