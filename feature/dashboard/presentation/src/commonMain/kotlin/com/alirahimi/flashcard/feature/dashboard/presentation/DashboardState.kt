package com.alirahimi.flashcard.feature.dashboard.presentation

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import com.alirahimi.flashcard.core.designsystem.theme.CustomThemePresets
import com.alirahimi.flashcard.core.designsystem.theme.ThemeMode
import com.alirahimi.flashcard.core.domain.model.StudyStats
import com.alirahimi.flashcard.core.presentation.UiText

data class BoxStatUi(
    val boxNumber: Int,
    val title: String,
    val subtitle: String,
    val count: Int
)

data class DashboardDeckChipUi(
    val id: Long?,
    val name: String
)

@Stable
data class DashboardState(
    val boxes: List<BoxStatUi> = defaultBoxes(),
    val decks: List<DashboardDeckChipUi> = emptyList(),
    val selectedDeckId: Long? = null,
    val totalCardsCount: Int = 0,
    val dueCardsCount: Int = 0,
    val stats: StudyStats = StudyStats(),
    val isLoading: Boolean = false,
    val isThemeDialogVisible: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.Dark,
    val customPrimaryColor: Color = CustomThemePresets.first().color,
    val error: UiText? = null
) {
    companion object {
        fun defaultBoxes(countsByBox: Map<Int, Int> = emptyMap()): List<BoxStatUi> = listOf(
            BoxStatUi(1, "Box 1", "Every 1 day", countsByBox[1] ?: 0),
            BoxStatUi(2, "Box 2", "Every 2 days", countsByBox[2] ?: 0),
            BoxStatUi(3, "Box 3", "Every 4 days", countsByBox[3] ?: 0),
            BoxStatUi(4, "Box 4", "Every 8 days", countsByBox[4] ?: 0),
            BoxStatUi(5, "Box 5", "Every 16 days", countsByBox[5] ?: 0)
        )
    }
}
