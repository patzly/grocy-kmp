package com.patrickzedler.grocy.feature.masterdata.impl.objects

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import kotlin.test.Test
import kotlin.test.assertEquals

class ChoreFormStateTest {

    @Test
    fun trackingOnlyDatesTakesTheTimeOffTheStartDate() {
        val form = ChoreFormState(ChoreValues(startDate = "2026-12-15 14:30:00"))

        form.changeTrackDateOnly(true)

        assertEquals("2026-12-15", form.startDate.text.toString())
    }

    @Test
    fun trackingTimesAgainGivesTheTimeBack() {
        val form = ChoreFormState(ChoreValues(startDate = "2026-12-15 14:30:00"))
        form.changeTrackDateOnly(true)
        form.startDate.setTextAndPlaceCursorAtEnd("2026-12-20")

        form.changeTrackDateOnly(false)

        assertEquals("2026-12-20 14:30:00", form.startDate.text.toString())
    }

    @Test
    fun aChoreTrackingOnlyDatesOpensWithoutTheTimeAndSavesItUnchanged() {
        val initial = ChoreValues(startDate = "2026-12-15 08:00:00", trackDateOnly = true)

        val form = ChoreFormState(initial)

        assertEquals("2026-12-15", form.startDate.text.toString())
        assertEquals(initial, form.values())
    }

    @Test
    fun anInvalidStartDateStaysAsTyped() {
        val form = ChoreFormState(ChoreValues(startDate = "2026-13-45 14:30"))

        form.changeTrackDateOnly(true)

        assertEquals("2026-13-45 14:30", form.startDate.text.toString())
    }
}
