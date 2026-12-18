package com.bukukredit.bukukredit.service

import android.app.job.JobParameters
import android.app.job.JobService
import android.content.Context
import android.os.PowerManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Battery-safe persistent JobScheduler service that checks Firestore for incoming Super User
 * notifications (registration requests, renewal proofs/approvals, workspace invites, APK updates)
 * with a strict 15-second timeout and Power Saver guard so background wakelocks never drain battery.
 */
class SuperUserNotificationJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerManager?.isPowerSaveMode == true) {
            return false
        }
        if (Firebase.auth.currentUser == null) {
            return false
        }
        if (OfflineAiConnectivity.isOfflineNow(applicationContext)) {
            return false
        }
        activeJob?.cancel()
        activeJob = serviceScope.launch {
            try {
                withTimeoutOrNull(15_000L) {
                    SuperUserBackgroundNotificationEngine.checkOnceInBackground(applicationContext)
                }
            } catch (_: Exception) {
            } finally {
                activeJob = null
                runCatching { jobFinished(params, false) }
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        activeJob = null
        // Let the periodic JobScheduler window retry naturally without waking CPU immediately
        return false
    }

    override fun onDestroy() {
        activeJob?.cancel()
        activeJob = null
        serviceScope.cancel()
        super.onDestroy()
    }
}
