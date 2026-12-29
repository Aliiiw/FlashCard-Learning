package com.alirahimi.flashcard.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechUtterance
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

@Composable
actual fun rememberTextToSpeechSpeaker(): TextToSpeechSpeaker {
    val speaker = remember {
        val synthesizer = AVSpeechSynthesizer()
        object : TextToSpeechSpeaker {
            override fun speak(text: String, languageCode: String) {
                if (text.isBlank()) return
                synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
                val utterance = AVSpeechUtterance(string = text)
                val bcp47 = when (languageCode.lowercase().take(2)) {
                    "fr" -> "fr-FR"
                    "de" -> "de-DE"
                    "es" -> "es-ES"
                    "fa" -> "fa-IR"
                    else -> "en-US"
                }
                utterance.voice = AVSpeechSynthesisVoice.voiceWithLanguage(bcp47)
                synthesizer.speakUtterance(utterance)
            }

            override fun stop() {
                synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
            }
        }
    }

    DisposableEffect(speaker) {
        onDispose { speaker.stop() }
    }

    return speaker
}

@Composable
actual fun rememberExternalUrlOpener(): (String) -> Unit {
    return remember {
        { url ->
            NSURL.URLWithString(url)?.let { nsUrl ->
                UIApplication.sharedApplication.openURL(nsUrl)
            }
        }
    }
}

@Composable
actual fun rememberNotificationPermissionRequester(
    onResult: (Boolean) -> Unit
): () -> Unit {
    return remember { { onResult(true) } }
}
