package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/** Takes a picture with the camera app, e.g. of a product, see [rememberCameraCapture]. */
@Stable
interface CameraCapture {
    /** Whether the camera was denied for good, so only the app's settings can allow it. */
    val isDenied: Boolean

    /** Opens the camera, asking for its permission first if needed. */
    fun capture()

    /** Opens the app's settings, where the user allows the camera after [isDenied]. */
    fun openSettings()
}

/**
 * Remembers a way to take a picture with the camera, null where there is none: Android hands it
 * to the camera app, asking for the camera permission when the user taps (the app declares it
 * for the scanner, so Android requires it); browsers on phones and tablets open the camera through
 * a file input, desktop browsers would only show a file chooser again. The picture arrives
 * prepared like the ones of [rememberImagePicker]; [onPicked] is not called when the user cancels.
 */
@Composable
expect fun rememberCameraCapture(onPicked: (PickedImage) -> Unit): CameraCapture?
