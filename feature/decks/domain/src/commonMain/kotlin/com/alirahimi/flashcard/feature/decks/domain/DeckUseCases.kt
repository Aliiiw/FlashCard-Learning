package com.alirahimi.flashcard.feature.decks.domain

import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Error
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.datasource.DeckLocalDataSource
import com.alirahimi.flashcard.core.domain.model.Deck

sealed interface DeckError : Error {
    enum class Validation : DeckError {
        EMPTY_NAME
    }
    data class Storage(val error: DataError.Local) : DeckError
}

class GetDecksUseCase(
    private val deckLocalDataSource: DeckLocalDataSource
) {
    suspend operator fun invoke(): Result<List<Deck>, DataError.Local> {
        return deckLocalDataSource.getAllDecks()
    }
}

class CreateDeckUseCase(
    private val deckLocalDataSource: DeckLocalDataSource
) {
    suspend operator fun invoke(
        name: String,
        frontLanguage: String,
        backLanguage: String,
        description: String,
        currentTimeEpochMs: Long
    ): Result<Long, DeckError> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return Result.Error(DeckError.Validation.EMPTY_NAME)
        }
        return when (
            val result = deckLocalDataSource.insertDeck(
                Deck(
                    name = trimmed,
                    frontLanguage = frontLanguage.uppercase().ifBlank { "EN" },
                    backLanguage = backLanguage.uppercase().ifBlank { "FA" },
                    description = description.trim(),
                    isBuiltIn = false,
                    createdAtEpochMs = currentTimeEpochMs
                )
            )
        ) {
            is Result.Success -> Result.Success(result.data)
            is Result.Error -> Result.Error(DeckError.Storage(result.error))
        }
    }
}

class DeleteDeckUseCase(
    private val deckLocalDataSource: DeckLocalDataSource
) {
    suspend operator fun invoke(deckId: Long): EmptyResult<DataError.Local> {
        if (deckId == Deck.DEFAULT_DECK_ID) {
            return Result.Success(Unit)
        }
        return deckLocalDataSource.deleteDeck(deckId)
    }
}
