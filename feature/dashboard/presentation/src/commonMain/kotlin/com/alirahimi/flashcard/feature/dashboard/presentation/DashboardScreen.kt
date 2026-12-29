package com.alirahimi.flashcard.feature.dashboard.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alirahimi.flashcard.core.designsystem.component.AppCard
import com.alirahimi.flashcard.core.designsystem.component.BoxCard
import com.alirahimi.flashcard.core.designsystem.component.PrimaryButton
import com.alirahimi.flashcard.core.designsystem.component.ResponsiveContentColumn
import com.alirahimi.flashcard.core.designsystem.theme.AppTheme
import com.alirahimi.flashcard.core.designsystem.theme.CustomThemePresets
import com.alirahimi.flashcard.core.designsystem.theme.ThemeMode
import com.alirahimi.flashcard.core.monetization.AdaptiveBannerAdSlot
import com.alirahimi.flashcard.core.presentation.ObserveAsEvents
import com.alirahimi.flashcard.core.presentation.ObserveLifecycle
import com.alirahimi.flashcard.core.presentation.resources.Res
import com.alirahimi.flashcard.core.presentation.resources.accuracy_label
import com.alirahimi.flashcard.core.presentation.resources.add_card
import com.alirahimi.flashcard.core.presentation.resources.app_title
import com.alirahimi.flashcard.core.presentation.resources.cd_decks
import com.alirahimi.flashcard.core.presentation.resources.cd_import_cards
import com.alirahimi.flashcard.core.presentation.resources.cd_select_custom_color
import com.alirahimi.flashcard.core.presentation.resources.cd_settings
import com.alirahimi.flashcard.core.presentation.resources.due_for_review
import com.alirahimi.flashcard.core.presentation.resources.empty_deck_subtitle
import com.alirahimi.flashcard.core.presentation.resources.empty_deck_title
import com.alirahimi.flashcard.core.presentation.resources.reviewed_today_label
import com.alirahimi.flashcard.core.presentation.resources.start_review_session
import com.alirahimi.flashcard.core.presentation.resources.streak_days_label
import com.alirahimi.flashcard.core.presentation.resources.word_list
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun DashboardRoot(
    onStartReview: () -> Unit,
    onNavigateToAddCard: () -> Unit,
    onNavigateToCardList: () -> Unit,
    onNavigateToImport: () -> Unit,
    onNavigateToDecks: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    viewModel: DashboardViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ObserveLifecycle(
        onResume = { viewModel.onAction(DashboardAction.OnRefresh) }
    )

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            DashboardEvent.NavigateToReview -> onStartReview()
            DashboardEvent.NavigateToAddCard -> onNavigateToAddCard()
            DashboardEvent.NavigateToCardList -> onNavigateToCardList()
            DashboardEvent.NavigateToImport -> onNavigateToImport()
            DashboardEvent.NavigateToDecks -> onNavigateToDecks()
            DashboardEvent.NavigateToSettings -> onNavigateToSettings()
            is DashboardEvent.ShowError -> Unit
        }
    }

    DashboardScreen(
        state = state,
        onAction = viewModel::onAction,
        bannerSlot = { AdaptiveBannerAdSlot(modifier = Modifier.fillMaxWidth()) }
    )
}

