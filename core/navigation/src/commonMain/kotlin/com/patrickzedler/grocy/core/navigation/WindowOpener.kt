package com.patrickzedler.grocy.core.navigation

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Opens a page in a window of its own beside the current one: another app window on Android,
 * a browser tab on the web. Only pages that have a link (`grocy://`) can be opened like that.
 */
interface WindowOpener {
    /** Whether [route] can be opened in a new window. */
    fun canOpen(route: Route): Boolean

    /** Opens [route] in a new window, nothing if it [canOpen] not. */
    fun open(route: Route)
}

/** The [WindowOpener] of the window, null where there are no other windows (a phone). */
val LocalWindowOpener = staticCompositionLocalOf<WindowOpener?> { null }
