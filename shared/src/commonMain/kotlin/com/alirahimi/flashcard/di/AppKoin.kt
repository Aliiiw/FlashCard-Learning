package com.alirahimi.flashcard.di

import com.alirahimi.flashcard.core.data.di.coreDataModule
import com.alirahimi.flashcard.core.data.di.platformCoreDataModule
import com.alirahimi.flashcard.core.designsystem.di.coreDesignSystemModule
import com.alirahimi.flashcard.core.monetization.defaultMonetizationModule
import com.alirahimi.flashcard.feature.cards.presentation.di.cardsPresentationModule
import com.alirahimi.flashcard.feature.dashboard.presentation.di.dashboardPresentationModule
import com.alirahimi.flashcard.feature.decks.presentation.di.decksPresentationModule
import com.alirahimi.flashcard.feature.importcards.data.importDataModule
import com.alirahimi.flashcard.feature.importcards.presentation.di.importPresentationModule
import com.alirahimi.flashcard.feature.review.presentation.di.reviewPresentationModule
import com.alirahimi.flashcard.feature.settings.presentation.di.settingsPresentationModule
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration

val appModules: List<Module> = listOf(
    coreDataModule,
    platformCoreDataModule,
    coreDesignSystemModule,
    defaultMonetizationModule,
    dashboardPresentationModule,
    decksPresentationModule,
    cardsPresentationModule,
    reviewPresentationModule,
    importDataModule,
    importPresentationModule,
    settingsPresentationModule
)

fun initKoin(
    extraModules: List<Module> = emptyList(),
    appDeclaration: KoinAppDeclaration = {}
) {
    startKoin {
        allowOverride(true)
        appDeclaration()
        modules(appModules + extraModules)
    }
}
