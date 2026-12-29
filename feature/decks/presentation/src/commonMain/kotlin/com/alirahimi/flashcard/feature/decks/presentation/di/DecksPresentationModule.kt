package com.alirahimi.flashcard.feature.decks.presentation.di

import com.alirahimi.flashcard.feature.decks.domain.CreateDeckUseCase
import com.alirahimi.flashcard.feature.decks.domain.DeleteDeckUseCase
import com.alirahimi.flashcard.feature.decks.domain.GetDecksUseCase
import com.alirahimi.flashcard.feature.decks.presentation.DecksViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val decksPresentationModule = module {
    factoryOf(::GetDecksUseCase)
    factoryOf(::CreateDeckUseCase)
    factoryOf(::DeleteDeckUseCase)
    viewModelOf(::DecksViewModel)
}
