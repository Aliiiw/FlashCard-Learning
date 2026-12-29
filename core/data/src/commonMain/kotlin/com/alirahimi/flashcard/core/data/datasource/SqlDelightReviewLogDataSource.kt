package com.alirahimi.flashcard.core.data.datasource

import com.alirahimi.flashcard.core.data.mapper.toReviewLog
import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.datasource.ReviewLogLocalDataSource
import com.alirahimi.flashcard.core.domain.model.ReviewLog
import com.alirahimi.flashcard.db.FlashCardDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

class SqlDelightReviewLogDataSource(
    private val database: FlashCardDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ReviewLogLocalDataSource {

    private val queries = database.flashCardDatabaseQueries

    override suspend fun insertReviewLog(log: ReviewLog): EmptyResult<DataError.Local> {
        return safeDbCall {
            queries.insertReviewLog(
                cardId = log.cardId,
                deckId = log.deckId,
                isCorrect = if (log.isCorrect) 1L else 0L,
                rating = log.rating.name,
                reviewedAtEpochMs = log.reviewedAtEpochMs
            )
        }
    }

    override suspend fun getAllReviewLogs(): Result<List<ReviewLog>, DataError.Local> {
        return safeDbCall {
            queries.selectAllReviewLogs().executeAsList().map { it.toReviewLog() }
        }
    }

    override suspend fun getReviewLogsSince(sinceEpochMs: Long): Result<List<ReviewLog>, DataError.Local> {
        return safeDbCall {
            queries.selectReviewLogsSince(sinceEpochMs).executeAsList().map { it.toReviewLog() }
        }
    }

    private suspend inline fun <T> safeDbCall(
        crossinline block: () -> T
    ): Result<T, DataError.Local> {
        return try {
            Result.Success(withContext(ioDispatcher) { block() })
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.Error(DataError.Local.UNKNOWN)
        }
    }
}
