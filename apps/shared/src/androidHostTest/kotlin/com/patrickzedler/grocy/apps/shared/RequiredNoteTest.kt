package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The note on required fields is the first item of a form's list and appears once a required
 * field is shown; its form keeps it in view only when it knows the list's state.
 */
class RequiredNoteTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    private val forms by lazy {
        listOf("apps", "core", "feature")
            .flatMap { File(root, it).walk().filter { file -> file.isSource() }.toList() }
            .filter { NOTE_ITEM in it.readText() }
    }

    @Test
    fun everyFormWithTheNoteGivesItsListToItsFocus() {
        val without = forms
            .filterNot { LIST_FOCUS.containsMatchIn(it.readText()) }
            .map { it.relativeTo(root).path }

        assertEquals(emptyList(), without)
    }

    @Test
    fun theSourcesHaveFormsWithTheNote() {
        assertTrue(forms.size >= FORMS_WITH_NOTE)
    }

    @Test
    fun aFocusWithoutTheListIsFound() {
        assertTrue(!LIST_FOCUS.containsMatchIn("rememberFormFocus(saveLabel = null) {"))
        assertTrue(LIST_FOCUS.containsMatchIn("rememberFormFocus(listState, saveLabel = x) {"))
    }

    // Without tests, whose examples break the rules on purpose
    private fun File.isSource(): Boolean = extension == "kt" &&
        "/build/" !in invariantSeparatorsPath && "Test/" !in invariantSeparatorsPath

    private companion object {
        const val NOTE_ITEM = "requiredFieldsNote(formFocus)"
        const val FORMS_WITH_NOTE = 6
        val LIST_FOCUS = Regex("""rememberFormFocus\(\s*listState\b""")
    }
}
