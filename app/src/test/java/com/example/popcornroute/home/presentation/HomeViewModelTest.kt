package com.example.popcornroute.home.presentation

import com.example.popcornroute.home.domain.model.HomeContent
import com.example.popcornroute.home.domain.model.HomeMedia
import com.example.popcornroute.home.domain.model.HomeMediaType
import com.example.popcornroute.home.domain.repository.ConnectivityChecker
import com.example.popcornroute.home.domain.repository.HomeRepository
import com.example.popcornroute.home.domain.usecase.GetHomeContentUseCase
import com.example.popcornroute.userlibrary.domain.model.LibraryList
import com.example.popcornroute.userlibrary.domain.model.LibraryTitle
import com.example.popcornroute.userlibrary.domain.model.MediaType
import com.example.popcornroute.userlibrary.domain.model.TitleKey
import com.example.popcornroute.userlibrary.domain.repository.ListsRepository
import com.example.popcornroute.userlibrary.domain.usecase.ObserveWatchlistKeysUseCase
import com.example.popcornroute.userlibrary.domain.usecase.SetWatchlistMembershipUseCase
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeHomeRepository()
    private val connectivity = FakeConnectivityChecker()
    private val listsRepository = FakeListsRepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `offline initial load shows error without starting repository request`() = runTest(dispatcher) {
        connectivity.connected = false

        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertSame(HomeError.Offline, state.blockingError)
        assertFalse(state.isLoading)
        assertFalse(state.isCheckingConnectivity)
        assertEquals(0, repository.calls)
    }

    @Test
    fun `online initial load shows loading until content arrives`() = runTest(dispatcher) {
        repository.gate = CompletableDeferred()

        val viewModel = createViewModel()
        runCurrent()

        assertTrue(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.blockingError)

        repository.gate?.complete(content)
        advanceUntilIdle()

        assertEquals(listOf(movie.key), viewModel.uiState.value.feed?.featured?.map { it.id })
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `retry while still offline never enters loading`() = runTest(dispatcher) {
        connectivity.connected = false
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onRetry()
        advanceUntilIdle()

        assertSame(HomeError.Offline, viewModel.uiState.value.blockingError)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(0, repository.calls)
    }

    @Test
    fun `retry after connectivity returns enters loading and succeeds`() = runTest(dispatcher) {
        connectivity.connected = false
        val viewModel = createViewModel()
        advanceUntilIdle()
        connectivity.connected = true
        repository.gate = CompletableDeferred()

        viewModel.onRetry()
        runCurrent()

        assertTrue(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.blockingError)

        repository.gate?.complete(content)
        advanceUntilIdle()
        assertEquals(listOf(movie.key), viewModel.uiState.value.feed?.featured?.map { it.id })
    }

    @Test
    fun `refresh keeps existing content visible`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val originalFeed = viewModel.uiState.value.feed
        repository.gate = CompletableDeferred()

        viewModel.onRefresh()
        runCurrent()

        val refreshing = viewModel.uiState.value
        assertSame(originalFeed, refreshing.feed)
        assertTrue(refreshing.isRefreshing)
        assertFalse(refreshing.isLoading)

        repository.gate?.complete(refreshedContent)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.feed?.comingSoon?.isEmpty() == true)
    }

    @Test
    fun `offline refresh keeps content and shows non blocking error`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val originalFeed = viewModel.uiState.value.feed
        connectivity.connected = false

        viewModel.onRefresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertSame(originalFeed, state.feed)
        assertSame(HomeError.Offline, state.refreshError)
        assertNull(state.blockingError)
        assertFalse(state.isLoading)
    }

    @Test
    fun `failed refresh preserves content and can dismiss error`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val originalFeed = viewModel.uiState.value.feed
        repository.failure = IOException("network failed")

        viewModel.onRefresh()
        advanceUntilIdle()

        assertSame(originalFeed, viewModel.uiState.value.feed)
        assertTrue(viewModel.uiState.value.refreshError is HomeError.RequestFailed)

        viewModel.dismissRefreshError()
        assertNull(viewModel.uiState.value.refreshError)
    }

    @Test
    fun `filter selection is owned by viewmodel`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onFilterSelected(HomeFilter.TV_SHOWS)

        assertEquals(HomeFilter.TV_SHOWS, viewModel.uiState.value.selectedFilter)
        assertFalse(viewModel.uiState.value.feed?.showMovies ?: true)
        assertTrue(viewModel.uiState.value.feed?.showTv == true)
    }

    @Test
    fun `refresh state changes preserve prepared feed instance`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        val originalFeed = viewModel.uiState.value.feed
        repository.gate = CompletableDeferred()

        viewModel.onRefresh()
        runCurrent()

        assertSame(originalFeed, viewModel.uiState.value.feed)
        repository.gate?.complete(content)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.feed !== originalFeed)
    }

    @Test
    fun `watchlist membership is observed into home state`() = runTest(dispatcher) {
        listsRepository.items.value = listOf(movie.toLibraryTitle())

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(movie.key in viewModel.uiState.value.watchlistMediaKeys)
    }

    @Test
    fun `watchlist click toggles membership through domain use case`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onWatchlistClick(movie)
        advanceUntilIdle()

        assertEquals(movie.toTitleKey() to true, listsRepository.updates.last())
        assertTrue(movie.key in viewModel.uiState.value.watchlistMediaKeys)

        viewModel.onWatchlistClick(movie)
        advanceUntilIdle()

        assertEquals(movie.toTitleKey() to false, listsRepository.updates.last())
        assertFalse(movie.key in viewModel.uiState.value.watchlistMediaKeys)
    }

    @Test
    fun `watchlist failure is exposed without changing membership`() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        listsRepository.failure = IOException("database failed")

        viewModel.onWatchlistClick(movie)
        advanceUntilIdle()

        assertFalse(movie.key in viewModel.uiState.value.watchlistMediaKeys)
        assertEquals("Couldn't update Watchlist. Try again.", viewModel.uiState.value.watchlistError)

        viewModel.dismissWatchlistError()
        assertNull(viewModel.uiState.value.watchlistError)
    }

    private fun createViewModel() = HomeViewModel(
        getHomeContent = GetHomeContentUseCase(repository),
        connectivityChecker = connectivity,
        observeWatchlistKeys = ObserveWatchlistKeysUseCase(listsRepository),
        setWatchlistMembership = SetWatchlistMembershipUseCase(listsRepository),
    )

    private class FakeConnectivityChecker : ConnectivityChecker {
        var connected = true
        override fun isConnected() = connected
    }

    private class FakeHomeRepository : HomeRepository {
        var calls = 0
        var result = content
        var gate: CompletableDeferred<HomeContent>? = null
        var failure: Exception? = null

        override suspend fun getHomeContent(): HomeContent {
            calls++
            failure?.let { throw it }
            return gate?.await() ?: result
        }
    }

    private class FakeListsRepository : ListsRepository {
        val items = MutableStateFlow<List<LibraryTitle>>(emptyList())
        val updates = mutableListOf<Pair<TitleKey, Boolean>>()
        var failure: Exception? = null

        override fun observeLists(): Flow<List<LibraryList>> = flowOf(emptyList())

        override fun observeItems(listId: String): Flow<List<LibraryTitle>> {
            assertEquals(LibraryList.WATCHLIST_ID, listId)
            return items
        }

        override fun observeListIdsContaining(key: TitleKey): Flow<Set<String>> = flowOf(emptySet())

        override suspend fun ensureWatchlist() = Unit

        override suspend fun setInList(listId: String, key: TitleKey, inList: Boolean) {
            assertEquals(LibraryList.WATCHLIST_ID, listId)
            failure?.let { throw it }
            updates += key to inList
            items.value = if (inList) {
                items.value + LibraryTitle(key = key, savedAt = 1L, summary = null)
            } else {
                items.value.filterNot { it.key == key }
            }
        }

        override suspend fun createList(name: String) = throw UnsupportedOperationException()

        override suspend fun renameList(listId: String, name: String) =
            throw UnsupportedOperationException()

        override suspend fun deleteList(listId: String) = throw UnsupportedOperationException()
    }

    private companion object {
        val movie = HomeMedia(
            tmdbId = 1,
            mediaType = HomeMediaType.MOVIE,
            title = "Movie",
            posterUrl = null,
            backdropUrl = null,
            year = "2026",
        )
        val content = HomeContent(
            featured = listOf(movie),
            topMovies = listOf(movie),
            topShows = emptyList(),
            nowPlaying = listOf(movie),
            comingSoon = listOf(movie),
        )
        val refreshedContent = content.copy(comingSoon = emptyList())
    }
}

private fun HomeMedia.toTitleKey() = TitleKey(
    mediaType = MediaType.fromValue(mediaType.value),
    tmdbId = tmdbId,
)

private fun HomeMedia.toLibraryTitle() = LibraryTitle(
    key = toTitleKey(),
    savedAt = 1L,
    summary = null,
)
