package com.alirahimi.flashcard.core.data.network

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.android.Android

actual fun createPlatformHttpEngine(): HttpClientEngine = Android.create()
