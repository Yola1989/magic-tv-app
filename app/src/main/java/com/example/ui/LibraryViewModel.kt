package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MagicTvApplication
import com.example.data.local.CategoryEntity
import com.example.data.local.ContentType
import com.example.data.local.EpgProgramEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.IptvAccountEntity
import com.example.data.local.LiveChannelEntity
import com.example.data.local.SeriesEntity
import com.example.data.local.VodMovieEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.repository.EpgRefreshResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    HOME,
    LIVE,
    MOVIES,
    SERIES,
    SEARCH,
    ACCOUNTS
}

sealed interface CategoryFilter {
    data object All : CategoryFilter
    data object Favorites : CategoryFilter
    data object Recent : CategoryFilter
    data class Bouquet(val categoryId: String) : CategoryFilter
}

sealed interface EpgRefreshState {
    data object Idle : EpgRefreshState
    data object Loading : EpgRefreshState
    data class Success(val count: Int) : EpgRefreshState
    data object Unavailable : EpgRefreshState
    data object Failed : EpgRefreshState
}

data class LibraryUiState(
    val activeAccount: IptvAccountEntity? = null,
    val selectedTab: AppTab = AppTab.HOME,
    val visibleLiveCategories: List<CategoryEntity> = emptyList(),
    val allLiveCategories: List<CategoryEntity> = emptyList(),
    val channelCountByCategory: Map<String, Int> = emptyMap(),
    val allLiveChannels: List<LiveChannelEntity> = emptyList(),
    val filteredLiveChannels: List<LiveChannelEntity> = emptyList(),
    val favoriteLiveIds: Set<String> = emptySet(),
    val favoriteLiveChannels: List<LiveChannelEntity> = emptyList(),
    val recentLiveChannels: List<LiveChannelEntity> = emptyList(),
    val lastWatchedLive: WatchHistoryEntity? = null,
    val movies: List<VodMovieEntity> = emptyList(),
    val series: List<SeriesEntity> = emptyList(),
    val epgByChannelId: Map<String, List<EpgProgramEntity>> = emptyMap(),
    val selectedCategoryFilter: CategoryFilter = CategoryFilter.All,
    val channelSearchQuery: String = "",
    val globalSearchQuery: String = "",
    val bouquetSearchQuery: String = "",
    val selectedChannel: LiveChannelEntity? = null,
    val isFullscreenPlayer: Boolean = false,
    val showCategoryManager: Boolean = false,
    val epgRefreshState: EpgRefreshState = EpgRefreshState.Idle,
    val infoBannerMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as MagicTvApplication).container.iptvRepository

    private val selectedTab = MutableStateFlow(AppTab.HOME)
    private val selectedCategoryFilter = MutableStateFlow<CategoryFilter>(CategoryFilter.All)
    private val channelSearchQuery = MutableStateFlow("")
    private val globalSearchQuery = MutableStateFlow("")
    private val bouquetSearchQuery = MutableStateFlow("")
    private val selectedChannel = MutableStateFlow<LiveChannelEntity?>(null)
    private val isFullscreenPlayer = MutableStateFlow(false)
    private val showCategoryManager = MutableStateFlow(false)
    private val epgRefreshState = MutableStateFlow<EpgRefreshState>(EpgRefreshState.Idle)

    private var lastAccountId: Long? = null

    private val activeAccountIdFlow = repository.activeAccountFlow
        .map { it?.id }
        .distinctUntilChanged()

    private val catalogBundleFlow = activeAccountIdFlow.flatMapLatest { accountId ->
        if (accountId == null) {
            flowOf(CatalogBundle())
        } else {
            combine(
                repository.observeCategories(accountId, ContentType.LIVE),
                repository.observeVisibleCategories(accountId, ContentType.LIVE),
                repository.observeAllLiveChannels(accountId),
                repository.observeFavorites(accountId),
                repository.observeWatchHistory(accountId),
                repository.observeLastWatchedLive(accountId),
                repository.observeAllMovies(accountId),
                repository.observeAllSeries(accountId),
                repository.observeUpcomingEpg(accountId)
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val allCats = values[0] as List<CategoryEntity>
                @Suppress("UNCHECKED_CAST")
                val visibleCats = values[1] as List<CategoryEntity>
                @Suppress("UNCHECKED_CAST")
                val channels = values[2] as List<LiveChannelEntity>
                @Suppress("UNCHECKED_CAST")
                val favorites = values[3] as List<FavoriteEntity>
                @Suppress("UNCHECKED_CAST")
                val history = values[4] as List<WatchHistoryEntity>
                val lastLive = values[5] as WatchHistoryEntity?
                @Suppress("UNCHECKED_CAST")
                val movies = values[6] as List<VodMovieEntity>
                @Suppress("UNCHECKED_CAST")
                val series = values[7] as List<SeriesEntity>
                @Suppress("UNCHECKED_CAST")
                val epg = values[8] as List<EpgProgramEntity>

                val favLiveIds = favorites
                    .asSequence()
                    .filter { it.contentType == ContentType.LIVE }
                    .map { it.itemId }
                    .toSet()

                val channelById = channels.associateBy { it.streamId }

                val favoriteLiveChannels = favorites
                    .asSequence()
                    .filter { it.contentType == ContentType.LIVE }
                    .mapNotNull { channelById[it.itemId] }
                    .toList()

                val recentLiveChannels = history
                    .asSequence()
                    .filter { it.contentType == ContentType.LIVE }
                    .mapNotNull { channelById[it.itemId] }
                    .toList()

                val hiddenCategoryIds = allCats
                    .asSequence()
                    .filter { it.isHidden }
                    .map { it.categoryId }
                    .toSet()

                val visibleChannels = if (hiddenCategoryIds.isEmpty()) {
                    channels
                } else {
                    channels.filterNot { it.categoryId in hiddenCategoryIds }
                }

                val countsByCat = channels.groupingBy { it.categoryId }.eachCount()
                val epgMap = epg.groupBy { it.epgChannelId.trim().lowercase() }

                CatalogBundle(
                    allLiveCategories = allCats,
                    visibleLiveCategories = visibleCats,
                    allLiveChannels = channels,
                    visibleLiveChannels = visibleChannels,
                    favoriteLiveIds = favLiveIds,
                    favoriteLiveChannels = favoriteLiveChannels,
                    recentLiveChannels = recentLiveChannels,
                    hiddenCategoryIds = hiddenCategoryIds,
                    channelCountByCategory = countsByCat,
                    lastWatchedLive = lastLive,
                    movies = movies,
                    series = series,
                    epgByChannelId = epgMap
                )
            }
        }
    }.flowOn(kotlinx.coroutines.Dispatchers.Default)

    private val uiControlsFlow = combine(
        selectedTab,
        selectedCategoryFilter,
        channelSearchQuery,
        globalSearchQuery,
        bouquetSearchQuery,
        selectedChannel,
        isFullscreenPlayer,
        showCategoryManager,
        epgRefreshState
    ) { values ->
        UiControls(
            selectedTab = values[0] as AppTab,
            selectedCategoryFilter = values[1] as CategoryFilter,
            channelSearchQuery = values[2] as String,
            globalSearchQuery = values[3] as String,
            bouquetSearchQuery = values[4] as String,
            selectedChannel = values[5] as LiveChannelEntity?,
            isFullscreenPlayer = values[6] as Boolean,
            showCategoryManager = values[7] as Boolean,
            epgRefreshState = values[8] as EpgRefreshState
        )
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.activeAccountFlow,
        catalogBundleFlow,
        uiControlsFlow
    ) { account, bundle, controls ->
        if (account?.id != lastAccountId) {
            lastAccountId = account?.id
            if (controls.selectedChannel != null || controls.isFullscreenPlayer) {
                selectedChannel.value = null
                isFullscreenPlayer.value = false
                selectedCategoryFilter.value = CategoryFilter.All
                epgRefreshState.value = EpgRefreshState.Idle
            }
        }

        val activeFilter = when (val f = controls.selectedCategoryFilter) {
            is CategoryFilter.Bouquet -> {
                if (f.categoryId in bundle.hiddenCategoryIds) CategoryFilter.All else f
            }
            else -> f
        }

        val baseList = when (activeFilter) {
            CategoryFilter.All -> bundle.visibleLiveChannels
            CategoryFilter.Favorites -> bundle.favoriteLiveChannels
            CategoryFilter.Recent -> bundle.recentLiveChannels
            is CategoryFilter.Bouquet -> bundle.allLiveChannels.filter { it.categoryId == activeFilter.categoryId }
        }

        val query = controls.channelSearchQuery.trim()
        val filtered = if (query.isEmpty()) {
            baseList
        } else {
            baseList.filter { it.name.contains(query, ignoreCase = true) }
        }

        LibraryUiState(
            activeAccount = account,
            selectedTab = controls.selectedTab,
            visibleLiveCategories = bundle.visibleLiveCategories,
            allLiveCategories = bundle.allLiveCategories,
            channelCountByCategory = bundle.channelCountByCategory,
            allLiveChannels = bundle.allLiveChannels,
            filteredLiveChannels = filtered,
            favoriteLiveIds = bundle.favoriteLiveIds,
            favoriteLiveChannels = bundle.favoriteLiveChannels,
            recentLiveChannels = bundle.recentLiveChannels,
            lastWatchedLive = bundle.lastWatchedLive,
            movies = bundle.movies,
            series = bundle.series,
            epgByChannelId = bundle.epgByChannelId,
            selectedCategoryFilter = activeFilter,
            channelSearchQuery = controls.channelSearchQuery,
            globalSearchQuery = controls.globalSearchQuery,
            bouquetSearchQuery = controls.bouquetSearchQuery,
            selectedChannel = controls.selectedChannel,
            isFullscreenPlayer = controls.isFullscreenPlayer,
            showCategoryManager = controls.showCategoryManager,
            epgRefreshState = controls.epgRefreshState
        )
    }.flowOn(kotlinx.coroutines.Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState()
    )

    fun selectTab(tab: AppTab) {
        if (tab != AppTab.LIVE) {
            isFullscreenPlayer.value = false
        }
        selectedTab.value = tab
    }

    fun openBouquetInLiveTv(categoryId: String) {
        selectedCategoryFilter.value = CategoryFilter.Bouquet(categoryId)
        channelSearchQuery.value = ""
        selectedTab.value = AppTab.LIVE
    }

    fun openFavoritesInLiveTv() {
        selectedCategoryFilter.value = CategoryFilter.Favorites
        channelSearchQuery.value = ""
        selectedTab.value = AppTab.LIVE
    }

    fun openRecentInLiveTv() {
        selectedCategoryFilter.value = CategoryFilter.Recent
        channelSearchQuery.value = ""
        selectedTab.value = AppTab.LIVE
    }

    fun selectCategoryFilter(filter: CategoryFilter) {
        selectedCategoryFilter.value = filter
    }

    fun updateChannelSearch(query: String) {
        channelSearchQuery.value = query
    }

    fun updateGlobalSearch(query: String) {
        globalSearchQuery.value = query
    }

    fun updateBouquetSearch(query: String) {
        bouquetSearchQuery.value = query
    }

    fun playChannel(channel: LiveChannelEntity, openLiveTab: Boolean = false) {
        selectedChannel.value = channel
        if (openLiveTab) {
            selectedTab.value = AppTab.LIVE
        }
        val accountId = uiState.value.activeAccount?.id ?: return
        viewModelScope.launch {
            repository.recordLiveWatched(accountId, channel)
        }
    }

    fun stopChannel() {
        isFullscreenPlayer.value = false
        selectedChannel.value = null
    }

    fun resumeLastWatchedLive() {
        val state = uiState.value
        val lastId = state.lastWatchedLive?.itemId ?: return
        val match = state.allLiveChannels.firstOrNull { it.streamId == lastId } ?: return
        playChannel(match, openLiveTab = true)
    }

    fun playNextChannel() {
        cycleChannel(offset = 1)
    }

    fun playPreviousChannel() {
        cycleChannel(offset = -1)
    }

    private fun cycleChannel(offset: Int) {
        val state = uiState.value
        val list = state.filteredLiveChannels.ifEmpty { state.allLiveChannels }
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.streamId == state.selectedChannel?.streamId }
        val targetIdx = if (currentIdx < 0) {
            0
        } else {
            (currentIdx + offset + list.size) % list.size
        }
        playChannel(list[targetIdx], openLiveTab = false)
    }

    fun setFullscreen(fullscreen: Boolean) {
        isFullscreenPlayer.value = fullscreen && selectedChannel.value != null
    }

    fun toggleFullscreen() {
        setFullscreen(!isFullscreenPlayer.value)
    }

    fun toggleFavorite(channel: LiveChannelEntity) {
        val state = uiState.value
        val accountId = state.activeAccount?.id ?: return
        val isFav = channel.streamId in state.favoriteLiveIds
        viewModelScope.launch {
            repository.toggleFavoriteLive(accountId, channel, isFav)
        }
    }

    fun openCategoryManager() {
        bouquetSearchQuery.value = ""
        showCategoryManager.value = true
    }

    fun closeCategoryManager() {
        showCategoryManager.value = false
    }

    fun toggleCategoryPin(category: CategoryEntity) {
        val accountId = uiState.value.activeAccount?.id ?: return
        viewModelScope.launch {
            repository.toggleCategoryPin(accountId, category.contentType, category.categoryId, category.isPinned)
        }
    }

    fun toggleCategoryHidden(category: CategoryEntity) {
        val accountId = uiState.value.activeAccount?.id ?: return
        viewModelScope.launch {
            repository.toggleCategoryHidden(accountId, category.contentType, category.categoryId, category.isHidden)
        }
    }

    fun moveCategoryUp(category: CategoryEntity) {
        val accountId = uiState.value.activeAccount?.id ?: return
        viewModelScope.launch {
            repository.moveCategory(accountId, category.contentType, category.categoryId, moveUp = true)
        }
    }

    fun moveCategoryDown(category: CategoryEntity) {
        val accountId = uiState.value.activeAccount?.id ?: return
        viewModelScope.launch {
            repository.moveCategory(accountId, category.contentType, category.categoryId, moveUp = false)
        }
    }

    fun resetCategoryOrder() {
        val accountId = uiState.value.activeAccount?.id ?: return
        viewModelScope.launch {
            repository.resetCategoryOrder(accountId, ContentType.LIVE)
        }
    }

    fun refreshEpg() {
        val accountId = uiState.value.activeAccount?.id ?: return
        if (epgRefreshState.value is EpgRefreshState.Loading) return
        viewModelScope.launch {
            epgRefreshState.value = EpgRefreshState.Loading
            epgRefreshState.value = when (val result = repository.refreshEpgForAccount(accountId)) {
                is EpgRefreshResult.Success -> EpgRefreshState.Success(result.programCount)
                EpgRefreshResult.Unavailable -> EpgRefreshState.Unavailable
                EpgRefreshResult.Failed -> EpgRefreshState.Failed
            }
        }
    }

    fun dismissEpgStatus() {
        epgRefreshState.value = EpgRefreshState.Idle
    }

    private data class CatalogBundle(
        val allLiveCategories: List<CategoryEntity> = emptyList(),
        val visibleLiveCategories: List<CategoryEntity> = emptyList(),
        val allLiveChannels: List<LiveChannelEntity> = emptyList(),
        val visibleLiveChannels: List<LiveChannelEntity> = emptyList(),
        val favoriteLiveIds: Set<String> = emptySet(),
        val favoriteLiveChannels: List<LiveChannelEntity> = emptyList(),
        val recentLiveChannels: List<LiveChannelEntity> = emptyList(),
        val hiddenCategoryIds: Set<String> = emptySet(),
        val channelCountByCategory: Map<String, Int> = emptyMap(),
        val lastWatchedLive: WatchHistoryEntity? = null,
        val movies: List<VodMovieEntity> = emptyList(),
        val series: List<SeriesEntity> = emptyList(),
        val epgByChannelId: Map<String, List<EpgProgramEntity>> = emptyMap()
    )

    private data class UiControls(
        val selectedTab: AppTab = AppTab.HOME,
        val selectedCategoryFilter: CategoryFilter = CategoryFilter.All,
        val channelSearchQuery: String = "",
        val globalSearchQuery: String = "",
        val bouquetSearchQuery: String = "",
        val selectedChannel: LiveChannelEntity? = null,
        val isFullscreenPlayer: Boolean = false,
        val showCategoryManager: Boolean = false,
        val epgRefreshState: EpgRefreshState = EpgRefreshState.Idle
    )
}
