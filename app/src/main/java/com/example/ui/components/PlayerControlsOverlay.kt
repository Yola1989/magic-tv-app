package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.provider.Settings
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.media3.common.C
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import kotlin.math.roundToInt
import com.example.data.preferences.DefaultAspectPreference
import com.example.data.preferences.PlayerPreferences
import com.example.data.preferences.PreferredAudioLanguage
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCardElevated
import com.example.ui.theme.MagicCardSlate
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicDeepNavy
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary
import java.util.Locale

@OptIn(UnstableApi::class)
enum class PlayerAspectMode(val resizeMode: Int, val labelRes: Int) {
    FIT(AspectRatioFrameLayout.RESIZE_MODE_FIT, R.string.player_aspect_fit),
    ZOOM(AspectRatioFrameLayout.RESIZE_MODE_ZOOM, R.string.player_aspect_zoom),
    FILL(AspectRatioFrameLayout.RESIZE_MODE_FILL, R.string.player_aspect_stretch);

    fun next(): PlayerAspectMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    companion object {
        fun fromPreference(pref: DefaultAspectPreference): PlayerAspectMode = when (pref) {
            DefaultAspectPreference.FIT -> FIT
            DefaultAspectPreference.ZOOM -> ZOOM
            DefaultAspectPreference.FILL -> FILL
        }
    }
}

fun applyInitialPlayerPreferences(
    exoPlayer: ExoPlayer,
    preferences: PlayerPreferences
) {
    val builder = exoPlayer.trackSelectionParameters.buildUpon()
    builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !preferences.subtitlesEnabledByDefault)
    if (preferences.preferredAudioLanguage == PreferredAudioLanguage.AUTO) {
        builder.setPreferredAudioLanguage(null)
    } else {
        builder.setPreferredAudioLanguage(preferences.preferredAudioLanguage.code)
    }
    exoPlayer.trackSelectionParameters = builder.build()
}

data class PlayerTrackOption(
    val id: String,
    val label: String,
    val isSelected: Boolean,
    val group: TrackGroup?,
    val trackIndex: Int
)

fun readExoTracks(exoPlayer: ExoPlayer, trackType: Int): List<PlayerTrackOption> {
    val result = mutableListOf<PlayerTrackOption>()
    var counter = 1
    exoPlayer.currentTracks.groups.forEachIndexed { gIdx, group ->
        if (group.type != trackType || !group.isSupported) return@forEachIndexed
        for (tIdx in 0 until group.length) {
            if (!group.isTrackSupported(tIdx)) continue
            val fmt = group.getTrackFormat(tIdx)
            val lang = fmt.language?.let { code ->
                runCatching {
                    val loc = Locale.forLanguageTag(code)
                    loc.getDisplayLanguage(Locale.getDefault()).replaceFirstChar { it.uppercase() }
                }.getOrNull()
            }.orEmpty()
            val labelPart = fmt.label.orEmpty()
            val title = buildString {
                if (labelPart.isNotBlank()) append(labelPart)
                if (lang.isNotBlank() && !labelPart.contains(lang, ignoreCase = true)) {
                    if (isNotEmpty()) append(" · ")
                    append(lang)
                }
                if (isEmpty()) append("Track $counter")
            }
            counter++
            result.add(
                PlayerTrackOption(
                    id = "${gIdx}_${tIdx}",
                    label = title,
                    isSelected = group.isTrackSelected(tIdx),
                    group = group.mediaTrackGroup,
                    trackIndex = tIdx
                )
            )
        }
    }
    return result
}

fun applyExoTrackSelection(
    exoPlayer: ExoPlayer,
    trackType: Int,
    option: PlayerTrackOption?
) {
    val builder = exoPlayer.trackSelectionParameters.buildUpon()
    if (option == null || option.group == null) {
        if (trackType == C.TRACK_TYPE_TEXT) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            builder.clearOverridesOfType(C.TRACK_TYPE_TEXT)
        }
    } else {
        builder.setTrackTypeDisabled(trackType, false)
        builder.clearOverridesOfType(trackType)
        builder.addOverride(TrackSelectionOverride(option.group, option.trackIndex))
    }
    exoPlayer.trackSelectionParameters = builder.build()
}

fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@OptIn(UnstableApi::class)
fun createMagicPlayerView(context: Context): PlayerView {
    val inflated = LayoutInflater.from(context).inflate(R.layout.view_magic_player, null, false) as PlayerView
    inflated.layoutParams = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )
    inflated.useController = false
    return inflated
}

@Composable
fun ImmersiveSystemBars(enabled: Boolean) {
    val view = LocalView.current
    val context = LocalContext.current
    DisposableEffect(enabled, view) {
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (enabled && controller != null) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (enabled && controller != null) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
}

fun adjustMediaVolume(context: Context, currentFraction: Float, deltaFraction: Float): Float {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return currentFraction
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val nextFraction = (currentFraction + deltaFraction).coerceIn(0f, 1f)
    val targetVol = (nextFraction * max).roundToInt().coerceIn(0, max)
    am.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
    return nextFraction
}

fun getMediaVolumeFraction(context: Context): Float {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0.5f
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
    return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
}

fun getInitialBrightnessFraction(activity: Activity?, context: Context): Float {
    val winBrightness = activity?.window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    if (winBrightness in 0.01f..1f) return winBrightness
    val sys = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
    }.getOrDefault(0.65f)
    return sys.coerceIn(0.05f, 1f)
}

fun setWindowBrightness(activity: Activity?, fraction: Float): Float {
    val next = fraction.coerceIn(0.05f, 1f)
    val lp = activity?.window?.attributes ?: return next
    lp.screenBrightness = next
    activity.window.attributes = lp
    return next
}

fun resetWindowBrightness(activity: Activity?) {
    val lp = activity?.window?.attributes ?: return
    lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    activity.window.attributes = lp
}

@Composable
fun TrackSelectorDialog(
    title: String,
    options: List<PlayerTrackOption>,
    includeOffOption: Boolean,
    onSelect: (PlayerTrackOption?) -> Unit,
    onDismiss: () -> Unit
) {
    val anySelected = options.any { it.isSelected }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .testTag("track_selector_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = MagicDeepNavy,
            border = BorderStroke(1.dp, MagicBorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MagicTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (options.isEmpty() && !includeOffOption) {
                    Text(
                        text = stringResource(R.string.player_no_tracks),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MagicTextMuted
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (includeOffOption) {
                            item {
                                TrackOptionRow(
                                    label = stringResource(R.string.player_subtitles_off),
                                    selected = !anySelected,
                                    onClick = {
                                        onSelect(null)
                                        onDismiss()
                                    }
                                )
                            }
                        }
                        items(options, key = { it.id }) { option ->
                            TrackOptionRow(
                                label = option.label,
                                selected = option.isSelected,
                                onClick = {
                                    onSelect(option)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_close), color = MagicTextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MagicCardElevated else MagicCardSlate.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, if (selected) MagicElectricBlue else MagicBorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) Color.White else MagicTextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MagicCyanGlow,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun GestureIndicatorBadge(
    isVolume: Boolean,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag(if (isVolume) "gesture_volume_hud" else "gesture_brightness_hud"),
        shape = RoundedCornerShape(16.dp),
        color = MagicObsidian.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, MagicElectricBlue.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(min = 138.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isVolume) Icons.Rounded.VolumeUp else Icons.Rounded.BrightnessMedium,
                contentDescription = null,
                tint = MagicCyanGlow,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = stringResource(if (isVolume) R.string.player_volume else R.string.player_brightness),
                style = MaterialTheme.typography.labelMedium,
                color = MagicTextSecondary
            )
            Text(
                text = "${(fraction * 100).roundToInt()}%",
                style = MaterialTheme.typography.titleMedium,
                color = MagicTextPrimary,
                fontWeight = FontWeight.Bold
            )
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                color = MagicCyanGlow,
                trackColor = MagicBorderSubtle,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
