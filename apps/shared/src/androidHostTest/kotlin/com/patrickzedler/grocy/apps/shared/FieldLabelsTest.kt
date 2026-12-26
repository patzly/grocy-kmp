package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A field's label is short and keeps one line like Material's (`docs/design.md`): at most
 * [MAX_LABEL] characters in English, which fits a field with its actions on phones; longer
 * translations end in an ellipsis. Where the group gives a short label its meaning, screen
 * readers say the full name.
 */
class FieldLabelsTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    private val sources by lazy {
        listOf("apps", "core", "feature")
            .flatMap { File(root, it).walk().filter { file -> file.isSource() }.toList() }
    }

    private val english by lazy {
        STRING.findAll(File(root, STRINGS).readText())
            .associate { it.groupValues[1] to it.groupValues[2].replace("\\", "") }
    }

    @Test
    fun theLabelsOfFieldsAreShort() {
        val keys = sources.flatMap { labelKeys(it.readText()) }.toSet()
        val long = keys.mapNotNull { key ->
            english[key]?.takeIf { it.length > MAX_LABEL }?.let { "$key: $it" }
        }

        // Far fewer than the forms have, so a lost pattern shows
        assertTrue(keys.size >= MIN_LABELS, "${keys.size} labels")
        assertEquals(emptyList(), long)
    }

    @Test
    fun aLongLabelIsFound() {
        val call = """
            TextItem(
                state = form.amount,
                label = stringResource(Res.string.stock_settings_decimals_prices_input),
            )
        """

        assertEquals(setOf("stock_settings_decimals_prices_input"), labelKeys(call))
        assertTrue(english.getValue("stock_settings_decimals_prices_input").length > MAX_LABEL)
    }

    @Test
    fun labelsKeepOneLineAndShortOnesSayTheirFullName() {
        val label = sources.single { it.name == "RequiredFields.kt" }.readText()

        assertTrue("maxLines: Int = 1," in label)
        assertTrue("overflow = TextOverflow.Ellipsis," in label)
        assertTrue("val spoken = accessibleText ?: text" in label)
        // Fields of pages and dialogs label themselves with it, not with a plain text
        val plain = sources.flatMap { file ->
            val text = file.readText()
            PLAIN_LABEL.findAll(text)
                .filter { !isChip(text, it.range.first) }
                .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
        }
        assertEquals(emptyList(), plain)
        // Short labels in the product form and the stock settings say Grocy's full names
        val product = occurrences(source("ProductScreen.kt"), "fullLabel = ")
        val settings = occurrences(source("StockSettingsScreen.kt"), "fullLabel = ")
        assertTrue(product >= PRODUCT_FULL_LABELS, "$product in the product form")
        assertTrue(settings >= SETTINGS_FULL_LABELS, "$settings in the stock settings")
    }

    @Test
    fun dueDaysNameTheirStateAndCountDaysInTheirSuffix() {
        val product = source("ProductScreen.kt")
        val keys = DAYS_LABEL.findAll(product).map { it.groupValues[1] }.toList()
        val long = keys.mapNotNull { key ->
            english.getValue(key).takeIf { it.length > MAX_CROWDED_LABEL }?.let { "$key: $it" }
        }

        // Help, the date picker, minus and plus leave a label little room on phones
        assertEquals(DUE_DAYS_FIELDS, keys.size)
        assertEquals(emptyList(), long)
        assertTrue("pluralStringResource(Res.plurals.product_due_days_suffix" in product)
        // -1 is never overdue, no number of days
        assertTrue("suffix = if (days == NEVER_OVERDUE_DAYS) {" in product)
    }

    /** Whether the label at [index] is a chip's, whose text is no field's label. */
    private fun isChip(text: String, index: Int): Boolean =
        "Chip(" in text.substring(maxOf(0, index - CHIP_REACH), index)

    private fun source(name: String): String = sources.single { it.name == name }.readText()

    /** The string keys [text] labels fields with. */
    private fun labelKeys(text: String): Set<String> = buildSet {
        FIELD.findAll(text).forEach { call ->
            val arguments = arguments(text, call.range.last)
            LABEL.findAll(arguments).forEach { add(it.groupValues[1]) }
            if (call.groupValues[1] in POSITIONAL) {
                FIRST.find(arguments)?.let { add(it.groupValues[1]) }
            }
        }
    }

    /** The arguments of the call whose opening parenthesis is at [open]. */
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

    private fun occurrences(text: String, part: String): Int = text.windowed(part.length).count {
        it == part
    }

    private fun line(text: String, index: Int): Int =
        text.substring(0, index).count { it == '\n' } + 1

    private fun File.isSource(): Boolean = extension == "kt" &&
        "/build/" !in invariantSeparatorsPath && "Test/" !in invariantSeparatorsPath &&
        "/apps/wear/" !in invariantSeparatorsPath

    private companion object {
        const val STRINGS = "core/resources/src/commonMain/composeResources/values/strings.xml"
        const val MAX_LABEL = 24
        const val MIN_LABELS = 60
        const val PRODUCT_FULL_LABELS = 11
        const val SETTINGS_FULL_LABELS = 7
        const val CHIP_REACH = 600
        const val MAX_CROWDED_LABEL = 12
        const val DUE_DAYS_FIELDS = 4

        val STRING = Regex("""<string name="(\w+)"[^>]*>(.*?)</string>""")

        // Calls of the fields and the stock settings' helpers; the match ends at the parenthesis
        val FIELD = Regex(
            """(?<![\w.]|fun )(TextItem|DropdownItem|DateTextItem|PasswordItem|""" +
                """SearchableDropdownField|SettingNumberItem|StockLabelItem|""" +
                """PurchasePriceTypeItem|DaysItem|AddressField|SecretField|number|preset)\(""",
        )

        // The helpers take the label first
        val POSITIONAL = setOf("number", "preset")

        val LABEL = Regex(
            """\blabel = (?:\{ FieldLabel\()?(?:stringResource\()?Res\.string\.(\w+)""",
        )

        val DAYS_LABEL = Regex(
            """DaysItem\(\s*state = [\w.]+,\s*label = Res\.string\.(\w+)""",
        )

        val FIRST = Regex("""^\(\s*Res\.string\.(\w+)""")

        // A field's label slot with a plain text, not FieldLabel
        val PLAIN_LABEL = Regex("""\blabel = \{ Text\(""")
    }
}
