package com.example.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.preferences.PlayerPreferences
import com.example.data.remote.NetworkClientFactory
import com.example.ui.VodPlaybackSession
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicDeepNavy
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicSurfaceNavy
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary
import kotlinx.coroutines.delay

private const val MAX_VOD_RECONNECT_ATTEMPTS = 3
private val PLAYBACK_SPEEDS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@OptIn(UnstableApi::class)
@Composable
fun VodExoPlayer(
    session: VodPlaybackSession,
    onSaveProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onPlayNextEpisode: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    playerPreferences: PlayerPreferences = PlayerPreferences()
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val hostView = LocalView.current

    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var reconnectAttempt by remember { mutableIntStateOf(0) }
    var isReconnecting by remember { mutableStateOf(false) }
    var retryCounter by remember { mutableIntStateOf(0) }
    var showControls by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }

    var positionMs by remember { mutableLongStateOf(session.startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    var aspectMode by remember(playerPreferences.defaultAspectMode) {
        mutableStateOf(PlayerAspectMode.fromPreference(playerPreferences.defaultAspectMode))
    }
    var speedIndex by remember { mutableIntStateOf(1) } // 1.0x default
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }

    var showAutoNext by remember { mutableStateOf(false) }
    var autoNextSeconds by remember { mutableIntStateOf(6) }

    var containerWidthPx by remember { mutableIntStateOf(1) }
    var containerHeightPx by remember { mutableIntStateOf(1) }
    var gestureType by remember { mutableStateOf<Boolean?>(null) }
    var gestureFraction by remember { mutableFloatStateOf(0.5f) }
    var brightnessFraction by remember { mutableFloatStateOf(getInitialBrightnessFraction(activity, context)) }
    var volumeFraction by remember { mutableFloatStateOf(getMediaVolumeFraction(context)) }

    // Keep Android status & navigation bars hidden during VOD playback
    ImmersiveSystemBars(enabled = true)

    DisposableEffect(activity) {
        onDispose { resetWindowBrightness(activity) }
    }

    val exoPlayer = remember(context) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(NetworkClientFactory.DEFAULT_PLAYER_USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .build()
            .apply {
                applyInitialPlayerPreferences(this, playerPreferences)
                playWhenReady = true
            }
    }

    val latestAutoNext by rememberUpdatedState(playerPreferences.autoNextEpisode)
    val latestNextEpisode by rememberUpdatedState(session.nextEpisode)

    LaunchedEffect(exoPlayer, playerPreferences.subtitlesEnabledByDefault, playerPreferences.preferredAudioLanguage) {
        applyInitialPlayerPreferences(exoPlayer, playerPreferences)
    }

    BackHandler {
        onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration)
        onClose()
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    hasError = false
                    isReconnecting = false
                    reconnectAttempt = 0
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                }
                if (playbackState == Player.STATE_ENDED) {
                    onSaveProgress(exoPlayer.duration, exoPlayer.duration)
                    if (latestNextEpisode != null && latestAutoNext) {
                        showAutoNext = true
                        autoNextSeconds = 6
                    } else {
                        showControls = true
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                if (reconnectAttempt < MAX_VOD_RECONNECT_ATTEMPTS) {
                    reconnectAttempt++
                    isReconnecting = true
                } else {
                    isReconnecting = false
                    hasError = true
                    showControls = true
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(isReconnecting, reconnectAttempt) {
        if (isReconnecting && reconnectAttempt in 1..MAX_VOD_RECONNECT_ATTEMPTS) {
            delay(reconnectAttempt * 2_000L)
            val resumePos = exoPlayer.currentPosition.coerceAtLeast(positionMs)
            exoPlayer.setMediaItem(MediaItem.fromUri(session.streamUrl))
            exoPlayer.prepare()
            if (resumePos > 2_000L) exoPlayer.seekTo(resumePos)
            exoPlayer.playWhenReady = true
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        var resumeOnStart = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration)
                    resumeOnStart = exoPlayer.isPlaying || exoPlayer.playWhenReady
                    exoPlayer.pause()
                }
                Lifecycle.Event.ON_START -> {
                    if (resumeOnStart) exoPlayer.play()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(hostView, isPlaying) {
        val prev = hostView.keepScreenOn
        hostView.keepScreenOn = isPlaying
        onDispose { hostView.keepScreenOn = prev }
    }

    LaunchedEffect(session.streamUrl, session.episodeId, retryCounter) {
        hasError = false
        isReconnecting = false
        reconnectAttempt = 0
        isBuffering = true
        showAutoNext = false
        showControls = true
        interactionTick++
        exoPlayer.setMediaItem(MediaItem.fromUri(session.streamUrl))
        exoPlayer.prepare()
        if (session.startPositionMs > 2_000L) {
            exoPlayer.seekTo(session.startPositionMs)
        }
        exoPlayer.setPlaybackSpeed(PLAYBACK_SPEEDS[speedIndex])
        exoPlayer.playWhenReady = true
    }

    LaunchedEffect(exoPlayer, session.streamUrl) {
        var tickCount = 0
        while (true) {
            delay(500L)
            if (!isScrubbing) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val d = exoPlayer.duration
                if (d > 0L) durationMs = d
            }
            tickCount++
            if (tickCount % 10 == 0 && exoPlayer.isPlaying && exoPlayer.duration > 0L) {
                onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration)
            }
        }
    }

    LaunchedEffect(showAutoNext) {
        if (showAutoNext) {
            while (autoNextSeconds > 0 && showAutoNext) {
                delay(1_000L)
                autoNextSeconds--
            }
            if (showAutoNext) onPlayNextEpisode()
        }
    }

    LaunchedEffect(showControls, isPlaying, isBuffering, hasError, isReconnecting, isScrubbing, showAudioDialog, showSubtitleDialog, interactionTick) {
        if (showControls && isPlaying && !isBuffering && !hasError && !isReconnecting && !isScrubbing && !showAutoNext && !showAudioDialog && !showSubtitleDialog) {
            delay(3_500L)
            showControls = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged {
                containerWidthPx = it.width.coerceAtLeast(1)
                containerHeightPx = it.height.coerceAtLeast(1)
            }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    showControls = true
                    interactionTick++
                    when (event.key) {
                        Key.MediaPlayPause -> {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            true
                        }
                        Key.DirectionLeft -> {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                            true
                        }
                        Key.DirectionRight -> {
                            val maxPos = if (durationMs > 0L) durationMs else Long.MAX_VALUE
                            exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(maxPos))
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .pointerInput(containerWidthPx, containerHeightPx) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val rightSide = offset.x > (containerWidthPx / 2f)
                        gestureType = rightSide
                        if (rightSide) {
                            volumeFraction = getMediaVolumeFraction(context)
                            gestureFraction = volumeFraction
                        } else {
                            brightnessFraction = getInitialBrightnessFraction(activity, context)
                            gestureFraction = brightnessFraction
                        }
                    },
                    onDragEnd = { gestureType = null },
                    onDragCancel = { gestureType = null },
                    onVerticalDrag = { _, dragAmount ->
                        val delta = (-dragAmount / containerHeightPx.coerceAtLeast(1).toFloat()) * 1.4f
                        if (gestureType == true) {
                            volumeFraction = adjustMediaVolume(context, volumeFraction, delta)
                            gestureFraction = volumeFraction
                        } else if (gestureType == false) {
                            brightnessFraction = setWindowBrightness(activity, brightnessFraction + delta)
                            gestureFraction = brightnessFraction
                        }
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                showControls = !showControls
                interactionTick++
            }
            .testTag("vod_exo_player")
    ) {
        AndroidView(
            factory = { ctx ->
                createMagicPlayerView(ctx).apply {
                    resizeMode = aspectMode.resizeMode
                    player = exoPlayer
                }
            },
            update = { view ->
                if (view.player != exoPlayer) view.player = exoPlayer
                if (view.resizeMode != aspectMode.resizeMode) {
                    view.resizeMode = aspectMode.resizeMode
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        gestureType?.let { isVol ->
            GestureIndicatorBadge(
                isVolume = isVol,
                fraction = gestureFraction,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if ((isBuffering || isReconnecting) && !hasError && gestureType == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(MagicObsidian.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(color = MagicCyanGlow, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                Text(
                    text = if (isReconnecting) {
                        stringResource(R.string.player_reconnecting, reconnectAttempt, MAX_VOD_RECONNECT_ATTEMPTS)
                    } else {
                        stringResource(R.string.player_buffering)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MagicTextPrimary
                )
            }
        }

        if (hasError) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(MagicObsidian.copy(alpha = 0.9f), RoundedCornerShape(18.dp))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color(0xFFFF7A90), modifier = Modifier.size(34.dp))
                Text(stringResource(R.string.player_error), style = MaterialTheme.typography.bodyMedium, color = MagicTextPrimary)
                Button(
                    onClick = { retryCounter++ },
                    colors = ButtonDefaults.buttonColors(containerColor = MagicElectricBlue)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.player_retry))
                }
            }
        }

        if (showAutoNext && session.nextEpisode != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("auto_next_episode_card"),
                shape = RoundedCornerShape(18.dp),
                color = MagicDeepNavy.copy(alpha = 0.95f),
                border = BorderStroke(1.5.dp, MagicCyanGlow)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.vod_auto_next_in, autoNextSeconds),
                        style = MaterialTheme.typography.labelLarge,
                        color = MagicCyanGlow,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "S${session.nextEpisode.seasonNumber} E${session.nextEpisode.episodeNumber} · ${session.nextEpisode.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MagicTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { showAutoNext = false }) {
                            Text(stringResource(R.string.action_cancel), color = MagicTextSecondary)
                        }
                        Button(
                            onClick = { showAutoNext = false; onPlayNextEpisode() },
                            colors = ButtonDefaults.buttonColors(containerColor = MagicElectricBlue)
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.vod_play_next))
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = (showControls || hasError) && !showAutoNext,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.78f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
            ) {
                // Top bar with Back + Title + Track/Aspect/Speed tools
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.displayCutout)
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration)
                            onClose()
                        },
                        modifier = Modifier.testTag("btn_vod_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_close), tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (session.subtitle.isNotBlank()) {
                            Text(
                                text = session.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MagicCyanGlow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                interactionTick++
                                speedIndex = (speedIndex + 1) % PLAYBACK_SPEEDS.size
                                exoPlayer.setPlaybackSpeed(PLAYBACK_SPEEDS[speedIndex])
                            }
                            .testTag("btn_vod_speed"),
                        color = MagicSurfaceNavy.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MagicBorderSubtle)
                    ) {
                        Text(
                            text = "${PLAYBACK_SPEEDS[speedIndex]}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = MagicCyanGlow,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                    IconButton(
                        onClick = { interactionTick++; showAudioDialog = true },
                        modifier = Modifier.testTag("btn_vod_audio")
                    ) {
                        Icon(Icons.Rounded.Audiotrack, contentDescription = stringResource(R.string.player_audio_tracks), tint = Color.White)
                    }
                    IconButton(
                        onClick = { interactionTick++; showSubtitleDialog = true },
                        modifier = Modifier.testTag("btn_vod_subtitles")
                    ) {
                        Icon(Icons.Rounded.ClosedCaption, contentDescription = stringResource(R.string.player_subtitles), tint = Color.White)
                    }
                    IconButton(
                        onClick = { interactionTick++; aspectMode = aspectMode.next() },
                        modifier = Modifier.testTag("btn_vod_aspect")
                    ) {
                        Icon(Icons.Rounded.AspectRatio, contentDescription = stringResource(aspectMode.labelRes), tint = MagicCyanGlow)
                    }
                }

                // Bottom seek & transport controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.displayCutout)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val progressFraction = if (isScrubbing) scrubFraction else if (durationMs > 0L) {
                        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Slider(
                        value = progressFraction,
                        onValueChange = { value ->
                            isScrubbing = true
                            scrubFraction = value
                            interactionTick++
                        },
                        onValueChangeFinished = {
                            if (durationMs > 0L) {
                                val target = (scrubFraction * durationMs).toLong()
                                exoPlayer.seekTo(target)
                                positionMs = target
                            }
                            isScrubbing = false
                            interactionTick++
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = MagicCyanGlow,
                            activeTrackColor = MagicElectricBlue,
                            inactiveTrackColor = MagicBorderSubtle
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMs(
                                if (isScrubbing && durationMs > 0L) (scrubFraction * durationMs).toLong()
                                else positionMs
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MagicTextPrimary
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    interactionTick++
                                    exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                }
                            ) {
                                Icon(Icons.Rounded.Replay10, contentDescription = stringResource(R.string.vod_rewind_10), tint = Color.White)
                            }
                            IconButton(
                                onClick = {
                                    interactionTick++
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                },
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MagicElectricBlue)
                                    .testTag("btn_vod_play_pause")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(if (isPlaying) R.string.player_pause else R.string.player_play),
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    interactionTick++
                                    val maxPos = if (durationMs > 0L) durationMs else Long.MAX_VALUE
                                    exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(maxPos))
                                }
                            ) {
                                Icon(Icons.Rounded.Forward10, contentDescription = stringResource(R.string.vod_forward_10), tint = Color.White)
                            }
                            if (session.nextEpisode != null) {
                                IconButton(
                                    onClick = {
                                        onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration)
                                        onPlayNextEpisode()
                                    },
                                    modifier = Modifier.testTag("btn_vod_next_episode")
                                ) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.vod_play_next), tint = MagicCyanGlow)
                                }
                            }
                        }

                        Text(
                            text = if (durationMs > 0L) formatDurationMs(durationMs) else "--:--",
                            style = MaterialTheme.typography.labelSmall,
                            color = MagicTextSecondary
                        )
                    }
                }
            }
        }
    }

    if (showAudioDialog) {
        TrackSelectorDialog(
            title = stringResource(R.string.player_audio_tracks),
            options = readExoTracks(exoPlayer, C.TRACK_TYPE_AUDIO),
            includeOffOption = false,
            onSelect = { opt -> applyExoTrackSelection(exoPlayer, C.TRACK_TYPE_AUDIO, opt) },
            onDismiss = { showAudioDialog = false }
        )
    }

    if (showSubtitleDialog) {
        TrackSelectorDialog(
            title = stringResource(R.string.player_subtitles),
            options = readExoTracks(exoPlayer, C.TRACK_TYPE_TEXT),
            includeOffOption = true,
            onSelect = { opt -> applyExoTrackSelection(exoPlayer, C.TRACK_TYPE_TEXT, opt) },
            onDismiss = { showSubtitleDialog = false }
        )
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1_000L).coerceAtLeast(0L)
    val h = totalSec / 3_600L
    val m = (totalSec % 3_600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) {
        String.format("%d:%02d:%02d", h, m, s)
    } else {
        String.format("%02d:%02d", m, s)
    }
}
