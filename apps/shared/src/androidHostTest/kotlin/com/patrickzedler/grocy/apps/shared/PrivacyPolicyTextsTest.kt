package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The privacy policy's texts (`privacy/`, shown by patrickzedler.com) must not drift apart. */
class PrivacyPolicyTextsTest {

    // Gradle runs host tests in the module directory
    private val english = File("../../privacy/en.md").readLines()
    private val german = File("../../privacy/de.md").readLines()

    @Test
    fun bothLanguagesHaveTheSameStructure() {
        val structure = structureOf(english)

        assertTrue("##" in structure)
        assertEquals(structure, structureOf(german))
    }

    @Test
    fun onlyTheGermanTextNamesItsLanguage() {
        // English is the website's default
        assertTrue(english.none { it.startsWith("language:") })
        assertTrue("language: de" in german)
    }

    @Test
    fun bothLanguagesNameTheIdentifierMlKitSends() {
        // Google Play's data safety form declares it, the policy has to match
        assertTrue("an identifier of this installation" in textOf(english))
        assertTrue("einer Kennung dieser Installation" in textOf(german))
    }

    /** The text without its line breaks. */
    private fun textOf(lines: List<String>): String = lines.joinToString(" ") { it.trim() }

    /** The levels of the headings and the bullets between them. */
    private fun structureOf(lines: List<String>): List<String> =
        lines.map { it.substringBefore(' ') }.filter { it == "-" || it.startsWith("##") }
}
