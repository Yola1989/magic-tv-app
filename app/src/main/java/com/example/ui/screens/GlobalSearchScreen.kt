package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LiveChannelEntity
import com.example.data.local.SeriesEntity
import com.example.data.local.VodMovieEntity
import com.example.ui.LibraryUiState
import com.example.ui.components.ChannelLogoAvatar
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCardSlate
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicObsidian
import com.example.ui.theme.MagicPurple
import com.example.ui.theme.MagicSurfaceNavy
import com.example.ui.theme.MagicTextMuted
import com.example.ui.theme.MagicTextPrimary
import com.example.ui.theme.MagicWarning

@Composable
fun GlobalSearchScreen(
    state: LibraryUiState,
    onQueryChange: (String) -> Unit,
    onPlayLiveChannel: (LiveChannelEntity) -> Unit,
    onOpenMovie: (VodMovieEntity) -> Unit,
    onOpenSeries: (SeriesEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val trimmed = state.globalSearchQuery.trim()
    val liveMatches = remember(state.allLiveChannels, trimmed) {
        if (trimmed.length < 2) emptyList()
        else state.allLiveChannels.asSequence()
            .filter { it.name.contains(trimmed, ignoreCase = true) }
            .take(40)
            .toList()
    }
    val movieMatches = remember(state.movies, trimmed) {
        if (trimmed.length < 2) emptyList()
        else state.movies.asSequence()
            .filter { it.name.contains(trimmed, ignoreCase = true) }
            .take(25)
            .toList()
    }
    val seriesMatches = remember(state.series, trimmed) {
        if (trimmed.length < 2) emptyList()
        else state.series.asSequence()
            .filter { it.name.contains(trimmed, ignoreCase = true) }
            .take(25)
            .toList()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MagicObsidian)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("global_search_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 900.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.search_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MagicTextPrimary,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = state.globalSearchQuery,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MagicTextMuted)
                },
                trailingIcon = {
                    if (state.globalSearchQuery.isNotEmpty()) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_global_search")
            )

            when {
                trimmed.length < 2 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.search_prompt),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MagicTextMuted
                        )
                    }
                }
                liveMatches.isEmpty() && movieMatches.isEmpty() && seriesMatches.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.search_no_results, trimmed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MagicTextMuted
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (liveMatches.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.search_section_live, liveMatches.size),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MagicCyanGlow,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(liveMatches, key = { "live_${it.streamId}" }) { ch ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onPlayLiveChannel(ch) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MagicCardSlate.copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, MagicBorderSubtle)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ChannelLogoAvatar(name = ch.name, logoUrl = ch.streamIcon, size = 44.dp)
                                        Text(
                                            text = ch.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MagicTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.LiveTv,
                                            contentDescription = null,
                                            tint = MagicCyanGlow,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (movieMatches.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.search_section_movies, movieMatches.size),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MagicPurple,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 10.dp)
                                )
                            }
                            items(movieMatches, key = { "vod_${it.streamId}" }) { movie ->
                                ClickableLibraryResultRow(
                                    title = movie.name,
                                    imageUrl = movie.streamIcon,
                                    isMovie = true,
                                    onClick = { onOpenMovie(movie) }
                                )
                            }
                        }

                        if (seriesMatches.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.search_section_series, seriesMatches.size),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MagicWarning,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 10.dp)
                                )
                            }
                            items(seriesMatches, key = { "series_${it.seriesId}" }) { series ->
                                ClickableLibraryResultRow(
                                    title = series.name,
                                    imageUrl = series.coverUrl,
                                    isMovie = false,
                                    onClick = { onOpenSeries(series) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClickableLibraryResultRow(
    title: String,
    imageUrl: String,
    isMovie: Boolean,
    onClick: () -> Unit
) {
    val accent = if (isMovie) MagicPurple else MagicWarning
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MagicCardSlate.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MagicBorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChannelLogoAvatar(name = title, logoUrl = imageUrl, size = 44.dp)
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MagicTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (isMovie) Icons.Rounded.Movie else Icons.Rounded.VideoLibrary,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
