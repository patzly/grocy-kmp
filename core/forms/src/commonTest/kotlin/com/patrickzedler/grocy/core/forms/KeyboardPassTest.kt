package com.patrickzedler.grocy.core.forms

import com.patrickzedler.grocy.core.design.component.DropdownOption
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KeyboardPassTest {
    private val units = listOf(DropdownOption(1, "Piece"), DropdownOption(2, "Pack"))

    @Test
    fun theFieldsArePassedOnlyWhileTheKeyboardsActionMovesTheFocus() {
        val pass = KeyboardPass()
        var passingWhileMoving = false

        pass.pass { passingWhileMoving = pass.isPassing }

        assertTrue(passingWhileMoving)
        // Tab and taps afterwards reach the fields again
        assertFalse(pass.isPassing)
    }

    @Test
    fun aFailedMoveStillLetsTheFieldsTakeTheFocusAgain() {
        val pass = KeyboardPass()

        assertFailsWith<IllegalStateException> { pass.pass { error("moved nowhere") } }

        assertFalse(pass.isPassing)
    }

    @Test
    fun aChosenUnitIsPassed() {
        assertTrue(isChoiceMade(2, units, isUnmatched = false, hasError = false))
    }

    @Test
    fun aMissingOrUnofferedUnitTakesTheFocus() {
        assertFalse(isChoiceMade(null, units, isUnmatched = false, hasError = false))
        // E.g. a unit of the product before, the field shows no name for it
        assertFalse(isChoiceMade(3, units, isUnmatched = false, hasError = false))
    }

    @Test
    fun aUnitWithAnErrorOrUnmatchedTextTakesTheFocus() {
        assertFalse(isChoiceMade(1, units, isUnmatched = true, hasError = false))
        assertFalse(isChoiceMade(1, units, isUnmatched = false, hasError = true))
    }
}
