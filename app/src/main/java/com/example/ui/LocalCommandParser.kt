package com.example.ui

import com.example.media.RadioStation
import com.example.voice.VoiceGenderPreference
import java.util.Locale

/**
 * 100% On-Device Natural Voice Command Parser.
 * Handles exit phrases, voice gender switches, notification digests, local Music folder playback,
 * and podcast/radio commands strictly locally without needing Gemini.
 */
object LocalCommandParser {

    private val exitPhrases = setOf(
        "exit", "quit", "stop", "bye", "goodbye", "end chat", "stop chat", "terminate",
        "close", "close app", "exit chat", "terminate chat", "stop talking", "good bye",
        "go to sleep", "sleep"
    )

    fun isExitCommand(normalized: String): Boolean {
        return exitPhrases.contains(normalized) ||
            normalized.startsWith("exit ") ||
            normalized.startsWith("quit ") ||
            normalized.startsWith("stop talking")
    }

    fun detectVoiceGenderCommand(normalized: String): VoiceGenderPreference? {
        val hasSwitchVerb = normalized.contains("switch") ||
            normalized.contains("change") ||
            normalized.contains("use") ||
            normalized.contains("set") ||
            normalized.contains("select")

        val isMaleTarget = normalized.contains("male voice") ||
            normalized.contains("man voice") ||
            normalized.contains("mans voice") ||
            normalized.contains("guy voice") ||
            normalized.contains("american male")

        val isFemaleTarget = normalized.contains("female voice") ||
            normalized.contains("woman voice") ||
            normalized.contains("womans voice") ||
            normalized.contains("lady voice") ||
            normalized.contains("american female")

        if (isFemaleTarget && (hasSwitchVerb || normalized == "female voice")) {
            return VoiceGenderPreference.FEMALE
        }
        if (isMaleTarget && (hasSwitchVerb || normalized == "male voice")) {
            return VoiceGenderPreference.MALE
        }
        return null
    }

    fun isMessageSummaryCommand(normalized: String): Boolean {
        val targetWords = listOf(
            "message", "messages", "notification", "notifications",
            "updates", "unread", "texts", "text messages", "emails", "inbox"
        )
        val actionWords = listOf(
            "read", "summarize", "summary", "check", "any", "what",
            "get", "my", "hear", "listen", "tell", "digest"
        )
        val exactShortcuts = setOf("messages", "unread", "notifications", "inbox", "read texts", "summarize messages")
        if (exactShortcuts.contains(normalized)) return true

        val hasTarget = targetWords.any { normalized.contains(it) }
        val hasAction = actionWords.any { normalized.contains(it) }
        return hasTarget && hasAction
    }

    fun isStopAudioCommand(normalized: String): Boolean {
        return normalized.contains("stop radio") ||
            normalized.contains("pause radio") ||
            normalized.contains("turn off radio") ||
            normalized.contains("stop podcast") ||
            normalized.contains("pause podcast") ||
            normalized.contains("turn off podcast") ||
            normalized.contains("stop music") ||
            normalized.contains("pause music") ||
            normalized.contains("turn off music") ||
            normalized.contains("stop audio")
    }

    fun isPlayLocalMusicCommand(normalized: String, hasConfiguredLocalMusic: Boolean = false): Boolean {
        val playPrefixes = listOf("play ", "listen to ", "put on ", "turn on ", "open ")
        val startsWithPlay = playPrefixes.any { normalized.startsWith(it) }
        if (!startsWithPlay && normalized != "local music" && normalized != "my music" && normalized != "music folder") {
            return false
        }
        val explicitLocalHints = listOf(
            "my music",
            "local music",
            "music folder",
            "my songs",
            "local songs",
            "local audio",
            "lossless music",
            "flac",
            "usb audio music"
        )
        if (explicitLocalHints.any { normalized.contains(it) }) return true

        // Plain "play music" / "play songs" routes to local Music folder if configured
        return hasConfiguredLocalMusic &&
            (normalized == "play music" || normalized == "play songs" || normalized == "listen to music")
    }

    private val genericAudioWords = setOf(
        "podcast", "podcasts", "stream", "radio", "news", "music",
        "audio", "custom", "daily", "world", "global", "slot", "wire"
    )

