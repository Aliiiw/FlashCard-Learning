package com.alirahimi.flashcard.core.data.datasource

import com.alirahimi.flashcard.core.data.network.safeCall
import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.core.domain.datasource.DictionaryRemoteDataSource
import com.alirahimi.flashcard.core.domain.map
import com.alirahimi.flashcard.core.domain.model.DictionaryEntry
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.http.encodeURLPathPart
import kotlinx.serialization.Serializable

@Serializable
private data class FreeDictionaryEntryDto(
    val word: String = "",
    val phonetic: String? = null,
    val phonetics: List<FreeDictionaryPhoneticDto> = emptyList(),
    val meanings: List<FreeDictionaryMeaningDto> = emptyList()
)

@Serializable
private data class FreeDictionaryPhoneticDto(
    val text: String? = null
)

@Serializable
private data class FreeDictionaryMeaningDto(
    val partOfSpeech: String? = null,
    val definitions: List<FreeDictionaryDefinitionDto> = emptyList()
)

@Serializable
private data class FreeDictionaryDefinitionDto(
    val definition: String? = null,
    val example: String? = null
)

class KtorDictionaryDataSource(
    private val httpClient: HttpClient
) : DictionaryRemoteDataSource {

    override suspend fun lookupWord(
        word: String,
        languageCode: String
    ): Result<DictionaryEntry, DataError.Network> {
        val cleaned = word.trim()
        if (cleaned.isEmpty()) {
            return Result.Error(DataError.Network.BAD_REQUEST)
        }
        val lang = languageCode.lowercase().take(2).ifBlank { "en" }
        val encodedWord = cleaned.encodeURLPathPart()
        val url = "https://api.dictionaryapi.dev/api/v2/entries/$lang/$encodedWord"

        return safeCall<List<FreeDictionaryEntryDto>> {
            httpClient.get(url)
        }.map { entries ->
            val first = entries.firstOrNull()
            val phonetic = first?.phonetic
                ?.takeIf { it.isNotBlank() }
                ?: first?.phonetics?.firstOrNull { !it.text.isNullOrBlank() }?.text.orEmpty()
            val firstMeaning = first?.meanings?.firstOrNull()
            val firstDef = firstMeaning?.definitions?.firstOrNull()
            val example = firstMeaning?.definitions
                ?.firstOrNull { !it.example.isNullOrBlank() }
                ?.example
                .orEmpty()

            DictionaryEntry(
                word = first?.word?.ifBlank { cleaned } ?: cleaned,
                phonetic = phonetic,
                partOfSpeech = firstMeaning?.partOfSpeech.orEmpty(),
                definition = firstDef?.definition.orEmpty(),
                example = example
            )
        }
    }
}
