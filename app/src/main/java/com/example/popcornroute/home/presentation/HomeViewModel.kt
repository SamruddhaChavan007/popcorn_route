package com.example.popcornroute.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.popcornroute.home.data.repository.TmdbHttpException
import com.example.popcornroute.home.domain.model.HomeContent
import com.example.popcornroute.home.domain.model.HomeMedia
import com.example.popcornroute.home.domain.model.HomeMediaType
import com.example.popcornroute.home.domain.repository.ConnectivityChecker
import com.example.popcornroute.home.domain.usecase.GetHomeContentUseCase
import com.example.popcornroute.userlibrary.domain.model.MediaType
import com.example.popcornroute.userlibrary.domain.model.TitleKey
import com.example.popcornroute.userlibrary.domain.usecase.ObserveWatchlistKeysUseCase
import com.example.popcornroute.userlibrary.domain.usecase.SetWatchlistMembershipUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.collections.immutable.toPersistentSet
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getHomeContent: GetHomeContentUseCase,
    private val connectivityChecker: ConnectivityChecker,
    private val observeWatchlistKeys: ObserveWatchlistKeysUseCase,
    private val setWatchlistMembership: SetWatchlistMembershipUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null
    private var content: HomeContent? = null
    private var feedCatalog: HomeFeedUiCatalog? = null
    private val watchlistUpdateJobs = mutableMapOf<String, Job>()

    init {
        observeWatchlist()
        load()
    }

    fun onFilterSelected(filter: HomeFilter) {
        _uiState.update { state ->
            state.copy(
                selectedFilter = filter,
                feed = feedCatalog?.get(filter),
            )
        }
    }

    fun onRefresh() {
        if (loadJob?.isActive == true) return
        load()
    }

    fun onRetry() {
        if (loadJob?.isActive == true) return
        load()
    }

    fun dismissRefreshError() {
        _uiState.update { it.copy(refreshError = null) }
    }

    fun onWatchlistClick(media: HomeMedia) {
        if (watchlistUpdateJobs[media.key]?.isActive == true) return

        val shouldBeInWatchlist = media.key !in _uiState.value.watchlistMediaKeys
        watchlistUpdateJobs[media.key] = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    watchlistMediaKeys = if (shouldBeInWatchlist) {
                        state.watchlistMediaKeys.add(media.key)
                    } else {
                        state.watchlistMediaKeys.remove(media.key)
                    },
                    watchlistError = null,
                )
            }
            try {
                setWatchlistMembership(media.toTitleKey(), shouldBeInWatchlist)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(
                        watchlistMediaKeys = if (shouldBeInWatchlist) {
                            state.watchlistMediaKeys.remove(media.key)
                        } else {
                            state.watchlistMediaKeys.add(media.key)
                        },
                        watchlistError = "Couldn't update Watchlist. Try again.",
                    )
                }
            } finally {
                watchlistUpdateJobs.remove(media.key)
            }
        }
    }

    fun dismissWatchlistError() {
        _uiState.update { it.copy(watchlistError = null) }
    }

    private fun observeWatchlist() {
        viewModelScope.launch {
            observeWatchlistKeys()
                .catch {
                    _uiState.update {
                        it.copy(watchlistError = "Couldn't load Watchlist status.")
                    }
                }
                .collectLatest { keys ->
                    _uiState.update { state ->
                        state.copy(
                            watchlistMediaKeys = keys
                                .mapTo(linkedSetOf(), TitleKey::toHomeMediaKey)
                                .toPersistentSet(),
                        )
                    }
                }
        }
    }

    private fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            val hasContent = content != null

            if (!connectivityChecker.isConnected()) {
                _uiState.update {
                    it.copy(
                        isCheckingConnectivity = false,
                        isLoading = false,
                        isRefreshing = false,
                        blockingError = if (hasContent) null else HomeError.Offline,
                        refreshError = if (hasContent) HomeError.Offline else null,
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    isCheckingConnectivity = false,
                    isLoading = !hasContent,
                    isRefreshing = hasContent,
                    blockingError = null,
                    refreshError = null,
                )
            }

            try {
                val loadedContent = getHomeContent()
                val loadedCatalog = HomeFeedUiMapper.map(loadedContent)
                content = loadedContent
                feedCatalog = loadedCatalog
                _uiState.update {
                    it.copy(
                        feed = loadedCatalog[it.selectedFilter],
                        isLoading = false,
                        isRefreshing = false,
                        blockingError = null,
                        refreshError = null,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val homeError = error.toHomeError()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        blockingError = if (hasContent) null else homeError,
                        refreshError = if (hasContent) homeError else null,
                    )
                }
            }
        }
    }

    private fun Exception.toHomeError(): HomeError = when {
        this is IOException && !connectivityChecker.isConnected() -> HomeError.Offline
        this is TmdbHttpException && statusCode == 401 -> HomeError.RequestFailed(
            "TMDB authentication failed. Check the API credentials and try again.",
        )
        else -> HomeError.RequestFailed()
    }
}

private fun HomeMedia.toTitleKey() = TitleKey(
    mediaType = when (mediaType) {
        HomeMediaType.MOVIE -> MediaType.MOVIE
        HomeMediaType.TV -> MediaType.TV
    },
    tmdbId = tmdbId,
)

private fun TitleKey.toHomeMediaKey(): String = "${mediaType.value}:$tmdbId"