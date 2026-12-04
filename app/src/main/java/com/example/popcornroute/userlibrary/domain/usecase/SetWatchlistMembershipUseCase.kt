package com.example.popcornroute.userlibrary.domain.usecase

import com.example.popcornroute.userlibrary.domain.model.LibraryList
import com.example.popcornroute.userlibrary.domain.model.TitleKey
import com.example.popcornroute.userlibrary.domain.repository.ListsRepository
import javax.inject.Inject

class SetWatchlistMembershipUseCase @Inject constructor(
    private val listsRepository: ListsRepository,
) {
    suspend operator fun invoke(key: TitleKey, isInWatchlist: Boolean) {
        listsRepository.setInList(
            listId = LibraryList.WATCHLIST_ID,
            key = key,
            inList = isInWatchlist,
        )
    }
}
