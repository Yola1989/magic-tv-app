package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AccountType
import com.example.data.local.CategoryEntity
import com.example.data.local.ContentType
import com.example.data.local.EpgProgramEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.IptvAccountEntity
import com.example.data.local.LiveChannelEntity
import com.example.data.local.MagicTvDatabase
import com.example.data.local.SeriesEntity
import com.example.data.local.VodMovieEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.remote.M3uParser
import com.example.data.remote.NetworkClientFactory
import com.example.data.remote.UrlValidator
import com.example.data.remote.XmltvParser
import com.example.data.remote.XtreamApiService
import com.example.data.remote.XtreamParser
import com.example.data.security.CredentialCipher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

sealed interface SyncStage {
    data object Idle : SyncStage
    data object Authenticating : SyncStage
    data object LoadingLiveCategories : SyncStage
    data object LoadingLiveChannels : SyncStage
    data object LoadingMovieCategories : SyncStage
    data object LoadingMovies : SyncStage
    data object LoadingSeriesCategories : SyncStage
    data object LoadingSeries : SyncStage
    data object DownloadingPlaylist : SyncStage
    data object SavingLibrary : SyncStage
}

sealed interface LoginFailure {
    data object InvalidUrl : LoginFailure
    data object EmptyCredentials : LoginFailure
    data object InvalidCredentials : LoginFailure
    data object AccountExpired : LoginFailure
    data object AccountInactive : LoginFailure
    data object EmptyPlaylist : LoginFailure
    data object NetworkUnreachable : LoginFailure
    data object Timeout : LoginFailure
    data object SslError : LoginFailure
    data object MissingSavedPassword : LoginFailure
    data object RemoteConfigUnavailable : LoginFailure
    data class HttpError(val code: Int) : LoginFailure
    data object Unknown : LoginFailure
}

sealed interface SyncResult {
    data class Success(val account: IptvAccountEntity) : SyncResult
    data class Error(val failure: LoginFailure) : SyncResult
}

sealed interface EpgRefreshResult {
    data class Success(val programCount: Int) : EpgRefreshResult
    data object Unavailable : EpgRefreshResult
    data object Failed : EpgRefreshResult
}

