package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable

/** A picture the user chose, e.g. for a product. */
class PickedImage(
    val bytes: ByteArray,
    val fileName: String,
)

/**
 * Remembers a function that lets the user choose one picture: the system photo picker on
 * Android (no permission needed), a file chooser in browsers. The picture arrives upright, at
 * most 2048 pixels long and without its metadata (camera, location), as JPEG, or
 * PNG when it is transparent; GIFs and pictures the platform cannot decode stay as they are.
 * [onPicked] is not called when the user cancels.
 */
@Composable
expect fun rememberImagePicker(onPicked: (PickedImage) -> Unit): () -> Unit
