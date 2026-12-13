package com.patrickzedler.grocy.core.assistant

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class NameMatchTest {

    private val names = listOf("Milk", "Milk rice", "Bread", "Crème fraîche")

    private fun match(name: String) = matchByName(names, name) { it }

    @Test
    fun theExactNameWinsOverLongerOnes() {
        assertEquals(NameMatch.Found("Milk"), match("milk"))
    }

    @Test
    fun accentsAndCaseDoNotMatter() {
        assertEquals(NameMatch.Found("Crème fraîche"), match("CREME FRAICHE"))
    }

    @Test
    fun theOnlySearchResultIsMeant() {
        assertEquals(NameMatch.Found("Milk rice"), match("rice"))
    }

    @Test
    fun severalSearchResultsAreNamedToAskBack() {
        val names = listOf("Apple juice", "Orange juice")

        assertEquals(
            NameMatch.Several(listOf("Apple juice", "Orange juice")),
            matchByName(names, "juice") { it },
        )
    }

    @Test
    fun nothingMatchesABlankName() {
        assertEquals(NameMatch.None, match("  "))
    }

    @Test
    fun aMissingNameIsReportedWithItsKind() {
        val error = assertFailsWith<AssistantException.NotFound> {
            match("Butter").require("product", "Butter")
        }

        assertEquals("No product called \"Butter\" was found", error.message)
    }
}
