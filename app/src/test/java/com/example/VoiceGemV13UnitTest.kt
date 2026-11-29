package com.example

import com.example.media.MediaFocusCoordinator
import com.example.messaging.ComposeStage
import com.example.messaging.ConfirmationAction
import com.example.messaging.LocalMessagingParser
import com.example.messaging.MessagingChannel
import com.example.messaging.MessagingDraft
import com.example.messaging.MessagingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceGemV13UnitTest {

    @Test
    fun testMediaFocusCoordinator_unducksCleanlyOnVoiceTurnEndAndInterrupts() {
        val coordinator = MediaFocusCoordinator()

        // Active podcast/radio stream starts
        coordinator.onMediaStarted()
        coordinator.onVoiceTurnStarted()
        assertEquals(
            MediaFocusCoordinator.FocusAction.DUCK,
            coordinator.onMediaFocusLostTransient(canDuck = true)
        )

        // When voice turn ends (or End button releases voice focus), playback must unduck
        assertEquals(
            MediaFocusCoordinator.FocusAction.UNDUCK,
            coordinator.onVoiceTurnEnded()
        )
        assertFalse(coordinator.isVoiceTurnActive)

        // Transient pause recovery
        coordinator.onVoiceTurnStarted()
        assertEquals(
            MediaFocusCoordinator.FocusAction.PAUSE_TRANSIENT,
            coordinator.onMediaFocusLostTransient(canDuck = false)
        )
        assertEquals(
            MediaFocusCoordinator.FocusAction.RESUME_AND_UNDUCK,
            coordinator.onVoiceTurnEnded()
        )
    }

    @Test
    fun testParseSpokenEmail_handlesSttQuirksPrefixesTrailingPunctuationAndDomains() {
        // Trailing STT period and conversational lead-in
        assertEquals(
            "dennis.posadas@gmail.com",
            LocalMessagingParser.parseSpokenEmail("to dennis dot posadas at gmail dot com.")
        )
        assertEquals(
            "dennis.posadas@gmail.com",
            LocalMessagingParser.parseSpokenEmail("His email is dennis.posadas@gmail.com.")
        )

        // Mixed @ with "dot" or spaces before @ (Android STT often drops the space before @gmail.com)
        assertEquals(
            "john.smith@gmail.com",
            LocalMessagingParser.parseSpokenEmail("john dot smith@gmail.com")
        )
        assertEquals(
            "dposadas@gmail.com",
            LocalMessagingParser.parseSpokenEmail("d, p, o, s, a, d, a, s@gmail.com")
        )

        // Split provider names and common STT TLD/provider mishearings
        assertEquals(
            "maria.clara@gmail.com",
            LocalMessagingParser.parseSpokenEmail("maria dot clara at g mail dot calm")
        )
        assertEquals(
            "alex@outlook.com",
            LocalMessagingParser.parseSpokenEmail("alex at out look dot come")
        )
        assertEquals(
            "sam@hotmail.com",
            LocalMessagingParser.parseSpokenEmail("sam at hot mail dot comb")
        )
        assertEquals(
            "kai@protonmail.com",
            LocalMessagingParser.parseSpokenEmail("kai at proton mail dot com")
        )
        assertEquals(
            "lee@gmail.com",
            LocalMessagingParser.parseSpokenEmail("lee at gmailcom")
        )
        assertEquals(
            "pat@yahoo.com",
            LocalMessagingParser.parseSpokenEmail("pat add yahoo dot com")
        )

        // Spoken digit sequences and "zero"
        assertEquals(
            "alex07@gmail.com",
            LocalMessagingParser.parseSpokenEmail("alex zero seven at gmail dot com")
        )
        assertEquals(
            "bob123@yahoo.com",
            LocalMessagingParser.parseSpokenEmail("bob one two three at yahoo dot com")
        )
        // Single English word like "for" or "to" must NOT turn into a digit inside normal usernames
        assertEquals(
            "time.for.coffee@gmail.com",
            LocalMessagingParser.parseSpokenEmail("time dot for dot coffee at gmail dot com")
        )

        // Negative guards: ordinary English sentences with "at" must NOT parse as emails
        assertNull(LocalMessagingParser.parseSpokenEmail("meet me at noon"))
        assertNull(LocalMessagingParser.parseSpokenEmail("what time is it at home"))
        assertNull(LocalMessagingParser.parseSpokenEmail("email etiquette rules"))
    }

    @Test
    fun testFormatEmailForSpokenReadback_spellsLocalPartClearly() {
        val readback = LocalMessagingParser.formatEmailForSpokenReadback("dennis.posadas@gmail.com")
        assertEquals("D E N N I S, dot, P O S A D A S, at gmail dot com", readback)

        val underscoreReadback = LocalMessagingParser.formatEmailForSpokenReadback("a_b-9@outlook.com")
        assertEquals("A, underscore, B, dash, 9, at outlook dot com", underscoreReadback)

        val contactReadback = LocalMessagingParser.formatEmailForSpokenReadback(
            "john.smith@gmail.com",
            spellLocalPart = false
        )
        assertEquals("john dot smith, at gmail dot com", contactReadback)
    }

    @Test
    fun testLocalMessagingParser_editRecipientAndEmbeddedEmailMarker() {
        assertEquals(
            ConfirmationAction.EDIT_RECIPIENT,
            LocalMessagingParser.detectConfirmationAction("edit email")
        )
        assertEquals(
            ConfirmationAction.EDIT_RECIPIENT,
            LocalMessagingParser.detectConfirmationAction("change recipient")
        )
        assertEquals(
            ConfirmationAction.EDIT,
            LocalMessagingParser.detectConfirmationAction("edit message")
        )

        val parsedWithNameAndEmail = LocalMessagingParser.parseNewMessageCommand(
            "send an email to Dennis Posadas email d p o s a d a s at g mail dot com saying check v13",
            contacts = emptyList()
        )
        assertNotNull(parsedWithNameAndEmail)
        assertEquals(MessagingChannel.GMAIL, parsedWithNameAndEmail?.channel)
        assertEquals("Dennis Posadas", parsedWithNameAndEmail?.recipientName)
        assertEquals("dposadas@gmail.com", parsedWithNameAndEmail?.recipientEmail)
        assertEquals("check v13", parsedWithNameAndEmail?.messageBody)

        // Gmail draft without a parsed email must fail hasRecipientInfo() so NEEDS_RECIPIENT triggers
        val gmailNameOnlyDraft = MessagingDraft(
            mode = MessagingMode.NEW_MESSAGE,
            stage = ComposeStage.NEEDS_RECIPIENT,
            channel = MessagingChannel.GMAIL,
            recipientName = "Dennis",
            recipientEmail = "",
            messageBody = "Hello"
        )
        assertFalse(gmailNameOnlyDraft.hasRecipientInfo())
        assertTrue(gmailNameOnlyDraft.copy(recipientEmail = "dennis@gmail.com").hasRecipientInfo())
    }
}
