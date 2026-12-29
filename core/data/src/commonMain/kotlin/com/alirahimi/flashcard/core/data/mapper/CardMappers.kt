package com.alirahimi.flashcard.core.data.mapper

import com.alirahimi.flashcard.core.domain.model.Deck
import com.alirahimi.flashcard.core.domain.model.FlashCard
import com.alirahimi.flashcard.core.domain.model.ReviewLog
import com.alirahimi.flashcard.core.domain.model.ReviewRating
import com.alirahimi.flashcard.db.CardEntity
import com.alirahimi.flashcard.db.DeckEntity
import com.alirahimi.flashcard.db.ReviewLogEntity

fun CardEntity.toFlashCard(): FlashCard {
    return FlashCard(
        id = id,
        deckId = deckId,
        front = front,
        back = back,
        language = language,
        box = box.toInt(),
        nextReviewTimeEpochMs = nextReviewTimeEpochMs,
        createdAtEpochMs = createdAtEpochMs,
        cardType = cardType,
        phonetic = phonetic,
        exampleSentence = exampleSentence,
        notes = notes,
        easeFactor = easeFactor,
        intervalDays = intervalDays.toInt(),
        repetitions = repetitions.toInt()
    )
}

fun DeckEntity.toDeck(): Deck {
    return Deck(
        id = id,
        name = name,
        frontLanguage = frontLanguage,
        backLanguage = backLanguage,
        description = description,
        isBuiltIn = isBuiltIn != 0L,
        createdAtEpochMs = createdAtEpochMs
    )
}

fun ReviewLogEntity.toReviewLog(): ReviewLog {
    return ReviewLog(
        id = id,
        cardId = cardId,
        deckId = deckId,
        isCorrect = isCorrect != 0L,
        rating = ReviewRating.entries.firstOrNull { it.name == rating } ?: ReviewRating.GOOD,
        reviewedAtEpochMs = reviewedAtEpochMs
    )
}
