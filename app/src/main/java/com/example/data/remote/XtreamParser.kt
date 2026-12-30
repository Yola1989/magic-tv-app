package com.example.data.remote

import com.example.data.local.CategoryEntity
import com.example.data.local.ContentType
import com.example.data.local.LiveChannelEntity
import com.example.data.local.SeriesEntity
import com.example.data.local.VodMovieEntity
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

data class XtreamAuthInfo(
    val authenticated: Boolean,
    val status: String,
    val expDateEpochSec: Long?,
    val isTrial: Boolean,
    val activeConnections: Int?,
    val maxConnections: Int?,
    val allowedOutputFormats: List<String>
)

/**
 * Defensive JSON parser for real Xtream Codes API panels.
 * Handles inconsistent server types (numbers sent as strings, empty ratings, null fields)
 * without crashing or inventing missing metadata.
 */
object XtreamParser {

    fun parseAuth(rawJson: String): XtreamAuthInfo? {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) return null
        val root = JSONObject(trimmed)
        val userInfo = root.optJSONObject("user_info") ?: return null

        val authValue = userInfo.opt("auth")
        val isAuthenticated = when (authValue) {
            is Number -> authValue.toInt() == 1
            is String -> authValue.trim() == "1" || authValue.equals("true", ignoreCase = true)
            is Boolean -> authValue
            else -> false
        }

        val status = userInfo.optString("status", "").trim()
        val expRaw = userInfo.optString("exp_date", "").trim()
        val expEpoch = expRaw.toLongOrNull()?.takeIf { it > 0L }

        val trialRaw = userInfo.optString("is_trial", "0").trim()
        val isTrial = trialRaw == "1" || trialRaw.equals("true", ignoreCase = true)

        val activeCons = userInfo.optString("active_cons", "").trim().toIntOrNull()
        val maxCons = userInfo.optString("max_connections", "").trim().toIntOrNull()

        val formats = mutableListOf<String>()
        val formatsArray = userInfo.optJSONArray("allowed_output_formats")
        if (formatsArray != null) {
            for (i in 0 until formatsArray.length()) {
                val fmt = formatsArray.optString(i, "").trim().lowercase()
                if (fmt.isNotEmpty()) formats.add(fmt)
            }
        }

