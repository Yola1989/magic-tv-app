package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.example.R
import com.example.data.local.IptvAccountEntity
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.DefaultAspectPreference
import com.example.data.preferences.InterfaceMode
import com.example.data.preferences.PreferredAudioLanguage
import com.example.ui.AccountsUiState
import com.example.ui.AppTab
import com.example.ui.AuthViewModel
import com.example.ui.LibraryUiState
import com.example.ui.LibraryViewModel
import com.example.ui.MainUiState
import com.example.ui.VodUiState
import com.example.ui.VodViewModel
import com.example.ui.components.VodExoPlayer
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicDeepNavy
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary

private data class NavEntry(
    val tab: AppTab,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
)

private val mainNavEntries = listOf(
    NavEntry(AppTab.HOME, R.string.nav_home, Icons.Rounded.Home, "nav_home"),
    NavEntry(AppTab.LIVE, R.string.nav_live, Icons.Rounded.LiveTv, "nav_live"),
    NavEntry(AppTab.MOVIES, R.string.nav_movies, Icons.Rounded.Movie, "nav_movies"),
    NavEntry(AppTab.SERIES, R.string.nav_series, Icons.Rounded.VideoLibrary, "nav_series"),
    NavEntry(AppTab.ACCOUNTS, R.string.nav_accounts, Icons.Rounded.AccountCircle, "nav_accounts")
)

