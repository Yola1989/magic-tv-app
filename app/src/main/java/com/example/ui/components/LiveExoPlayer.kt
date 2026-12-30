package com.example.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.local.LiveChannelEntity
import com.example.data.preferences.PlayerPreferences
import com.example.data.remote.NetworkClientFactory
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicPurple
import com.example.ui.theme.MagicTextPrimary
import kotlinx.coroutines.delay

private const val MAX_LIVE_RECONNECT_ATTEMPTS = 3

@OptIn(UnstableApi::class)
@Composable
fun LiveExoPlayer(
    channel: LiveChannelEntity,
    isFavorite: Boolean,
    isFullscreen: Boolean,
    onToggleFavorite: () -> Unit,
    onPreviousChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onToggleFullscreen: () -> Unit,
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

    var aspectMode by remember(playerPreferences.defaultAspectMode) {
        mutableStateOf(PlayerAspectMode.fromPreference(playerPreferences.defaultAspectMode))
    }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }

    var containerWidthPx by remember { mutableIntStateOf(1) }
    var containerHeightPx by remember { mutableIntStateOf(1) }
    var gestureType by remember { mutableStateOf<Boolean?>(null) } // true=volume, false=brightness
    var gestureFraction by remember { mutableFloatStateOf(0.5f) }
    var brightnessFraction by remember { mutableFloatStateOf(getInitialBrightnessFraction(activity, context)) }
    var volumeFraction by remember { mutableFloatStateOf(getMediaVolumeFraction(context)) }

    // Hide Android status & navigation bars in fullscreen/landscape mode
    ImmersiveSystemBars(enabled = isFullscreen)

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

    LaunchedEffect(exoPlayer, playerPreferences.subtitlesEnabledByDefault, playerPreferences.preferredAudioLanguage) {
        applyInitialPlayerPreferences(exoPlayer, playerPreferences)
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    hasError = false
                    isReconnecting = false
                    reconnectAttempt = 0
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                if (reconnectAttempt < MAX_LIVE_RECONNECT_ATTEMPTS) {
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
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Automatic reconnection with exponential backoff
    LaunchedEffect(isReconnecting, reconnectAttempt) {
        if (isReconnecting && reconnectAttempt in 1..MAX_LIVE_RECONNECT_ATTEMPTS) {
            delay(reconnectAttempt * 2_000L)
            exoPlayer.setMediaItem(MediaItem.fromUri(channel.streamUrl))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        var resumeOnStart = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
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
        val previous = hostView.keepScreenOn
        hostView.keepScreenOn = isPlaying
        onDispose { hostView.keepScreenOn = previous }
    }

    LaunchedEffect(channel.streamUrl, retryCounter) {
        hasError = false
        isReconnecting = false
        reconnectAttempt = 0
        isBuffering = true
        showControls = true
        interactionTick++
        exoPlayer.setMediaItem(MediaItem.fromUri(channel.streamUrl))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    LaunchedEffect(showControls, isPlaying, isBuffering, hasError, isReconnecting, showAudioDialog, showSubtitleDialog, interactionTick) {
        if (showControls && isPlaying && !isBuffering && !hasError && !isReconnecting && !showAudioDialog && !showSubtitleDialog) {
            delay(3_500L)
            showControls = false
        }
    }

    if (isFullscreen) {
        BackHandler { onToggleFullscreen() }
    }

    val gesturesEnabled = isFullscreen || containerWidthPx > containerHeightPx
    val gestureModifier = if (gesturesEnabled) {
        Modifier.pointerInput(containerWidthPx, containerHeightPx) {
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
    } else Modifier

    Box(
        modifier = modifier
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
                        Key.ChannelUp, Key.MediaNext -> {
                            onNextChannel()
                            true
                        }
                        Key.ChannelDown, Key.MediaPrevious -> {
                            onPreviousChannel()
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .then(gestureModifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                showControls = !showControls
                interactionTick++
            }
            .testTag("live_exo_player")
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
                CircularProgressIndicator(
                    color = MagicCyanGlow,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = if (isReconnecting) {
                        stringResource(R.string.player_reconnecting, reconnectAttempt, MAX_LIVE_RECONNECT_ATTEMPTS)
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
                    .padding(20.dp)
                    .background(MagicObsidian.copy(alpha = 0.88f), RoundedCornerShape(18.dp))
                    .border(1.dp, MagicPurple.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = Color(0xFFFF7A90),
                    modifier = Modifier.size(34.dp)
                )
                Text(stringResource(R.string.player_error), style = MaterialTheme.typography.bodyMedium, color = MagicTextPrimary)
                Button(
                    onClick = { retryCounter++ },
                    colors = ButtonDefaults.buttonColors(containerColor = MagicElectricBlue),
                    modifier = Modifier.testTag("btn_player_retry")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.player_retry))
                }
            }
        }

        AnimatedVisibility(
            visible = showControls || hasError,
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
                                Color.Black.copy(alpha = 0.72f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.84f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .then(if (isFullscreen) Modifier.windowInsetsPadding(WindowInsets.displayCutout) else Modifier)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(color = Color(0xFFE53955), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = stringResource(R.string.live_playing_now),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("btn_player_favorite")) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(
                                if (isFavorite) R.string.player_favorite_remove else R.string.player_favorite_add
                            ),
                            tint = if (isFavorite) Color(0xFFFF5C8A) else Color.White
                        )
                    }
                    if (!isFullscreen) {
                        IconButton(onClick = onClose, modifier = Modifier.testTag("btn_player_close")) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.player_close), tint = Color.White)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .then(if (isFullscreen) Modifier.windowInsetsPadding(WindowInsets.displayCutout) else Modifier)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { interactionTick++; onPreviousChannel() },
                            modifier = Modifier.testTag("btn_player_prev")
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.player_previous), tint = Color.White)
                        }
                        IconButton(
                            onClick = {
                                interactionTick++
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MagicElectricBlue.copy(alpha = 0.85f))
                                .testTag("btn_player_play_pause")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(if (isPlaying) R.string.player_pause else R.string.player_play),
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = { interactionTick++; onNextChannel() },
                            modifier = Modifier.testTag("btn_player_next")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.player_next), tint = Color.White)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { interactionTick++; showAudioDialog = true },
                            modifier = Modifier.testTag("btn_live_audio_tracks")
                        ) {
                            Icon(Icons.Rounded.Audiotrack, contentDescription = stringResource(R.string.player_audio_tracks), tint = Color.White)
                        }
                        IconButton(
                            onClick = { interactionTick++; showSubtitleDialog = true },
                            modifier = Modifier.testTag("btn_live_subtitles")
                        ) {
                            Icon(Icons.Rounded.ClosedCaption, contentDescription = stringResource(R.string.player_subtitles), tint = Color.White)
                        }
                        IconButton(
                            onClick = { interactionTick++; aspectMode = aspectMode.next() },
                            modifier = Modifier.testTag("btn_live_aspect")
                        ) {
                            Icon(Icons.Rounded.AspectRatio, contentDescription = stringResource(aspectMode.labelRes), tint = MagicCyanGlow)
                        }
                        IconButton(onClick = onToggleFullscreen, modifier = Modifier.testTag("btn_player_fullscreen")) {
                            Icon(
                                imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = stringResource(
                                    if (isFullscreen) R.string.player_exit_fullscreen else R.string.player_fullscreen
                                ),
                                tint = Color.White
                            )
                        }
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
