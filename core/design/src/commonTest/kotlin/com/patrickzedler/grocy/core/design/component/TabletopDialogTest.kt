package com.patrickzedler.grocy.core.design.component

import kotlin.test.Test
import kotlin.test.assertEquals

class TabletopDialogTest {

    @Test
    fun withoutAHingeTheDialogStaysCentered() {
        assertEquals(0f, tabletopDialogTop(null, windowTop = 40f, height = 900f, 16f, 240f))
    }

    @Test
    fun inTabletopPostureTheDialogStartsBelowTheFold() {
        val top = tabletopDialogTop(
            hingeBottom = 520f,
            windowTop = 40f,
            height = 960f,
            spacing = 16f,
            minHeight = 240f,
        )

        assertEquals(496f, top)
    }

    @Test
    fun aLowerHalfTooSmallForADialogKeepsItCentered() {
        val top = tabletopDialogTop(
            hingeBottom = 900f,
            windowTop = 40f,
            height = 960f,
            spacing = 16f,
            minHeight = 240f,
        )

        assertEquals(0f, top)
    }
}
