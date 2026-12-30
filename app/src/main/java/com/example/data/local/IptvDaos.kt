package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM iptv_accounts ORDER BY isActive DESC, lastSyncedAtMs DESC, id DESC")
    fun observeAllAccounts(): Flow<List<IptvAccountEntity>>

    @Query("SELECT * FROM iptv_accounts WHERE isActive = 1 LIMIT 1")
    fun observeActiveAccount(): Flow<IptvAccountEntity?>

    @Query("SELECT * FROM iptv_accounts WHERE id = :accountId LIMIT 1")
    suspend fun getAccountById(accountId: Long): IptvAccountEntity?

    @Query("SELECT * FROM iptv_accounts ORDER BY isActive DESC, lastSyncedAtMs DESC, id DESC")
    suspend fun getAllAccountsOnce(): List<IptvAccountEntity>

    @Query("SELECT * FROM iptv_accounts WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveAccount(): IptvAccountEntity?

    @Query("UPDATE iptv_accounts SET isActive = 0")
    suspend fun clearActiveAccountFlag()

    @Query("UPDATE iptv_accounts SET isActive = 1 WHERE id = :accountId")
    suspend fun setActiveAccountFlag(accountId: Long)

    @Query("UPDATE iptv_accounts SET autoLogin = :enabled WHERE id = :accountId")
    suspend fun setAutoLogin(accountId: Long, enabled: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: IptvAccountEntity): Long

    @Update
    suspend fun updateAccount(account: IptvAccountEntity)

    @Query("DELETE FROM iptv_accounts WHERE id = :accountId")
    suspend fun deleteAccountById(accountId: Long)
}

@Dao
interface CatalogDao {
    /**
     * Returns categories honoring user customization (pinned first, then customOrder if set,
     * falling back to original server sortOrder).
     */
    @Query(
        "SELECT * FROM categories WHERE accountId = :accountId AND contentType = :contentType " +
            "ORDER BY isPinned DESC, COALESCE(customOrder, sortOrder) ASC, sortOrder ASC"
    )
    fun observeCategories(accountId: Long, contentType: String): Flow<List<CategoryEntity>>