        return XtreamAuthInfo(
            authenticated = isAuthenticated,
            status = status,
            expDateEpochSec = expEpoch,
            isTrial = isTrial,
            activeConnections = activeCons,
            maxConnections = maxCons,
            allowedOutputFormats = formats
        )
    }

    fun parseCategories(
        rawJson: String,
        accountId: Long,
        contentType: String
    ): List<CategoryEntity> {
        val array = parseJsonArrayOrEmpty(rawJson) ?: return emptyList()
        val result = ArrayList<CategoryEntity>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val catId = obj.safeString("category_id")
            val name = obj.safeString("category_name")
            if (catId.isEmpty() || name.isEmpty()) continue
            result.add(
                CategoryEntity(
                    accountId = accountId,
                    contentType = contentType,
                    categoryId = catId,
                    name = name,
                    parentId = obj.safeInt("parent_id", 0),
                    sortOrder = i
                )
            )
        }
        return result
    }

    fun parseLiveChannels(
        rawJson: String,
        accountId: Long,
        baseUrl: String,
        username: String,
        password: String,
        preferredExt: String
    ): List<LiveChannelEntity> {
        val array = parseJsonArrayOrEmpty(rawJson) ?: return emptyList()
        val encodedUser = encodeSegment(username)
        val encodedPass = encodeSegment(password)
        val ext = preferredExt.ifBlank { "ts" }

        val result = ArrayList<LiveChannelEntity>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val streamId = obj.safeString("stream_id")
            val name = obj.safeString("name")
            if (streamId.isEmpty() || name.isEmpty()) continue

            val streamUrl = "$baseUrl/live/$encodedUser/$encodedPass/$streamId.$ext"
            result.add(
                LiveChannelEntity(
                    accountId = accountId,
                    streamId = streamId,
                    num = obj.safeInt("num", i + 1),
                    name = name,
                    streamIcon = UrlValidator.validateHttpUrl(obj.safeString("stream_icon")) ?: "",
                    epgChannelId = obj.safeString("epg_channel_id"),
                    categoryId = obj.safeString("category_id"),
                    streamUrl = streamUrl,
                    containerExtension = ext,
                    sortOrder = i
                )
            )
        }
        return result
    }

    fun parseMovies(
        rawJson: String,
        accountId: Long,
        baseUrl: String,
        username: String,
        password: String
    ): List<VodMovieEntity> {
        val array = parseJsonArrayOrEmpty(rawJson) ?: return emptyList()
        val encodedUser = encodeSegment(username)
        val encodedPass = encodeSegment(password)

        val result = ArrayList<VodMovieEntity>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val streamId = obj.safeString("stream_id")
            val name = obj.safeString("name")
            if (streamId.isEmpty() || name.isEmpty()) continue

            val ext = obj.safeString("container_extension").ifBlank { "mp4" }
            val streamUrl = "$baseUrl/movie/$encodedUser/$encodedPass/$streamId.$ext"
            val ratingRaw = obj.safeString("rating")
            val cleanRating = if (ratingRaw.equals("0", true) || ratingRaw.equals("null", true)) "" else ratingRaw
            val added = obj.safeString("added").toLongOrNull()?.takeIf { it > 0L }

            result.add(
                VodMovieEntity(
                    accountId = accountId,
                    streamId = streamId,
                    name = name,
                    streamIcon = UrlValidator.validateHttpUrl(obj.safeString("stream_icon")) ?: "",
                    categoryId = obj.safeString("category_id"),
                    rating = cleanRating,
                    containerExtension = ext,
                    streamUrl = streamUrl,
                    addedEpochSec = added,
                    sortOrder = i
                )
            )
        }
        return result
    }

    fun parseSeries(
        rawJson: String,
        accountId: Long
    ): List<SeriesEntity> {
        val array = parseJsonArrayOrEmpty(rawJson) ?: return emptyList()
        val result = ArrayList<SeriesEntity>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val seriesId = obj.safeString("series_id")
            val name = obj.safeString("name")
            if (seriesId.isEmpty() || name.isEmpty()) continue

            val backdropArray = obj.optJSONArray("backdrop_path")
            val firstBackdrop = if (backdropArray != null && backdropArray.length() > 0) {
                UrlValidator.validateHttpUrl(backdropArray.optString(0, "")) ?: ""
            } else ""

            val ratingRaw = obj.safeString("rating")
            val cleanRating = if (ratingRaw.equals("0", true) || ratingRaw.equals("null", true)) "" else ratingRaw

            result.add(
                SeriesEntity(
                    accountId = accountId,
                    seriesId = seriesId,
                    name = name,
                    coverUrl = UrlValidator.validateHttpUrl(obj.safeString("cover")) ?: "",
                    backdropUrl = firstBackdrop,
                    plot = obj.safeString("plot"),
                    cast = obj.safeString("cast"),
                    director = obj.safeString("director"),
                    genre = obj.safeString("genre"),
                    releaseDate = obj.safeString("releaseDate"),
                    rating = cleanRating,
                    categoryId = obj.safeString("category_id"),
                    sortOrder = i
                )
            )
        }
        return result
    }

    private fun parseJsonArrayOrEmpty(rawJson: String): JSONArray? {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) return null
        return JSONArray(trimmed)
    }

    private fun JSONObject.safeString(key: String): String {
        if (!has(key) || isNull(key)) return ""
        return optString(key, "").trim()
    }

    private fun JSONObject.safeInt(key: String, defaultValue: Int): Int {
        if (!has(key) || isNull(key)) return defaultValue
        return optString(key, "").trim().toIntOrNull() ?: optInt(key, defaultValue)
    }

    private fun encodeSegment(value: String): String {
        return URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")
    }
}
