package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.window.PopupProperties

internal actual fun fieldMenuPopupProperties(): PopupProperties =
    PopupProperties(focusable = false)

// The browser keyboard is no window: only Safari covers a part of the app with it
@Composable
internal actual fun visibleWindowBounds(): IntRect {
    val size = LocalWindowInfo.current.containerSize
    val keyboard = WindowInsets.keyboard.getBottom(LocalDensity.current)
    return IntRect(left = 0, top = 0, right = size.width, bottom = size.height - keyboard)
}
