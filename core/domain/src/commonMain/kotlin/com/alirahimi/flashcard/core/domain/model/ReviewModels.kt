package com.alirahimi.flashcard.core.domain.model

enum class ReviewAlgorithm {
    LEITNER,
    SM2
}

enum class ReviewRating {
    AGAIN,
    HARD,
    GOOD,
    EASY
}

data class ReviewLog(
    val id: Long = 0L,
    val cardId: Long,
    val deckId: Long,
    val isCorrect: Boolean,
    val rating: ReviewRating,
    val reviewedAtEpochMs: Long
)

data class StudyStats(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val reviewedTodayCount: Int = 0,
    val totalReviewedCount: Int = 0,
    val accuracyPercent: Int = 0
)
