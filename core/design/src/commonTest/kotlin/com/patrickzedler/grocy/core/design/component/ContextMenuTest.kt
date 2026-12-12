package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContextMenuTest {
    private val window = IntSize(1000, 800)
    private val menu = IntSize(200, 300)

    @Test
    fun menuOpensWithItsTopStartAtThePointer() {
        val position = contextMenuPosition(IntOffset(400, 200), menu, window, isRtl = false)

        assertEquals(IntOffset(400, 200), position)
    }

    @Test
    fun menuTurnsToTheLeftAtTheRightEdge() {
        val position = contextMenuPosition(IntOffset(900, 200), menu, window, isRtl = false)

        assertEquals(IntOffset(700, 200), position)
    }

    @Test
    fun menuOpensAboveThePointerAtTheBottomEdge() {
        val position = contextMenuPosition(IntOffset(400, 700), menu, window, isRtl = false)

        assertEquals(IntOffset(400, 400), position)
    }

    @Test
    fun menuOpensToTheLeftInRightToLeftLayouts() {
        val position = contextMenuPosition(IntOffset(400, 200), menu, window, isRtl = true)

        assertEquals(IntOffset(200, 200), position)
    }

    @Test
    fun menuTurnsToTheRightAtTheLeftEdgeInRightToLeftLayouts() {
        val position = contextMenuPosition(IntOffset(100, 200), menu, window, isRtl = true)

        assertEquals(IntOffset(100, 200), position)
    }

    @Test
    fun menuLargerThanTheWindowStaysAtItsTopStart() {
        val position = contextMenuPosition(
            point = IntOffset(50, 50),
            menu = IntSize(1200, 900),
            window = window,
            isRtl = false,
        )

        assertEquals(IntOffset(0, 0), position)
    }

    @Test
    fun rightClickOpensTheMenuAtThePointer() {
        val state = ContextMenuState()
        state.itemBounds = IntRect(0, 100, 1000, 180)

        state.openAt(IntOffset(300, 140))

        assertTrue(state.isOpen)
        assertEquals(IntOffset(300, 140), providerPosition(state, LayoutDirection.Ltr))
    }

    @Test
    fun menuKeyOpensTheMenuAtTheItemStart() {
        val state = ContextMenuState()
        state.itemBounds = IntRect(100, 100, 900, 180)

        state.openAtItem()

        assertEquals(IntOffset(100, 100), providerPosition(state, LayoutDirection.Ltr))
        assertEquals(IntOffset(700, 100), providerPosition(state, LayoutDirection.Rtl))
    }

    @Test
    fun closingHidesTheMenu() {
        val state = ContextMenuState()
        state.openAtItem()

        state.close()

        assertFalse(state.isOpen)
    }

    private fun providerPosition(state: ContextMenuState, direction: LayoutDirection) =
        ContextMenuPositionProvider(state).calculatePosition(
            anchorBounds = IntRect.Zero,
            windowSize = window,
            layoutDirection = direction,
            popupContentSize = menu,
        )
}
