package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Every stock page tells the chosen product's stock and next due date in chips below the product
 * field, like Grocy's product card beside its pages, so the booking is decided without leaving
 * the form. The field's hint line stays for hints and errors.
 */
class BookingStockSummaryTest {

    // Gradle runs host tests in the module directory
    private val screen by lazy {
        File(
            "../../feature/stock/impl/src/commonMain/kotlin/com/patrickzedler/grocy/feature/" +
                "stock/impl/booking/BookingScreen.kt",
        ).readText()
    }

    private fun function(name: String) =
        screen.substringAfter("private fun $name(").substringBefore("\n}\n")

    @Test
    fun theChipsFollowTheProductFieldOnEveryPage() {
        val form = function("LazyListScope.bookingForm")

        // One product group for all four pages, not tied to a kind
        assertTrue(
            "productItem(viewModel, options),\n            stockItem(viewModel, options)," in form,
        )
        assertTrue("stockSummaryOf" !in function("productItem"))
    }

    @Test
    fun theChipsLookLikeTheStockOverviewsAndKeepTheFieldSpacing() {
        val item = function("stockItem")

        assertTrue("FlowRow(" in item && "FieldChipView(it)" in item)
        assertTrue("Spacer(Modifier.height(FormTextFieldDefaults.Spacing))" in item)
        // Nothing until the server told the stock
        assertTrue(") ?: return null" in item)
    }

    @Test
    fun theChipsNameAmountOpenedSubProductsAndTheNextDueDate() {
        val chips = function("stockChips")
        val due = function("dueChip")

        assertTrue("Res.string.product_overview_opened" in chips)
        assertTrue("Res.string.product_overview_with_sub_products" in chips)
        assertTrue("Res.string.data_never_overdue" in chips)
        // The unit and the user's decimals like every amount of the page
        assertTrue("amountText(value, unit, decimals, language)" in chips)
        // Screen readers hear what a chip is
        assertTrue("labelled(stockLabel, own)" in chips)
        assertTrue("labelled(\n            label," in due)
        // The printed date to find the package by, how far it is beside it
        assertTrue("text = \"\$date (\$relative)\"," in due)
        // The stock overview's status colors
        assertTrue("DueStatus.DUE_SOON -> colors.warning" in due)
        assertTrue("DueStatus.OVERDUE, DueStatus.EXPIRED -> colors.critical" in due)
    }
}
