package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.AssistantState
import com.example.ui.LocalCommandParser
import com.example.ui.VoiceConversationHUD
import com.example.ui.VoiceGemScreen
import com.example.ui.VoiceGemViewModel
import com.example.ui.components.AudioSettingsDialog
import com.example.ui.theme.MyApplicationTheme
import com.example.voice.SpeechAssistPreferences
import com.example.voice.SpeechTranscriptProcessor
import com.example.voice.VoiceGenderPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VoiceGemV14UnitTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testSpeechTranscriptProcessor_cleansStuttersAndFillersSafely() {
        // Hyphenated stutter repairs
        assertEquals(
            "send a message to Maria",
            SpeechTranscriptProcessor.cleanDisfluencies("s-send a m-m-message to Maria")
        )
        // Must preserve legitimate hyphenated words
        assertEquals(
            "check-in e-mail",
            SpeechTranscriptProcessor.cleanDisfluencies("check-in e-mail")
        )

        // Hesitation fillers removed
        assertEquals(
            "what is the weather today",
            SpeechTranscriptProcessor.cleanDisfluencies("uh what is um the weather erm today")
        )

        // Accidental repeated words collapsed, while spoken digits and spelled single letters remain intact
        assertEquals(
            "send to Maria",
            SpeechTranscriptProcessor.cleanDisfluencies("send send to to Maria")
        )
        assertEquals(
            "five five five one two three four",
            SpeechTranscriptProcessor.cleanDisfluencies("five five five one two three four")
        )
        assertEquals(
            "a a r o n at gmail dot com",
            SpeechTranscriptProcessor.cleanDisfluencies("a a r o n at gmail dot com")
        )
    }

    @Test
    fun testSpeechTranscriptProcessor_multiCandidateAndSpeechAssistRecovery() {
        val commandMatcher: (String) -> Boolean = { candidate ->
            val norm = candidate.lowercase().replace(Regex("""[^a-z0-9\s]"""), "")
            LocalCommandParser.isMessageSummaryCommand(norm) || LocalCommandParser.isExitCommand(norm)
        }

        // Candidate #2 resolves a local command when #1 mishears
        val selected = SpeechTranscriptProcessor.selectBestTranscriptCandidate(
            candidates = listOf("reed my massages", "read my messages", "red my messages"),
            speechAssistEnabled = false,
            commandMatcher = commandMatcher
        )
        assertEquals("read my messages", selected)

        // Speech Assist OFF does NOT alter phonetic guesses on primary candidate alone
        val strictResult = SpeechTranscriptProcessor.selectBestTranscriptCandidate(
            candidates = listOf("reed messages"),
            speechAssistEnabled = false,
            commandMatcher = commandMatcher
        )
        assertEquals("reed messages", strictResult)

        // Speech Assist ON recovers mild dysarthria command verbs (both with and without filler pronouns)
        assertEquals(
            "read messages",
            SpeechTranscriptProcessor.selectBestTranscriptCandidate(
                candidates = listOf("reed messages"),
                speechAssistEnabled = true,
                commandMatcher = commandMatcher
            )
        )
        assertEquals(
            "read my messages",
            SpeechTranscriptProcessor.selectBestTranscriptCandidate(
                candidates = listOf("reed my messages"),
                speechAssistEnabled = true,
                commandMatcher = commandMatcher
            )
        )

        // Confirmation normalization respects toggle
        assertEquals("send", SpeechTranscriptProcessor.normalizeConfirmationInput("shend", speechAssistEnabled = true))
        assertEquals("cancel", SpeechTranscriptProcessor.normalizeConfirmationInput("kansel", speechAssistEnabled = true))
        assertEquals("shend", SpeechTranscriptProcessor.normalizeConfirmationInput("shend", speechAssistEnabled = false))
    }

    @Test
    fun testSpeechAssistPreferences_andViewModelRateToggle() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = SpeechAssistPreferences(app)
        prefs.setSpeechAssistEnabled(false)
        assertFalse(prefs.speechAssistEnabled.value)

        val viewModel = VoiceGemViewModel(app)
        assertFalse(viewModel.speechAssistEnabled.value)
        assertEquals(VoiceGemViewModel.DEFAULT_SPEECH_RATE, viewModel.speechRate.value, 0.01f)

        viewModel.setSpeechAssistEnabled(true)
        assertTrue(viewModel.speechAssistEnabled.value)
        assertEquals(VoiceGemViewModel.SPEECH_ASSIST_RATE, viewModel.speechRate.value, 0.01f)

        viewModel.setSpeechAssistEnabled(false)
        assertFalse(viewModel.speechAssistEnabled.value)
        assertEquals(VoiceGemViewModel.DEFAULT_SPEECH_RATE, viewModel.speechRate.value, 0.01f)
    }

    @Test
    fun testVoiceGemScreen_v14CompactCockpitLayoutHasNoGemOrbNoPromptClutterAndShowsMicToggle() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        SpeechAssistPreferences(app).setSpeechAssistEnabled(false)
        val viewModel = VoiceGemViewModel(app)
        viewModel.dismissOnboarding()

        composeTestRule.setContent {
            MyApplicationTheme {
                VoiceGemScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        // Obsolete clutter text and center Gem prompt must be completely gone
        assertTrue(
            composeTestRule.onAllNodesWithText("Mic off · Tap Speak, Gem, or Hey Google", substring = true)
                .fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodesWithText("Tap Speak or the Gem", substring = true)
                .fetchSemanticsNodes().isEmpty()
        )

        // New enlarged bottom buttons and single-word "Mic" toggle must be present even on compact heights
        composeTestRule.onNodeWithTag("conversation_hud_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("keyboard_input_button").assertIsDisplayed().assertTextContains("Type")
        composeTestRule.onNodeWithTag("main_action_button").assertIsDisplayed().assertTextContains("Mic")
        composeTestRule.onNodeWithTag("end_chat_bottom_button").assertIsDisplayed().assertTextContains("End")
        composeTestRule.onNodeWithTag("open_messages_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_radio_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_car_audio_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_settings_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h915dp")
    fun testVoiceGemScreen_standardPhoneLayoutShowsExpandedHudAndBottomDecks() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        SpeechAssistPreferences(app).setSpeechAssistEnabled(false)
        val viewModel = VoiceGemViewModel(app)
        viewModel.dismissOnboarding()

        composeTestRule.setContent {
            MyApplicationTheme {
                VoiceGemScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("state_indicator_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("conversation_hud_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("main_action_button").assertIsDisplayed().assertTextContains("Mic")
    }

    @Test
    fun testVoiceConversationHUD_waitingWaveformListeningVsBlankOrPreviousOff() {
        val stateFlow = androidx.compose.runtime.mutableStateOf(AssistantState.IDLE)
        val transcriptFlow = androidx.compose.runtime.mutableStateOf("")
        val questionFlow = androidx.compose.runtime.mutableStateOf("")
        val answerFlow = androidx.compose.runtime.mutableStateOf("")
        val assistFlow = androidx.compose.runtime.mutableStateOf(false)

        composeTestRule.setContent {
            MyApplicationTheme {
                VoiceConversationHUD(
                    state = stateFlow.value,
                    rmsLevel = if (stateFlow.value == AssistantState.LISTENING) 0.65f else 0f,
                    liveTranscript = transcriptFlow.value,
                    currentQuestion = questionFlow.value,
                    spokenAnswer = answerFlow.value,
                    speechAssistEnabled = assistFlow.value,
                    onFinishListening = {},
                    onInterrupt = {},
                    onReplay = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Fresh state with Mic OFF: cleanly blank (no "Waiting", no "Your Question:")
        composeTestRule.onNodeWithTag("conversation_hud_card").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("Waiting").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("Your Question:").fetchSemanticsNodes().isEmpty())

        // 2. Mic ON (LISTENING) with Speech Assist: shows "Waiting", waveform, and "Done" button
        composeTestRule.runOnUiThread {
            stateFlow.value = AssistantState.LISTENING
            transcriptFlow.value = "What is the weather"
            assistFlow.value = true
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("waiting_listening_label").assertIsDisplayed().assertTextContains("Waiting")
        composeTestRule.onNodeWithTag("listening_waveform").assertIsDisplayed()
        composeTestRule.onNodeWithTag("finish_speaking_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("What is the weather").assertIsDisplayed()

        // 3. Mic OFF with prior Q&A: retains previous question & spoken answer screen
        composeTestRule.runOnUiThread {
            stateFlow.value = AssistantState.IDLE
            transcriptFlow.value = ""
            questionFlow.value = "What is the weather?"
            answerFlow.value = "It is 72 degrees and sunny."
            assistFlow.value = false
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Your Question:").assertIsDisplayed()
        composeTestRule.onNodeWithText("Spoken Answer:").assertIsDisplayed()
        composeTestRule.onNodeWithText("It is 72 degrees and sunny.").assertIsDisplayed()
    }

    @Test
    fun testAudioSettingsDialog_togglesSpeechAssistCleanly() {
        var assistEnabled = false
        composeTestRule.setContent {
            MyApplicationTheme {
                AudioSettingsDialog(
                    voiceGender = VoiceGenderPreference.FEMALE,
                    onVoiceGenderChange = {},
                    speechRate = 1.05f,
                    onSpeechRateChange = {},
                    pitch = 1.0f,
                    onPitchChange = {},
                    speechAssistEnabled = assistEnabled,
                    onSpeechAssistChange = { assistEnabled = it },
                    onTestVoice = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Speech Assist (Stutter & Recovery)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("speech_assist_switch").performClick()
        composeTestRule.waitForIdle()
        assertTrue(assistEnabled)
    }
}