    fun matchPlayStationCommand(
        normalized: String,
        podcastSlots: List<RadioStation>,
        presets: List<RadioStation>
    ): RadioStation? {
        val playPrefixes = listOf("play ", "listen to ", "stream ", "put on ", "turn on ")
        val isPlayIntent = playPrefixes.any { normalized.startsWith(it) }
        if (!isPlayIntent) return null

        val explicitMatch = when {
            normalized.contains("npr") -> presets.firstOrNull { it.id == "npr_live" }
            normalized.contains("bbc") -> presets.firstOrNull { it.id == "bbc_world" }
            normalized.contains("jazz") -> presets.firstOrNull { it.id == "smooth_jazz" }
            normalized.contains("ambient") || normalized.contains("groove") -> presets.firstOrNull { it.id == "groove_salad" }
            normalized.contains("slot 1") || normalized.contains("podcast 1") || normalized.contains("first podcast") -> podcastSlots.getOrNull(0)
            normalized.contains("slot 2") || normalized.contains("podcast 2") || normalized.contains("second podcast") -> podcastSlots.getOrNull(1)
            normalized.contains("slot 3") || normalized.contains("podcast 3") || normalized.contains("third podcast") -> podcastSlots.getOrNull(2)
            normalized.contains("slot 4") || normalized.contains("podcast 4") || normalized.contains("fourth podcast") -> podcastSlots.getOrNull(3)
            normalized.contains("slot 5") || normalized.contains("podcast 5") || normalized.contains("fifth podcast") -> podcastSlots.getOrNull(4)
            normalized.contains("slot 6") || normalized.contains("podcast 6") || normalized.contains("sixth podcast") -> podcastSlots.getOrNull(5)
            normalized.contains("slot 7") || normalized.contains("podcast 7") || normalized.contains("seventh podcast") -> podcastSlots.getOrNull(6)
            normalized.contains("slot 8") || normalized.contains("podcast 8") || normalized.contains("eighth podcast") -> podcastSlots.getOrNull(7)
            else -> null
        }
        if (explicitMatch != null) return explicitMatch

        val customMatch = podcastSlots.firstOrNull { slot ->
            val words = slot.name.lowercase(Locale.US)
                .replace(Regex("""[^a-z0-9\s]"""), "")
                .split(" ")
                .filter { it.length >= 4 && !genericAudioWords.contains(it) }
            words.any { word -> normalized.contains(word) }
        }
        if (customMatch != null) return customMatch

        val isAudioKeyword = normalized.contains("radio") ||
            normalized.contains("news") ||
            normalized.contains("music") ||
            normalized.contains("podcast") ||
            normalized.contains("slot")
        if (!isAudioKeyword) return null

        return if (normalized.contains("podcast")) {
            podcastSlots.getOrNull(0)
        } else {
            presets.firstOrNull { it.id == "npr_live" }
        }
    }

    fun detectSeekDeltaMs(normalized: String): Long? {
        val forwardHints = listOf("skip forward", "fast forward", "jump forward", "forward 30", "ahead 30", "forward 15", "skip ahead")
        if (forwardHints.any { normalized.contains(it) }) {
            return if (normalized.contains("15")) 15_000L else 30_000L
        }
        val backHints = listOf("rewind", "skip back", "jump back", "go back 15", "back 15", "back 30")
        if (backHints.any { normalized.contains(it) }) {
            return if (normalized.contains("30")) -30_000L else -15_000L
        }
        return null
    }

    fun detectEpisodeNavCommand(normalized: String): Int? {
        return when {
            normalized == "next episode" ||
                normalized == "play next episode" ||
                normalized == "older episode" ||
                normalized == "next track" ||
                normalized == "play next track" ||
                normalized == "next song" ||
                normalized == "skip track" -> 1
            normalized == "previous episode" ||
                normalized == "play previous episode" ||
                normalized == "latest episode" ||
                normalized == "previous track" ||
                normalized == "play previous track" ||
                normalized == "previous song" -> -1
            else -> null
        }
    }

    /**
     * Returns:
     * - positive minutes (1..180) for timed sleep
     * - -1 for "end of episode"
     * - 0 for "cancel sleep timer"
     * - null if unrelated query
     */
    fun detectSleepTimerCommand(normalized: String): Int? {
        if (!normalized.contains("sleep") && !normalized.contains("stop audio in")) return null
        if (normalized.contains("cancel sleep") || normalized.contains("turn off sleep") || normalized.contains("stop sleep timer")) {
            return 0
        }
        if (normalized.contains("end of episode") || normalized.contains("after this episode") || normalized.contains("end of track")) {
            return -1
        }
        val match = Regex("""\b(\d{1,3})\s*(?:minute|minutes|min|mins)\b""").find(normalized)
        val mins = match?.groupValues?.getOrNull(1)?.toIntOrNull()
        return if (mins != null && mins in 1..180) mins else null
    }

    fun extractExplicitGoogleSearch(rawQuery: String): String? {
        val lower = rawQuery.trim().lowercase(Locale.US)
        val prefixes = listOf("google search for ", "google search ", "search google for ", "search google ")
        for (prefix in prefixes) {
            if (lower.startsWith(prefix)) {
                val remainder = rawQuery.trim().substring(prefix.length).trim()
                if (remainder.isNotBlank()) return remainder
            }
        }
        return null
    }
}
