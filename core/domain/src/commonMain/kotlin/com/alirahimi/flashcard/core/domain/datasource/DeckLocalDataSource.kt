package com.alirahimi.flashcard.core.domain.datasource

import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.model.Deck

interface DeckLocalDataSource {
    suspend fun getAllDecks(): Result<List<Deck>, DataError.Local>
    suspend fun getDeckById(id: Long): Result<Deck, DataError.Local>
    suspend fun insertDeck(deck: Deck): Result<Long, DataError.Local>
    suspend fun updateDeck(deck: Deck): EmptyResult<DataError.Local>
    suspend fun deleteDeck(id: Long): EmptyResult<DataError.Local>
}