class IptvRepository(
    private val database: MagicTvDatabase,
    private val apiService: XtreamApiService
) {
    private val accountDao = database.accountDao()
    private val catalogDao = database.catalogDao()
    private val activityDao = database.userActivityDao()
    private val epgDao = database.epgDao()

    val accountsFlow: Flow<List<IptvAccountEntity>> = accountDao.observeAllAccounts()
    val activeAccountFlow: Flow<IptvAccountEntity?> = accountDao.observeActiveAccount()

    // --- Reactive Catalog, Bouquet, Activity & EPG Flows ---

    fun observeCategories(accountId: Long, contentType: String): Flow<List<CategoryEntity>> =
        catalogDao.observeCategories(accountId, contentType)

    fun observeVisibleCategories(accountId: Long, contentType: String): Flow<List<CategoryEntity>> =
        catalogDao.observeVisibleCategories(accountId, contentType)

    fun observeAllLiveChannels(accountId: Long): Flow<List<LiveChannelEntity>> =
        catalogDao.observeAllLiveChannels(accountId)

    fun observeAllMovies(accountId: Long): Flow<List<VodMovieEntity>> =
        catalogDao.observeAllMovies(accountId)

    fun observeAllSeries(accountId: Long): Flow<List<SeriesEntity>> =
        catalogDao.observeAllSeries(accountId)

    fun observeFavorites(accountId: Long): Flow<List<FavoriteEntity>> =
        activityDao.observeFavorites(accountId)

    fun observeWatchHistory(accountId: Long): Flow<List<WatchHistoryEntity>> =
        activityDao.observeWatchHistory(accountId)

    fun observeLastWatchedLive(accountId: Long): Flow<WatchHistoryEntity?> =
        activityDao.observeLastWatched(accountId, ContentType.LIVE)

    fun observeUpcomingEpg(accountId: Long): Flow<List<EpgProgramEntity>> =
        epgDao.observeUpcomingPrograms(accountId, System.currentTimeMillis() / 1_000L)

    // --- Bouquet / Category Customization ---

    suspend fun toggleCategoryPin(
        accountId: Long,
        contentType: String,
        categoryId: String,
        currentPinned: Boolean
    ) = withContext(Dispatchers.IO) {
        catalogDao.setCategoryPinned(accountId, contentType, categoryId, !currentPinned)
    }

    suspend fun toggleCategoryHidden(
        accountId: Long,
        contentType: String,
        categoryId: String,
        currentHidden: Boolean
    ) = withContext(Dispatchers.IO) {
        catalogDao.setCategoryHidden(accountId, contentType, categoryId, !currentHidden)
    }

    suspend fun moveCategory(
        accountId: Long,
        contentType: String,
        categoryId: String,
        moveUp: Boolean
    ) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val ordered = catalogDao.getCategoriesList(accountId, contentType).toMutableList()
            val index = ordered.indexOfFirst { it.categoryId == categoryId }
            if (index < 0) return@withTransaction
            val targetIndex = if (moveUp) index - 1 else index + 1
            if (targetIndex !in ordered.indices) return@withTransaction

            // Only allow moving within the same pinned group so visual order matches expectations.
            if (ordered[index].isPinned != ordered[targetIndex].isPinned) return@withTransaction

            val temp = ordered[index]
            ordered[index] = ordered[targetIndex]
            ordered[targetIndex] = temp

            ordered.forEachIndexed { idx, cat ->
                catalogDao.setCategoryCustomOrder(accountId, contentType, cat.categoryId, idx)
            }
        }
    }

    suspend fun resetCategoryOrder(accountId: Long, contentType: String) = withContext(Dispatchers.IO) {
        catalogDao.resetCategoryPreferences(accountId, contentType)
    }

    // --- Favorites & Watch History ---

    suspend fun toggleFavoriteLive(
        accountId: Long,
        channel: LiveChannelEntity,
        currentlyFavorite: Boolean
    ) = withContext(Dispatchers.IO) {
        if (currentlyFavorite) {
            activityDao.removeFavorite(accountId, ContentType.LIVE, channel.streamId)
        } else {
            activityDao.upsertFavorite(
                FavoriteEntity(
                    accountId = accountId,
                    contentType = ContentType.LIVE,
                    itemId = channel.streamId,
                    title = channel.name,
                    posterUrl = channel.streamIcon
                )
            )
        }
    }

    suspend fun recordLiveWatched(accountId: Long, channel: LiveChannelEntity) = withContext(Dispatchers.IO) {
        activityDao.upsertWatchHistory(
            WatchHistoryEntity(
                accountId = accountId,
                contentType = ContentType.LIVE,
                itemId = channel.streamId,
                title = channel.name,
                posterUrl = channel.streamIcon,
                streamUrl = channel.streamUrl,
                watchedAtMs = System.currentTimeMillis()
            )
        )
    }

    // --- Real XMLTV EPG Refresh ---

    suspend fun refreshEpgForAccount(accountId: Long): EpgRefreshResult = withContext(Dispatchers.IO) {
        val account = accountDao.getAccountById(accountId) ?: return@withContext EpgRefreshResult.Unavailable
        if (account.accountType != AccountType.XTREAM || account.encryptedPassword.isEmpty()) {
            return@withContext EpgRefreshResult.Unavailable
        }
        val password = runCatching { CredentialCipher.decrypt(account.encryptedPassword) }.getOrNull()
            ?: return@withContext EpgRefreshResult.Unavailable

        val epgUrl = "${account.serverUrl.trimEnd('/')}/xmltv.php"
        try {
            var response = apiService.downloadXmltv(epgUrl, account.username, password)
            if (response.code() == 403 || response.code() == 406) {
                for (ua in NetworkClientFactory.USER_AGENT_FALLBACKS.drop(1)) {
                    response.body()?.close()
                    response = apiService.downloadXmltv(epgUrl, account.username, password, userAgent = ua)
                    if (response.code() != 403 && response.code() != 406) break
                }
            }
            if (!response.isSuccessful) {
                response.body()?.close()
                return@withContext EpgRefreshResult.Failed
            }
            val body = response.body() ?: return@withContext EpgRefreshResult.Unavailable
            val programs = body.byteStream().use { stream ->
                XmltvParser.parse(stream, accountId)
            }
            database.withTransaction {
                epgDao.clearPrograms(accountId)
                programs.chunked(500).forEach { epgDao.insertPrograms(it) }
            }
            EpgRefreshResult.Success(programs.size)
        } catch (_: Throwable) {
            EpgRefreshResult.Failed
        }
    }

    // --- Xtream & M3U Authentication & Sync ---

    suspend fun connectAndSyncXtreamWithFailover(
        profileName: String,
        candidateHosts: List<String>,
        rawUsername: String,
        rawPassword: String,
        rememberCredentials: Boolean,
        autoLogin: Boolean,
        existingAccountId: Long? = null,
        onProgress: (SyncStage) -> Unit
    ): SyncResult {
        val username = rawUsername.trim()
        if (username.isEmpty() || rawPassword.isEmpty()) {
            return SyncResult.Error(LoginFailure.EmptyCredentials)
        }
        val normalizedHosts = candidateHosts
            .mapNotNull { UrlValidator.normalizeXtreamBaseUrl(it) }
            .distinct()
        if (normalizedHosts.isEmpty()) {
            return SyncResult.Error(LoginFailure.RemoteConfigUnavailable)
        }

        var lastError: SyncResult.Error = SyncResult.Error(LoginFailure.NetworkUnreachable)
        for (host in normalizedHosts) {
            val result = connectAndSyncXtream(
                profileName = profileName,
                rawServerUrl = host,
                rawUsername = username,
                rawPassword = rawPassword,
                rememberCredentials = rememberCredentials,
                autoLogin = autoLogin,
                existingAccountId = existingAccountId,
                onProgress = onProgress
            )
            when (result) {
                is SyncResult.Success -> return result
                is SyncResult.Error -> {
                    lastError = result
                    if (!isHostFailoverCandidate(result.failure)) {
                        return result
                    }
                }
            }
        }
        return lastError
    }

    private fun isHostFailoverCandidate(failure: LoginFailure): Boolean {
        return when (failure) {
            LoginFailure.NetworkUnreachable,
            LoginFailure.Timeout,
            LoginFailure.SslError -> true
            is LoginFailure.HttpError ->
                failure.code == 403 || failure.code == 404 || failure.code == 406 || failure.code in 500..599
            else -> false
        }
    }

    suspend fun connectAndSyncXtream(
        profileName: String,
        rawServerUrl: String,
        rawUsername: String,
        rawPassword: String,
        rememberCredentials: Boolean,
        autoLogin: Boolean,
        existingAccountId: Long? = null,
        onProgress: (SyncStage) -> Unit
    ): SyncResult = withContext(Dispatchers.IO) {
        val baseUrl = UrlValidator.normalizeXtreamBaseUrl(rawServerUrl)
            ?: return@withContext SyncResult.Error(LoginFailure.InvalidUrl)
        val username = rawUsername.trim()
        val password = rawPassword
        if (username.isEmpty() || password.isEmpty()) {
            return@withContext SyncResult.Error(LoginFailure.EmptyCredentials)
        }

        val apiUrl = "$baseUrl/player_api.php"
        try {
            onProgress(SyncStage.Authenticating)
            var activeUserAgent = NetworkClientFactory.DEFAULT_PLAYER_USER_AGENT
            var authResp = apiService.authenticate(apiUrl, username, password, activeUserAgent)
            if (authResp.code() == 403 || authResp.code() == 406) {
                for (ua in NetworkClientFactory.USER_AGENT_FALLBACKS.drop(1)) {
                    authResp.body()?.close()
                    val retryResp = apiService.authenticate(apiUrl, username, password, ua)
                    authResp = retryResp
                    if (retryResp.code() != 403 && retryResp.code() != 406) {
                        activeUserAgent = ua
                        break
                    }
                }
            }
            if (!authResp.isSuccessful) {
                val code = authResp.code()
                authResp.body()?.close()
                return@withContext SyncResult.Error(LoginFailure.HttpError(code))
            }
            val authBody = authResp.body()?.string().orEmpty()
            val authInfo = XtreamParser.parseAuth(authBody)
                ?: return@withContext SyncResult.Error(LoginFailure.InvalidCredentials)

            if (!authInfo.authenticated) {
                return@withContext SyncResult.Error(LoginFailure.InvalidCredentials)
            }
            if (authInfo.status.equals("Expired", ignoreCase = true)) {
                return@withContext SyncResult.Error(LoginFailure.AccountExpired)
            }
            if (authInfo.status.isNotEmpty() &&
                !authInfo.status.equals("Active", ignoreCase = true)
            ) {
                return@withContext SyncResult.Error(LoginFailure.AccountInactive)
            }

            val preferredLiveExt = when {
                "m3u8" in authInfo.allowedOutputFormats -> "m3u8"
                "ts" in authInfo.allowedOutputFormats -> "ts"
                else -> "ts"
            }

            val fallbackName = UrlValidator.extractDisplayHost(baseUrl)
            val displayName = profileName.trim().ifBlank { fallbackName }
            val encryptedPass = if (rememberCredentials) CredentialCipher.encrypt(password) else ""

            val existing = existingAccountId?.let { accountDao.getAccountById(it) }
            val accountId = if (existing != null) {
                accountDao.clearActiveAccountFlag()
                accountDao.updateAccount(
                    existing.copy(
                        name = displayName,
                        accountType = AccountType.XTREAM,
                        serverUrl = baseUrl,
                        username = username,
                        encryptedPassword = encryptedPass,
                        encryptedM3uUrl = "",
                        rememberCredentials = rememberCredentials,
                        autoLogin = autoLogin,
                        isActive = true,
                        status = authInfo.status.ifBlank { "Active" },
                        expDateEpochSec = authInfo.expDateEpochSec,
                        isTrial = authInfo.isTrial,
                        activeConnections = authInfo.activeConnections,
                        maxConnections = authInfo.maxConnections
                    )
                )
                existing.id
            } else {
                accountDao.clearActiveAccountFlag()
                accountDao.insertAccount(
                    IptvAccountEntity(
                        name = displayName,
                        accountType = AccountType.XTREAM,
                        serverUrl = baseUrl,
                        username = username,
                        encryptedPassword = encryptedPass,
                        encryptedM3uUrl = "",
                        rememberCredentials = rememberCredentials,
                        autoLogin = autoLogin,
                        isActive = true,
                        status = authInfo.status.ifBlank { "Active" },
                        expDateEpochSec = authInfo.expDateEpochSec,
                        isTrial = authInfo.isTrial,
                        activeConnections = authInfo.activeConnections,
                        maxConnections = authInfo.maxConnections
                    )
                )
            }

            onProgress(SyncStage.LoadingLiveCategories)
            val liveCategories = XtreamParser.parseCategories(
                safeFetchAction(apiUrl, username, password, "get_live_categories", activeUserAgent),
                accountId,
                ContentType.LIVE
            )

            onProgress(SyncStage.LoadingLiveChannels)
            val liveChannels = XtreamParser.parseLiveChannels(
                rawJson = safeFetchAction(apiUrl, username, password, "get_live_streams", activeUserAgent),
                accountId = accountId,
                baseUrl = baseUrl,
                username = username,
                password = password,
                preferredExt = preferredLiveExt
            )

            onProgress(SyncStage.LoadingMovieCategories)
            val vodCategories = XtreamParser.parseCategories(
                safeFetchAction(apiUrl, username, password, "get_vod_categories", activeUserAgent),
                accountId,
                ContentType.VOD
            )

            onProgress(SyncStage.LoadingMovies)
            val movies = XtreamParser.parseMovies(
                rawJson = safeFetchAction(apiUrl, username, password, "get_vod_streams", activeUserAgent),
                accountId = accountId,
                baseUrl = baseUrl,
                username = username,
                password = password
            )

            onProgress(SyncStage.LoadingSeriesCategories)
            val seriesCategories = XtreamParser.parseCategories(
                safeFetchAction(apiUrl, username, password, "get_series_categories", activeUserAgent),
                accountId,
                ContentType.SERIES
            )

            onProgress(SyncStage.LoadingSeries)
            val series = XtreamParser.parseSeries(
                safeFetchAction(apiUrl, username, password, "get_series", activeUserAgent),
                accountId
            )

            onProgress(SyncStage.SavingLibrary)
            val incomingCategories = liveCategories + vodCategories + seriesCategories
            database.withTransaction {
                // Preserve user bouquet customization (pin/hide/custom order) across re-syncs!
                val previousPrefs = catalogDao.getAllCategoriesForAccount(accountId)
                    .associateBy { it.contentType to it.categoryId }

                val mergedCategories = incomingCategories.map { cat ->
                    val prev = previousPrefs[cat.contentType to cat.categoryId]
                    if (prev != null) {
                        cat.copy(
                            isPinned = prev.isPinned,
                            isHidden = prev.isHidden,
                            customOrder = prev.customOrder
                        )
                    } else cat
                }

                catalogDao.clearCategories(accountId)
                catalogDao.clearLiveChannels(accountId)
                catalogDao.clearMovies(accountId)
                catalogDao.clearSeries(accountId)

                mergedCategories.chunked(500).forEach { catalogDao.insertCategories(it) }
                liveChannels.chunked(500).forEach { catalogDao.insertLiveChannels(it) }
                movies.chunked(500).forEach { catalogDao.insertMovies(it) }
                series.chunked(500).forEach { catalogDao.insertSeries(it) }

                accountDao.getAccountById(accountId)?.let { current ->
                    accountDao.updateAccount(
                        current.copy(
                            isActive = true,
                            liveCategoriesCount = liveCategories.size,
                            liveChannelsCount = liveChannels.size,
                            vodCategoriesCount = vodCategories.size,
                            vodMoviesCount = movies.size,
                            seriesCategoriesCount = seriesCategories.size,
                            seriesCount = series.size,
                            lastSyncedAtMs = System.currentTimeMillis()
                        )
                    )
                }
            }

            val finalAccount = accountDao.getAccountById(accountId)
                ?: return@withContext SyncResult.Error(LoginFailure.Unknown)
            SyncResult.Success(finalAccount)
        } catch (t: Throwable) {
            SyncResult.Error(mapThrowable(t))
        }
    }

    suspend fun connectAndSyncM3u(
        profileName: String,
        rawPlaylistUrl: String,
        autoLogin: Boolean,
        existingAccountId: Long? = null,
        onProgress: (SyncStage) -> Unit
    ): SyncResult = withContext(Dispatchers.IO) {
        val safeUrl = UrlValidator.validateHttpUrl(rawPlaylistUrl)
            ?: return@withContext SyncResult.Error(LoginFailure.InvalidUrl)

        try {
            onProgress(SyncStage.DownloadingPlaylist)
            var response = apiService.downloadPlaylist(safeUrl)
            if (response.code() == 403 || response.code() == 406) {
                for (ua in NetworkClientFactory.USER_AGENT_FALLBACKS.drop(1)) {
                    response.body()?.close()
                    response = apiService.downloadPlaylist(safeUrl, userAgent = ua)
                    if (response.code() != 403 && response.code() != 406) break
                }
            }
            if (!response.isSuccessful) {
                val code = response.code()
                response.body()?.close()
                return@withContext SyncResult.Error(LoginFailure.HttpError(code))
            }

            val body = response.body()
                ?: return@withContext SyncResult.Error(LoginFailure.EmptyPlaylist)

            val host = UrlValidator.extractDisplayHost(safeUrl)
            val displayName = profileName.trim().ifBlank { host }
            val encryptedUrl = CredentialCipher.encrypt(safeUrl)

            val existing = existingAccountId?.let { accountDao.getAccountById(it) }
            val accountId = if (existing != null) {
                accountDao.clearActiveAccountFlag()
                accountDao.updateAccount(
                    existing.copy(
                        name = displayName,
                        accountType = AccountType.M3U,
                        serverUrl = host,
                        username = "",
                        encryptedPassword = "",
                        encryptedM3uUrl = encryptedUrl,
                        rememberCredentials = true,
                        autoLogin = autoLogin,
                        isActive = true,
                        status = "Active"
                    )
                )
                existing.id
            } else {
                accountDao.clearActiveAccountFlag()
                accountDao.insertAccount(
                    IptvAccountEntity(
                        name = displayName,
                        accountType = AccountType.M3U,
                        serverUrl = host,
                        username = "",
                        encryptedPassword = "",
                        encryptedM3uUrl = encryptedUrl,
                        rememberCredentials = true,
                        autoLogin = autoLogin,
                        isActive = true,
                        status = "Active"
                    )
                )
            }

            val parsed = body.byteStream().use { stream -> M3uParser.parse(stream, accountId) }
            if (parsed.liveChannels.isEmpty() && parsed.movies.isEmpty()) {
                if (existing == null) accountDao.deleteAccountById(accountId)
                return@withContext SyncResult.Error(LoginFailure.EmptyPlaylist)
            }

            saveM3uParsed(accountId, parsed, onProgress)
        } catch (t: Throwable) {
            SyncResult.Error(mapThrowable(t))
        }
    }

    suspend fun importLocalM3u(
        profileName: String,
        sourceLabel: String,
        streamProvider: () -> InputStream?,
        autoLogin: Boolean,
        onProgress: (SyncStage) -> Unit
    ): SyncResult = withContext(Dispatchers.IO) {
        try {
            onProgress(SyncStage.DownloadingPlaylist)
            val displayName = profileName.trim().ifBlank { sourceLabel.ifBlank { "Local M3U" } }

            accountDao.clearActiveAccountFlag()
            val accountId = accountDao.insertAccount(
                IptvAccountEntity(
                    name = displayName,
                    accountType = AccountType.M3U,
                    serverUrl = sourceLabel.ifBlank { "Local M3U" },
                    username = "",
                    encryptedPassword = "",
                    encryptedM3uUrl = "",
                    rememberCredentials = true,
                    autoLogin = autoLogin,
                    isActive = true,
                    status = "Active"
                )
            )

            val parsed = streamProvider()?.use { stream -> M3uParser.parse(stream, accountId) }
                ?: run {
                    accountDao.deleteAccountById(accountId)
                    return@withContext SyncResult.Error(LoginFailure.EmptyPlaylist)
                }

            if (parsed.liveChannels.isEmpty() && parsed.movies.isEmpty()) {
                accountDao.deleteAccountById(accountId)
                return@withContext SyncResult.Error(LoginFailure.EmptyPlaylist)
            }

            saveM3uParsed(accountId, parsed, onProgress)
        } catch (t: Throwable) {
            SyncResult.Error(mapThrowable(t))
        }
    }

    private suspend fun saveM3uParsed(
        accountId: Long,
        parsed: com.example.data.remote.ParsedM3uPlaylist,
        onProgress: (SyncStage) -> Unit
    ): SyncResult {
        val liveCatCount = parsed.categories.count { it.contentType == ContentType.LIVE }
        val vodCatCount = parsed.categories.count { it.contentType == ContentType.VOD }

        onProgress(SyncStage.SavingLibrary)
        database.withTransaction {
            val previousByName = catalogDao.getAllCategoriesForAccount(accountId)
                .associateBy { it.contentType to it.name.lowercase() }

            val mergedCats = parsed.categories.map { cat ->
                val prev = previousByName[cat.contentType to cat.name.lowercase()]
                if (prev != null) {
                    cat.copy(isPinned = prev.isPinned, isHidden = prev.isHidden, customOrder = prev.customOrder)
                } else cat
            }

            catalogDao.clearCategories(accountId)
            catalogDao.clearLiveChannels(accountId)
            catalogDao.clearMovies(accountId)
            catalogDao.clearSeries(accountId)

            mergedCats.chunked(500).forEach { catalogDao.insertCategories(it) }
            parsed.liveChannels.chunked(500).forEach { catalogDao.insertLiveChannels(it) }
            parsed.movies.chunked(500).forEach { catalogDao.insertMovies(it) }

            accountDao.getAccountById(accountId)?.let { current ->
                accountDao.updateAccount(
                    current.copy(
                        isActive = true,
                        liveCategoriesCount = liveCatCount,
                        liveChannelsCount = parsed.liveChannels.size,
                        vodCategoriesCount = vodCatCount,
                        vodMoviesCount = parsed.movies.size,
                        seriesCategoriesCount = 0,
                        seriesCount = 0,
                        lastSyncedAtMs = System.currentTimeMillis()
                    )
                )
            }
        }

        val finalAccount = accountDao.getAccountById(accountId)
            ?: return SyncResult.Error(LoginFailure.Unknown)
        return SyncResult.Success(finalAccount)
    }

    suspend fun resyncAccount(
        accountId: Long,
        fallbackHostsProvider: (suspend (IptvAccountEntity) -> List<String>)? = null,
        onProgress: (SyncStage) -> Unit
    ): SyncResult = withContext(Dispatchers.IO) {
        val account = accountDao.getAccountById(accountId)
            ?: return@withContext SyncResult.Error(LoginFailure.Unknown)

        return@withContext when (account.accountType) {
            AccountType.XTREAM -> {
                if (account.encryptedPassword.isEmpty()) {
                    return@withContext SyncResult.Error(LoginFailure.MissingSavedPassword)
                }
                val decryptedPass = try {
                    CredentialCipher.decrypt(account.encryptedPassword)
                } catch (_: Throwable) {
                    return@withContext SyncResult.Error(LoginFailure.MissingSavedPassword)
                }
                val primaryResult = connectAndSyncXtream(
                    profileName = account.name,
                    rawServerUrl = account.serverUrl,
                    rawUsername = account.username,
                    rawPassword = decryptedPass,
                    rememberCredentials = account.rememberCredentials,
                    autoLogin = account.autoLogin,
                    existingAccountId = account.id,
                    onProgress = onProgress
                )
                if (primaryResult is SyncResult.Error &&
                    isHostFailoverCandidate(primaryResult.failure) &&
                    fallbackHostsProvider != null
                ) {
                    val savedNormalized = UrlValidator.normalizeXtreamBaseUrl(account.serverUrl)
                    val backupHosts = fallbackHostsProvider(account)
                        .mapNotNull { UrlValidator.normalizeXtreamBaseUrl(it) }
                        .distinct()
                        .filterNot { it.equals(savedNormalized, ignoreCase = true) }
                    if (backupHosts.isNotEmpty()) {
                        connectAndSyncXtreamWithFailover(
                            profileName = account.name,
                            candidateHosts = backupHosts,
                            rawUsername = account.username,
                            rawPassword = decryptedPass,
                            rememberCredentials = account.rememberCredentials,
                            autoLogin = account.autoLogin,
                            existingAccountId = account.id,
                            onProgress = onProgress
                        )
                    } else {
                        primaryResult
                    }
                } else {
                    primaryResult
                }
            }
            AccountType.M3U -> {
                if (account.encryptedM3uUrl.isEmpty()) {
                    return@withContext SyncResult.Error(LoginFailure.InvalidUrl)
                }
                val decryptedUrl = try {
                    CredentialCipher.decrypt(account.encryptedM3uUrl)
                } catch (_: Throwable) {
                    return@withContext SyncResult.Error(LoginFailure.InvalidUrl)
                }
                connectAndSyncM3u(
                    profileName = account.name,
                    rawPlaylistUrl = decryptedUrl,
                    autoLogin = account.autoLogin,
                    existingAccountId = account.id,
                    onProgress = onProgress
                )
            }
            AccountType.DEMO -> openDemoPreviewAccount()
            else -> SyncResult.Error(LoginFailure.Unknown)
        }
    }

    /**
     * Explicit, isolated local preview mode requested when testing from a cloud emulator
     * blocked by panel firewalls (e.g., Cloudflare HTTP 403). Uses real public open HLS test
     * streams and clearly labeled [DEMO] entries so real accounts stay completely separate.
     */
    suspend fun openDemoPreviewAccount(): SyncResult = withContext(Dispatchers.IO) {
        val muxHls = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
        val appleHls = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8"

        val existingDemo = accountDao.getAllAccountsOnce()
            .firstOrNull { it.accountType == AccountType.DEMO }

        accountDao.clearActiveAccountFlag()
        val accountId = if (existingDemo != null) {
            accountDao.setActiveAccountFlag(existingDemo.id)
            existingDemo.id
        } else {
            accountDao.insertAccount(
                IptvAccountEntity(
                    name = "MAGIC TV [DEMO]",
                    accountType = AccountType.DEMO,
                    serverUrl = "Local Preview (Public Test Streams)",
                    username = "",
                    encryptedPassword = "",
                    encryptedM3uUrl = "",
                    rememberCredentials = false,
                    autoLogin = false,
                    isActive = true,
                    status = "DEMO",
                    liveCategoriesCount = 6,
                    liveChannelsCount = 12,
                    vodCategoriesCount = 1,
                    vodMoviesCount = 3,
                    seriesCategoriesCount = 1,
                    seriesCount = 2,
                    lastSyncedAtMs = System.currentTimeMillis()
                )
            )
        }

        val categories = listOf(
            CategoryEntity(accountId, ContentType.LIVE, "demo_sports", "Sports [DEMO]", 0, sortOrder = 0),
            CategoryEntity(accountId, ContentType.LIVE, "demo_news", "News [DEMO]", 0, sortOrder = 1),
            CategoryEntity(accountId, ContentType.LIVE, "demo_cinema", "Cinema [DEMO]", 0, sortOrder = 2),
            CategoryEntity(accountId, ContentType.LIVE, "demo_kids", "Kids [DEMO]", 0, sortOrder = 3),
            CategoryEntity(accountId, ContentType.LIVE, "demo_docs", "Documentary [DEMO]", 0, sortOrder = 4),
            CategoryEntity(accountId, ContentType.LIVE, "demo_morocco", "Morocco [DEMO]", 0, sortOrder = 5)
        )

        val channels = listOf(
            LiveChannelEntity(accountId, "d1", 1, "Sport Live 1 [DEMO]", "", "demo.sport1", "demo_sports", muxHls, "m3u8", 0),
            LiveChannelEntity(accountId, "d2", 2, "Sport Live 2 [DEMO]", "", "demo.sport2", "demo_sports", appleHls, "m3u8", 1),
            LiveChannelEntity(accountId, "d3", 3, "World News [DEMO]", "", "demo.news1", "demo_news", appleHls, "m3u8", 2),
            LiveChannelEntity(accountId, "d4", 4, "Business HD [DEMO]", "", "demo.news2", "demo_news", muxHls, "m3u8", 3),
            LiveChannelEntity(accountId, "d5", 5, "Cinema One [DEMO]", "", "demo.cin1", "demo_cinema", muxHls, "m3u8", 4),
            LiveChannelEntity(accountId, "d6", 6, "Classic Film [DEMO]", "", "demo.cin2", "demo_cinema", appleHls, "m3u8", 5),
            LiveChannelEntity(accountId, "d7", 7, "Kids TV [DEMO]", "", "demo.kids1", "demo_kids", muxHls, "m3u8", 6),
            LiveChannelEntity(accountId, "d8", 8, "Cartoon Box [DEMO]", "", "demo.kids2", "demo_kids", appleHls, "m3u8", 7),
            LiveChannelEntity(accountId, "d9", 9, "Nature HD [DEMO]", "", "demo.doc1", "demo_docs", appleHls, "m3u8", 8),
            LiveChannelEntity(accountId, "d10", 10, "Science TV [DEMO]", "", "demo.doc2", "demo_docs", muxHls, "m3u8", 9),
            LiveChannelEntity(accountId, "d11", 11, "Morocco One [DEMO]", "", "demo.ma1", "demo_morocco", muxHls, "m3u8", 10),
            LiveChannelEntity(accountId, "d12", 12, "Morocco News [DEMO]", "", "demo.ma2", "demo_morocco", appleHls, "m3u8", 11)
        )

        val movies = listOf(
            VodMovieEntity(accountId, "dm1", "Big Buck Bunny [DEMO]", "", "demo_vod", "8.0", "m3u8", muxHls, sortOrder = 0),
            VodMovieEntity(accountId, "dm2", "Horizon Test [DEMO]", "", "demo_vod", "7.5", "m3u8", appleHls, sortOrder = 1),
            VodMovieEntity(accountId, "dm3", "Cinema Sample [DEMO]", "", "demo_vod", "8.2", "m3u8", muxHls, sortOrder = 2)
        )

        val series = listOf(
            SeriesEntity(accountId, "ds1", "Travel Atlas [DEMO]", "", "", "Demo series entry", "", "", "Doc", "2026", "8.1", "demo_ser", 0),
            SeriesEntity(accountId, "ds2", "Night Signals [DEMO]", "", "", "Demo series entry", "", "", "Drama", "2026", "7.9", "demo_ser", 1)
        )

        val now = System.currentTimeMillis() / 1_000L
        val epg = channels.flatMap { ch ->
            listOf(
                EpgProgramEntity(
                    accountId = accountId,
                    epgChannelId = ch.epgChannelId,
                    title = "${ch.name} — Live Broadcast",
                    description = "Public demo EPG schedule entry.",
                    startEpochSec = now - 900L,
                    endEpochSec = now + 2_700L
                ),
                EpgProgramEntity(
                    accountId = accountId,
                    epgChannelId = ch.epgChannelId,
                    title = "${ch.name} — Evening Show",
                    description = "Upcoming demo program.",
                    startEpochSec = now + 2_700L,
                    endEpochSec = now + 6_300L
                )
            )
        }

        database.withTransaction {
            val previousPrefs = catalogDao.getAllCategoriesForAccount(accountId)
                .associateBy { it.contentType to it.categoryId }
            val mergedCats = categories.map { cat ->
                val prev = previousPrefs[cat.contentType to cat.categoryId]
                if (prev != null) {
                    cat.copy(
                        isPinned = prev.isPinned,
                        isHidden = prev.isHidden,
                        customOrder = prev.customOrder
                    )
                } else cat
            }

            catalogDao.clearCategories(accountId)
            catalogDao.clearLiveChannels(accountId)
            catalogDao.clearMovies(accountId)
            catalogDao.clearSeries(accountId)
            epgDao.clearPrograms(accountId)

            catalogDao.insertCategories(mergedCats)
            catalogDao.insertLiveChannels(channels)
            catalogDao.insertMovies(movies)
            catalogDao.insertSeries(series)
            epgDao.insertPrograms(epg)

            accountDao.getAccountById(accountId)?.let { cur ->
                accountDao.updateAccount(
                    cur.copy(
                        isActive = true,
                        liveCategoriesCount = mergedCats.size,
                        liveChannelsCount = channels.size,
                        vodMoviesCount = movies.size,
                        seriesCount = series.size,
                        lastSyncedAtMs = System.currentTimeMillis()
                    )
                )
            }
        }

        val finalAccount = accountDao.getAccountById(accountId)
            ?: return@withContext SyncResult.Error(LoginFailure.Unknown)
        SyncResult.Success(finalAccount)
    }

    suspend fun activateAccountLocally(accountId: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            accountDao.clearActiveAccountFlag()
            accountDao.setActiveAccountFlag(accountId)
        }
    }

    suspend fun signOutActiveAccount() = withContext(Dispatchers.IO) {
        accountDao.clearActiveAccountFlag()
    }

    suspend fun setAutoLogin(accountId: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        accountDao.setAutoLogin(accountId, enabled)
    }

    suspend fun deleteAccount(accountId: Long) = withContext(Dispatchers.IO) {
        accountDao.deleteAccountById(accountId)
    }

    private suspend fun safeFetchAction(
        apiUrl: String,
        username: String,
        password: String,
        action: String,
        userAgent: String = NetworkClientFactory.DEFAULT_PLAYER_USER_AGENT
    ): String {
        val resp = apiService.fetchAction(apiUrl, username, password, action, userAgent)
        if (!resp.isSuccessful) {
            resp.body()?.close()
            return "[]"
        }
        return resp.body()?.string().orEmpty()
    }

    private fun mapThrowable(t: Throwable): LoginFailure {
        return when (t) {
            is SocketTimeoutException -> LoginFailure.Timeout
            is SSLException -> LoginFailure.SslError
            is UnknownHostException -> LoginFailure.NetworkUnreachable
            is IOException -> LoginFailure.NetworkUnreachable
            else -> LoginFailure.Unknown
        }
    }
}
