package com.patrickzedler.grocy.core.model.text

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CentsPricesTest {

    private fun typed(
        text: String,
        previous: String = "",
        decimals: Int = 2,
        separator: Char = ',',
    ) = centsPriceText(text, previous, decimals, separator)

    @Test
    fun theLastDigitsAreTheCents() {
        assertEquals("0,85", typed("85"))
        assertEquals("1,19", typed("119"))
        assertEquals("12,50", typed("1250"))
        assertEquals("0.08", typed("8", separator = '.'))
    }

    @Test
    fun digitsComeInFromTheRight() {
        assertEquals("0,85", typed("0,085", previous = "0,08"))
        assertEquals("8,50", typed("0,850", previous = "0,85"))
    }

    @Test
    fun deletingTakesTheLastDigitAway() {
        assertEquals("0,08", typed("0,8", previous = "0,85"))
        // The last digit gone, the field is empty rather than 0,00
        assertEquals("", typed("0,0", previous = "0,08"))
        assertEquals("", typed("0,0", previous = "0,00"))
        assertEquals("", typed("", previous = "0,85"))
    }

    @Test
    fun aZeroTypedIntoTheEmptyFieldIsZero() {
        assertEquals("0,00", typed("0"))
        assertEquals("0,05", typed("0,005", previous = "0,00"))
    }

    @Test
    fun aTypedSeparatorChangesNothing() {
        assertEquals("0,85", typed("0,85,", previous = "0,85"))
        assertEquals("0,15", typed("0,01.5", previous = "0,01."))
    }

    @Test
    fun theDecimalsFollowGrocysSetting() {
        assertEquals("1,250", typed("1250", decimals = 3))
        // Without decimal places there are no cents to type
        assertNull(typed("1250", decimals = 0))
    }

    @Test
    fun calculationsAndOtherTextStayAsTyped() {
        assertNull(typed("0,99*3", previous = "0,99*"))
        assertNull(typed("-1"))
        assertNull(typed("1,19 €"))
    }

    @Test
    fun pricesOfTheAppGetAllTheirPlaces() {
        assertEquals("2,00", centsPriceOf("2", 2, ','))
        assertEquals("1,50", centsPriceOf("1.5", 2, ','))
        assertEquals("0,00", centsPriceOf("0", 2, ','))
        assertNull(centsPriceOf("1,19", 2, ','))
    }

    @Test
    fun pricesOfTheAppThatAreNoPlainPriceStay() {
        assertNull(centsPriceOf("", 2, ','))
        assertNull(centsPriceOf("1,2345", 2, ','))
        assertNull(centsPriceOf("2*3", 2, ','))
        assertNull(centsPriceOf("-2", 2, ','))
        assertNull(centsPriceOf("2", 0, ','))
    }
}
