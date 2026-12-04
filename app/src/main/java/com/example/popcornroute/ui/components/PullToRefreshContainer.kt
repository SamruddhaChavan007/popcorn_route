package com.example.popcornroute.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag

const val PULL_TO_REFRESH_INDICATOR_TAG = "pull_to_refresh_indicator"

/**
 * Reusable Material 3 pull-to-refresh container with the expressive morphing loading indicator.
 *
 * The caller owns refresh state and data loading. [content] should contain a vertically scrollable
 * layout such as a LazyColumn, LazyGrid, or a Column using verticalScroll.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PullToRefreshContainer(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    val threshold = PullToRefreshDefaults.PositionalThreshold
    val thresholdPx = with(LocalDensity.current) { threshold.toPx() }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        enabled = enabled,
        threshold = threshold,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .testTag(PULL_TO_REFRESH_INDICATOR_TAG),
            )
        },
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    translationY = state.distanceFraction * thresholdPx
                },
            content = content,
        )
    }
}