    @Query(
        "SELECT * FROM categories WHERE accountId = :accountId AND contentType = :contentType " +
            "AND isHidden = 0 " +
            "ORDER BY isPinned DESC, COALESCE(customOrder, sortOrder) ASC, sortOrder ASC"
    )
    fun observeVisibleCategories(accountId: Long, contentType: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE accountId = :accountId")
    suspend fun getAllCategoriesForAccount(accountId: Long): List<CategoryEntity>

    @Query(
        "SELECT * FROM categories WHERE accountId = :accountId AND contentType = :contentType " +
            "ORDER BY isPinned DESC, COALESCE(customOrder, sortOrder) ASC, sortOrder ASC"
    )
    suspend fun getCategoriesList(accountId: Long, contentType: String): List<CategoryEntity>

    @Query(
        "UPDATE categories SET isPinned = :pinned " +
            "WHERE accountId = :accountId AND contentType = :contentType AND categoryId = :categoryId"
    )
    suspend fun setCategoryPinned(accountId: Long, contentType: String, categoryId: String, pinned: Boolean)

    @Query(
        "UPDATE categories SET isHidden = :hidden " +
            "WHERE accountId = :accountId AND contentType = :contentType AND categoryId = :categoryId"
    )
    suspend fun setCategoryHidden(accountId: Long, contentType: String, categoryId: String, hidden: Boolean)

    @Query(
        "UPDATE categories SET customOrder = :customOrder " +
            "WHERE accountId = :accountId AND contentType = :contentType AND categoryId = :categoryId"
    )
    suspend fun setCategoryCustomOrder(accountId: Long, contentType: String, categoryId: String, customOrder: Int)

    @Query(
        "UPDATE categories SET isPinned = 0, isHidden = 0, customOrder = NULL " +
            "WHERE accountId = :accountId AND contentType = :contentType"
    )
    suspend fun resetCategoryPreferences(accountId: Long, contentType: String)

    @Query("SELECT * FROM live_channels WHERE accountId = :accountId ORDER BY sortOrder ASC")
    fun observeAllLiveChannels(accountId: Long): Flow<List<LiveChannelEntity>>

    @Query(
        "SELECT * FROM live_channels WHERE accountId = :accountId AND categoryId = :categoryId " +
            "ORDER BY sortOrder ASC"
    )
    fun observeLiveChannelsByCategory(accountId: Long, categoryId: String): Flow<List<LiveChannelEntity>>

    @Query(
        "SELECT * FROM live_channels WHERE accountId = :accountId AND name LIKE '%' || :query || '%' " +
            "ORDER BY sortOrder ASC LIMIT 200"
    )
    fun searchLiveChannels(accountId: Long, query: String): Flow<List<LiveChannelEntity>>

    @Query("SELECT * FROM vod_movies WHERE accountId = :accountId ORDER BY sortOrder ASC")
    fun observeAllMovies(accountId: Long): Flow<List<VodMovieEntity>>

    @Query(
        "SELECT * FROM vod_movies WHERE accountId = :accountId AND name LIKE '%' || :query || '%' " +
            "ORDER BY sortOrder ASC LIMIT 100"
    )
    fun searchMovies(accountId: Long, query: String): Flow<List<VodMovieEntity>>

    @Query("SELECT * FROM series_items WHERE accountId = :accountId ORDER BY sortOrder ASC")
    fun observeAllSeries(accountId: Long): Flow<List<SeriesEntity>>

    @Query(
        "SELECT * FROM series_items WHERE accountId = :accountId AND name LIKE '%' || :query || '%' " +
            "ORDER BY sortOrder ASC LIMIT 100"
    )
    fun searchSeries(accountId: Long, query: String): Flow<List<SeriesEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiveChannels(items: List<LiveChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovies(items: List<VodMovieEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeries(items: List<SeriesEntity>)

    @Query("DELETE FROM categories WHERE accountId = :accountId")
    suspend fun clearCategories(accountId: Long)

    @Query("DELETE FROM live_channels WHERE accountId = :accountId")
    suspend fun clearLiveChannels(accountId: Long)

    @Query("DELETE FROM vod_movies WHERE accountId = :accountId")
    suspend fun clearMovies(accountId: Long)

    @Query("DELETE FROM series_items WHERE accountId = :accountId")
    suspend fun clearSeries(accountId: Long)
}

@Dao
interface UserActivityDao {
    @Query("SELECT * FROM favorites WHERE accountId = :accountId ORDER BY addedAtMs DESC")
    fun observeFavorites(accountId: Long): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites WHERE accountId = :accountId AND contentType = :contentType ORDER BY addedAtMs DESC")
    fun observeFavoritesByType(accountId: Long, contentType: String): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM watch_history WHERE accountId = :accountId ORDER BY watchedAtMs DESC LIMIT 50")
    fun observeWatchHistory(accountId: Long): Flow<List<WatchHistoryEntity>>

    @Query(
        "SELECT * FROM watch_history WHERE accountId = :accountId AND contentType = :contentType " +
            "ORDER BY watchedAtMs DESC LIMIT 1"
    )
    fun observeLastWatched(accountId: Long, contentType: String): Flow<WatchHistoryEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE accountId = :accountId AND contentType = :contentType AND itemId = :itemId")
    suspend fun removeFavorite(accountId: Long, contentType: String, itemId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchHistory(entry: WatchHistoryEntity)
}

@Dao
interface EpgDao {
    @Query(
        "SELECT * FROM epg_programs WHERE accountId = :accountId " +
            "AND endEpochSec >= :nowEpochSec " +
            "ORDER BY epgChannelId ASC, startEpochSec ASC"
    )
    fun observeUpcomingPrograms(accountId: Long, nowEpochSec: Long): Flow<List<EpgProgramEntity>>

    @Query(
        "SELECT * FROM epg_programs WHERE accountId = :accountId " +
            "AND epgChannelId = :epgChannelId AND endEpochSec >= :nowEpochSec " +
            "ORDER BY startEpochSec ASC LIMIT 12"
    )
    fun observeChannelPrograms(
        accountId: Long,
        epgChannelId: String,
        nowEpochSec: Long
    ): Flow<List<EpgProgramEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrograms(items: List<EpgProgramEntity>)

    @Query("DELETE FROM epg_programs WHERE accountId = :accountId")
    suspend fun clearPrograms(accountId: Long)

    @Query("DELETE FROM epg_programs")
    suspend fun clearAllPrograms()
}
