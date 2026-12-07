package com.example

import android.app.Notification
import android.net.MailTo
import android.os.Bundle
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.messaging.MessagingIntentLauncher
import com.example.notification.CapturedMessage
import com.example.notification.NotificationQueueManager
import com.example.notification.VoiceGemNotificationListenerService
import com.example.ui.components.MessagesSummarySheet
import com.example.ui.theme.MyApplicationTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class VoiceGemV18UnitTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() {
        NotificationQueueManager.clearAllForTesting()
    }

    @After
    fun tearDown() {
        NotificationQueueManager.clearAllForTesting()
    }

    @Test
    fun testBuildMailtoUri_encodesBodyAndSubjectForGmailCompatibility() {
        val uri = MessagingIntentLauncher.buildMailtoUri(
            email = "dennis.posadas@gmail.com",
            subject = "Meeting Update",
            body = "Hi Dennis,\nLet's meet at 3 PM & review v18."
        )

        val uriString = uri.toString()
        assertTrue(uriString.startsWith("mailto:dennis.posadas@gmail.com?"))
        assertTrue(uriString.contains("subject="))
        assertTrue(uriString.contains("&body="))
        assertFalse("Mailto URI must use %20 instead of + for spaces", uriString.contains("+"))

        // Verify RFC 6068 query parameters decode cleanly (including & as %26)
        val queryPart = uri.encodedSchemeSpecificPart.substringAfter('?', "")
        val queryUri = android.net.Uri.parse("https://localhost/?$queryPart")
        assertEquals("Meeting Update", queryUri.getQueryParameter("subject"))
        assertEquals("Hi Dennis,\nLet's meet at 3 PM & review v18.", queryUri.getQueryParameter("body"))

        // Verify Android's MailTo.parse() on standard punctuation
        val mailtoSafeUri = MessagingIntentLauncher.buildMailtoUri(
            email = "dennis.posadas@gmail.com",
            subject = "Quick Update",
            body = "Hi Dennis,\nPlease check v18."
        )
        val parsed = MailTo.parse(mailtoSafeUri.toString())
        assertEquals("dennis.posadas@gmail.com", parsed.to)
        assertEquals("Quick Update", parsed.subject)
        assertEquals("Hi Dennis,\nPlease check v18.", parsed.body)

        // Blank recipient & subject still encodes body cleanly
        val bodyOnlyUri = MessagingIntentLauncher.buildMailtoUri(
            email = "",
            subject = "",
            body = "Hello from VoiceGem"
        )
        val parsedBodyOnly = MailTo.parse(bodyOnlyUri.toString())
        assertEquals("Hello from VoiceGem", parsedBodyOnly.body)
    }

    @Test
    fun testNotificationExtractor_handlesMessagingStyleInboxStyleAndGroupSummary() {
        // 1. MessagingStyle bundle (WhatsApp / Google Messages) even when EXTRA_TEXT is blank
        val msg1 = Bundle().apply {
            putCharSequence("sender", "Sarah Connor")
            putCharSequence("text", "First line")
        }
        val msg2 = Bundle().apply {
            putCharSequence("sender", "Sarah Connor")
            putCharSequence("text", "Are we still on for 5 PM?")
        }
        val messagingExtras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "Sarah Connor")
            putParcelableArray(Notification.EXTRA_MESSAGES, arrayOf(msg1, msg2))
        }
        val extractedMessaging = VoiceGemNotificationListenerService.extractNotificationContent(
            extras = messagingExtras,
            isGroupSummary = false
        )
        assertNotNull(extractedMessaging)
        assertEquals("Sarah Connor", extractedMessaging?.sender)
        assertEquals("Are we still on for 5 PM?", extractedMessaging?.text)

        // 2. InboxStyle bundle (Gmail grouped / multi-email) when EXTRA_TEXT is a generic count
        val inboxExtras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "Inbox")
            putCharSequence(Notification.EXTRA_TEXT, "2 new messages")
            putCharSequenceArray(
                Notification.EXTRA_TEXT_LINES,
                arrayOf<CharSequence>(
                    "David Miller: Updated contract ready for review",
                    "Alex Lee: Lunch tomorrow?"
                )
            )
        }
        val extractedInbox = VoiceGemNotificationListenerService.extractNotificationContent(
            extras = inboxExtras,
            isGroupSummary = true
        )
        assertNotNull(extractedInbox)
        assertEquals("Inbox", extractedInbox?.sender)
        assertEquals("David Miller: Updated contract ready for review", extractedInbox?.text)

        // 3. Generic group summary with no rich lines must be skipped
        val stubSummaryExtras = Bundle().apply {
            putCharSequence(Notification.EXTRA_TITLE, "WhatsApp")
            putCharSequence(Notification.EXTRA_TEXT, "3 new messages")
        }
        assertNull(
            VoiceGemNotificationListenerService.extractNotificationContent(
                extras = stubSummaryExtras,
                isGroupSummary = true
            )
        )
    }

    @Test
    fun testIsTargetMessagingApp_matchesMajorSmsMessagingAndEmailClients() {
        assertTrue(VoiceGemNotificationListenerService.isTargetMessagingApp("com.google.android.apps.messaging", null))
        assertTrue(VoiceGemNotificationListenerService.isTargetMessagingApp("com.samsung.android.messaging", null))
        assertTrue(VoiceGemNotificationListenerService.isTargetMessagingApp("com.whatsapp", null))
        assertTrue(VoiceGemNotificationListenerService.isTargetMessagingApp("com.google.android.gm", null))
        assertTrue(VoiceGemNotificationListenerService.isTargetMessagingApp("com.microsoft.office.outlook", null))
        assertTrue(VoiceGemNotificationListenerService.isTargetMessagingApp("org.telegram.messenger", null))
        assertTrue(VoiceGemNotificationListenerService.isTargetMessagingApp("com.custom.chat", Notification.CATEGORY_MESSAGE))
        assertFalse(VoiceGemNotificationListenerService.isTargetMessagingApp("com.android.chrome", null))
    }

    @Test
    fun testNotificationQueueManager_preventsClearedSnapshotResurrectionButAllowsNewPostTime() {
        val initial = CapturedMessage(
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            sender = "Sarah",
            text = "Ok",
            timestamp = 1_000_000L,
            notificationKey = "0|com.whatsapp|1|null|100"
        )
        NotificationQueueManager.addMessage(initial)
        assertEquals(1, NotificationQueueManager.unreadCount.value)

        // User hears summary / clears queue
        NotificationQueueManager.clearQueue()
        assertEquals(0, NotificationQueueManager.unreadCount.value)

        // Re-scanning the exact same active notification snapshot must NOT resurrect it
        NotificationQueueManager.addMessage(initial.copy(id = "rescan-1"))
        assertEquals(0, NotificationQueueManager.unreadCount.value)

        // A genuinely newer "Ok" message arrives later with a newer postTime
        NotificationQueueManager.addMessage(
            initial.copy(id = "new-2", timestamp = 1_015_000L)
        )
        assertEquals(1, NotificationQueueManager.unreadCount.value)
    }

    @Test
    fun testMessagesSummarySheet_displaysListenerStatusAndReconnectAction() {
        var reconnectClicks = 0
        composeTestRule.setContent {
            MyApplicationTheme {
                MessagesSummarySheet(
                    messages = emptyList(),
                    notificationAccessGranted = true,
                    isListenerConnected = false,
                    listenerStatusNote = "Waiting for Android bind — tap Reconnect",
                    onReconnectListener = { reconnectClicks++ },
                    onSummarizeAndSpeak = {},
                    onClearMessages = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("notification_access_status_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Waiting for Android bind — tap Reconnect").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reconnect_listener_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, reconnectClicks)
    }
}
