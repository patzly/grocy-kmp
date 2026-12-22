package com.patrickzedler.grocy.core.design.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.window.PopupProperties

/**
 * The popup of a text field's menu: not focusable, so the keyboard stays for typing. On Android
 * such a window lies over the keyboard unless it says it works with the keyboard, which puts it
 * behind the keyboard, as in Material's exposed dropdown menu.
 */
internal expect fun fieldMenuPopupProperties(): PopupProperties

/**
 * The part of the window that neither the system bars nor the keyboard cover, in pixels of the
 * window's coordinates (`boundsInWindow`); it changes with the keyboard.
 */
@Composable
internal expect fun visibleWindowBounds(): IntRect

/**
 * The height a field's menu may take, in pixels: the room below the field from [fieldTop] to
 * [fieldBottom] when it holds [minHeight], else the bigger room above or below; at most
 * [maxHeight]. The menu keeps [margin] to the edges of the [visible] part of the window, like
 * Material's menu position, which then places it on the side it fits.
 */
internal fun fieldMenuMaxHeight(
    fieldTop: Float,
    fieldBottom: Float,
    visible: IntRect,
    margin: Float,
    minHeight: Float,
    maxHeight: Float,
): Float {
    val below = visible.bottom - fieldBottom - margin
    val above = fieldTop - visible.top - margin
    val room = if (below >= minHeight || below >= above) below else above
    return room.coerceIn(0f, maxHeight)
}
