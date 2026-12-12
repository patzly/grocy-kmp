package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon

/**
 * The cursor of a handle that moves a border sideways, like the panes' drag handles: Android's
 * double arrow; browsers keep the hand of [clickCursor], Compose's web cursors have no arrows.
 */
fun Modifier.resizeCursor(): Modifier = pointerHoverIcon(HorizontalResizeIcon)

internal expect val HorizontalResizeIcon: PointerIcon
