package com.example.popcornroute.home.presentation

import androidx.compose.runtime.Immutable
import com.example.popcornroute.home.domain.model.HomeContent
import com.example.popcornroute.home.domain.model.HomeMedia
import com.example.popcornroute.home.domain.model.HomeMediaType
import com.example.popcornroute.ui.components.FeaturedCarouselItem
import com.example.popcornroute.ui.components.MediaPosterItem
import com.example.popcornroute.ui.components.TopTenMediaItem
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap

/** Immutable, fully prepared data consumed by the Home view. */
@Immutable
data class HomeFeedUiModel(
    val featured: PersistentList<FeaturedCarouselItem>,
    val topMovies: PersistentList<TopTenMediaItem>,
    val topShows: PersistentList<TopTenMediaItem>,
    val nowPlaying: PersistentList<MediaPosterItem>,
    val comingSoon: PersistentList<MediaPosterItem>,
    val mediaByKey: PersistentMap<String, HomeMedia>,
    val showMovies: Boolean,
    val showTv: Boolean,
)

/**
 * Cached filter projections for one domain response. Selecting a filter only selects an existing
 * projection; it never rebuilds lists while Compose is rendering.
 */
internal class HomeFeedUiCatalog(
    private val feeds: PersistentMap<HomeFilter, HomeFeedUiModel>,
) {
    operator fun get(filter: HomeFilter): HomeFeedUiModel =
        checkNotNull(feeds[filter]) { "Missing Home projection for $filter" }
}

internal object HomeFeedUiMapper {
    fun map(content: HomeContent): HomeFeedUiCatalog {
        val allMedia = buildMap {
            sequenceOf(
                content.featured,
                content.topMovies,
                content.topShows,
                content.nowPlaying,
                content.comingSoon,
            ).flatten().forEach { media -> put(media.key, media) }
        }.toPersistentMap()

        val topMovies = content.topMovies
            .mapIndexed { index, media -> media.toTopTenItem(index + 1) }
            .toPersistentList()
        val topShows = content.topShows
            .mapIndexed { index, media -> media.toTopTenItem(index + 1) }
            .toPersistentList()
        val nowPlaying = content.nowPlaying.map(HomeMedia::toPosterItem).toPersistentList()
        val comingSoon = content.comingSoon.map(HomeMedia::toPosterItem).toPersistentList()

        fun projection(filter: HomeFilter) = HomeFeedUiModel(
            featured = content.featured
                .asSequence()
                .filter { media ->
                    when (filter) {
                        HomeFilter.FOR_YOU -> true
                        HomeFilter.MOVIES -> media.mediaType == HomeMediaType.MOVIE
                        HomeFilter.TV_SHOWS -> media.mediaType == HomeMediaType.TV
                    }
                }
                .map(HomeMedia::toFeaturedItem)
                .toList()
                .toPersistentList(),
            topMovies = topMovies,
            topShows = topShows,
            nowPlaying = nowPlaying,
            comingSoon = comingSoon,
            mediaByKey = allMedia,
            showMovies = filter != HomeFilter.TV_SHOWS,
            showTv = filter != HomeFilter.MOVIES,
        )

        return HomeFeedUiCatalog(
            HomeFilter.entries.associateWith(::projection).toPersistentMap()
        )
    }
}

private fun HomeMedia.toFeaturedItem() = FeaturedCarouselItem(
    id = key,
    title = title,
    imageUrl = backdropUrl ?: posterUrl,
    eyebrow = if (mediaType == HomeMediaType.MOVIE) "Featured movie" else "Featured show",
    year = year,
)

private fun HomeMedia.toTopTenItem(rank: Int) = TopTenMediaItem(
    id = key,
    rank = rank,
    title = title,
    imageUrl = posterUrl,
)

private fun HomeMedia.toPosterItem() = MediaPosterItem(
    id = key,
    title = title,
    imageUrl = posterUrl,
)