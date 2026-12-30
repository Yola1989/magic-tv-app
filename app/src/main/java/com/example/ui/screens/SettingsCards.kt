package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.DefaultAspectPreference
import com.example.data.preferences.PlayerPreferences
import com.example.data.preferences.PreferredAudioLanguage
import com.example.ui.SettingsNotice
import com.example.ui.components.MagicGlassCard
import com.example.ui.components.MagicSecondaryButton
import com.example.ui.components.MagicSelectableChip
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicPurple
import com.example.ui.theme.MagicSuccess
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary
import java.util.Locale

@Composable
fun PlayerPreferencesCard(
    preferences: PlayerPreferences,
    isTv: Boolean,
    onSelectDefaultAspect: (DefaultAspectPreference) -> Unit,
    onToggleAutoNext: (Boolean) -> Unit,
    onToggleSubtitlesDefault: (Boolean) -> Unit,
    onSelectPreferredAudio: (PreferredAudioLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    MagicGlassCard(modifier = modifier.testTag("card_player_settings")) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MagicElectricBlue.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = MagicCyanGlow,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_player_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MagicTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.settings_player_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = MagicTextMuted
                    )
                }
            }

            // Default Aspect Ratio
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_default_aspect),
                    style = MaterialTheme.typography.labelLarge,
                    color = MagicTextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MagicSelectableChip(
                        label = stringResource(R.string.player_aspect_fit),
                        selected = preferences.defaultAspectMode == DefaultAspectPreference.FIT,
                        isTv = isTv,
                        onClick = { onSelectDefaultAspect(DefaultAspectPreference.FIT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_aspect_fit")
                    )
                    MagicSelectableChip(
                        label = stringResource(R.string.player_aspect_zoom),
                        selected = preferences.defaultAspectMode == DefaultAspectPreference.ZOOM,
                        isTv = isTv,
                        onClick = { onSelectDefaultAspect(DefaultAspectPreference.ZOOM) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_aspect_zoom")
                    )
                    MagicSelectableChip(
                        label = stringResource(R.string.player_aspect_stretch),
                        selected = preferences.defaultAspectMode == DefaultAspectPreference.FILL,
                        isTv = isTv,
                        onClick = { onSelectDefaultAspect(DefaultAspectPreference.FILL) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_aspect_fill")
                    )
                }
            }

            HorizontalDivider(color = MagicBorderSubtle)

            // Preferred Audio Language
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_preferred_audio),
                    style = MaterialTheme.typography.labelLarge,
                    color = MagicTextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MagicSelectableChip(
                        label = stringResource(R.string.settings_audio_auto),
                        selected = preferences.preferredAudioLanguage == PreferredAudioLanguage.AUTO,
                        isTv = isTv,
                        onClick = { onSelectPreferredAudio(PreferredAudioLanguage.AUTO) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_audio_auto")
                    )
                    MagicSelectableChip(
                        label = "AR",
                        selected = preferences.preferredAudioLanguage == PreferredAudioLanguage.AR,
                        isTv = isTv,
                        onClick = { onSelectPreferredAudio(PreferredAudioLanguage.AR) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_audio_ar")
                    )
                    MagicSelectableChip(
                        label = "FR",
                        selected = preferences.preferredAudioLanguage == PreferredAudioLanguage.FR,
                        isTv = isTv,
                        onClick = { onSelectPreferredAudio(PreferredAudioLanguage.FR) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_audio_fr")
                    )
                    MagicSelectableChip(
                        label = "EN",
                        selected = preferences.preferredAudioLanguage == PreferredAudioLanguage.EN,
                        isTv = isTv,
                        onClick = { onSelectPreferredAudio(PreferredAudioLanguage.EN) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chip_audio_en")
                    )
                }
            }

            HorizontalDivider(color = MagicBorderSubtle)

            // Toggles
            SettingsToggleRow(
                title = stringResource(R.string.settings_auto_next_title),
                subtitle = stringResource(R.string.settings_auto_next_desc),
                checked = preferences.autoNextEpisode,
                onCheckedChange = onToggleAutoNext,
                testTag = "switch_auto_next"
            )

            SettingsToggleRow(
                title = stringResource(R.string.settings_subtitles_title),
                subtitle = stringResource(R.string.settings_subtitles_desc),
                checked = preferences.subtitlesEnabledByDefault,
                onCheckedChange = onToggleSubtitlesDefault,
                testTag = "switch_subtitles_default"
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MagicTextPrimary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MagicTextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MagicElectricBlue,
                uncheckedThumbColor = MagicTextSecondary,
                uncheckedTrackColor = MagicBorderSubtle
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun StorageAndCacheCard(
    cacheSizeBytes: Long,
    isClearing: Boolean,
    notice: SettingsNotice?,
    isTv: Boolean,
    onClearImageCache: () -> Unit,
    onClearEpgCache: () -> Unit,
    onDismissNotice: () -> Unit,
    modifier: Modifier = Modifier
) {
    MagicGlassCard(modifier = modifier.testTag("card_storage_cache")) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MagicPurple.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = MagicPurple,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_storage_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MagicTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.settings_cache_size_label, formatStorageBytes(cacheSizeBytes)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MagicCyanGlow
                    )
                }
                if (isClearing) {
                    CircularProgressIndicator(
                        color = MagicCyanGlow,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (notice != null) {
                val (msgRes, tint) = when (notice) {
                    SettingsNotice.IMAGE_CACHE_CLEARED -> R.string.msg_image_cache_cleared to MagicSuccess
                    SettingsNotice.EPG_CACHE_CLEARED -> R.string.msg_epg_cache_cleared to MagicSuccess
                    SettingsNotice.CACHE_CLEAR_FAILED -> R.string.msg_cache_clear_failed to Color(0xFFFF7A90)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tint.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(msgRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = tint,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissNotice) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MagicSecondaryButton(
                    text = stringResource(R.string.action_clear_image_cache),
                    icon = Icons.Rounded.CleaningServices,
                    isTv = isTv,
                    onClick = { if (!isClearing) onClearImageCache() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_clear_image_cache")
                )
                MagicSecondaryButton(
                    text = stringResource(R.string.action_clear_epg_cache),
                    icon = Icons.Rounded.DeleteSweep,
                    isTv = isTv,
                    onClick = { if (!isClearing) onClearEpgCache() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_clear_epg_cache")
                )
            }
        }
    }
}

fun formatStorageBytes(bytes: Long): String {
    if (bytes < 1_024L) return "$bytes B"
    val kb = bytes / 1_024.0
    if (kb < 1_024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1_024.0
    return String.format(Locale.US, "%.2f MB", mb)
}
