package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SeriesEntity
import com.example.ui.CategoryFilter
import com.example.ui.VodUiState
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicTextMuted

@Composable
fun SeriesScreen(
    state: VodUiState,
    isTv: Boolean,
    onSelectFilter: (CategoryFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenSeries: (SeriesEntity) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MagicObsidian)
            .testTag("series_screen")
    ) {
        MediaHeaderBar(
            title = stringResource(R.string.series_title),
            subtitle = stringResource(R.string.series_count, state.filteredSeries.size),
            onOpenSearch = onOpenSearch
        )

        VodFilterRow(
            categories = state.seriesCategories,
            selected = state.selectedSeriesFilter,
            onSelect = onSelectFilter
        )

        MediaSearchField(
            query = state.seriesSearchQuery,
            placeholder = stringResource(R.string.series_search_hint),
            onQueryChange = onSearchChange,
            testTag = "input_series_search",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        if (state.filteredSeries.isEmpty()) {
            val emptyRes = when (state.selectedSeriesFilter) {
                CategoryFilter.Favorites -> R.string.series_no_favorites
                CategoryFilter.Recent -> R.string.series_no_recent
                else -> R.string.series_empty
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
                    items = state.filteredSeries,
                    key = { it.seriesId },
                    contentType = { "series_poster" }
                ) { series ->
                    val history = state.seriesWatchHistory[series.seriesId]
                    PosterGridCard(
                        title = series.name,
                        posterUrl = series.coverUrl,
                        rating = series.rating,
                        isFavorite = series.seriesId in state.favoriteSeriesIds,
                        progressFraction = computeResumeFraction(history),
                        isMovie = false,
                        onClick = { onOpenSeries(series) },
                        testTag = "series_card_${series.seriesId}"
                    )
                }
            }
        }
    }
}
