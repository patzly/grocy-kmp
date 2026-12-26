package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Everything clickable shows hover, press and focus (`docs/ui.md`). */
class ClickableIndicationTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    private val sources by lazy {
        listOf("apps", "core", "feature")
            .flatMap { File(root, it).walk().filter { file -> file.isSource() }.toList() }
    }

    @Test
    fun nothingClickableHidesItsIndication() {
        val hiding = sources.flatMap { file ->
            val text = file.readText()
            hiddenIndications(text).map { "${file.relativeTo(root).path}:${line(text, it)}" }
        }

        assertEquals(emptyList(), hiding)
    }

    @Test
    fun anIndicationDrawnAroundTheClickIsNoHiddenOne() {
        val hidden = "Modifier.clickable(interactionSource = source, indication = null) {}"
        val drawnAround = """
            Box(Modifier.indication(source, ripple())) {
                Box(Modifier.clickable(interactionSource = source, indication = null) {})
            }
        """

        assertEquals(1, hiddenIndications(hidden).size)
        assertEquals(emptyList(), hiddenIndications(drawnAround))
    }

    /**
     * Where a click shows no indication; one drawn around it with the same interactions, e.g.
     * over a whole field whose click leaves out its buttons, shows it.
     */
    private fun hiddenIndications(text: String): List<Int> =
        Regex("""indication = null""").findAll(text)
            .filter { match ->
                val chain = text.substring(0, match.range.first).lines().takeLast(CHAIN_LINES * 2)
                chain.none { ".indication(" in it }
            }
            .map { it.range.first }
            .toList()

    @Test
    fun shapedRipplesStayInsideTheirShape() {
        // Material's ripple fills its bounds; focusRingShape only shapes an inset focus ring
        val unclipped = sources.flatMap { file ->
            val text = file.readText()
            unclippedRipples(text).map { "${file.relativeTo(root).path}:${line(text, it)}" }
        }
        val shaped = sources.sumOf { SHAPED_RIPPLE.findAll(it.readText()).count() }

        assertTrue(shaped >= 2)
        assertEquals(emptyList(), unclipped)
    }

    @Test
    fun anUnclippedRippleIsFound() {
        val unclipped = """
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(indication = ripple(focusRingShape = shape)) {},
            )
        """
        val clipped = """
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .padding(end = 48.dp)
                    .clickable(indication = ripple(focusRingShape = shape)) {},
            )
        """
        val focusOnly = """
            Modifier.indication(
                interactionSource = interactionSource,
                indication = ripple(focusRingShape = CircleShape),
            )
        """

        assertEquals(1, unclippedRipples(unclipped).size)
        assertEquals(emptyList(), unclippedRipples(clipped))
        assertEquals(emptyList(), unclippedRipples(focusOnly))
    }

    /**
     * Where a click's ripple has a shape but no clip to it in the lines before the click; one
     * drawing only the focus ring in an `indication` needs none.
     */
    private fun unclippedRipples(text: String): List<Int> = SHAPED_RIPPLE.findAll(text)
        .filter { ripple ->
            val before = text.substring(0, ripple.range.first)
            val click = CLICK.findAll(before).lastOrNull() ?: return@filter false
            val focusOnly = before.lastIndexOf(".indication(") > click.range.first
            val chain = before.substring(0, click.range.first).lines().takeLast(CHAIN_LINES)
            val shape = ripple.groupValues[1]
            !focusOnly && chain.none { ".clip($shape)" in it }
        }
        .map { it.range.first }
        .toList()

    private fun line(text: String, index: Int): Int =
        text.substring(0, index).count { it == '\n' } + 1

    private fun File.isSource(): Boolean =
        extension == "kt" && "/build/" !in invariantSeparatorsPath && name != THIS_FILE

    private companion object {
        const val THIS_FILE = "ClickableIndicationTest.kt"

        // The shape is the group: a name, a property or a call without arguments
        val SHAPED_RIPPLE = Regex("""ripple\(\s*focusRingShape = ([\w.]+)""")

        val CLICK = Regex("""\.(clickable|combinedClickable|selectable|toggleable)\(""")

        // A modifier chain's lines before its click
        const val CHAIN_LINES = 12
    }
}
