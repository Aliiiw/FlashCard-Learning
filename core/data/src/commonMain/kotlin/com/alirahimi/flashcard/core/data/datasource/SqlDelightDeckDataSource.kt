package com.alirahimi.flashcard.core.data.datasource

import com.alirahimi.flashcard.core.data.mapper.toDeck
import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.datasource.DeckLocalDataSource
import com.alirahimi.flashcard.core.domain.model.Deck
import com.alirahimi.flashcard.db.FlashCardDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

class SqlDelightDeckDataSource(
    private val database: FlashCardDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : DeckLocalDataSource {

    private val queries = database.flashCardDatabaseQueries

    override suspend fun getAllDecks(): Result<List<Deck>, DataError.Local> {
        return safeDbCall {
            queries.selectAllDecks().executeAsList().map { it.toDeck() }
        }
    }

    override suspend fun getDeckById(id: Long): Result<Deck, DataError.Local> {
        return try {
            val entity = withContext(ioDispatcher) {
                queries.selectDeckById(id).executeAsOneOrNull()
            }
            if (entity != null) {
                Result.Success(entity.toDeck())
            } else {
                Result.Error(DataError.Local.NOT_FOUND)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.Error(DataError.Local.UNKNOWN)
        }
    }

    override suspend fun insertDeck(deck: Deck): Result<Long, DataError.Local> {
        return safeDbCall {
            queries.transactionWithResult {
                queries.insertDeck(
                    name = deck.name,
                    frontLanguage = deck.frontLanguage,
                    backLanguage = deck.backLanguage,
                    description = deck.description,
                    isBuiltIn = if (deck.isBuiltIn) 1L else 0L,
                    createdAtEpochMs = deck.createdAtEpochMs
                )
                queries.lastInsertedRowId().executeAsOne()
            }
        }
    }

    override suspend fun updateDeck(deck: Deck): EmptyResult<DataError.Local> {
        return safeDbCall {
            queries.updateDeck(
                name = deck.name,
                frontLanguage = deck.frontLanguage,
                backLanguage = deck.backLanguage,
                description = deck.description,
                id = deck.id
            )
        }
    }

    override suspend fun deleteDeck(id: Long): EmptyResult<DataError.Local> {
        return safeDbCall {
            queries.transaction {
                queries.deleteCardsByDeck(id)
                queries.deleteDeck(id)
            }
        }
    }

    private suspend inline fun <T> safeDbCall(
        crossinline block: () -> T
    ): Result<T, DataError.Local> {
        return try {
            Result.Success(withContext(ioDispatcher) { block() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if (msg.contains("SQLITE_FULL", ignoreCase = true) || msg.contains("disk full", ignoreCase = true)) {
                Result.Error(DataError.Local.DISK_FULL)
            } else {
                Result.Error(DataError.Local.UNKNOWN)
            }
        }
    }
}
