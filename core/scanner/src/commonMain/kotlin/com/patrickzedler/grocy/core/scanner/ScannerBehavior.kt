package com.patrickzedler.grocy.core.scanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.patrickzedler.grocy.core.model.scanner.CameraLens

/**
 * How the camera scanners behave, from the scanner settings.
 *
 * @param camera the camera to start with, falling back to the others where there is none; the
 *   front camera's image shows like a mirror.
 * @param scanSound beeps on every recognized code.
 */
@Immutable
data class ScannerBehavior(
    val camera: CameraLens = CameraLens.BACK,
    val scanSound: Boolean = false,
)

/** Provided once at the root of the app, like [LocalBarcodeDecoderFactory]. */
val LocalScannerBehavior = staticCompositionLocalOf { ScannerBehavior() }

/**
 * Whether the preview of a browser's camera shows like a mirror: the front camera's does. The
 * browser reports the [facingMode] it started ("user" is the front camera), where it reports
 * none the [requested] camera decides.
 */
internal fun isMirrored(facingMode: String, requested: CameraLens): Boolean =
    when (facingMode) {
        "user" -> true
        "environment", "left", "right" -> false
        else -> requested == CameraLens.FRONT
    }

/**
 * What kind of camera a browser's camera is: its `facingMode` where the browser reports one,
 * otherwise its [label]; a webcam built into a laptop faces the user, other unnamed ones are
 * plugged in.
 */
internal fun browserCameraLens(facingMode: String, label: String): CameraLens {
    val name = label.lowercase()
    return when {
        facingMode == "user" -> CameraLens.FRONT
        facingMode == "environment" -> CameraLens.BACK
        "front" in name || "facetime" in name || "integrated" in name || "built-in" in name ->
            CameraLens.FRONT
        "back" in name || "rear" in name || "environment" in name -> CameraLens.BACK
        else -> CameraLens.EXTERNAL
    }
}

/** A short beep for a recognized code. */
internal fun interface ScanSound {
    fun play()
}

/** The platform's beep, released when it leaves the composition. */
@Composable
internal expect fun rememberScanSound(): ScanSound
