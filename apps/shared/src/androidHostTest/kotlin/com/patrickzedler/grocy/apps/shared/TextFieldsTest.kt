package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Text fields are Material's Expressive fields of `core:design`: filled on pages, alone or up to 3
 * connected, outlined in dialogs, with Material's spacing (`docs/design.md`).
 */
class TextFieldsTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    private val sources by lazy {
        listOf("apps", "core", "feature")
            .flatMap { File(root, it).walk().filter { file -> file.isSource() }.toList() }
    }

    @Test
    fun onlyTheFormFieldsUseMaterialsFields() {
        val raw = sources
            .filter { it.name != FORM_TEXT_FIELD }
            .flatMap { file ->
                val text = file.readText()
                MATERIAL_FIELD.findAll(text)
                    .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
            }

        assertEquals(emptyList(), raw)
    }

    @Test
    fun pagesHaveMaterialsFilledExpressiveFields() {
        val field = sources.single { it.name == FORM_TEXT_FIELD }.readText()

        assertTrue("TextField(" in field)
        assertTrue("SecureTextField(" in field)
        // Material's Expressive tonal colors, only filled with surfaceContainerHighest
        assertTrue("val tonal = TextFieldDefaults.tonalColors()" in field)
        assertTrue("val fill = MaterialTheme.colorScheme.surfaceContainerHighest" in field)
        assertEquals(2, occurrences(field, "colors = FormTextFieldDefaults.filledColors()"))
        assertTrue("TextFieldDefaults.roundedShape" in field)
        // The label inside: filled, secure and outlined
        assertEquals(3, occurrences(field, "TextFieldLabelPosition.Inside()"))
    }

    @Test
    fun dialogsHaveOutlinedFieldsWithAThinOutline() {
        val field = sources.single { it.name == FORM_TEXT_FIELD }.readText()
        val dialog = sources.single { it.name == "ScrollableAlertDialog.kt" }.readText()

        assertTrue("LocalFormFieldStyle provides FormFieldStyle.Outlined" in dialog)
        assertTrue("LocalFieldConnection provides null" in dialog)
        assertEquals(2, occurrences(field, "OutlinedTextFieldDefaults.tonalColors()"))
        assertTrue("OutlinedTextFieldDefaults.roundedShape" in field)
        // Expressive's dialogs keep the outline 1 dp with the focus
        assertTrue(
            "focusedBorderThickness = OutlinedTextFieldDefaults.UnfocusedBorderThickness" in field,
        )
        assertTrue("OutlinedTextFieldDefaults.FocusedBorderThickness" !in field)
    }

    @Test
    fun onlyTheLastOfConnectedFieldsHasAHint() {
        // Only the last line keeps a hint line; a row's first field stacks above its second
        val broken = sources.flatMap { file ->
            val text = file.readText()
            CONNECTED.findAll(text).flatMap { call ->
                val parts = arguments(text, call.range.last).filterNot { it.startsWith("key =") }
                val above = parts.dropLast(1) +
                    listOfNotNull(parts.lastOrNull()?.takeIf { it.startsWith("fieldRow(") })
                        .flatMap { arguments(it, it.indexOf('(')).take(1) }
                above.filter { HINT.containsMatchIn(it) }
                    .map { "${file.relativeTo(root).path}:${line(text, call.range.first)}" }
            }
        }

        assertEquals(emptyList(), broken)
    }

    @Test
    fun aHintAboveTheLastConnectedFieldIsFound() {
        val call = """
            connectedFields(
                fieldItem { TextItem(state = a, hint = "Hint") },
                fieldItem { TextItem(state = b) },
            )
        """.trimIndent()
        val row = """
            connectedFields(
                fieldItem { TextItem(state = a) },
                fieldRow(
                    fieldItem { TextItem(state = b, hint = "Hint") },
                    fieldItem { TextItem(state = c) },
                ),
            )
        """.trimIndent()

        assertTrue(HINT.containsMatchIn(arguments(call, call.indexOf('(')).first()))
        val last = arguments(row, row.indexOf('(')).last()
        assertTrue(HINT.containsMatchIn(arguments(last, last.indexOf('(')).first()))
    }

    @Test
    fun formsConnectFieldsThatBelongTogether() {
        val count = sources.sumOf { CONNECTED.findAll(it.readText()).count() }

        assertTrue(count >= CONNECTED_PLACES)
    }

    @Test
    fun fieldsKeepMaterialsSpacingBelowThem() {
        val field = sources.single { it.name == FORM_TEXT_FIELD }.readText()
        val groups = sources.single { it.name == GROUP_ITEMS }.readText()

        // The room of a hint line below every field, so a hint or error moves nothing
        assertTrue("val Spacing = 20.dp" in field)
        assertTrue("supportingText ?: ReservedSupportingLine" in field)
        // Above a field after an item less, no hint appears there
        assertTrue("val SpacingAbove = 16.dp" in field)
        assertTrue("else -> FormTextFieldDefaults.SpacingAbove" in groups)
    }

    @Test
    fun menusOfFieldsOpenAtTheFieldNotBelowItsSupportingLine() {
        // A popup sits at the layout it is in: the overlay leaves out the supporting line
        val field = sources.single { it.name == "SearchableDropdownField.kt" }.readText()
        val overlay = field.indexOf("overlay = {")

        assertTrue(overlay >= 0)
        assertTrue(field.indexOf("menu()") > overlay)
        assertTrue(field.indexOf(".onGloballyPositioned {") > overlay)
    }

    @Test
    fun theGroupsPutNoFieldInAnItem() {
        val groups = sources.single { it.name == GROUP_ITEMS }.readText()

        assertTrue("SegmentedContainer(" !in groups)
    }

    @Test
    fun noFieldIsInAnItem() {
        // Outlined fields stand on the background; what belongs to one gets an item below it
        val contained = sources.flatMap { file ->
            val text = file.readText()
            CONTAINER.findAll(text)
                .filter { FIELD.containsMatchIn(block(text, it.range.last)) }
                .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
        }

        assertEquals(emptyList(), contained)
    }

    @Test
    fun aFieldInAContainerIsFound() {
        val call = """
            SegmentedContainer(index = 0, count = 1) {
                TextItem(state = state, label = label)
            }
        """.trimIndent()

        val match = CONTAINER.find(call)!!

        assertTrue(FIELD.containsMatchIn(block(call, match.range.last)))
    }

    @Test
    fun settingsMarkNoFieldRequired() {
        // Settings save at once, there is no submit for an asterisk to explain
        val marked = sources
            .filter { "/feature/settings/" in it.invariantSeparatorsPath }
            .flatMap { file ->
                val text = file.readText()
                REQUIRED.findAll(text)
                    .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
            }

        assertEquals(emptyList(), marked)
    }

    @Test
    fun formsMarkTheirRequiredFields() {
        val count = sources.sumOf { REQUIRED.findAll(it.readText()).count() }

        assertTrue(count >= REQUIRED_PLACES)
    }

    /** The text inside the braces opening at or after [from]. */
    private fun block(text: String, from: Int): String {
        val open = text.indexOf('{', from)
        var depth = 0
        for (index in open until text.length) {
            when (text[index]) {
                '{' -> depth++
                '}' -> if (--depth == 0) return text.substring(open, index)
            }
        }
        return text.substring(open)
    }

    private fun occurrences(text: String, part: String): Int = text.windowed(part.length).count {
        it == part
    }

    /** The top-level arguments of the call whose parenthesis opens at [open], trimmed. */
    private fun arguments(text: String, open: Int): List<String> {
        val parts = mutableListOf<String>()
        var depth = 0
        var start = open + 1
        for (index in open until text.length) {
            when (text[index]) {
                '(', '{', '[' -> depth++
                ')', '}', ']' -> if (--depth == 0) {
                    parts += text.substring(start, index)
                    break
                }
                ',' -> if (depth == 1) {
                    parts += text.substring(start, index)
                    start = index + 1
                }
            }
        }
        // Comments before an argument are no part of it
        return parts
            .map { part ->
                part.lines().filterNot { it.trim().startsWith("//") }.joinToString("\n")
            }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    private fun line(text: String, index: Int): Int = text.take(index).count { it == '\n' } + 1

    // Without tests, whose examples break the rules on purpose
    private fun File.isSource(): Boolean = extension == "kt" &&
        "/build/" !in invariantSeparatorsPath && "Test/" !in invariantSeparatorsPath

    private companion object {
        const val FORM_TEXT_FIELD = "FormTextField.kt"
        const val GROUP_ITEMS = "GroupItems.kt"

        // Material's and Compose's own fields; the match ends at the opening parenthesis
        val MATERIAL_FIELD = Regex(
            """(?<![\w.])(Outlined)?(Secure)?TextField\(|(?<![\w.])BasicTextField\(""",
        )

        val CONTAINER = Regex("""(?<![\w.])SegmentedContainer\(""")

        val FIELD = Regex(
            """(?<![\w.])(TextItem|DropdownItem|DateTextItem|PasswordItem|FormTextField|""" +
                """FormSecureTextField|SearchableDropdownField|SettingNumberItem|""" +
                """BroadcastField|TimeoutTextField|ProxyHostField|ProxyPortField|AddressField|""" +
                """SecretField|GroupItems)\(""",
        )

        // Calls, not the declaration; the match ends at the opening parenthesis
        val CONNECTED = Regex("""(?<![\w.]|fun )connectedFields\(""")

        // A hint, or an item below the field, which stands between it and the next one
        val HINT = Regex("""\b(hint|below) = """)

        // Far fewer than the forms connect, so lost connections show
        const val CONNECTED_PLACES = 15

        val REQUIRED = Regex("""\brequired = true\b""")

        // Far fewer than the forms mark, so a lost parameter shows
        const val REQUIRED_PLACES = 60
    }
}
