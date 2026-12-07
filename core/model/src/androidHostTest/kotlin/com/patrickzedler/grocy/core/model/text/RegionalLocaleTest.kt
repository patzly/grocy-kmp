package com.patrickzedler.grocy.core.model.text

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RegionalLocaleTest {

    @Test
    fun anAppLanguageWithoutRegionTakesTheDevicesRegion() {
        val locale = regionalLocale(Locale.forLanguageTag("en"), Locale.forLanguageTag("de-DE"))

        assertEquals("en-DE", locale.toLanguageTag())
    }

    @Test
    fun theRegionOfTheAppLanguageWins() {
        val locale = regionalLocale(Locale.forLanguageTag("pt-BR"), Locale.forLanguageTag("de-DE"))

        assertEquals("pt-BR", locale.toLanguageTag())
    }

    @Test
    fun theFirstDayOfTheWeekOfTheRegionalPreferencesIsKept() {
        val locale = regionalLocale(
            Locale.forLanguageTag("en"),
            Locale.forLanguageTag("en-US-u-fw-mon-mu-celsius"),
        )

        assertEquals("en-US-u-fw-mon", locale.toLanguageTag())
    }

    @Test
    fun aDeviceWithoutRegionLeavesTheAppLanguage() {
        val locale = regionalLocale(Locale.forLanguageTag("fr"), Locale.forLanguageTag("de"))

        assertEquals("fr", locale.toLanguageTag())
    }

    @Test
    fun scriptsOfTheAppLanguageStay() {
        val locale = regionalLocale(
            Locale.forLanguageTag("zh-Hans"),
            Locale.forLanguageTag("zh-Hans-SG"),
        )

        assertEquals("zh-Hans-SG", locale.toLanguageTag())
    }

    @Test
    fun thePreferredFirstDayOfTheWeekCountsFromSunday() {
        assertEquals(1, preferredFirstDayOfWeek(Locale.forLanguageTag("en-US-u-fw-mon")))
        assertEquals(0, preferredFirstDayOfWeek(Locale.forLanguageTag("de-DE-u-fw-sun")))
        assertEquals(6, preferredFirstDayOfWeek(Locale.forLanguageTag("ar-EG-u-fw-sat")))
    }

    @Test
    fun withoutPreferenceTheRegionDecidesTheFirstDayOfTheWeek() {
        assertNull(preferredFirstDayOfWeek(Locale.forLanguageTag("en-US")))
    }
}
