package com.patrickzedler.grocy.core.scanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * How the camera scanners behave, from the scanner settings.
 *
 * @param frontCamera scans with the front camera, mirrored like a mirror, falling back to the
 *   back camera where there is none.
 * @param scanSound beeps on every recognized code.
 */
@Immutable
data class ScannerBehavior(
    val frontCamera: Boolean = false,
    val scanSound: Boolean = false,
)

/** Provided once at the root of the app, like [LocalBarcodeDecoderFactory]. */
val LocalScannerBehavior = staticCompositionLocalOf { ScannerBehavior() }

internal enum class CameraFacing { BACK, FRONT }

/**
 * The cameras to try in order: the chosen one, then the other, since Chromebooks and tablets may
 * only have a front camera and phones in a holder may have only the back one free.
 */
internal fun cameraFacings(frontCamera: Boolean): List<CameraFacing> =
    if (frontCamera) {
        listOf(CameraFacing.FRONT, CameraFacing.BACK)
    } else {
        listOf(CameraFacing.BACK, CameraFacing.FRONT)
    }

/**
 * Whether the preview of a browser's camera shows like a mirror: the front camera's does. The
 * browser reports the [facingMode] it started ("user" is the front camera), where it reports
 * none the [requested] camera decides.
 */
internal fun isMirrored(facingMode: String, requested: CameraFacing): Boolean =
    when (facingMode) {
        "user" -> true
        "environment", "left", "right" -> false
        else -> requested == CameraFacing.FRONT
    }

/** A short beep for a recognized code. */
internal fun interface ScanSound {
    fun play()
}

/** The platform's beep, released when it leaves the composition. */
@Composable
internal expect fun rememberScanSound(): ScanSound
