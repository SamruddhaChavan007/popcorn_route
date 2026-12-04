package com.example.popcornroute.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.popcornroute.R
import com.example.popcornroute.ui.theme.PopcornRouteTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaPlaceholderTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun posterPlaceholderIsRemovedAfterImageSuccess() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val image = "android.resource://${context.packageName}/${R.mipmap.ic_launcher}"
        val tag = "$MEDIA_POSTER_PLACEHOLDER_TAG_PREFIX:Movie"

        composeRule.setContent {
            PopcornRouteTheme(dynamicColor = false) {
                MediaPosterCard(
                    title = "Movie",
                    imageUrl = image,
                    onClick = {},
                    clickLabel = "Open Movie",
                    accessibilityDescription = "Movie",
                    imageModifier = Modifier,
                    isInWatchlist = false,
                    onWatchlistClick = {},
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(tag, useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun posterPlaceholderRemainsAfterImageFailure() {
        val tag = "$MEDIA_POSTER_PLACEHOLDER_TAG_PREFIX:Missing"
        composeRule.setContent {
            PopcornRouteTheme(dynamicColor = false) {
                MediaPosterCard(
                    title = "Missing",
                    imageUrl = "file:///definitely-missing-poster.webp",
                    onClick = {},
                    clickLabel = "Open Missing",
                    accessibilityDescription = "Missing",
                    imageModifier = Modifier,
                    isInWatchlist = false,
                    onWatchlistClick = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag(tag, useUnmergedTree = true).assertExists()
    }

    @Test
    fun featuredPlaceholderIsRemovedAfterImageSuccess() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val image = "android.resource://${context.packageName}/${R.mipmap.ic_launcher}"
        val tag = "$FEATURED_PLACEHOLDER_TAG_PREFIX:featured"
        composeRule.setContent {
            PopcornRouteTheme(dynamicColor = false) {
                FeaturedCarousel(
                    items = listOf(FeaturedCarouselItem("featured", "Featured", imageUrl = image)),
                    autoScrollEnabled = false,
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(tag, useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        }
    }
}
