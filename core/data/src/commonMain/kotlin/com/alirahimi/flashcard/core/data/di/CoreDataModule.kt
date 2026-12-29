package com.alirahimi.flashcard.core.data.di

import com.alirahimi.flashcard.core.data.SystemTimeProvider
import com.alirahimi.flashcard.core.data.datasource.KtorDictionaryDataSource
import com.alirahimi.flashcard.core.data.datasource.SqlDelightCardDataSource
import com.alirahimi.flashcard.core.data.datasource.SqlDelightDeckDataSource
import com.alirahimi.flashcard.core.data.datasource.SqlDelightReviewLogDataSource
import com.alirahimi.flashcard.core.data.network.HttpClientFactory
import com.alirahimi.flashcard.core.domain.TimeProvider
import com.alirahimi.flashcard.core.domain.datasource.CardLocalDataSource
import com.alirahimi.flashcard.core.domain.datasource.DeckLocalDataSource
import com.alirahimi.flashcard.core.domain.datasource.DictionaryRemoteDataSource
import com.alirahimi.flashcard.core.domain.datasource.ReviewLogLocalDataSource
import com.alirahimi.flashcard.db.FlashCardDatabase
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

expect val platformCoreDataModule: Module

val coreDataModule = module {
    single { FlashCardDatabase(get()) }
    single<CardLocalDataSource> { SqlDelightCardDataSource(get()) }
    single<DeckLocalDataSource> { SqlDelightDeckDataSource(get()) }
    single<ReviewLogLocalDataSource> { SqlDelightReviewLogDataSource(get()) }
    singleOf(::SystemTimeProvider) { bind<TimeProvider>() }
    single { HttpClientFactory.create() }
    singleOf(::KtorDictionaryDataSource) { bind<DictionaryRemoteDataSource>() }
}
