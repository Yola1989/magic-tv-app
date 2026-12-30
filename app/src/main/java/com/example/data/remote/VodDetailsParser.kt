package com.example.data.remote

import com.example.data.local.SeriesEntity
import com.example.data.local.VodMovieEntity
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

data class MovieDetails(
    val movieId: String,
    val title: String,
    val plot: String = "",
    val cast: String = "",
    val director: String = "",
    val genre: String = "",
    val releaseDate: String = "",
    val duration: String = "",
    val rating: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val streamUrl: String = ""
)

data class EpisodeItem(
    val episodeId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val plot: String = "",
    val duration: String = "",
    val stillUrl: String = "",
    val containerExtension: String = "mp4",
    val streamUrl: String
)

data class SeasonGroup(
    val seasonNumber: Int,
    val name: String,
    val episodes: List<EpisodeItem>
)

data class SeriesDetails(
    val seriesId: String,
    val title: String,
    val plot: String = "",
    val cast: String = "",
    val director: String = "",
    val genre: String = "",
    val releaseDate: String = "",
    val rating: String = "",
    val coverUrl: String = "",
    val backdropUrl: String = "",
    val seasons: List<SeasonGroup> = emptyList()
)

/**
 * Defensive parser for Xtream Codes get_vod_info and get_series_info responses.
 * Handles missing fields, inconsistent JSON types, and empty arrays without inventing metadata.
 */
object VodDetailsParser {

    fun parseMovieDetails(rawJson: String, fallback: VodMovieEntity): MovieDetails {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) {
            return fallbackDetails(fallback)
        }
        val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return fallbackDetails(fallback)
        val info = root.optJSONObject("info")
        val movieData = root.optJSONObject("movie_data")

        val backdrop = info?.let { extractBackdrop(it) }.orEmpty()
        val poster = info?.safeUrl("movie_image").orEmpty().ifBlank { fallback.streamIcon }
        val ext = movieData?.safeString("container_extension").orEmpty()
            .ifBlank { fallback.containerExtension.ifBlank { "mp4" } }
        val streamUrl = if (fallback.streamUrl.isNotBlank()) {
            fallback.streamUrl.substringBeforeLast('.') + "." + ext
        } else ""

