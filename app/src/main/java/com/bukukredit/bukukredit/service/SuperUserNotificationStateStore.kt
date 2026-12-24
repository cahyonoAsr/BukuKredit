package com.bukukredit.bukukredit.service

import android.content.Context
import android.content.SharedPreferences

/**
 * Persistent, thread-safe tracking of Super User notification state so foreground real-time
 * listeners and background JobScheduler checks share one deduplicated timeline across app restarts.
 */
object SuperUserNotificationStateStore {
    private const val PREFS_NAME = "super_user_bg_notif_store"
    private const val KEY_BG_ENABLED = "bg_alerts_enabled"
    private const val KEY_ACTIVE_ROLE_IS_SUPER = "active_role_is_super"
    private const val KEY_LAST_SYNC_MILLIS = "last_sync_millis"
    private const val KEY_PROMPTED_PERMISSION = "prompted_notif_permission"
    private const val MAX_STORED_IDS = 300

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun isBackgroundAlertsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BG_ENABLED, true)

    @Synchronized
    fun setBackgroundAlertsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BG_ENABLED, enabled).apply()
    }

    @Synchronized
    fun isActiveRoleSuperUser(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ACTIVE_ROLE_IS_SUPER, true)

    @Synchronized
    fun setActiveRoleSuperUser(context: Context, isSuperUser: Boolean) {
        prefs(context).edit().putBoolean(KEY_ACTIVE_ROLE_IS_SUPER, isSuperUser).apply()
    }

    @Synchronized
    fun hasPromptedNotificationPermission(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PROMPTED_PERMISSION, false)

    @Synchronized
    fun markPromptedNotificationPermission(context: Context) {
        prefs(context).edit().putBoolean(KEY_PROMPTED_PERMISSION, true).apply()
    }

    @Synchronized
    fun recordLastSyncMillis(context: Context, millis: Long = System.currentTimeMillis()) {
        prefs(context).edit().putLong(KEY_LAST_SYNC_MILLIS, millis).apply()
    }

    @Synchronized
    fun getLastSyncMillis(context: Context): Long =
        prefs(context).getLong(KEY_LAST_SYNC_MILLIS, 0L)

    @Synchronized
    fun isSeeded(context: Context, uid: String, bucket: String): Boolean {
        if (uid.isBlank()) return false
        return prefs(context).getBoolean("seeded_${uid}_$bucket", false)
    }

    @Synchronized
    fun getSeenEntries(context: Context, uid: String, bucket: String): Set<String> {
        if (uid.isBlank()) return emptySet()
        return prefs(context).getStringSet("seen_${uid}_$bucket", emptySet())?.toSet().orEmpty()
    }

    /**
     * Marks [newEntries] as seen and marks the bucket seeded.
     * Returns only the entries that were NOT previously seen (empty on the very first seed so
     * historical records are not re-alerted as spam).
     */
    @Synchronized
    fun consumeUnseenEntries(
        context: Context,
        uid: String,
        bucket: String,
        currentEntries: Collection<String>,
        alertOnFirstSeed: Boolean = false
    ): List<String> {
        if (uid.isBlank()) return emptyList()
        val p = prefs(context)
        val seededKey = "seeded_${uid}_$bucket"
        val seenKey = "seen_${uid}_$bucket"
        val wasSeeded = p.getBoolean(seededKey, false)
        val previous = p.getStringSet(seenKey, emptySet())?.toSet().orEmpty()
        val cleanCurrent = currentEntries.filter { it.isNotBlank() }

        val unseen = if (!wasSeeded && !alertOnFirstSeed) {
            emptyList()
        } else {
            cleanCurrent.filter { it !in previous }
        }

        val merged = LinkedHashSet<String>(previous.size + cleanCurrent.size)
        merged.addAll(cleanCurrent)
        merged.addAll(previous)
        val trimmed = if (merged.size > MAX_STORED_IDS) {
            merged.take(MAX_STORED_IDS).toSet()
        } else {
            merged
        }

        p.edit()
            .putBoolean(seededKey, true)
            .putStringSet(seenKey, trimmed)
            .apply()

        return unseen
    }

    private const val KEY_AUTO_REPLY_ENABLED = "master_auto_reply_enabled"
    private const val KEY_AUTO_REPLY_MESSAGE = "master_auto_reply_message"
    private const val DEFAULT_AUTO_REPLY_TEXT =
        "Halo, Admin Utama sedang tidak membuka aplikasi saat ini. Pesan Anda sudah kami terima dan akan segera dibalas. Terima kasih."

    @Synchronized
    fun isMasterAutoReplyEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_REPLY_ENABLED, false)

    @Synchronized
    fun getMasterAutoReplyMessage(context: Context): String =
        prefs(context).getString(KEY_AUTO_REPLY_MESSAGE, DEFAULT_AUTO_REPLY_TEXT)
            ?.trim()
            .orEmpty()
            .ifBlank { DEFAULT_AUTO_REPLY_TEXT }

    @Synchronized
    fun setMasterAutoReplyConfig(context: Context, enabled: Boolean, message: String) {
        val clean = message.trim().take(500).ifBlank { DEFAULT_AUTO_REPLY_TEXT }
        prefs(context).edit()
            .putBoolean(KEY_AUTO_REPLY_ENABLED, enabled)
            .putString(KEY_AUTO_REPLY_MESSAGE, clean)
            .apply()
    }

    /**
     * Prevents auto-reply loops or spam: allows at most 1 auto-reply per sender email within [cooldownMs].
     */
    @Synchronized
    fun canSendAutoReplyToSender(
        context: Context,
        senderEmail: String,
        cooldownMs: Long = 3L * 60L * 1000L
    ): Boolean {
        val clean = senderEmail.trim().lowercase()
        if (clean.isBlank()) return false
        val key = "auto_reply_last_$clean"
        val last = prefs(context).getLong(key, 0L)
        return System.currentTimeMillis() - last >= cooldownMs
    }

    @Synchronized
    fun recordAutoReplySentToSender(context: Context, senderEmail: String) {
        val clean = senderEmail.trim().lowercase()
        if (clean.isBlank()) return
        prefs(context).edit()
            .putLong("auto_reply_last_$clean", System.currentTimeMillis())
            .apply()
    }

    // --- Persistent Background Realtime Monitor Service Toggle ---
    private const val KEY_FG_MONITOR_ENABLED = "fg_realtime_monitor_enabled"

    @Synchronized
    fun isRealtimeForegroundMonitorEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FG_MONITOR_ENABLED, true)

    @Synchronized
    fun setRealtimeForegroundMonitorEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FG_MONITOR_ENABLED, enabled).apply()
    }

    // --- Exclusive Master Owner Email Forwarding (Google Apps Script -> saputragadel@gmail.com) ---
    private const val KEY_EMAIL_FORWARD_ENABLED = "master_email_forward_enabled"
    private const val KEY_EMAIL_WEBHOOK_URL = "master_email_webhook_url"
    private const val KEY_EMAIL_WEBHOOK_SECRET = "master_email_webhook_secret"
    private const val KEY_EMAIL_SENT_COUNT = "master_email_sent_count"
    private const val KEY_EMAIL_LAST_STATUS_OK = "master_email_last_status_ok"
    private const val KEY_EMAIL_LAST_STATUS_DETAIL = "master_email_last_status_detail"
    private const val KEY_EMAIL_LAST_STATUS_AT = "master_email_last_status_at"
    private const val KEY_EMAIL_DEDUPE_KEYS = "master_email_dedupe_keys_csv"
    private const val MAX_EMAIL_DEDUPE_KEYS = 400

    data class EmailForwardStats(
        val enabled: Boolean,
        val webhookUrl: String,
        val webhookSecret: String,
        val totalSentCount: Int,
        val lastStatusOk: Boolean?,
        val lastStatusDetail: String,
        val lastStatusAtMillis: Long
    )

    @Synchronized
    fun isEmailForwardingEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_EMAIL_FORWARD_ENABLED, true)

    @Synchronized
    fun setEmailForwardingEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_EMAIL_FORWARD_ENABLED, enabled).apply()
    }

    @Synchronized
    fun getEmailWebhookUrl(context: Context): String =
        prefs(context).getString(KEY_EMAIL_WEBHOOK_URL, "").orEmpty().trim()

    @Synchronized
    fun setEmailWebhookUrl(context: Context, url: String) {
        prefs(context).edit().putString(KEY_EMAIL_WEBHOOK_URL, url.trim()).apply()
    }

    @Synchronized
    fun getEmailWebhookSecret(context: Context): String =
        prefs(context).getString(KEY_EMAIL_WEBHOOK_SECRET, "").orEmpty().trim()

    @Synchronized
    fun setEmailWebhookSecret(context: Context, secret: String) {
        prefs(context).edit().putString(KEY_EMAIL_WEBHOOK_SECRET, secret.trim().take(128)).apply()
    }

    @Synchronized
    fun recordEmailForwardStatus(context: Context, success: Boolean, detail: String) {
        val p = prefs(context)
        val editor = p.edit()
            .putBoolean(KEY_EMAIL_LAST_STATUS_OK, success)
            .putString(KEY_EMAIL_LAST_STATUS_DETAIL, detail.trim().take(240))
            .putLong(KEY_EMAIL_LAST_STATUS_AT, System.currentTimeMillis())
        if (success) {
            editor.putInt(KEY_EMAIL_SENT_COUNT, p.getInt(KEY_EMAIL_SENT_COUNT, 0) + 1)
        }
        editor.apply()
    }

    @Synchronized
    fun getEmailForwardStats(context: Context): EmailForwardStats {
        val p = prefs(context)
        val hasStatus = p.contains(KEY_EMAIL_LAST_STATUS_OK)
        return EmailForwardStats(
            enabled = p.getBoolean(KEY_EMAIL_FORWARD_ENABLED, true),
            webhookUrl = p.getString(KEY_EMAIL_WEBHOOK_URL, "").orEmpty().trim(),
            webhookSecret = p.getString(KEY_EMAIL_WEBHOOK_SECRET, "").orEmpty().trim(),
            totalSentCount = p.getInt(KEY_EMAIL_SENT_COUNT, 0),
            lastStatusOk = if (hasStatus) p.getBoolean(KEY_EMAIL_LAST_STATUS_OK, false) else null,
            lastStatusDetail = p.getString(KEY_EMAIL_LAST_STATUS_DETAIL, "").orEmpty(),
            lastStatusAtMillis = p.getLong(KEY_EMAIL_LAST_STATUS_AT, 0L)
        )
    }

    /**
     * Thread-safe ordered deduplication ring buffer so the same notification event is never
     * forwarded by email twice across foreground, background service, JobScheduler, and FCM.
     */
    @Synchronized
    fun markEmailEventDispatchedIfNew(context: Context, eventKey: String): Boolean {
        val clean = eventKey.trim().replace("|", "_").take(140)
        if (clean.isEmpty()) return false
        val p = prefs(context)
        val raw = p.getString(KEY_EMAIL_DEDUPE_KEYS, "").orEmpty()
        val list = if (raw.isEmpty()) {
            ArrayList()
        } else {
            ArrayList(raw.split('|').filter { it.isNotBlank() })
        }
        if (list.contains(clean)) return false
        list.add(clean)
        val trimmed = if (list.size > MAX_EMAIL_DEDUPE_KEYS) {
            list.subList(list.size - MAX_EMAIL_DEDUPE_KEYS, list.size)
        } else {
            list
        }
        p.edit().putString(KEY_EMAIL_DEDUPE_KEYS, trimmed.joinToString("|")).apply()
        return true
    }

    @Synchronized
    fun unmarkEmailEvent(context: Context, eventKey: String) {
        val clean = eventKey.trim().replace("|", "_").take(140)
        if (clean.isEmpty()) return
        val p = prefs(context)
        val raw = p.getString(KEY_EMAIL_DEDUPE_KEYS, "").orEmpty()
        if (raw.isEmpty()) return
        val updated = raw.split('|').filter { it.isNotBlank() && it != clean }
        p.edit().putString(KEY_EMAIL_DEDUPE_KEYS, updated.joinToString("|")).apply()
    }
}
