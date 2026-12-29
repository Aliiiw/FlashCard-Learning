package com.alirahimi.flashcard.feature.cards.presentation.addcard

import androidx.compose.runtime.Stable
import com.alirahimi.flashcard.core.domain.model.Deck
import com.alirahimi.flashcard.core.presentation.UiText

data class DeckOptionUi(
    val id: Long,
    val name: String,
    val frontLanguage: String,
    val backLanguage: String
)

@Stable
data class AddCardState(
    val editingCardId: Long? = null,
    val availableDecks: List<DeckOptionUi> = emptyList(),
    val selectedDeckId: Long = Deck.DEFAULT_DECK_ID,
    val word: String = "",
    val translation: String = "",
    val phonetic: String = "",
    val exampleSentence: String = "",
    val notes: String = "",
    val language: String = "EN",
    val translationLanguage: String = "FA",
    val cardType: String = "Word",
    val isSaving: Boolean = false,
    val isLookingUp: Boolean = false,
    val lookupInfo: UiText? = null,
    val error: UiText? = null
) {
    val isEditMode: Boolean get() = editingCardId != null
}
