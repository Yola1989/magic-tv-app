package com.example.data.remote

import com.example.data.preferences.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

const val DEFAULT_REMOTE_CONFIG_URL =
    "https://raw.githubusercontent.com/Yola1989/magic-tv-config/refs/heads/main/config.json"

data class RemoteServerGroup(
    val name: String,
    val hosts: List<String>
)

data class RemoteHostConfig(
    val servers: List<RemoteServerGroup>
) {
    val allHosts: List<String> = servers
        .flatMap { it.hosts }
        .distinct()

    val isEmpty: Boolean get() = allHosts.isEmpty()

    /**
     * Resolves backup hosts strictly belonging to the account's server group
     * so re-sync never tries unrelated servers (e.g. never mixes Legend OTT with Tiger OTT).
     */
    fun hostsForAccount(
        savedServerUrl: String,
        savedGroupName: String = "",
        accountName: String = ""
    ): List<String> {
        if (servers.isEmpty()) return emptyList()

        val cleanGroup = savedGroupName.trim()
        if (cleanGroup.isNotEmpty()) {
            servers.firstOrNull { it.name.equals(cleanGroup, ignoreCase = true) }?.let {
                return it.hosts
            }
        }

        val normalizedSaved = UrlValidator.normalizeXtreamBaseUrl(savedServerUrl)
        if (normalizedSaved != null) {
            servers.firstOrNull { group ->
                group.hosts.any { it.equals(normalizedSaved, ignoreCase = true) }
            }?.let { return it.hosts }
        }

        val cleanAccountName = accountName.trim()
        if (cleanAccountName.isNotEmpty()) {
            servers.firstOrNull { it.name.equals(cleanAccountName, ignoreCase = true) }?.let {
                return it.hosts
            }
        }

        return if (servers.size == 1) servers.first().hosts else emptyList()
    }

    companion object {
        val EMPTY = RemoteHostConfig(emptyList())
    }
}

/**
 * Defensive parser for the remotely hosted MAGIC TV config.json file.
 * Supports both:
 * 1) Simple single-server format:
 *    { "primary_host": "http://host1:8080", "backup_hosts": ["http://host2:8080"] }
 * 2) Multi-server format (future-proof without APK rebuild):
 *    { "servers": [ { "name": "Server 1", "primary_host": "...", "backup_hosts": [...] } ] }
 */
fun parseRemoteHostConfig(rawJson: String): RemoteHostConfig {
    val trimmed = rawJson.trim().removePrefix("\uFEFF")
    if (!trimmed.startsWith("{")) return RemoteHostConfig.EMPTY

    val root = runCatching { JSONObject(trimmed) }.getOrNull()
        ?: return RemoteHostConfig.EMPTY

    val serversArray = root.optJSONArray("servers")
    if (serversArray != null && serversArray.length() > 0) {
        val groups = buildList {
            for (i in 0 until serversArray.length()) {
                val obj = serversArray.optJSONObject(i) ?: continue
                val hosts = extractNormalizedHosts(obj)
                if (hosts.isEmpty()) continue
                val name = obj.optString("name", "").trim()
                add(RemoteServerGroup(name = name, hosts = hosts))
            }
        }
        if (groups.isNotEmpty()) {
            return RemoteHostConfig(servers = groups)
        }
    }

    val singleHosts = extractNormalizedHosts(root)
    if (singleHosts.isEmpty()) return RemoteHostConfig.EMPTY
    val singleName = root.optString("name", "").trim()
    return RemoteHostConfig(
        servers = listOf(RemoteServerGroup(name = singleName, hosts = singleHosts))
    )
}

private fun extractNormalizedHosts(obj: JSONObject): List<String> {
    val candidates = mutableListOf<String>()

    val primary = obj.optString("primary_host", "").trim()
    if (primary.isNotEmpty()) {
        candidates.add(primary)
    }

    appendArrayHosts(obj.optJSONArray("backup_hosts"), candidates)
    appendArrayHosts(obj.optJSONArray("hosts"), candidates)

    return candidates
        .mapNotNull { UrlValidator.normalizeXtreamBaseUrl(it) }
        .distinct()
}

private fun appendArrayHosts(array: JSONArray?, target: MutableList<String>) {
    if (array == null) return
    for (i in 0 until array.length()) {
        val value = array.optString(i, "").trim()
        if (value.isNotEmpty()) {
            target.add(value)
        }
    }
}

class RemoteConfigRepository(
    okHttpClient: OkHttpClient,
    private val preferences: AppPreferences,
    private val configUrl: String = DEFAULT_REMOTE_CONFIG_URL
) {
    private val fetchClient: OkHttpClient = okHttpClient.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .build()

    private val mutex = Mutex()
    private var memoryConfig: RemoteHostConfig? = null
    private var lastFetchAtMs: Long = 0L

    suspend fun loadConfig(forceRefresh: Boolean = false): RemoteHostConfig = withContext(Dispatchers.IO) {
        mutex.withLock {
            val now = System.currentTimeMillis()
            val cachedInMemory = memoryConfig
            if (!forceRefresh && cachedInMemory != null && !cachedInMemory.isEmpty &&
                (now - lastFetchAtMs) < CACHE_TTL_MS
            ) {
                return@withLock cachedInMemory
            }

            val fetchedRaw = fetchRemoteJson()
            if (fetchedRaw != null) {
                val parsed = parseRemoteHostConfig(fetchedRaw)
                if (!parsed.isEmpty) {
                    memoryConfig = parsed
                    lastFetchAtMs = now
                    runCatching { preferences.setRemoteConfigJson(fetchedRaw) }
                    return@withLock parsed
                }
            }

            if (cachedInMemory != null && !cachedInMemory.isEmpty) {
                return@withLock cachedInMemory
            }

            val diskRaw = runCatching { preferences.getRemoteConfigJson() }.getOrNull().orEmpty()
            val diskParsed = parseRemoteHostConfig(diskRaw)
            if (!diskParsed.isEmpty) {
                memoryConfig = diskParsed
                return@withLock diskParsed
            }

            RemoteHostConfig.EMPTY
        }
    }

    private fun fetchRemoteJson(): String? {
        val request = Request.Builder()
            .url(configUrl)
            .header("Accept", "application/json")
            .header("Cache-Control", "no-cache")
            .build()

        return runCatching {
            fetchClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                response.body?.string()
            }
        }.getOrNull()
    }

    companion object {
        private const val CACHE_TTL_MS = 5 * 60 * 1_000L
    }
}
