package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.unit.IntRect
import kotlin.test.Test
import kotlin.test.assertEquals

class FieldMenuMaxHeightTest {

    private fun height(fieldTop: Float, fieldBottom: Float, visibleBottom: Int) =
        fieldMenuMaxHeight(
            fieldTop = fieldTop,
            fieldBottom = fieldBottom,
            visible = IntRect(0, 100, 1000, visibleBottom),
            margin = 10f,
            minHeight = 300f,
            maxHeight = 800f,
        )

    @Test
    fun withoutKeyboardTheMenuTakesItsFullHeightBelow() {
        assertEquals(800f, height(fieldTop = 200f, fieldBottom = 300f, visibleBottom = 2400))
    }

    @Test
    fun theKeyboardShortensTheMenuBelowTheField() {
        assertEquals(390f, height(fieldTop = 200f, fieldBottom = 300f, visibleBottom = 700))
    }

    @Test
    fun tooLittleRoomAboveTheKeyboardMovesTheMenuAboveTheField() {
        assertEquals(690f, height(fieldTop = 800f, fieldBottom = 900f, visibleBottom = 1100))
    }

    @Test
    fun aLittleRoomBelowStaysWhereThereIsLessAbove() {
        assertEquals(190f, height(fieldTop = 150f, fieldBottom = 250f, visibleBottom = 450))
    }

    @Test
    fun noRoomAtAllGivesNoNegativeHeight() {
        assertEquals(0f, height(fieldTop = 100f, fieldBottom = 700f, visibleBottom = 700))
    }
}
