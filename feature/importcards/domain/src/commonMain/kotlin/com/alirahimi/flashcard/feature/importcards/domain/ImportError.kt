package com.alirahimi.flashcard.feature.importcards.domain

import com.alirahimi.flashcard.core.domain.DataError
import com.alirahimi.flashcard.core.domain.Error

sealed interface ImportError : Error {
    enum class Validation : ImportError {
        EMPTY_INPUT,
        NO_VALID_LINES,
        INVALID_ANKI_PACKAGE
    }

    data class Storage(val error: DataError.Local) : ImportError
}

data class ParsedAnkiNote(
    val front: String,
    val back: String,
    val example: String = ""
)

data class ParsedAnkiPackage(
    val deckName: String,
    val notes: List<ParsedAnkiNote>
)

interface AnkiApkgReader {
    suspend fun readPackage(
        bytes: ByteArray,
        fallbackDeckName: String = "Imported Anki Deck"
    ): com.alirahimi.flashcard.core.domain.Result<ParsedAnkiPackage, ImportError>
}

object AnkiFieldSanitizer {
    private val soundTagRegex = Regex("\\[sound:[^\\]]+\\]", RegexOption.IGNORE_CASE)
    private val clozeRegex = Regex("\\{\\{c\\d+::(.*?)(?:::[^}]*)?\\}\\}")
    private val brTagRegex = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
    private val htmlTagRegex = Regex("<[^>]+>")
    private val whitespaceRegex = Regex("[ \\t]+")

    fun sanitize(raw: String): String {
        val withoutSound = soundTagRegex.replace(raw, "")
        val withoutCloze = clozeRegex.replace(withoutSound) { it.groupValues[1] }
        val withNewlines = brTagRegex.replace(withoutCloze, " ")
        val withoutHtml = htmlTagRegex.replace(withNewlines, "")
        val decoded = withoutHtml
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
        return whitespaceRegex.replace(decoded, " ").trim()
    }

    fun parseFldsRow(flds: String): ParsedAnkiNote? {
        val parts = flds.split('\u001f')
        if (parts.size < 2) return null
        val front = sanitize(parts[0])
        val back = sanitize(parts[1])
        val example = if (parts.size >= 3) sanitize(parts[2]) else ""
        if (front.isEmpty() || back.isEmpty()) return null
        return ParsedAnkiNote(front = front, back = back, example = example)
    }
}
