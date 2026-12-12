package com.patrickzedler.grocy.core.design.component

import androidx.compose.material3.DropdownMenuPopupPositionProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.roundToIntRect

/**
 * The context menu of a list item: the menu of its three dots button, opened with a right click
 * (or a two finger tap on a trackpad) where the pointer is, or with the menu key or Shift+F10 at
 * the item's start. Pass it to [Modifier.contextMenu] of the item and to its
 * [ListItemOverflowMenu].
 */
@Stable
class ContextMenuState internal constructor() {
    /** Where the menu opens in window coordinates, null while it is closed. */
    internal var anchor by mutableStateOf<ContextMenuAnchor?>(null)
        private set

    // The item's bounds in its window, for the keyboard's menu at its start
    internal var itemBounds = IntRect.Zero

    val isOpen: Boolean
        get() = anchor != null

    internal fun openAt(pointerInWindow: IntOffset) {
        anchor = ContextMenuAnchor.Pointer(pointerInWindow)
    }

    internal fun openAtItem() {
        anchor = ContextMenuAnchor.ItemStart(itemBounds)
    }

    internal fun close() {
        anchor = null
    }
}

/** Where a [ContextMenuState] opens its menu. */
internal sealed interface ContextMenuAnchor {
    data class Pointer(val position: IntOffset) : ContextMenuAnchor

    data class ItemStart(val bounds: IntRect) : ContextMenuAnchor
}

@Composable
fun rememberContextMenuState(): ContextMenuState = remember { ContextMenuState() }

/**
 * Opens [state]'s menu with a right click on this item, or with the menu key or Shift+F10
 * while it has the focus. A right click is no tap: the item's own click does not see it.
 */
fun Modifier.contextMenu(state: ContextMenuState, enabled: Boolean = true): Modifier =
    if (!enabled) {
        this
    } else {
        this
            .onGloballyPositioned { state.itemBounds = it.boundsInWindow().roundToIntRect() }
            .pointerInput(state) {
                awaitPointerEventScope {
                    // The whole right click up to its release, so no swipe or click sees it
                    var isRightClick = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val isPress = event.type == PointerEventType.Press
                        if (isPress && event.buttons.isSecondaryPressed) {
                            isRightClick = true
                            val position = event.changes.firstOrNull()?.position ?: Offset.Zero
                            state.openAt(state.itemBounds.topLeft + position.round())
                        }
                        if (isRightClick) {
                            event.changes.forEach { it.consume() }
                            if (event.changes.none { it.pressed }) isRightClick = false
                        }
                    }
                }
            }
            .onPreviewKeyEvent { event ->
                val opens = event.type == KeyEventType.KeyDown &&
                    (event.key == Key.Menu || event.key == Key.F10 && event.isShiftPressed)
                if (opens) state.openAtItem()
                opens
            }
    }

/**
 * The expressive menu of [groups] where [state] opened, for items whose menu is not one
 * [ListItemOverflowMenu], e.g. buttons and their menu together.
 */
@Composable
fun ContextMenuPopup(state: ContextMenuState, groups: List<List<AppBarMenuItem>>) {
    val shownGroups = groups.filter { it.isNotEmpty() }
    if (shownGroups.isEmpty()) return
    MenuPopup(
        expanded = state.isOpen,
        groups = shownGroups,
        onDismissRequest = state::close,
        positionProvider = remember(state) { ContextMenuPositionProvider(state) },
    )
}

/** Puts a context menu at its [ContextMenuState.anchor]. */
internal class ContextMenuPositionProvider(
    private val state: ContextMenuState,
) : DropdownMenuPopupPositionProvider {
    override val transformOrigin = TransformOrigin(pivotFractionX = 0f, pivotFractionY = 0f)

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val point = when (val anchor = state.anchor) {
            is ContextMenuAnchor.Pointer -> anchor.position
            is ContextMenuAnchor.ItemStart -> if (isRtl) {
                anchor.bounds.topRight
            } else {
                anchor.bounds.topLeft
            }
            null -> anchorBounds.topLeft
        }
        return contextMenuPosition(point, popupContentSize, windowSize, isRtl)
    }
}

/**
 * Where a context menu of [menu]'s size goes for [point]: its top start corner at the point
 * (the top right corner in right-to-left layouts), turned to the other side of the point at an
 * edge of the window it would cross, and kept inside the window.
 */
internal fun contextMenuPosition(
    point: IntOffset,
    menu: IntSize,
    window: IntSize,
    isRtl: Boolean,
): IntOffset {
    val towardsEnd = if (isRtl) point.x - menu.width else point.x
    val towardsStart = if (isRtl) point.x else point.x - menu.width
    val x = if (towardsEnd in 0..window.width - menu.width) towardsEnd else towardsStart
    val y = if (point.y + menu.height <= window.height) point.y else point.y - menu.height
    return IntOffset(
        x = x.coerceIn(0, (window.width - menu.width).coerceAtLeast(0)),
        y = y.coerceIn(0, (window.height - menu.height).coerceAtLeast(0)),
    )
}
