package com.alirahimi.flashcard.core.presentation

import androidx.compose.runtime.Composable

interface TextToSpeechSpeaker {
    fun speak(text: String, languageCode: String)
    fun stop()
}

@Composable
expect fun rememberTextToSpeechSpeaker(): TextToSpeechSpeaker

@Composable
expect fun rememberExternalUrlOpener(): (String) -> Unit

@Composable
expect fun rememberNotificationPermissionRequester(
    onResult: (Boolean) -> Unit
): () -> Unit
