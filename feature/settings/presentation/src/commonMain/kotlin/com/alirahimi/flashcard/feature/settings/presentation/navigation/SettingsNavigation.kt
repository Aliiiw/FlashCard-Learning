package com.alirahimi.flashcard.feature.settings.presentation.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.alirahimi.flashcard.feature.settings.presentation.SettingsRoot
import kotlinx.serialization.Serializable

@Serializable
data object SettingsRoute

fun NavGraphBuilder.settingsGraph(
    onNavigateBack: () -> Unit
) {
    composable<SettingsRoute> {
        SettingsRoot(onNavigateBack = onNavigateBack)
    }
}
