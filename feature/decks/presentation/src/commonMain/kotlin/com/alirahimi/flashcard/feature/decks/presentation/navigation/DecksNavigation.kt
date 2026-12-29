package com.alirahimi.flashcard.feature.decks.presentation.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.alirahimi.flashcard.feature.decks.presentation.DecksRoot
import kotlinx.serialization.Serializable

@Serializable
data object DecksRoute

fun NavGraphBuilder.decksGraph(
    onNavigateBack: () -> Unit
) {
    composable<DecksRoute> {
        DecksRoot(onNavigateBack = onNavigateBack)
    }
}
