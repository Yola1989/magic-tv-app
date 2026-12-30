package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object AccountType {
    const val XTREAM = "XTREAM"
    const val M3U = "M3U"
    const val DEMO = "DEMO"
}

object ContentType {
    const val LIVE = "LIVE"
    const val VOD = "VOD"
    const val SERIES = "SERIES"
}

@Entity(tableName = "iptv_accounts")
data class IptvAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val accountType: String,
    val serverUrl: String,
    val username: String,
    val encryptedPassword: String,
    val encryptedM3uUrl: String,
    val rememberCredentials: Boolean = true,
    val autoLogin: Boolean = true,
    val isActive: Boolean = false,
    val status: String = "",
    val expDateEpochSec: Long? = null,
    val isTrial: Boolean = false,
    val activeConnections: Int? = null,
    val maxConnections: Int? = null,
    val liveCategoriesCount: Int = 0,
    val liveChannelsCount: Int = 0,
    val vodCategoriesCount: Int = 0,
    val vodMoviesCount: Int = 0,
    val seriesCategoriesCount: Int = 0,
    val seriesCount: Int = 0,
    val lastSyncedAtMs: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "categories",
    primaryKeys = ["accountId", "contentType", "categoryId"],
    foreignKeys = [
        ForeignKey(
            entity = IptvAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("accountId"), Index(value = ["accountId", "contentType", "sortOrder"])]
)
data class CategoryEntity(
    val accountId: Long,
    val contentType: String,
    val categoryId: String,
    val name: String,
    val parentId: Int = 0,
    val sortOrder: Int,
    val isPinned: Boolean = false,
    val isHidden: Boolean = false,
    val customOrder: Int? = null
)

@Entity(
    tableName = "live_channels",
    primaryKeys = ["accountId", "streamId"],
    foreignKeys = [
        ForeignKey(
            entity = IptvAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("accountId"), Index(value = ["accountId", "categoryId", "sortOrder"])]
)
data class LiveChannelEntity(
    val accountId: Long,
    val streamId: String,
    val num: Int,
    val name: String,
    val streamIcon: String,
    val epgChannelId: String,
    val categoryId: String,
    val streamUrl: String,
    val containerExtension: String,
    val sortOrder: Int
)

@Entity(
    tableName = "vod_movies",
    primaryKeys = ["accountId", "streamId"],
    foreignKeys = [
        ForeignKey(
            entity = IptvAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("accountId"), Index(value = ["accountId", "categoryId", "sortOrder"])]
)
data class VodMovieEntity(
    val accountId: Long,
    val streamId: String,
    val name: String,
    val streamIcon: String,
    val categoryId: String,
    val rating: String,
    val containerExtension: String,
    val streamUrl: String,
    val addedEpochSec: Long? = null,
    val sortOrder: Int
)

@Entity(
    tableName = "series_items",
    primaryKeys = ["accountId", "seriesId"],
    foreignKeys = [
        ForeignKey(
            entity = IptvAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("accountId"), Index(value = ["accountId", "categoryId", "sortOrder"])]
)
data class SeriesEntity(
    val accountId: Long,
    val seriesId: String,
    val name: String,
    val coverUrl: String,
    val backdropUrl: String,
    val plot: String,
    val cast: String,
    val director: String,
    val genre: String,
    val releaseDate: String,
    val rating: String,
    val categoryId: String,
    val sortOrder: Int
)

@Entity(
    tableName = "favorites",
    primaryKeys = ["accountId", "contentType", "itemId"],
    foreignKeys = [
        ForeignKey(
            entity = IptvAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("accountId")]
)
data class FavoriteEntity(
    val accountId: Long,
    val contentType: String,
    val itemId: String,
    val title: String,
    val posterUrl: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "watch_history",
    primaryKeys = ["accountId", "contentType", "itemId"],
    foreignKeys = [
        ForeignKey(
            entity = IptvAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("accountId"), Index(value = ["accountId", "watchedAtMs"])]
)
data class WatchHistoryEntity(
    val accountId: Long,
    val contentType: String,
    val itemId: String,
    val title: String,
    val posterUrl: String,
    val streamUrl: String,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodeId: String? = null,
    val watchedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "epg_programs",
    primaryKeys = ["accountId", "epgChannelId", "startEpochSec"],
    foreignKeys = [
        ForeignKey(
            entity = IptvAccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["accountId", "epgChannelId", "startEpochSec"])]
)
data class EpgProgramEntity(
    val accountId: Long,
    val epgChannelId: String,
    val title: String,
    val description: String,
    val startEpochSec: Long,
    val endEpochSec: Long
)
