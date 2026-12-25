package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Kotlin sources and Gradle scripts keep lines of at most 100 characters (`.editorconfig`,
 * `AGENTS.md`); imports and the package line can't be wrapped and don't count, like ktlint's.
 */
class LineLengthTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..").canonicalFile

    private val sources by lazy {
        root.walk()
            .onEnter { it.name !in SKIPPED_DIRECTORIES }
            .filter { it.isFile && it.extension in EXTENSIONS }
            .toList()
    }

    @Test
    fun noLineIsLongerThan100Characters() {
        val long = sources.flatMap { file ->
            longLines(file.readText()).map { "${file.relativeTo(root).path}:$it" }
        }

        assertEquals(emptyList(), long)
    }

    @Test
    fun theSourcesAreFound() {
        // Far fewer than there are, so a wrong root shows
        assertTrue(sources.size >= SOURCE_FILES)
        assertTrue(sources.any { it.name == "settings.gradle.kts" })
    }

    @Test
    fun aLongLineIsFound() {
        val text = "val a = 1\n" + "x".repeat(101) + "\n" + "y".repeat(100)

        assertEquals(listOf(2), longLines(text))
    }

    @Test
    fun longImportsAreLeftOut() {
        val text = "package a\n\nimport " + "b".repeat(100) + "\n"

        assertEquals(emptyList(), longLines(text))
    }

    /** The numbers of the lines of [text] longer than the limit, imports and package left out. */
    private fun longLines(text: String): List<Int> =
        text.lines().mapIndexedNotNull { index, line ->
            val wraps = !line.startsWith("import ") && !line.startsWith("package ")
            (index + 1).takeIf { wraps && line.length > MAX_LENGTH }
        }

    private companion object {
        const val MAX_LENGTH = 100
        const val SOURCE_FILES = 500
        val EXTENSIONS = setOf("kt", "kts")

        // Generated and downloaded files, and the IDE's and Gradle's own
        val SKIPPED_DIRECTORIES = setOf(
            "build", ".gradle", ".kotlin", ".git", ".idea", "kotlin-js-store", "node_modules",
        )
    }
}
