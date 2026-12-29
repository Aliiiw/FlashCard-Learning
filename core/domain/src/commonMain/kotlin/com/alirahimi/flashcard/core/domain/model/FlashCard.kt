package com.alirahimi.flashcard.core.domain.model

data class FlashCard(
    val id: Long = 0L,
    val front: String,
    val back: String,
    val language: String,
    val box: Int,
    val nextReviewTimeEpochMs: Long,
    val createdAtEpochMs: Long,
    val cardType: String,
    val deckId: Long = Deck.DEFAULT_DECK_ID,
    val phonetic: String = "",
    val exampleSentence: String = "",
    val notes: String = "",
    val easeFactor: Double = DEFAULT_EASE_FACTOR,
    val intervalDays: Int = 1,
    val repetitions: Int = 0
) {
    companion object {
        const val DEFAULT_EASE_FACTOR = 2.5
    }
}
