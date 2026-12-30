package com.example.data.remote

import com.example.data.local.CategoryEntity
import com.example.data.local.ContentType
import com.example.data.local.LiveChannelEntity
import com.example.data.local.VodMovieEntity
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.security.MessageDigest

data class ParsedM3uPlaylist(
    val categories: List<CategoryEntity>,
    val liveChannels: List<LiveChannelEntity>,
    val movies: List<VodMovieEntity>
)

/**
 * Memory-safe streaming parser for M3U / M3U8 playlists.
 * Extracts tvg-id, tvg-logo, group-title, and preserves original playlist ordering.
 */
object M3uParser {
    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")

    fun parse(inputStream: InputStream, accountId: Long): ParsedM3uPlaylist {
        val liveCategoriesMap = LinkedHashMap<String, String>()
        val movieCategoriesMap = LinkedHashMap<String, String>()
        val liveChannels = mutableListOf<LiveChannelEntity>()
        val movies = mutableListOf<VodMovieEntity>()

        var pendingName = ""
        var pendingLogo = ""
        var pendingTvgId = ""
        var pendingGroup = ""
        var hasExtInf = false
        var liveIndex = 0
        var movieIndex = 0

        val digest = MessageDigest.getInstance("SHA-256")
        BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
            var line = reader.readLine()
            while (line != null) {
                val trimmed = line.trim()
                if (trimmed.startsWith("#EXTINF", ignoreCase = true)) {
                    hasExtInf = true
                    pendingName = ""
                    pendingLogo = ""
                    pendingTvgId = ""
                    pendingGroup = ""

                    val attrs = mutableMapOf<String, String>()
                    attrRegex.findAll(trimmed).forEach { match ->
                        attrs[match.groupValues[1].lowercase()] = match.groupValues[2].trim()
                    }
                    pendingLogo = UrlValidator.validateHttpUrl(attrs["tvg-logo"].orEmpty()).orEmpty()
                    pendingTvgId = attrs["tvg-id"].orEmpty()
                    pendingGroup = attrs["group-title"].orEmpty().ifBlank { "Uncategorized" }

                    val commaIndex = trimmed.lastIndexOf(',')
                    pendingName = if (commaIndex >= 0 && commaIndex + 1 < trimmed.length) {
                        trimmed.substring(commaIndex + 1).trim()
                    } else {
                        attrs["tvg-name"].orEmpty()
                    }
                } else if (trimmed.isNotEmpty() && !trimmed.startsWith("#")) {
                    val safeUrl = UrlValidator.validateHttpUrl(trimmed)
                    if (safeUrl != null) {
                        val displayName = pendingName.ifBlank {
                            if (hasExtInf) "Channel ${liveIndex + 1}" else "Stream ${liveIndex + 1}"
                        }
                        val group = pendingGroup.ifBlank { "Uncategorized" }
                        val lowerUrl = safeUrl.lowercase()
                        val isMovieLike = lowerUrl.contains("/movie/") ||
                            lowerUrl.endsWith(".mp4") ||
                            lowerUrl.endsWith(".mkv") ||
                            lowerUrl.endsWith(".avi")

                        if (isMovieLike) {
                            val catId = movieCategoriesMap.getOrPut(group) { "m3u_vod_${movieCategoriesMap.size + 1}" }
                            val ext = lowerUrl.substringAfterLast('.', "mp4").substringBefore('?').take(8)
                            movies.add(
                                VodMovieEntity(
                                    accountId = accountId,
                                    streamId = stableId(digest, safeUrl, movieIndex),
                                    name = displayName,
                                    streamIcon = pendingLogo,
                                    categoryId = catId,
                                    rating = "",
                                    containerExtension = ext,
                                    streamUrl = safeUrl,
                                    sortOrder = movieIndex++
                                )
                            )
                        } else {
                            val catId = liveCategoriesMap.getOrPut(group) { "m3u_live_${liveCategoriesMap.size + 1}" }
                            val ext = if (lowerUrl.contains(".m3u8")) "m3u8" else "ts"
                            liveChannels.add(
                                LiveChannelEntity(
                                    accountId = accountId,
                                    streamId = stableId(digest, safeUrl, liveIndex),
                                    num = liveIndex + 1,
                                    name = displayName,
                                    streamIcon = pendingLogo,
                                    epgChannelId = pendingTvgId,
                                    categoryId = catId,
                                    streamUrl = safeUrl,
                                    containerExtension = ext,
                                    sortOrder = liveIndex++
                                )
                            )
                        }
                    }
                    hasExtInf = false
                    pendingName = ""
                    pendingLogo = ""
                    pendingTvgId = ""
                    pendingGroup = ""
                }
                line = reader.readLine()
            }
        }

        val categories = mutableListOf<CategoryEntity>()
        liveCategoriesMap.entries.forEachIndexed { index, (name, id) ->
            categories.add(
                CategoryEntity(
                    accountId = accountId,
                    contentType = ContentType.LIVE,
                    categoryId = id,
                    name = name,
                    sortOrder = index
                )
            )
        }
        movieCategoriesMap.entries.forEachIndexed { index, (name, id) ->
            categories.add(
                CategoryEntity(
                    accountId = accountId,
                    contentType = ContentType.VOD,
                    categoryId = id,
                    name = name,
                    sortOrder = index
                )
            )
        }

        return ParsedM3uPlaylist(
            categories = categories,
            liveChannels = liveChannels,
            movies = movies
        )
    }

    private fun stableId(digest: MessageDigest, url: String, index: Int): String {
        digest.reset()
        val bytes = digest.digest("$url#$index".toByteArray(Charsets.UTF_8))
        val chars = CharArray(16)
        val hex = "0123456789abcdef"
        for (i in 0 until 8) {
            val v = bytes[i].toInt() and 0xFF
            chars[i * 2] = hex[v ushr 4]
            chars[i * 2 + 1] = hex[v and 0x0F]
        }
        return String(chars)
    }
}
