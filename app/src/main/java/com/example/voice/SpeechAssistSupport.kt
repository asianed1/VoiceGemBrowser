package com.example.voice

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.min

/**
 * Persists opt-in Speech Assist preferences (off by default so everyday users
 * keep standard fast timings, while users with stuttering or post-stroke speech
 * get extended listening windows, extra cleanup, and gentler voice pacing).
 */
class SpeechAssistPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _speechAssistEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_SPEECH_ASSIST_ENABLED, false)
    )
    val speechAssistEnabled: StateFlow<Boolean> = _speechAssistEnabled.asStateFlow()

    fun setSpeechAssistEnabled(enabled: Boolean) {
        _speechAssistEnabled.value = enabled
        prefs.edit { putBoolean(KEY_SPEECH_ASSIST_ENABLED, enabled) }
    }

    companion object {
        private const val PREFS_NAME = "voicegem_speech_assist_prefs"
        private const val KEY_SPEECH_ASSIST_ENABLED = "speech_assist_enabled"
    }
}

/**
 * Pure-Kotlin speech transcript cleanup and multi-candidate command recovery.
 * Keeps standard user transcripts faithful while repairing stutters, filler pauses,
 * and close phonetic slips cleanly.
 */
object SpeechTranscriptProcessor {

    private val fillerWords = setOf("uh", "uhh", "uhhh", "um", "umm", "ummm", "er", "erm", "hmm", "hmmm")

    private val preservedRepeatableTokens = setOf(
        "zero", "oh", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine"
    )

    private val knownHyphenatedWords = setOf(
        "e-mail", "t-shirt", "check-in", "co-worker", "re-enter", "x-ray", "u-turn", "wi-fi"
    )

    private val speechAssistVerbCorrections = mapOf(
        "reed" to "read",
        "reid" to "read",
        "shend" to "send",
        "sendd" to "send",
        "riply" to "reply",
        "replie" to "reply",
        "kansel" to "cancel",
        "cansel" to "cancel",
        "edid" to "edit",
        "editt" to "edit",
        "foward" to "forward",
        "forwad" to "forward",
        "paws" to "pause",
        "stahp" to "stop",
        "summery" to "summary",
        "sumarize" to "summarize"
    )

    private val fuzzyConfirmMap = mapOf(
        "send" to listOf("send", "shend", "sent", "yesh", "yes"),
        "edit" to listOf("edit", "edid", "editt", "rewrite", "rewite"),
        "cancel" to listOf("cancel", "kansel", "cansel", "discard")
    )

    /**
     * Cleans hesitation fillers ("uh", "um"), hyphenated stutter fragments ("s-send" -> "send"),
     * and accidental word stutters ("to to" -> "to") without touching numbers or spelled single letters.
     */
    fun cleanDisfluencies(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""

        val rawTokens = trimmed.split(Regex("""\s+""")).filter { it.isNotBlank() }
        val repairedTokens = mutableListOf<String>()

        for (token in rawTokens) {
            val lower = token.lowercase(Locale.US)

            // Repair hyphenated stutter fragments such as "s-send" or "m-m-message"
            val fixedHyphen = repairHyphenatedStutter(token)
            val fixedLower = fixedHyphen.lowercase(Locale.US)
            val strippedPunct = fixedLower.replace(Regex("""^[^a-z0-9]+|[^a-z0-9]+$"""), "")

            if (strippedPunct in fillerWords) {
                continue
            }

            // Collapse accidental repeated words ("send send", "to to"),
            // while preserving single spelled letters ("d d") and spoken digits ("five five five")
            val previousToken = repairedTokens.lastOrNull()
            if (previousToken != null) {
                val prevStripped = previousToken.lowercase(Locale.US)
                    .replace(Regex("""^[^a-z0-9]+|[^a-z0-9]+$"""), "")
                val isSingleLetter = strippedPunct.length == 1 && strippedPunct[0].isLetter()
                val isDigitToken = strippedPunct.all { it.isDigit() } || strippedPunct in preservedRepeatableTokens
                if (strippedPunct.isNotEmpty() &&
                    strippedPunct == prevStripped &&
                    !isSingleLetter &&
                    !isDigitToken &&
                    lower == fixedLower // keep explicit punctuation differences untouched if needed
                ) {
                    continue
                }
            }

            repairedTokens.add(fixedHyphen)
        }

        return repairedTokens.joinToString(" ").trim()
    }

