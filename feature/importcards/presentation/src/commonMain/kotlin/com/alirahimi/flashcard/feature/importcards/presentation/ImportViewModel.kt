package com.alirahimi.flashcard.feature.importcards.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alirahimi.flashcard.core.domain.TimeProvider
import com.alirahimi.flashcard.core.domain.datasource.AppPreferencesDataSource
import com.alirahimi.flashcard.core.domain.model.Deck
import com.alirahimi.flashcard.core.domain.onFailure
import com.alirahimi.flashcard.core.domain.onSuccess
import com.alirahimi.flashcard.core.presentation.toUiText
import com.alirahimi.flashcard.feature.importcards.domain.usecase.ExportDeckUseCase
import com.alirahimi.flashcard.feature.importcards.domain.usecase.ExportFormat
import com.alirahimi.flashcard.feature.importcards.domain.usecase.ImportAnkiApkgUseCase
import com.alirahimi.flashcard.feature.importcards.domain.usecase.ImportCardsUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ImportViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val importCardsUseCase: ImportCardsUseCase,
    private val timeProvider: TimeProvider,
    private val importAnkiApkgUseCase: ImportAnkiApkgUseCase? = null,
    private val exportDeckUseCase: ExportDeckUseCase? = null,
    private val appPreferences: AppPreferencesDataSource? = null
) : ViewModel() {

    private val _state = MutableStateFlow(
        ImportState(
            inputText = savedStateHandle[KEY_INPUT_TEXT] ?: "",
            language = savedStateHandle[KEY_LANGUAGE] ?: "EN",
            cardType = savedStateHandle[KEY_CARD_TYPE] ?: "Word"
        )
    )
    val state: StateFlow<ImportState> = _state.asStateFlow()

    private val _events = Channel<ImportEvent>()
    val events = _events.receiveAsFlow()

    fun onAction(action: ImportAction) {
        when (action) {
            ImportAction.OnBackClick -> sendEvent(ImportEvent.NavigateBack)
            is ImportAction.OnLanguageSelect -> {
                savedStateHandle[KEY_LANGUAGE] = action.language
                _state.update { it.copy(language = action.language) }
            }
            is ImportAction.OnCardTypeSelect -> {
                savedStateHandle[KEY_CARD_TYPE] = action.cardType
                _state.update { it.copy(cardType = action.cardType) }
            }
            is ImportAction.OnInputTextChange -> {
                savedStateHandle[KEY_INPUT_TEXT] = action.value
                _state.update { it.copy(inputText = action.value, error = null) }
            }
            ImportAction.OnPickFileClick -> sendEvent(ImportEvent.LaunchFilePicker)
            ImportAction.OnPickAnkiApkgClick -> sendEvent(ImportEvent.LaunchAnkiFilePicker)
            is ImportAction.OnFileContentLoaded -> {
                savedStateHandle[KEY_INPUT_TEXT] = action.content
                _state.update { it.copy(inputText = action.content, error = null, summary = null) }
            }
            is ImportAction.OnAnkiApkgLoaded -> importAnkiPackage(action.fileName, action.bytes)
            ImportAction.OnImportClick -> importCards()
            is ImportAction.OnExportClick -> exportCards(action.format)
            ImportAction.OnClearTextClick -> {
                savedStateHandle[KEY_INPUT_TEXT] = ""
                _state.update { it.copy(inputText = "", error = null, summary = null) }
            }
        }
    }

    private fun importCards() {
        val currentState = _state.value
        val targetDeckId = appPreferences?.getSelectedDeckId() ?: Deck.DEFAULT_DECK_ID
        viewModelScope.launch {
            _state.update { it.copy(isImporting = true, error = null, summary = null) }
            importCardsUseCase(
                rawText = currentState.inputText,
                language = currentState.language,
                cardType = currentState.cardType,
                currentTimeEpochMs = timeProvider.currentTimeEpochMs(),
                deckId = targetDeckId
            ).onSuccess { summary ->
                savedStateHandle[KEY_INPUT_TEXT] = ""
                _state.update {
                    it.copy(
                        inputText = "",
                        isImporting = false,
                        summary = ImportSummaryUi(
                            importedCount = summary.importedCount,
                            skippedCount = summary.skippedCount
                        ),
                        error = null
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        isImporting = false,
                        summary = null,
                        error = error.toUiText()
                    )
                }
            }
        }
    }

    private fun importAnkiPackage(fileName: String, bytes: ByteArray) {
        val useCase = importAnkiApkgUseCase ?: return
        val currentState = _state.value
        viewModelScope.launch {
            _state.update { it.copy(isImporting = true, error = null, summary = null) }
            useCase(
                bytes = bytes,
                fileName = fileName,
                language = currentState.language,
                cardType = currentState.cardType,
                currentTimeEpochMs = timeProvider.currentTimeEpochMs()
            ).onSuccess { summary ->
                _state.update {
                    it.copy(
                        isImporting = false,
                        summary = ImportSummaryUi(
                            importedCount = summary.importedCount,
                            skippedCount = summary.skippedCount
                        ),
                        error = null
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        isImporting = false,
                        summary = null,
                        error = error.toUiText()
                    )
                }
            }
        }
    }

    private fun exportCards(format: ExportFormat) {
        val useCase = exportDeckUseCase ?: return
        val selectedDeckId = appPreferences?.getSelectedDeckId()
        viewModelScope.launch {
            useCase(format = format, deckId = selectedDeckId)
                .onSuccess { exported ->
                    val title = when (format) {
                        ExportFormat.ANKI_TSV -> "FlashCard Export (Anki .tsv)"
                        ExportFormat.JSON_BACKUP -> "FlashCard Backup (.json)"
                    }
                    _events.send(ImportEvent.ShareExportedContent(title, exported))
                }
                .onFailure { error ->
                    _state.update { it.copy(error = error.toUiText()) }
                }
        }
    }

    private fun sendEvent(event: ImportEvent) {
        viewModelScope.launch { _events.send(event) }
    }

    private companion object {
        const val KEY_INPUT_TEXT = "import_input_text"
        const val KEY_LANGUAGE = "import_language"
        const val KEY_CARD_TYPE = "import_card_type"
    }
}
