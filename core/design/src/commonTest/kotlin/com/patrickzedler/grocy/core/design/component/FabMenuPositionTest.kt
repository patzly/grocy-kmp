package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import kotlin.test.Test
import kotlin.test.assertEquals

class FabMenuPositionTest {

    // A FAB at the right of the toolbar, a menu wider than it
    private val fab = IntRect(left = 800, top = 2000, right = 940, bottom = 2140)
    private val menu = IntSize(width = 400, height = 600)

    private fun position(
        anchor: IntRect = fab,
        windowWidth: Int = 1080,
        isRtl: Boolean = false,
    ) = fabMenuPosition(
        anchor = anchor,
        windowWidth = windowWidth,
        menu = menu,
        isRtl = isRtl,
        distance = 20,
        endInset = 10,
        sideMargin = 30,
        topMargin = 120,
    )

    @Test
    fun itsItemsEndWithTheFabRightAboveIt() {
        assertEquals(IntOffset(550, 1380), position())
    }

    @Test
    fun rightToLeftItsItemsEndAtTheFabsLeftEdge() {
        // Mirrored, the FAB is at the left of the toolbar
        val left = IntRect(left = 140, top = 2000, right = 280, bottom = 2140)

        assertEquals(130, position(anchor = left, isRtl = true).x)
    }

    @Test
    fun itStaysInsideTheSidesOfTheWindow() {
        assertEquals(30, position(anchor = IntRect(100, 2000, 240, 2140)).x)
        assertEquals(650, position(anchor = IntRect(950, 2000, 1090, 2140)).x)
    }

    @Test
    fun aMenuTooHighStaysBelowTheTopMargin() {
        assertEquals(120, position(anchor = IntRect(800, 300, 940, 440)).y)
    }

    @Test
    fun aWindowNarrowerThanTheMenuCentersIt() {
        assertEquals(-10, position(windowWidth = 380).x)
    }
}
