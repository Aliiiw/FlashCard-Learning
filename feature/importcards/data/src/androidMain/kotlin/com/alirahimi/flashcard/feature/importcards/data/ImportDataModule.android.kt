package com.alirahimi.flashcard.feature.importcards.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.feature.importcards.domain.AnkiApkgReader
import com.alirahimi.flashcard.feature.importcards.domain.AnkiFieldSanitizer
import com.alirahimi.flashcard.feature.importcards.domain.ImportError
import com.alirahimi.flashcard.feature.importcards.domain.ParsedAnkiNote
import com.alirahimi.flashcard.feature.importcards.domain.ParsedAnkiPackage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipInputStream

class AndroidAnkiApkgReader(
    private val context: Context
) : AnkiApkgReader {

    override suspend fun readPackage(
        bytes: ByteArray,
        fallbackDeckName: String
    ): Result<ParsedAnkiPackage, ImportError> = withContext(Dispatchers.IO) {
        if (bytes.isEmpty()) {
            return@withContext Result.Error(ImportError.Validation.INVALID_ANKI_PACKAGE)
        }

        var anki21Bytes: ByteArray? = null
        var anki2Bytes: ByteArray? = null

        try {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name.lowercase()
                    when {
                        name.endsWith("collection.anki21") -> anki21Bytes = zis.readBytes()
                        name.endsWith("collection.anki2") -> anki2Bytes = zis.readBytes()
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (_: Exception) {
            return@withContext Result.Error(ImportError.Validation.INVALID_ANKI_PACKAGE)
        }

        val dbBytes = anki21Bytes?.takeIf { it.isNotEmpty() }
            ?: anki2Bytes?.takeIf { it.isNotEmpty() }
            ?: return@withContext Result.Error(ImportError.Validation.INVALID_ANKI_PACKAGE)

        val tempFile = File.createTempFile("anki_import_", ".sqlite", context.cacheDir)
        try {
            tempFile.writeBytes(dbBytes)
            val db = SQLiteDatabase.openDatabase(
                tempFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            db.use { sqlite ->
                val deckName = extractDeckName(sqlite) ?: fallbackDeckName
                val notes = mutableListOf<ParsedAnkiNote>()
                sqlite.rawQuery("SELECT flds FROM notes", null).use { cursor ->
                    while (cursor.moveToNext()) {
                        val flds = cursor.getString(0) ?: continue
                        val parsed = AnkiFieldSanitizer.parseFldsRow(flds)
                        if (parsed != null) {
                            notes.add(parsed)
                        }
                    }
                }
                if (notes.isEmpty()) {
                    Result.Error(ImportError.Validation.NO_VALID_LINES)
                } else {
                    Result.Success(ParsedAnkiPackage(deckName = deckName, notes = notes))
                }
            }
        } catch (_: Exception) {
            Result.Error(ImportError.Validation.INVALID_ANKI_PACKAGE)
        } finally {
            tempFile.delete()
        }
    }

    private fun extractDeckName(sqlite: SQLiteDatabase): String? {
        return try {
            sqlite.rawQuery("SELECT decks FROM col LIMIT 1", null).use { cursor ->
                if (!cursor.moveToFirst()) return null
                val decksJson = cursor.getString(0) ?: return null
                val root = Json.parseToJsonElement(decksJson).jsonObject
                root.values
                    .mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.content }
                    .firstOrNull { !it.equals("Default", ignoreCase = true) && it.isNotBlank() }
            }
        } catch (_: Exception) {
            null
        }
    }
}

actual val importDataModule: Module = module {
    single<AnkiApkgReader> { AndroidAnkiApkgReader(androidContext()) }
}
