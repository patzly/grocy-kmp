package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Material's own button group crashes when its width animates across the point where an item no
 * longer fits (issue 17), `StandardButtonGroup` of `core:design` does not.
 */
class ButtonGroupTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    @Test
    fun onlyTheSafeButtonGroupIsUsed() {
        val sources = listOf("apps/shared", "core", "feature")
            .flatMap { File(root, it).walk().filter { file -> file.isSource() }.toList() }

        val unsafe = sources
            .filter { "import androidx.compose.material3.ButtonGroup\n" in it.readText() }
            .map { it.name }

        assertEquals(listOf("ButtonGroupItems.kt"), unsafe)
    }

    private fun File.isSource(): Boolean =
        extension == "kt" && "/build/" !in invariantSeparatorsPath && name != THIS_FILE

    private companion object {
        const val THIS_FILE = "ButtonGroupTest.kt"
    }
}
