package com.alirahimi.flashcard.feature.review.domain.usecase

import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.datasource.CardLocalDataSource
import com.alirahimi.flashcard.core.domain.datasource.ReviewLogLocalDataSource
import com.alirahimi.flashcard.core.domain.model.FlashCard
import com.alirahimi.flashcard.core.domain.model.ReviewAlgorithm
import com.alirahimi.flashcard.core.domain.model.ReviewLog
import com.alirahimi.flashcard.core.domain.model.ReviewRating
import kotlin.math.max
import kotlin.math.roundToInt

class ReviewCardUseCase(
    private val cardLocalDataSource: CardLocalDataSource,
    private val reviewLogLocalDataSource: ReviewLogLocalDataSource? = null
) {
    suspend operator fun invoke(
        cardId: Long,
        isCorrect: Boolean,
        currentTimeEpochMs: Long
    ): EmptyResult<DataError.Local> {
        val rating = if (isCorrect) ReviewRating.GOOD else ReviewRating.AGAIN
        return invoke(
            cardId = cardId,
            rating = rating,
            algorithm = ReviewAlgorithm.LEITNER,
            currentTimeEpochMs = currentTimeEpochMs
        )
    }

    suspend operator fun invoke(
        cardId: Long,
        rating: ReviewRating,
        algorithm: ReviewAlgorithm,
        currentTimeEpochMs: Long
    ): EmptyResult<DataError.Local> {
        val card = when (val cardResult = cardLocalDataSource.getCardById(cardId)) {
            is Result.Success -> cardResult.data
            is Result.Error -> return Result.Error(cardResult.error)
        }

        val isCorrect = rating != ReviewRating.AGAIN
        val schedule = when (algorithm) {
            ReviewAlgorithm.LEITNER -> computeLeitner(card, isCorrect, currentTimeEpochMs)
            ReviewAlgorithm.SM2 -> computeSm2(card, rating, currentTimeEpochMs)
        }

        val updateResult = if (algorithm == ReviewAlgorithm.LEITNER) {
            cardLocalDataSource.updateCardReview(cardId, schedule.box, schedule.nextReviewTimeEpochMs)
        } else {
            cardLocalDataSource.updateCardSpacedRepetition(
                id = cardId,
                box = schedule.box,
                nextReviewTimeEpochMs = schedule.nextReviewTimeEpochMs,
                easeFactor = schedule.easeFactor,
                intervalDays = schedule.intervalDays,
                repetitions = schedule.repetitions
            )
        }

        if (updateResult is Result.Success) {
            reviewLogLocalDataSource?.insertReviewLog(
                ReviewLog(
                    cardId = card.id,
                    deckId = card.deckId,
                    isCorrect = isCorrect,
                    rating = rating,
                    reviewedAtEpochMs = currentTimeEpochMs
                )
            )
        }

        return updateResult
    }

    private fun computeLeitner(
        card: FlashCard,
        isCorrect: Boolean,
        now: Long
    ): ScheduleResult {
        val newBox = if (isCorrect) {
            (card.box + 1).coerceAtMost(MAX_BOX)
        } else {
            MIN_BOX
        }
        val intervalDays = when (newBox) {
            1 -> 1
            2 -> 2
            3 -> 4
            4 -> 8
            5 -> 16
            else -> 1
        }
        return ScheduleResult(
            box = newBox,
            nextReviewTimeEpochMs = now + intervalDays * DAY_MS,
            easeFactor = card.easeFactor,
            intervalDays = intervalDays,
            repetitions = if (isCorrect) card.repetitions + 1 else 0
        )
    }

    private fun computeSm2(
        card: FlashCard,
        rating: ReviewRating,
        now: Long
    ): ScheduleResult {
        val quality = when (rating) {
            ReviewRating.AGAIN -> 1
            ReviewRating.HARD -> 3
            ReviewRating.GOOD -> 4
            ReviewRating.EASY -> 5
        }

        val newEase = max(
            MIN_EASE_FACTOR,
            card.easeFactor + (0.1 - (5 - quality) * (0.08 + (5 - quality) * 0.02))
        )

        val (newReps, newIntervalDays) = if (rating == ReviewRating.AGAIN) {
            0 to 1
        } else {
            val reps = card.repetitions + 1
            val baseInterval = when (reps) {
                1 -> 1
                2 -> 6
                else -> (card.intervalDays * newEase).roundToInt().coerceAtLeast(1)
            }
            val adjusted = when (rating) {
                ReviewRating.HARD -> (baseInterval * 0.8).roundToInt().coerceAtLeast(1)
                ReviewRating.EASY -> (baseInterval * 1.3).roundToInt().coerceAtLeast(baseInterval + 1)
                else -> baseInterval
            }
            reps to adjusted
        }

        val mappedBox = when {
            newIntervalDays <= 1 -> 1
            newIntervalDays <= 3 -> 2
            newIntervalDays <= 7 -> 3
            newIntervalDays <= 15 -> 4
            else -> 5
        }

        return ScheduleResult(
            box = mappedBox,
            nextReviewTimeEpochMs = now + newIntervalDays * DAY_MS,
            easeFactor = newEase,
            intervalDays = newIntervalDays,
            repetitions = newReps
        )
    }

    private data class ScheduleResult(
        val box: Int,
        val nextReviewTimeEpochMs: Long,
        val easeFactor: Double,
        val intervalDays: Int,
        val repetitions: Int
    )

    private companion object {
        const val MIN_BOX = 1
        const val MAX_BOX = 5
        const val MIN_EASE_FACTOR = 1.3
        const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}
