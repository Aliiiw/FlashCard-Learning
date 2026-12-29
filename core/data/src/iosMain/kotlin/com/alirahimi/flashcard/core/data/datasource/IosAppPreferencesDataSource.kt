package com.alirahimi.flashcard.core.data.datasource

import com.alirahimi.flashcard.core.domain.datasource.AppPreferencesDataSource
import com.alirahimi.flashcard.core.domain.model.ReviewAlgorithm
import platform.Foundation.NSUserDefaults

class IosAppPreferencesDataSource(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults
) : AppPreferencesDataSource {

    override fun getReviewAlgorithm(): ReviewAlgorithm {
        val raw = defaults.stringForKey(KEY_ALGORITHM)
        return ReviewAlgorithm.entries.firstOrNull { it.name == raw } ?: ReviewAlgorithm.LEITNER
    }

    override fun saveReviewAlgorithm(algorithm: ReviewAlgorithm) {
        defaults.setObject(algorithm.name, forKey = KEY_ALGORITHM)
    }

    override fun getSelectedDeckId(): Long? {
        val raw = defaults.integerForKey(KEY_SELECTED_DECK_ID)
        return raw.takeIf { it > 0L }
    }

    override fun saveSelectedDeckId(deckId: Long?) {
        if (deckId == null) {
            defaults.removeObjectForKey(KEY_SELECTED_DECK_ID)
        } else {
            defaults.setInteger(deckId, forKey = KEY_SELECTED_DECK_ID)
        }
    }

    override fun isReminderEnabled(): Boolean = defaults.boolForKey(KEY_REMINDER_ENABLED)

    override fun setReminderEnabled(enabled: Boolean) {
        defaults.setBool(enabled, forKey = KEY_REMINDER_ENABLED)
    }

    override fun getReminderHour(): Int {
        val stored = defaults.integerForKey(KEY_REMINDER_HOUR).toInt()
        return if (stored in 1..23) stored else DEFAULT_REMINDER_HOUR
    }

    override fun setReminderHour(hour: Int) {
        defaults.setInteger(hour.coerceIn(0, 23).toLong(), forKey = KEY_REMINDER_HOUR)
    }

    override fun hasUnlockedRewardedThemes(): Boolean = defaults.boolForKey(KEY_UNLOCKED_THEMES)

    override fun setUnlockedRewardedThemes(unlocked: Boolean) {
        defaults.setBool(unlocked, forKey = KEY_UNLOCKED_THEMES)
    }

    private companion object {
        const val KEY_ALGORITHM = "flashcard_review_algorithm"
        const val KEY_SELECTED_DECK_ID = "flashcard_selected_deck_id"
        const val KEY_REMINDER_ENABLED = "flashcard_reminder_enabled"
        const val KEY_REMINDER_HOUR = "flashcard_reminder_hour"
        const val KEY_UNLOCKED_THEMES = "flashcard_unlocked_themes"
        const val DEFAULT_REMINDER_HOUR = 19
    }
}
