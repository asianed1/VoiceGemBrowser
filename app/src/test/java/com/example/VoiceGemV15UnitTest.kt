package com.example

import android.app.Application
import android.media.AudioFormat
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.api.GeminiApiService
import com.example.data.model.ChatMessage
import com.example.data.model.GeminiCandidate
import com.example.data.model.GeminiContent
import com.example.data.model.GeminiPart
import com.example.data.model.GeminiResponse
import com.example.data.model.MessageSender
import com.example.data.repository.GeminiRepository
import com.example.data.repository.SentenceStreamBuffer
import com.example.media.AudioDeviceCategory
import com.example.media.BluetoothCarAudioManager
import com.example.media.CarAudioRoutingMode
import com.example.media.CarAudioStatus
import com.example.media.DefaultRadioStations
import com.example.media.LocalAudioTrack
import com.example.media.LocalMusicRepository
import com.example.media.PodcastEpisode
import com.example.ui.LocalCommandParser
import com.example.ui.VoiceGemScreen
import com.example.ui.VoiceGemViewModel
import com.example.ui.components.CarStereoAudioSheet
import com.example.ui.components.RadioStationsSheet
import com.example.ui.theme.MyApplicationTheme
import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp")
class VoiceGemV15UnitTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testSentenceStreamBuffer_splitsCompletedSentencesAndProtectsAbbreviationsAndDecimals() {
        val repo = GeminiRepository()
        val buffer = SentenceStreamBuffer { chunk -> repo.cleanTextForSpeech(chunk) }

        val emitted = mutableListOf<String>()
        val chunks = listOf(
            "Dr. Smith arrived at ",
            "7.5 a.m. to discuss ",
            "**U.S. spaceflight** updates. ",
            "How fascinating is ",
            "that? Final thought here"
        )

        chunks.forEach { delta ->
            emitted.addAll(buffer.append(delta))
        }
        buffer.flushRemainder()?.let { emitted.add(it) }

