package com.example.media

data class RadioStation(
    val id: String,
    val name: String,
    val genre: String,
    val streamUrl: String,
    val iconEmoji: String,
    val slotNumber: Int? = null,
    val isCustomizable: Boolean = false
)

data class PodcastEpisode(
    val title: String,
    val audioUrl: String,
    val pubDate: String = "",
    val durationMs: Long = 0L,
    val isLossless: Boolean = false,
    val formatLabel: String = ""
)

data class LocalAudioTrack(
    val id: String,
    val title: String,
    val artist: String,
    val uriString: String,
    val fileName: String,
    val extension: String,
    val formatLabel: String,
    val isLossless: Boolean,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L
) {
    fun toPodcastEpisode(): PodcastEpisode {
        val subtitle = if (artist.isNotBlank() && !artist.equals("Local Music", ignoreCase = true)) {
            "$artist • $formatLabel"
        } else {
            formatLabel
        }
        return PodcastEpisode(
            title = title,
            audioUrl = uriString,
            pubDate = subtitle,
            durationMs = durationMs,
            isLossless = isLossless,
            formatLabel = formatLabel
        )
    }
}

object DefaultRadioStations {
    const val LOCAL_MUSIC_STATION_ID = "local_music_folder"

    fun createLocalMusicStation(folderLabel: String = "Music Folder"): RadioStation = RadioStation(
        id = LOCAL_MUSIC_STATION_ID,
        name = "Local Music ($folderLabel)",
        genre = "On-Device Audio",
        streamUrl = "content://local-music",
        iconEmoji = "🎵",
        isCustomizable = false
    )

    // Permanent Built-in Presets (NPR, BBC, and Music Streams)
    val PRESET_STATIONS = listOf(
        RadioStation(
            id = "npr_live",
            name = "NPR News & Talk",
            genre = "Public Radio / News",
            streamUrl = "https://npr-ice.streamguys1.com/live.mp3",
            iconEmoji = "🎙️",
            isCustomizable = false
        ),
        RadioStation(
            id = "bbc_world",
            name = "BBC World Service",
            genre = "Global News / Talk",
            streamUrl = "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service",
            iconEmoji = "🌍",
            isCustomizable = false
        ),
        RadioStation(
            id = "smooth_jazz",
            name = "Classic Jazz 24/7",
            genre = "Smooth Jazz",
            streamUrl = "https://icecast.walmradio.com:8443/jazz",
            iconEmoji = "🎷",
            isCustomizable = false
        ),
        RadioStation(
            id = "groove_salad",
            name = "Groove Salad Ambient",
            genre = "Chill / Ambient",
            streamUrl = "https://ice.somafm.com/groovesalad-128-mp3",
            iconEmoji = "☕",
            isCustomizable = false
        )
    )

    // User's 8 Preferred Customizable Podcast Sources
    val DEFAULT_EIGHT_PODCASTS = listOf(
        RadioStation(
            id = "podcast_slot_1",
            name = "Daily News & Briefing",
            genre = "News / Politics",
            streamUrl = "https://npr-ice.streamguys1.com/live.mp3",
            iconEmoji = "📰",
            slotNumber = 1,
            isCustomizable = true
        ),
        RadioStation(
            id = "podcast_slot_2",
            name = "Global Perspectives & World",
            genre = "International / Culture",
            streamUrl = "https://stream.live.vc.bbcmedia.co.uk/bbc_world_service",
            iconEmoji = "🌐",
            slotNumber = 2,
            isCustomizable = true
        ),
        RadioStation(
            id = "podcast_slot_3",
            name = "Tech Wire & Innovation",
            genre = "Technology / AI",
            streamUrl = "https://ice.somafm.com/defcon-128-mp3",
            iconEmoji = "💻",
            slotNumber = 3,
            isCustomizable = true
        ),
        RadioStation(
            id = "podcast_slot_4",
            name = "Science & Nature Dispatch",
            genre = "Science / Discovery",
            streamUrl = "https://ice.somafm.com/missioncontrol-128-mp3",
            iconEmoji = "🔬",
            slotNumber = 4,
            isCustomizable = true
        ),
        RadioStation(
            id = "podcast_slot_5",
            name = "Business, Finance & Markets",
            genre = "Economics / Money",
            streamUrl = "https://icecast.walmradio.com:8443/jazz",
            iconEmoji = "📈",
            slotNumber = 5,
            isCustomizable = true
        ),
        RadioStation(
            id = "podcast_slot_6",
            name = "Up First from NPR",
            genre = "Daily News / Podcast RSS",
            streamUrl = "https://feeds.npr.org/510318/podcast.xml",
            iconEmoji = "🎧",
            slotNumber = 6,
            isCustomizable = true
        ),
        RadioStation(
            id = "podcast_slot_7",
            name = "Planet Money from NPR",
            genre = "Economics / Podcast RSS",
            streamUrl = "https://feeds.npr.org/510289/podcast.xml",
            iconEmoji = "💵",
            slotNumber = 7,
            isCustomizable = true
        ),
        RadioStation(
            id = "podcast_slot_8",
            name = "Short Wave from NPR",
            genre = "Science / Daily Podcast RSS",
            streamUrl = "https://feeds.npr.org/510351/podcast.xml",
            iconEmoji = "🧬",
            slotNumber = 8,
            isCustomizable = true
        )
    )

    val STATIONS = PRESET_STATIONS
}
