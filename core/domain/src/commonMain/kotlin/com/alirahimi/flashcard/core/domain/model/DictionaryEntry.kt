package com.alirahimi.flashcard.core.domain.model

data class DictionaryEntry(
    val word: String,
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val definition: String = "",
    val example: String = ""
)
