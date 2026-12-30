package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AccountType
import com.example.data.local.IptvAccountEntity
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.DefaultAspectPreference
import com.example.data.preferences.InterfaceMode
import com.example.data.preferences.PreferredAudioLanguage
import com.example.ui.AccountsUiState
import com.example.ui.AuthViewModel
import com.example.ui.MainUiState
import com.example.ui.components.MagicGlassCard
import com.example.ui.components.MagicHeroBackground
import com.example.ui.components.MagicLogoMark
import com.example.ui.components.MagicPrimaryButton
import com.example.ui.components.MagicSecondaryButton
import com.example.ui.components.MagicSelectableChip
import com.example.ui.theme.MagicBrandSweep
import com.example.ui.theme.MagicCardElevated
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicPurple
import com.example.ui.theme.MagicSuccess
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary
import com.example.ui.theme.MagicWarning

@Composable
fun AccountsHubScreen(
    mainState: MainUiState,
    accountsState: AccountsUiState,
    activeAccount: IptvAccountEntity,
    authViewModel: AuthViewModel,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectMode: (InterfaceMode) -> Unit,
    onSelectDefaultAspect: (DefaultAspectPreference) -> Unit = {},
    onToggleAutoNext: (Boolean) -> Unit = {},
    onToggleSubtitlesDefault: (Boolean) -> Unit = {},
    onSelectPreferredAudio: (PreferredAudioLanguage) -> Unit = {},
    onClearImageCache: () -> Unit = {},
    onClearEpgCache: () -> Unit = {},
    onDismissSettingsNotice: () -> Unit = {},
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val form = accountsState.form

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MagicObsidian)
    ) {
        val isTv = mainState.deviceProfile.resolveUseTvLayout(
            mode = mainState.interfaceMode,
            availableWidthDp = maxWidth.value.toInt()
        )

        MagicHeroBackground(
            modifier = Modifier.fillMaxSize(),
            scrimAlpha = if (isTv) 0.68f else 0.78f
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag(if (isTv) "tv_accounts_hub" else "mobile_accounts_hub"),
            contentPadding = PaddingValues(
                horizontal = if (isTv) 36.dp else 20.dp,
                vertical = if (isTv) 22.dp else 18.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isTv) 1140.dp else 640.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MagicLogoMark(size = 52.dp)
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge.merge(
                                        TextStyle(brush = MagicBrandSweep, fontWeight = FontWeight.ExtraBold)
                                    )
                                )
                                Text(
                                    text = stringResource(R.string.hub_connected_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MagicSuccess
                                )
                            }
                        }

                        IconButton(onClick = onOpenAbout) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = stringResource(R.string.action_about),
                                tint = MagicTextSecondary
                            )
                        }
                    }

                    ActiveAccountHeroCard(
                        account = activeAccount,
                        isTv = isTv,
                        isBusy = form.isBusy,
                        onSyncNow = { authViewModel.resyncAccount(activeAccount.id) },
                        onAddAccount = authViewModel::openAddAccountForm,
                        onSignOut = authViewModel::signOut
                    )

                    if (form.isBusy) {
                        SyncProgressBanner(stage = form.syncStage)
                    }

                    form.failure?.let { failure ->
                        ErrorBanner(
                            failure = failure,
                            onDismiss = authViewModel::clearError
                        )
                    }
                }
            }

            item {
                SyncedMetricsGrid(
                    account = activeAccount,
                    isTv = isTv,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isTv) 1140.dp else 640.dp)
                )
            }

            item {
                MagicGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isTv) 1140.dp else 640.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hub_next_stage_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MagicTextSecondary
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isTv) 1140.dp else 640.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MagicSelectableChip(
                        label = stringResource(R.string.lang_en),
                        selected = mainState.language == AppLanguage.EN,
                        isTv = isTv,
                        onClick = { onSelectLanguage(AppLanguage.EN) },
                        modifier = Modifier.weight(1f)
                    )
                    MagicSelectableChip(
                        label = stringResource(R.string.lang_fr),
                        selected = mainState.language == AppLanguage.FR,
                        isTv = isTv,
                        onClick = { onSelectLanguage(AppLanguage.FR) },
                        modifier = Modifier.weight(1f)
                    )
                    MagicSelectableChip(
                        label = stringResource(R.string.lang_ar),
                        selected = mainState.language == AppLanguage.AR,
                        isTv = isTv,
                        onClick = { onSelectLanguage(AppLanguage.AR) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isTv) 1140.dp else 640.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MagicSelectableChip(
                        label = stringResource(R.string.mode_auto),
                        selected = mainState.interfaceMode == InterfaceMode.AUTO,
                        isTv = isTv,
                        onClick = { onSelectMode(InterfaceMode.AUTO) },
                        modifier = Modifier.weight(1f)
                    )
                    MagicSelectableChip(
                        label = stringResource(R.string.mode_mobile),
                        selected = mainState.interfaceMode == InterfaceMode.MOBILE,
                        isTv = isTv,
                        onClick = { onSelectMode(InterfaceMode.MOBILE) },
                        modifier = Modifier.weight(1f)
                    )
                    MagicSelectableChip(
                        label = stringResource(R.string.mode_tv),
                        selected = mainState.interfaceMode == InterfaceMode.TV,
                        isTv = isTv,
                        onClick = { onSelectMode(InterfaceMode.TV) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                PlayerPreferencesCard(
                    preferences = mainState.playerPreferences,
                    isTv = isTv,
                    onSelectDefaultAspect = onSelectDefaultAspect,
                    onToggleAutoNext = onToggleAutoNext,
                    onToggleSubtitlesDefault = onToggleSubtitlesDefault,
                    onSelectPreferredAudio = onSelectPreferredAudio,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isTv) 1140.dp else 640.dp)
                )
            }

            item {
                StorageAndCacheCard(
                    cacheSizeBytes = mainState.cacheSizeBytes,
                    isClearing = mainState.isClearingCache,
                    notice = mainState.settingsNotice,
                    isTv = isTv,
                    onClearImageCache = onClearImageCache,
                    onClearEpgCache = onClearEpgCache,
                    onDismissNotice = onDismissSettingsNotice,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isTv) 1140.dp else 640.dp)
                )
            }

            item {
                Text(
                    text = stringResource(R.string.hub_saved_accounts, accountsState.accounts.size),
                    style = MaterialTheme.typography.titleLarge,
                    color = MagicTextPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isTv) 1140.dp else 640.dp)
                )
            }

            items(accountsState.accounts, key = { it.id }) { account ->
                SavedAccountRow(
                    account = account,
                    isTv = isTv,
                    onActivate = { authViewModel.switchToAccount(account.id) },
                    onDelete = { authViewModel.requestDeleteAccount(account) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isTv) 1140.dp else 640.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveAccountHeroCard(
    account: IptvAccountEntity,
    isTv: Boolean,
    isBusy: Boolean,
    onSyncNow: () -> Unit,
    onAddAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    MagicGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MagicTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (account.accountType == AccountType.XTREAM) {
                            account.username.ifBlank { stringResource(R.string.hub_type_xtream) }
                        } else {
                            account.serverUrl
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MagicTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MagicSuccess.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MagicSuccess.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MagicSuccess,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.hub_security_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MagicSuccess
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MetaColumn(
                    label = stringResource(R.string.hub_status_label),
                    value = account.status.ifBlank { stringResource(R.string.hub_active_pill) },
                    valueColor = MagicSuccess,
                    modifier = Modifier.weight(1f)
                )
                MetaColumn(
                    label = stringResource(R.string.hub_expiry_label),
                    value = formatEpochSeconds(account.expDateEpochSec)
                        ?: stringResource(R.string.hub_expiry_unlimited),
                    valueColor = MagicTextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (account.maxConnections != null) {
                    MetaColumn(
                        label = stringResource(R.string.hub_connections_label),
                        value = "${account.activeConnections ?: 0} / ${account.maxConnections}",
                        valueColor = MagicCyanGlow,
                        modifier = Modifier.weight(1f)
                    )
                }
                MetaColumn(
                    label = stringResource(R.string.hub_last_sync_label),
                    value = formatTimestampMs(account.lastSyncedAtMs),
                    valueColor = MagicTextSecondary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MagicPrimaryButton(
                    text = stringResource(R.string.action_sync_now),
                    icon = Icons.Rounded.Sync,
                    isTv = isTv,
                    onClick = { if (!isBusy) onSyncNow() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_sync_now")
                )
                MagicSecondaryButton(
                    text = stringResource(R.string.action_add_account),
                    icon = Icons.Rounded.Add,
                    isTv = isTv,
                    onClick = onAddAccount,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_add_account")
                )
            }

            MagicSecondaryButton(
                text = stringResource(R.string.action_sign_out),
                icon = Icons.Rounded.Logout,
                isTv = isTv,
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_sign_out")
            )
        }
    }
}

@Composable
private fun MetaColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MagicTextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = valueColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SyncedMetricsGrid(
    account: IptvAccountEntity,
    isTv: Boolean,
    modifier: Modifier = Modifier
) {
    if (isTv) {
        Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            MetricTile(stringResource(R.string.hub_live_categories), account.liveCategoriesCount, Icons.Rounded.Category, MagicElectricBlue, Modifier.weight(1f))
            MetricTile(stringResource(R.string.hub_live_channels), account.liveChannelsCount, Icons.Rounded.LiveTv, MagicCyanGlow, Modifier.weight(1f))
            MetricTile(stringResource(R.string.hub_movies), account.vodMoviesCount, Icons.Rounded.Movie, MagicPurple, Modifier.weight(1f))
            MetricTile(stringResource(R.string.hub_series), account.seriesCount, Icons.Rounded.VideoLibrary, MagicWarning, Modifier.weight(1f))
        }
    } else {
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(stringResource(R.string.hub_live_categories), account.liveCategoriesCount, Icons.Rounded.Category, MagicElectricBlue, Modifier.weight(1f))
                MetricTile(stringResource(R.string.hub_live_channels), account.liveChannelsCount, Icons.Rounded.LiveTv, MagicCyanGlow, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(stringResource(R.string.hub_movies), account.vodMoviesCount, Icons.Rounded.Movie, MagicPurple, Modifier.weight(1f))
                MetricTile(stringResource(R.string.hub_series), account.seriesCount, Icons.Rounded.VideoLibrary, MagicWarning, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    count: Int,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    MagicGlassCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = MagicTextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MagicTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SavedAccountRow(
    account: IptvAccountEntity,
    isTv: Boolean,
    onActivate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    MagicGlassCard(
        modifier = modifier,
        onClick = if (!account.isActive) onActivate else null
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MagicTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (account.isActive) {
                            MagicSuccess.copy(alpha = 0.16f)
                        } else {
                            MagicCardElevated
                        },
                        border = BorderStroke(
                            1.dp,
                            Brush.horizontalGradient(
                                if (account.isActive) listOf(MagicSuccess, MagicCyanGlow)
                                else listOf(MagicElectricBlue.copy(alpha = 0.4f), MagicPurple.copy(alpha = 0.4f))
                            )
                        )
                    ) {
                        Text(
                            text = when {
                                account.isActive -> stringResource(R.string.hub_active_pill)
                                account.accountType == AccountType.XTREAM -> stringResource(R.string.hub_type_xtream)
                                account.accountType == AccountType.DEMO -> stringResource(R.string.hub_type_demo)
                                else -> stringResource(R.string.hub_type_m3u)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (account.isActive) MagicSuccess else MagicTextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = if (account.accountType == AccountType.XTREAM) {
                        account.username.ifBlank { stringResource(R.string.hub_type_xtream) }
                    } else {
                        account.serverUrl
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MagicTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!account.isActive) {
                MagicSecondaryButton(
                    text = stringResource(R.string.action_switch_account),
                    icon = Icons.Rounded.PlayArrow,
                    isTv = isTv,
                    onClick = onActivate
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_account_${account.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MagicTextMuted
                )
            }
        }
    }
}
