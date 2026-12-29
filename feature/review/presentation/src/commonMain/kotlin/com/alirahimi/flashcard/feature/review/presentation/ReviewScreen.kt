package com.alirahimi.flashcard.feature.review.presentation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alirahimi.flashcard.core.designsystem.component.AppCard
import com.alirahimi.flashcard.core.designsystem.component.PrimaryButton
import com.alirahimi.flashcard.core.designsystem.component.ResponsiveContentColumn
import com.alirahimi.flashcard.core.designsystem.component.TopBarHeader
import com.alirahimi.flashcard.core.designsystem.theme.AppTheme
import com.alirahimi.flashcard.core.domain.model.ReviewAlgorithm
import com.alirahimi.flashcard.core.domain.model.ReviewRating
import com.alirahimi.flashcard.core.presentation.ObserveAsEvents
import com.alirahimi.flashcard.core.presentation.rememberTextToSpeechSpeaker
import com.alirahimi.flashcard.core.presentation.resources.Res
import com.alirahimi.flashcard.core.presentation.resources.cd_speak_word
import com.alirahimi.flashcard.core.presentation.resources.quit_label
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ReviewRoot(
    onNavigateBack: () -> Unit,
    viewModel: ReviewViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val speaker = rememberTextToSpeechSpeaker()

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            ReviewEvent.NavigateBack -> {
                speaker.stop()
                onNavigateBack()
            }
            is ReviewEvent.ShowError -> Unit
        }
    }

    ReviewScreen(
        state = state,
        onAction = viewModel::onAction,
        onSpeak = { text, lang -> speaker.speak(text, lang) }
    )
}

@Composable
fun ReviewScreen(
    state: ReviewState,
    onAction: (ReviewAction) -> Unit,
    onSpeak: (String, String) -> Unit = { _, _ -> }
) {
    val colorScheme = MaterialTheme.colorScheme
    val speakDesc = stringResource(Res.string.cd_speak_word)
    val answerAlpha by animateFloatAsState(
        targetValue = if (state.isAnswerVisible) 1f else 0f
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .systemBarsPadding()
    ) {
        ResponsiveContentColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            TopBarHeader(
                title = if (state.algorithm == ReviewAlgorithm.SM2) "Review (SM-2)" else "Review",
                backLabel = stringResource(Res.string.quit_label),
                onBackClick = { onAction(ReviewAction.OnBackClick) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            state.error?.let { errorText ->
                Text(
                    text = errorText.asString(),
                    color = colorScheme.error,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            val card = state.currentCard
            if (state.isFinished || card == null) {
                ReviewCompletedContent(
                    onBackToDashboard = { onAction(ReviewAction.OnBackClick) }
                )
            } else {
                LinearProgressIndicator(
                    progress = { state.progress },
                    color = colorScheme.primary,
                    trackColor = colorScheme.outline.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = state.progressLabel,
                    fontSize = 14.sp,
                    color = colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                AppCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 8.dp),
                    cornerRadiusDp = 24
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SuggestionChip(
                                onClick = {},
                                label = { Text(card.language, color = Color.White) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = colorScheme.primary
                                )
                            )
                            SuggestionChip(
                                onClick = {},
                                label = { Text(card.cardType, color = Color.White) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = colorScheme.secondary
                                )
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = card.boxLabel,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = card.front,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onBackground,
                                    textAlign = TextAlign.Center
                                )
                                IconButton(
                                    onClick = { onSpeak(card.front, card.language) },
                                    modifier = Modifier.semantics { contentDescription = speakDesc }
                                ) {
                                    Text("🔊", fontSize = 22.sp)
                                }
                            }

                            if (card.phonetic.isNotBlank()) {
                                Text(
                                    text = card.phonetic,
                                    fontSize = 15.sp,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(28.dp))

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.graphicsLayer { alpha = answerAlpha }
                            ) {
                                Text(
                                    text = state.displayedAnswer,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colorScheme.secondary,
                                    textAlign = TextAlign.Center
                                )
                                if (card.exampleSentence.isNotBlank() && state.isAnswerVisible) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "\"${card.exampleSentence}\"",
                                        fontSize = 14.sp,
                                        fontStyle = FontStyle.Italic,
                                        color = colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (card.notes.isNotBlank() && state.isAnswerVisible) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = card.notes,
                                        fontSize = 13.sp,
                                        color = colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        if (!state.isAnswerVisible) {
                            PrimaryButton(
                                text = "Reveal Answer",
                                onClick = { onAction(ReviewAction.OnRevealAnswerClick) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else if (state.algorithm == ReviewAlgorithm.SM2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Sm2RatingButton("Again", Color(0xFFEF4444), Modifier.weight(1f)) {
                                    onAction(ReviewAction.OnSubmitRating(ReviewRating.AGAIN))
                                }
                                Sm2RatingButton("Hard", Color(0xFFF59E0B), Modifier.weight(1f)) {
                                    onAction(ReviewAction.OnSubmitRating(ReviewRating.HARD))
                                }
                                Sm2RatingButton("Good", Color(0xFF10B981), Modifier.weight(1f)) {
                                    onAction(ReviewAction.OnSubmitRating(ReviewRating.GOOD))
                                }
                                Sm2RatingButton("Easy", Color(0xFF3B82F6), Modifier.weight(1f)) {
                                    onAction(ReviewAction.OnSubmitRating(ReviewRating.EASY))
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                PrimaryButton(
                                    text = "Incorrect",
                                    onClick = { onAction(ReviewAction.OnSubmitReview(isCorrect = false)) },
                                    containerColor = colorScheme.error,
                                    modifier = Modifier.weight(1f)
                                )
                                PrimaryButton(
                                    text = "Correct",
                                    onClick = { onAction(ReviewAction.OnSubmitReview(isCorrect = true)) },
                                    containerColor = colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Sm2RatingButton(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
        modifier = modifier
    ) {
        Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ReviewCompletedContent(
    onBackToDashboard: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            cornerRadiusDp = 24
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "🎉", fontSize = 48.sp)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "All Caught Up!",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "You have reviewed all due cards for now.",
                    fontSize = 16.sp,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                PrimaryButton(
                    text = "Back to Dashboard",
                    onClick = onBackToDashboard,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Preview
@Composable
private fun ReviewScreenPreview() {
    AppTheme {
        ReviewScreen(
            state = ReviewState(
                currentCard = ReviewCardUi(
                    id = 1L,
                    front = "resilient",
                    back = "تاب‌آور",
                    language = "EN",
                    cardType = "Word",
                    boxLabel = "Box 2",
                    phonetic = "/rɪˈzɪl.jənt/",
                    exampleSentence = "Local economies proved remarkably resilient."
                ),
                displayedAnswer = "تاب‌آور",
                currentIndex = 1,
                totalCards = 5,
                isAnswerVisible = true,
                algorithm = ReviewAlgorithm.SM2
            ),
            onAction = {}
        )
    }
}
