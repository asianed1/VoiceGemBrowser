package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import android.app.Activity
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.ui.components.AccountSubscriptionSheet
import com.example.ui.components.AudioSettingsDialog
import com.example.ui.components.CarStereoAudioSheet
import com.example.ui.components.ConversationHistorySheet
import com.example.ui.components.GoogleAuthOnboardingDialog
import com.example.ui.components.MessagesSummarySheet
import com.example.ui.components.QuickContactsSheet
import com.example.ui.components.RadioStationsSheet
import com.example.ui.components.TextInputFallbackDialog
import com.example.ui.components.VoiceComposeCard
import com.example.ui.theme.GemCardBorder
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GemDarkCard
import com.example.ui.theme.GemDarkSurface
import com.example.ui.theme.GemDeepNavy
import com.example.ui.theme.GemElectricBlue
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.GemRose
import com.example.ui.theme.GemViolet
import com.example.ui.theme.TextSecondaryLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceGemScreen(
    viewModel: VoiceGemViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val state by viewModel.assistantState.collectAsState()
    val rmsLevel by viewModel.rmsLevel.collectAsState()
    val liveTranscript by viewModel.liveTranscript.collectAsState()
    val currentQuestion by viewModel.currentQuestion.collectAsState()
    val spokenAnswer by viewModel.spokenAnswer.collectAsState()
    val history by viewModel.conversationHistory.collectAsState()
    val speechRate by viewModel.speechRate.collectAsState()
    val pitch by viewModel.pitch.collectAsState()
    val speechAssistEnabled by viewModel.speechAssistEnabled.collectAsState()
    val hasMicPermission by viewModel.hasMicPermission.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val showOnboarding by viewModel.showOnboarding.collectAsState()
    val isRadioPlaying by viewModel.isRadioPlaying.collectAsState()
    val isRadioLoading by viewModel.isRadioLoading.collectAsState()
    val currentRadioStation by viewModel.currentRadioStation.collectAsState()
    val isRadioDucked by viewModel.isRadioDucked.collectAsState()
    val radioStatusDetail by viewModel.radioStatusDetail.collectAsState()
    val preferredPodcasts by viewModel.preferredPodcasts.collectAsState()
    val podcastEpisodes by viewModel.podcastEpisodes.collectAsState()
    val currentEpisodeIndex by viewModel.currentEpisodeIndex.collectAsState()
    val currentEpisodeTitle by viewModel.currentEpisodeTitle.collectAsState()
    val currentPositionMs by viewModel.currentPositionMs.collectAsState()
    val durationMs by viewModel.durationMs.collectAsState()
    val sleepTimerRemainingSec by viewModel.sleepTimerRemainingSec.collectAsState()
    val sleepAtEndOfEpisode by viewModel.sleepAtEndOfEpisode.collectAsState()
    val unreadMessagesCount by viewModel.unreadMessagesCount.collectAsState()
    val capturedMessages by viewModel.capturedMessages.collectAsState()
    val filteredMessages by viewModel.filteredMessages.collectAsState()
    val spamFilterEnabled by viewModel.spamFilterEnabled.collectAsState()
    val mutedSenders by viewModel.mutedSenders.collectAsState()
    val notificationAccessGranted by viewModel.notificationAccessGranted.collectAsState()
    val isNotificationListenerConnected by viewModel.isNotificationListenerConnected.collectAsState()
    val notificationListenerNote by viewModel.notificationListenerNote.collectAsState()
    val carAudioStatus by viewModel.carAudioStatus.collectAsState()
    val voiceGender by viewModel.voiceGender.collectAsState()
    val pendingGoogleSearchQuery by viewModel.pendingGoogleSearchQuery.collectAsState()
    val messagingDraft by viewModel.messagingDraft.collectAsState()
    val quickContacts by viewModel.quickContacts.collectAsState()
    val localMusicFolderName by viewModel.localMusicFolderName.collectAsState()
    val localMusicFolderUri by viewModel.localMusicFolderUri.collectAsState()
    val localMusicTracks by viewModel.localMusicTracks.collectAsState()
    val isLocalMusicScanning by viewModel.isLocalMusicScanning.collectAsState()

    var showHistorySheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showTextInputDialog by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showRadioSheet by remember { mutableStateOf(false) }
    var showMessagesSheet by remember { mutableStateOf(false) }
    var showQuickContactsSheet by remember { mutableStateOf(false) }
    var showCarAudioSheet by remember { mutableStateOf(false) }

    // Audio recording permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.onPermissionResult(isGranted)
    }

    // Android 13+ playback notification permission launcher (requested politely when starting radio/podcast)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    // Zero-permission SAF folder picker pre-targeted at the user's Music directory
    val musicFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { selectedTreeUri ->
        if (selectedTreeUri != null) {
            viewModel.onMusicFolderPicked(selectedTreeUri)
        }
    }

    fun ensurePlaybackNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshNotificationListenerStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        val currentPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        viewModel.onPermissionResult(currentPermission)
        if (!currentPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.dp, GemCyan.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = com.example.R.drawable.vgb_launcher_asset),
                                contentDescription = "VoiceGemBrowser Logo",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "VoiceGem",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(GemCyan.copy(alpha = 0.16f))
                                        .border(1.dp, GemCyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                        .semantics(mergeDescendants = true) {}
                                        .testTag("app_version_badge")
                                ) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GemCyan,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Text(
                                text = "Voice-First Browser",
                                fontSize = 11.sp,
                                color = GemCyan.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    // Gemini API Key & Account settings pill
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (userProfile.hasCustomApiKey) GemEmerald.copy(alpha = 0.15f) else GemDarkCard)
                            .border(
                                1.dp,
                                if (userProfile.hasCustomApiKey) GemEmerald.copy(alpha = 0.6f) else GemCardBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showAccountSheet = true
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("account_limit_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Key,
                                contentDescription = "Gemini API Settings",
                                tint = if (userProfile.hasCustomApiKey) GemEmerald else GemCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (userProfile.hasCustomApiKey) "Custom API" else "Gemini API",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (userProfile.hasCustomApiKey) GemEmerald else Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    // History sheet button (only secondary icon kept in TopBar)
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showHistorySheet = true
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Conversation History",
                            tint = if (history.isNotEmpty()) GemCyan else TextSecondaryLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = GemDeepNavy
                )
            )
        },
        containerColor = GemDeepNavy,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            val isCompactHeight = maxHeight < 560.dp
            val tileHeight = if (isCompactHeight) 60.dp else 80.dp
            val controlHeight = if (isCompactHeight) 64.dp else 84.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Flexible Middle Zone: Spoken Answer card moved up with generous height (scrolls cleanly when banners/cards/compact screen appear)
                val activeDraft = messagingDraft
                val activeGoogleQuery = pendingGoogleSearchQuery
                val hasSecondaryCards = activeDraft != null || !activeGoogleQuery.isNullOrBlank()
                val shouldScrollMiddle = hasSecondaryCards ||
                    isCompactHeight ||
                    !hasMicPermission ||
                    currentRadioStation != null ||
                    unreadMessagesCount > 0

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .let { if (shouldScrollMiddle) it.verticalScroll(rememberScrollState()) else it },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Permission request banner if microphone access is needed
                    if (!hasMicPermission) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = GemDarkCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GemRose.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (isCompactHeight) 6.dp else 12.dp)
                                .testTag("permission_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(if (isCompactHeight) 10.dp else 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = GemRose,
                                        modifier = Modifier.size(if (isCompactHeight) 22.dp else 28.dp)
                                    )
                                    Text(
                                        text = "Microphone Access Required",
                                        fontSize = if (isCompactHeight) 14.sp else 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isCompactHeight) {
                                        "Allow microphone access to speak queries."
                                    } else {
                                        "VoiceGem is a 100% voice-first spoken browser. Please allow microphone access to speak your queries."
                                    },
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    color = TextSecondaryLight
                                )
                                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 10.dp))
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GemRose),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("grant_permission_button")
                                ) {
                                    Text("Enable Voice Microphone", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Compact State Pill Badge only (no extra status prompt text below it)
                    StateIndicatorBadge(
                        state = state,
                        speechAssistEnabled = speechAssistEnabled
                    )

            // Car Stereo Connected Pill
            if (carAudioStatus.isConnected) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(GemEmerald.copy(alpha = 0.12f))
                        .border(1.dp, GemEmerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable { showCarAudioSheet = true }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("car_stereo_status_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = null,
                        tint = GemEmerald,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Car Audio: ${carAudioStatus.deviceName}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GemEmerald
                    )
                }
            }

            // Active Radio Stream Mini Pill
            if (currentRadioStation != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = GemDarkCard),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isRadioDucked) GemViolet.copy(alpha = 0.8f) else GemCyan.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showRadioSheet = true }
                        .testTag("active_radio_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Radio,
                                contentDescription = null,
                                tint = if (isRadioDucked) GemViolet else GemCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = currentRadioStation?.name ?: "Public Radio",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        !radioStatusDetail.isNullOrBlank() -> radioStatusDetail!!
                                        isRadioDucked -> "Voice Priority: Ducked to 15%"
                                        isRadioLoading -> "Buffering stream…"
                                        !currentEpisodeTitle.isNullOrBlank() -> currentEpisodeTitle!!
                                        sleepTimerRemainingSec != null -> {
                                            val mins = (sleepTimerRemainingSec ?: 0) / 60
                                            "Streaming • Sleep ${mins}m"
                                        }
                                        isRadioPlaying -> "Live Stream (100% Vol)"
                                        else -> "Paused — tap ▶ to resume"
                                    },
                                    fontSize = 11.sp,
                                    color = if (isRadioDucked) GemViolet else GemCyan.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (podcastEpisodes.size > 1) {
                                val canGoPrevious = currentEpisodeIndex > 0
                                val canGoNext = currentEpisodeIndex + 1 < podcastEpisodes.size
                                IconButton(
                                    onClick = { viewModel.previousPodcastEpisode() },
                                    enabled = canGoPrevious,
                                    modifier = Modifier.size(34.dp).testTag("radio_banner_previous")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipPrevious,
                                        contentDescription = "Previous track",
                                        tint = if (canGoPrevious) Color.White else TextSecondaryLight.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.toggleRadioPlayPause() },
                                modifier = Modifier.size(34.dp).testTag("radio_banner_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isRadioPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isRadioPlaying) "Pause" else "Play",
                                    tint = GemCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (podcastEpisodes.size > 1) {
                                val canGoNext = currentEpisodeIndex + 1 < podcastEpisodes.size
                                IconButton(
                                    onClick = { viewModel.nextPodcastEpisode() },
                                    enabled = canGoNext,
                                    modifier = Modifier.size(34.dp).testTag("radio_banner_next")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = "Next track",
                                        tint = if (canGoNext) Color.White else TextSecondaryLight.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.stopRadio() },
                                modifier = Modifier.size(34.dp).testTag("radio_banner_stop")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = "Stop Radio",
                                    tint = GemRose,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Unread Messages Spoken Summary Banner
            if (unreadMessagesCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = GemDarkCard),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GemRose.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showMessagesSheet = true }
                        .testTag("unread_messages_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = GemRose,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "$unreadMessagesCount New Message${if (unreadMessagesCount > 1) "s" else ""}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "WhatsApp / Gmail / SMS waiting",
                                    fontSize = 11.sp,
                                    color = GemRose.copy(alpha = 0.9f)
                                )
                            }
                        }
                        Button(
                            onClick = { viewModel.summarizeIncomingMessages() },
                            colors = ButtonDefaults.buttonColors(containerColor = GemRose.copy(alpha = 0.25f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GemRose),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("banner_speak_summary_button")
                        ) {
                            Text("Hear Summary", color = GemRose, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Expanded Spoken Answer / Waiting Waveform Card moved high up into center zone
            VoiceConversationHUD(
                state = state,
                rmsLevel = rmsLevel,
                liveTranscript = liveTranscript,
                currentQuestion = currentQuestion,
                spokenAnswer = spokenAnswer,
                speechAssistEnabled = speechAssistEnabled,
                onFinishListening = { viewModel.finishListeningEarly() },
                onInterrupt = { viewModel.interruptSpeech() },
                onReplay = {
                    if (spokenAnswer.isNotBlank()) {
                        viewModel.speakTextDirectly(spokenAnswer)
                    }
                },
                minHeight = if (isCompactHeight) 96.dp else 160.dp,
                enableInternalScroll = !shouldScrollMiddle,
                modifier = if (shouldScrollMiddle) {
                    Modifier.fillMaxWidth()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                }
            )

            // Active Zero-Gemini Spoken Reply / New Message Compose Draft Card
            if (activeDraft != null) {
                Spacer(modifier = Modifier.height(10.dp))
                VoiceComposeCard(
                    draft = activeDraft,
                    quickContacts = quickContacts,
                    isListening = state == AssistantState.LISTENING,
                    onChannelSelected = { viewModel.updateMessagingDraftChannel(it) },
                    onRecipientChanged = { name, phone, email ->
                        viewModel.updateMessagingDraftRecipient(name, phone, email)
                    },
                    onQuickContactSelected = { viewModel.selectQuickContactForDraft(it) },
                    onBodyChanged = { viewModel.updateMessagingDraftBody(it) },
                    onDictateClick = { viewModel.dictateMessagingDraftBody() },
                    onSendClick = { viewModel.confirmAndSendDraft(context) },
                    onCancelClick = { viewModel.cancelMessagingDraft() }
                )
            }

            // Approach B: Explicit Exit Warning Card before opening visual Google Search
            if (!activeGoogleQuery.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = GemDarkCard),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GemCyan.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_search_warning_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Open Visual Google Search?",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Warning: Employing Google Search will exit VoiceGemBrowser and display visual text results in the Google/Chrome app.",
                            fontSize = 12.sp,
                            color = TextSecondaryLight,
                            lineHeight = 16.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.openPendingGoogleSearch(context) },
                                colors = ButtonDefaults.buttonColors(containerColor = GemCyan),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("open_google_search_button")
                            ) {
                                Text(
                                    text = "Open Google Search",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = { viewModel.dismissPendingGoogleSearch() },
                                border = androidx.compose.foundation.BorderStroke(1.dp, GemCardBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dismiss_google_search_button")
                            ) {
                                Text(
                                    text = "Stay Here",
                                    color = Color.White,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            } // End scrollable Hero Zone

            // Lower Cockpit Thumb Zone: 2 Fixed-Position Tactile Decks (Never Shift!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(top = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Deck 1: 4 Large Equal Feature Tiles (Messages, Radio, Car BT, Settings)
                CockpitFeatureTilesRow(
                    unreadMessagesCount = unreadMessagesCount,
                    isRadioActive = isRadioPlaying || isRadioLoading,
                    isCarConnected = carAudioStatus.isConnected,
                    tileHeight = tileHeight,
                    onOpenMessages = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showMessagesSheet = true
                    },
                    onOpenRadio = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showRadioSheet = true
                    },
                    onOpenCarAudio = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showCarAudioSheet = true
                    },
                    onOpenSettings = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showSettingsDialog = true
                    }
                )

                // Deck 2: Anchored Clean 3-Button Action & Hang-Up Dock (Type | Mic | End)
                BottomControlsBar(
                    state = state,
                    controlHeight = controlHeight,
                    onOpenKeyboard = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showTextInputDialog = true
                    },
                    onEndChat = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.endChat(spokenFarewell = true)
                    },
                    onMainActionClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.onMicToggleClicked()
                    }
                )
            }
        }
        }
    }

    // Modal Sheets and Dialogs
    if (showHistorySheet) {
        ConversationHistorySheet(
            messages = history,
            onDismiss = { showHistorySheet = false },
            onSpeakMessage = { text -> viewModel.speakTextDirectly(text) },
            onClearHistory = { viewModel.clearHistory() }
        )
    }

    if (showSettingsDialog) {
        AudioSettingsDialog(
            voiceGender = voiceGender,
            onVoiceGenderChange = { viewModel.setVoiceGender(it, speakConfirmation = false) },
            speechRate = speechRate,
            onSpeechRateChange = { viewModel.setSpeechRate(it) },
            pitch = pitch,
            onPitchChange = { viewModel.setPitch(it) },
            speechAssistEnabled = speechAssistEnabled,
            onSpeechAssistChange = { viewModel.setSpeechAssistEnabled(it) },
            onTestVoice = { viewModel.testVoice() },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showTextInputDialog) {
        TextInputFallbackDialog(
            onDismiss = { showTextInputDialog = false },
            onSubmit = { query ->
                showTextInputDialog = false
                viewModel.processUserQuestion(query)
            }
        )
    }

    if (showOnboarding) {
        GoogleAuthOnboardingDialog(
            onSignInWithGoogle = { viewModel.signInWithGoogle(context) },
            onContinueAsGuest = { viewModel.dismissOnboarding() }
        )
    }

    if (showAccountSheet) {
        AccountSubscriptionSheet(
            profile = userProfile,
            onDismiss = { showAccountSheet = false },
            onToggleSubscriber = { viewModel.setSubscriber(it) },
            onSignOut = {
                viewModel.signOut()
                showAccountSheet = false
            },
            onSaveCustomApiKey = { viewModel.saveCustomApiKey(it) }
        )
    }

    if (showRadioSheet) {
        RadioStationsSheet(
            isPlaying = isRadioPlaying,
            isLoading = isRadioLoading,
            currentStation = currentRadioStation,
            isDucked = isRadioDucked,
            preferredPodcasts = preferredPodcasts,
            episodes = podcastEpisodes,
            currentEpisodeIndex = currentEpisodeIndex,
            currentPositionMs = currentPositionMs,
            durationMs = durationMs,
            sleepTimerRemainingSec = sleepTimerRemainingSec,
            sleepAtEndOfEpisode = sleepAtEndOfEpisode,
            localMusicFolderName = localMusicFolderName,
            hasLocalMusicFolder = !localMusicFolderUri.isNullOrBlank(),
            localMusicTracks = localMusicTracks,
            isLocalMusicScanning = isLocalMusicScanning,
            isUsbDacConnected = carAudioStatus.isUsbDacConnected,
            usbPcmDetail = carAudioStatus.usbPcmDetail,
            onSelectStation = { station ->
                ensurePlaybackNotificationPermission()
                viewModel.playRadioStation(station)
            },
            onSelectEpisode = { idx ->
                ensurePlaybackNotificationPermission()
                viewModel.selectPodcastEpisode(idx)
            },
            onTogglePlayPause = {
                ensurePlaybackNotificationPermission()
                viewModel.toggleRadioPlayPause()
            },
            onPreviousTrack = {
                ensurePlaybackNotificationPermission()
                viewModel.previousPodcastEpisode()
            },
            onNextTrack = {
                ensurePlaybackNotificationPermission()
                viewModel.nextPodcastEpisode()
            },
            onSeekTo = { targetMs -> viewModel.seekRadioTo(targetMs) },
            onSetSleepTimerMinutes = { mins -> viewModel.setSleepTimerMinutes(mins) },
            onSetSleepAtEndOfEpisode = { viewModel.setSleepAtEndOfEpisode() },
            onCancelSleepTimer = { viewModel.cancelSleepTimer() },
            onStopRadio = { viewModel.stopRadio() },
            onUpdatePodcastSlot = { slotNum, name, genre, url, emoji ->
                viewModel.updatePodcastSlot(slotNum, name, genre, url, emoji)
            },
            onResetPodcastSlot = { slotNum ->
                viewModel.resetPodcastSlot(slotNum)
            },
            onPickLocalMusicFolder = {
                musicFolderPickerLauncher.launch(com.example.media.LocalMusicRepository.MUSIC_FOLDER_INITIAL_URI)
            },
            onRescanLocalMusicFolder = {
                viewModel.rescanLocalMusicFolder()
            },
            onPlayLocalMusicTrack = { trackIdx ->
                ensurePlaybackNotificationPermission()
                viewModel.playLocalMusicTrack(trackIdx)
            },
            onDismiss = { showRadioSheet = false }
        )
    }

    if (showMessagesSheet) {
        MessagesSummarySheet(
            messages = capturedMessages,
            filteredMessages = filteredMessages,
            spamFilterEnabled = spamFilterEnabled,
            mutedSenders = mutedSenders,
            quickContactsCount = quickContacts.size,
            notificationAccessGranted = notificationAccessGranted,
            isListenerConnected = isNotificationListenerConnected,
            listenerStatusNote = notificationListenerNote,
            onReconnectListener = { viewModel.reconnectNotificationListener(context) },
            onSummarizeAndSpeak = {
                showMessagesSheet = false
                viewModel.summarizeIncomingMessages()
            },
            onClearMessages = { viewModel.clearCapturedMessages() },
            onMuteSender = { sender -> viewModel.muteMessageSender(sender) },
            onUnmuteSender = { sender -> viewModel.unmuteMessageSender(sender) },
            onToggleSpamFilter = { enabled -> viewModel.setSpamFilterEnabled(enabled) },
            onRestoreFilteredMessage = { id -> viewModel.restoreFilteredMessage(id) },
            onClearFilteredMessages = { viewModel.clearFilteredMessages() },
            onStartVoiceReply = { msg ->
                showMessagesSheet = false
                viewModel.startVoiceReplyForMessage(msg)
            },
            onComposeNewMessage = {
                showMessagesSheet = false
                viewModel.startNewMessageCompose()
            },
            onOpenQuickContacts = {
                showMessagesSheet = false
                showQuickContactsSheet = true
            },
            onDismiss = { showMessagesSheet = false }
        )
    }

    if (showQuickContactsSheet) {
        QuickContactsSheet(
            contacts = quickContacts,
            onAddContact = { viewModel.addQuickContact(it) },
            onDeleteContact = { viewModel.deleteQuickContact(it) },
            onComposeToContact = { contact ->
                showQuickContactsSheet = false
                viewModel.startNewMessageCompose(prefillContact = contact)
            },
            onDismiss = { showQuickContactsSheet = false }
        )
    }

    if (showCarAudioSheet) {
        CarStereoAudioSheet(
            status = carAudioStatus,
            onSetRoutingMode = { mode -> viewModel.setCarAudioRoutingMode(mode) },
            onToggleAutoPause = { enabled -> viewModel.setAutoPauseOnDisconnect(enabled) },
            onTestAudio = { viewModel.testCarStereoAudio() },
            onDismiss = { showCarAudioSheet = false }
        )
    }
}

