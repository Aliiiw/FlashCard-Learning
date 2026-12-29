package com.alirahimi.flashcard.core.domain.datasource

import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.model.DictionaryEntry
import com.alirahimi.flashcard.core.domain.model.ReviewAlgorithm

interface AppPreferencesDataSource {
    fun getReviewAlgorithm(): ReviewAlgorithm
    fun saveReviewAlgorithm(algorithm: ReviewAlgorithm)
    fun getSelectedDeckId(): Long?
    fun saveSelectedDeckId(deckId: Long?)
    fun isReminderEnabled(): Boolean
    fun setReminderEnabled(enabled: Boolean)
    fun getReminderHour(): Int
    fun setReminderHour(hour: Int)
    fun hasUnlockedRewardedThemes(): Boolean
    fun setUnlockedRewardedThemes(unlocked: Boolean)
}

interface DictionaryRemoteDataSource {
    suspend fun lookupWord(
        word: String,
        languageCode: String = "en"
    ): Result<DictionaryEntry, DataError.Network>
}
