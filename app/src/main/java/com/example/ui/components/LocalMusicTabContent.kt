package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.media.DefaultRadioStations
import com.example.media.LocalAudioTrack
import com.example.media.RadioStation
import com.example.ui.theme.GemCardBorder
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GemDarkCard
import com.example.ui.theme.GemDarkSurface
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.TextSecondaryLight
import java.util.Locale

@Composable
fun LocalMusicTabContent(
    folderDisplayName: String,
    hasConfiguredFolder: Boolean,
    tracks: List<LocalAudioTrack>,
    isScanning: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    currentStation: RadioStation?,
    currentEpisodeIndex: Int,
    isUsbDacConnected: Boolean,
    usbPcmDetail: String?,
    onPickMusicFolder: () -> Unit,
    onRescanFolder: () -> Unit,
    onPlayTrackIndex: (Int) -> Unit
) {
    val isLocalStationActive = currentStation?.id == DefaultRadioStations.LOCAL_MUSIC_STATION_ID

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("local_music_tab_content"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Folder Banner & Controls
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = GemDarkCard),
            border = androidx.compose.foundation.BorderStroke(1.dp, GemCyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(GemCyan.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LibraryMusic,
                                contentDescription = null,
                                tint = GemCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (hasConfiguredFolder) "Folder: $folderDisplayName" else "Select Device Music Folder",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "MP3, M4A, AAC, OGG, OPUS, AMR, 3GP & Lossless FLAC/WAV",
                                fontSize = 10.sp,
                                color = TextSecondaryLight
                            )
                        }
                    }

                    if (hasConfiguredFolder) {
                        IconButton(
                            onClick = onRescanFolder,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("rescan_music_folder_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Rescan Music Folder",
                                tint = GemCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (isUsbDacConnected) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(GemEmerald.copy(alpha = 0.14f))
                            .border(1.dp, GemEmerald.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Usb,
                            contentDescription = null,
                            tint = GemEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "USB-C DAC Active${usbPcmDetail?.let { " • $it" } ?: ""} (Aux Lossless Ready)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GemEmerald
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPickMusicFolder,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GemCyan.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GemCyan),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("select_music_folder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = GemCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasConfiguredFolder) "Change Music Folder" else "Choose Music Folder",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GemCyan
                        )
                    }

                    if (tracks.isNotEmpty()) {
                        Button(
                            onClick = { onPlayTrackIndex(0) },
                            colors = ButtonDefaults.buttonColors(containerColor = GemCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("play_all_local_music_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Play All (${tracks.size})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    }
                }
            }
        }

        // Scanning / Empty / Track List
        when {
            isScanning -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = GemCyan,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "Scanning Music folder…",
                            fontSize = 12.sp,
                            color = TextSecondaryLight
                        )
                    }
                }
            }
            !hasConfiguredFolder -> {
                Text(
                    text = "Tap 'Choose Music Folder' above to grant one-time read access to your device Music folder without broad storage permissions.",
                    fontSize = 12.sp,
                    color = TextSecondaryLight,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }
            tracks.isEmpty() -> {
                Text(
                    text = "No supported audio files (.mp3, .m4a, .aac, .ogg, .opus, .flac, .wav, .amr, .3gp) found in \"$folderDisplayName\".",
                    fontSize = 12.sp,
                    color = TextSecondaryLight,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(tracks, key = { _, track -> track.id }) { idx, track ->
                        val isCurrentTrack = isLocalStationActive && currentEpisodeIndex == idx
                        LocalMusicTrackCard(
                            track = track,
                            isCurrent = isCurrentTrack,
                            isPlaying = isCurrentTrack && isPlaying,
                            isLoading = isCurrentTrack && isLoading,
                            onClick = { onPlayTrackIndex(idx) },
                            modifier = Modifier.testTag("local_music_track_$idx")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalMusicTrackCard(
    track: LocalAudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) GemCyan.copy(alpha = 0.12f) else GemDarkCard
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isCurrent) GemCyan else GemCardBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (track.isLossless) GemEmerald.copy(alpha = 0.22f)
                                else GemDarkSurface
                            )
                            .border(
                                1.dp,
                                if (track.isLossless) GemEmerald.copy(alpha = 0.65f) else GemCardBorder,
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (track.isLossless) "${track.extension.uppercase(Locale.US)} LOSSLESS" else track.extension.uppercase(Locale.US),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (track.isLossless) GemEmerald else TextSecondaryLight
                        )
                    }

                    Text(
                        text = track.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                val durationLabel = if (track.durationMs > 0L) {
                    val totalSec = track.durationMs / 1000L
                    String.format(Locale.US, " • %d:%02d", totalSec / 60L, totalSec % 60L)
                } else ""
                Text(
                    text = "${track.artist} • ${track.formatLabel}$durationLabel",
                    fontSize = 11.sp,
                    color = TextSecondaryLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = GemCyan,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause ${track.title}" else "Play ${track.title}",
                    tint = if (isCurrent) GemCyan else TextSecondaryLight,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
