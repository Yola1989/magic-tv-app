package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.IptvAccountEntity
import com.example.data.repository.LoginFailure
import com.example.data.repository.SyncStage
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCardElevated
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicDeepNavy
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicSurfaceNavy
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary
import java.text.DateFormat
import java.util.Date

private val ErrorRed = Color(0xFFFF5E7E)

@Composable
fun syncStageLabel(stage: SyncStage): String = when (stage) {
    SyncStage.Idle -> ""
    SyncStage.Authenticating -> stringResource(R.string.sync_authenticating)
    SyncStage.LoadingLiveCategories -> stringResource(R.string.sync_live_categories)
    SyncStage.LoadingLiveChannels -> stringResource(R.string.sync_live_channels)
    SyncStage.LoadingMovieCategories -> stringResource(R.string.sync_movie_categories)
    SyncStage.LoadingMovies -> stringResource(R.string.sync_movies)
    SyncStage.LoadingSeriesCategories -> stringResource(R.string.sync_series_categories)
    SyncStage.LoadingSeries -> stringResource(R.string.sync_series)
    SyncStage.DownloadingPlaylist -> stringResource(R.string.sync_downloading_playlist)
    SyncStage.SavingLibrary -> stringResource(R.string.sync_saving_library)
}

@Composable
fun loginFailureMessage(failure: LoginFailure): String = when (failure) {
    LoginFailure.InvalidUrl -> stringResource(R.string.err_invalid_url)
    LoginFailure.EmptyCredentials -> stringResource(R.string.err_empty_credentials)
    LoginFailure.InvalidCredentials -> stringResource(R.string.err_invalid_credentials)
    LoginFailure.AccountExpired -> stringResource(R.string.err_account_expired)
    LoginFailure.AccountInactive -> stringResource(R.string.err_account_inactive)
    LoginFailure.EmptyPlaylist -> stringResource(R.string.err_empty_playlist)
    LoginFailure.NetworkUnreachable -> stringResource(R.string.err_network_unreachable)
    LoginFailure.Timeout -> stringResource(R.string.err_timeout)
    LoginFailure.SslError -> stringResource(R.string.err_ssl)
    LoginFailure.MissingSavedPassword -> stringResource(R.string.err_missing_password)
    LoginFailure.RemoteConfigUnavailable -> stringResource(R.string.err_remote_config_unavailable)
    is LoginFailure.HttpError -> if (failure.code == 403) {
        stringResource(R.string.err_http_403)
    } else {
        stringResource(R.string.err_http_code, failure.code)
    }
    LoginFailure.Unknown -> stringResource(R.string.err_unknown)
}

fun formatEpochSeconds(epochSec: Long?): String? {
    if (epochSec == null || epochSec <= 0L) return null
    return DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(epochSec * 1_000L))
}

fun formatTimestampMs(timestampMs: Long): String {
    if (timestampMs <= 0L) return "—"
    return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(timestampMs))
}

@Composable
fun MagicTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    onPaste: (() -> Boolean)? = null,
    onClear: (() -> Unit)? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    enabled: Boolean = true
) {
    val trailingContent: (@Composable () -> Unit)? = when {
        isPassword && onTogglePassword != null -> {
            {
                IconButton(
                    onClick = onTogglePassword,
                    modifier = Modifier.testTag("toggle_password_visibility")
                ) {
                    Icon(
                        imageVector = if (passwordVisible) {
                            Icons.Rounded.VisibilityOff
                        } else {
                            Icons.Rounded.Visibility
                        },
                        contentDescription = stringResource(
                            if (passwordVisible) R.string.action_hide_password else R.string.action_show_password
                        ),
                        tint = MagicTextSecondary
                    )
                }
            }
        }
        onPaste != null || (onClear != null && value.isNotEmpty()) -> {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onClear != null && value.isNotEmpty()) {
                        IconButton(
                            onClick = onClear,
                            enabled = enabled,
                            modifier = Modifier.testTag("btn_clear_field")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = MagicTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (onPaste != null) {
                        IconButton(
                            onClick = { onPaste() },
                            enabled = enabled,
                            modifier = Modifier.testTag("btn_paste_field")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = stringResource(R.string.action_paste),
                                tint = MagicCyanGlow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        else -> null
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .onPreviewKeyEvent { event ->
                if (onPaste != null &&
                    event.type == KeyEventType.KeyDown &&
                    event.key == Key.V &&
                    (event.isCtrlPressed || event.isMetaPressed)
                ) {
                    onPaste()
                } else {
                    false
                }
            },
        enabled = enabled,
        singleLine = singleLine,
        maxLines = maxLines,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = MagicTextMuted) } },
        leadingIcon = {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MagicElectricBlue,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = trailingContent,
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onNext = { onImeAction?.invoke() },
            onDone = { onImeAction?.invoke() }
        ),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MagicElectricBlue,
            unfocusedBorderColor = MagicBorderSubtle,
            focusedContainerColor = MagicCardElevated.copy(alpha = 0.6f),
            unfocusedContainerColor = MagicSurfaceNavy.copy(alpha = 0.72f),
            focusedLabelColor = MagicCyanGlow,
            unfocusedLabelColor = MagicTextSecondary,
            focusedTextColor = MagicTextPrimary,
            unfocusedTextColor = MagicTextPrimary,
            cursorColor = MagicElectricBlue
        )
    )
}

@Composable
fun SyncProgressBanner(
    stage: SyncStage,
    modifier: Modifier = Modifier
) {
    if (stage == SyncStage.Idle) return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sync_progress_banner"),
        shape = RoundedCornerShape(14.dp),
        color = MagicCardElevated.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MagicElectricBlue.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = syncStageLabel(stage),
                style = MaterialTheme.typography.labelLarge,
                color = MagicCyanGlow
            )
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MagicElectricBlue,
                trackColor = MagicBorderSubtle
            )
        }
    }
}

@Composable
fun ErrorBanner(
    failure: LoginFailure,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("error_banner"),
        shape = RoundedCornerShape(14.dp),
        color = ErrorRed.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = ErrorRed,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = loginFailureMessage(failure),
                style = MaterialTheme.typography.bodyMedium,
                color = MagicTextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = MagicTextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun DeleteAccountDialog(
    account: IptvAccountEntity,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MagicDeepNavy,
        titleContentColor = MagicTextPrimary,
        textContentColor = MagicTextSecondary,
        title = { Text(stringResource(R.string.delete_account_title)) },
        text = { Text(stringResource(R.string.delete_account_message, account.name)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_delete_account")
            ) {
                Text(stringResource(R.string.action_delete), color = ErrorRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MagicTextSecondary)
            }
        }
    )
}
