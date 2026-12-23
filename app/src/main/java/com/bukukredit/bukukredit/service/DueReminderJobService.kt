package com.bukukredit.bukukredit.service

import android.app.job.JobParameters
import android.app.job.JobService
import com.bukukredit.bukukredit.data.firebase.BukuKreditRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class DueReminderJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank()) {
            return false
        }
        activeJob?.cancel()
        activeJob = serviceScope.launch {
            try {
                val repo = BukuKreditRepository(applicationContext)
                val credits = withTimeoutOrNull(12_000L) {
                    repo.observeCredits(uid).first()
                }
                if (!credits.isNullOrEmpty()) {
                    ReminderNotificationHelper.showDueRemindersNotification(applicationContext, credits)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
            } finally {
                runCatching { jobFinished(params, false) }
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        activeJob = null
        return false
    }

    override fun onDestroy() {
        activeJob?.cancel()
        activeJob = null
        serviceScope.cancel()
        super.onDestroy()
    }
}
