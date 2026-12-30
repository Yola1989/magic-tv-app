package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SeriesEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.remote.EpisodeItem
import com.example.data.remote.SeriesDetails
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCardElevated
import com.example.ui.theme.MagicCardSlate
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicSurfaceNavy
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary
import com.example.ui.theme.MagicWarning

@Composable
fun SeriesDetailScreen(
    series: SeriesEntity,
    details: SeriesDetails?,
    isLoading: Boolean,
    isFavorite: Boolean,
    selectedSeasonNumber: Int?,
    watchHistory: WatchHistoryEntity?,
    isTv: Boolean,
    onSelectSeason: (Int) -> Unit,
    onPlayEpisode: (EpisodeItem) -> Unit,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val title = details?.title?.ifBlank { series.name } ?: series.name
    val backdrop = details?.backdropUrl?.ifBlank { series.backdropUrl.ifBlank { series.coverUrl } }
        ?: series.backdropUrl.ifBlank { series.coverUrl }
    val rating = details?.rating?.ifBlank { series.rating } ?: series.rating
    val seasons = details?.seasons.orEmpty()
    val currentSeason = seasons.firstOrNull { it.seasonNumber == selectedSeasonNumber } ?: seasons.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MagicObsidian)
            .testTag("series_detail_screen"),
        contentPadding = PaddingValues(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTv) 260.dp else 210.dp)
            ) {
                if (backdrop.startsWith("http://", true) || backdrop.startsWith("https://", true)) {
                    AsyncImage(
                        model = backdrop,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MagicObsidian.copy(alpha = 0.45f),
                                    MagicObsidian.copy(alpha = 0.72f),
                                    MagicObsidian
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MagicObsidian.copy(alpha = 0.65f))
                            .testTag("btn_series_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.vod_back),
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MagicObsidian.copy(alpha = 0.65f))
                            .testTag("btn_series_detail_fav")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(
                                if (isFavorite) R.string.player_favorite_remove else R.string.player_favorite_add
                            ),
                            tint = if (isFavorite) Color(0xFFFF5C8A) else Color.White
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 920.dp)
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MagicTextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (rating.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MagicWarning.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = MagicWarning, modifier = Modifier.size(13.dp))
                                Text(rating.take(4), style = MaterialTheme.typography.labelSmall, color = MagicWarning, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (!details?.genre.isNullOrBlank()) {
                        Text(details!!.genre, style = MaterialTheme.typography.labelMedium, color = MagicTextMuted)
                    }
                }
                if (!details?.plot.isNullOrBlank()) {
                    Text(details!!.plot, style = MaterialTheme.typography.bodyMedium, color = MagicTextSecondary)
                }

                if (isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(color = MagicCyanGlow, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.vod_loading_details), style = MaterialTheme.typography.bodySmall, color = MagicTextSecondary)
                    }
                } else {
                    Text(
                        text = stringResource(R.string.vod_seasons_heading),
                        style = MaterialTheme.typography.titleMedium,
                        color = MagicTextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    if (seasons.isEmpty()) {
                        Text(
                            text = stringResource(R.string.vod_no_episodes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MagicTextMuted
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(seasons, key = { it.seasonNumber }) { season ->
                                val selected = season.seasonNumber == currentSeason?.seasonNumber
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectSeason(season.seasonNumber) }
                                        .testTag("season_chip_${season.seasonNumber}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MagicElectricBlue else MagicSurfaceNavy,
                                    border = BorderStroke(1.dp, if (selected) MagicCyanGlow else MagicBorderSubtle)
                                ) {
                                    Text(
                                        text = stringResource(R.string.vod_season_label, season.seasonNumber),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.White else MagicTextSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (currentSeason != null) {
            items(currentSeason.episodes, key = { it.episodeId }) { episode ->
                val isLastWatched = watchHistory?.episodeId == episode.episodeId
                val progress = if (isLastWatched) computeResumeFraction(watchHistory) else 0f

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 920.dp)
                        .padding(horizontal = 18.dp, vertical = 5.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPlayEpisode(episode) }
                            .testTag("episode_row_${episode.episodeId}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isLastWatched) MagicCardElevated else MagicCardSlate.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, if (isLastWatched) MagicElectricBlue else MagicBorderSubtle)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(MagicElectricBlue.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.vod_episode_label, episode.episodeNumber),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MagicCyanGlow,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = episode.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MagicTextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (episode.plot.isNotBlank()) {
                                        Text(
                                            text = episode.plot,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MagicTextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (episode.duration.isNotBlank()) {
                                        Text(
                                            text = episode.duration,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MagicTextMuted
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.vod_play),
                                    tint = MagicCyanGlow
                                )
                            }
                            if (progress > 0.02f) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = MagicElectricBlue,
                                    trackColor = MagicBorderSubtle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
