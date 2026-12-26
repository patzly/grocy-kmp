package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What goes into segmented items and what stands beside them (`docs/design.md`): cameras fill
 * their item, buttons of a field stand by it on the background, a choice of its own lines up its
 * options with the items as radio buttons, Grocy's selects are choice fields.
 */
class ItemContentTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    private val sources by lazy {
        listOf("apps", "core", "feature")
            .flatMap { File(root, it).walk().filter { file -> file.isSource() }.toList() }
    }

    private fun source(name: String): String = sources.single { it.name == name }.readText()

    @Test
    fun camerasFillTheirItemUpToItsEdges() {
        // The item draws the background, the camera has the item's shape
        val ownContainers = sources.flatMap { file ->
            val text = file.readText()
            SCANNER.findAll(text)
                .filter { "containerColor" in arguments(text, it.range.last) }
                .map { "${file.relativeTo(root).path}:${line(text, it.range.first)}" }
        }

        assertEquals(emptyList(), ownContainers)
        assertTrue(
            "contentPadding = PaddingValues()) { below() }" in source("ProductFormFields.kt"),
        )
        assertTrue("SegmentedContainer(index = 0, count = 1, contentPadding = PaddingValues())" in
            source("ListParts.kt"))
        // A date's camera ends where its texts go on in the item
        assertTrue("topShape(SegmentedListDefaults.shape(index = 0, count = 1))" in
            source("DueDateScan.kt"))
    }

    @Test
    fun aScannerCallWithItsOwnContainerIsFound() {
        val call = """
            BarcodeScanner(
                onBarcodeScanned = {},
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
        """
        val match = SCANNER.find(call)

        assertTrue(match != null && "containerColor" in arguments(call, match.range.last))
    }

    @Test
    fun buttonsOnTheBackgroundShowTheirUncheckedButtons() {
        // Material's unchecked surfaceContainer is the page's background itself
        val places = mapOf(
            "BookingScreen.kt" to "private fun PriceTypeButtons(",
            "LoginManualScreen.kt" to "private fun schemeItem(",
            "EquipmentDetailScreen.kt" to "insetItem(key = \"tabs\")",
        )

        places.forEach { (file, marker) ->
            val text = source(file)
            val start = text.indexOf(marker)
            val group = text.indexOf(GROUP, start)

            assertTrue(start >= 0, file)
            assertTrue("onBackground = true" in arguments(text, group + GROUP.length - 1), file)
        }
        val defaults = source("ConnectedButtonGroup.kt")
        assertTrue("containerColor = MaterialTheme.colorScheme.surfaceContainerHighest" in defaults)
    }

    @Test
    fun theBookingsPriceTypeStandsRightBelowItsField() {
        val booking = source("BookingScreen.kt")
        val price = booking.substring(
            booking.indexOf("private fun priceItem("),
            booking.indexOf("private fun PriceTypeButtons("),
        )

        assertTrue("below =" !in price)
        assertTrue("PriceTypeButtons(viewModel.form)" in price)
        assertTrue("Spacer(Modifier.height(FormTextFieldDefaults.Spacing))" in price)
    }

    @Test
    fun choicesOfTheirOwnAreRadioButtons() {
        assertTrue("*radioChoiceItems(" in source("LoginManualScreen.kt"))
        assertTrue("    radioChoiceItems(" in source("UserfieldScreens.kt"))
        assertTrue("dueTypeItems(" in source("ProductScreen.kt"))
        assertTrue("dueTypeItems(" in source("StockSettingsScreen.kt"))
        assertTrue("RadioChoiceItem(" in source("ScannerSettingsScreen.kt"))
    }

    @Test
    fun theDueTypesExplainThemselvesBehindAQuestionMark() {
        val choices = source("ChoiceItems.kt")
        val dueTypes = choices.substring(choices.indexOf("fun dueTypeItems("))
            .substringBefore("\n\n/**")

        // Grocy's explanations are too long to stand below the options
        assertTrue("optionHelp = {" in dueTypes)
        assertTrue("optionHint" !in dueTypes)
        assertTrue("HelpButton(title = title, text = it)" in choices)
    }

    @Test
    fun grocysSelectsAreChoiceFields() {
        // Grocy's stock entry label and default price type are selects, not radio buttons
        assertTrue("StockLabelItem(" in source("BookingScreen.kt"))
        assertTrue("StockLabelItem(" in source("ProductScreen.kt"))
        assertTrue("StockLabelItem(" in source("StockSettingsScreen.kt"))
        assertTrue("PurchasePriceTypeItem(" in source("ProductScreen.kt"))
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

    private fun line(text: String, index: Int): Int =
        text.substring(0, index).count { it == '\n' } + 1

    private fun File.isSource(): Boolean = extension == "kt" &&
        "/build/" !in invariantSeparatorsPath && "Test/" !in invariantSeparatorsPath

    private companion object {
        const val GROUP = "ConnectedButtonGroup("

        // Calls, not the declarations; the match ends at the opening parenthesis
        val SCANNER = Regex("""(?<![\w.]|fun )(BarcodeScanner|TextScanner)\(""")
    }
}
