package com.alirahimi.flashcard.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alirahimi.flashcard.core.designsystem.theme.ThemeController
import com.alirahimi.flashcard.core.domain.StudyStatsCalculator
import com.alirahimi.flashcard.core.domain.TimeProvider
import com.alirahimi.flashcard.core.domain.datasource.AppPreferencesDataSource
import com.alirahimi.flashcard.core.domain.datasource.CardLocalDataSource
import com.alirahimi.flashcard.core.domain.datasource.DeckLocalDataSource
import com.alirahimi.flashcard.core.domain.datasource.ReviewLogLocalDataSource
import com.alirahimi.flashcard.core.domain.model.StudyStats
import com.alirahimi.flashcard.core.domain.onFailure
import com.alirahimi.flashcard.core.domain.onSuccess
import com.alirahimi.flashcard.core.presentation.toUiText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val cardLocalDataSource: CardLocalDataSource,
    private val timeProvider: TimeProvider,
    private val themeController: ThemeController,
    private val deckLocalDataSource: DeckLocalDataSource? = null,
    private val reviewLogLocalDataSource: ReviewLogLocalDataSource? = null,
    private val appPreferences: AppPreferencesDataSource? = null
) : ViewModel() {

    private val _state = MutableStateFlow(
        DashboardState(
            selectedDeckId = appPreferences?.getSelectedDeckId(),
            themeMode = themeController.themeConfig.value.mode,
            customPrimaryColor = themeController.themeConfig.value.customPrimaryColor
        )
    )
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    private val _events = Channel<DashboardEvent>()
    val events = _events.receiveAsFlow()

    init {
        themeController.themeConfig
            .onEach { config ->
                _state.update {
                    it.copy(
                        themeMode = config.mode,
                        customPrimaryColor = config.customPrimaryColor
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun onAction(action: DashboardAction) {
        when (action) {
            DashboardAction.OnRefresh -> refreshDashboard()
            DashboardAction.OnStartReviewClick -> sendEvent(DashboardEvent.NavigateToReview)
            DashboardAction.OnAddCardClick -> sendEvent(DashboardEvent.NavigateToAddCard)
            DashboardAction.OnWordListClick -> sendEvent(DashboardEvent.NavigateToCardList)
            DashboardAction.OnImportClick -> sendEvent(DashboardEvent.NavigateToImport)
            DashboardAction.OnDecksClick -> sendEvent(DashboardEvent.NavigateToDecks)
            DashboardAction.OnSettingsClick -> sendEvent(DashboardEvent.NavigateToSettings)
            is DashboardAction.OnSelectDeckFilter -> {
                appPreferences?.saveSelectedDeckId(action.deckId)
                _state.update { it.copy(selectedDeckId = action.deckId) }
                refreshDashboard()
            }
            DashboardAction.OnOpenThemeDialog -> _state.update { it.copy(isThemeDialogVisible = true) }
            DashboardAction.OnDismissThemeDialog -> _state.update { it.copy(isThemeDialogVisible = false) }
            is DashboardAction.OnThemeModeSelect -> themeController.setThemeMode(action.mode)
            is DashboardAction.OnCustomColorSelect -> themeController.setCustomPrimaryColor(action.color)
        }
    }

    private fun refreshDashboard() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }

            val now = timeProvider.currentTimeEpochMs()
            val selectedDeckId = appPreferences?.getSelectedDeckId() ?: _state.value.selectedDeckId

            var deckChips: List<DashboardDeckChipUi> = emptyList()
            deckLocalDataSource?.getAllDecks()?.onSuccess { decks ->
                deckChips = listOf(DashboardDeckChipUi(null, "All Decks")) +
                    decks.map { DashboardDeckChipUi(it.id, it.name) }
            }

            var countsByBox: Map<Int, Int> = emptyMap()
            var totalCount = 0
            var dueCount = 0

            val cardsResult = if (selectedDeckId != null) {
                cardLocalDataSource.getCardsByDeck(selectedDeckId)
            } else {
                cardLocalDataSource.getAllCards()
            }

            cardsResult
                .onSuccess { cards ->
                    totalCount = cards.size
                    countsByBox = cards.groupingBy { it.box }.eachCount()
                }
                .onFailure { error ->
                    val uiText = error.toUiText()
                    _state.update { it.copy(isLoading = false, error = uiText) }
                    _events.send(DashboardEvent.ShowError(uiText))
                    return@launch
                }

            val dueResult = if (selectedDeckId != null) {
                cardLocalDataSource.getCardsForReviewByDeck(selectedDeckId, now)
            } else {
                cardLocalDataSource.getCardsForReview(now)
            }

            dueResult
                .onSuccess { dueCards ->
                    dueCount = dueCards.size
                }
                .onFailure { error ->
                    val uiText = error.toUiText()
                    _state.update { it.copy(isLoading = false, error = uiText) }
                    _events.send(DashboardEvent.ShowError(uiText))
                    return@launch
                }

            var studyStats = StudyStats()
            reviewLogLocalDataSource?.getAllReviewLogs()?.onSuccess { logs ->
                studyStats = StudyStatsCalculator.calculate(logs, now)
            }

            _state.update {
                it.copy(
                    boxes = DashboardState.defaultBoxes(countsByBox),
                    decks = deckChips,
                    selectedDeckId = selectedDeckId,
                    totalCardsCount = totalCount,
                    dueCardsCount = dueCount,
                    stats = studyStats,
                    isLoading = false,
                    error = null
                )
            }
        }
    }

    private fun sendEvent(event: DashboardEvent) {
        viewModelScope.launch {
            _events.send(event)
        }
    }
}