@Composable
fun MainShellScreen(
    mainState: MainUiState,
    accountsState: AccountsUiState,
    libraryState: LibraryUiState,
    vodState: VodUiState,
    activeAccount: IptvAccountEntity,
    authViewModel: AuthViewModel,
    libraryViewModel: LibraryViewModel,
    vodViewModel: VodViewModel,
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
    val hasActiveVodOverlay = vodState.activePlayback != null ||
        vodState.selectedMovie != null ||
        vodState.selectedSeries != null

    // Handle back cleanly across tabs when not inside detail/player overlay
    BackHandler(enabled = !libraryState.isFullscreenPlayer && !hasActiveVodOverlay && libraryState.selectedTab != AppTab.HOME) {
        libraryViewModel.selectTab(AppTab.HOME)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MagicObsidian)
    ) {
        val isTv = mainState.deviceProfile.resolveUseTvLayout(
            mode = mainState.interfaceMode,
            availableWidthDp = maxWidth.value.toInt()
        )
        val isLandscape = maxWidth > maxHeight
        val isAutoLandscapeLive = !isTv &&
            isLandscape &&
            libraryState.selectedTab == AppTab.LIVE &&
            libraryState.selectedChannel != null &&
            !hasActiveVodOverlay
        val isFullscreen = libraryState.isFullscreenPlayer || isAutoLandscapeLive || vodState.activePlayback != null
        val showChrome = !isFullscreen && !hasActiveVodOverlay

        val content: @Composable () -> Unit = {
            when {
                vodState.activePlayback != null -> VodExoPlayer(
                    session = vodState.activePlayback,
                    onSaveProgress = vodViewModel::saveProgress,
                    onPlayNextEpisode = vodViewModel::playNextEpisode,
                    onClose = vodViewModel::closePlayback,
                    playerPreferences = mainState.playerPreferences
                )
                vodState.selectedMovie != null -> MovieDetailScreen(
                    movie = vodState.selectedMovie,
                    details = vodState.movieDetails,
                    isLoading = vodState.isLoadingMovieDetails,
                    isFavorite = vodState.selectedMovie.streamId in vodState.favoriteMovieIds,
                    watchHistory = vodState.movieWatchHistory[vodState.selectedMovie.streamId],
                    isTv = isTv,
                    onPlay = vodViewModel::playMovie,
                    onToggleFavorite = { vodViewModel.toggleFavoriteMovie(vodState.selectedMovie) },
                    onBack = vodViewModel::closeMovieDetail
                )
                vodState.selectedSeries != null -> SeriesDetailScreen(
                    series = vodState.selectedSeries,
                    details = vodState.seriesDetails,
                    isLoading = vodState.isLoadingSeriesDetails,
                    isFavorite = vodState.selectedSeries.seriesId in vodState.favoriteSeriesIds,
                    selectedSeasonNumber = vodState.selectedSeasonNumber,
                    watchHistory = vodState.seriesWatchHistory[vodState.selectedSeries.seriesId],
                    isTv = isTv,
                    onSelectSeason = vodViewModel::selectSeason,
                    onPlayEpisode = { ep -> vodViewModel.playEpisode(ep, fromBeginning = false) },
                    onToggleFavorite = { vodViewModel.toggleFavoriteSeries(vodState.selectedSeries) },
                    onBack = vodViewModel::closeSeriesDetail
                )
                else -> ActiveTabContent(
                    mainState = mainState,
                    accountsState = accountsState,
                    libraryState = libraryState,
                    vodState = vodState,
                    activeAccount = activeAccount,
                    isTv = isTv,
                    authViewModel = authViewModel,
                    libraryViewModel = libraryViewModel,
                    vodViewModel = vodViewModel,
                    onSelectLanguage = onSelectLanguage,
                    onSelectMode = onSelectMode,
                    onSelectDefaultAspect = onSelectDefaultAspect,
                    onToggleAutoNext = onToggleAutoNext,
                    onToggleSubtitlesDefault = onToggleSubtitlesDefault,
                    onSelectPreferredAudio = onSelectPreferredAudio,
                    onClearImageCache = onClearImageCache,
                    onClearEpgCache = onClearEpgCache,
                    onDismissSettingsNotice = onDismissSettingsNotice,
                    onOpenAbout = onOpenAbout,
                    effectiveFullscreen = isFullscreen
                )
            }
        }

        if (isTv) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (!isFullscreen) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier)
            ) {
                if (showChrome) {
                    NavigationRail(
                        containerColor = MagicDeepNavy,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        mainNavEntries.forEach { entry ->
                            val selected = libraryState.selectedTab == entry.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { libraryViewModel.selectTab(entry.tab) },
                                icon = { Icon(entry.icon, contentDescription = stringResource(entry.labelRes)) },
                                label = {
                                    Text(
                                        text = stringResource(entry.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MagicCyanGlow,
                                    selectedTextColor = MagicTextPrimary,
                                    indicatorColor = MagicElectricBlue.copy(alpha = 0.22f),
                                    unselectedIconColor = MagicTextMuted,
                                    unselectedTextColor = MagicTextMuted
                                ),
                                modifier = Modifier.testTag(entry.testTag)
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    content()
                }
            }
        } else {
            Scaffold(
                containerColor = MagicObsidian,
                contentWindowInsets = if (!isFullscreen) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showChrome) {
                        NavigationBar(
                            containerColor = MagicDeepNavy,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            mainNavEntries.forEach { entry ->
                                val selected = libraryState.selectedTab == entry.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { libraryViewModel.selectTab(entry.tab) },
                                    icon = { Icon(entry.icon, contentDescription = stringResource(entry.labelRes)) },
                                    label = {
                                        Text(
                                            text = stringResource(entry.labelRes),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MagicCyanGlow,
                                        selectedTextColor = MagicTextPrimary,
                                        indicatorColor = MagicElectricBlue.copy(alpha = 0.22f),
                                        unselectedIconColor = MagicTextMuted,
                                        unselectedTextColor = MagicTextMuted
                                    ),
                                    modifier = Modifier.testTag(entry.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    content()
                }
            }
        }

        if (libraryState.showCategoryManager) {
            CategoryManagerDialog(
                categories = libraryState.allLiveCategories,
                channelCounts = libraryState.channelCountByCategory,
                searchQuery = libraryState.bouquetSearchQuery,
                isTv = isTv,
                onSearchChange = libraryViewModel::updateBouquetSearch,
                onTogglePin = libraryViewModel::toggleCategoryPin,
                onToggleHidden = libraryViewModel::toggleCategoryHidden,
                onMoveUp = libraryViewModel::moveCategoryUp,
                onMoveDown = libraryViewModel::moveCategoryDown,
                onResetOrder = libraryViewModel::resetCategoryOrder,
                onDismiss = libraryViewModel::closeCategoryManager
            )
        }
    }
}

@Composable
private fun ActiveTabContent(
    mainState: MainUiState,
    accountsState: AccountsUiState,
    libraryState: LibraryUiState,
    vodState: VodUiState,
    activeAccount: IptvAccountEntity,
    isTv: Boolean,
    authViewModel: AuthViewModel,
    libraryViewModel: LibraryViewModel,
    vodViewModel: VodViewModel,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectMode: (InterfaceMode) -> Unit,
    onSelectDefaultAspect: (DefaultAspectPreference) -> Unit,
    onToggleAutoNext: (Boolean) -> Unit,
    onToggleSubtitlesDefault: (Boolean) -> Unit,
    onSelectPreferredAudio: (PreferredAudioLanguage) -> Unit,
    onClearImageCache: () -> Unit,
    onClearEpgCache: () -> Unit,
    onDismissSettingsNotice: () -> Unit,
    onOpenAbout: () -> Unit,
    effectiveFullscreen: Boolean = libraryState.isFullscreenPlayer
) {
    when (libraryState.selectedTab) {
        AppTab.HOME -> HomeDashboardScreen(
            account = activeAccount,
            state = libraryState,
            isTv = isTv,
            onOpenLiveTv = { libraryViewModel.selectTab(AppTab.LIVE) },
            onOpenMovies = { libraryViewModel.selectTab(AppTab.MOVIES) },
            onOpenSeries = { libraryViewModel.selectTab(AppTab.SERIES) },
            onResumeLastWatched = libraryViewModel::resumeLastWatchedLive,
            onPlayChannel = { ch -> libraryViewModel.playChannel(ch, openLiveTab = true) },
            onOpenBouquet = libraryViewModel::openBouquetInLiveTv,
            onOpenBouquetManager = libraryViewModel::openCategoryManager,
            onRefreshEpg = libraryViewModel::refreshEpg,
            onDismissEpgStatus = libraryViewModel::dismissEpgStatus
        )

        AppTab.LIVE -> LiveTvScreen(
            state = libraryState,
            isTv = isTv,
            onSelectFilter = libraryViewModel::selectCategoryFilter,
            onSearchChange = libraryViewModel::updateChannelSearch,
            onPlayChannel = { ch -> libraryViewModel.playChannel(ch, openLiveTab = false) },
            onToggleFavorite = libraryViewModel::toggleFavorite,
            onPreviousChannel = libraryViewModel::playPreviousChannel,
            onNextChannel = libraryViewModel::playNextChannel,
            onToggleFullscreen = libraryViewModel::toggleFullscreen,
            onClosePlayer = libraryViewModel::stopChannel,
            onOpenBouquetManager = libraryViewModel::openCategoryManager,
            onRefreshEpg = libraryViewModel::refreshEpg,
            onDismissEpgStatus = libraryViewModel::dismissEpgStatus,
            playerPreferences = mainState.playerPreferences,
            effectiveFullscreen = effectiveFullscreen,
            onSetFullscreen = libraryViewModel::setFullscreen
        )

        AppTab.MOVIES -> MoviesScreen(
            state = vodState,
            isTv = isTv,
            onSelectFilter = vodViewModel::selectVodFilter,
            onSearchChange = vodViewModel::updateMovieSearch,
            onOpenMovie = vodViewModel::openMovie,
            onOpenSearch = { libraryViewModel.selectTab(AppTab.SEARCH) }
        )

        AppTab.SERIES -> SeriesScreen(
            state = vodState,
            isTv = isTv,
            onSelectFilter = vodViewModel::selectSeriesFilter,
            onSearchChange = vodViewModel::updateSeriesSearch,
            onOpenSeries = vodViewModel::openSeries,
            onOpenSearch = { libraryViewModel.selectTab(AppTab.SEARCH) }
        )

        AppTab.SEARCH -> GlobalSearchScreen(
            state = libraryState,
            onQueryChange = libraryViewModel::updateGlobalSearch,
            onPlayLiveChannel = { ch -> libraryViewModel.playChannel(ch, openLiveTab = true) },
            onOpenMovie = vodViewModel::openMovie,
            onOpenSeries = vodViewModel::openSeries
        )

        AppTab.ACCOUNTS -> AccountsHubScreen(
            mainState = mainState,
            accountsState = accountsState,
            activeAccount = activeAccount,
            authViewModel = authViewModel,
            onSelectLanguage = onSelectLanguage,
            onSelectMode = onSelectMode,
            onSelectDefaultAspect = onSelectDefaultAspect,
            onToggleAutoNext = onToggleAutoNext,
            onToggleSubtitlesDefault = onToggleSubtitlesDefault,
            onSelectPreferredAudio = onSelectPreferredAudio,
            onClearImageCache = onClearImageCache,
            onClearEpgCache = onClearEpgCache,
            onDismissSettingsNotice = onDismissSettingsNotice,
            onOpenAbout = onOpenAbout
        )
    }
}
