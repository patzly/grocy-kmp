package com.patrickzedler.grocy.core.forms

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PickerHapticsTest {

    private val calendar = DatePickerSnapshot(
        isInput = false,
        selection = listOf(1L),
        displayedMonth = 0L,
    )
    private val dial =
        TimePickerSnapshot(isInput = false, hour = 9, minute = 30, selectsHour = true)

    @Test
    fun aChosenDayConfirms() {
        val after = calendar.copy(selection = listOf(2L))

        assertEquals(HapticFeedbackType.Confirm, datePickerHaptic(calendar, after))
    }

    @Test
    fun anotherMonthTicks() {
        val after = calendar.copy(displayedMonth = 31L)

        assertEquals(HapticFeedbackType.SegmentTick, datePickerHaptic(calendar, after))
    }

    @Test
    fun switchingToTheInputConfirms() {
        val after = calendar.copy(isInput = true)

        assertEquals(HapticFeedbackType.Confirm, datePickerHaptic(calendar, after))
    }

    @Test
    fun aTypedDateIsSilent() {
        val input = calendar.copy(isInput = true)

        assertNull(datePickerHaptic(input, input.copy(selection = listOf(2L))))
    }

    @Test
    fun theDialTicksForEveryMinute() {
        val after = dial.copy(minute = 31)

        assertEquals(HapticFeedbackType.SegmentFrequentTick, timePickerHaptic(dial, after))
    }

    @Test
    fun choosingTheMinuteConfirms() {
        val after = dial.copy(selectsHour = false)

        assertEquals(HapticFeedbackType.Confirm, timePickerHaptic(dial, after))
    }

    @Test
    fun switchingToPmConfirms() {
        val after = dial.copy(hour = 21)

        assertEquals(HapticFeedbackType.Confirm, timePickerHaptic(dial, after))
    }

    @Test
    fun aTypedTimeIsSilent() {
        val input = dial.copy(isInput = true)

        assertNull(timePickerHaptic(input, input.copy(minute = 45)))
    }
}
