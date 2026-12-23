package com.bukukredit.bukukredit.service

import android.app.job.JobParameters
import android.app.job.JobService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Persistent JobScheduler service that checks Firestore for incoming Super User notifications
 * (broadcasts, direct chats, registration requests, renewal proofs/approvals, workspace invites)
 * even when the app is completely closed, minimized, or after a device reboot.
 */
class SuperUserNotificationJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        activeJob = serviceScope.launch {
            var needsReschedule = false
            try {
                SuperUserBackgroundNotificationEngine.checkOnceInBackground(applicationContext)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                needsReschedule = true
            } finally {
                runCatching { jobFinished(params, needsReschedule) }
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        activeJob = null
        return true
    }

    override fun onDestroy() {
        activeJob?.cancel()
        activeJob = null
        serviceScope.cancel()
        super.onDestroy()
    }
}
