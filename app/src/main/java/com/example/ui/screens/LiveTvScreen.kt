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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.delay
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.EpgProgramEntity
import com.example.data.local.LiveChannelEntity
import com.example.data.preferences.PlayerPreferences
import com.example.ui.CategoryFilter
import com.example.ui.EpgRefreshState
import com.example.ui.LibraryUiState
import com.example.ui.components.ChannelLogoAvatar
import com.example.ui.components.EpgHelper
import com.example.ui.components.LiveExoPlayer
import com.example.ui.components.findActivity
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCardElevated
import com.example.ui.theme.MagicCardSlate
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicPurple
import com.example.ui.theme.MagicSuccess
import com.example.ui.theme.MagicSurfaceNavy
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary
import com.example.ui.theme.MagicWarning

@Composable
fun LiveTvScreen(
    state: LibraryUiState,
    isTv: Boolean,
    onSelectFilter: (CategoryFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onPlayChannel: (LiveChannelEntity) -> Unit,
    onToggleFavorite: (LiveChannelEntity) -> Unit,
    onPreviousChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onClosePlayer: () -> Unit,
    onOpenBouquetManager: () -> Unit,
    onRefreshEpg: () -> Unit,
    onDismissEpgStatus: () -> Unit,
    modifier: Modifier = Modifier,
    playerPreferences: PlayerPreferences = PlayerPreferences(),
    effectiveFullscreen: Boolean = state.isFullscreenPlayer,
    onSetFullscreen: ((Boolean) -> Unit)? = null
) {
    val activeChannel = state.selectedChannel
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var unlockOrientationTick by remember { mutableIntStateOf(0) }

    // After forcing portrait on exit-fullscreen, unlock sensor rotation shortly so auto-rotate keeps working
    LaunchedEffect(unlockOrientationTick) {
        if (unlockOrientationTick > 0) {
            delay(700L)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val handleToggleFullscreen: () -> Unit = {
        val enteringFullscreen = !effectiveFullscreen
        if (!isTv) {
            if (enteringFullscreen) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                unlockOrientationTick++
            }
        }
        if (onSetFullscreen != null) {
            onSetFullscreen(enteringFullscreen)
        } else {
            onToggleFullscreen()
        }
    }

    val latestState by rememberUpdatedState(state)
    val latestPlayerPrefs by rememberUpdatedState(playerPreferences)
    val latestOnToggleFav by rememberUpdatedState(onToggleFavorite)
    val latestOnPrev by rememberUpdatedState(onPreviousChannel)
    val latestOnNext by rememberUpdatedState(onNextChannel)
    val latestOnToggleFs by rememberUpdatedState(handleToggleFullscreen)
    val latestOnClose by rememberUpdatedState(onClosePlayer)

    // Keep the exact same LiveExoPlayer instance alive across inline ↔ fullscreen & rotation!
    val sharedLivePlayer = remember {
        movableContentOf<LiveChannelEntity, Boolean, Modifier> { ch, full, mod ->
            LiveExoPlayer(
                channel = ch,
                isFavorite = ch.streamId in latestState.favoriteLiveIds,
                isFullscreen = full,
                onToggleFavorite = { latestOnToggleFav(ch) },
                onPreviousChannel = { latestOnPrev() },
                onNextChannel = { latestOnNext() },
                onToggleFullscreen = { latestOnToggleFs() },
                onClose = { latestOnClose() },
                modifier = mod,
                playerPreferences = latestPlayerPrefs
            )
        }
    }

    // Fullscreen Live Player Mode (manual OR auto-landscape on phone)
    if (effectiveFullscreen && activeChannel != null) {
        sharedLivePlayer(activeChannel, true, modifier.fillMaxSize())
        return
    }

    if (isTv) {
        TvLiveTvLayout(
            state = state,
            onSelectFilter = onSelectFilter,
            onSearchChange = onSearchChange,
            onPlayChannel = onPlayChannel,
            onToggleFavorite = onToggleFavorite,
            onOpenBouquetManager = onOpenBouquetManager,
            onRefreshEpg = onRefreshEpg,
            onDismissEpgStatus = onDismissEpgStatus,
            sharedLivePlayer = sharedLivePlayer,
            modifier = modifier
        )
    } else {
        MobileLiveTvLayout(
            state = state,
            onSelectFilter = onSelectFilter,
            onSearchChange = onSearchChange,
            onPlayChannel = onPlayChannel,
            onToggleFavorite = onToggleFavorite,
            onOpenBouquetManager = onOpenBouquetManager,
            onRefreshEpg = onRefreshEpg,
            onDismissEpgStatus = onDismissEpgStatus,
            sharedLivePlayer = sharedLivePlayer,
            modifier = modifier
        )
    }
}

@Composable
private fun MobileLiveTvLayout(
    state: LibraryUiState,
    onSelectFilter: (CategoryFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onPlayChannel: (LiveChannelEntity) -> Unit,
    onToggleFavorite: (LiveChannelEntity) -> Unit,
    onOpenBouquetManager: () -> Unit,
    onRefreshEpg: () -> Unit,
    onDismissEpgStatus: () -> Unit,
    sharedLivePlayer: @Composable (LiveChannelEntity, Boolean, Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MagicObsidian)
            .testTag("live_tv_mobile")
    ) {
        // Header bar
        LiveHeaderBar(
            channelCount = state.filteredLiveChannels.size,
            epgState = state.epgRefreshState,
            onOpenBouquetManager = onOpenBouquetManager,
            onRefreshEpg = onRefreshEpg
        )

        EpgStatusBanner(
            state = state.epgRefreshState,
            onDismiss = onDismissEpgStatus,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        // Active player pinned above list on mobile
        state.selectedChannel?.let { channel ->
            sharedLivePlayer(
                channel,
                false,
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
            )
            val snapshot = remember(state.epgByChannelId, channel.epgChannelId) {
                EpgHelper.resolveSnapshot(state.epgByChannelId[channel.epgChannelId.trim().lowercase()])
            }
            if (snapshot.current != null) {
                CompactNowPlayingBar(
                    program = snapshot.current,
                    progress = snapshot.progress,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
            }
        }

        // Bouquet horizontal filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                BouquetChip(
                    label = stringResource(R.string.live_filter_all),
                    selected = state.selectedCategoryFilter == CategoryFilter.All,
                    isPinned = false,
                    onClick = { onSelectFilter(CategoryFilter.All) },
                    testTag = "chip_filter_all"
                )
            }
            item {
                BouquetChip(
                    label = stringResource(R.string.live_filter_favorites),
                    selected = state.selectedCategoryFilter == CategoryFilter.Favorites,
                    isPinned = false,
                    onClick = { onSelectFilter(CategoryFilter.Favorites) },
                    testTag = "chip_filter_favorites"
                )
            }
            item {
                BouquetChip(
                    label = stringResource(R.string.live_filter_recent),
                    selected = state.selectedCategoryFilter == CategoryFilter.Recent,
                    isPinned = false,
                    onClick = { onSelectFilter(CategoryFilter.Recent) },
                    testTag = "chip_filter_recent"
                )
            }
            items(state.visibleLiveCategories, key = { it.categoryId }) { cat ->
                BouquetChip(
                    label = cat.name,
                    selected = state.selectedCategoryFilter == CategoryFilter.Bouquet(cat.categoryId),
                    isPinned = cat.isPinned,
                    onClick = { onSelectFilter(CategoryFilter.Bouquet(cat.categoryId)) },
                    testTag = "chip_bouquet_${cat.categoryId}"
                )
            }
        }

        // Search box
        ChannelSearchField(
            query = state.channelSearchQuery,
            onQueryChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        // Channels list
        ChannelListArea(
            state = state,
            onPlayChannel = onPlayChannel,
            onToggleFavorite = onToggleFavorite,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TvLiveTvLayout(
    state: LibraryUiState,
    onSelectFilter: (CategoryFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onPlayChannel: (LiveChannelEntity) -> Unit,
    onToggleFavorite: (LiveChannelEntity) -> Unit,
    onOpenBouquetManager: () -> Unit,
    onRefreshEpg: () -> Unit,
    onDismissEpgStatus: () -> Unit,
    sharedLivePlayer: @Composable (LiveChannelEntity, Boolean, Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(MagicObsidian)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("live_tv_tv"),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Column 1: Bouquets list
        Surface(
            modifier = Modifier
                .weight(0.24f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(18.dp),
            color = MagicSurfaceNavy.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MagicBorderSubtle)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.live_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MagicTextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    IconButton(
                        onClick = onOpenBouquetManager,
                        modifier = Modifier.testTag("btn_manage_bouquets_tv")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.home_manage_bouquets),
                            tint = MagicCyanGlow
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    item {
                        TvBouquetListItem(
                            label = stringResource(R.string.live_filter_all),
                            count = state.allLiveChannels.size,
                            selected = state.selectedCategoryFilter == CategoryFilter.All,
                            isPinned = false,
                            onClick = { onSelectFilter(CategoryFilter.All) }
                        )
                    }
                    item {
                        TvBouquetListItem(
                            label = stringResource(R.string.live_filter_favorites),
                            count = state.favoriteLiveChannels.size,
                            selected = state.selectedCategoryFilter == CategoryFilter.Favorites,
                            isPinned = false,
                            onClick = { onSelectFilter(CategoryFilter.Favorites) }
                        )
                    }
                    item {
                        TvBouquetListItem(
                            label = stringResource(R.string.live_filter_recent),
                            count = state.recentLiveChannels.size,
                            selected = state.selectedCategoryFilter == CategoryFilter.Recent,
                            isPinned = false,
                            onClick = { onSelectFilter(CategoryFilter.Recent) }
                        )
                    }
                    items(state.visibleLiveCategories, key = { it.categoryId }) { cat ->
                        TvBouquetListItem(
                            label = cat.name,
                            count = state.channelCountByCategory[cat.categoryId] ?: 0,
                            selected = state.selectedCategoryFilter == CategoryFilter.Bouquet(cat.categoryId),
                            isPinned = cat.isPinned,
                            onClick = { onSelectFilter(CategoryFilter.Bouquet(cat.categoryId)) }
                        )
                    }
                }
            }
        }

        // Column 2: Channels
        Column(
            modifier = Modifier
                .weight(0.38f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChannelSearchField(
                    query = state.channelSearchQuery,
                    onQueryChange = onSearchChange,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRefreshEpg,
                    enabled = state.epgRefreshState !is EpgRefreshState.Loading,
                    modifier = Modifier.testTag("btn_refresh_epg_tv")
                ) {
                    if (state.epgRefreshState is EpgRefreshState.Loading) {
                        CircularProgressIndicator(
                            color = MagicCyanGlow,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.home_refresh_epg),
                            tint = MagicCyanGlow
                        )
                    }
                }
            }

            EpgStatusBanner(
                state = state.epgRefreshState,
                onDismiss = onDismissEpgStatus
            )

            ChannelListArea(
                state = state,
                onPlayChannel = onPlayChannel,
                onToggleFavorite = onToggleFavorite,
                modifier = Modifier.weight(1f)
            )
        }

        // Column 3: Live Preview Player & EPG Schedule
        Surface(
            modifier = Modifier
                .weight(0.38f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(18.dp),
            color = MagicSurfaceNavy.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MagicBorderSubtle)
        ) {
            val activeChannel = state.selectedChannel
            if (activeChannel == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LiveTv,
                        contentDescription = null,
                        tint = MagicPurple,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.live_select_channel_prompt),
                        style = MaterialTheme.typography.titleMedium,
                        color = MagicTextSecondary
                    )
                }
            } else {
                val epgSnapshot = remember(state.epgByChannelId, activeChannel.epgChannelId) {
                    EpgHelper.resolveSnapshot(
                        state.epgByChannelId[activeChannel.epgChannelId.trim().lowercase()]
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    sharedLivePlayer(
                        activeChannel,
                        false,
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                    )

                    Text(
                        text = activeChannel.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MagicTextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (epgSnapshot.current == null && epgSnapshot.upcoming.isEmpty()) {
                        Text(
                            text = stringResource(R.string.epg_no_data),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MagicTextMuted
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            epgSnapshot.current?.let { current ->
                                item {
                                    EpgScheduleCard(
                                        badge = stringResource(R.string.epg_now_playing),
                                        program = current,
                                        progress = epgSnapshot.progress,
                                        isCurrent = true
                                    )
                                }
                            }
                            if (epgSnapshot.upcoming.isNotEmpty()) {
                                item {
                                    Text(
                                        text = stringResource(R.string.epg_up_next),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MagicTextSecondary,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                items(epgSnapshot.upcoming, key = { it.startEpochSec }) { prog ->
                                    EpgScheduleCard(
                                        badge = EpgHelper.formatTime(prog.startEpochSec),
                                        program = prog,
                                        progress = null,
                                        isCurrent = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveHeaderBar(
    channelCount: Int,
    epgState: EpgRefreshState,
    onOpenBouquetManager: () -> Unit,
    onRefreshEpg: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.live_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MagicTextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.live_channels_count, channelCount),
                style = MaterialTheme.typography.labelMedium,
                color = MagicTextMuted
            )
        }
        IconButton(
            onClick = onOpenBouquetManager,
            modifier = Modifier.testTag("btn_manage_bouquets")
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.home_manage_bouquets),
                tint = MagicCyanGlow
            )
        }
        IconButton(
            onClick = onRefreshEpg,
            enabled = epgState !is EpgRefreshState.Loading,
            modifier = Modifier.testTag("btn_refresh_epg")
        ) {
            if (epgState is EpgRefreshState.Loading) {
                CircularProgressIndicator(
                    color = MagicCyanGlow,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.home_refresh_epg),
                    tint = MagicCyanGlow
                )
            }
        }
    }
}

@Composable
fun EpgStatusBanner(
    state: EpgRefreshState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state is EpgRefreshState.Idle) return
    val (message, color) = when (state) {
        EpgRefreshState.Loading -> stringResource(R.string.epg_loading) to MagicCyanGlow
        is EpgRefreshState.Success -> stringResource(R.string.epg_updated, state.count) to MagicSuccess
        EpgRefreshState.Unavailable -> stringResource(R.string.epg_unavailable) to MagicWarning
        EpgRefreshState.Failed -> stringResource(R.string.epg_failed) to Color(0xFFFF7A90)
        EpgRefreshState.Idle -> "" to MagicTextSecondary
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                modifier = Modifier.weight(1f)
            )
            if (state !is EpgRefreshState.Loading) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = color,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = { Text(stringResource(R.string.live_search_hint)) },
        leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = MagicTextMuted)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        Icons.Rounded.Clear,
                        contentDescription = stringResource(R.string.action_clear),
                        tint = MagicTextMuted
                    )
                }
            }
        },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MagicElectricBlue,
            unfocusedBorderColor = MagicBorderSubtle,
            focusedContainerColor = MagicSurfaceNavy,
            unfocusedContainerColor = MagicSurfaceNavy,
            focusedTextColor = MagicTextPrimary,
            unfocusedTextColor = MagicTextPrimary,
            focusedPlaceholderColor = MagicTextMuted,
            unfocusedPlaceholderColor = MagicTextMuted
        ),
        modifier = modifier.testTag("input_live_search")
    )
}

