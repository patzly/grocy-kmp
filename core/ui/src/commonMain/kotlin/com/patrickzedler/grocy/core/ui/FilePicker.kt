package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable

/** A file the user chose, e.g. an instruction manual. */
class PickedFile(
    val bytes: ByteArray,
    val fileName: String,
)

/**
 * Remembers a function that lets the user choose one file of [mimeType]: the system's document
 * picker on Android (no permission needed), a file chooser in browsers. A type of the app's own
 * also takes files ending in [extension], which systems and browsers do not know the type of.
 * [onPicked] is not called when the user cancels.
 */
@Composable
expect fun rememberFilePicker(
    mimeType: String,
    extension: String? = null,
    onPicked: (PickedFile) -> Unit,
): () -> Unit
