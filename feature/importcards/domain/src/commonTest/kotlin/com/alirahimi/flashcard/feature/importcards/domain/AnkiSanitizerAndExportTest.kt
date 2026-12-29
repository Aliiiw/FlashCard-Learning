package com.alirahimi.flashcard.feature.importcards.domain

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.EmptyResult
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.datasource.CardLocalDataSource
import com.alirahimi.flashcard.core.domain.model.FlashCard
import com.alirahimi.flashcard.feature.importcards.domain.usecase.ExportDeckUseCase
import com.alirahimi.flashcard.feature.importcards.domain.usecase.ExportFormat
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class AnkiSanitizerAndExportTest {

    @Test
    fun stripsHtmlSoundTagsAndClozeSyntax() {
        val raw = "<b>{{c1::resilient::adj}}</b>&nbsp;[sound:resilient.mp3]\u001f<div>تاب‌آور<br/>انعطاف‌پذیر</div>\u001f<i>She is resilient.</i>"
        val note = AnkiFieldSanitizer.parseFldsRow(raw)

        assertThat(note).isNotNull()
        assertThat(note!!.front).isEqualTo("resilient")
        assertThat(note.back).isEqualTo("تاب‌آور انعطاف‌پذیر")
        assertThat(note.example).isEqualTo("She is resilient.")
    }

    @Test
    fun rejectsMalformedRows() {
        assertThat(AnkiFieldSanitizer.parseFldsRow("only_one_field")).isNull()
        assertThat(AnkiFieldSanitizer.parseFldsRow("   \u001f   ")).isNull()
    }

    @Test
    fun exportsAnkiTsvAndJsonBackup() = runTest {
        val card = FlashCard(
            id = 1L,
            front = "ubiquitous",
            back = "همه‌جا حاضر",
            language = "EN",
            box = 2,
            nextReviewTimeEpochMs = 1000L,
            createdAtEpochMs = 500L,
            cardType = "Word",
            exampleSentence = "Phones are ubiquitous."
        )
        val fakeDataSource = object : CardLocalDataSource {
            override suspend fun getAllCards(): Result<List<FlashCard>, DataError.Local> = Result.Success(listOf(card))
            override suspend fun getCardsByDeck(deckId: Long): Result<List<FlashCard>, DataError.Local> = Result.Success(listOf(card))
            override suspend fun getCardsForReview(currentTimeEpochMs: Long): Result<List<FlashCard>, DataError.Local> = Result.Success(emptyList())
            override suspend fun getCardsForReviewByDeck(deckId: Long, currentTimeEpochMs: Long): Result<List<FlashCard>, DataError.Local> = Result.Success(emptyList())
            override suspend fun getCardById(id: Long): Result<FlashCard, DataError.Local> = Result.Success(card)
            override suspend fun insertCard(card: FlashCard): EmptyResult<DataError.Local> = Result.Success(Unit)
            override suspend fun updateCard(card: FlashCard): EmptyResult<DataError.Local> = Result.Success(Unit)
            override suspend fun updateCardReview(id: Long, box: Int, nextReviewTimeEpochMs: Long): EmptyResult<DataError.Local> = Result.Success(Unit)
            override suspend fun updateCardSpacedRepetition(id: Long, box: Int, nextReviewTimeEpochMs: Long, easeFactor: Double, intervalDays: Int, repetitions: Int): EmptyResult<DataError.Local> = Result.Success(Unit)
            override suspend fun deleteCard(id: Long): EmptyResult<DataError.Local> = Result.Success(Unit)
        }

        val exporter = ExportDeckUseCase(fakeDataSource)
        val tsv = (exporter(ExportFormat.ANKI_TSV) as Result.Success).data
        assertThat(tsv).contains("#separator:tab")
        assertThat(tsv).contains("ubiquitous\tهمه‌جا حاضر\tPhones are ubiquitous.")

        val json = (exporter(ExportFormat.JSON_BACKUP) as Result.Success).data
        assertThat(json).contains("\"front\": \"ubiquitous\"")
    }
}
