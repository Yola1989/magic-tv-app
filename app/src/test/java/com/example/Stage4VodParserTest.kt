package com.example

import com.example.data.local.SeriesEntity
import com.example.data.local.VodMovieEntity
import com.example.data.remote.VodDetailsParser
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Stage4VodParserTest {

    @Test
    fun parsesMovieDetailsWithFallbackAndValidUrls() {
        val fallback = VodMovieEntity(
            accountId = 1L,
            streamId = "42",
            name = "Fallback Film",
            streamIcon = "http://img.example.com/poster.jpg",
            categoryId = "10",
            rating = "7.5",
            containerExtension = "mp4",
            streamUrl = "http://panel.example.com:8080/movie/u/p/42.mp4",
            sortOrder = 0
        )
        val raw = """
            {
              "info": {
                "name": "Inception Real",
                "plot": "Dream heist",
                "cast": "Actor A, Actor B",
                "director": "Director X",
                "genre": "Sci-Fi",
                "releasedate": "2010-07-16",
                "duration": "02:28:00",
                "rating": "8.8",
                "backdrop_path": ["http://img.example.com/backdrop.jpg"]
              },
              "movie_data": {
                "container_extension": "mkv"
              }
            }
        """.trimIndent()

        val details = VodDetailsParser.parseMovieDetails(raw, fallback)
        assertEquals("Inception Real", details.title)
        assertEquals("Dream heist", details.plot)
        assertEquals("8.8", details.rating)
        assertEquals("http://panel.example.com:8080/movie/u/p/42.mkv", details.streamUrl)
        assertEquals("http://img.example.com/backdrop.jpg", details.backdropUrl)
    }

    @Test
    fun parsesSeriesSeasonsAndEpisodesSortedCorrectly() {
        val fallback = SeriesEntity(
            accountId = 1L,
            seriesId = "99",
            name = "Sample Series",
            coverUrl = "http://img.example.com/cover.jpg",
            backdropUrl = "",
            plot = "",
            cast = "",
            director = "",
            genre = "",
            releaseDate = "",
            rating = "",
            categoryId = "20",
            sortOrder = 0
        )
        val raw = """
            {
              "info": { "name": "Atlas", "plot": "Travel docs", "rating": "8.1" },
              "seasons": [
                { "season_number": 1, "name": "Season 1" },
                { "season_number": 2, "name": "Season 2" }
              ],
              "episodes": {
                "2": [
                  { "id": "201", "season": 2, "episode_num": 1, "title": "S2 Ep1", "container_extension": "mp4" }
                ],
                "1": [
                  { "id": "102", "season": 1, "episode_num": 2, "title": "S1 Ep2", "container_extension": "mkv" },
                  { "id": "101", "season": 1, "episode_num": 1, "title": "S1 Ep1", "container_extension": "mp4" }
                ]
              }
            }
        """.trimIndent()

        val details = VodDetailsParser.parseSeriesDetails(
            rawJson = raw,
            fallback = fallback,
            baseUrl = "http://panel.example.com:8080",
            username = "usr",
            password = "pwd"
        )
        assertEquals(2, details.seasons.size)
        assertEquals(1, details.seasons[0].seasonNumber)
        assertEquals(listOf("101", "102"), details.seasons[0].episodes.map { it.episodeId })
        assertEquals(
            "http://panel.example.com:8080/series/usr/pwd/102.mkv",
            details.seasons[0].episodes[1].streamUrl
        )
        assertEquals(2, details.seasons[1].seasonNumber)
        assertEquals("201", details.seasons[1].episodes[0].episodeId)
    }
}
