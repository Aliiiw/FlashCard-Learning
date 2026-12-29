package com.alirahimi.flashcard.di

import android.content.Context
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module

fun initKoinAndroid(
    context: Context,
    extraModules: List<Module> = emptyList()
) {
    initKoin(extraModules = extraModules) {
        androidContext(context.applicationContext)
    }
}
