package com.bukukredit.bukukredit.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Re-schedules Super User background notification monitoring automatically after device reboot
 * or app update so Super Users keep receiving notifications even before reopening the app.
 */
class SuperUserBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            // Do NOT touch Firebase/Firestore directly in BroadcastReceiver on MY_PACKAGE_REPLACED,
            // because MainActivity.onCreate() must run configureAppCheck(this, intent) first
            // before any Firebase SDK component initializes in this process.
            ReminderNotificationHelper.ensureChannel(context)
            val enabled = SuperUserNotificationStateStore.isBackgroundAlertsEnabled(context)
            ReminderNotificationHelper.scheduleSuperUserBackgroundSync(context, enabled)
            if (enabled && !OfflineAiConnectivity.isManualOffline()) {
                ReminderNotificationHelper.scheduleImmediateSuperUserSync(context, delayMs = 45_000L)
            }
        }
    }
}
