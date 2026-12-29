package com.alirahimi.flashcard.feature.review.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isGreaterThan
import assertk.assertions.isInstanceOf
import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.datasource.CardLocalDataSource
import com.alirahimi.flashcard.core.domain.datasource.ReviewLogLocalDataSource
import com.alirahimi.flashcard.core.domain.model.FlashCard
import com.alirahimi.flashcard.core.domain.model.ReviewAlgorithm
import com.alirahimi.flashcard.core.domain.model.ReviewLog
import com.alirahimi.flashcard.core.domain.model.ReviewRating
import com.alirahimi.flashcard.feature.review.domain.usecase.ReviewCardUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class Sm2ReviewUseCaseTest {

    @Test
    fun sm2SchedulesLongerIntervalsOnGoodAndResetsOnAgain() = runTest {
        var storedCard = FlashCard(
            id = 10L,
            deckId = 1L,
            front = "mitigate",
            back = "کاهش دادن",
            language = "EN",
            box = 1,
            nextReviewTimeEpochMs = 0L,
            createdAtEpochMs = 0L,
            cardType = "Word",
            easeFactor = 2.5,
            intervalDays = 1,
            repetitions = 1
        )
        val logs = mutableListOf<ReviewLog>()

        val fakeCards = object : CardLocalDataSource {
            override suspend fun getAllCards(): Result<List<FlashCard>, DataError.Local> = Result.Success(listOf(storedCard))
            override suspend fun getCardsByDeck(deckId: Long): Result<List<FlashCard>, DataError.Local> = Result.Success(listOf(storedCard))
            override suspend fun getCardsForReview(currentTimeEpochMs: Long): Result<List<FlashCard>, DataError.Local> = Result.Success(listOf(storedCard))
            override suspend fun getCardsForReviewByDeck(deckId: Long, currentTimeEpochMs: Long): Result<List<FlashCard>, DataError.Local> = Result.Success(listOf(storedCard))
            override suspend fun getCardById(id: Long): Result<FlashCard, DataError.Local> = Result.Success(storedCard)
            override suspend fun insertCard(card: FlashCard): EmptyResult<DataError.Local> = Result.Success(Unit)
            override suspend fun updateCard(card: FlashCard): EmptyResult<DataError.Local> = Result.Success(Unit)
            override suspend fun updateCardReview(id: Long, box: Int, nextReviewTimeEpochMs: Long): EmptyResult<DataError.Local> = Result.Success(Unit)
            override suspend fun updateCardSpacedRepetition(
                id: Long,
                box: Int,
                nextReviewTimeEpochMs: Long,
                easeFactor: Double,
                intervalDays: Int,
                repetitions: Int
            ): EmptyResult<DataError.Local> {
                storedCard = storedCard.copy(
                    box = box,
                    nextReviewTimeEpochMs = nextReviewTimeEpochMs,
                    easeFactor = easeFactor,
                    intervalDays = intervalDays,
                    repetitions = repetitions
                )
                return Result.Success(Unit)
            }
            override suspend fun deleteCard(id: Long): EmptyResult<DataError.Local> = Result.Success(Unit)
        }

        val fakeLogs = object : ReviewLogLocalDataSource {
            override suspend fun insertReviewLog(log: ReviewLog): EmptyResult<DataError.Local> {
                logs.add(log)
                return Result.Success(Unit)
            }
            override suspend fun getAllReviewLogs(): Result<List<ReviewLog>, DataError.Local> = Result.Success(logs)
            override suspend fun getReviewLogsSince(sinceEpochMs: Long): Result<List<ReviewLog>, DataError.Local> = Result.Success(logs)
        }

        val useCase = ReviewCardUseCase(fakeCards, fakeLogs)

        val goodResult = useCase(10L, ReviewRating.GOOD, ReviewAlgorithm.SM2, currentTimeEpochMs = 1_000L)
        assertThat(goodResult).isInstanceOf(Result.Success::class)
        assertThat(storedCard.repetitions).isEqualTo(2)
        assertThat(storedCard.intervalDays).isEqualTo(6)
        assertThat(storedCard.box).isGreaterThan(1)
        assertThat(logs.size).isEqualTo(1)

        useCase(10L, ReviewRating.AGAIN, ReviewAlgorithm.SM2, currentTimeEpochMs = 2_000L)
        assertThat(storedCard.repetitions).isEqualTo(0)
        assertThat(storedCard.intervalDays).isEqualTo(1)
        assertThat(storedCard.box).isEqualTo(1)
        assertThat(logs.size).isEqualTo(2)
    }
}
