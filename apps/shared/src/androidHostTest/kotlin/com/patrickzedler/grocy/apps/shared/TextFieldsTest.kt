package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Text fields are Material's expressive fields of `core:design`, on their own and not in a
 * container, and connected ones follow Material's rules (`docs/design.md`).
 */
class TextFieldsTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    private val sources by lazy {
        listOf("apps", "core", "feature")
            .flatMap { File(root, it).walk().filter { file -> file.isSource() }.toList() }
    }

    @Test
    fun onlyTheRoundedFieldsUseMaterialsFields() {
        val raw = sources
            .filter { it.name != ROUNDED_TEXT_FIELD }
            .flatMap { file ->
                val text = file.readText()
                MATERIAL_FIELD.findAll(text)
                    .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
            }

        assertEquals(emptyList(), raw)
    }

    @Test
    fun theRoundedFieldsAreFilledWithoutABorder() {
        // Material's expressive fields have no border, not even with the focus
        val field = sources.single { it.name == ROUNDED_TEXT_FIELD }.readText()

        assertTrue("Outlined" !in field)
        assertTrue("TextFieldDefaults.tonalColors()" in field)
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
    fun noFieldIsInAContainer() {
        val contained = sources.flatMap { file ->
            val text = file.readText()
            CONTAINER.findAll(text)
                .filter { FIELD.containsMatchIn(block(text, it.range.last)) }
                .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
        }

        assertEquals(emptyList(), contained)
    }

    @Test
    fun connectedFieldsAreAtMostThreeWithAHintOnlyOnTheLast() {
        val wrong = sources.flatMap { file ->
            val text = file.readText()
            CONNECTED.findAll(text)
                .filter { !followsTheRules(arguments(text, it.range.last)) }
                .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
        }

        assertEquals(emptyList(), wrong)
    }

    @Test
    fun theSourcesHaveConnectedFields() {
        val count = sources.sumOf { CONNECTED.findAll(it.readText()).count() }

        assertTrue(count >= CONNECTED_PLACES)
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
    fun aHintBeforeTheLastConnectedFieldIsFound() {
        val call = """
            connectedFields(
                fieldItem { TextItem(state = a, label = "A", hint = "Hint") },
                fieldItem { TextItem(state = b, label = "B") },
            )
        """.trimIndent()

        assertTrue(!followsTheRules(arguments(call, call.indexOf('('))))
    }

    @Test
    fun fourConnectedFieldsAreFound() {
        val call = "connectedFields(fieldItem {}, fieldItem {}, fieldItem {}, fieldItem {})"

        assertTrue(!followsTheRules(arguments(call, call.indexOf('('))))
    }

    private fun followsTheRules(arguments: List<String>): Boolean =
        arguments.size <= MAX_CONNECTED && arguments.dropLast(1).none { HINT in it }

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

    /** The arguments of the call whose parenthesis opens at [open], split at the top level. */
    private fun arguments(text: String, open: Int): List<String> {
        val arguments = mutableListOf<String>()
        var depth = 0
        var start = open + 1
        for (index in open until text.length) {
            when (text[index]) {
                '(', '{', '[' -> depth++
                ')', '}', ']' -> if (--depth == 0) {
                    arguments += text.substring(start, index)
                    return arguments.filter { it.isNotBlank() }
                }
                ',' -> if (depth == 1) {
                    arguments += text.substring(start, index)
                    start = index + 1
                }
            }
        }
        return arguments
    }

    private fun line(text: String, index: Int): Int = text.take(index).count { it == '\n' } + 1

    // Without tests, whose examples break the rules on purpose
    private fun File.isSource(): Boolean = extension == "kt" &&
        "/build/" !in invariantSeparatorsPath && "Test/" !in invariantSeparatorsPath

    private companion object {
        const val ROUNDED_TEXT_FIELD = "RoundedTextField.kt"
        const val MAX_CONNECTED = 3
        const val HINT = "hint ="

        // The places of `docs/design.md` that connect fields with it
        const val CONNECTED_PLACES = 9

        // Material's and Compose's own fields; the match ends at the opening parenthesis
        val MATERIAL_FIELD = Regex(
            """(?<![\w.])(Outlined)?(Secure)?TextField\(|(?<![\w.])BasicTextField\(""",
        )

        val CONTAINER = Regex("""(?<![\w.])SegmentedContainer\(""")

        val FIELD = Regex(
            """(?<![\w.])(TextItem|DropdownItem|DateTextItem|PasswordItem|RoundedTextField|""" +
                """RoundedSecureTextField|SearchableDropdownField|SettingNumberItem)\(""",
        )

        val CONNECTED = Regex("""(?<![\w.])connectedFields\(""")

        val REQUIRED = Regex("""\brequired = true\b""")

        // Far fewer than the forms mark, so a lost parameter shows
        const val REQUIRED_PLACES = 60
    }
}
