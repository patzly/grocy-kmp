package com.patrickzedler.grocy.core.design.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RequiredFieldsTest {

    @Test
    fun theAsteriskFollowsTheLabel() {
        assertEquals("Name *", requiredLabel("Name"))
    }

    @Test
    fun theNoteShowsOnlyWhileARequiredFieldIsShown() {
        val form = FormFocus(onSubmit = { true })
        assertFalse(form.hasRequiredFields)

        form.requiredFieldCount++
        form.requiredFieldCount++
        assertTrue(form.hasRequiredFields)

        // One of them hides, the other one still needs the note
        form.requiredFieldCount--
        assertTrue(form.hasRequiredFields)
        form.requiredFieldCount--
        assertFalse(form.hasRequiredFields)
    }
}
