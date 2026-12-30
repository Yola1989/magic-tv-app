package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MagicTvApplication
import com.example.data.local.CategoryEntity
import com.example.data.local.ContentType
import com.example.data.local.FavoriteEntity
import com.example.data.local.SeriesEntity
import com.example.data.local.VodMovieEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.remote.EpisodeItem
import com.example.data.remote.MovieDetails
import com.example.data.remote.SeriesDetails
import kotlinx.coroutines.Dispatchers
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

data class VodPlaybackSession(
    val contentType: String,
    val itemId: String,
    val title: String,
    val subtitle: String = "",
    val posterUrl: String = "",
    val streamUrl: String,
    val startPositionMs: Long = 0L,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodeId: String? = null,
    val nextEpisode: EpisodeItem? = null
)

data class VodUiState(
    val accountId: Long? = null,
    val vodCategories: List<CategoryEntity> = emptyList(),
    val allMovies: List<VodMovieEntity> = emptyList(),
    val filteredMovies: List<VodMovieEntity> = emptyList(),
    val selectedVodFilter: CategoryFilter = CategoryFilter.All,
    val movieSearchQuery: String = "",
    val favoriteMovieIds: Set<String> = emptySet(),
    val movieWatchHistory: Map<String, WatchHistoryEntity> = emptyMap(),

    val seriesCategories: List<CategoryEntity> = emptyList(),
    val allSeries: List<SeriesEntity> = emptyList(),
    val filteredSeries: List<SeriesEntity> = emptyList(),
    val selectedSeriesFilter: CategoryFilter = CategoryFilter.All,
    val seriesSearchQuery: String = "",
    val favoriteSeriesIds: Set<String> = emptySet(),
    val seriesWatchHistory: Map<String, WatchHistoryEntity> = emptyMap(),

    val selectedMovie: VodMovieEntity? = null,
    val movieDetails: MovieDetails? = null,
    val isLoadingMovieDetails: Boolean = false,

    val selectedSeries: SeriesEntity? = null,
    val seriesDetails: SeriesDetails? = null,
    val isLoadingSeriesDetails: Boolean = false,
    val selectedSeasonNumber: Int? = null,

    val activePlayback: VodPlaybackSession? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class VodViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as MagicTvApplication).container
    private val iptvRepository = container.iptvRepository
    private val vodRepository = container.vodRepository

    private val selectedVodFilter = MutableStateFlow<CategoryFilter>(CategoryFilter.All)
    private val movieSearchQuery = MutableStateFlow("")
    private val selectedSeriesFilter = MutableStateFlow<CategoryFilter>(CategoryFilter.All)
    private val seriesSearchQuery = MutableStateFlow("")

    private val selectedMovie = MutableStateFlow<VodMovieEntity?>(null)
    private val movieDetails = MutableStateFlow<MovieDetails?>(null)
    private val isLoadingMovieDetails = MutableStateFlow(false)

    private val selectedSeries = MutableStateFlow<SeriesEntity?>(null)
    private val seriesDetails = MutableStateFlow<SeriesDetails?>(null)
    private val isLoadingSeriesDetails = MutableStateFlow(false)
    private val selectedSeasonNumber = MutableStateFlow<Int?>(null)

    private val activePlayback = MutableStateFlow<VodPlaybackSession?>(null)

    private var lastAccountId: Long? = null

    private val activeAccountIdFlow = iptvRepository.activeAccountFlow
        .map { it?.id }
        .distinctUntilChanged()

    private val catalogFlow = activeAccountIdFlow.flatMapLatest { accountId ->
        if (accountId == null) {
            flowOf(VodBundle(null))
        } else {
            combine(
                iptvRepository.observeVisibleCategories(accountId, ContentType.VOD),
                iptvRepository.observeVisibleCategories(accountId, ContentType.SERIES),
                iptvRepository.observeAllMovies(accountId),
                iptvRepository.observeAllSeries(accountId),
                iptvRepository.observeFavorites(accountId),
                iptvRepository.observeWatchHistory(accountId)
            ) { arr ->
                @Suppress("UNCHECKED_CAST")
                VodBundle(
                    accountId = accountId,
                    vodCategories = arr[0] as List<CategoryEntity>,
                    seriesCategories = arr[1] as List<CategoryEntity>,
                    movies = arr[2] as List<VodMovieEntity>,
                    series = arr[3] as List<SeriesEntity>,
                    favorites = arr[4] as List<FavoriteEntity>,
                    history = arr[5] as List<WatchHistoryEntity>
                )
            }
        }
    }

    private val filtersFlow = combine(
        selectedVodFilter,
        movieSearchQuery,
        selectedSeriesFilter,
        seriesSearchQuery
    ) { vodFilter, mQuery, serFilter, sQuery ->
        VodFilters(vodFilter, mQuery, serFilter, sQuery)
    }

    private val detailFlow = combine(
        selectedMovie,
        movieDetails,
        isLoadingMovieDetails,
        selectedSeries,
        seriesDetails,
        isLoadingSeriesDetails,
        selectedSeasonNumber,
        activePlayback
    ) { arr ->
        DetailSlice(
            selectedMovie = arr[0] as VodMovieEntity?,
            movieDetails = arr[1] as MovieDetails?,
            isLoadingMovie = arr[2] as Boolean,
            selectedSeries = arr[3] as SeriesEntity?,
            seriesDetails = arr[4] as SeriesDetails?,
            isLoadingSeries = arr[5] as Boolean,
            selectedSeason = arr[6] as Int?,
            activePlayback = arr[7] as VodPlaybackSession?
        )
    }

    val uiState: StateFlow<VodUiState> = combine(
        catalogFlow,
        filtersFlow,
        detailFlow
    ) { bundle, filters, detail ->
        if (bundle.accountId != lastAccountId) {
            lastAccountId = bundle.accountId
            selectedMovie.value = null
            movieDetails.value = null
            selectedSeries.value = null
            seriesDetails.value = null
            activePlayback.value = null
            selectedVodFilter.value = CategoryFilter.All
            selectedSeriesFilter.value = CategoryFilter.All
        }

        val favMovieIds = bundle.favorites
            .asSequence()
            .filter { it.contentType == ContentType.VOD }
            .map { it.itemId }
            .toSet()

        val favSeriesIds = bundle.favorites
            .asSequence()
            .filter { it.contentType == ContentType.SERIES }
            .map { it.itemId }
            .toSet()

        val movieHistory = bundle.history
            .asSequence()
            .filter { it.contentType == ContentType.VOD }
            .associateBy { it.itemId }

        val seriesHistory = bundle.history
            .asSequence()
            .filter { it.contentType == ContentType.SERIES }
            .associateBy { it.itemId }

        val baseMovies = when (val f = filters.vodFilter) {
            CategoryFilter.All -> bundle.movies
            CategoryFilter.Favorites -> bundle.movies.filter { it.streamId in favMovieIds }
            CategoryFilter.Recent -> {
                val moviesById = bundle.movies.associateBy { it.streamId }
                bundle.history.asSequence()
                    .filter { it.contentType == ContentType.VOD }
                    .mapNotNull { moviesById[it.itemId] }
                    .toList()
            }
            is CategoryFilter.Bouquet -> bundle.movies.filter { it.categoryId == f.categoryId }
        }
        val mQuery = filters.movieSearch.trim()
        val filteredMovies = if (mQuery.isEmpty()) baseMovies else {
            baseMovies.filter { it.name.contains(mQuery, ignoreCase = true) }
        }

        val baseSeries = when (val f = filters.seriesFilter) {
            CategoryFilter.All -> bundle.series
            CategoryFilter.Favorites -> bundle.series.filter { it.seriesId in favSeriesIds }
            CategoryFilter.Recent -> {
                val seriesById = bundle.series.associateBy { it.seriesId }
                bundle.history.asSequence()
                    .filter { it.contentType == ContentType.SERIES }
                    .mapNotNull { seriesById[it.itemId] }
                    .toList()
            }
            is CategoryFilter.Bouquet -> bundle.series.filter { it.categoryId == f.categoryId }
        }
        val sQuery = filters.seriesSearch.trim()
        val filteredSeries = if (sQuery.isEmpty()) baseSeries else {
            baseSeries.filter { it.name.contains(sQuery, ignoreCase = true) }
        }

        VodUiState(
            accountId = bundle.accountId,
            vodCategories = bundle.vodCategories,
            allMovies = bundle.movies,
            filteredMovies = filteredMovies,
            selectedVodFilter = filters.vodFilter,
            movieSearchQuery = filters.movieSearch,
            favoriteMovieIds = favMovieIds,
            movieWatchHistory = movieHistory,
            seriesCategories = bundle.seriesCategories,
            allSeries = bundle.series,
            filteredSeries = filteredSeries,
            selectedSeriesFilter = filters.seriesFilter,
            seriesSearchQuery = filters.seriesSearch,
            favoriteSeriesIds = favSeriesIds,
            seriesWatchHistory = seriesHistory,
            selectedMovie = detail.selectedMovie,
            movieDetails = detail.movieDetails,
            isLoadingMovieDetails = detail.isLoadingMovie,
            selectedSeries = detail.selectedSeries,
            seriesDetails = detail.seriesDetails,
            isLoadingSeriesDetails = detail.isLoadingSeries,
            selectedSeasonNumber = detail.selectedSeason,
            activePlayback = detail.activePlayback
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = VodUiState()
        )

    fun selectVodFilter(filter: CategoryFilter) {
        selectedVodFilter.value = filter
    }

    fun updateMovieSearch(query: String) {
        movieSearchQuery.value = query
    }

    fun selectSeriesFilter(filter: CategoryFilter) {
        selectedSeriesFilter.value = filter
    }

    fun updateSeriesSearch(query: String) {
        seriesSearchQuery.value = query
    }

    fun openMovie(movie: VodMovieEntity) {
        val accountId = uiState.value.accountId ?: return
        selectedSeries.value = null
        seriesDetails.value = null
        selectedMovie.value = movie
        movieDetails.value = null
        isLoadingMovieDetails.value = true
        viewModelScope.launch {
            val details = vodRepository.fetchMovieDetails(accountId, movie)
            if (selectedMovie.value?.streamId == movie.streamId) {
                movieDetails.value = details
                isLoadingMovieDetails.value = false
            }
        }
    }

    fun closeMovieDetail() {
        selectedMovie.value = null
        movieDetails.value = null
        isLoadingMovieDetails.value = false
    }

    fun openSeries(series: SeriesEntity) {
        val accountId = uiState.value.accountId ?: return
        selectedMovie.value = null
        movieDetails.value = null
        selectedSeries.value = series
        seriesDetails.value = null
        selectedSeasonNumber.value = null
        isLoadingSeriesDetails.value = true
        viewModelScope.launch {
            val details = vodRepository.fetchSeriesDetails(accountId, series)
            if (selectedSeries.value?.seriesId == series.seriesId) {
                seriesDetails.value = details
                val savedSeason = uiState.value.seriesWatchHistory[series.seriesId]?.seasonNumber
                selectedSeasonNumber.value = details.seasons
                    .firstOrNull { it.seasonNumber == savedSeason }?.seasonNumber
                    ?: details.seasons.firstOrNull()?.seasonNumber
                isLoadingSeriesDetails.value = false
            }
        }
    }

    fun selectSeason(seasonNumber: Int) {
        selectedSeasonNumber.value = seasonNumber
    }

    fun closeSeriesDetail() {
        selectedSeries.value = null
        seriesDetails.value = null
        selectedSeasonNumber.value = null
        isLoadingSeriesDetails.value = false
    }

    fun toggleFavoriteMovie(movie: VodMovieEntity) {
        val accountId = uiState.value.accountId ?: return
        val currentlyFav = movie.streamId in uiState.value.favoriteMovieIds
        viewModelScope.launch {
            vodRepository.toggleFavoriteMovie(accountId, movie, currentlyFav)
        }
    }

    fun toggleFavoriteSeries(series: SeriesEntity) {
        val accountId = uiState.value.accountId ?: return
        val currentlyFav = series.seriesId in uiState.value.favoriteSeriesIds
        viewModelScope.launch {
            vodRepository.toggleFavoriteSeries(accountId, series, currentlyFav)
        }
    }

    fun playMovie(fromBeginning: Boolean = false) {
        val state = uiState.value
        val movie = state.selectedMovie ?: return
        val details = state.movieDetails
        val streamUrl = details?.streamUrl?.takeIf { it.isNotBlank() } ?: movie.streamUrl
        if (streamUrl.isBlank()) return
        val savedPos = if (fromBeginning) 0L else {
            state.movieWatchHistory[movie.streamId]?.positionMs ?: 0L
        }
        activePlayback.value = VodPlaybackSession(
            contentType = ContentType.VOD,
            itemId = movie.streamId,
            title = details?.title ?: movie.name,
            posterUrl = details?.posterUrl ?: movie.streamIcon,
            streamUrl = streamUrl,
            startPositionMs = savedPos
        )
    }

    fun playEpisode(episode: EpisodeItem, fromBeginning: Boolean = false) {
        val state = uiState.value
        val series = state.selectedSeries ?: return
        val details = state.seriesDetails ?: return
        val allEpisodes = details.seasons.flatMap { it.episodes }
        val idx = allEpisodes.indexOfFirst { it.episodeId == episode.episodeId }
        val nextEp = if (idx >= 0 && idx + 1 < allEpisodes.size) allEpisodes[idx + 1] else null
        val saved = state.seriesWatchHistory[series.seriesId]
        val startPos = if (!fromBeginning && saved?.episodeId == episode.episodeId) {
            saved.positionMs
        } else 0L

        activePlayback.value = VodPlaybackSession(
            contentType = ContentType.SERIES,
            itemId = series.seriesId,
            title = series.name,
            subtitle = "S${episode.seasonNumber} E${episode.episodeNumber} · ${episode.title}",
            posterUrl = details.coverUrl.ifBlank { series.coverUrl },
            streamUrl = episode.streamUrl,
            startPositionMs = startPos,
            seasonNumber = episode.seasonNumber,
            episodeNumber = episode.episodeNumber,
            episodeId = episode.episodeId,
            nextEpisode = nextEp
        )
    }

    fun playNextEpisode() {
        val next = activePlayback.value?.nextEpisode ?: return
        playEpisode(next, fromBeginning = true)
    }

    fun saveProgress(positionMs: Long, durationMs: Long) {
        val state = uiState.value
        val accountId = state.accountId ?: return
        val session = state.activePlayback ?: return
        if (durationMs <= 0L) return
        // If watched > 95%, store 0 to indicate completed
        val storedPos = if (positionMs.toFloat() / durationMs.toFloat() > 0.95f) 0L else positionMs
        viewModelScope.launch {
            vodRepository.saveWatchProgress(
                accountId = accountId,
                contentType = session.contentType,
                itemId = session.itemId,
                title = session.title,
                posterUrl = session.posterUrl,
                streamUrl = session.streamUrl,
                positionMs = storedPos,
                durationMs = durationMs,
                seasonNumber = session.seasonNumber,
                episodeNumber = session.episodeNumber,
                episodeId = session.episodeId
            )
        }
    }

    fun closePlayback() {
        activePlayback.value = null
    }

    private data class VodBundle(
        val accountId: Long?,
        val vodCategories: List<CategoryEntity> = emptyList(),
        val seriesCategories: List<CategoryEntity> = emptyList(),
        val movies: List<VodMovieEntity> = emptyList(),
        val series: List<SeriesEntity> = emptyList(),
        val favorites: List<FavoriteEntity> = emptyList(),
        val history: List<WatchHistoryEntity> = emptyList()
    )

    private data class VodFilters(
        val vodFilter: CategoryFilter,
        val movieSearch: String,
        val seriesFilter: CategoryFilter,
        val seriesSearch: String
    )

    private data class DetailSlice(
        val selectedMovie: VodMovieEntity?,
        val movieDetails: MovieDetails?,
        val isLoadingMovie: Boolean,
        val selectedSeries: SeriesEntity?,
        val seriesDetails: SeriesDetails?,
        val isLoadingSeries: Boolean,
        val selectedSeason: Int?,
        val activePlayback: VodPlaybackSession?
    )
}
