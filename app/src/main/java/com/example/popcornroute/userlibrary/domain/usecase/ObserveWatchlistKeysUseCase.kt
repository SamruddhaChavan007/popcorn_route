package com.example.popcornroute.userlibrary.domain.usecase

import com.example.popcornroute.userlibrary.domain.model.LibraryList
import com.example.popcornroute.userlibrary.domain.model.TitleKey
import com.example.popcornroute.userlibrary.domain.repository.ListsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class ObserveWatchlistKeysUseCase @Inject constructor(
    private val listsRepository: ListsRepository,
) {
    operator fun invoke(): Flow<Set<TitleKey>> =
        listsRepository.observeItems(LibraryList.WATCHLIST_ID)
            .map { titles -> titles.mapTo(linkedSetOf()) { it.key } }
            .distinctUntilChanged()
}
