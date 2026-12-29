package com.alirahimi.flashcard.core.domain.model

data class Deck(
    val id: Long = 0L,
    val name: String,
    val frontLanguage: String = "EN",
    val backLanguage: String = "FA",
    val description: String = "",
    val isBuiltIn: Boolean = false,
    val createdAtEpochMs: Long = 0L
) {
    companion object {
        const val DEFAULT_DECK_ID = 1L
        const val DEFAULT_DECK_NAME = "My Vocabulary"
    }
}
