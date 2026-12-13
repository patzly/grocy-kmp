package com.patrickzedler.grocy.feature.masterdata.impl.objects

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PluralTestTest {

    private val pack = SimpleObjectValues(
        name = "Paczka",
        namePlural = "Paczki",
        pluralForms = "Paczki\nPaczek\nPaczki",
    )

    @Test
    fun eachAmountGetsThePolishFormOfItsRule() {
        val forms = listOf("1", "2", "5", "22", "1,5").map { pluralTestResult(pack, it, "pl") }

        assertEquals(listOf("Paczka", "Paczki", "Paczek", "Paczki", "Paczki"), forms)
    }

    @Test
    fun aMissingFormFallsBackToThePluralName() {
        val values = pack.copy(pluralForms = "")

        assertEquals("Paczki", pluralTestResult(values, "5", "pl"))
    }

    @Test
    fun nothingShowsWithoutANameOrANumber() {
        assertNull(pluralTestResult(pack.copy(name = " "), "2", "pl"))
        assertNull(pluralTestResult(pack, "", "pl"))
        assertNull(pluralTestResult(pack, "two", "pl"))
    }

    @Test
    fun aCalculationIsTestedByItsResult() {
        assertEquals("Paczek", pluralTestResult(pack, "2+3", "pl"))
    }
}
