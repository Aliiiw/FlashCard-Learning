package com.alirahimi.flashcard.feature.review.presentation

import androidx.compose.runtime.Stable
import com.alirahimi.flashcard.core.domain.model.FlashCard
import com.alirahimi.flashcard.core.domain.model.ReviewAlgorithm
import com.alirahimi.flashcard.core.presentation.UiText

data class ReviewCardUi(
    val id: Long,
    val front: String,
    val back: String,
    val language: String,
    val cardType: String,
    val boxLabel: String,
    val phonetic: String = "",
    val exampleSentence: String = "",
    val notes: String = ""
)

@Stable
data class ReviewState(
    val currentCard: ReviewCardUi? = null,
    val displayedAnswer: String = "",
    val currentIndex: Int = 0,
    val totalCards: Int = 0,
    val isAnswerVisible: Boolean = false,
    val isFinished: Boolean = false,
    val isLoading: Boolean = false,
    val algorithm: ReviewAlgorithm = ReviewAlgorithm.LEITNER,
    val error: UiText? = null
) {
    val progress: Float
        get() = if (totalCards == 0) 0f else (currentIndex + 1).toFloat() / totalCards.toFloat()

    val progressLabel: String
        get() = if (totalCards == 0) "0 / 0" else "${currentIndex + 1} / $totalCards"
}

fun FlashCard.toReviewCardUi(): ReviewCardUi = ReviewCardUi(
    id = id,
    front = front,
    back = back,
    language = language,
    cardType = cardType,
    boxLabel = "Box $box",
    phonetic = phonetic,
    exampleSentence = exampleSentence,
    notes = notes
)
