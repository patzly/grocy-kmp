package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every filter chip morphs its shape like Material's expressive chips (`docs/ui.md`), and no
 * assist or suggestion chip is left.
 */
class ChipShapesTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    @Test
    fun everyFilterChipHasTheExpressiveShapes() {
        val plain = sources().flatMap { file ->
            val text = file.readText()
            CHIP.findAll(text)
                .filterNot { SHAPES in arguments(text, it.range.last) }
                .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
        }

        assertEquals(emptyList(), plain)
    }

    @Test
    fun theSourcesHaveFilterChips() {
        val chips = File(root, "core/forms").walk()
            .filter { it.isSource() }
            .sumOf { CHIP.findAll(it.readText()).count() }

        assertTrue(chips > 0)
    }

    @Test
    fun noAssistOrSuggestionChipIsLeft() {
        val chips = sources().flatMap { file ->
            val text = file.readText()
            RETIRED_CHIP.findAll(text)
                .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
        }

        assertEquals(emptyList(), chips)
    }

    @Test
    fun clearFilterIsMaterialsOutlinedButtonUnchanged() {
        val text = File(root, FILTER_CHIPS).readText()
        val open = text.indexOf("OutlinedButton(", text.indexOf("fun ClearFilterButton("))
        val arguments = arguments(text, open + "OutlinedButton".length)

        val shapes = text.substringAfter("fun clearFilterButtonShapes(").substringBefore("\n}\n")

        // Square, as the migration asks of buttons that replace assist chips
        assertTrue("shapes = clearFilterButtonShapes(" in arguments)
        assertTrue("shape = ButtonDefaults.squareShape" in shapes)
        assertTrue("colors =" !in arguments && "border =" !in arguments)
        assertTrue("elevation =" !in arguments)
    }

    @Test
    fun filterChipsKeepMaterialsExpressiveColors() {
        val colored = sources().flatMap { file ->
            val text = file.readText()
            CHIP.findAll(text)
                .filter { "colors =" in arguments(text, it.range.last) }
                .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
        }

        assertEquals(emptyList(), colored)
    }

    @Test
    fun theThemeKeepsMaterialsShapes() {
        // Own theme shapes change the chips': a medium of 16 dp rounds a 32 dp chip fully
        val own = sources().flatMap { file ->
            val text = file.readText()
            THEME_SHAPES.findAll(text)
                .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
        }

        assertEquals(emptyList(), own)
    }

    @Test
    fun ownThemeShapesAreFound() {
        assertTrue(THEME_SHAPES.containsMatchIn("val shapes = Shapes(medium = shape)"))
        assertTrue(THEME_SHAPES.containsMatchIn("MaterialExpressiveTheme(shapes = shapes)"))
        assertTrue(!THEME_SHAPES.containsMatchIn("ChipShapes(shape, selected, pressed)"))
    }

    @Test
    fun aRetiredChipIsFound() {
        assertTrue(RETIRED_CHIP.containsMatchIn("ElevatedAssistChip(onClick = {})"))
        assertTrue(RETIRED_CHIP.containsMatchIn("SuggestionChip(onClick = {})"))
        assertTrue(!RETIRED_CHIP.containsMatchIn("FilterChip(selected = true)"))
    }

    @Test
    fun aChipWithoutShapesIsFound() {
        val call = """
            FilterChip(
                selected = selected,
                onClick = { onSelectedChange(!selected) },
                label = { Text(label) },
            )
        """.trimIndent()

        val arguments = arguments(call, call.indexOf('('))

        assertTrue(SHAPES !in arguments)
    }

    private fun arguments(text: String, open: Int): String {
        var depth = 0
        for (index in open until text.length) {
            when (text[index]) {
                '(' -> depth++
                ')' -> if (--depth == 0) return text.substring(open, index)
            }
        }
        return text.substring(open)
    }

    private fun sources(): List<File> = listOf("apps", "core", "feature")
        .flatMap { File(root, it).walk().filter { file -> file.isSource() }.toList() }

    private fun line(text: String, index: Int): Int = text.take(index).count { it == '\n' } + 1

    private fun File.isSource(): Boolean =
        extension == "kt" && "/build/" !in invariantSeparatorsPath && name != THIS_FILE

    private companion object {
        const val THIS_FILE = "ChipShapesTest.kt"
        const val FILTER_CHIPS =
            "core/forms/src/commonMain/kotlin/com/patrickzedler/grocy/core/forms/FilterChips.kt"

        // Calls of Material's filter chip; the match ends at the opening parenthesis
        val CHIP = Regex("""(?<![\w.])(Elevated)?FilterChip\(""")

        const val SHAPES = "shapes = filterChipShapes()"

        // The expressive migration replaces assist and suggestion chips with buttons
        val THEME_SHAPES = Regex("""(?<![\w.])Shapes\(|Theme\([^)]*\bshapes =""")
        val RETIRED_CHIP = Regex("""(?<![\w.])(Elevated)?(Assist|Suggestion)Chip\(""")
    }
}
