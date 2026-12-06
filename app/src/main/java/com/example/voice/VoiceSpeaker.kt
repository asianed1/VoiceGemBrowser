package com.example.voice

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import androidx.core.content.edit
import java.util.Locale

enum class VoiceGenderPreference(val displayName: String) {
    FEMALE("American Female"),
    MALE("American Male")
}

data class VoiceSwitchResult(
    val selectedGender: VoiceGenderPreference,
    val foundDistinctVoice: Boolean
)

class VoiceSpeaker(
    context: Context,
    private val onInitReady: () -> Unit
) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private var tts: TextToSpeech? = null
    var isReady: Boolean = false
        private set

    var preferredGender: VoiceGenderPreference = loadSavedGender()
        private set

    var speechRate: Float = 1.05f
        set(value) {
            field = value
            tts?.setSpeechRate(value)
        }

    var pitch: Float = 1.0f
        set(value) {
            field = value
            tts?.setPitch(value)
        }

    private val lock = Any()
    private var currentOnDone: (() -> Unit)? = null
    private var currentOnStart: (() -> Unit)? = null
    private var currentOnError: (() -> Unit)? = null
    private var activeUtteranceId: String? = null

    // Queued streaming TTS session state
    private var streamSessionToken: Long = 0L
    private var isStreamSessionActive: Boolean = false
    private var isStreamFeedCompleted: Boolean = false
    private var streamFirstChunkStarted: Boolean = false
    private var streamAnyChunkSucceeded: Boolean = false
    private var streamSequenceCounter: Int = 0
    private val pendingStreamUtteranceIds = mutableSetOf<String>()
    private var streamOnFirstStart: (() -> Unit)? = null
    private var streamOnAllDone: (() -> Unit)? = null
    private var streamOnError: (() -> Unit)? = null

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale.US)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.getDefault())
                }
                applyPreferredVoice(preferredGender)
                tts?.setSpeechRate(speechRate)
                tts?.setPitch(pitch)
                val audioAttributes = android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .build()
                tts?.setAudioAttributes(audioAttributes)
                isReady = true
                setupProgressListener()
                onInitReady()
            } else {
                Log.e("VoiceSpeaker", "TextToSpeech init failed with status: $status")
            }
        }
    }

    private fun loadSavedGender(): VoiceGenderPreference {
        val saved = prefs.getString(KEY_VOICE_GENDER, VoiceGenderPreference.FEMALE.name)
        return try {
            VoiceGenderPreference.valueOf(saved ?: VoiceGenderPreference.FEMALE.name)
        } catch (_: Exception) {
            VoiceGenderPreference.FEMALE
        }
    }

    fun setVoiceGender(gender: VoiceGenderPreference): VoiceSwitchResult {
        preferredGender = gender
        prefs.edit { putString(KEY_VOICE_GENDER, gender.name) }
        val distinctFound = applyPreferredVoice(gender)
        return VoiceSwitchResult(
            selectedGender = gender,
            foundDistinctVoice = distinctFound
        )
    }

    /**
     * Selects a natural, non-robotic American English (en-US) voice matching the chosen gender.
     * Avoids artificial pitch-warping; relies strictly on genuine high-quality TTS voices.
     */
    private fun applyPreferredVoice(gender: VoiceGenderPreference): Boolean {
        val engine = tts ?: return false
        return try {
            val allVoices = engine.voices?.toList().orEmpty()
            val usVoices = allVoices.filter { voice ->
                voice.locale.language.equals("en", ignoreCase = true) &&
                    voice.locale.country.equals("US", ignoreCase = true)
            }

            if (usVoices.isEmpty()) {
                engine.setLanguage(Locale.US)
                return false
            }

            // Rank voices: higher quality first, offline/local neural voices prioritized over network-only
            val rankedUsVoices = usVoices.sortedWith(
                compareByDescending<Voice> { it.quality }
                    .thenBy { it.isNetworkConnectionRequired }
                    .thenBy { it.name }
            )

            val matchedVoice = findVoiceForGender(rankedUsVoices, gender)
            if (matchedVoice != null) {
                engine.voice = matchedVoice
                Log.i("VoiceSpeaker", "Selected en-US ${gender.name} voice: ${matchedVoice.name} (quality=${matchedVoice.quality})")
                // Check if the other gender also has a distinct voice installed on this device
                val otherGender = if (gender == VoiceGenderPreference.FEMALE) VoiceGenderPreference.MALE else VoiceGenderPreference.FEMALE
                val otherVoice = findVoiceForGender(rankedUsVoices, otherGender)
                otherVoice == null || otherVoice.name != matchedVoice.name
            } else {
                engine.voice = rankedUsVoices.first()
                false
            }
        } catch (e: Exception) {
            Log.w("VoiceSpeaker", "Could not apply voice gender preference", e)
            false
        }
    }

    internal fun findVoiceForGender(
        rankedUsVoices: List<Voice>,
        gender: VoiceGenderPreference
    ): Voice? {
        if (rankedUsVoices.isEmpty()) return null

        val femaleTokens = listOf(
            "#female", "female", "woman",
            "-sfg-", "-tpf-", "-iob-", "-iog-", "-tpc-"
        )
        val maleTokens = listOf(
            "#male", "male", "man",
            "-iom-", "-iol-", "-tpd-", "-ioh-"
        )

        val targetTokens = if (gender == VoiceGenderPreference.FEMALE) femaleTokens else maleTokens
        val excludeTokens = if (gender == VoiceGenderPreference.FEMALE) maleTokens else femaleTokens

        val directMatch = rankedUsVoices.firstOrNull { voice ->
            val lowerName = voice.name.lowercase(Locale.US)
            val featureStr = voice.features?.joinToString(" ")?.lowercase(Locale.US) ?: ""
            val combined = "$lowerName $featureStr"
            val matchesTarget = targetTokens.any { token ->
                if (token == "male" || token == "man") {
                    Regex("""(^|[^a-z])$token([^a-z]|$)""").containsMatchIn(combined)
                } else {
                    combined.contains(token)
                }
            }
            val matchesOpposite = excludeTokens.any { token ->
                if (token == "male" || token == "man") {
                    Regex("""(^|[^a-z])$token([^a-z]|$)""").containsMatchIn(combined)
                } else {
                    combined.contains(token)
                }
            }
            matchesTarget && !matchesOpposite
        }
        if (directMatch != null) return directMatch

        return if (gender == VoiceGenderPreference.FEMALE) {
            rankedUsVoices.first()
        } else {
            rankedUsVoices.getOrNull(1) ?: rankedUsVoices.first()
        }
    }

    private fun setupProgressListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                var firstStreamStartCb: (() -> Unit)? = null
                var singleStartCb: (() -> Unit)? = null

                synchronized(lock) {
                    if (isStreamSessionActive && utteranceId != null && pendingStreamUtteranceIds.contains(utteranceId)) {
                        if (!streamFirstChunkStarted) {
                            streamFirstChunkStarted = true
                            firstStreamStartCb = streamOnFirstStart
                        }
                    } else if (utteranceId == null || activeUtteranceId == null || utteranceId == activeUtteranceId) {
                        singleStartCb = currentOnStart
                    }
                }

                firstStreamStartCb?.invoke()
                singleStartCb?.invoke()
            }

            override fun onDone(utteranceId: String?) {
                handleUtteranceTerminal(utteranceId = utteranceId, isError = false)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleUtteranceTerminal(utteranceId = utteranceId, isError = true)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                Log.w("VoiceSpeaker", "TTS error code $errorCode for utterance $utteranceId")
                handleUtteranceTerminal(utteranceId = utteranceId, isError = true)
            }
        })
    }

    private fun handleUtteranceTerminal(utteranceId: String?, isError: Boolean) {
        var streamTerminalCb: (() -> Unit)? = null
        var singleTerminalCb: (() -> Unit)? = null

        synchronized(lock) {
            if (isStreamSessionActive && utteranceId != null && pendingStreamUtteranceIds.remove(utteranceId)) {
                if (!isError) {
                    streamAnyChunkSucceeded = true
                }
                if (isStreamFeedCompleted && pendingStreamUtteranceIds.isEmpty()) {
                    streamTerminalCb = if (!streamAnyChunkSucceeded && isError) {
                        streamOnError ?: streamOnAllDone
                    } else {
                        streamOnAllDone
                    }
                    resetStreamSessionLocked()
                }
            } else if (!isStreamSessionActive && (utteranceId == null || activeUtteranceId == null || utteranceId == activeUtteranceId)) {
                singleTerminalCb = if (isError) currentOnError else currentOnDone
                activeUtteranceId = null
                currentOnDone = null
                currentOnStart = null
                currentOnError = null
            }
        }

        streamTerminalCb?.invoke()
        singleTerminalCb?.invoke()
    }

    private fun resetStreamSessionLocked() {
        isStreamSessionActive = false
        isStreamFeedCompleted = false
        streamFirstChunkStarted = false
        streamAnyChunkSucceeded = false
        pendingStreamUtteranceIds.clear()
        streamOnFirstStart = null
        streamOnAllDone = null
        streamOnError = null
    }

    /**
     * Begins a streamed multi-sentence TTS session so sentences speak immediately in order
     * via `QUEUE_ADD` and `onAllDone` runs only after the final queued sentence completes.
     */
    fun beginStreamSession(
        onFirstStart: (() -> Unit)? = null,
        onAllDone: (() -> Unit)? = null,
        onError: (() -> Unit)? = null
    ): Long {
        synchronized(lock) {
            activeUtteranceId = null
            currentOnDone = null
            currentOnStart = null
            currentOnError = null

            streamSessionToken++
            isStreamSessionActive = true
            isStreamFeedCompleted = false
            streamFirstChunkStarted = false
            streamAnyChunkSucceeded = false
            streamSequenceCounter = 0
            pendingStreamUtteranceIds.clear()
            streamOnFirstStart = onFirstStart
            streamOnAllDone = onAllDone
            streamOnError = onError
            return streamSessionToken
        }
    }

    /**
     * Enqueues a completed sentence into the active stream session.
     * Sentence 0 uses `QUEUE_FLUSH` for instant playback; subsequent sentences use `QUEUE_ADD`.
     */
    fun enqueueStreamSentence(sessionToken: Long, sentence: String) {
        val clean = sentence.trim()
        if (clean.isEmpty()) return

        val engine = tts ?: return
        val utteranceId: String
        val queueMode: Int

        synchronized(lock) {
            if (!isStreamSessionActive || sessionToken != streamSessionToken) return
            if (!isReady) return

            val seq = streamSequenceCounter++
            utteranceId = "stream_${sessionToken}_$seq"
            queueMode = if (seq == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            pendingStreamUtteranceIds.add(utteranceId)
        }

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }

        val status = engine.speak(clean, queueMode, params, utteranceId)
        if (status != TextToSpeech.SUCCESS) {
            Log.w("VoiceSpeaker", "TTS stream enqueue returned error $status for $utteranceId")
            handleUtteranceTerminal(utteranceId = utteranceId, isError = true)
        }
    }

    /**
     * Marks the SSE text stream as finished. Invokes `onAllDone` immediately if all enqueued
     * sentences have already finished speaking.
     */
    fun finishStreamSession(sessionToken: Long) {
        var immediateDoneCb: (() -> Unit)? = null
        synchronized(lock) {
            if (!isStreamSessionActive || sessionToken != streamSessionToken) return
            isStreamFeedCompleted = true
            if (pendingStreamUtteranceIds.isEmpty()) {
                immediateDoneCb = streamOnAllDone
                resetStreamSessionLocked()
            }
        }
        immediateDoneCb?.invoke()
    }

    fun speak(
        text: String,
        utteranceId: String = "voice_gem_${System.currentTimeMillis()}",
        onStart: (() -> Unit)? = null,
        onDone: (() -> Unit)? = null,
        onError: (() -> Unit)? = null
    ) {
        if (!isReady || tts == null) {
            onError?.invoke()
            return
        }

        synchronized(lock) {
            streamSessionToken++
            resetStreamSessionLocked()
            activeUtteranceId = utteranceId
            currentOnStart = onStart
            currentOnDone = onDone
            currentOnError = onError
        }

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }

        val status = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId) ?: TextToSpeech.ERROR
        if (status != TextToSpeech.SUCCESS) {
            Log.w("VoiceSpeaker", "TTS speak returned error status $status for $utteranceId")
            var errCb: (() -> Unit)? = null
            synchronized(lock) {
                errCb = currentOnError
                activeUtteranceId = null
                currentOnDone = null
                currentOnStart = null
                currentOnError = null
            }
            errCb?.invoke()
        }
    }

    fun stop() {
        try {
            synchronized(lock) {
                streamSessionToken++
                resetStreamSessionLocked()
                activeUtteranceId = null
                currentOnDone = null
                currentOnStart = null
                currentOnError = null
            }
            tts?.stop()
        } catch (e: Exception) {
            Log.w("VoiceSpeaker", "Error stopping TTS", e)
        }
    }

    fun isSpeaking(): Boolean {
        return tts?.isSpeaking == true
    }

    fun shutdown() {
        try {
            synchronized(lock) {
                streamSessionToken++
                resetStreamSessionLocked()
            }
            tts?.stop()
            tts?.shutdown()
            tts = null
            isReady = false
        } catch (e: Exception) {
            Log.w("VoiceSpeaker", "Error shutting down TTS", e)
        }
    }

    companion object {
        private const val PREFS_NAME = "voicegem_voice_prefs"
        private const val KEY_VOICE_GENDER = "preferred_voice_gender"
    }
}