@Composable
private fun ChannelListArea(
    state: LibraryUiState,
    onPlayChannel: (LiveChannelEntity) -> Unit,
    onToggleFavorite: (LiveChannelEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.filteredLiveChannels.isEmpty()) {
        val emptyMsg = when (state.selectedCategoryFilter) {
            CategoryFilter.Favorites -> R.string.live_no_favorites
            CategoryFilter.Recent -> R.string.live_no_recent
            else -> R.string.live_no_channels
        }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(emptyMsg),
                style = MaterialTheme.typography.bodyMedium,
                color = MagicTextMuted
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.filteredLiveChannels, key = { it.streamId }) { channel ->
                val isPlaying = state.selectedChannel?.streamId == channel.streamId
                val isFav = channel.streamId in state.favoriteLiveIds
                val epgSnapshot = remember(state.epgByChannelId, channel.epgChannelId) {
                    EpgHelper.resolveSnapshot(
                        state.epgByChannelId[channel.epgChannelId.trim().lowercase()]
                    )
                }

                LiveChannelRow(
                    channel = channel,
                    isPlaying = isPlaying,
                    isFavorite = isFav,
                    nowProgram = epgSnapshot.current,
                    progress = epgSnapshot.progress,
                    onClick = { onPlayChannel(channel) },
                    onToggleFavorite = { onToggleFavorite(channel) }
                )
            }
        }
    }
}

