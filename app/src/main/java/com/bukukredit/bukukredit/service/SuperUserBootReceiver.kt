package com.bukukredit.bukukredit.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.UserManager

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
            // During Direct Boot (LOCKED_BOOT_COMPLETED), credential-encrypted SharedPreferences
            // are unavailable until the user unlocks the device; wait for BOOT_COMPLETED cleanly.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
                if (userManager != null && !userManager.isUserUnlocked) {
                    return
                }
            }
            // Do NOT touch Firebase/Firestore directly in BroadcastReceiver on MY_PACKAGE_REPLACED,
            // because MainActivity.onCreate() must run configureAppCheck(this, intent) first
            // before any Firebase SDK component initializes in this process.
            runCatching {
                ReminderNotificationHelper.ensureChannel(context)
                val enabled = SuperUserNotificationStateStore.isBackgroundAlertsEnabled(context)
                ReminderNotificationHelper.scheduleSuperUserBackgroundSync(context, enabled)
                if (enabled) {
                    ReminderNotificationHelper.scheduleImmediateSuperUserSync(context, delayMs = 45_000L)
                }
            }
        }
    }
}
