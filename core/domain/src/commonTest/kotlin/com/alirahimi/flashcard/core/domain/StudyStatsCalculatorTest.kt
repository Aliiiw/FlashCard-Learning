package com.alirahimi.flashcard.core.domain

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.alirahimi.flashcard.core.domain.model.ReviewLog
import com.alirahimi.flashcard.core.domain.model.ReviewRating
import kotlin.test.Test

class StudyStatsCalculatorTest {
    private val dayMs = 24L * 60L * 60L * 1000L

    @Test
    fun calculatesStreakTodayAndAccuracy() {
        val day10 = 10L * dayMs + 3_600_000L
        val logs = listOf(
            ReviewLog(1, 1, 1, isCorrect = true, rating = ReviewRating.GOOD, reviewedAtEpochMs = 8L * dayMs + 1000L),
            ReviewLog(2, 1, 1, isCorrect = false, rating = ReviewRating.AGAIN, reviewedAtEpochMs = 9L * dayMs + 1000L),
            ReviewLog(3, 2, 1, isCorrect = true, rating = ReviewRating.GOOD, reviewedAtEpochMs = day10),
            ReviewLog(4, 3, 1, isCorrect = true, rating = ReviewRating.EASY, reviewedAtEpochMs = day10 + 5000L)
        )

        val stats = StudyStatsCalculator.calculate(logs, day10 + 10_000L)

        assertThat(stats.currentStreakDays).isEqualTo(3)
        assertThat(stats.longestStreakDays).isEqualTo(3)
        assertThat(stats.reviewedTodayCount).isEqualTo(2)
        assertThat(stats.totalReviewedCount).isEqualTo(4)
        assertThat(stats.accuracyPercent).isEqualTo(75)
    }

    @Test
    fun emptyLogsReturnZeroStats() {
        val stats = StudyStatsCalculator.calculate(emptyList(), 10L * dayMs)
        assertThat(stats.currentStreakDays).isEqualTo(0)
        assertThat(stats.reviewedTodayCount).isEqualTo(0)
        assertThat(stats.accuracyPercent).isEqualTo(0)
    }
}
