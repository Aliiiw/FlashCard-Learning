package com.alirahimi.flashcard.feature.cards.presentation.addcard

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alirahimi.flashcard.core.domain.TimeProvider
import com.alirahimi.flashcard.core.domain.datasource.AppPreferencesDataSource
import com.alirahimi.flashcard.core.domain.datasource.DeckLocalDataSource
import com.alirahimi.flashcard.core.domain.model.Deck
import com.alirahimi.flashcard.core.domain.onFailure
import com.alirahimi.flashcard.core.domain.onSuccess
import com.alirahimi.flashcard.core.presentation.UiText
import com.alirahimi.flashcard.core.presentation.toUiText
import com.alirahimi.flashcard.feature.cards.domain.usecase.AddCardUseCase
import com.alirahimi.flashcard.feature.cards.domain.usecase.GetCardByIdUseCase
import com.alirahimi.flashcard.feature.cards.domain.usecase.LookupWordUseCase
import com.alirahimi.flashcard.feature.cards.domain.usecase.UpdateCardUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AddCardViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val addCardUseCase: AddCardUseCase,
    private val timeProvider: TimeProvider,
    private val updateCardUseCase: UpdateCardUseCase? = null,
    private val getCardByIdUseCase: GetCardByIdUseCase? = null,
    private val lookupWordUseCase: LookupWordUseCase? = null,
    private val deckLocalDataSource: DeckLocalDataSource? = null,
    private val appPreferences: AppPreferencesDataSource? = null
) : ViewModel() {

    private val _state = MutableStateFlow(
        AddCardState(
            selectedDeckId = appPreferences?.getSelectedDeckId() ?: Deck.DEFAULT_DECK_ID,
            word = savedStateHandle[KEY_WORD] ?: "",
            translation = savedStateHandle[KEY_TRANSLATION] ?: "",
            phonetic = savedStateHandle[KEY_PHONETIC] ?: "",
            exampleSentence = savedStateHandle[KEY_EXAMPLE] ?: "",
            notes = savedStateHandle[KEY_NOTES] ?: "",
            language = savedStateHandle[KEY_LANGUAGE] ?: "EN",
            cardType = savedStateHandle[KEY_CARD_TYPE] ?: "Word"
        )
    )
    val state: StateFlow<AddCardState> = _state.asStateFlow()

    private val _events = Channel<AddCardEvent>()
    val events = _events.receiveAsFlow()

    init {
        loadDecks()
    }

    fun onAction(action: AddCardAction) {
        when (action) {
            AddCardAction.OnBackClick -> {
                viewModelScope.launch { _events.send(AddCardEvent.NavigateBack) }
            }
            is AddCardAction.OnLoadCardForEdit -> loadCardForEdit(action.cardId)
            is AddCardAction.OnDeckSelect -> {
                val deck = _state.value.availableDecks.firstOrNull { it.id == action.deckId }
                _state.update {
                    it.copy(
                        selectedDeckId = action.deckId,
                        language = deck?.frontLanguage ?: it.language,
                        translationLanguage = deck?.backLanguage ?: it.translationLanguage
                    )
                }
            }
            is AddCardAction.OnWordChange -> {
                savedStateHandle[KEY_WORD] = action.value
                _state.update { it.copy(word = action.value, error = null, lookupInfo = null) }
            }
            is AddCardAction.OnTranslationChange -> {
                savedStateHandle[KEY_TRANSLATION] = action.value
                _state.update { it.copy(translation = action.value, error = null) }
            }
            is AddCardAction.OnPhoneticChange -> {
                savedStateHandle[KEY_PHONETIC] = action.value
                _state.update { it.copy(phonetic = action.value) }
            }
            is AddCardAction.OnExampleChange -> {
                savedStateHandle[KEY_EXAMPLE] = action.value
                _state.update { it.copy(exampleSentence = action.value) }
            }
            is AddCardAction.OnNotesChange -> {
                savedStateHandle[KEY_NOTES] = action.value
                _state.update { it.copy(notes = action.value) }
            }
            is AddCardAction.OnLanguageSelect -> {
                savedStateHandle[KEY_LANGUAGE] = action.language
                _state.update { it.copy(language = action.language) }
            }
            is AddCardAction.OnCardTypeSelect -> {
                savedStateHandle[KEY_CARD_TYPE] = action.cardType
                _state.update { it.copy(cardType = action.cardType) }
            }
            AddCardAction.OnLookupWordClick -> lookupWord()
            AddCardAction.OnSaveClick -> saveCard()
        }
    }

    private fun loadDecks() {
        val ds = deckLocalDataSource ?: return
        viewModelScope.launch {
            ds.getAllDecks().onSuccess { decks ->
                val options = decks.map {
                    DeckOptionUi(it.id, it.name, it.frontLanguage, it.backLanguage)
                }
                val preferredDeck = options.firstOrNull { it.id == _state.value.selectedDeckId }
                    ?: options.firstOrNull()
                _state.update {
                    it.copy(
                        availableDecks = options,
                        selectedDeckId = preferredDeck?.id ?: it.selectedDeckId,
                        translationLanguage = preferredDeck?.backLanguage ?: it.translationLanguage
                    )
                }
            }
        }
    }

    private fun loadCardForEdit(cardId: Long) {
        if (_state.value.editingCardId == cardId) return
        val getter = getCardByIdUseCase ?: return
        viewModelScope.launch {
            getter(cardId).onSuccess { card ->
                _state.update {
                    it.copy(
                        editingCardId = card.id,
                        selectedDeckId = card.deckId,
                        word = card.front,
                        translation = card.back,
                        phonetic = card.phonetic,
                        exampleSentence = card.exampleSentence,
                        notes = card.notes,
                        language = card.language,
                        cardType = card.cardType,
                        error = null
                    )
                }
            }
        }
    }

    private fun lookupWord() {
        val lookup = lookupWordUseCase ?: return
        val query = _state.value.word.trim()
        if (query.isEmpty()) return

        viewModelScope.launch {
            _state.update { it.copy(isLookingUp = true, lookupInfo = null, error = null) }
            lookup(query, _state.value.language)
                .onSuccess { entry ->
                    _state.update { current ->
                        current.copy(
                            isLookingUp = false,
                            phonetic = current.phonetic.ifBlank { entry.phonetic },
                            exampleSentence = current.exampleSentence.ifBlank { entry.example },
                            translation = current.translation.ifBlank { entry.definition },
                            lookupInfo = UiText.DynamicString(
                                buildString {
                                    append("Found: ")
                                    if (entry.partOfSpeech.isNotBlank()) append("(${entry.partOfSpeech}) ")
                                    append(entry.definition.take(80))
                                }
                            )
                        )
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isLookingUp = false,
                            lookupInfo = err.toUiText()
                        )
                    }
                }
        }
    }

    private fun saveCard() {
        val currentState = _state.value
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            val editId = currentState.editingCardId
            val result = if (editId != null && updateCardUseCase != null) {
                updateCardUseCase(
                    cardId = editId,
                    deckId = currentState.selectedDeckId,
                    front = currentState.word,
                    back = currentState.translation,
                    language = currentState.language,
                    cardType = currentState.cardType,
                    phonetic = currentState.phonetic,
                    exampleSentence = currentState.exampleSentence,
                    notes = currentState.notes
                )
            } else {
                addCardUseCase(
                    front = currentState.word,
                    back = currentState.translation,
                    language = currentState.language,
                    cardType = currentState.cardType,
                    currentTimeEpochMs = timeProvider.currentTimeEpochMs(),
                    deckId = currentState.selectedDeckId,
                    phonetic = currentState.phonetic,
                    exampleSentence = currentState.exampleSentence,
                    notes = currentState.notes
                )
            }

            result.onSuccess {
                savedStateHandle[KEY_WORD] = ""
                savedStateHandle[KEY_TRANSLATION] = ""
                savedStateHandle[KEY_PHONETIC] = ""
                savedStateHandle[KEY_EXAMPLE] = ""
                savedStateHandle[KEY_NOTES] = ""
                _state.update {
                    it.copy(
                        word = "",
                        translation = "",
                        phonetic = "",
                        exampleSentence = "",
                        notes = "",
                        lookupInfo = null,
                        isSaving = false,
                        error = null
                    )
                }
                _events.send(AddCardEvent.CardSaved)
                if (editId != null) {
                    _events.send(AddCardEvent.NavigateBack)
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        isSaving = false,
                        error = error.toUiText()
                    )
                }
            }
        }
    }

    private companion object {
        const val KEY_WORD = "add_card_word"
        const val KEY_TRANSLATION = "add_card_translation"
        const val KEY_PHONETIC = "add_card_phonetic"
        const val KEY_EXAMPLE = "add_card_example"
        const val KEY_NOTES = "add_card_notes"
        const val KEY_LANGUAGE = "add_card_language"
        const val KEY_CARD_TYPE = "add_card_card_type"
    }
}