@Composable
private fun LiveChannelRow(
    channel: LiveChannelEntity,
    isPlaying: Boolean,
    isFavorite: Boolean,
    nowProgram: EpgProgramEntity?,
    progress: Float,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("channel_row_${channel.streamId}"),
        shape = RoundedCornerShape(14.dp),
        color = if (isPlaying) MagicCardElevated else MagicCardSlate.copy(alpha = 0.85f),
        border = BorderStroke(
            width = if (isPlaying) 1.5.dp else 1.dp,
            color = if (isPlaying) MagicElectricBlue else MagicBorderSubtle.copy(alpha = 0.7f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChannelLogoAvatar(
                name = channel.name,
                logoUrl = channel.streamIcon,
                size = 46.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (channel.num > 0) {
                        Text(
                            text = "${channel.num}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPlaying) MagicCyanGlow else MagicTextMuted,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MagicTextPrimary,
                        fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (nowProgram != null) {
                    Text(
                        text = nowProgram.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = MagicTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = MagicElectricBlue,
                        trackColor = MagicBorderSubtle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("btn_fav_${channel.streamId}")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(
                        if (isFavorite) R.string.player_favorite_remove else R.string.player_favorite_add
                    ),
                    tint = if (isFavorite) Color(0xFFFF5C8A) else MagicTextMuted
                )
            }
        }
    }
}

@Composable
private fun BouquetChip(
    label: String,
    selected: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MagicElectricBlue else MagicSurfaceNavy,
        border = BorderStroke(
            1.dp,
            when {
                selected -> MagicCyanGlow
                isPinned -> MagicPurple.copy(alpha = 0.7f)
                else -> MagicBorderSubtle
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isPinned) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = stringResource(R.string.bouquet_badge_pinned),
                    tint = if (selected) Color.White else MagicCyanGlow,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else MagicTextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TvBouquetListItem(
    label: String,
    count: Int,
    selected: Boolean,
    isPinned: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MagicElectricBlue.copy(alpha = 0.25f) else Color.Transparent,
        border = if (selected) BorderStroke(1.5.dp, MagicCyanGlow) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isPinned) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = stringResource(R.string.bouquet_badge_pinned),
                    tint = MagicCyanGlow,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) MagicTextPrimary else MagicTextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MagicCyanGlow else MagicTextMuted
            )
        }
    }
}

@Composable
private fun CompactNowPlayingBar(
    program: EpgProgramEntity,
    progress: Float,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${stringResource(R.string.epg_now_playing)}: ${program.title}",
                style = MaterialTheme.typography.labelMedium,
                color = MagicCyanGlow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = EpgHelper.formatTimeRange(program.startEpochSec, program.endEpochSec),
                style = MaterialTheme.typography.labelSmall,
                color = MagicTextMuted
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            color = MagicElectricBlue,
            trackColor = MagicBorderSubtle,
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

@Composable
private fun EpgScheduleCard(
    badge: String,
    program: EpgProgramEntity,
    progress: Float?,
    isCurrent: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (isCurrent) MagicCardElevated else MagicCardSlate.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, if (isCurrent) MagicElectricBlue.copy(alpha = 0.6f) else MagicBorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCurrent) MagicCyanGlow else MagicTextMuted,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = EpgHelper.formatTimeRange(program.startEpochSec, program.endEpochSec),
                    style = MaterialTheme.typography.labelSmall,
                    color = MagicTextMuted
                )
            }
            Text(
                text = program.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MagicTextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (program.description.isNotBlank()) {
                Text(
                    text = program.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MagicTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = MagicElectricBlue,
                    trackColor = MagicBorderSubtle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}
