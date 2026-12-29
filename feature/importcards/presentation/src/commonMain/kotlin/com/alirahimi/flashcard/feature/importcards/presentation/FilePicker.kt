package com.alirahimi.flashcard.feature.importcards.presentation

import androidx.compose.runtime.Composable

@Composable
expect fun rememberFilePicker(onFileContentRead: (String) -> Unit): () -> Unit

@Composable
expect fun rememberAnkiFilePicker(onFilePicked: (fileName: String, bytes: ByteArray) -> Unit): () -> Unit

@Composable
expect fun rememberTextExporter(): (title: String, content: String) -> Unit
