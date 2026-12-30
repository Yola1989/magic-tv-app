package com.example.data.repository

import com.example.data.local.AccountType
import com.example.data.local.ContentType
import com.example.data.local.FavoriteEntity
import com.example.data.local.MagicTvDatabase
import com.example.data.local.SeriesEntity
import com.example.data.local.VodMovieEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.remote.EpisodeItem
import com.example.data.remote.MovieDetails
import com.example.data.remote.NetworkClientFactory
import com.example.data.remote.SeasonGroup
import com.example.data.remote.SeriesDetails
import com.example.data.remote.VodDetailsParser
import com.example.data.remote.XtreamApiService
import com.example.data.security.CredentialCipher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Handles real Xtream Movies (VOD) & Series details, seasons/episodes, favorites,
 * and persistent resume watching progress in Room.
 */
class VodRepository(
    private val database: MagicTvDatabase,
    private val apiService: XtreamApiService
) {
    private val accountDao = database.accountDao()
    private val activityDao = database.userActivityDao()

    suspend fun fetchMovieDetails(accountId: Long, movie: VodMovieEntity): MovieDetails =
        withContext(Dispatchers.IO) {
            val account = accountDao.getAccountById(accountId)
            if (account?.accountType == AccountType.DEMO) {
                return@withContext MovieDetails(
                    movieId = movie.streamId,
                    title = movie.name,
                    plot = "Public open HLS test stream used inside Demo Preview Mode. On your real Xtream panel, full movie synopsis, cast, director, and artwork appear here.",
                    cast = "Demo Preview",
                    director = "Open Test Media",
                    genre = "Demo / Test",
                    releaseDate = "2026",
                    duration = "00:09:56",
                    rating = movie.rating,
                    posterUrl = movie.streamIcon,
                    backdropUrl = movie.streamIcon,
                    streamUrl = movie.streamUrl
                )
            }
            if (account == null || account.accountType != AccountType.XTREAM || account.encryptedPassword.isEmpty()) {
                return@withContext fallbackMovieDetails(movie)
            }
            val password = runCatching { CredentialCipher.decrypt(account.encryptedPassword) }.getOrNull()
                ?: return@withContext fallbackMovieDetails(movie)

            val apiUrl = "${account.serverUrl.trimEnd('/')}/player_api.php"
            try {
                var response = apiService.fetchVodInfo(apiUrl, account.username, password, movie.streamId)
                if (response.code() == 403 || response.code() == 406) {
                    for (ua in NetworkClientFactory.USER_AGENT_FALLBACKS.drop(1)) {
                        response.body()?.close()
                        response = apiService.fetchVodInfo(
                            apiUrl,
                            account.username,
                            password,
                            movie.streamId,
                            userAgent = ua
                        )
                        if (response.code() != 403 && response.code() != 406) break
                    }
                }
                if (!response.isSuccessful) return@withContext fallbackMovieDetails(movie)
                val body = response.body()?.string().orEmpty()
                VodDetailsParser.parseMovieDetails(body, movie)
            } catch (_: Throwable) {
                fallbackMovieDetails(movie)
            }
        }

    suspend fun fetchSeriesDetails(accountId: Long, series: SeriesEntity): SeriesDetails =
        withContext(Dispatchers.IO) {
            val account = accountDao.getAccountById(accountId)
            if (account?.accountType == AccountType.DEMO) {
                val muxHls = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
                val appleHls = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8"
                return@withContext SeriesDetails(
                    seriesId = series.seriesId,
                    title = series.name,
                    plot = "Demo preview series with multiple seasons and episodes so you can test season tabs, resume progress, and auto-next-episode right in the emulator.",
                    cast = "Demo Preview",
                    genre = series.genre,
                    releaseDate = series.releaseDate,
                    rating = series.rating,
                    coverUrl = series.coverUrl,
                    backdropUrl = series.backdropUrl,
                    seasons = listOf(
                        SeasonGroup(
                            seasonNumber = 1,
                            name = "Season 1",
                            episodes = listOf(
                                EpisodeItem("${series.seriesId}_s1e1", 1, 1, "Episode 1 [DEMO]", "Opening episode test stream.", "00:09:56", "", "m3u8", muxHls),
                                EpisodeItem("${series.seriesId}_s1e2", 1, 2, "Episode 2 [DEMO]", "Second episode test stream.", "00:30:00", "", "m3u8", appleHls),
                                EpisodeItem("${series.seriesId}_s1e3", 1, 3, "Episode 3 [DEMO]", "Third episode test stream.", "00:09:56", "", "m3u8", muxHls)
                            )
                        ),
                        SeasonGroup(
                            seasonNumber = 2,
                            name = "Season 2",
                            episodes = listOf(
                                EpisodeItem("${series.seriesId}_s2e1", 2, 1, "Episode 1 [DEMO]", "Season 2 premiere test stream.", "00:30:00", "", "m3u8", appleHls),
                                EpisodeItem("${series.seriesId}_s2e2", 2, 2, "Episode 2 [DEMO]", "Season 2 finale test stream.", "00:09:56", "", "m3u8", muxHls)
                            )
                        )
                    )
                )
            }
            if (account == null || account.accountType != AccountType.XTREAM || account.encryptedPassword.isEmpty()) {
                return@withContext fallbackSeriesDetails(series)
            }
            val password = runCatching { CredentialCipher.decrypt(account.encryptedPassword) }.getOrNull()
                ?: return@withContext fallbackSeriesDetails(series)

            val apiUrl = "${account.serverUrl.trimEnd('/')}/player_api.php"
            try {
                var response = apiService.fetchSeriesInfo(apiUrl, account.username, password, series.seriesId)
                if (response.code() == 403 || response.code() == 406) {
                    for (ua in NetworkClientFactory.USER_AGENT_FALLBACKS.drop(1)) {
                        response.body()?.close()
                        response = apiService.fetchSeriesInfo(
                            apiUrl,
                            account.username,
                            password,
                            series.seriesId,
                            userAgent = ua
                        )
                        if (response.code() != 403 && response.code() != 406) break
                    }
                }
                if (!response.isSuccessful) return@withContext fallbackSeriesDetails(series)
                val body = response.body()?.string().orEmpty()
                VodDetailsParser.parseSeriesDetails(
                    rawJson = body,
                    fallback = series,
                    baseUrl = account.serverUrl.trimEnd('/'),
                    username = account.username,
                    password = password
                )
            } catch (_: Throwable) {
                fallbackSeriesDetails(series)
            }
        }

    suspend fun toggleFavoriteMovie(
        accountId: Long,
        movie: VodMovieEntity,
        currentlyFavorite: Boolean
    ) = withContext(Dispatchers.IO) {
        if (currentlyFavorite) {
            activityDao.removeFavorite(accountId, ContentType.VOD, movie.streamId)
        } else {
            activityDao.upsertFavorite(
                FavoriteEntity(
                    accountId = accountId,
                    contentType = ContentType.VOD,
                    itemId = movie.streamId,
                    title = movie.name,
                    posterUrl = movie.streamIcon
                )
            )
        }
    }

    suspend fun toggleFavoriteSeries(
        accountId: Long,
        series: SeriesEntity,
        currentlyFavorite: Boolean
    ) = withContext(Dispatchers.IO) {
        if (currentlyFavorite) {
            activityDao.removeFavorite(accountId, ContentType.SERIES, series.seriesId)
        } else {
            activityDao.upsertFavorite(
                FavoriteEntity(
                    accountId = accountId,
                    contentType = ContentType.SERIES,
                    itemId = series.seriesId,
                    title = series.name,
                    posterUrl = series.coverUrl
                )
            )
        }
    }

    suspend fun saveWatchProgress(
        accountId: Long,
        contentType: String,
        itemId: String,
        title: String,
        posterUrl: String,
        streamUrl: String,
        positionMs: Long,
        durationMs: Long,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null,
        episodeId: String? = null
    ) = withContext(Dispatchers.IO) {
        activityDao.upsertWatchHistory(
            WatchHistoryEntity(
                accountId = accountId,
                contentType = contentType,
                itemId = itemId,
                title = title,
                posterUrl = posterUrl,
                streamUrl = streamUrl,
                positionMs = positionMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(0L),
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                episodeId = episodeId,
                watchedAtMs = System.currentTimeMillis()
            )
        )
    }

    private fun fallbackMovieDetails(movie: VodMovieEntity) = MovieDetails(
        movieId = movie.streamId,
        title = movie.name,
        rating = movie.rating,
        posterUrl = movie.streamIcon,
        backdropUrl = movie.streamIcon,
        streamUrl = movie.streamUrl
    )

    private fun fallbackSeriesDetails(series: SeriesEntity) = SeriesDetails(
        seriesId = series.seriesId,
        title = series.name,
        plot = series.plot,
        cast = series.cast,
        director = series.director,
        genre = series.genre,
        releaseDate = series.releaseDate,
        rating = series.rating,
        coverUrl = series.coverUrl,
        backdropUrl = series.backdropUrl.ifBlank { series.coverUrl }
    )
}
