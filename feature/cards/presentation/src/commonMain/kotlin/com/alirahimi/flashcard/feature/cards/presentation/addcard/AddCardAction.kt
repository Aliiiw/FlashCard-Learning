package com.alirahimi.flashcard.feature.cards.presentation.addcard

sealed interface AddCardAction {
    data object OnBackClick : AddCardAction
    data class OnLoadCardForEdit(val cardId: Long) : AddCardAction
    data class OnDeckSelect(val deckId: Long) : AddCardAction
    data class OnWordChange(val value: String) : AddCardAction
    data class OnTranslationChange(val value: String) : AddCardAction
    data class OnPhoneticChange(val value: String) : AddCardAction
    data class OnExampleChange(val value: String) : AddCardAction
    data class OnNotesChange(val value: String) : AddCardAction
    data class OnLanguageSelect(val language: String) : AddCardAction
    data class OnCardTypeSelect(val cardType: String) : AddCardAction
    data object OnLookupWordClick : AddCardAction
    data object OnSaveClick : AddCardAction
}
