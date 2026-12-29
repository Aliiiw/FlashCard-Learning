package com.alirahimi.flashcard.feature.decks.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alirahimi.flashcard.core.designsystem.component.PrimaryButton
import com.alirahimi.flashcard.core.designsystem.component.ResponsiveContentColumn
import com.alirahimi.flashcard.core.designsystem.component.SegmentedSelectionRow
import com.alirahimi.flashcard.core.designsystem.component.TagBadge
import com.alirahimi.flashcard.core.designsystem.component.TopBarHeader
import com.alirahimi.flashcard.core.designsystem.theme.AppTheme
import com.alirahimi.flashcard.core.presentation.ObserveAsEvents
import com.alirahimi.flashcard.core.presentation.resources.Res
import com.alirahimi.flashcard.core.presentation.resources.back_label
import com.alirahimi.flashcard.core.presentation.resources.decks_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DecksRoot(
    onNavigateBack: () -> Unit,
    viewModel: DecksViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            DecksEvent.NavigateBack -> onNavigateBack()
        }
    }

    DecksScreen(
        state = state,
        onAction = viewModel::onAction
    )
}

@Composable
fun DecksScreen(
    state: DecksState,
    onAction: (DecksAction) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    if (state.isCreateDialogOpen) {
        CreateDeckDialog(
            name = state.newDeckName,
            description = state.newDeckDescription,
            frontLang = state.newDeckFrontLanguage,
            onNameChange = { onAction(DecksAction.OnNewDeckNameChange(it)) },
            onDescriptionChange = { onAction(DecksAction.OnNewDeckDescriptionChange(it)) },
            onFrontLangChange = { onAction(DecksAction.OnNewDeckFrontLangChange(it)) },
            onConfirm = { onAction(DecksAction.OnCreateDeckConfirm) },
            onDismiss = { onAction(DecksAction.OnDismissCreateDialog) }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .systemBarsPadding()
    ) {
        ResponsiveContentColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            TopBarHeader(
                title = stringResource(Res.string.decks_title),
                backLabel = stringResource(Res.string.back_label),
                onBackClick = { onAction(DecksAction.OnBackClick) }
            )

            Spacer(modifier = Modifier.height(10.dp))

            PrimaryButton(
                text = "+ Create Custom Deck",
                onClick = { onAction(DecksAction.OnOpenCreateDialog) },
                modifier = Modifier.fillMaxWidth()
            )

            state.statusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = msg.asString(),
                    color = colorScheme.secondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            state.error?.let { err ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = err.asString(),
                    color = colorScheme.error,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Decks",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground
                )
                TextButton(onClick = { onAction(DecksAction.OnSelectDeck(null)) }) {
                    Text("Show All Decks", color = colorScheme.primary, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = state.decks, key = { "deck_${it.id}" }) { deck ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceVariant),
                        border = if (deck.isSelected) BorderStroke(2.dp, colorScheme.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAction(DecksAction.OnSelectDeck(deck.id)) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = deck.name,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onBackground
                                    )
                                    TagBadge(
                                        text = deck.languagePair,
                                        containerColor = colorScheme.primary.copy(alpha = 0.15f),
                                        textColor = colorScheme.primary
                                    )
                                }
                                if (deck.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = deck.description,
                                        fontSize = 13.sp,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${deck.cardCount} cards • ${deck.dueCount} due",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.secondary
                                )
                            }

                            if (deck.canDelete) {
                                IconButton(onClick = { onAction(DecksAction.OnDeleteDeck(deck.id)) }) {
                                    Text("🗑️", fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateDeckDialog(
    name: String,
    description: String,
    frontLang: String,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onFrontLangChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Deck", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text("Deck Name (e.g. IELTS Vocabulary)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = onDescriptionChange,
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Language", fontSize = 12.sp, color = colorScheme.onSurfaceVariant)
                SegmentedSelectionRow(
                    options = listOf("EN" to "English", "FR" to "French"),
                    selectedKey = frontLang,
                    onSelect = onFrontLangChange
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Create", color = colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colorScheme.onSurfaceVariant)
            }
        },
        containerColor = colorScheme.surface
    )
}

@Preview
@Composable
private fun DecksScreenPreview() {
    AppTheme {
        DecksScreen(
            state = DecksState(
                decks = listOf(
                    DeckUi(1L, "My Vocabulary", "Personal deck", "EN → FA", 24, 6, true, false)
                )
            ),
            onAction = {}
        )
    }
}
