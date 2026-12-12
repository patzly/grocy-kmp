package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * The panes of a list-detail scene for the keyboard: F6 (and Shift+F6) moves the focus into the
 * other pane, where it lands on what had the focus there last.
 */
@Stable
class PaneFocus {
    private val panes = mutableMapOf<ScreenPane, () -> Boolean>()

    internal fun register(pane: ScreenPane, focus: () -> Boolean) {
        panes[pane] = focus
    }

    /** Leaves out [focus] of [pane] unless another screen took the pane since. */
    internal fun unregister(pane: ScreenPane, focus: () -> Boolean) {
        if (panes[pane] === focus) panes.remove(pane)
    }

    /** Focuses the pane beside [pane]; false where there is none. */
    internal fun focusBeside(pane: ScreenPane): Boolean {
        val other = paneBeside(pane) ?: return false
        return panes[other]?.invoke() ?: false
    }
}

/** The [PaneFocus] of the list-detail scene showing two panes, null without one. */
val LocalPaneFocus = staticCompositionLocalOf<PaneFocus?> { null }

/** The pane on the other side of [pane], null for a single one. */
internal fun paneBeside(pane: ScreenPane): ScreenPane? = when (pane) {
    ScreenPane.List -> ScreenPane.Detail
    ScreenPane.Detail -> ScreenPane.List
    ScreenPane.Single -> null
}

/** Whether a key moves the focus into the other pane: F6, forwards or with Shift backwards. */
internal fun isPaneSwitchKey(key: Key, type: KeyEventType): Boolean =
    key == Key.F6 && type == KeyEventType.KeyDown

/**
 * Makes this screen the [pane] of its scene for the keyboard: one focus group that gives the
 * focus back to its last focused element and takes F6 to the other pane.
 */
@Composable
internal fun Modifier.paneFocus(pane: ScreenPane?): Modifier {
    val paneFocus = LocalPaneFocus.current
    val shortcuts = LocalShortcutRegistry.current
    if (pane == null || paneBeside(pane) == null) return this
    val requester = remember { FocusRequester() }
    val focus = remember(requester) { { requester.requestFocus() } }
    if (paneFocus != null) {
        DisposableEffect(paneFocus, pane, focus) {
            paneFocus.register(pane, focus)
            onDispose { paneFocus.unregister(pane, focus) }
        }
    }
    return this
        .onPreviewKeyEvent { event ->
            isPaneSwitchKey(event.key, event.type) && paneFocus?.focusBeside(pane) == true
        }
        // The focused pane's shortcuts win over those of the pane beside it
        .onFocusChanged { if (it.hasFocus) shortcuts?.focusedPane = pane }
        .focusRequester(requester)
        .focusRestorer()
        .focusGroup()
}
