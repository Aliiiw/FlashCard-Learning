package com.alirahimi.flashcard.feature.cards.presentation.addcard

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alirahimi.flashcard.core.designsystem.component.LanguageOutlinedTextField
import com.alirahimi.flashcard.core.designsystem.component.PrimaryButton
import com.alirahimi.flashcard.core.designsystem.component.ResponsiveContentColumn
import com.alirahimi.flashcard.core.designsystem.component.SegmentedSelectionRow
import com.alirahimi.flashcard.core.designsystem.component.TopBarHeader
import com.alirahimi.flashcard.core.designsystem.theme.AppTheme
import com.alirahimi.flashcard.core.presentation.ObserveAsEvents
import com.alirahimi.flashcard.core.presentation.clearFocusOnTap
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AddCardRoot(
    cardId: Long? = null,
    onNavigateBack: () -> Unit,
    viewModel: AddCardViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(cardId) {
        if (cardId != null && cardId > 0L) {
            viewModel.onAction(AddCardAction.OnLoadCardForEdit(cardId))
        }
    }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            AddCardEvent.NavigateBack -> onNavigateBack()
            AddCardEvent.CardSaved -> Unit
        }
    }

    AddCardScreen(
        state = state,
        onAction = viewModel::onAction
    )
}

@Composable
fun AddCardScreen(
    state: AddCardState,
    onAction: (AddCardAction) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val wordLanguageCode = state.language.lowercase().take(2)
    val translationLanguageCode = state.translationLanguage.lowercase().take(2)
    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .systemBarsPadding()
            .imePadding()
            .clearFocusOnTap()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ResponsiveContentColumn {
            TopBarHeader(
                title = if (state.isEditMode) "Edit Card" else "Add Card",
                backLabel = "Back",
                onBackClick = { onAction(AddCardAction.OnBackClick) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (state.availableDecks.isNotEmpty()) {
                Text(
                    text = "Deck",
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .padding(bottom = 6.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.availableDecks.forEach { deck ->
                        val isSelected = deck.id == state.selectedDeckId
                        InputChip(
                            selected = isSelected,
                            onClick = { onAction(AddCardAction.OnDeckSelect(deck.id)) },
                            label = {
                                Text(
                                    text = deck.name,
                                    color = if (isSelected) Color.White else colorScheme.onBackground
                                )
                            },
                            colors = InputChipDefaults.inputChipColors(
                                selectedContainerColor = colorScheme.primary,
                                containerColor = colorScheme.outline.copy(alpha = 0.2f)
                            ),
                            border = null
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            Text(
                text = "Select Language",
                color = colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(bottom = 8.dp)
            )
            SegmentedSelectionRow(
                options = listOf("EN" to "English", "FR" to "French"),
                selectedKey = state.language,
                onSelect = { onAction(AddCardAction.OnLanguageSelect(it)) },
                selectedContainerColor = colorScheme.primary
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Select Card Type",
                color = colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(bottom = 8.dp)
            )
            SegmentedSelectionRow(
                options = listOf("Word" to "Word", "Phrase" to "Phrase / Idiom"),
                selectedKey = state.cardType,
                onSelect = { onAction(AddCardAction.OnCardTypeSelect(it)) },
                selectedContainerColor = colorScheme.secondary
            )

            Spacer(modifier = Modifier.height(18.dp))

            LanguageOutlinedTextField(
                value = state.word,
                onValueChange = { onAction(AddCardAction.OnWordChange(it)) },
                label = "Word / Phrase",
                languageCode = wordLanguageCode,
                modifier = Modifier.fillMaxWidth()
            )

            if (state.language.equals("EN", ignoreCase = true) && state.word.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onAction(AddCardAction.OnLookupWordClick) },
                    enabled = !state.isLookingUp,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    if (state.isLookingUp) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("✨ Auto-fill IPA & Example", fontSize = 13.sp)
                    }
                }
            }

            state.lookupInfo?.let { info ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = info.asString(),
                    color = colorScheme.secondary,
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.Start)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            LanguageOutlinedTextField(
                value = state.translation,
                onValueChange = { onAction(AddCardAction.OnTranslationChange(it)) },
                label = "Translation / Meaning",
                languageCode = translationLanguageCode,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = state.phonetic,
                onValueChange = { onAction(AddCardAction.OnPhoneticChange(it)) },
                label = { Text("Phonetic / IPA (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = state.exampleSentence,
                onValueChange = { onAction(AddCardAction.OnExampleChange(it)) },
                label = { Text("Example sentence (optional)") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = state.notes,
                onValueChange = { onAction(AddCardAction.OnNotesChange(it)) },
                label = { Text("Notes / Mnemonic (optional)") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            state.error?.let { errorText ->
                Text(
                    text = errorText.asString(),
                    color = colorScheme.error,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            PrimaryButton(
                text = if (state.isEditMode) "Update Card" else "Save Card",
                onClick = { onAction(AddCardAction.OnSaveClick) },
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth()
            )
            }
        }
    }
}

@Preview
@Composable
private fun AddCardScreenPreview() {
    AppTheme {
        AddCardScreen(
            state = AddCardState(
                word = "resilient",
                translation = "انعطاف‌پذیر",
                phonetic = "/rɪˈzɪl.jənt/",
                language = "EN",
                cardType = "Word"
            ),
            onAction = {}
        )
    }
}