@Composable
fun DashboardScreen(
    state: DashboardState,
    onAction: (DashboardAction) -> Unit,
    bannerSlot: @Composable () -> Unit = {}
) {
    val colorScheme = MaterialTheme.colorScheme
    val decksDescription = stringResource(Res.string.cd_decks)
    val importDescription = stringResource(Res.string.cd_import_cards)
    val settingsDescription = stringResource(Res.string.cd_settings)
    val scrollState = rememberScrollState()

    if (state.isThemeDialogVisible) {
        ThemeSelectionDialog(
            themeMode = state.themeMode,
            customPrimaryColor = state.customPrimaryColor,
            onThemeModeSelect = { onAction(DashboardAction.OnThemeModeSelect(it)) },
            onCustomColorSelect = { onAction(DashboardAction.OnCustomColorSelect(it)) },
            onDismiss = { onAction(DashboardAction.OnDismissThemeDialog) }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ResponsiveContentColumn {
                Text(
                    text = stringResource(Res.string.app_title),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { onAction(DashboardAction.OnDecksClick) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.semantics { contentDescription = decksDescription }
                    ) {
                        Text(
                            text = "📚 Decks",
                            color = colorScheme.primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    TextButton(
                        onClick = { onAction(DashboardAction.OnImportClick) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.semantics { contentDescription = importDescription }
                    ) {
                        Text(
                            text = "📥 Anki / Import",
                            color = colorScheme.primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    TextButton(
                        onClick = { onAction(DashboardAction.OnSettingsClick) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.semantics { contentDescription = settingsDescription }
                    ) {
                        Text(
                            text = "⚙️ Settings",
                            color = colorScheme.primary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                if (state.decks.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.decks.forEach { chip ->
                            val isSelected = state.selectedDeckId == chip.id
                            InputChip(
                                selected = isSelected,
                                onClick = { onAction(DashboardAction.OnSelectDeckFilter(chip.id)) },
                                label = {
                                    Text(
                                        text = chip.name,
                                        fontSize = 12.sp,
                                        maxLines = 1,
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
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniStatChip(
                        emoji = "🔥",
                        value = "${state.stats.currentStreakDays}d",
                        label = stringResource(Res.string.streak_days_label),
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatChip(
                        emoji = "✅",
                        value = "${state.stats.reviewedTodayCount}",
                        label = stringResource(Res.string.reviewed_today_label),
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatChip(
                        emoji = "🎯",
                        value = "${state.stats.accuracyPercent}%",
                        label = stringResource(Res.string.accuracy_label),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (state.totalCardsCount == 0 && !state.isLoading) {
                    AppCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(Res.string.empty_deck_title),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(Res.string.empty_deck_subtitle),
                                fontSize = 13.sp,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PrimaryButton(
                                    text = "+ Add Card",
                                    onClick = { onAction(DashboardAction.OnAddCardClick) },
                                    modifier = Modifier.weight(1f)
                                )
                                PrimaryButton(
                                    text = "Import Anki",
                                    onClick = { onAction(DashboardAction.OnImportClick) },
                                    containerColor = colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    AppCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(Res.string.due_for_review),
                                fontSize = 15.sp,
                                color = colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${state.dueCardsCount}",
                                fontSize = 44.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (state.dueCardsCount > 0) colorScheme.secondary else colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            PrimaryButton(
                                text = stringResource(Res.string.start_review_session),
                                onClick = { onAction(DashboardAction.OnStartReviewClick) },
                                enabled = state.dueCardsCount > 0,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                state.error?.let { errorText ->
                    Text(
                        text = errorText.asString(),
                        color = colorScheme.error,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth < 560.dp) 2 else 5
                    val rows = state.boxes.chunked(columns)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { box ->
                                    BoxCard(
                                        title = box.title,
                                        count = box.count,
                                        subtitle = box.subtitle,
                                        gradient = boxGradient(box.boxNumber),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // Always-accessible bottom action buttons pinned above banner
        ResponsiveContentColumn(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onAction(DashboardAction.OnAddCardClick) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colorScheme.primary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.add_card),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = { onAction(DashboardAction.OnWordListClick) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.surfaceVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.word_list),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onBackground,
                        maxLines = 1
                    )
                }
            }
        }

        // Full-bleed bottom ad slot (never clipped by side padding)
        bannerSlot()
    }
}

@Composable
private fun MiniStatChip(
    emoji: String,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    AppCard(modifier = modifier, cornerRadiusDp = 12) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$emoji $value",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onBackground,
                maxLines = 1
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ThemeSelectionDialog(
    themeMode: ThemeMode,
    customPrimaryColor: Color,
    onThemeModeSelect: (ThemeMode) -> Unit,
    onCustomColorSelect: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Select Theme",
                color = colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val isSelected = themeMode == mode
                        Button(
                            onClick = { onThemeModeSelect(mode) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) colorScheme.primary else colorScheme.outline.copy(alpha = 0.2f),
                                contentColor = if (isSelected) Color.White else colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(mode.name, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }

                if (themeMode == ThemeMode.Custom) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CustomThemePresets.forEach { preset ->
                            val colorDesc = stringResource(Res.string.cd_select_custom_color, preset.name)
                            val isSelected = customPrimaryColor == preset.color
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .then(
                                        if (isSelected) Modifier.border(2.5.dp, Color.White, CircleShape)
                                        else Modifier
                                    )
                                    .padding(3.dp)
                                    .background(preset.color, shape = CircleShape)
                                    .semantics { contentDescription = colorDesc }
                                    .clickable { onCustomColorSelect(preset.color) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK", color = colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        },
        containerColor = colorScheme.surface
    )
}

private fun boxGradient(boxNumber: Int): Brush = when (boxNumber) {
    1 -> Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFF87171)))
    2 -> Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFFBBF24)))
    3 -> Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF34D399)))
    4 -> Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF60A5FA)))
    else -> Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF818CF8)))
}

@Preview
@Composable
private fun DashboardScreenPreview() {
    AppTheme {
        DashboardScreen(
            state = DashboardState(
                boxes = DashboardState.defaultBoxes(mapOf(1 to 12, 2 to 5, 3 to 8, 4 to 3, 5 to 2)),
                totalCardsCount = 30,
                dueCardsCount = 7
            ),
            onAction = {}
        )
    }
}
