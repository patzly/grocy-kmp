package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Text fields are Material's expressive tonal fields of `core:design` in segmented items, and
 * connected ones follow Material's rules (`docs/design.md`).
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
        // Material's standard of the expressive filled field, nothing changed
        assertTrue("= TextFieldDefaults.tonalColors()\n" in field)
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
    fun theGroupsPutEveryFieldInAnItem() {
        // Material's tonal field vanishes on the surfaceContainer background, an item is surface
        val groups = sources.single { it.name == GROUP_ITEMS }.readText()

        assertTrue("is GroupItem.Fields -> SegmentedContainer(" in groups)
    }

    @Test
    fun everyFieldIsInAnItem() {
        // A field called outside an item, also in a dialog, would lie on the background
        val loose = sources.flatMap { file ->
            val text = file.readText()
            FIELD.findAll(text)
                .filter { !isDefinition(text, it.range.first) && !isInAnItem(text, it.range.first) }
                .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
        }

        assertEquals(emptyList(), loose)
    }

    @Test
    fun aFieldOutsideAnItemIsFound() {
        val call = """
            Column {
                TextItem(state = state, label = label)
            }
        """.trimIndent()

        assertTrue(!isInAnItem(call, call.indexOf("TextItem")))
    }

    @Test
    fun aFieldInAFieldItemIsInAnItem() {
        val call = "GroupItems(fieldItem { TextItem(state = state, label = label) })"

        assertTrue(isInAnItem(call, call.indexOf("TextItem")))
    }

    @Test
    fun onlyPagesWithoutGroupsPutFieldsInItemsThemselves() {
        // Forms build their items with GroupItems, a field in an item of its own there would
        // be in two
        val contained = sources
            .filter { it.name !in OWN_ITEMS }
            .flatMap { file ->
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
            connectedCalls(text)
                .filter { (_, fields) -> !followsTheRules(fields) }
                .map { (start, _) -> "${file.relativeTo(root).path}:${line(text, start)}" }
        }

        assertEquals(emptyList(), wrong)
    }

    @Test
    fun connectedFieldsKeepTheSegmentedGap() {
        val groups = sources.single { it.name == GROUP_ITEMS }.readText()
        val connected = groups.substringAfter("private fun Connected(").substringBefore("\n}\n")

        // Connected fields are placed only in Connected, which spaces them
        assertEquals(1, Regex("Placed\\([^)]*connectedPlacements").findAll(groups).count())
        assertTrue("spacedBy(FieldRowDefaults.ConnectedGap)" in connected)
        assertTrue("connectedPlacements" in connected)
    }

    @Test
    fun theSourcesHaveConnectedFields() {
        val count = sources.sumOf { connectedCalls(it.readText()).count() }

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
    fun aHintBeforeTheLastFieldOfAConnectedRowIsFound() {
        val call = """
            fieldRow(
                fieldItem { TextItem(state = a, label = "A", hint = "Hint") },
                fieldItem { TextItem(state = b, label = "B") },
                connected = true,
            )
        """.trimIndent()

        val (_, fields) = connectedCalls(call).single()

        assertTrue(!followsTheRules(fields))
    }

    @Test
    fun aRowThatStacksOnItsOwnMayHaveAHintFirst() {
        val call = """
            fieldRow(
                fieldItem { TextItem(state = a, label = "A", hint = "Hint") },
                fieldItem { TextItem(state = b, label = "B") },
            )
        """.trimIndent()

        assertEquals(emptyList(), connectedCalls(call).toList())
    }

    @Test
    fun fourConnectedFieldsAreFound() {
        val call = "connectedFields(fieldItem {}, fieldItem {}, fieldItem {}, fieldItem {})"

        assertTrue(!followsTheRules(arguments(call, call.indexOf('('))))
    }

    /**
     * Where the connected fields start and their fields: `connectedFields` and the rows that
     * stack connected, which keep the same rules while one below the other.
     */
    private fun connectedCalls(text: String): Sequence<Pair<Int, List<String>>> =
        CONNECTED.findAll(text).map { it.range.first to arguments(text, it.range.last) } +
            FIELD_ROW.findAll(text)
                .map { it.range.first to arguments(text, it.range.last) }
                .filter { (_, arguments) -> arguments.any { CONNECTED_ROW.matches(it.trim()) } }
                .map { (start, arguments) ->
                    start to arguments.filter { !NAMED.matches(it.trim()) }
                }

    private fun followsTheRules(arguments: List<String>): Boolean =
        arguments.size <= MAX_CONNECTED && arguments.dropLast(1).none { HINT in it }

    /**
     * Whether the call at [index] declares a field's own composable or is in its body, which an
     * item calls.
     */
    private fun isDefinition(text: String, index: Int): Boolean {
        if (text.take(index).trimEnd().endsWith("fun")) return true
        val open = openBraces(text, index).toSet()
        return FUNCTION.findAll(text.take(index)).any { function ->
            function.groupValues[1] in FIELD_COMPOSABLES &&
                bodyBrace(text, function.range.last) in open
        }
    }

    /** Whether the call at [index] lies in a `fieldItem` or a `SegmentedContainer`. */
    private fun isInAnItem(text: String, index: Int): Boolean =
        openBraces(text, index).any { brace ->
            val opener = text.substring(maxOf(0, brace - OPENER_LENGTH), brace + 1)
            ITEM_OPENER.containsMatchIn(opener)
        }

    /** The braces still open at [index]. */
    private fun openBraces(text: String, index: Int): List<Int> {
        val open = ArrayDeque<Int>()
        for (position in 0 until index) {
            when (text[position]) {
                '{' -> open.addLast(position)
                '}' -> open.removeLastOrNull()
            }
        }
        return open
    }

    /** The brace opening the body of the function whose parameters open at [parenthesis]. */
    private fun bodyBrace(text: String, parenthesis: Int): Int {
        var depth = 0
        for (position in parenthesis until text.length) {
            when (text[position]) {
                '(' -> depth++
                ')' -> if (--depth == 0) return text.indexOf('{', position)
            }
        }
        return -1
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
        const val GROUP_ITEMS = "GroupItems.kt"
        const val OPENER_LENGTH = 300

        // Composables that are a field themselves, called in an item
        val FIELD_COMPOSABLES = setOf(
            "TextItem", "DropdownItem", "DateTextItem", "PasswordItem", "RoundedTextField",
            "RoundedSecureTextField", "SearchableDropdownField", "SettingNumberItem",
            "PickedDateItem", "TypedDateItem", "AmountItem", "DaysItem", "DateItem", "ProductItem",
            "SectionItem", "PresetItem", "NumberItem", "AddressField", "SecretField",
            "BroadcastField", "TimeoutTextField", "ProxyHostField", "ProxyPortField",
        )
        val FUNCTION = Regex("""\bfun\s+(?:<[^>]*>\s*)?(?:[\w<>?]+\.)?(\w+)\s*\(""")
        val ITEM_OPENER = Regex(
            """(fieldItem\s*(\([^)]*\))?\s*\{|""" +
                """SegmentedContainer\((?:[^(){}]|\([^()]*\))*\)\s*\{)$""",
        )

        // The list's search and the settings and dialogs without a form's groups
        val OWN_ITEMS = setOf(
            "ListParts.kt",
            "ScannerSettingsScreen.kt",
            "NetworkSettingsScreen.kt",
            "CalendarDialogs.kt",
        )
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
        val FIELD_ROW = Regex("""(?<![\w.])fieldRow\(""")
        val CONNECTED_ROW = Regex("""connected\s*=\s*true""")

        // The named settings of a row, not a field
        val NAMED = Regex("""(minFieldWidth|connected)\s*=.*""", RegexOption.DOT_MATCHES_ALL)

        val REQUIRED = Regex("""\brequired = true\b""")

        // Far fewer than the forms mark, so a lost parameter shows
        const val REQUIRED_PLACES = 60
    }
}
