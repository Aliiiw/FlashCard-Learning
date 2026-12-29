package com.alirahimi.flashcard.feature.cards.presentation.di

import com.alirahimi.flashcard.feature.cards.domain.usecase.AddCardUseCase
import com.alirahimi.flashcard.feature.cards.domain.usecase.DeleteCardUseCase
import com.alirahimi.flashcard.feature.cards.domain.usecase.GetAllCardsUseCase
import com.alirahimi.flashcard.feature.cards.domain.usecase.GetCardByIdUseCase
import com.alirahimi.flashcard.feature.cards.domain.usecase.LookupWordUseCase
import com.alirahimi.flashcard.feature.cards.domain.usecase.UpdateCardUseCase
import com.alirahimi.flashcard.feature.cards.presentation.addcard.AddCardViewModel
import com.alirahimi.flashcard.feature.cards.presentation.list.CardListViewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val cardsPresentationModule = module {
    factoryOf(::AddCardUseCase)
    factoryOf(::UpdateCardUseCase)
    factoryOf(::GetCardByIdUseCase)
    factoryOf(::DeleteCardUseCase)
    factoryOf(::GetAllCardsUseCase)
    factory { LookupWordUseCase(get()) }
    viewModelOf(::AddCardViewModel)
    viewModelOf(::CardListViewModel)
}
