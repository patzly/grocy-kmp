package com.patrickzedler.grocy.core.design.component

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FormFocusTest {

    @Test
    fun refusedSubmitLooksForTheInvalidField() {
        val form = FormFocus(onSubmit = { false })

        form.submit()

        assertTrue(form.isSeekingError)
    }

    @Test
    fun sentSubmitLooksForNothing() {
        val form = FormFocus(onSubmit = { true })

        form.submit()

        assertFalse(form.isSeekingError)
    }

    @Test
    fun onlyTheFirstInvalidFieldGetsTheFocus() {
        val form = FormFocus(onSubmit = { false })
        form.submit()

        assertTrue(form.claimError())

        assertFalse(form.claimError())
        assertFalse(form.isSeekingError)
    }

    @Test
    fun submitThatGoesThroughEndsAnEarlierSearch() {
        var isValid = false
        val form = FormFocus(onSubmit = { isValid })
        form.submit()

        isValid = true
        form.submit()

        assertFalse(form.isSeekingError)
    }

    @Test
    fun theNoteComesIntoViewAtTheTopOfTheForm() {
        // Before the list measured the note, and after with the field it pushed down on top
        assertTrue(showsTopForNote(index = 0, offset = 0))
        assertTrue(showsTopForNote(index = 1, offset = 0))
    }

    @Test
    fun theNoteLeavesAScrolledFormWhereItIs() {
        assertFalse(showsTopForNote(index = 0, offset = 24))
        assertFalse(showsTopForNote(index = 1, offset = 24))
        assertFalse(showsTopForNote(index = 3, offset = 0))
    }
}
