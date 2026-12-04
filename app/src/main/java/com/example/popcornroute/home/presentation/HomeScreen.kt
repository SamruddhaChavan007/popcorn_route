package com.example.popcornroute.home.presentation

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.popcornroute.home.domain.model.HomeContent
import com.example.popcornroute.home.domain.model.HomeMedia
import com.example.popcornroute.home.domain.model.HomeMediaType
import com.example.popcornroute.ui.components.FeaturedCarousel
import com.example.popcornroute.ui.components.HorizontalFilterChip
import com.example.popcornroute.ui.components.HorizontalFilterChips
import com.example.popcornroute.ui.components.MediaPosterRow
import com.example.popcornroute.ui.components.PullToRefreshContainer
import com.example.popcornroute.ui.components.TopTenMediaRow
import com.example.popcornroute.ui.theme.PopcornRouteTheme

const val HOME_ERROR_TAG = "home_error"
const val HOME_CONTENT_TAG = "home_content"

@Composable
fun HomeRoute(
    modifier: Modifier = Modifier,
    onMediaClick: (HomeMedia) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onRefresh = remember(viewModel) { viewModel::onRefresh }
    val onRetry = remember(viewModel) { viewModel::onRetry }
    val onFilterSelected = remember(viewModel) { viewModel::onFilterSelected }
    val onDismissRefreshError = remember(viewModel) { viewModel::dismissRefreshError }
    val onWatchlistClick = remember(viewModel) { viewModel::onWatchlistClick }
    val onDismissWatchlistError = remember(viewModel) { viewModel::dismissWatchlistError }

    HomeScreen(
        state = state,
        onRefresh = onRefresh,
        onRetry = onRetry,
        onFilterSelected = onFilterSelected,
        onDismissRefreshError = onDismissRefreshError,
        onDismissWatchlistError = onDismissWatchlistError,
        onMediaClick = onMediaClick,
        onWatchlistClick = onWatchlistClick,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onFilterSelected: (HomeFilter) -> Unit,
    onDismissRefreshError: () -> Unit,
    onDismissWatchlistError: () -> Unit = {},
    modifier: Modifier = Modifier,
    onMediaClick: (HomeMedia) -> Unit = {},
    onWatchlistClick: (HomeMedia) -> Unit = {},
) {
    PullToRefreshContainer(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        enabled = !state.isLoading && !state.isCheckingConnectivity,
        modifier = modifier.fillMaxSize(),
    ) {
        when {
            state.isLoading -> HomeShimmer()
            state.feed != null -> HomeFeed(
                feed = state.feed,
                selectedFilter = state.selectedFilter,
                refreshError = state.refreshError,
                watchlistMediaKeys = state.watchlistMediaKeys,
                watchlistError = state.watchlistError,
                onRetry = onRetry,
                onDismissRefreshError = onDismissRefreshError,
                onDismissWatchlistError = onDismissWatchlistError,
                onFilterSelected = onFilterSelected,
                onMediaClick = onMediaClick,
                onWatchlistClick = onWatchlistClick,
            )
            state.blockingError != null -> HomeErrorContent(
                error = state.blockingError,
                onRetry = onRetry,
            )
            else -> Box(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun HomeFeed(
    feed: HomeFeedUiModel,
    selectedFilter: HomeFilter,
    refreshError: HomeError?,
    watchlistMediaKeys: Set<String>,
    watchlistError: String?,
    onRetry: () -> Unit,
    onDismissRefreshError: () -> Unit,
    onDismissWatchlistError: () -> Unit,
    onFilterSelected: (HomeFilter) -> Unit,
    onMediaClick: (HomeMedia) -> Unit,
    onWatchlistClick: (HomeMedia) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag(HOME_CONTENT_TAG),
        contentPadding = PaddingValues(top = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        if (feed.featured.isNotEmpty()) {
            item(key = "featured", contentType = "featured") {
                FeaturedCarousel(
                    items = feed.featured,
                    onItemClick = { feed.mediaByKey[it.id]?.let(onMediaClick) },
                    onViewDetailsClick = { feed.mediaByKey[it.id]?.let(onMediaClick) },
                    onSaveClick = { feed.mediaByKey[it.id]?.let(onWatchlistClick) },
                    isSaved = { item -> item.id in watchlistMediaKeys },
                )
            }
        }

        item(key = "filters", contentType = "filters") {
            HorizontalFilterChips(
                chips = homeFilterChips,
                selectedChipId = selectedFilter.id,
                onChipSelected = { chip ->
                    HomeFilter.entries.firstOrNull { it.id == chip.id }?.let(onFilterSelected)
                },
            )
        }

        refreshError?.let { error ->
            item(key = "refresh_error", contentType = "error") {
                RefreshErrorBanner(
                    error = error,
                    onRetry = onRetry,
                    onDismiss = onDismissRefreshError,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        watchlistError?.let { message ->
            item(key = "watchlist_error", contentType = "error") {
                WatchlistErrorBanner(
                    message = message,
                    onDismiss = onDismissWatchlistError,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        if (feed.showMovies && feed.topMovies.isNotEmpty()) {
            item(key = "top_movies", contentType = "ranked_row") {
                TopTenMediaRow(
                    title = "Top 10 Movies",
                    items = feed.topMovies,
                    onItemClick = { feed.mediaByKey[it.id]?.let(onMediaClick) },
                    onWatchlistClick = { feed.mediaByKey[it.id]?.let(onWatchlistClick) },
                    isInWatchlist = { item -> item.id in watchlistMediaKeys },
                )
            }
        }

        if (feed.showTv && feed.topShows.isNotEmpty()) {
            item(key = "top_shows", contentType = "ranked_row") {
                TopTenMediaRow(
                    title = "Top 10 Shows",
                    items = feed.topShows,
                    onItemClick = { feed.mediaByKey[it.id]?.let(onMediaClick) },
                    onWatchlistClick = { feed.mediaByKey[it.id]?.let(onWatchlistClick) },
                    isInWatchlist = { item -> item.id in watchlistMediaKeys },
                )
            }
        }

        if (feed.showMovies && feed.nowPlaying.isNotEmpty()) {
            item(key = "now_playing", contentType = "poster_row") {
                MediaPosterRow(
                    title = "Now Playing",
                    items = feed.nowPlaying,
                    onItemClick = { feed.mediaByKey[it.id]?.let(onMediaClick) },
                    onWatchlistClick = { feed.mediaByKey[it.id]?.let(onWatchlistClick) },
                    isInWatchlist = { item -> item.id in watchlistMediaKeys },
                )
            }
        }

        if (feed.showMovies && feed.comingSoon.isNotEmpty()) {
            item(key = "coming_soon", contentType = "poster_row") {
                MediaPosterRow(
                    title = "Coming Soon",
                    items = feed.comingSoon,
                    onItemClick = { feed.mediaByKey[it.id]?.let(onMediaClick) },
                    onWatchlistClick = { feed.mediaByKey[it.id]?.let(onWatchlistClick) },
                    isInWatchlist = { item -> item.id in watchlistMediaKeys },
                )
            }
        }
    }
}

@Composable
private fun HomeErrorContent(
    error: HomeError,
    onRetry: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag(HOME_ERROR_TAG),
        contentPadding = PaddingValues(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (error is HomeError.Offline) Icons.Outlined.WifiOff else Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = if (error is HomeError.Offline) "No internet connection" else "Unable to load Home",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = error.message,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(onClick = onRetry) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
private fun RefreshErrorBanner(
    error: HomeError,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = error.message,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Dismiss error")
                }
            }
            OutlinedButton(onClick = onRetry) {
                Text("Retry")
            }
        }
    }
}

@Composable
private fun WatchlistErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, contentDescription = "Dismiss Watchlist error")
            }
        }
    }
}

private val homeFilterChips = listOf(
    HorizontalFilterChip(HomeFilter.FOR_YOU.id, "For you", Icons.Outlined.AutoAwesome),
    HorizontalFilterChip(HomeFilter.MOVIES.id, "Movies", Icons.Outlined.Movie),
    HorizontalFilterChip(HomeFilter.TV_SHOWS.id, "TV shows", Icons.Outlined.Tv),
)

private val previewMedia = HomeMedia(
    tmdbId = 1,
    mediaType = HomeMediaType.MOVIE,
    title = "The Odyssey",
    posterUrl = null,
    backdropUrl = null,
    year = "2026",
)

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeScreenPreview() {
    PopcornRouteTheme(dynamicColor = false) {
        HomeScreen(
            state = HomeUiState(
                feed = HomeFeedUiMapper.map(HomeContent(
                    featured = listOf(previewMedia),
                    topMovies = List(10) { previewMedia.copy(tmdbId = it + 1) },
                    topShows = emptyList(),
                    nowPlaying = listOf(previewMedia),
                    comingSoon = listOf(previewMedia),
                ))[HomeFilter.FOR_YOU],
                isCheckingConnectivity = false,
            ),
            onRefresh = {},
            onRetry = {},
            onFilterSelected = {},
            onDismissRefreshError = {},
        )
    }
}
