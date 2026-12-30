package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.CategoryEntity
import com.example.data.local.IptvAccountEntity
import com.example.data.local.LiveChannelEntity
import com.example.ui.EpgRefreshState
import com.example.ui.LibraryUiState
import com.example.ui.components.ChannelLogoAvatar
import com.example.ui.components.MagicGlassCard
import com.example.ui.components.MagicHeroBackground
import com.example.ui.components.MagicLogoMark
import com.example.ui.components.MagicPrimaryButton
import com.example.ui.components.MagicSecondaryButton
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicBrandSweep
import com.example.ui.theme.MagicCardElevated
import com.example.ui.theme.MagicCardSlate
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
fun HomeDashboardScreen(
    account: IptvAccountEntity,
    state: LibraryUiState,
    isTv: Boolean,
    onOpenLiveTv: () -> Unit,
    onOpenMovies: () -> Unit,
    onOpenSeries: () -> Unit,
    onResumeLastWatched: () -> Unit,
    onPlayChannel: (LiveChannelEntity) -> Unit,
    onOpenBouquet: (String) -> Unit,
    onOpenBouquetManager: () -> Unit,
    onRefreshEpg: () -> Unit,
    onDismissEpgStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MagicObsidian)
            .testTag(if (isTv) "home_dashboard_tv" else "home_dashboard_mobile")
    ) {
        MagicHeroBackground(
            modifier = Modifier.fillMaxSize(),
            scrimAlpha = if (isTv) 0.72f else 0.80f
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = if (isTv) 32.dp else 16.dp,
                vertical = if (isTv) 20.dp else 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1140.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MagicLogoMark(size = if (isTv) 50.dp else 44.dp)
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.merge(
                                    TextStyle(brush = MagicBrandSweep, fontWeight = FontWeight.ExtraBold)
                                )
                            )
                            Text(
                                text = account.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MagicSuccess,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Hero Spotlight Card (Real Last Watched Channel OR Active Account CTA)
            item {
                val lastWatched = state.lastWatchedLive
                MagicGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1140.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (lastWatched != null) {
                            Text(
                                text = stringResource(R.string.home_continue_watching),
                                style = MaterialTheme.typography.labelLarge,
                                color = MagicCyanGlow,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ChannelLogoAvatar(
                                    name = lastWatched.title,
                                    logoUrl = lastWatched.posterUrl,
                                    size = if (isTv) 62.dp else 54.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lastWatched.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MagicTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = account.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MagicTextSecondary
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MagicPrimaryButton(
                                    text = stringResource(R.string.home_watch_now),
                                    icon = Icons.Rounded.PlayArrow,
                                    isTv = isTv,
                                    onClick = onResumeLastWatched,
                                    modifier = Modifier.testTag("btn_home_watch_now")
                                )
                                MagicSecondaryButton(
                                    text = stringResource(R.string.home_browse_live),
                                    icon = Icons.Rounded.LiveTv,
                                    isTv = isTv,
                                    onClick = onOpenLiveTv,
                                    modifier = Modifier.testTag("btn_home_open_live")
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.home_welcome_account, account.name),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MagicTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (state.allLiveChannels.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.home_no_live_yet),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MagicTextSecondary
                                )
                            }
                            MagicPrimaryButton(
                                text = stringResource(R.string.home_browse_live),
                                icon = Icons.Rounded.LiveTv,
                                isTv = isTv,
                                onClick = onOpenLiveTv,
                                modifier = Modifier.testTag("btn_home_open_live")
                            )
                        }
                    }
                }
            }

            // Quick Actions: Order Bouquets & Refresh EPG
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1140.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MagicSecondaryButton(
                            text = stringResource(R.string.home_manage_bouquets),
                            icon = Icons.Rounded.Tune,
                            isTv = isTv,
                            onClick = onOpenBouquetManager,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_home_manage_bouquets")
                        )
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = state.epgRefreshState !is EpgRefreshState.Loading) {
                                    onRefreshEpg()
                                }
                                .testTag("btn_home_refresh_epg"),
                            shape = RoundedCornerShape(14.dp),
                            color = MagicCardSlate.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, MagicBorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(if (isTv) 52.dp else 48.dp)
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (state.epgRefreshState is EpgRefreshState.Loading) {
                                    CircularProgressIndicator(
                                        color = MagicCyanGlow,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = MagicCyanGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.home_refresh_epg),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MagicTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    EpgStatusBanner(
                        state = state.epgRefreshState,
                        onDismiss = onDismissEpgStatus
                    )
                }
            }

            // Live Bouquets Row (Honors custom user pin & ordering!)
            if (state.visibleLiveCategories.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1140.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.home_top_bouquets),
                                style = MaterialTheme.typography.titleLarge,
                                color = MagicTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = onOpenBouquetManager) {
                                Text(
                                    text = stringResource(R.string.home_manage_bouquets),
                                    color = MagicCyanGlow
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.visibleLiveCategories.take(18), key = { it.categoryId }) { cat ->
                                BouquetPreviewCard(
                                    category = cat,
                                    count = state.channelCountByCategory[cat.categoryId] ?: 0,
                                    onClick = { onOpenBouquet(cat.categoryId) }
                                )
                            }
                        }
                    }
                }
            }

            // Favorite Channels Row
            if (state.favoriteLiveChannels.isNotEmpty()) {
                item {
                    ChannelHorizontalRow(
                        title = stringResource(R.string.home_favorites_row),
                        channels = state.favoriteLiveChannels.take(16),
                        onPlayChannel = onPlayChannel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1140.dp)
                    )
                }
            }

            // Recently Watched Row
            if (state.recentLiveChannels.isNotEmpty()) {
                item {
                    ChannelHorizontalRow(
                        title = stringResource(R.string.home_recent_row),
                        channels = state.recentLiveChannels.take(16),
                        onPlayChannel = onPlayChannel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1140.dp)
                    )
                }
            }

            // Synced Library Summary Cards (Real server counts + honest Stage 4 badge)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1140.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_library_overview),
                        style = MaterialTheme.typography.titleLarge,
                        color = MagicTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LibraryCountCard(
                            title = stringResource(R.string.hub_live_channels),
                            count = state.allLiveChannels.size,
                            icon = Icons.Rounded.LiveTv,
                            accent = MagicCyanGlow,
                            badge = null,
                            onClick = onOpenLiveTv,
                            modifier = Modifier.weight(1f)
                        )
                        LibraryCountCard(
                            title = stringResource(R.string.hub_movies),
                            count = state.movies.size,
                            icon = Icons.Rounded.Movie,
                            accent = MagicPurple,
                            badge = null,
                            onClick = onOpenMovies,
                            modifier = Modifier.weight(1f)
                        )
                        LibraryCountCard(
                            title = stringResource(R.string.hub_series),
                            count = state.series.size,
                            icon = Icons.Rounded.VideoLibrary,
                            accent = MagicWarning,
                            badge = null,
                            onClick = onOpenSeries,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BouquetPreviewCard(
    category: CategoryEntity,
    count: Int,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(164.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_bouquet_${category.categoryId}"),
        shape = RoundedCornerShape(16.dp),
        color = if (category.isPinned) MagicCardElevated else MagicCardSlate.copy(alpha = 0.88f),
        border = BorderStroke(
            width = 1.dp,
            color = if (category.isPinned) MagicPurple.copy(alpha = 0.75f) else MagicBorderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    if (category.isPinned) {
                        Brush.linearGradient(
                            listOf(MagicPurple.copy(alpha = 0.18f), MagicElectricBlue.copy(alpha = 0.12f))
                        )
                    } else {
                        Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (category.isPinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = stringResource(R.string.bouquet_badge_pinned),
                        tint = MagicCyanGlow,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MagicTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = stringResource(R.string.live_channels_count, count),
                style = MaterialTheme.typography.labelSmall,
                color = if (category.isPinned) MagicCyanGlow else MagicTextMuted
            )
        }
    }
}

@Composable
private fun ChannelHorizontalRow(
    title: String,
    channels: List<LiveChannelEntity>,
    onPlayChannel: (LiveChannelEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MagicTextPrimary,
            fontWeight = FontWeight.Bold
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(channels, key = { it.streamId }) { channel ->
                Surface(
                    modifier = Modifier
                        .width(128.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onPlayChannel(channel) },
                    shape = RoundedCornerShape(16.dp),
                    color = MagicCardSlate.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MagicBorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChannelLogoAvatar(
                            name = channel.name,
                            logoUrl = channel.streamIcon,
                            size = 52.dp
                        )
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = MagicTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryCountCard(
    title: String,
    count: Int,
    icon: ImageVector,
    accent: Color,
    badge: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = MagicCardSlate.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MagicBorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                if (badge != null) {
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = MagicTextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MagicTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
