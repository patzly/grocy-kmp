package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.test.Test
import kotlin.test.assertEquals

class HelpTooltipPositionTest {

    private val position = HelpTooltipPosition(spacing = 4, margin = 16)
    private val window = IntSize(412, 915)
    private val tooltip = IntSize(320, 120)

    // A 32 wide button whose middle is at x
    private fun place(
        x: Int,
        top: Int = 400,
        layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    ) =
        position.calculatePosition(
            anchorBounds = IntRect(x - 16, top, x + 16, top + 32),
            windowSize = window,
            layoutDirection = layoutDirection,
            popupContentSize = tooltip,
        )

    @Test
    fun centersAboveTheButtonWhereItFits() {
        val offset = place(x = 206)

        assertEquals(IntOffset(46, 400 - 4 - 120), offset)
    }

    @Test
    fun keepsTheMarginAtTheWindowsEnd() {
        // A field's first action, near the end of a phone's window
        val offset = place(x = 268)

        assertEquals(412 - 16 - 320, offset.x)
    }

    @Test
    fun keepsTheMarginAtTheWindowsStart() {
        val offset = place(x = 40)

        assertEquals(16, offset.x)
    }

    @Test
    fun goesBelowWhenItDoesNotFitAbove() {
        val offset = place(x = 206, top = 60)

        assertEquals(60 + 32 + 4, offset.y)
    }

    @Test
    fun rightToLeftPlacesItTheSame() {
        // Window coordinates are physical
        val offset = place(x = 268, layoutDirection = LayoutDirection.Rtl)

        assertEquals(76, offset.x)
    }
}