@Composable
private fun StateIndicatorBadge(
    state: AssistantState,
    speechAssistEnabled: Boolean
) {
    val (badgeBg, dotColor, label) = when (state) {
        AssistantState.LISTENING -> Triple(GemEmerald.copy(alpha = 0.16f), GemEmerald, "Listening")
        AssistantState.PROCESSING -> Triple(GemCyan.copy(alpha = 0.15f), GemCyan, "Thinking")
        AssistantState.SPEAKING -> Triple(GemViolet.copy(alpha = 0.15f), GemViolet, "Speaking")
        AssistantState.IDLE -> Triple(GemDarkCard, GemCyan.copy(alpha = 0.7f), "Ready")
        AssistantState.ERROR -> Triple(GemRose.copy(alpha = 0.15f), GemRose, "Alert")
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(badgeBg)
                .border(1.dp, dotColor.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .testTag("state_indicator_badge"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = dotColor
                )
            }
        }

        if (speechAssistEnabled) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(GemEmerald.copy(alpha = 0.12f))
                    .border(1.dp, GemEmerald.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("speech_assist_active_pill"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SPEECH ASSIST",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = GemEmerald
                )
            }
        }
    }
}

@Composable
private fun LiveAudioWaveform(
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "waveform_motion")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveform_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .testTag("listening_waveform")
    ) {
        val barCount = 29
        val spacing = 4.dp.toPx()
        val totalSpacing = spacing * (barCount - 1)
        val barWidth = ((size.width - totalSpacing) / barCount).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f
        val maxBarHalf = (size.height * 0.44f).coerceAtLeast(6.dp.toPx())
        val voiceGain = (0.24f + rmsLevel * 0.76f).coerceIn(0.24f, 1.0f)

        for (i in 0 until barCount) {
            val distanceFromCenter = kotlin.math.abs(i - barCount / 2f) / (barCount / 2f)
            val envelope = (1f - distanceFromCenter * 0.68f).coerceIn(0.2f, 1f)
            val wave = (kotlin.math.sin(phase + i * 0.55f) * 0.5f + 0.5f)
            val barHalfHeight = (3.dp.toPx() + maxBarHalf * envelope * wave * voiceGain)
            val x = i * (barWidth + spacing)
            val alpha = (0.35f + 0.65f * envelope).coerceIn(0.3f, 1f)

            drawRoundRect(
                color = GemEmerald.copy(alpha = alpha),
                topLeft = Offset(x, centerY - barHalfHeight),
                size = Size(barWidth, barHalfHeight * 2f),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
internal fun VoiceConversationHUD(
    state: AssistantState,
    rmsLevel: Float,
    liveTranscript: String,
    currentQuestion: String,
    spokenAnswer: String,
    speechAssistEnabled: Boolean,
    onFinishListening: () -> Unit,
    onInterrupt: () -> Unit,
    onReplay: () -> Unit,
    minHeight: Dp = 150.dp,
    enableInternalScroll: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isListening = state == AssistantState.LISTENING
    val cardBorderColor = if (isListening) GemEmerald.copy(alpha = 0.65f) else GemCardBorder

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = GemDarkSurface),
        border = androidx.compose.foundation.BorderStroke(1.2.dp, cardBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .shadow(16.dp, RoundedCornerShape(22.dp), spotColor = Color.Black)
            .testTag("conversation_hud_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (enableInternalScroll) it.verticalScroll(rememberScrollState()) else it }
                .padding(16.dp)
        ) {
            if (isListening) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(GemEmerald)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Waiting",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = GemEmerald,
                            modifier = Modifier.testTag("waiting_listening_label")
                        )
                    }

                    if (speechAssistEnabled) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(GemEmerald.copy(alpha = 0.22f))
                                .border(1.dp, GemEmerald, RoundedCornerShape(10.dp))
                                .clickable { onFinishListening() }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("finish_speaking_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Done Speaking",
                                    tint = GemEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Done",
                                    color = GemEmerald,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                LiveAudioWaveform(rmsLevel = rmsLevel)

                if (liveTranscript.isNotBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = liveTranscript,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White,
                        lineHeight = 22.sp
                    )
                }
            } else {
                // Mic is OFF: show previous Q&A screen if available, otherwise remain cleanly blank
                if (currentQuestion.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = GemCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Your Question:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GemCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentQuestion,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White,
                        lineHeight = 22.sp
                    )
                    if (spokenAnswer.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                if (spokenAnswer.isNotBlank()) {
                    if (currentQuestion.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(GemCardBorder.copy(alpha = 0.5f))
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = GemViolet,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Spoken Answer:",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GemViolet
                            )
                        }

                        if (state == AssistantState.SPEAKING) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GemRose.copy(alpha = 0.2f))
                                    .clickable { onInterrupt() }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = "Stop",
                                        tint = GemRose,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text("Stop", color = GemRose, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            IconButton(
                                onClick = onReplay,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Hear answer again",
                                    tint = GemCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = spokenAnswer,
                        fontSize = 16.sp,
                        lineHeight = 23.sp,
                        color = Color.White.copy(alpha = 0.95f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CockpitFeatureTilesRow(
    unreadMessagesCount: Int,
    isRadioActive: Boolean,
    isCarConnected: Boolean,
    tileHeight: Dp = 80.dp,
    onOpenMessages: () -> Unit,
    onOpenRadio: () -> Unit,
    onOpenCarAudio: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val messagesColor = if (unreadMessagesCount > 0) GemRose else TextSecondaryLight
        CockpitTileButton(
            icon = Icons.Default.Email,
            label = "Messages",
            tint = messagesColor,
            isHighlighted = unreadMessagesCount > 0,
            badgeCount = unreadMessagesCount,
            contentDescription = "Message Summaries",
            onClick = onOpenMessages,
            tileHeight = tileHeight,
            modifier = Modifier
                .weight(1f)
                .testTag("open_messages_button")
        )

        val radioColor = if (isRadioActive) GemCyan else TextSecondaryLight
        CockpitTileButton(
            icon = Icons.Default.Radio,
            label = "Radio",
            tint = radioColor,
            isHighlighted = isRadioActive,
            badgeCount = 0,
            contentDescription = "Radio & Podcasts",
            onClick = onOpenRadio,
            tileHeight = tileHeight,
            modifier = Modifier
                .weight(1f)
                .testTag("open_radio_button")
        )

        val carColor = if (isCarConnected) GemEmerald else TextSecondaryLight
        CockpitTileButton(
            icon = if (isCarConnected) Icons.Default.DirectionsCar else Icons.Default.Bluetooth,
            label = "Car BT",
            tint = carColor,
            isHighlighted = isCarConnected,
            badgeCount = 0,
            contentDescription = "Car Stereo Playback",
            onClick = onOpenCarAudio,
            tileHeight = tileHeight,
            modifier = Modifier
                .weight(1f)
                .testTag("open_car_audio_button")
        )

        CockpitTileButton(
            icon = Icons.Default.Settings,
            label = "Settings",
            tint = TextSecondaryLight,
            isHighlighted = false,
            badgeCount = 0,
            contentDescription = "Voice Settings",
            onClick = onOpenSettings,
            tileHeight = tileHeight,
            modifier = Modifier
                .weight(1f)
                .testTag("open_settings_button")
        )
    }
}

@Composable
private fun CockpitTileButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    isHighlighted: Boolean,
    badgeCount: Int,
    contentDescription: String,
    onClick: () -> Unit,
    tileHeight: Dp = 80.dp,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isHighlighted) tint.copy(alpha = 0.14f) else GemDarkSurface
    val borderColor = if (isHighlighted) tint.copy(alpha = 0.7f) else GemCardBorder

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        modifier = modifier.height(tileHeight)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (isHighlighted) tint else Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isHighlighted) tint else Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 8.dp)
                        .clip(CircleShape)
                        .background(GemRose)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.toString(),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomControlsBar(
    state: AssistantState,
    controlHeight: Dp = 84.dp,
    onOpenKeyboard: () -> Unit,
    onEndChat: () -> Unit,
    onMainActionClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Bottom-Left: Type / Keyboard fallback button
        Surface(
            onClick = onOpenKeyboard,
            shape = RoundedCornerShape(18.dp),
            color = GemDarkSurface,
            border = androidx.compose.foundation.BorderStroke(1.dp, GemCardBorder),
            modifier = Modifier
                .weight(0.95f)
                .height(controlHeight)
                .testTag("keyboard_input_button")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Keyboard,
                    contentDescription = "Type Question",
                    tint = GemCyan,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "Type",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }

        // 2. Wide Center Mic Toggle Button: alternates between Green Mic (listening) and Red Slashed Mic (off)
        val isMicActive = state == AssistantState.LISTENING
        val micContainerColor = if (isMicActive) GemEmerald.copy(alpha = 0.24f) else GemDarkSurface
        val micBorderColor = if (isMicActive) GemEmerald else GemRose.copy(alpha = 0.85f)
        val micIconVector = if (isMicActive) Icons.Default.Mic else Icons.Default.MicOff
        val micIconTint = if (isMicActive) GemEmerald else GemRose
        val micLabelColor = if (isMicActive) GemEmerald else Color.White
        val micA11yDescription = when (state) {
            AssistantState.LISTENING -> "Mic On, Listening. Tap to stop"
            AssistantState.SPEAKING -> "Mic Off. Tap to interrupt and listen"
            AssistantState.PROCESSING -> "Thinking. Tap to cancel"
            AssistantState.IDLE, AssistantState.ERROR -> "Mic Off. Tap to speak"
        }

        Surface(
            onClick = onMainActionClick,
            shape = RoundedCornerShape(20.dp),
            color = micContainerColor,
            border = androidx.compose.foundation.BorderStroke(2.dp, micBorderColor),
            modifier = Modifier
                .weight(2.15f)
                .height(controlHeight)
                .semantics { contentDescription = micA11yDescription }
                .testTag("main_action_button")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = micIconVector,
                    contentDescription = null,
                    tint = micIconTint,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Mic",
                    color = micLabelColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1
                )
            }
        }

        // 3. Bottom-Right Corner: Immediate Crimson Hang-Up / End button (no confirm popup)
        Surface(
            onClick = onEndChat,
            shape = RoundedCornerShape(18.dp),
            color = GemRose.copy(alpha = 0.26f),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, GemRose),
            modifier = Modifier
                .weight(0.95f)
                .height(controlHeight)
                .testTag("end_chat_bottom_button")
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CallEnd,
                    contentDescription = "End Conversation / Turn Off Mic",
                    tint = GemRose,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "End",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = GemRose,
                    maxLines = 1
                )
            }
        }
    }
}
