package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.data.preferences.AppLanguage
import com.example.ui.components.MagicPrimaryButton
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCardSlate
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicDeepNavy
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicPurple
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary
import com.example.ui.theme.MagicWarning

@Composable
fun ConnectionGuideDialog(
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 560.dp)
                .testTag("dialog_connection_guide"),
            shape = RoundedCornerShape(24.dp),
            color = MagicDeepNavy,
            border = BorderStroke(1.dp, MagicBorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dns,
                        contentDescription = null,
                        tint = MagicElectricBlue,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.guide_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MagicTextPrimary
                    )
                }

                Text(
                    text = stringResource(R.string.guide_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MagicTextSecondary
                )

                GuideBlock(
                    icon = Icons.Rounded.Dns,
                    tint = MagicElectricBlue,
                    title = stringResource(R.string.guide_xtream_heading),
                    body = stringResource(R.string.guide_xtream_body)
                )

                GuideBlock(
                    icon = Icons.Rounded.PlaylistPlay,
                    tint = MagicCyanGlow,
                    title = stringResource(R.string.guide_m3u_heading),
                    body = stringResource(R.string.guide_m3u_body)
                )

                GuideBlock(
                    icon = Icons.Rounded.Movie,
                    tint = MagicPurple,
                    title = stringResource(R.string.guide_tmdb_heading),
                    body = stringResource(R.string.guide_tmdb_body)
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MagicWarning.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, MagicWarning.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MagicWarning,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.guide_security_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MagicTextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                MagicPrimaryButton(
                    text = stringResource(R.string.action_close),
                    icon = Icons.Rounded.Close,
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_close_guide")
                )
            }
        }
    }
}

@Composable
private fun GuideBlock(
    icon: ImageVector,
    tint: Color,
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MagicCardSlate.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MagicTextPrimary
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MagicTextSecondary
            )
        }
    }
}

@Composable
fun AboutAppDialog(
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 500.dp)
                .testTag("dialog_about_app"),
            shape = RoundedCornerShape(24.dp),
            color = MagicDeepNavy,
            border = BorderStroke(1.dp, MagicBorderSubtle)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MagicPurple,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.about_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MagicTextPrimary
                    )
                }

                HorizontalDivider(color = MagicBorderSubtle)

                InfoRow(
                    label = stringResource(R.string.about_package_label),
                    value = BuildConfig.APPLICATION_ID
                )
                InfoRow(
                    label = stringResource(R.string.about_version_label),
                    value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                )
                InfoRow(
                    label = stringResource(R.string.about_default_lang_label),
                    value = stringResource(R.string.about_default_lang_value)
                )
                InfoRow(
                    label = stringResource(R.string.about_direction_label),
                    value = if (language.isRtl) {
                        stringResource(R.string.about_direction_rtl)
                    } else {
                        stringResource(R.string.about_direction_ltr)
                    }
                )
                InfoRow(
                    label = stringResource(R.string.about_leanback_label),
                    value = stringResource(R.string.about_leanback_value)
                )
                InfoRow(
                    label = stringResource(R.string.about_engine_label),
                    value = stringResource(R.string.about_engine_value)
                )
                InfoRow(
                    label = stringResource(R.string.about_security_label),
                    value = stringResource(R.string.about_security_value)
                )
                InfoRow(
                    label = stringResource(R.string.about_devices_label),
                    value = stringResource(R.string.about_devices_value)
                )

                Spacer(modifier = Modifier.height(6.dp))

                MagicPrimaryButton(
                    text = stringResource(R.string.action_close),
                    icon = Icons.Rounded.Close,
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_close_about")
                )
            }
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MagicTextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MagicTextPrimary,
            fontWeight = FontWeight.Medium
        )
    }
}