    private fun repairHyphenatedStutter(token: String): String {
        val lower = token.lowercase(Locale.US)
        if (!lower.contains("-") || lower in knownHyphenatedWords) return token

        val parts = token.split("-")
        if (parts.size < 2) return token

        val lastPart = parts.last()
        val lastClean = lastPart.lowercase(Locale.US).filter { it.isLetter() }
        if (lastClean.length < 2) return token

        val leadingParts = parts.dropLast(1)
        val isRepeatedPrefixStutter = leadingParts.all { prefix ->
            val pClean = prefix.lowercase(Locale.US).filter { it.isLetter() }
            pClean.isNotEmpty() && pClean.length <= 2 && lastClean.startsWith(pClean.first())
        }
        return if (isRepeatedPrefixStutter) lastPart else token
    }

    /**
     * Picks the clearest transcript across Android's SpeechRecognizer top-N candidates.
     * Candidate #1 is returned immediately if it already matches a local command or when
     * no alternative candidate resolves a recognized local command.
     */
    fun selectBestTranscriptCandidate(
        candidates: List<String>,
        speechAssistEnabled: Boolean,
        commandMatcher: (String) -> Boolean
    ): String {
        val cleanedCandidates = candidates
            .map { cleanDisfluencies(it) }
            .filter { it.isNotBlank() }

        if (cleanedCandidates.isEmpty()) return ""
        val primary = cleanedCandidates.first()

        // In opt-in Speech Assist mode, normalize known dysarthria command verbs first when it resolves a command
        if (speechAssistEnabled) {
            val correctedPrimary = applySpeechAssistCommandRecovery(primary)
            if (correctedPrimary != primary && commandMatcher(correctedPrimary)) {
                return correctedPrimary
            }
        }

        if (commandMatcher(primary)) return primary

        // Check alternative STT hypotheses (#2, #3) to catch minor pronunciation slips cleanly
        for (alt in cleanedCandidates.drop(1)) {
            if (commandMatcher(alt)) {
                return alt
            }
        }

        return primary
    }

    fun applySpeechAssistCommandRecovery(text: String): String {
        val tokens = text.trim().split(Regex("""\s+""")).toMutableList()
        if (tokens.isEmpty()) return text

        var changed = false
        val limit = min(tokens.size, 3)
        for (i in 0 until limit) {
            val raw = tokens[i]
            val lower = raw.lowercase(Locale.US).replace(Regex("""[^a-z]"""), "")
            val replacement = speechAssistVerbCorrections[lower]
            if (replacement != null) {
                tokens[i] = replacement
                changed = true
            }
        }
        return if (changed) tokens.joinToString(" ") else text
    }

    /**
     * Normalizes short confirmation words in Speech Assist mode when a user has mild dysarthria.
     */
    fun normalizeConfirmationInput(normalized: String, speechAssistEnabled: Boolean): String {
        if (!speechAssistEnabled) return normalized
        val clean = normalized.trim().lowercase(Locale.US)
        if (clean.isEmpty() || clean.contains(" ")) return clean

        for ((canonical, variants) in fuzzyConfirmMap) {
            if (clean in variants) return canonical
        }
        // Edit distance <= 1 for clear single-word confirmation commands
        val canonicalTargets = listOf("send", "edit", "cancel")
        for (target in canonicalTargets) {
            if (levenshteinDistance(clean, target) <= 1) {
                return target
            }
        }
        return clean
    }

    internal fun levenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = i - 1
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[j] = min(min(dp[j] + 1, dp[j - 1] + 1), prev + cost)
                prev = temp
            }
        }
        return dp[b.length]
    }
}
