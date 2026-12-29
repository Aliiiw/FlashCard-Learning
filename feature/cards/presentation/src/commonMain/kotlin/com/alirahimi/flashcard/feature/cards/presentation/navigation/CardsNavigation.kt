package com.alirahimi.flashcard.feature.cards.presentation.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.alirahimi.flashcard.feature.cards.presentation.addcard.AddCardRoot
import com.alirahimi.flashcard.feature.cards.presentation.list.CardListRoot
import kotlinx.serialization.Serializable

@Serializable
data class AddCardRoute(val cardId: Long? = null)

@Serializable
data object CardListRoute

fun NavGraphBuilder.cardsGraph(
    navController: NavController,
    onNavigateBack: () -> Unit
) {
    composable<AddCardRoute> { backStackEntry ->
        val route: AddCardRoute = backStackEntry.toRoute()
        AddCardRoot(
            cardId = route.cardId,
            onNavigateBack = onNavigateBack
        )
    }
    composable<CardListRoute> {
        CardListRoot(
            onNavigateBack = onNavigateBack,
            onNavigateToEditCard = { cardId ->
                navController.navigate(AddCardRoute(cardId = cardId))
            }
        )
    }
}
