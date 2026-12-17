package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The privacy policy's pages (`privacy/`, published by `privacy.yml`) must not drift apart. */
class PrivacyPolicyPagesTest {

    // Gradle runs host tests in the module directory
    private val english = File("../../privacy/index.html").readText()
    private val german = File("../../privacy/de/index.html").readText()

    @Test
    fun bothLanguagesHaveTheSameSections() {
        assertEquals(sectionsOf(english), sectionsOf(german))
    }

    @Test
    fun everyLinkWithinAPageHasItsTarget() {
        listOf(english, german).forEach { page ->
            val sections = sectionsOf(page).toSet()

            assertEquals(emptySet(), anchorsOf(page) - sections)
        }
    }

    @Test
    fun everyLinkWithinTheSiteStaysUnderTheWorkersPath() {
        listOf(english, german).forEach { page ->
            val paths = Regex("""(?:href|src)="(/[^"]*)"""").findAll(page).map { it.groupValues[1] }

            assertEquals(emptyList(), paths.filterNot { it.startsWith("/privacy/") }.toList())
        }
    }

    @Test
    fun everyPageNamesItsLanguage() {
        assertTrue("""<html lang="en">""" in english)
        assertTrue("""<html lang="de">""" in german)
    }

    private fun sectionsOf(page: String): List<String> =
        Regex("""<section id="([^"]+)"""").findAll(page).map { it.groupValues[1] }.toList()

    private fun anchorsOf(page: String): Set<String> =
        Regex("""href="#([^"]+)"""").findAll(page).map { it.groupValues[1] }.toSet()
}
