package com.alirahimi.flashcard.core.presentation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import java.util.Locale

@Composable
actual fun rememberTextToSpeechSpeaker(): TextToSpeechSpeaker {
    val context = LocalContext.current
    val speaker = remember(context) {
        var ready = false
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
        }
        object : TextToSpeechSpeaker {
            override fun speak(text: String, languageCode: String) {
                val tts = engine ?: return
                if (!ready || text.isBlank()) return
                val locale = when (languageCode.lowercase().take(2)) {
                    "fr" -> Locale.FRENCH
                    "de" -> Locale.GERMAN
                    "es" -> Locale.forLanguageTag("es")
                    "fa" -> Locale.forLanguageTag("fa")
                    else -> Locale.US
                }
                tts.language = locale
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "flashcard_tts")
            }

            override fun stop() {
                engine?.stop()
            }

            fun shutdown() {
                engine?.stop()
                engine?.shutdown()
                engine = null
            }
        }
    }

    DisposableEffect(speaker) {
        onDispose {
            speaker.stop()
        }
    }

    return speaker
}

@Composable
actual fun rememberExternalUrlOpener(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { url ->
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }
    }
}

@Composable
actual fun rememberNotificationPermissionRequester(
    onResult: (Boolean) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = onResult
    )
    return remember(context, launcher) {
        {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                onResult(true)
            } else {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    onResult(true)
                } else {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }
}
