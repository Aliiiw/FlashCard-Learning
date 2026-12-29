package com.alirahimi.flashcard.feature.decks.presentation

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alirahimi.flashcard.core.domain.TimeProvider
import com.alirahimi.flashcard.core.domain.datasource.AppPreferencesDataSource
import com.alirahimi.flashcard.core.domain.datasource.CardLocalDataSource
import com.alirahimi.flashcard.core.domain.model.Deck
import com.alirahimi.flashcard.core.domain.model.FlashCard
import com.alirahimi.flashcard.core.domain.onFailure
import com.alirahimi.flashcard.core.domain.onSuccess
import com.alirahimi.flashcard.core.presentation.UiText
import com.alirahimi.flashcard.core.presentation.resources.Res
import com.alirahimi.flashcard.core.presentation.resources.error_empty_deck_name
import com.alirahimi.flashcard.core.presentation.toUiText
import com.alirahimi.flashcard.feature.decks.domain.CreateDeckUseCase
import com.alirahimi.flashcard.feature.decks.domain.DeckError
import com.alirahimi.flashcard.feature.decks.domain.DeleteDeckUseCase
import com.alirahimi.flashcard.feature.decks.domain.GetDecksUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeckUi(
    val id: Long,
    val name: String,
    val description: String,
    val languagePair: String,
    val cardCount: Int,
    val dueCount: Int,
    val isSelected: Boolean,
    val canDelete: Boolean
)

@Stable
data class DecksState(
    val decks: List<DeckUi> = emptyList(),
    val isCreateDialogOpen: Boolean = false,
    val newDeckName: String = "",
    val newDeckDescription: String = "",
    val newDeckFrontLanguage: String = "EN",
    val isLoading: Boolean = false,
    val statusMessage: UiText? = null,
    val error: UiText? = null
)

sealed interface DecksAction {
    data object OnBackClick : DecksAction
    data object OnRefresh : DecksAction
    data class OnSelectDeck(val deckId: Long?) : DecksAction
    data class OnDeleteDeck(val deckId: Long) : DecksAction
    data object OnOpenCreateDialog : DecksAction
    data object OnDismissCreateDialog : DecksAction
    data class OnNewDeckNameChange(val value: String) : DecksAction
    data class OnNewDeckDescriptionChange(val value: String) : DecksAction
    data class OnNewDeckFrontLangChange(val lang: String) : DecksAction
    data object OnCreateDeckConfirm : DecksAction
}

sealed interface DecksEvent {
    data object NavigateBack : DecksEvent
}

class DecksViewModel(
    private val getDecksUseCase: GetDecksUseCase,
    private val createDeckUseCase: CreateDeckUseCase,
    private val deleteDeckUseCase: DeleteDeckUseCase,
    private val cardLocalDataSource: CardLocalDataSource,
    private val appPreferences: AppPreferencesDataSource,
    private val timeProvider: TimeProvider
) : ViewModel() {

    private val _state = MutableStateFlow(DecksState())
    val state: StateFlow<DecksState> = _state.asStateFlow()

    private val _events = Channel<DecksEvent>()
    val events = _events.receiveAsFlow()

    init {
        loadDecks()
    }

    fun onAction(action: DecksAction) {
        when (action) {
            DecksAction.OnBackClick -> viewModelScope.launch { _events.send(DecksEvent.NavigateBack) }
            DecksAction.OnRefresh -> loadDecks()
            is DecksAction.OnSelectDeck -> {
                appPreferences.saveSelectedDeckId(action.deckId)
                loadDecks()
            }
            is DecksAction.OnDeleteDeck -> deleteDeck(action.deckId)
            DecksAction.OnOpenCreateDialog -> _state.update {
                it.copy(isCreateDialogOpen = true, newDeckName = "", newDeckDescription = "", error = null)
            }
            DecksAction.OnDismissCreateDialog -> _state.update { it.copy(isCreateDialogOpen = false) }
            is DecksAction.OnNewDeckNameChange -> _state.update { it.copy(newDeckName = action.value, error = null) }
            is DecksAction.OnNewDeckDescriptionChange -> _state.update { it.copy(newDeckDescription = action.value) }
            is DecksAction.OnNewDeckFrontLangChange -> _state.update { it.copy(newDeckFrontLanguage = action.lang) }
            DecksAction.OnCreateDeckConfirm -> createDeck()
        }
    }

    private fun loadDecks() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            val now = timeProvider.currentTimeEpochMs()
            val selectedDeckId = appPreferences.getSelectedDeckId()

            var decks: List<Deck> = emptyList()
            getDecksUseCase()
                .onSuccess { decks = it }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false, error = error.toUiText()) }
                    return@launch
                }

            var allCards: List<FlashCard> = emptyList()
            cardLocalDataSource.getAllCards()
                .onSuccess { allCards = it }
                .onFailure { error ->
                    _state.update { it.copy(isLoading = false, error = error.toUiText()) }
                    return@launch
                }

            val cardsByDeck = allCards.groupBy { it.deckId }
            val deckUiList = decks.map { deck ->
                val deckCards = cardsByDeck[deck.id].orEmpty()
                DeckUi(
                    id = deck.id,
                    name = deck.name,
                    description = deck.description,
                    languagePair = "${deck.frontLanguage} → ${deck.backLanguage}",
                    cardCount = deckCards.size,
                    dueCount = deckCards.count { it.nextReviewTimeEpochMs <= now },
                    isSelected = selectedDeckId == deck.id,
                    canDelete = deck.id != Deck.DEFAULT_DECK_ID
                )
            }

            _state.update {
                it.copy(
                    decks = deckUiList,
                    isLoading = false
                )
            }
        }
    }

    private fun createDeck() {
        val current = _state.value
        viewModelScope.launch {
            createDeckUseCase(
                name = current.newDeckName,
                frontLanguage = current.newDeckFrontLanguage,
                backLanguage = "FA",
                description = current.newDeckDescription,
                currentTimeEpochMs = timeProvider.currentTimeEpochMs()
            ).onSuccess { newDeckId ->
                appPreferences.saveSelectedDeckId(newDeckId)
                _state.update {
                    it.copy(
                        isCreateDialogOpen = false,
                        newDeckName = "",
                        newDeckDescription = "",
                        statusMessage = UiText.DynamicString("Deck created!")
                    )
                }
                loadDecks()
            }.onFailure { err ->
                val uiText = when (err) {
                    DeckError.Validation.EMPTY_NAME -> UiText.StringResourceId(Res.string.error_empty_deck_name)
                    is DeckError.Storage -> err.error.toUiText()
                }
                _state.update { it.copy(error = uiText) }
            }
        }
    }

    private fun deleteDeck(deckId: Long) {
        viewModelScope.launch {
            deleteDeckUseCase(deckId)
                .onSuccess {
                    if (appPreferences.getSelectedDeckId() == deckId) {
                        appPreferences.saveSelectedDeckId(null)
                    }
                    loadDecks()
                }
                .onFailure { err ->
                    _state.update { it.copy(error = err.toUiText()) }
                }
        }
    }
}
