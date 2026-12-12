package com.patrickzedler.grocy.feature.shoppinglist.impl

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShoppingListPrintTest {

    private val texts = ShoppingListPrintTexts(
        title = "Shopping list",
        time = "Time of printing: Dec 12, 2026 18:05",
        product = "Product",
        note = "Note",
        amount = "Amount",
        ungrouped = "Ungrouped",
        notes = "Notes",
    )

    private val table = ShoppingListPrintLayout(
        showHeader = true,
        groupByProductGroup = true,
        asList = false,
    )

    private fun row(
        id: Int,
        title: String,
        amount: String,
        productId: Int? = id,
        note: String? = null,
        group: String? = null,
    ) = ShoppingListRow(
        id = id,
        productId = productId,
        title = title,
        note = note,
        amount = amount,
        done = false,
        isBelowMinStock = false,
        productGroupName = group,
        lastPriceUnit = null,
        lastPriceTotal = null,
        defaultStoreName = null,
        barcodes = emptyList(),
        userfields = emptyList(),
        purchase = null,
    )

    private val rows = listOf(
        row(1, "Bread", "1 Piece"),
        row(2, "Milk", "2 Packs", note = "Low fat", group = "Dairy"),
        row(3, "Batteries", "4", productId = null),
        row(4, "Apples", "6 Pieces", group = "Fruits"),
    )

    @Test
    fun headerNamesTheListAndTheTimeOfPrinting() {
        val body = shoppingListPrintBody("Party", rows, "", table, texts)

        assertTrue("<h1 class=\"center\">Shopping list</h1>" in body)
        assertTrue("<h3 class=\"center\">Party</h3>" in body)
        assertTrue("Time of printing: Dec 12, 2026 18:05" in body)
    }

    @Test
    fun listCalledLikeTheHeadlineIsNotNamedTwice() {
        val body = shoppingListPrintBody("Shopping list", rows, "", table, texts)

        assertFalse("<h3" in body)
    }

    @Test
    fun withoutHeaderOnlyTheItemsArePrinted() {
        val layout = table.copy(showHeader = false)

        val body = shoppingListPrintBody("Party", rows, "", layout, texts)

        assertFalse("<h1" in body)
        assertFalse("Time of printing" in body)
    }

    @Test
    fun tableGroupsByProductGroupInAlphabeticalOrderWithUngroupedAmongThem() {
        val body = shoppingListPrintBody("Shopping list", rows, "", table, texts)

        val groups = Regex("<tr class=\"group\"><th colspan=\"2\">([^<]+)</th>")
            .findAll(body).map { it.groupValues[1] }.toList()
        assertEquals(listOf("Dairy", "Fruits", "Ungrouped"), groups)
        assertTrue(body.indexOf("Batteries") > body.indexOf("Ungrouped"))
    }

    @Test
    fun tableShowsTheNoteBelowTheProductAndTheNoteAloneWithoutProduct() {
        val body = shoppingListPrintBody("Shopping list", rows, "", table, texts)

        assertTrue(
            "<tr><td>Milk<br><em class=\"text\">Low fat</em></td><td>2 Packs</td></tr>" in body,
        )
        assertTrue("<tr><td><em class=\"text\">Batteries</em></td><td>4</td></tr>" in body)
    }

    @Test
    fun ungroupedTableKeepsTheOrderByName() {
        val layout = table.copy(groupByProductGroup = false)

        val body = shoppingListPrintBody("Shopping list", rows, "", layout, texts)

        assertFalse("class=\"group\"" in body)
        val order = listOf("Bread", "Milk", "Batteries", "Apples").map(body::indexOf)
        assertEquals(order.sorted(), order)
    }

    @Test
    fun listPrintsAmountUnitAndProductPerLineWithTheNoteBelow() {
        val layout = table.copy(asList = true)

        val body = shoppingListPrintBody("Shopping list", rows, "", layout, texts)

        assertFalse("<table>" in body)
        assertTrue("<li>2 Packs Milk<br><em class=\"text\">Low fat</em></li>" in body)
        assertTrue("<li>4<br><em class=\"text\">Batteries</em></li>" in body)
    }

    @Test
    fun notesArePrintedOnlyWhenThereAreAny() {
        val withNotes = shoppingListPrintBody("Shopping list", rows, "Bring bags\n", table, texts)
        val without = shoppingListPrintBody("Shopping list", rows, " ", table, texts)

        assertTrue("<h4>Notes</h4>\n<div class=\"text\">Bring bags</div>" in withNotes)
        assertFalse("Notes" in without)
    }

    @Test
    fun namesNotesAndListNameAreEscaped() {
        val escaped = listOf(row(1, "<b>Tom & Jerry</b>", "1", note = "\"x\""))

        val body = shoppingListPrintBody("<script>", escaped, "<i>", table, texts)

        assertFalse("<b>" in body)
        assertFalse("<script>" in body)
        assertFalse("<i>" in body)
        assertTrue("&lt;b&gt;Tom &amp; Jerry&lt;/b&gt;" in body)
        assertTrue("&quot;x&quot;" in body)
    }

    @Test
    fun theTableHasAColumnPerPrintedUserfield() {
        val withBrand = listOf(
            row(1, "Bread", "1 Piece").copy(printedUserfields = listOf("Baker & Co", "")),
        )

        val body = shoppingListPrintBody(
            listName = "Shopping list",
            rows = withBrand,
            notes = "",
            layout = table,
            texts = texts,
            userfieldColumns = listOf("Brand", "Shelf"),
        )

        assertTrue("<th>Amount</th><th>Brand</th><th>Shelf</th>" in body)
        assertTrue("<td>1 Piece</td><td>Baker &amp; Co</td><td></td>" in body)
        // The group title spans the userfield columns too
        assertTrue("<th colspan=\"4\">Ungrouped</th>" in body)
    }

    @Test
    fun theListLayoutLeavesTheUserfieldsOut() {
        val withBrand = listOf(row(1, "Bread", "1 Piece").copy(printedUserfields = listOf("Acme")))

        val body = shoppingListPrintBody(
            listName = "Shopping list",
            rows = withBrand,
            notes = "",
            layout = table.copy(asList = true),
            texts = texts,
            userfieldColumns = listOf("Brand"),
        )

        assertFalse("Acme" in body)
    }
}
