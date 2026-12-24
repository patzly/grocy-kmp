package com.patrickzedler.grocy.core.forms

import com.patrickzedler.grocy.core.forms.FieldEndPart.ACTION
import com.patrickzedler.grocy.core.forms.FieldEndPart.BUTTON
import com.patrickzedler.grocy.core.forms.FieldEndPart.HELP
import com.patrickzedler.grocy.core.forms.FieldEndPart.STEPPER
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FieldEndTest {

    private fun end(help: Boolean, action: Boolean, button: Boolean, fieldButton: Boolean) =
        fieldEndOf(
            hasHelp = help,
            hasAction = action,
            hasButton = button,
            isFieldButton = fieldButton,
        )

    @Test
    fun helpComesBeforeTheFieldsOwnActions() {
        val end = end(help = true, action = true, button = true, fieldButton = false)

        assertEquals(listOf(HELP, ACTION, BUTTON), end.parts)
    }

    @Test
    fun anInputFieldKeepsNoPartAwayFromAButton() {
        val end = end(help = true, action = true, button = false, fieldButton = false)

        assertNull(end.measured)
        assertFalse(end.actionOpensField)
    }

    @Test
    fun dateFieldWithHelpKeepsItsClickAwayFromTheHelp() {
        // The calendar icon after the help then opens the picker itself
        val end = end(help = true, action = true, button = true, fieldButton = true)

        assertEquals(HELP, end.measured)
        assertTrue(end.actionOpensField)
    }

    @Test
    fun dateFieldWithoutHelpKeepsItsClickAwayFromTheScanButtonOnly() {
        val end = end(help = false, action = true, button = true, fieldButton = true)

        assertEquals(BUTTON, end.measured)
        assertFalse(end.actionOpensField)
    }

    @Test
    fun dateFieldWithOnlyItsIconCoversAllOfIt() {
        val end = end(help = false, action = true, button = false, fieldButton = true)

        assertEquals(listOf(ACTION), end.parts)
        assertNull(end.measured)
    }

    @Test
    fun theStepperComesLastAfterTheFieldsOwnActions() {
        val end = fieldEndOf(
            hasHelp = true,
            hasAction = true,
            hasButton = false,
            isFieldButton = false,
            hasStepper = true,
        )

        assertEquals(listOf(HELP, ACTION, STEPPER), end.parts)
        assertNull(end.measured)
    }

    @Test
    fun aFieldWithoutStepperHasNone() {
        val end = end(help = false, action = false, button = false, fieldButton = false)

        assertEquals(emptyList(), end.parts)
    }
}
