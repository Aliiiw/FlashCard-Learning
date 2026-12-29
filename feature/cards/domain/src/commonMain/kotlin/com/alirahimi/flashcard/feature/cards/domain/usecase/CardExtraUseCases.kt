package com.alirahimi.flashcard.feature.cards.domain.usecase

import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.datasource.CardLocalDataSource
import com.alirahimi.flashcard.core.domain.datasource.DictionaryRemoteDataSource
import com.alirahimi.flashcard.core.domain.model.DictionaryEntry
import com.alirahimi.flashcard.core.domain.model.FlashCard
import com.alirahimi.flashcard.feature.cards.domain.AddCardError

class UpdateCardUseCase(
    private val cardLocalDataSource: CardLocalDataSource
) {
    suspend operator fun invoke(
        cardId: Long,
        deckId: Long,
        front: String,
        back: String,
        language: String,
        cardType: String,
        phonetic: String,
        exampleSentence: String,
        notes: String
    ): EmptyResult<AddCardError> {
        if (front.isBlank()) return Result.Error(AddCardError.Validation.EMPTY_FRONT)
        if (back.isBlank()) return Result.Error(AddCardError.Validation.EMPTY_BACK)

        val existing = when (val result = cardLocalDataSource.getCardById(cardId)) {
            is Result.Success -> result.data
            is Result.Error -> return Result.Error(AddCardError.Storage(result.error))
        }

        val updated = existing.copy(
            deckId = deckId,
            front = front.trim(),
            back = back.trim(),
            language = language,
            cardType = cardType,
            phonetic = phonetic.trim(),
            exampleSentence = exampleSentence.trim(),
            notes = notes.trim()
        )
        return when (val result = cardLocalDataSource.updateCard(updated)) {
            is Result.Success -> Result.Success(Unit)
            is Result.Error -> Result.Error(AddCardError.Storage(result.error))
        }
    }
}

class GetCardByIdUseCase(
    private val cardLocalDataSource: CardLocalDataSource
) {
    suspend operator fun invoke(cardId: Long): Result<FlashCard, DataError.Local> {
        return cardLocalDataSource.getCardById(cardId)
    }
}

class LookupWordUseCase(
    private val dictionaryRemoteDataSource: DictionaryRemoteDataSource
) {
    suspend operator fun invoke(
        word: String,
        languageCode: String
    ): Result<DictionaryEntry, DataError.Network> {
        return dictionaryRemoteDataSource.lookupWord(word, languageCode)
    }
}