        return MovieDetails(
            movieId = fallback.streamId,
            title = info?.safeString("name").orEmpty().ifBlank { fallback.name },
            plot = info?.safeString("plot").orEmpty().ifBlank { info?.safeString("description").orEmpty() },
            cast = info?.safeString("cast").orEmpty().ifBlank { info?.safeString("actors").orEmpty() },
            director = info?.safeString("director").orEmpty(),
            genre = info?.safeString("genre").orEmpty(),
            releaseDate = info?.safeString("releasedate").orEmpty().ifBlank { info?.safeString("release_date").orEmpty() },
            duration = info?.safeString("duration").orEmpty(),
            rating = cleanRating(info?.safeString("rating").orEmpty()).ifBlank { fallback.rating },
            posterUrl = poster,
            backdropUrl = backdrop.ifBlank { poster },
            streamUrl = streamUrl
        )
    }

    fun parseSeriesDetails(
        rawJson: String,
        fallback: SeriesEntity,
        baseUrl: String,
        username: String,
        password: String
    ): SeriesDetails {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) {
            return SeriesDetails(
                seriesId = fallback.seriesId,
                title = fallback.name,
                plot = fallback.plot,
                cast = fallback.cast,
                director = fallback.director,
                genre = fallback.genre,
                releaseDate = fallback.releaseDate,
                rating = fallback.rating,
                coverUrl = fallback.coverUrl,
                backdropUrl = fallback.backdropUrl.ifBlank { fallback.coverUrl },
                seasons = emptyList()
            )
        }

        val root = runCatching { JSONObject(trimmed) }.getOrNull()
            ?: return SeriesDetails(
                seriesId = fallback.seriesId,
                title = fallback.name,
                coverUrl = fallback.coverUrl,
                backdropUrl = fallback.backdropUrl.ifBlank { fallback.coverUrl }
            )
        val info = root.optJSONObject("info")
        val backdrop = info?.let { extractBackdrop(it) }.orEmpty().ifBlank { fallback.backdropUrl }
        val cover = info?.safeUrl("cover").orEmpty().ifBlank { fallback.coverUrl }

        val seasonNames = mutableMapOf<Int, String>()
        root.optJSONArray("seasons")?.let { arr ->
            for (i in 0 until arr.length()) {
                val s = arr.optJSONObject(i) ?: continue
                val num = s.safeInt("season_number", -1)
                if (num >= 0) {
                    seasonNames[num] = s.safeString("name")
                }
            }
        }

        val encodedUser = encodeSegment(username)
        val encodedPass = encodeSegment(password)
        val grouped = mutableMapOf<Int, MutableList<EpisodeItem>>()

        val episodesNode = root.opt("episodes")
        when (episodesNode) {
            is JSONObject -> {
                val keys = episodesNode.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val arr = episodesNode.optJSONArray(key) ?: continue
                    val seasonFallback = key.toIntOrNull() ?: 1
                    parseEpisodeArray(arr, seasonFallback, baseUrl, encodedUser, encodedPass, grouped)
                }
            }
            is JSONArray -> {
                for (i in 0 until episodesNode.length()) {
                    val arr = episodesNode.optJSONArray(i) ?: continue
                    parseEpisodeArray(arr, i + 1, baseUrl, encodedUser, encodedPass, grouped)
                }
            }
        }

        val seasons = grouped.entries
            .sortedBy { it.key }
            .map { (seasonNum, eps) ->
                SeasonGroup(
                    seasonNumber = seasonNum,
                    name = seasonNames[seasonNum]?.takeIf { it.isNotBlank() } ?: "Season $seasonNum",
                    episodes = eps.sortedBy { it.episodeNumber }
                )
            }

        return SeriesDetails(
            seriesId = fallback.seriesId,
            title = info?.safeString("name").orEmpty().ifBlank { fallback.name },
            plot = info?.safeString("plot").orEmpty().ifBlank { fallback.plot },
            cast = info?.safeString("cast").orEmpty().ifBlank { fallback.cast },
            director = info?.safeString("director").orEmpty().ifBlank { fallback.director },
            genre = info?.safeString("genre").orEmpty().ifBlank { fallback.genre },
            releaseDate = info?.safeString("releaseDate").orEmpty()
                .ifBlank { info?.safeString("releasedate").orEmpty() }
                .ifBlank { fallback.releaseDate },
            rating = cleanRating(info?.safeString("rating").orEmpty()).ifBlank { fallback.rating },
            coverUrl = cover,
            backdropUrl = backdrop.ifBlank { cover },
            seasons = seasons
        )
    }

    private fun parseEpisodeArray(
        arr: JSONArray,
        seasonFallback: Int,
        baseUrl: String,
        encodedUser: String,
        encodedPass: String,
        target: MutableMap<Int, MutableList<EpisodeItem>>
    ) {
        for (i in 0 until arr.length()) {
            val ep = arr.optJSONObject(i) ?: continue
            val epId = ep.safeString("id")
            if (epId.isEmpty()) continue
            val seasonNum = ep.safeInt("season", seasonFallback)
            val epNum = ep.safeInt("episode_num", i + 1)
            val ext = ep.safeString("container_extension").ifBlank { "mp4" }
            val info = ep.optJSONObject("info")
            val streamUrl = "$baseUrl/series/$encodedUser/$encodedPass/$epId.$ext"

            val item = EpisodeItem(
                episodeId = epId,
                seasonNumber = seasonNum,
                episodeNumber = epNum,
                title = ep.safeString("title").ifBlank { "Episode $epNum" },
                plot = info?.safeString("plot").orEmpty(),
                duration = info?.safeString("duration").orEmpty(),
                stillUrl = info?.safeUrl("movie_image").orEmpty(),
                containerExtension = ext,
                streamUrl = streamUrl
            )
            target.getOrPut(seasonNum) { mutableListOf() }.add(item)
        }
    }

    private fun fallbackDetails(movie: VodMovieEntity) = MovieDetails(
        movieId = movie.streamId,
        title = movie.name,
        rating = movie.rating,
        posterUrl = movie.streamIcon,
        backdropUrl = movie.streamIcon,
        streamUrl = movie.streamUrl
    )

    private fun extractBackdrop(info: JSONObject): String {
        val arr = info.optJSONArray("backdrop_path")
        if (arr != null && arr.length() > 0) {
            val first = UrlValidator.validateHttpUrl(arr.optString(0, ""))
            if (!first.isNullOrBlank()) return first
        }
        return info.safeUrl("backdrop_path")
    }

    private fun cleanRating(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.isEmpty() || trimmed == "0" || trimmed.equals("null", true)) "" else trimmed
    }

    private fun JSONObject.safeString(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return optString(key, "").trim()
    }

    private fun JSONObject.safeUrl(key: String): String {
        return UrlValidator.validateHttpUrl(safeString(key)) ?: ""
    }

    private fun JSONObject.safeInt(key: String, defaultValue: Int): Int {
        if (!has(key) || isNull(key)) return defaultValue
        return optString(key, "").trim().toIntOrNull() ?: optInt(key, defaultValue)
    }

    private fun encodeSegment(value: String): String {
        return URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")
    }
}
