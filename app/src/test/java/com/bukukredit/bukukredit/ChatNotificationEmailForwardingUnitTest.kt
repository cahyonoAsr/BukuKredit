package com.bukukredit.bukukredit

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.bukukredit.bukukredit.service.MasterEmailAlertForwarder
import com.bukukredit.bukukredit.service.ReminderNotificationHelper
import com.bukukredit.bukukredit.service.SuperUserNotificationStateStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChatNotificationEmailForwardingUnitTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("super_user_bg_notif_store", Context.MODE_PRIVATE)
            .edit().clear().commit()
        ReminderNotificationHelper.clearChatThreadHistory(2201)
    }

    @Test
    fun isValidAppsScriptUrl_acceptsOnlyHttpsGoogleAppsScriptEndpoints() {
        assertTrue(
            MasterEmailAlertForwarder.isValidAppsScriptUrl(
                "https://script.google.com/macros/s/AKfycbx1234567890abcdef/exec"
            )
        )
        assertTrue(
            MasterEmailAlertForwarder.isValidAppsScriptUrl(
                "https://script.googleusercontent.com/macros/echo?user_content_key=abc"
            )
        )

        // Reject cleartext HTTP
        assertFalse(
            MasterEmailAlertForwarder.isValidAppsScriptUrl(
                "http://script.google.com/macros/s/AKfycbx123/exec"
            )
        )
        // Reject SSRF / localhost / arbitrary domains
        assertFalse(MasterEmailAlertForwarder.isValidAppsScriptUrl("https://localhost/macros/s/abc/exec"))
        assertFalse(MasterEmailAlertForwarder.isValidAppsScriptUrl("https://127.0.0.1/macros/s/abc/exec"))
        assertFalse(MasterEmailAlertForwarder.isValidAppsScriptUrl("https://evil.example.com/macros/s/abc/exec"))
        assertFalse(MasterEmailAlertForwarder.isValidAppsScriptUrl("https://script.google.com/home"))
        assertFalse(MasterEmailAlertForwarder.isValidAppsScriptUrl("https://user:pass@script.google.com/macros/s/abc/exec"))
        assertFalse(MasterEmailAlertForwarder.isValidAppsScriptUrl(""))
    }

    @Test
    fun emailForwardingConfigAndStats_persistCleanly() {
        assertEquals("saputragadel@gmail.com", MasterEmailAlertForwarder.MASTER_ALERT_EMAIL)
        SuperUserNotificationStateStore.setEmailForwardingEnabled(context, true)
        SuperUserNotificationStateStore.setEmailWebhookUrl(
            context,
            "https://script.google.com/macros/s/AKfycbtest/exec"
        )
        SuperUserNotificationStateStore.setEmailWebhookSecret(context, "rahasia123")
        SuperUserNotificationStateStore.recordEmailForwardStatus(context, true, "OK")
        SuperUserNotificationStateStore.recordEmailForwardStatus(context, false, "Timeout")
        SuperUserNotificationStateStore.recordEmailForwardStatus(context, true, "OK2")

        val stats = SuperUserNotificationStateStore.getEmailForwardStats(context)
        assertTrue(stats.enabled)
        assertEquals("https://script.google.com/macros/s/AKfycbtest/exec", stats.webhookUrl)
        assertEquals("rahasia123", stats.webhookSecret)
        assertEquals(2, stats.totalSentCount)
        assertEquals(true, stats.lastStatusOk)
        assertEquals("OK2", stats.lastStatusDetail)
    }

    @Test
    fun emailDeduplicationAndQueue_avoidDuplicatesAndRespectBounds() {
        assertTrue(SuperUserNotificationStateStore.markEmailEventDispatchedIfNew(context, "chat_abc"))
        assertFalse(SuperUserNotificationStateStore.markEmailEventDispatchedIfNew(context, "chat_abc"))
        SuperUserNotificationStateStore.unmarkEmailEvent(context, "chat_abc")
        assertTrue(SuperUserNotificationStateStore.markEmailEventDispatchedIfNew(context, "chat_abc"))

        val payload = MasterEmailAlertForwarder.EmailAlertPayload(
            eventKey = "evt_1",
            category = "Chat Super User",
            title = "Pesan Baru",
            body = "Halo Admin",
            senderName = "Cabang A",
            senderEmail = "cabang.a@gmail.com",
            entityId = "msg_1"
        )
        MasterEmailAlertForwarder.enqueuePayload(context, payload)
        MasterEmailAlertForwarder.enqueuePayload(context, payload) // duplicate ignored
        assertEquals(1, MasterEmailAlertForwarder.getQueuedCount(context))

        val json = payload.toJsonObject("tok_9")
        assertEquals("saputragadel@gmail.com", json.getString("to"))
        assertEquals("tok_9", json.getString("secret"))
        assertTrue(json.getString("subject").contains("Chat Super User"))
    }

    @Test
    fun realtimeMonitorToggle_defaultsTrueAndUpdates() {
        assertTrue(SuperUserNotificationStateStore.isRealtimeForegroundMonitorEnabled(context))
        SuperUserNotificationStateStore.setRealtimeForegroundMonitorEnabled(context, false)
        assertFalse(SuperUserNotificationStateStore.isRealtimeForegroundMonitorEnabled(context))
        SuperUserNotificationStateStore.setRealtimeForegroundMonitorEnabled(context, true)
        assertTrue(SuperUserNotificationStateStore.isRealtimeForegroundMonitorEnabled(context))
    }

    @Test
    fun chatNotificationThreadHistory_capsAndClearsCleanly() {
        val notifId = 2201
        for (i in 1..10) {
            ReminderNotificationHelper.recordChatThreadEntry(
                notificationId = notifId,
                senderName = if (i % 2 == 0) "Anda" else "Cabang A",
                senderKey = if (i % 2 == 0) "self" else "cabang.a@gmail.com",
                text = "Pesan ke-$i",
                timestampMillis = 1_700_000_000_000L + i * 1000L,
                isFromSelf = i % 2 == 0
            )
        }
        assertEquals(6, ReminderNotificationHelper.getChatThreadSize(notifId))
        ReminderNotificationHelper.clearChatThreadHistory(notifId)
        assertEquals(0, ReminderNotificationHelper.getChatThreadSize(notifId))
    }
}
