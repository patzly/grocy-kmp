package com.patrickzedler.grocy.core.design.component

import android.graphics.Rect
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.window.PopupProperties

internal actual fun fieldMenuPopupProperties(): PopupProperties =
    PopupProperties(
        flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
    )

// The visible display frame leaves out the keyboard also in a dialog's window, where the insets
// of the activity don't reach; a layout pass follows each change of the keyboard
@Composable
internal actual fun visibleWindowBounds(): IntRect {
    val view = LocalView.current
    var bounds by remember(view) { mutableStateOf(view.visibleBoundsInWindow()) }
    DisposableEffect(view) {
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            bounds = view.visibleBoundsInWindow()
        }
        view.viewTreeObserver.addOnGlobalLayoutListener(listener)
        onDispose { view.viewTreeObserver.removeOnGlobalLayoutListener(listener) }
    }
    return bounds
}

private fun View.visibleBoundsInWindow(): IntRect {
    val frame = Rect()
    getWindowVisibleDisplayFrame(frame)
    // The frame is on the screen, the window starts where its root view does
    val origin = IntArray(2)
    rootView.getLocationOnScreen(origin)
    return IntRect(
        left = frame.left - origin[0],
        top = frame.top - origin[1],
        right = frame.right - origin[0],
        bottom = frame.bottom - origin[1],
    )
}
