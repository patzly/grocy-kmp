package com.patrickzedler.grocy.core.scanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.patrickzedler.grocy.core.model.scanner.CameraLens
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Runs [start] with the camera to use once [provider] is there, and again with every other
 * camera or key; its camera is null only when the provider lists none.
 *
 * Takes the provider as a value, not as state: from the second scanner on it is ready before
 * the first effects run, and an effect reading the new provider next to the camera chosen
 * without it would report a missing camera.
 *
 * A start runs only once the one before has finished, its cleanup included: the cancelled one
 * leaves its frame loop on another thread, and binding the next camera while the former is still
 * bound fails in CameraX.
 */
@Composable
internal fun <P : Any> CameraStartEffect(
    provider: P?,
    selection: CameraSelection,
    preferred: CameraLens,
    vararg keys: Any?,
    start: suspend (provider: P, camera: CameraOption?) -> Unit,
) {
    // An unplugged camera gives way to the next one of the settings' order
    val camera = provider?.let { chooseCamera(selection.cameras, selection.chosenId, preferred) }
    val running = remember { Mutex() }
    LaunchedEffect(*keys, provider, camera) {
        if (provider != null) running.withLock { start(provider, camera) }
    }
}
