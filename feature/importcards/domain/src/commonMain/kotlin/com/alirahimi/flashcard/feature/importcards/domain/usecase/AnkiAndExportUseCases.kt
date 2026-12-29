package com.alirahimi.flashcard.feature.importcards.domain.usecase

import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.datasource.CardLocalDataSource
import com.alirahimi.flashcard.core.domain.datasource.DeckLocalDataSource
import com.alirahimi.flashcard.core.domain.model.Deck
import com.alirahimi.flashcard.core.domain.model.FlashCard
import com.alirahimi.flashcard.feature.importcards.domain.AnkiApkgReader
import com.alirahimi.flashcard.feature.importcards.domain.ImportError
import com.alirahimi.flashcard.feature.importcards.domain.ImportSummary
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ImportAnkiApkgUseCase(
    private val apkgReader: AnkiApkgReader,
    private val deckLocalDataSource: DeckLocalDataSource,
    private val cardLocalDataSource: CardLocalDataSource
) {
    suspend operator fun invoke(
        bytes: ByteArray,
        fileName: String,
        language: String,
        cardType: String,
        currentTimeEpochMs: Long
    ): Result<ImportSummary, ImportError> {
        val fallbackName = fileName
            .substringBeforeLast('.')
            .ifBlank { "Imported Anki Deck" }

        val parsed = when (val readResult = apkgReader.readPackage(bytes, fallbackName)) {
            is Result.Success -> readResult.data
            is Result.Error -> return Result.Error(readResult.error)
        }

        if (parsed.notes.isEmpty()) {
            return Result.Error(ImportError.Validation.NO_VALID_LINES)
        }

        val deckId = when (
            val deckResult = deckLocalDataSource.insertDeck(
                Deck(
                    name = parsed.deckName.ifBlank { fallbackName },
                    frontLanguage = language,
                    backLanguage = "FA",
                    description = "Imported from Anki (.apkg)",
                    isBuiltIn = false,
                    createdAtEpochMs = currentTimeEpochMs
                )
            )
        ) {
            is Result.Success -> deckResult.data
            is Result.Error -> return Result.Error(ImportError.Storage(deckResult.error))
        }

        val seenFronts = mutableSetOf<String>()
        var imported = 0
        var skipped = 0

        for (note in parsed.notes) {
            if (!seenFronts.add(note.front.lowercase())) {
                skipped++
                continue
            }
            val insertResult = cardLocalDataSource.insertCard(
                FlashCard(
                    deckId = deckId,
                    front = note.front,
                    back = note.back,
                    language = language,
                    box = 1,
                    nextReviewTimeEpochMs = currentTimeEpochMs,
                    createdAtEpochMs = currentTimeEpochMs,
                    cardType = cardType,
                    exampleSentence = note.example
                )
            )
            if (insertResult is Result.Error) {
                return Result.Error(ImportError.Storage(insertResult.error))
            }
            imported++
        }

        return Result.Success(ImportSummary(importedCount = imported, skippedCount = skipped))
    }
}

enum class ExportFormat {
    ANKI_TSV,
    JSON_BACKUP
}

@Serializable
private data class BackupCardDto(
    val front: String,
    val back: String,
    val language: String,
    val cardType: String,
    val box: Int,
    val phonetic: String = "",
    val exampleSentence: String = "",
    val notes: String = ""
)

class ExportDeckUseCase(
    private val cardLocalDataSource: CardLocalDataSource
) {
    private val json = Json { prettyPrint = true }

    suspend operator fun invoke(
        format: ExportFormat,
        deckId: Long? = null
    ): Result<String, DataError.Local> {
        val cardsResult = if (deckId != null) {
            cardLocalDataSource.getCardsByDeck(deckId)
        } else {
            cardLocalDataSource.getAllCards()
        }

        return when (cardsResult) {
            is Result.Error -> Result.Error(cardsResult.error)
            is Result.Success -> {
                val content = when (format) {
                    ExportFormat.ANKI_TSV -> buildAnkiTsv(cardsResult.data)
                    ExportFormat.JSON_BACKUP -> buildJsonBackup(cardsResult.data)
                }
                Result.Success(content)
            }
        }
    }

    private fun buildAnkiTsv(cards: List<FlashCard>): String {
        val sb = StringBuilder()
        sb.appendLine("#separator:tab")
        sb.appendLine("#html:false")
        cards.forEach { card ->
            val cleanFront = card.front.replace('\t', ' ').replace('\n', ' ')
            val cleanBack = card.back.replace('\t', ' ').replace('\n', ' ')
            val cleanExample = card.exampleSentence.replace('\t', ' ').replace('\n', ' ')
            if (cleanExample.isNotBlank()) {
                sb.appendLine("$cleanFront\t$cleanBack\t$cleanExample")
            } else {
                sb.appendLine("$cleanFront\t$cleanBack")
            }
        }
        return sb.toString()
    }

    private fun buildJsonBackup(cards: List<FlashCard>): String {
        val dtos = cards.map {
            BackupCardDto(
                front = it.front,
                back = it.back,
                language = it.language,
                cardType = it.cardType,
                box = it.box,
                phonetic = it.phonetic,
                exampleSentence = it.exampleSentence,
                notes = it.notes
            )
        }
        return json.encodeToString(dtos)
    }
}
