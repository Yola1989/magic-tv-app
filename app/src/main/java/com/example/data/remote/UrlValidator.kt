package com.example.data.remote

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object UrlValidator {
    private const val MAX_URL_LENGTH = 2_048

    /**
     * Strips invisible characters, line breaks, and outer whitespace commonly added when
     * copying M3U or Xtream links from messaging apps or browsers.
     */
    fun sanitizePastedUrl(rawInput: String): String {
        return rawInput
            .replace("\uFEFF", "")
            .replace("\u200B", "")
            .replace("\u200C", "")
            .replace("\u200D", "")
            .replace("\r", "")
            .replace("\n", "")
            .trim()
    }

    /**
     * Normalizes an Xtream Codes server base URL entered by the user.
     * Accepts "http://host:port", "https://host", or even full URLs ending in "/player_api.php".
     * Returns null if invalid or using an unsupported scheme.
     */
    fun normalizeXtreamBaseUrl(rawInput: String): String? {
        val trimmed = sanitizePastedUrl(rawInput)
        if (trimmed.isEmpty() || trimmed.length > MAX_URL_LENGTH) return null
        if (trimmed.contains(" ")) return null

        val withScheme = if (trimmed.contains("://")) {
            trimmed
        } else {
            "http://$trimmed"
        }

        val parsed = withScheme.toHttpUrlOrNull() ?: return null
        if (parsed.scheme != "http" && parsed.scheme != "https") return null
        if (parsed.host.isBlank()) return null

        var clean = parsed.newBuilder()
            .query(null)
            .fragment(null)
            .build()
            .toString()
            .trimEnd('/')

        val suffixes = listOf("/player_api.php", "/get.php", "/xmltv.php")
        for (suffix in suffixes) {
            if (clean.endsWith(suffix, ignoreCase = true)) {
                clean = clean.dropLast(suffix.length).trimEnd('/')
            }
        }
        return clean
    }

    /**
     * Validates an M3U / M3U8 playlist URL or stream URL strictly allowing http/https schemes.
     */
    fun validateHttpUrl(rawInput: String): String? {
        val trimmed = sanitizePastedUrl(rawInput)
        if (trimmed.isEmpty() || trimmed.length > MAX_URL_LENGTH) return null

        val parsed = trimmed.toHttpUrlOrNull() ?: return null
        if (parsed.scheme != "http" && parsed.scheme != "https") return null
        if (parsed.host.isBlank()) return null
        return parsed.toString()
    }

    /**
     * Extracts only the host (and non-default port) for safe display without exposing credentials.
     */
    fun extractDisplayHost(url: String): String {
        val parsed = url.toHttpUrlOrNull() ?: return url
        val defaultPort = if (parsed.scheme == "https") 443 else 80
        return if (parsed.port != defaultPort) {
            "${parsed.host}:${parsed.port}"
        } else {
            parsed.host
        }
    }
}
