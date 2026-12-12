package com.patrickzedler.grocy.feature.shoppinglist.impl

import com.patrickzedler.grocy.core.ui.escapeHtml

/** Grocy's options of the printout, user settings it keeps for the next print. */
internal data class ShoppingListPrintLayout(
    val showHeader: Boolean,
    val groupByProductGroup: Boolean,
    val asList: Boolean,
)

/** The headlines and column names of the printout in the app's language. */
internal data class ShoppingListPrintTexts(
    /** Grocy's "Shopping list", the headline. */
    val title: String,
    /** "Time of printing: …" with the time filled in. */
    val time: String,
    val product: String,
    val note: String,
    val amount: String,
    val ungrouped: String,
    val notes: String,
)

/**
 * Grocy's printout of a shopping list: the header with the list's name (unless it is called like
 * the headline) and the time, every item of [rows] as table (by product group, unless switched
 * off) with Grocy's userfield columns or as list of lines, then the list's [notes].
 *
 * @param rows every item of the list by name, done ones too, like Grocy prints them.
 * @param userfieldColumns the captions of [ShoppingListRow.printedUserfields], after the amount.
 */
internal fun shoppingListPrintBody(
    listName: String,
    rows: List<ShoppingListRow>,
    notes: String,
    layout: ShoppingListPrintLayout,
    texts: ShoppingListPrintTexts,
    userfieldColumns: List<String> = emptyList(),
): String = buildString {
    if (layout.showHeader) {
        append("<h1 class=\"center\">${texts.title.escapeHtml()}</h1>\n")
        if (listName != texts.title) {
            append("<h3 class=\"center\">${listName.escapeHtml()}</h3>\n")
        }
        append("<p class=\"center timestamp\">${texts.time.escapeHtml()}</p>\n")
    }
    if (layout.asList) {
        appendLines(rows)
    } else {
        appendTable(rows, layout, texts, userfieldColumns)
    }
    if (notes.isNotBlank()) {
        append("<h4>${texts.notes.escapeHtml()}</h4>\n")
        append("<div class=\"text\">${notes.trim().escapeHtml()}</div>\n")
    }
}

/**
 * Grocy's table: product above its note, the amount, the userfields; rows of a product group
 * under its name.
 */
private fun StringBuilder.appendTable(
    rows: List<ShoppingListRow>,
    layout: ShoppingListPrintLayout,
    texts: ShoppingListPrintTexts,
    userfieldColumns: List<String>,
) {
    append("<table>\n<thead><tr>")
    append("<th>${texts.product.escapeHtml()} / <em>${texts.note.escapeHtml()}</em></th>")
    append("<th>${texts.amount.escapeHtml()}</th>")
    userfieldColumns.forEach { append("<th>${it.escapeHtml()}</th>") }
    append("</tr></thead>\n<tbody>\n")
    val columnCount = 2 + userfieldColumns.size
    if (layout.groupByProductGroup) {
        // Grocy orders the groups by the shown name, "Ungrouped" among them
        rows.groupBy { it.productGroupName ?: texts.ungrouped }
            .toList()
            .sortedBy { (name, _) -> name.lowercase() }
            .forEach { (name, groupRows) ->
                append("<tr class=\"group\"><th colspan=\"$columnCount\">")
                append("${name.escapeHtml()}</th></tr>\n")
                groupRows.forEach { appendTableRow(it) }
            }
    } else {
        rows.forEach { appendTableRow(it) }
    }
    append("</tbody>\n</table>\n")
}

private fun StringBuilder.appendTableRow(row: ShoppingListRow) {
    append("<tr><td>")
    row.printedName?.let { append("${it.escapeHtml()}<br>") }
    row.printedNote?.let { append("<em class=\"text\">${it.escapeHtml()}</em>") }
    append("</td><td>${row.amount.escapeHtml()}</td>")
    row.printedUserfields.forEach { append("<td>${it.escapeHtml()}</td>") }
    append("</tr>\n")
}

/** Grocy's list: "amount unit product" per line, its note below. */
private fun StringBuilder.appendLines(rows: List<ShoppingListRow>) {
    append("<ul>\n")
    rows.forEach { row ->
        append("<li>")
        append(listOfNotNull(row.amount, row.printedName).joinToString(" ").escapeHtml())
        row.printedNote?.let { append("<br><em class=\"text\">${it.escapeHtml()}</em>") }
        append("</li>\n")
    }
    append("</ul>\n")
}

/** The product's name, null for an item without product, which only has its note. */
private val ShoppingListRow.printedName: String?
    get() = title.takeIf { productId != null }

private val ShoppingListRow.printedNote: String?
    get() = (if (productId != null) note else title)?.takeIf { it.isNotBlank() }
