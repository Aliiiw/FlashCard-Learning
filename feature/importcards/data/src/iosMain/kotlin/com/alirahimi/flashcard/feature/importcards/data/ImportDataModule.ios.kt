package com.alirahimi.flashcard.feature.importcards.data

import com.alirahimi.flashcard.core.domain.Result
import com.alirahimi.flashcard.feature.importcards.domain.AnkiApkgReader
import com.alirahimi.flashcard.feature.importcards.domain.ImportError
import com.alirahimi.flashcard.feature.importcards.domain.ParsedAnkiPackage
import org.koin.core.module.Module
import org.koin.dsl.module

class IosAnkiApkgReader : AnkiApkgReader {
    override suspend fun readPackage(
        bytes: ByteArray,
        fallbackDeckName: String
    ): Result<ParsedAnkiPackage, ImportError> {
        return Result.Error(ImportError.Validation.INVALID_ANKI_PACKAGE)
    }
}

actual val importDataModule: Module = module {
    single<AnkiApkgReader> { IosAnkiApkgReader() }
}
