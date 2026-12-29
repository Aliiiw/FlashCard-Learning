package com.alirahimi.flashcard.core.data.datasource

import android.content.Context
import androidx.core.content.edit
import com.alirahimi.flashcard.core.domain.datasource.AppPreferencesDataSource
import com.alirahimi.flashcard.core.domain.model.ReviewAlgorithm

class AndroidAppPreferencesDataSource(
    context: Context
) : AppPreferencesDataSource {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getReviewAlgorithm(): ReviewAlgorithm {
        val raw = prefs.getString(KEY_ALGORITHM, ReviewAlgorithm.LEITNER.name)
        return ReviewAlgorithm.entries.firstOrNull { it.name == raw } ?: ReviewAlgorithm.LEITNER
    }

    override fun saveReviewAlgorithm(algorithm: ReviewAlgorithm) {
        prefs.edit { putString(KEY_ALGORITHM, algorithm.name) }
    }

    override fun getSelectedDeckId(): Long? {
        return if (prefs.contains(KEY_SELECTED_DECK_ID)) {
            prefs.getLong(KEY_SELECTED_DECK_ID, -1L).takeIf { it > 0L }
        } else {
            null
        }
    }

    override fun saveSelectedDeckId(deckId: Long?) {
        prefs.edit {
            if (deckId == null) remove(KEY_SELECTED_DECK_ID)
            else putLong(KEY_SELECTED_DECK_ID, deckId)
        }
    }

    override fun isReminderEnabled(): Boolean {
        return prefs.getBoolean(KEY_REMINDER_ENABLED, false)
    }

    override fun setReminderEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_REMINDER_ENABLED, enabled) }
    }

    override fun getReminderHour(): Int {
        return prefs.getInt(KEY_REMINDER_HOUR, DEFAULT_REMINDER_HOUR)
    }

    override fun setReminderHour(hour: Int) {
        prefs.edit { putInt(KEY_REMINDER_HOUR, hour.coerceIn(0, 23)) }
    }

    override fun hasUnlockedRewardedThemes(): Boolean {
        return prefs.getBoolean(KEY_UNLOCKED_THEMES, false)
    }

    override fun setUnlockedRewardedThemes(unlocked: Boolean) {
        prefs.edit { putBoolean(KEY_UNLOCKED_THEMES, unlocked) }
    }

    private companion object {
        const val PREFS_NAME = "flashcard_app_prefs"
        const val KEY_ALGORITHM = "review_algorithm"
        const val KEY_SELECTED_DECK_ID = "selected_deck_id"
        const val KEY_REMINDER_ENABLED = "reminder_enabled"
        const val KEY_REMINDER_HOUR = "reminder_hour"
        const val KEY_UNLOCKED_THEMES = "unlocked_rewarded_themes"
        const val DEFAULT_REMINDER_HOUR = 19
    }
}
