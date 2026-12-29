package com.alirahimi.flashcard.feature.decks.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.datasource.DeckLocalDataSource
import com.alirahimi.flashcard.core.domain.model.Deck
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class DeckUseCasesTest {

    @Test
    fun createAndDeleteCustomDeckWorksAndProtectsDefaultDeck() = runTest {
        val decks = mutableListOf(Deck(id = 1L, name = "My Vocabulary", isBuiltIn = true))
        val fakeDecks = object : DeckLocalDataSource {
            override suspend fun getAllDecks(): Result<List<Deck>, DataError.Local> = Result.Success(decks.toList())
            override suspend fun getDeckById(id: Long): Result<Deck, DataError.Local> =
                decks.firstOrNull { it.id == id }?.let { Result.Success(it) } ?: Result.Error(DataError.Local.NOT_FOUND)
            override suspend fun insertDeck(deck: Deck): Result<Long, DataError.Local> {
                val id = (decks.maxOfOrNull { it.id } ?: 0L) + 1L
                decks.add(deck.copy(id = id))
                return Result.Success(id)
            }
            override suspend fun updateDeck(deck: Deck): EmptyResult<DataError.Local> = Result.Success(Unit)
            override suspend fun deleteDeck(id: Long): EmptyResult<DataError.Local> {
                decks.removeAll { it.id == id }
                return Result.Success(Unit)
            }
        }

        val createDeck = CreateDeckUseCase(fakeDecks)
        val deleteDeck = DeleteDeckUseCase(fakeDecks)

        val emptyErr = createDeck("  ", "EN", "FA", "", 1000L)
        assertThat(emptyErr).isEqualTo(Result.Error(DeckError.Validation.EMPTY_NAME))

        val created = createDeck("IELTS", "EN", "FA", "My IELTS notes", 1000L)
        assertThat(created).isInstanceOf(Result.Success::class)
        assertThat(decks.size).isEqualTo(2)

        deleteDeck(Deck.DEFAULT_DECK_ID)
        assertThat(decks.size).isEqualTo(2)

        deleteDeck((created as Result.Success).data)
        assertThat(decks.size).isEqualTo(1)
    }
}
