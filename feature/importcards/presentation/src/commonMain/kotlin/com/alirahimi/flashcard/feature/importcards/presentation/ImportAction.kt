package com.alirahimi.flashcard.feature.importcards.presentation

import com.alirahimi.flashcard.feature.importcards.domain.usecase.ExportFormat

sealed interface ImportAction {
    data object OnBackClick : ImportAction
    data class OnLanguageSelect(val language: String) : ImportAction
    data class OnCardTypeSelect(val cardType: String) : ImportAction
    data class OnInputTextChange(val value: String) : ImportAction
    data object OnPickFileClick : ImportAction
    data object OnPickAnkiApkgClick : ImportAction
    data class OnFileContentLoaded(val content: String) : ImportAction
    data class OnAnkiApkgLoaded(val fileName: String, val bytes: ByteArray) : ImportAction
    data object OnImportClick : ImportAction
    data class OnExportClick(val format: ExportFormat) : ImportAction
    data object OnClearTextClick : ImportAction
}
