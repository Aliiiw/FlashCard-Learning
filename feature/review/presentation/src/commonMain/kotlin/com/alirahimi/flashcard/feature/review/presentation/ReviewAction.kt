package com.alirahimi.flashcard.feature.review.presentation

import com.alirahimi.flashcard.core.domain.model.ReviewRating

sealed interface ReviewAction {
    data object OnBackClick : ReviewAction
    data object OnRevealAnswerClick : ReviewAction
    data class OnSubmitReview(val isCorrect: Boolean) : ReviewAction
    data class OnSubmitRating(val rating: ReviewRating) : ReviewAction
}
