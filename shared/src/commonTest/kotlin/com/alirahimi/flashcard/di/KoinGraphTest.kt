package com.alirahimi.flashcard.di

import assertk.assertThat
import assertk.assertions.isNotNull
import com.alirahimi.flashcard.core.designsystem.di.coreDesignSystemModule
import com.alirahimi.flashcard.core.designsystem.theme.ThemeController
import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.TimeProvider
import com.alirahimi.flashcard.core.domain.datasource.AppPreferencesDataSource
import com.alirahimi.flashcard.core.domain.datasource.CardLocalDataSource
import com.alirahimi.flashcard.core.domain.datasource.DeckLocalDataSource
import com.alirahimi.flashcard.core.domain.datasource.DictionaryRemoteDataSource
import com.alirahimi.flashcard.core.domain.datasource.ReviewLogLocalDataSource
import com.alirahimi.flashcard.core.domain.datasource.ThemePreferencesDataSource
import com.alirahimi.flashcard.core.domain.model.Deck
import com.alirahimi.flashcard.core.domain.model.DictionaryEntry
import com.alirahimi.flashcard.core.domain.model.FlashCard
import com.alirahimi.flashcard.core.domain.model.ReviewAlgorithm
import com.alirahimi.flashcard.core.domain.model.ReviewLog
import com.alirahimi.flashcard.core.domain.monetization.ReminderScheduler
import com.alirahimi.flashcard.core.monetization.defaultMonetizationModule
import com.alirahimi.flashcard.feature.cards.domain.usecase.AddCardUseCase
import com.alirahimi.flashcard.feature.cards.presentation.di.cardsPresentationModule
import com.alirahimi.flashcard.feature.dashboard.presentation.di.dashboardPresentationModule
import com.alirahimi.flashcard.feature.decks.domain.CreateDeckUseCase
import com.alirahimi.flashcard.feature.decks.presentation.di.decksPresentationModule
import com.alirahimi.flashcard.feature.importcards.domain.AnkiApkgReader
import com.alirahimi.flashcard.feature.importcards.domain.ImportError
import com.alirahimi.flashcard.feature.importcards.domain.ParsedAnkiPackage
import com.alirahimi.flashcard.feature.importcards.domain.usecase.ExportDeckUseCase
import com.alirahimi.flashcard.feature.importcards.domain.usecase.ImportCardsUseCase
import com.alirahimi.flashcard.feature.importcards.presentation.di.importPresentationModule
import com.alirahimi.flashcard.feature.review.domain.usecase.ReviewCardUseCase
import com.alirahimi.flashcard.feature.review.presentation.di.reviewPresentationModule
import com.alirahimi.flashcard.feature.settings.presentation.di.settingsPresentationModule
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test

