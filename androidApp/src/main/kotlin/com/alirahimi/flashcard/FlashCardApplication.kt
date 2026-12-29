package com.alirahimi.flashcard

import android.app.Application
import com.alirahimi.flashcard.di.initKoinAndroid
import com.alirahimi.flashcard.distribution.distributionKoinModules

class FlashCardApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoinAndroid(
            context = this,
            extraModules = distributionKoinModules()
        )
    }
}
