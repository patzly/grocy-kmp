package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** Everything clickable shows hover, press and focus (`docs/ui.md`). */
class ClickableIndicationTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    @Test
    fun nothingClickableHidesItsIndication() {
        val sources = listOf("apps", "core", "feature")
            .flatMap { File(root, it).walk().filter { file -> file.isSource() }.toList() }

        val hiding = sources.filter { "indication = null" in it.readText() }
            .map { it.relativeTo(root).path }

        assertEquals(emptyList(), hiding)
    }

    private fun File.isSource(): Boolean =
        extension == "kt" && "/build/" !in invariantSeparatorsPath && name != THIS_FILE

    private companion object {
        const val THIS_FILE = "ClickableIndicationTest.kt"
    }
}
