package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Text fields are Material's outlined fields of `core:design` in its Expressive style, standing on
 * their own with Material's spacing (`docs/design.md`).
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
    fun theFormFieldsAreMaterialsOutlinedFieldsInItsExpressiveStyle() {
        val field = sources.single { it.name == FORM_TEXT_FIELD }.readText()

        assertTrue("OutlinedTextField(" in field)
        assertTrue("OutlinedSecureTextField(" in field)
        // Material's Expressive shape, colors and label position in both, nothing of our own
        val argument = Regex("""^\s+(colors|shape|labelPosition) = (.+)$""", RegexOption.MULTILINE)
        val arguments = argument.findAll(field)
            .map { it.groupValues[1] to it.groupValues[2].trimEnd(',') }
            .toSet()
        assertEquals(
            setOf(
                "colors" to "OutlinedTextFieldDefaults.tonalColors()",
                "shape" to "shape",
                "shape" to "OutlinedTextFieldDefaults.roundedShape",
                "labelPosition" to "TextFieldLabelPosition.Inside()",
            ),
            arguments,
        )
        assertTrue("val shape = OutlinedTextFieldDefaults.roundedShape" in field)
        assertEquals(2, Regex("""TextFieldLabelPosition\.Inside\(\)""").findAll(field).count())
        assertEquals(2, Regex("""tonalColors\(\)""").findAll(field).count())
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

        val REQUIRED = Regex("""\brequired = true\b""")

        // Far fewer than the forms mark, so a lost parameter shows
        const val REQUIRED_PLACES = 60
    }
}
