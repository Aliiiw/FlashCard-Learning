package com.alirahimi.flashcard.core.domain

import com.alirahimi.flashcard.core.domain.model.ReviewLog
import com.alirahimi.flashcard.core.domain.model.StudyStats

object StudyStatsCalculator {
    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun calculate(
        logs: List<ReviewLog>,
        currentTimeEpochMs: Long
    ): StudyStats {
        if (logs.isEmpty()) return StudyStats()

        val todayDayIndex = currentTimeEpochMs / DAY_MS
        val reviewedTodayCount = logs.count { (it.reviewedAtEpochMs / DAY_MS) == todayDayIndex }
        val correctCount = logs.count { it.isCorrect }
        val accuracyPercent = ((correctCount * 100.0) / logs.size).toInt()

        val activeDays = logs
            .map { it.reviewedAtEpochMs / DAY_MS }
            .distinct()
            .sorted()

        var longestStreak = 0
        var run = 0
        var prevDay: Long? = null
        for (day in activeDays) {
            run = if (prevDay != null && day == prevDay + 1L) run + 1 else 1
            if (run > longestStreak) longestStreak = run
            prevDay = day
        }

        val activeDaySet = activeDays.toHashSet()
        var currentStreak = 0
        var cursor = if (todayDayIndex in activeDaySet) {
            todayDayIndex
        } else if ((todayDayIndex - 1L) in activeDaySet) {
            todayDayIndex - 1L
        } else {
            -1L
        }
        while (cursor >= 0L && cursor in activeDaySet) {
            currentStreak++
            cursor--
        }

        return StudyStats(
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            reviewedTodayCount = reviewedTodayCount,
            totalReviewedCount = logs.size,
            accuracyPercent = accuracyPercent
        )
    }
}
