package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** A dialog has at most two buttons, tapping outside cancels it (`docs/design.md`). */
class DialogButtonsTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    @Test
    fun noDialogHasMoreThanTwoButtons() {
        val sources = listOf("apps", "core", "feature")
            .flatMap { File(root, it).walk().filter { file -> file.isSource() }.toList() }

        val crowded = sources.flatMap { file ->
            val text = file.readText()
            DIALOG.findAll(text)
                .filter { buttonCount(arguments(text, it.range.last)) > 2 }
                .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
        }

        assertEquals(emptyList(), crowded)
    }

    @Test
    fun aCancelBesideTwoActionsCounts() {
        val call = """
            ScrollableAlertDialogContent(
                confirmButton = { TextButton(onClick = save) { Text("Save") } },
                dismissButton = { TextButton(onClick = discard) { Text("Discard") } },
                extraButton = { TextButton(onClick = cancel) { Text("Cancel") } },
            ) {
                TextButton(onClick = {}) { Text("In the content") }
            }
        """.trimIndent()

        val count = buttonCount(arguments(call, call.indexOf('(')))

        assertEquals(3, count)
    }

    @Test
    fun anIconButtonIsNoAction() {
        val call = """
            TimePickerDialog(
                confirmButton = { TextButton(onClick = pick) { Text("OK") } },
                dismissButton = { TextButton(onClick = cancel) { Text("Cancel") } },
                modeToggleButton = { IconButton(onClick = toggle) { Icon(keyboard) } },
            )
        """.trimIndent()

        val count = buttonCount(arguments(call, call.indexOf('(')))

        assertEquals(2, count)
    }

    // The buttons are arguments, the content is the trailing lambda after them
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

    private fun buttonCount(arguments: String): Int = BUTTON.findAll(arguments).count()

    private fun line(text: String, index: Int): Int = text.take(index).count { it == '\n' } + 1

    private fun File.isSource(): Boolean =
        extension == "kt" && "/build/" !in invariantSeparatorsPath && name != THIS_FILE

    private companion object {
        const val THIS_FILE = "DialogButtonsTest.kt"

        // Calls of a dialog; the match ends at the opening parenthesis
        val DIALOG = Regex("""(?<![\w.])(ScrollableAlertDialogContent|DatePickerDialog|""" +
            """TimePickerDialog|VibrantTimePickerDialog|AlertDialog)\(""")

        // An icon button is no choice of action, e.g. the time picker's switch to the keyboard
        val BUTTON = Regex("""(?<![\w.])(?!\w*IconButton\()\w*Button\(""")
    }
}
