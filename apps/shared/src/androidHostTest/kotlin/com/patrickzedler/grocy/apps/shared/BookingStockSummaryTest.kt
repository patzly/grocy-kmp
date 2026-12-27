package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The product field of every stock page tells the chosen product's stock and next due date, like
 * Grocy's product card beside its pages, so the booking is decided without leaving the form.
 */
class BookingStockSummaryTest {

    // Gradle runs host tests in the module directory
    private val screen by lazy {
        File(
            "../../feature/stock/impl/src/commonMain/kotlin/com/patrickzedler/grocy/feature/" +
                "stock/impl/booking/BookingScreen.kt",
        ).readText()
    }

    @Test
    fun theProductFieldOfEveryPageTellsTheStock() {
        val form = screen.substringAfter("private fun LazyListScope.bookingForm(")
            .substringBefore("\n}\n")
        val field = screen.substringAfter("private fun productItem(")
            .substringBefore("private fun stockSummaryText(")
        val hint = field.substringAfter("hint = ").substringBefore("help = ")

        // One product field for all four pages, not tied to a kind
        assertTrue("productItem(viewModel, options)," in form)
        assertTrue("kind" !in hint)
        // A pending barcode's hint goes first, errors replace both as supporting text
        assertTrue(hint.indexOf("booking_add_barcode_hint") < hint.indexOf("stockSummaryOf("))
        assertTrue("stockSummaryText(it, form.stockUnit, options)" in hint)
    }

    @Test
    fun theSummaryNamesAmountOpenedSubProductsAndTheNextDueDate() {
        val text = screen.substringAfter("private fun stockSummaryText(")
            .substringBefore("\n}\n")

        assertTrue("Res.string.booking_stock_amount" in text)
        assertTrue("Res.string.product_overview_opened" in text)
        assertTrue("Res.string.product_overview_with_sub_products" in text)
        assertTrue("Res.string.booking_next_due_date" in text)
        assertTrue("Res.string.data_never_overdue" in text)
        // The unit and the user's decimals like every amount of the page
        assertTrue("amountText(value, unit, decimals, language)" in text)
    }
}
