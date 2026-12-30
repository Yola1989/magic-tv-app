package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.VodMovieEntity
import com.example.data.local.WatchHistoryEntity
import com.example.data.remote.MovieDetails
import com.example.ui.components.MagicPrimaryButton
import com.example.ui.components.MagicSecondaryButton
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicSurfaceNavy
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary
import com.example.ui.theme.MagicWarning

@Composable
fun MovieDetailScreen(
    movie: VodMovieEntity,
    details: MovieDetails?,
    isLoading: Boolean,
    isFavorite: Boolean,
    watchHistory: WatchHistoryEntity?,
    isTv: Boolean,
    onPlay: (fromBeginning: Boolean) -> Unit,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val title = details?.title?.ifBlank { movie.name } ?: movie.name
    val backdrop = details?.backdropUrl?.ifBlank { movie.streamIcon } ?: movie.streamIcon
    val poster = details?.posterUrl?.ifBlank { movie.streamIcon } ?: movie.streamIcon
    val rating = details?.rating?.ifBlank { movie.rating } ?: movie.rating
    val resumeMs = watchHistory?.positionMs?.takeIf { it > 2_000L } ?: 0L

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MagicObsidian)
            .testTag("movie_detail_screen"),
        contentPadding = PaddingValues(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTv) 280.dp else 230.dp)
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
                            .testTag("btn_movie_detail_back")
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
                            .testTag("btn_movie_detail_fav")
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    if (poster.startsWith("http://", true) || poster.startsWith("https://", true)) {
                        AsyncImage(
                            model = poster,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(104.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    color = MagicWarning.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, MagicWarning.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = MagicWarning,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            rating.take(4),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MagicWarning,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (!details?.releaseDate.isNullOrBlank()) {
                                Text(
                                    text = details!!.releaseDate.take(10),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MagicTextSecondary
                                )
                            }
                            if (!details?.duration.isNullOrBlank()) {
                                Text(
                                    text = details!!.duration,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MagicCyanGlow
                                )
                            }
                        }
                        if (!details?.genre.isNullOrBlank()) {
                            Text(
                                text = details!!.genre,
                                style = MaterialTheme.typography.bodySmall,
                                color = MagicTextMuted
                            )
                        }
                    }
                }

                // Play / Resume Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MagicPrimaryButton(
                        text = if (resumeMs > 0L) {
                            stringResource(R.string.vod_resume, formatDurationMs(resumeMs))
                        } else {
                            stringResource(R.string.vod_play)
                        },
                        icon = Icons.Rounded.PlayArrow,
                        isTv = isTv,
                        onClick = { onPlay(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_play_movie")
                    )
                    if (resumeMs > 0L) {
                        MagicSecondaryButton(
                            text = stringResource(R.string.vod_play_from_start),
                            icon = Icons.Rounded.Replay,
                            isTv = isTv,
                            onClick = { onPlay(true) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = MagicCyanGlow,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.vod_loading_details),
                            style = MaterialTheme.typography.bodySmall,
                            color = MagicTextSecondary
                        )
                    }
                }

                if (!details?.plot.isNullOrBlank()) {
                    Text(
                        text = details!!.plot,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MagicTextSecondary
                    )
                }

                if (!details?.cast.isNullOrBlank()) {
                    DetailMetaRow(stringResource(R.string.vod_cast_label), details!!.cast)
                }
                if (!details?.director.isNullOrBlank()) {
                    DetailMetaRow(stringResource(R.string.vod_director_label), details!!.director)
                }
            }
        }
    }
}

@Composable
internal fun DetailMetaRow(label: String, value: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MagicSurfaceNavy.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MagicBorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MagicCyanGlow,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MagicTextPrimary
            )
        }
    }
}