        assertEquals(3, emitted.size)
        assertEquals("Dr. Smith arrived at 7.5 a.m. to discuss U.S. spaceflight updates.", emitted[0])
        assertEquals("How fascinating is that?", emitted[1])
        assertEquals("Final thought here", emitted[2])
    }

    @Test
    fun testGeminiRepository_gemini4HydrogenConfigAndThoughtPartFiltering() {
        assertEquals("gemini-4-hydrogen", GeminiApiService.GEMINI_MODEL_ID)

        val repo = GeminiRepository()
        val request = repo.buildRequest(
            userPrompt = "Why do stars twinkle?",
            history = listOf(ChatMessage(sender = MessageSender.USER, text = "Hello"))
        )

        assertEquals("low", request.generationConfig?.thinkingConfig?.thinkingLevel)
        assertEquals(2048, request.generationConfig?.maxOutputTokens)
        assertNull(request.generationConfig?.temperature)

        // Internal thought=true parts must NEVER leak into spoken output
        val mixedResponse = GeminiResponse(
            candidates = listOf(
                GeminiCandidate(
                    content = GeminiContent(
                        role = "model",
                        parts = listOf(
                            GeminiPart(text = "Internal reasoning: consider atmospheric refraction.", thought = true),
                            GeminiPart(text = "Stars twinkle because Earth's atmosphere bends their light.")
                        )
                    ),
                    finishReason = "STOP"
                )
            )
        )

        val visible = repo.extractVisibleText(mixedResponse)
        assertEquals("Stars twinkle because Earth's atmosphere bends their light.", visible)

        // SSE chunk parsing via KSP Moshi adapter
        val sseJson = """{"candidates":[{"content":{"role":"model","parts":[{"text":"First sentence. "}]}}]}"""
        val parsed = repo.parseSseChunk(sseJson)
        assertNotNull(parsed)
        assertEquals("First sentence. ", repo.extractVisibleText(parsed!!))

        // Request serializes thinkingConfig cleanly
        val jsonReq = Moshi.Builder().build().adapter(com.example.data.model.GeminiRequest::class.java).toJson(request)
        assertTrue(jsonReq.contains("\"thinkingLevel\":\"low\""))
    }

    @Test
    fun testLocalMusicRepository_extensionsLosslessDetectionAndMusicInitialUri() {
        val supported = listOf(
            "track01.mp3" to "mp3",
            "podcast.M4A" to "m4a",
            "stream.aac" to "aac",
            "vorbis.ogg" to "ogg",
            "voice.opus" to "opus",
            "memo.amr" to "amr",
            "clip.3gp" to "3gp",
            "audiophile.flac" to "flac",
            "master.WAV" to "wav"
        )
        supported.forEach { (file, expectedExt) ->
            assertEquals(expectedExt, LocalMusicRepository.resolveSupportedExtension(file, null))
        }

        // Rejects non-audio files cleanly
        assertNull(LocalMusicRepository.resolveSupportedExtension("notes.txt", "text/plain"))
        assertNull(LocalMusicRepository.resolveSupportedExtension("cover.jpg", "image/jpeg"))
        assertNull(LocalMusicRepository.resolveSupportedExtension("movie.mp4", "video/mp4"))
        assertNull(LocalMusicRepository.resolveSupportedExtension("app.apk", "application/vnd.android.package-archive"))

        // Lossless verification
        assertTrue(LocalMusicRepository.isLosslessExtension("flac"))
        assertTrue(LocalMusicRepository.isLosslessExtension("WAV"))
        assertFalse(LocalMusicRepository.isLosslessExtension("mp3"))
        assertFalse(LocalMusicRepository.isLosslessExtension("ogg"))

        // Filename title cleanup
        assertEquals("Kind of Blue", LocalMusicRepository.cleanTitleFromFileName("01 - Kind_of_Blue.flac"))

        // SAF initial URI strictly targets Music directory
        val uriStr = LocalMusicRepository.MUSIC_FOLDER_INITIAL_URI.toString()
        assertTrue(uriStr.contains("primary%3AMusic"))
    }

    @Test
    fun testLocalCommandParser_localMusicAndTrackNavCommands() {
        assertTrue(LocalCommandParser.isPlayLocalMusicCommand("play my music"))
        assertTrue(LocalCommandParser.isPlayLocalMusicCommand("play local music"))
        assertTrue(LocalCommandParser.isPlayLocalMusicCommand("play music folder"))
        assertTrue(LocalCommandParser.isPlayLocalMusicCommand("play lossless music"))
        assertTrue(LocalCommandParser.isPlayLocalMusicCommand("play music", hasConfiguredLocalMusic = true))
        assertFalse(LocalCommandParser.isPlayLocalMusicCommand("play music", hasConfiguredLocalMusic = false))
        assertFalse(LocalCommandParser.isPlayLocalMusicCommand("what is local music"))

        assertEquals(1, LocalCommandParser.detectEpisodeNavCommand("next track"))
        assertEquals(-1, LocalCommandParser.detectEpisodeNavCommand("previous track"))
        assertEquals(1, LocalCommandParser.detectEpisodeNavCommand("next song"))
        assertEquals(1, LocalCommandParser.detectEpisodeNavCommand("play next song"))
        assertEquals(1, LocalCommandParser.detectEpisodeNavCommand("skip song"))
        assertEquals(-1, LocalCommandParser.detectEpisodeNavCommand("previous song"))
        assertEquals(-1, LocalCommandParser.detectEpisodeNavCommand("last song"))
        assertTrue(LocalCommandParser.isStopAudioCommand("stop music"))
        assertTrue(LocalCommandParser.isStopAudioCommand("pause music"))
    }

    @Test
    fun testBluetoothCarAudioManager_usbCPcmModeAndCapabilitiesLabel() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val manager = BluetoothCarAudioManager(app, onBecomingNoisy = {})

        manager.setRoutingMode(CarAudioRoutingMode.USB_C_PCM)
        assertEquals(CarAudioRoutingMode.USB_C_PCM, manager.status.value.routingMode)

        val pcmLabel = BluetoothCarAudioManager.buildPcmCapabilitiesLabel(
            encodings = intArrayOf(AudioFormat.ENCODING_PCM_16BIT, AudioFormat.ENCODING_PCM_FLOAT),
            sampleRates = intArrayOf(44_100, 48_000, 96_000)
        )
        assertEquals("32-bit Float PCM • 96 kHz", pcmLabel)

        val standardLabel = BluetoothCarAudioManager.buildPcmCapabilitiesLabel(
            encodings = intArrayOf(AudioFormat.ENCODING_PCM_16BIT),
            sampleRates = intArrayOf(44_100, 48_000)
        )
        assertEquals("16-bit PCM • 48 kHz", standardLabel)

        manager.release()
    }

    @Test
    fun testRadioStationsSheet_localMusicTabShowsTracksLosslessBadgeAndFolderPicker() {
        val sampleTracks = listOf(
            LocalAudioTrack(
                id = "t1",
                title = "Blue in Green",
                artist = "Miles Davis",
                uriString = "content://com.android.externalstorage.documents/tree/primary%3AMusic/document/t1",
                fileName = "01_Blue_in_Green.flac",
                extension = "flac",
                formatLabel = "FLAC • Lossless",
                isLossless = true,
                durationMs = 327_000L
            ),
            LocalAudioTrack(
                id = "t2",
                title = "Morning Jazz",
                artist = "Local Music",
                uriString = "content://com.android.externalstorage.documents/tree/primary%3AMusic/document/t2",
                fileName = "Morning_Jazz.ogg",
                extension = "ogg",
                formatLabel = "OGG Vorbis",
                isLossless = false,
                durationMs = 195_000L
            )
        )

        var playedTrackIdx = -1
        composeTestRule.setContent {
            MyApplicationTheme {
                RadioStationsSheet(
                    isPlaying = false,
                    isLoading = false,
                    currentStation = null,
                    isDucked = false,
                    preferredPodcasts = DefaultRadioStations.DEFAULT_EIGHT_PODCASTS,
                    localMusicFolderName = "Music",
                    hasLocalMusicFolder = true,
                    localMusicTracks = sampleTracks,
                    isLocalMusicScanning = false,
                    isUsbDacConnected = true,
                    usbPcmDetail = "24-bit PCM • 96 kHz",
                    onSelectStation = {},
                    onTogglePlayPause = {},
                    onStopRadio = {},
                    onUpdatePodcastSlot = { _, _, _, _, _ -> true },
                    onResetPodcastSlot = {},
                    onPlayLocalMusicTrack = { playedTrackIdx = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("radio_tab_podcasts").assertIsDisplayed()
        composeTestRule.onNodeWithTag("radio_tab_presets").assertIsDisplayed()
        composeTestRule.onNodeWithTag("radio_tab_local_music").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("local_music_tab_content").assertIsDisplayed()
        composeTestRule.onNodeWithTag("select_music_folder_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("play_all_local_music_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("USB-C DAC Active • 24-bit PCM • 96 kHz (Aux Lossless Ready)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("local_music_track_0").performScrollTo()
        composeTestRule.onNodeWithText("FLAC LOSSLESS").assertIsDisplayed()
        composeTestRule.onNodeWithText("Blue in Green").assertIsDisplayed()
        composeTestRule.onNodeWithTag("local_music_track_1").performScrollTo()
        composeTestRule.onNodeWithText("OGG").assertIsDisplayed()

        composeTestRule.onNodeWithTag("local_music_track_0").performScrollTo().performClick()
        assertEquals(0, playedTrackIdx)
    }

    @Test
    fun testCarStereoAudioSheet_displaysUsbCDacStatusAndSelectsUsbCPcmRouting() {
        var selectedMode = CarAudioRoutingMode.A2DP_MEDIA
        composeTestRule.setContent {
            MyApplicationTheme {
                CarStereoAudioSheet(
                    status = CarAudioStatus(
                        isConnected = true,
                        deviceName = "FiiO USB-C DAC",
                        category = AudioDeviceCategory.USB_C_DAC,
                        routingMode = CarAudioRoutingMode.USB_C_PCM,
                        isUsbDacConnected = true,
                        usbDeviceName = "FiiO USB-C DAC",
                        usbPcmDetail = "24-bit PCM • 96 kHz",
                        isBitPerfectCapable = true
                    ),
                    onSetRoutingMode = { selectedMode = it },
                    onToggleAutoPause = {},
                    onTestAudio = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("USB-C DAC: 24-bit PCM • 96 kHz • Bit-Perfect Ready").assertIsDisplayed()
        composeTestRule.onNodeWithTag("routing_mode_usb_pcm")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(CarAudioRoutingMode.USB_C_PCM, selectedMode)
    }

    @Test
    fun testVoiceGemScreen_displaysV15BadgeCleanly() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = VoiceGemViewModel(app)
        viewModel.dismissOnboarding()

        composeTestRule.setContent {
            MyApplicationTheme {
                VoiceGemScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("app_version_badge")
            .assertIsDisplayed()
            .assertTextContains("v${BuildConfig.VERSION_NAME}")
    }

    @Test
    fun testRadioStationsSheet_nowPlayingUsesPreviousAndNextTrackWithoutInSongSkips() {
        val samplePlaylist = listOf(
            PodcastEpisode(title = "Track 1", audioUrl = "content://music/1"),
            PodcastEpisode(title = "Track 2", audioUrl = "content://music/2"),
            PodcastEpisode(title = "Track 3", audioUrl = "content://music/3")
        )
        var prevTapped = 0
        var nextTapped = 0

        composeTestRule.setContent {
            MyApplicationTheme {
                RadioStationsSheet(
                    isPlaying = true,
                    isLoading = false,
                    currentStation = DefaultRadioStations.createLocalMusicStation("Music"),
                    isDucked = false,
                    preferredPodcasts = DefaultRadioStations.DEFAULT_EIGHT_PODCASTS,
                    episodes = samplePlaylist,
                    currentEpisodeIndex = 1,
                    onSelectStation = {},
                    onTogglePlayPause = {},
                    onPreviousTrack = { prevTapped++ },
                    onNextTrack = { nextTapped++ },
                    onStopRadio = {},
                    onUpdatePodcastSlot = { _, _, _, _, _ -> true },
                    onResetPodcastSlot = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithContentDescription("Back 15 seconds").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("Forward 30 seconds").assertDoesNotExist()

        composeTestRule.onNodeWithTag("now_playing_previous_button")
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        composeTestRule.onNodeWithTag("now_playing_next_button")
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()

        assertEquals(1, prevTapped)
        assertEquals(1, nextTapped)
    }

    @Test
    fun testStreamRecoveryPolicy_guardsLiveStreamSeekAndIdleDeviceRouting() {
        // Live radio streams (duration <= 0) must never auto-seek on prepare
        assertNull(
            com.example.media.StreamRecoveryPolicy.resolveAutoSeekPositionMs(
                isLocalContent = false,
                totalDurationMs = 0L,
                savedPositionMs = 25_000L
            )
        )
        // Local music tracks always start from the beginning
        assertNull(
            com.example.media.StreamRecoveryPolicy.resolveAutoSeekPositionMs(
                isLocalContent = true,
                totalDurationMs = 180_000L,
                savedPositionMs = 25_000L
            )
        )
        // Too early or too close to the end skips auto-seek
        assertNull(
            com.example.media.StreamRecoveryPolicy.resolveAutoSeekPositionMs(
                isLocalContent = false,
                totalDurationMs = 120_000L,
                savedPositionMs = 2_000L
            )
        )
        assertNull(
            com.example.media.StreamRecoveryPolicy.resolveAutoSeekPositionMs(
                isLocalContent = false,
                totalDurationMs = 120_000L,
                savedPositionMs = 115_000L
            )
        )
        // Seekable VOD podcast episode resumes cleanly
        assertEquals(
            45_000L,
            com.example.media.StreamRecoveryPolicy.resolveAutoSeekPositionMs(
                isLocalContent = false,
                totalDurationMs = 120_000L,
                savedPositionMs = 45_000L
            )
        )

        // Idle/unprepared RadioStreamManager safely ignores device routing & seek updates
        val app = ApplicationProvider.getApplicationContext<Application>()
        val manager = com.example.media.RadioStreamManager(app)
        manager.applyPreferredOutputDevice(null)
        manager.seekTo(15_000L)
        manager.pause()
        manager.release()
    }
}
