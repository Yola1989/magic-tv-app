package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.local.CategoryEntity
import com.example.data.local.VodMovieEntity
import com.example.data.local.WatchHistoryEntity
import com.example.ui.CategoryFilter
import com.example.ui.VodUiState
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCardElevated
import com.example.ui.theme.MagicCardSlate
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicPurple
import com.example.ui.theme.MagicSurfaceNavy
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicTextSecondary
import com.example.ui.theme.MagicWarning

@Composable
fun MoviesScreen(
    state: VodUiState,
    isTv: Boolean,
    onSelectFilter: (CategoryFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenMovie: (VodMovieEntity) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MagicObsidian)
            .testTag("movies_screen")
    ) {
        MediaHeaderBar(
            title = stringResource(R.string.movies_title),
            subtitle = stringResource(R.string.movies_count, state.filteredMovies.size),
            onOpenSearch = onOpenSearch
        )

        VodFilterRow(
            categories = state.vodCategories,
            selected = state.selectedVodFilter,
            onSelect = onSelectFilter
        )

        MediaSearchField(
            query = state.movieSearchQuery,
            placeholder = stringResource(R.string.movies_search_hint),
            onQueryChange = onSearchChange,
            testTag = "input_movies_search",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        if (state.filteredMovies.isEmpty()) {
            val emptyRes = when (state.selectedVodFilter) {
                CategoryFilter.Favorites -> R.string.movies_no_favorites
                CategoryFilter.Recent -> R.string.movies_no_recent
                else -> R.string.movies_empty
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(emptyRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MagicTextMuted
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = if (isTv) 152.dp else 118.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(
                    items = state.filteredMovies,
                    key = { it.streamId },
                    contentType = { "movie_poster" }
                ) { movie ->
                    val history = state.movieWatchHistory[movie.streamId]
                    val progress = computeResumeFraction(history)
                    PosterGridCard(
                        title = movie.name,
                        posterUrl = movie.streamIcon,
                        rating = movie.rating,
                        isFavorite = movie.streamId in state.favoriteMovieIds,
                        progressFraction = progress,
                        isMovie = true,
                        onClick = { onOpenMovie(movie) },
                        testTag = "movie_card_${movie.streamId}"
                    )
                }
            }
        }
    }
}

@Composable
internal fun MediaHeaderBar(
    title: String,
    subtitle: String,
    onOpenSearch: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MagicTextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MagicTextMuted
            )
        }
        IconButton(
            onClick = onOpenSearch,
            modifier = Modifier.testTag("btn_open_global_search")
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.nav_search),
                tint = MagicCyanGlow
            )
        }
    }
}

@Composable
internal fun VodFilterRow(
    categories: List<CategoryEntity>,
    selected: CategoryFilter,
    onSelect: (CategoryFilter) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterPill(
                label = stringResource(R.string.vod_filter_all),
                selected = selected == CategoryFilter.All,
                onClick = { onSelect(CategoryFilter.All) }
            )
        }
        item {
            FilterPill(
                label = stringResource(R.string.live_filter_favorites),
                selected = selected == CategoryFilter.Favorites,
                onClick = { onSelect(CategoryFilter.Favorites) }
            )
        }
        item {
            FilterPill(
                label = stringResource(R.string.live_filter_recent),
                selected = selected == CategoryFilter.Recent,
                onClick = { onSelect(CategoryFilter.Recent) }
            )
        }
        items(categories, key = { it.categoryId }) { cat ->
            FilterPill(
                label = cat.name,
                selected = selected == CategoryFilter.Bouquet(cat.categoryId),
                onClick = { onSelect(CategoryFilter.Bouquet(cat.categoryId)) }
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MagicElectricBlue else MagicSurfaceNavy,
        border = BorderStroke(1.dp, if (selected) MagicCyanGlow else MagicBorderSubtle)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else MagicTextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }
}

@Composable
internal fun MediaSearchField(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MagicTextMuted) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        Icons.Rounded.Clear,
                        contentDescription = stringResource(R.string.action_clear),
                        tint = MagicTextMuted
                    )
                }
            }
        },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MagicElectricBlue,
            unfocusedBorderColor = MagicBorderSubtle,
            focusedContainerColor = MagicSurfaceNavy,
            unfocusedContainerColor = MagicSurfaceNavy,
            focusedTextColor = MagicTextPrimary,
            unfocusedTextColor = MagicTextPrimary,
            focusedPlaceholderColor = MagicTextMuted,
            unfocusedPlaceholderColor = MagicTextMuted
        ),
        modifier = modifier.testTag(testTag)
    )
}

@Composable
internal fun PosterGridCard(
    title: String,
    posterUrl: String,
    rating: String,
    isFavorite: Boolean,
    progressFraction: Float,
    isMovie: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = MagicCardSlate,
        border = BorderStroke(1.dp, MagicBorderSubtle.copy(alpha = 0.7f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .background(
                        Brush.verticalGradient(listOf(MagicCardElevated, MagicSurfaceNavy))
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Movie,
                    contentDescription = null,
                    tint = if (isMovie) MagicPurple.copy(alpha = 0.45f) else MagicWarning.copy(alpha = 0.45f),
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.Center)
                )
                if (posterUrl.startsWith("http://", ignoreCase = true) ||
                    posterUrl.startsWith("https://", ignoreCase = true)
                ) {
                    AsyncImage(
                        model = posterUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (rating.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = MagicObsidian.copy(alpha = 0.82f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MagicWarning,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = rating.take(4),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                if (isFavorite) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFFF5C8A),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }

                if (progressFraction > 0.02f) {
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        color = MagicElectricBlue,
                        trackColor = MagicObsidian.copy(alpha = 0.7f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MagicTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
            )
        }
    }
}

internal fun computeResumeFraction(history: WatchHistoryEntity?): Float {
    if (history == null || history.durationMs <= 0L || history.positionMs <= 0L) return 0f
    return (history.positionMs.toFloat() / history.durationMs.toFloat()).coerceIn(0f, 1f)
}