class KoinGraphTest {

    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun koinGraphResolvesCoreAndFeatureDependencies() {
        val testOverrides = module {
            single<CardLocalDataSource> {
                object : CardLocalDataSource {
                    override suspend fun getAllCards(): Result<List<FlashCard>, DataError.Local> = Result.Success(emptyList())
                    override suspend fun getCardsByDeck(deckId: Long): Result<List<FlashCard>, DataError.Local> = Result.Success(emptyList())
                    override suspend fun getCardsForReview(currentTimeEpochMs: Long): Result<List<FlashCard>, DataError.Local> = Result.Success(emptyList())
                    override suspend fun getCardsForReviewByDeck(deckId: Long, currentTimeEpochMs: Long): Result<List<FlashCard>, DataError.Local> = Result.Success(emptyList())
                    override suspend fun getCardById(id: Long): Result<FlashCard, DataError.Local> = Result.Error(DataError.Local.NOT_FOUND)
                    override suspend fun insertCard(card: FlashCard): EmptyResult<DataError.Local> = Result.Success(Unit)
                    override suspend fun updateCard(card: FlashCard): EmptyResult<DataError.Local> = Result.Success(Unit)
                    override suspend fun updateCardReview(id: Long, box: Int, nextReviewTimeEpochMs: Long): EmptyResult<DataError.Local> = Result.Success(Unit)
                    override suspend fun updateCardSpacedRepetition(id: Long, box: Int, nextReviewTimeEpochMs: Long, easeFactor: Double, intervalDays: Int, repetitions: Int): EmptyResult<DataError.Local> = Result.Success(Unit)
                    override suspend fun deleteCard(id: Long): EmptyResult<DataError.Local> = Result.Success(Unit)
                }
            }
            single<DeckLocalDataSource> {
                object : DeckLocalDataSource {
                    override suspend fun getAllDecks(): Result<List<Deck>, DataError.Local> = Result.Success(emptyList())
                    override suspend fun getDeckById(id: Long): Result<Deck, DataError.Local> = Result.Error(DataError.Local.NOT_FOUND)
                    override suspend fun insertDeck(deck: Deck): Result<Long, DataError.Local> = Result.Success(1L)
                    override suspend fun updateDeck(deck: Deck): EmptyResult<DataError.Local> = Result.Success(Unit)
                    override suspend fun deleteDeck(id: Long): EmptyResult<DataError.Local> = Result.Success(Unit)
                }
            }
            single<ReviewLogLocalDataSource> {
                object : ReviewLogLocalDataSource {
                    override suspend fun insertReviewLog(log: ReviewLog): EmptyResult<DataError.Local> = Result.Success(Unit)
                    override suspend fun getAllReviewLogs(): Result<List<ReviewLog>, DataError.Local> = Result.Success(emptyList())
                    override suspend fun getReviewLogsSince(sinceEpochMs: Long): Result<List<ReviewLog>, DataError.Local> = Result.Success(emptyList())
                }
            }
            single<DictionaryRemoteDataSource> {
                object : DictionaryRemoteDataSource {
                    override suspend fun lookupWord(word: String, languageCode: String): Result<DictionaryEntry, DataError.Network> =
                        Result.Error(DataError.Network.NOT_FOUND)
                }
            }
            single<AnkiApkgReader> {
                object : AnkiApkgReader {
                    override suspend fun readPackage(bytes: ByteArray, fallbackDeckName: String): Result<ParsedAnkiPackage, ImportError> =
                        Result.Error(ImportError.Validation.INVALID_ANKI_PACKAGE)
                }
            }
            single<TimeProvider> {
                object : TimeProvider {
                    override fun currentTimeEpochMs(): Long = 0L
                }
            }
            single<ThemePreferencesDataSource> {
                object : ThemePreferencesDataSource {
                    private var mode: String? = null
                    private var color: Int? = null
                    override fun getThemeMode(): String? = mode
                    override fun saveThemeMode(mode: String) { this.mode = mode }
                    override fun getCustomColorArgb(): Int? = color
                    override fun saveCustomColorArgb(colorArgb: Int) { this.color = colorArgb }
                }
            }
            single<AppPreferencesDataSource> {
                object : AppPreferencesDataSource {
                    override fun getReviewAlgorithm(): ReviewAlgorithm = ReviewAlgorithm.LEITNER
                    override fun saveReviewAlgorithm(algorithm: ReviewAlgorithm) = Unit
                    override fun getSelectedDeckId(): Long? = null
                    override fun saveSelectedDeckId(deckId: Long?) = Unit
                    override fun isReminderEnabled(): Boolean = false
                    override fun setReminderEnabled(enabled: Boolean) = Unit
                    override fun getReminderHour(): Int = 19
                    override fun setReminderHour(hour: Int) = Unit
                    override fun hasUnlockedRewardedThemes(): Boolean = false
                    override fun setUnlockedRewardedThemes(unlocked: Boolean) = Unit
                }
            }
            single<ReminderScheduler> {
                object : ReminderScheduler {
                    override fun scheduleDailyReminder(hourOfDay: Int) = Unit
                    override fun cancelDailyReminder() = Unit
                }
            }
        }

        val app = startKoin {
            modules(
                testOverrides,
                coreDesignSystemModule,
                defaultMonetizationModule,
                dashboardPresentationModule,
                decksPresentationModule,
                cardsPresentationModule,
                reviewPresentationModule,
                importPresentationModule,
                settingsPresentationModule
            )
        }

        assertThat(app.koin.get<ThemeController>()).isNotNull()
        assertThat(app.koin.get<AddCardUseCase>()).isNotNull()
        assertThat(app.koin.get<ReviewCardUseCase>()).isNotNull()
        assertThat(app.koin.get<ImportCardsUseCase>()).isNotNull()
        assertThat(app.koin.get<ExportDeckUseCase>()).isNotNull()
        assertThat(app.koin.get<CreateDeckUseCase>()).isNotNull()
    }
}
