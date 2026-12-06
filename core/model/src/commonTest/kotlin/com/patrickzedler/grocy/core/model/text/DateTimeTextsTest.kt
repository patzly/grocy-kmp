package com.patrickzedler.grocy.core.model.text

import kotlin.test.Test
import kotlin.test.assertEquals

class DateTimeTextsTest {

    private val today = epochDayOf("2025-12-05")!!
    private val day = formatDate(today)

    @Test
    fun aTimestampShowsItsDateAndTimeOfDay() {
        assertEquals("$day 08:05", dateTimeText("2025-12-05 08:05:00"))
    }

    @Test
    fun aDateAloneHasNoTime() {
        assertEquals(day, dateTimeText("2025-12-05"))
    }

    @Test
    fun aChoreThatTracksOnlyDatesShowsNoTime() {
        assertEquals(day, dateTimeText("2025-12-05 08:05:00", dateOnly = true))
    }

    @Test
    fun whatIsNoDateStaysAsItIs() {
        assertEquals("soon", dateTimeText("soon"))
        assertEquals("soon", relativeDateTimeLabel("soon", today))
    }
}
