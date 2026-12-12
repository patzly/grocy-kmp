package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/**
 * The window's immersive full screen, like Grocy's "Expand to fullscreen": on Android a split
 * screen or desktop window fills the display (`requestFullscreenMode`) and the system bars hide
 * until swiped in, in browsers the page fills the screen.
 */
@Stable
interface FullscreenController {
    /** Browsers only allow it during a click, so call it in the click that asks for it. */
    fun enter()

    /** Back to the window as it was; nothing when it is not in full screen. */
    fun exit()
}

/** The full screen of the window this composition runs in. */
@Composable
expect fun rememberFullscreenController(): FullscreenController
