package com.patrickzedler.grocy.core.scanner

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.patrickzedler.grocy.core.model.scanner.CameraLens

/** A camera of the device, [id] as the platform names it. */
@Immutable
internal data class CameraOption(val id: String, val lens: CameraLens)

/**
 * The cameras to switch between: one back and one front camera, like the default cameras of
 * the platform (phones list a back camera per lens), then every camera plugged in.
 */
internal fun orderedCameras(cameras: List<CameraOption>): List<CameraOption> = listOfNotNull(
    cameras.firstOrNull { it.lens == CameraLens.BACK },
    cameras.firstOrNull { it.lens == CameraLens.FRONT },
) + cameras.filter { it.lens == CameraLens.EXTERNAL }

/**
 * The camera to start: the one chosen in the scanner while it is there, otherwise the one of
 * the settings ([preferred]), then the back, front and an external one, since Chromebooks may
 * only have a front camera and phones in a holder only the back one free.
 */
internal fun chooseCamera(
    cameras: List<CameraOption>,
    chosenId: String?,
    preferred: CameraLens,
): CameraOption? = cameras.firstOrNull { it.id == chosenId }
    ?: (listOf(preferred) + CameraLens.entries)
        .firstNotNullOfOrNull { lens -> cameras.firstOrNull { it.lens == lens } }

/** The camera after [current] in [cameras], the first after the last one. */
internal fun nextCamera(cameras: List<CameraOption>, current: CameraOption): CameraOption? {
    if (cameras.isEmpty()) return null
    val index = cameras.indexOf(current)
    return cameras[(index + 1) % cameras.size]
}

/**
 * The camera choice of one scanner: [chosenId] the user switched to (saved with the screen),
 * [cameras] and [current] as its preview reports them, so the switch button knows them.
 */
@Stable
internal class CameraSelection(chosenId: String? = null) {
    var chosenId by mutableStateOf(chosenId)
    var cameras by mutableStateOf(emptyList<CameraOption>())
    var current by mutableStateOf<CameraOption?>(null)

    /** Switches to the next camera, null where there is no other. */
    fun switch(): CameraOption? {
        val shown = current ?: return null
        val next = nextCamera(cameras, shown)?.takeIf { it != shown } ?: return null
        chosenId = next.id
        return next
    }

    companion object {
        val Saver: Saver<CameraSelection, String> = Saver(
            save = { it.chosenId },
            restore = { CameraSelection(it) },
        )
    }
}

/**
 * Remembers the kind of camera the user switched to in a scanner, so the next scanner starts
 * with it; provided at the root of the app.
 */
val LocalScannerCameraChoice = staticCompositionLocalOf<(CameraLens) -> Unit> { {} }
