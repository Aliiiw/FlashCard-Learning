package com.alirahimi.flashcard.feature.importcards.presentation

sealed interface ImportEvent {
    data object NavigateBack : ImportEvent
    data object LaunchFilePicker : ImportEvent
    data object LaunchAnkiFilePicker : ImportEvent
    data class ShareExportedContent(val title: String, val content: String) : ImportEvent
}
