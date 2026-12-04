package com.example.popcornroute.home.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.popcornroute.home.domain.model.HomeContent
import com.example.popcornroute.home.domain.model.HomeMedia
import com.example.popcornroute.home.domain.model.HomeMediaType
import com.example.popcornroute.ui.components.PULL_TO_REFRESH_INDICATOR_TAG
import com.example.popcornroute.ui.theme.PopcornRouteTheme
import kotlinx.collections.immutable.persistentSetOf
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingStateShowsShimmer() {
        setHomeContent(HomeUiState(isCheckingConnectivity = false, isLoading = true))

        composeRule.onNodeWithTag(HOME_SHIMMER_TAG).assertIsDisplayed()
    }

    @Test
    fun selectedProjectionControlsVisibleSections() {
        val catalog = HomeFeedUiMapper.map(content)
        setHomeContent(
            HomeUiState(
                feed = catalog[HomeFilter.TV_SHOWS],
                selectedFilter = HomeFilter.TV_SHOWS,
                isCheckingConnectivity = false,
            )
        )

        composeRule.onNodeWithText("Top 10 Shows").assertExists()
        composeRule.onNodeWithText("Top 10 Movies").assertDoesNotExist()
        composeRule.onNodeWithText("Now Playing").assertDoesNotExist()
    }

    @Test
    fun mediaAndWatchlistActionsResolveTheOriginalDomainMedia() {
        var selected: HomeMedia? = null
        var toggled: HomeMedia? = null
        val feed = HomeFeedUiMapper.map(content)[HomeFilter.FOR_YOU]

        setHomeContent(
            state = HomeUiState(feed = feed, isCheckingConnectivity = false),
            onMediaClick = { selected = it },
            onWatchlistClick = { toggled = it },
        )

        composeRule.onNodeWithContentDescription("Number 1, Movie").performClick()
        composeRule.onAllNodesWithContentDescription("Add Movie to Watchlist")[0].performClick()

        assertSame(movie, selected)
        assertSame(movie, toggled)
    }

    @Test
    fun watchlistMembershipFromStateUpdatesButtonSemantics() {
        val feed = HomeFeedUiMapper.map(content)[HomeFilter.FOR_YOU]

        setHomeContent(
            state = HomeUiState(
                feed = feed,
                isCheckingConnectivity = false,
                watchlistMediaKeys = persistentSetOf(movie.key),
            ),
        )

        composeRule.onAllNodesWithContentDescription("Remove Movie from Watchlist")[0]
            .assertExists()
    }

    @Test
    fun refreshingKeepsFeedVisibleAndUsesExpressiveIndicator() {
        val feed = HomeFeedUiMapper.map(content)[HomeFilter.FOR_YOU]
        setHomeContent(
            HomeUiState(
                feed = feed,
                isCheckingConnectivity = false,
                isRefreshing = true,
            )
        )

        composeRule.onNodeWithTag(HOME_CONTENT_TAG).assertExists()
        composeRule.onNodeWithTag(PULL_TO_REFRESH_INDICATOR_TAG, useUnmergedTree = true).assertExists()
    }

    private fun setHomeContent(
        state: HomeUiState,
        onMediaClick: (HomeMedia) -> Unit = {},
        onWatchlistClick: (HomeMedia) -> Unit = {},
    ) {
        composeRule.setContent {
            PopcornRouteTheme(dynamicColor = false) {
                HomeScreen(
                    state = state,
                    onRefresh = {},
                    onRetry = {},
                    onFilterSelected = {},
                    onDismissRefreshError = {},
                    onMediaClick = onMediaClick,
                    onWatchlistClick = onWatchlistClick,
                )
            }
        }
    }

    private companion object {
        val movie = HomeMedia(1, HomeMediaType.MOVIE, "Movie", null, null, "2026")
        val show = HomeMedia(2, HomeMediaType.TV, "Show", null, null, "2026")
        val content = HomeContent(
            featured = listOf(movie, show),
            topMovies = listOf(movie),
            topShows = listOf(show),
            nowPlaying = listOf(movie),
            comingSoon = listOf(movie),
        )
    }
}
