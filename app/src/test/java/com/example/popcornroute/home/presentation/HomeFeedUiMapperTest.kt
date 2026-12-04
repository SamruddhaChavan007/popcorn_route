package com.example.popcornroute.home.presentation

import com.example.popcornroute.home.domain.model.HomeContent
import com.example.popcornroute.home.domain.model.HomeMedia
import com.example.popcornroute.home.domain.model.HomeMediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFeedUiMapperTest {
    @Test
    fun `all filter projections are prepared with the correct sections`() {
        val catalog = HomeFeedUiMapper.map(content())

        assertEquals(listOf(movie.key, show.key), catalog[HomeFilter.FOR_YOU].featured.map { it.id })
        assertEquals(listOf(movie.key), catalog[HomeFilter.MOVIES].featured.map { it.id })
        assertEquals(listOf(show.key), catalog[HomeFilter.TV_SHOWS].featured.map { it.id })
        assertTrue(catalog[HomeFilter.MOVIES].showMovies)
        assertTrue(!catalog[HomeFilter.MOVIES].showTv)
        assertTrue(!catalog[HomeFilter.TV_SHOWS].showMovies)
        assertTrue(catalog[HomeFilter.TV_SHOWS].showTv)
    }

    @Test
    fun `ranked and poster models retain stable domain keys and nullable images`() {
        val feed = HomeFeedUiMapper.map(content())[HomeFilter.FOR_YOU]

        assertEquals(1, feed.topMovies.single().rank)
        assertEquals(movie.key, feed.topMovies.single().id)
        assertNull(feed.topMovies.single().imageUrl)
        assertEquals(movie.key, feed.nowPlaying.single().id)
    }

    @Test
    fun `duplicate media is represented once in lookup and shared lists are reused`() {
        val catalog = HomeFeedUiMapper.map(content())
        val all = catalog[HomeFilter.FOR_YOU]
        val movies = catalog[HomeFilter.MOVIES]

        assertEquals(2, all.mediaByKey.size)
        assertSame(all.topMovies, movies.topMovies)
        assertSame(all.nowPlaying, movies.nowPlaying)
        assertSame(movie, all.mediaByKey[movie.key])
    }

    @Test
    fun `empty content produces empty projections`() {
        val empty = HomeContent(emptyList(), emptyList(), emptyList(), emptyList(), emptyList())

        HomeFilter.entries.forEach { filter ->
            val feed = HomeFeedUiMapper.map(empty)[filter]
            assertTrue(feed.featured.isEmpty())
            assertTrue(feed.topMovies.isEmpty())
            assertTrue(feed.topShows.isEmpty())
            assertTrue(feed.nowPlaying.isEmpty())
            assertTrue(feed.comingSoon.isEmpty())
            assertTrue(feed.mediaByKey.isEmpty())
        }
    }

    private fun content() = HomeContent(
        featured = listOf(movie, show),
        topMovies = listOf(movie),
        topShows = listOf(show),
        nowPlaying = listOf(movie),
        comingSoon = listOf(movie),
    )

    private companion object {
        val movie = HomeMedia(
            tmdbId = 10,
            mediaType = HomeMediaType.MOVIE,
            title = "Movie",
            posterUrl = null,
            backdropUrl = "movie-backdrop",
            year = "2026",
        )
        val show = HomeMedia(
            tmdbId = 20,
            mediaType = HomeMediaType.TV,
            title = "Show",
            posterUrl = "show-poster",
            backdropUrl = null,
            year = null,
        )
    }
}
