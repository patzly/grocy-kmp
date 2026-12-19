package com.patrickzedler.grocy.feature.shoppinglist.impl

import androidx.compose.runtime.Immutable
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.forms.EntryPrice
import com.patrickzedler.grocy.core.forms.sortableUserfieldColumns
import com.patrickzedler.grocy.core.forms.userfieldText
import com.patrickzedler.grocy.core.forms.userfieldTextOrder
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.ProductBarcode
import com.patrickzedler.grocy.core.model.masterdata.ProductGroup
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.ResolvedQuantityUnitConversion
import com.patrickzedler.grocy.core.model.masterdata.Store
import com.patrickzedler.grocy.core.model.masterdata.TableColumn
import com.patrickzedler.grocy.core.model.masterdata.Userfield
import com.patrickzedler.grocy.core.model.masterdata.nameFor
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListField
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListGrouping
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListItem
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListSortField
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListStatus
import com.patrickzedler.grocy.core.model.stock.ProductStockInfo
import com.patrickzedler.grocy.core.model.text.FuzzySearch
import com.patrickzedler.grocy.core.model.text.formatDecimal
import com.patrickzedler.grocy.core.model.text.normalizedForSearch
import com.patrickzedler.grocy.core.productcard.itemUnits
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToLong

/** What a group of rows is named by; the rows without a value come last. */
internal sealed interface ShoppingListGroupTitle {
    data class Text(val text: String) : ShoppingListGroupTitle

    /** Items without product group, Grocy's "Ungrouped". */
    data object Ungrouped : ShoppingListGroupTitle

    /** Items without the other value they are grouped by, the default store. */
    data object NotSet : ShoppingListGroupTitle

    /** The done items of the shopping mode, last of all. */
    data object Done : ShoppingListGroupTitle
}

/** What adding an item to the stock books: its amount in the stock unit, shown in [quId]. */
@Immutable
internal data class ShoppingListPurchase(
    val itemId: Int,
    val productId: Int,
    val amount: Double,
    val quId: Int?,
)

/** A row of Grocy's shopping list table with every column; the screen shows the chosen ones. */
@Immutable
internal data class ShoppingListRow(
    val id: Int,
    val productId: Int?,
    /** The product's name, or the note of an item without product. */
    val title: String,
    /** The note below the product's name, null for items without product. */
    val note: String?,
    /** In the item's unit, e.g. "2 Packs"; the plain number for items without product. */
    val amount: String,
    /** The number of [amount], what it sorts by. */
    val amountValue: Double = 0.0,
    val done: Boolean,
    val isBelowMinStock: Boolean,
    val productGroupName: String?,
    /** The last price per unit of the amount, null without price tracking or purchase. */
    val lastPriceUnit: EntryPrice?,
    /** What the amount cost last time. */
    val lastPriceTotal: Double?,
    val defaultStoreName: String?,
    val barcodes: List<String>,
    /** The product's picture, null without one. */
    val pictureFileName: String? = null,
    /** Caption and value of the userfields Grocy shows as columns, the item's and product's. */
    val userfields: List<Pair<String, String>>,
    /** A text per column of [ShoppingListContent.printColumns], empty without a value. */
    val printedUserfields: List<String> = emptyList(),
    /** The texts of [userfields] by the userfield's name, what a userfield column sorts by. */
    val userfieldTexts: Map<String, String> = emptyMap(),
    /** Null for items without product, which cannot be added to the stock. */
    val purchase: ShoppingListPurchase?,
)

/**
 * The row as text for dragging it into another app or a field: amount with unit, product and
 * note, like "1.5 Packs Milk – Low fat"; an item without product is its amount and note.
 */
internal val ShoppingListRow.dragText: String
    get() = buildString {
        append(listOf(amount, title).filter { it.isNotBlank() }.joinToString(" "))
        note?.takeIf { it.isNotBlank() }?.let { append(" – ").append(it) }
    }

@Immutable
internal data class ShoppingListGroup(
    val title: ShoppingListGroupTitle?,
    val rows: List<ShoppingListRow>,
)

/** Everything the shopping list is built from, as the database has it. */
internal data class ShoppingListData(
    val items: List<ShoppingListItem> = emptyList(),
    val products: List<Product> = emptyList(),
    val productGroups: List<ProductGroup> = emptyList(),
    val quantityUnits: List<QuantityUnit> = emptyList(),
    val stores: List<Store> = emptyList(),
    val barcodes: List<ProductBarcode> = emptyList(),
    val resolvedConversions: List<ResolvedQuantityUnitConversion> = emptyList(),
    val info: List<ProductStockInfo> = emptyList(),
    val userfields: List<Userfield> = emptyList(),
)

/** The rows of one list as Grocy's page shows them, grouped, plus what it counts. */
internal data class ShoppingListContent(
    val groups: List<ShoppingListGroup>,
    /** Items of each status on the list, unfiltered, the status filter's numbers. */
    val statusCounts: Map<ShoppingListStatus, Int>,
    val itemCount: Int,
    /** What the list's items cost last time, Grocy's "%s total value". */
    val totalValue: Double,
    /** Every row of the list by name, unfiltered, what Grocy prints. */
    val allRows: List<ShoppingListRow> = emptyList(),
    /**
     * The captions of the userfield columns Grocy prints: the item's, the product's and the
     * product group's shown as table columns.
     */
    val printColumns: List<String> = emptyList(),
)

/** The fields the server's features allow, in Grocy's order. */
internal fun availableShoppingListFields(config: ServerConfig): List<ShoppingListField> =
    ShoppingListField.entries.filter { field ->
        when (field) {
            ShoppingListField.LAST_PRICE_UNIT,
            ShoppingListField.LAST_PRICE_TOTAL,
            ShoppingListField.DEFAULT_STORE,
            -> config.stockPriceTracking
            else -> true
        }
    }

/** The groupings of Grocy's "Table options" the server's features allow. */
internal fun availableShoppingListGroupings(config: ServerConfig): List<ShoppingListGrouping> =
    ShoppingListGrouping.entries.filter {
        it != ShoppingListGrouping.DEFAULT_STORE || config.stockPriceTracking
    }

/** The name and the shown columns, what the list can be sorted by, in Grocy's order. */
internal fun availableShoppingListSortColumns(
    fields: Collection<ShoppingListField>,
    userfieldColumns: List<Userfield>,
): List<TableColumn<ShoppingListSortField>> =
    ShoppingListSortField.entries.filter {
        it == ShoppingListSortField.NAME || it.field in fields
    }.map { TableColumn.Own(it) } + if (ShoppingListField.USERFIELDS in fields) {
        userfieldColumns.map { TableColumn.OfUserfield(it.name) }
    } else {
        emptyList()
    }

/** The order the list has: the chosen one, Grocy's by name while its column is hidden. */
internal fun effectiveShoppingListSort(
    column: TableColumn<ShoppingListSortField>,
    ascending: Boolean,
    available: List<TableColumn<ShoppingListSortField>>,
): Pair<TableColumn<ShoppingListSortField>, Boolean> =
    if (column in available) column to ascending else NAME_SORT

/** Grocy's default order, by product name ascending. */
internal val NAME_SORT: Pair<TableColumn<ShoppingListSortField>, Boolean> =
    TableColumn.Own(ShoppingListSortField.NAME) to true

/**
 * The userfield columns the shopping list can sort by: the item's, then the product's whose
 * name the item's do not have already.
 */
internal fun sortableShoppingListUserfields(userfields: List<Userfield>): List<Userfield> {
    val sortable = sortableUserfieldColumns(userfields)
    val itemFields = sortable.filter { it.entity == MasterDataRepository.SHOPPING_LIST }
    val productFields = sortable.filter { field ->
        field.entity == MasterDataRepository.PRODUCTS && itemFields.none { it.name == field.name }
    }
    return itemFields + productFields
}

private val ShoppingListSortField.field: ShoppingListField?
    get() = when (this) {
        ShoppingListSortField.NAME -> null
        ShoppingListSortField.AMOUNT -> ShoppingListField.AMOUNT
        ShoppingListSortField.PRODUCT_GROUP -> ShoppingListField.PRODUCT_GROUP
        ShoppingListSortField.LAST_PRICE_UNIT -> ShoppingListField.LAST_PRICE_UNIT
        ShoppingListSortField.LAST_PRICE_TOTAL -> ShoppingListField.LAST_PRICE_TOTAL
        ShoppingListSortField.DEFAULT_STORE -> ShoppingListField.DEFAULT_STORE
    }

/** The statuses of the filter; below min. stock amount needs the stock. */
internal fun availableShoppingListStatuses(config: ServerConfig): List<ShoppingListStatus> =
    ShoppingListStatus.entries.filter { it != ShoppingListStatus.BELOW_MIN_STOCK || config.stock }

/**
 * Grocy's shopping list [listId]: every item, done ones too, in groups of [grouping], within
 * them in the order of [sort] (by product name, or note, by default); filtered by [status] and
 * searched in every column, like Grocy's table.
 * [doneGroup] moves done items into a group of their own after all others, e.g. while
 * shopping; it exists only while an item is done.
 */
internal fun buildShoppingList(
    data: ShoppingListData,
    listId: Int,
    status: ShoppingListStatus?,
    query: String,
    grouping: ShoppingListGrouping,
    config: ServerConfig,
    settings: UserSettings,
    decimalSeparator: Char,
    language: String,
    doneGroup: Boolean = false,
    sort: Pair<TableColumn<ShoppingListSortField>, Boolean> = NAME_SORT,
): ShoppingListContent {
    val context = RowContext(data, config, settings, decimalSeparator, language)
    val items = data.items.filter { it.listId == listId }
    val rows = items.map(context::row)
        .sortedWith(compareBy({ it.title.normalizedForSearch() }, { it.id }))
    val statusCounts = availableShoppingListStatuses(config).associateWith { candidate ->
        rows.count { it.hasStatus(candidate) }
    }
    val filtered = rows.filter { status == null || it.hasStatus(status) }
    val sorted = sorted(filtered, sort, data.userfields)
    return ShoppingListContent(
        groups = groups(search(sorted, query), grouping, doneGroup),
        statusCounts = statusCounts,
        itemCount = items.size,
        // The list's own items only, unlike Grocy, whose request sums every list
        totalValue = items.sumOf { item ->
            item.productId?.let { context.lastPrice(it) }?.let { it * item.amount } ?: 0.0
        },
        allRows = rows,
        printColumns = context.printFields.map { it.caption },
    )
}

internal fun ShoppingListRow.hasStatus(status: ShoppingListStatus): Boolean = when (status) {
    ShoppingListStatus.BELOW_MIN_STOCK -> isBelowMinStock
    ShoppingListStatus.DONE -> done
    ShoppingListStatus.UNDONE -> !done
}

/** Builds the rows; what all of them need, looked up once. */
private class RowContext(
    data: ShoppingListData,
    private val config: ServerConfig,
    private val settings: UserSettings,
    private val decimalSeparator: Char,
    private val language: String,
) {
    private val products = data.products.associateBy { it.id }
    private val groups = data.productGroups.associateBy { it.id }
    private val units = data.quantityUnits.associateBy { it.id }
    private val stores = data.stores.associateBy { it.id }
    private val info = data.info.associateBy { it.productId }
    private val barcodes = data.barcodes.groupBy({ it.productId }, { it.barcode })
    private val resolved = data.resolvedConversions
    private val quantityUnits = data.quantityUnits
    private val itemFields = data.userfields.filter {
        it.entity == MasterDataRepository.SHOPPING_LIST && it.showAsColumnInTables
    }
    private val productFields = data.userfields.filter {
        it.entity == MasterDataRepository.PRODUCTS && it.showAsColumnInTables
    }
    private val productGroupFields = data.userfields.filter {
        it.entity == MasterDataRepository.PRODUCT_GROUPS && it.showAsColumnInTables
    }

    /** Grocy's printed userfield columns that print as text, files and pictures left out. */
    val printFields: List<Userfield> = sortableUserfieldColumns(
        itemFields + productFields + productGroupFields,
    )

    private fun printedUserfields(
        item: ShoppingListItem,
        product: Product?,
    ): List<String> {
        val group = product?.productGroupId?.let { groups[it] }
        return printFields.map { field ->
            val values = when (field.entity) {
                MasterDataRepository.SHOPPING_LIST -> item.userfields
                MasterDataRepository.PRODUCTS -> product?.userfields.orEmpty()
                else -> group?.userfields.orEmpty()
            }
            userfieldText(field, values[field.name]).orEmpty()
        }
    }

    /** The last price per stock unit of the product, null without price tracking. */
    fun lastPrice(productId: Int): Double? =
        info[productId]?.lastPrice?.takeIf { config.stockPriceTracking }

    fun row(item: ShoppingListItem): ShoppingListRow {
        val product = item.productId?.let { products[it] }
        if (product == null) {
            return ShoppingListRow(
                id = item.id,
                productId = null,
                title = item.note.orEmpty(),
                note = null,
                amount = decimal(item.amount),
                amountValue = item.amount,
                done = item.done,
                isBelowMinStock = false,
                productGroupName = null,
                lastPriceUnit = null,
                lastPriceTotal = null,
                defaultStoreName = null,
                barcodes = emptyList(),
                userfields = userfields(itemFields, item.userfields),
                userfieldTexts = userfieldTexts(itemFields, item.userfields),
                printedUserfields = printedUserfields(item, null),
                purchase = null,
            )
        }
        // The amount is in the stock unit, the item's unit only shows it
        val factor = itemUnits(product, resolved, quantityUnits)
            .firstOrNull { it.unit.id == item.quId }?.factor ?: 1.0
        // Rounded like it is shown, so the unit's name fits the number (1.0000001 is one)
        val exact = roundTo(item.amount * factor, settings.stockDecimalPlacesAmounts)
        val shown = if (settings.shoppingListRoundUp) ceil(exact) else exact
        val unit = item.quId?.let { units[it] }
        val price = lastPrice(product.id)
        return ShoppingListRow(
            id = item.id,
            productId = product.id,
            title = product.name,
            note = item.note,
            amount = listOfNotNull(decimal(shown), unit?.nameFor(shown, language))
                .joinToString(" "),
            amountValue = shown,
            done = item.done,
            isBelowMinStock = config.stock && info[product.id]?.amountMissing != null,
            productGroupName = product.productGroupId?.let { groups[it]?.name },
            lastPriceUnit = price?.let { EntryPrice(it / factor, unit?.name.orEmpty()) },
            // Per stock unit times the stored amount, unlike Grocy's rounded up quirk
            lastPriceTotal = price?.let { it * item.amount },
            defaultStoreName = product.storeId?.let { stores[it]?.name }
                ?.takeIf { config.stockPriceTracking },
            barcodes = barcodes[product.id].orEmpty(),
            pictureFileName = product.pictureFileName?.takeIf { it.isNotBlank() },
            userfields = userfields(itemFields, item.userfields) +
                userfields(productFields, product.userfields),
            // The item's value wins over the product's of the same name
            userfieldTexts = userfieldTexts(productFields, product.userfields) +
                userfieldTexts(itemFields, item.userfields),
            printedUserfields = printedUserfields(item, product),
            purchase = ShoppingListPurchase(item.id, product.id, item.amount, item.quId)
                .takeIf { config.stock },
        )
    }

    private fun decimal(value: Double) =
        formatDecimal(value, settings.stockDecimalPlacesAmounts, decimalSeparator)
}

private fun roundTo(value: Double, decimals: Int): Double {
    val scale = 10.0.pow(decimals)
    return (value * scale).roundToLong() / scale
}

/** The shown userfields with a value, as caption and text. */
private fun userfields(
    fields: List<Userfield>,
    values: Map<String, String?>,
): List<Pair<String, String>> = fields.mapNotNull { field ->
    userfieldText(field, values[field.name])?.let { field.caption to it }
}

/** The shown userfields with a value, their texts by name. */
private fun userfieldTexts(
    fields: List<Userfield>,
    values: Map<String, String?>,
): Map<String, String> = fields.mapNotNull { field ->
    userfieldText(field, values[field.name])?.let { field.name to it }
}.toMap()

/**
 * Sorted by the chosen column, rows without a value last in both directions, then by name like
 * Grocy's default.
 */
private fun sorted(
    rows: List<ShoppingListRow>,
    sort: Pair<TableColumn<ShoppingListSortField>, Boolean>,
    userfields: List<Userfield>,
): List<ShoppingListRow> {
    val (column, ascending) = sort
    val byName = compareBy<ShoppingListRow>({ it.title.normalizedForSearch() }, { it.id })
    val order: Comparator<ShoppingListRow>
    val hasValue: (ShoppingListRow) -> Boolean
    when (column) {
        is TableColumn.OfUserfield -> {
            val textOrder = userfieldTextOrder(
                sortableShoppingListUserfields(userfields).firstOrNull { it.name == column.name },
            )
            order = compareBy(textOrder) { it.userfieldTexts[column.name].orEmpty() }
            hasValue = { column.name in it.userfieldTexts }
        }
        is TableColumn.Own -> {
            val value: (ShoppingListRow) -> Comparable<*>? = when (column.column) {
                ShoppingListSortField.NAME ->
                    return rows.sortedWith(if (ascending) byName else byName.reversed())
                ShoppingListSortField.AMOUNT -> { row -> row.amountValue }
                ShoppingListSortField.PRODUCT_GROUP ->
                    { row -> row.productGroupName?.normalizedForSearch() }
                ShoppingListSortField.LAST_PRICE_UNIT -> { row -> row.lastPriceUnit?.price }
                ShoppingListSortField.LAST_PRICE_TOTAL -> { row -> row.lastPriceTotal }
                ShoppingListSortField.DEFAULT_STORE ->
                    { row -> row.defaultStoreName?.normalizedForSearch() }
            }
            order = compareBy(value)
            hasValue = { value(it) != null }
        }
    }
    val (withValue, withoutValue) = rows.partition(hasValue)
    val directed = if (ascending) order else order.reversed()
    return withValue.sortedWith(directed.then(byName)) + withoutValue.sortedWith(byName)
}

private fun search(rows: List<ShoppingListRow>, query: String): List<ShoppingListRow> {
    if (query.isBlank()) return rows
    val code = query.trim()
    val matches = FuzzySearch.filter(rows, query) { row ->
        listOfNotNull(row.title, row.note, row.productGroupName, row.defaultStoreName) +
            row.userfields.map { it.second }
    }.map { it.id }.toSet()
    // Grocy's table keeps its order while searching
    return rows.filter { it.id in matches || code in it.barcodes }
}

/** The rows in groups of [grouping], with [doneGroup] the done ones last in a group of theirs. */
private fun groups(
    rows: List<ShoppingListRow>,
    grouping: ShoppingListGrouping,
    doneGroup: Boolean,
): List<ShoppingListGroup> {
    if (!doneGroup) return group(rows, grouping)
    val (done, undone) = rows.partition { it.done }
    if (done.isEmpty()) return group(undone, grouping)
    return group(undone, grouping) + ShoppingListGroup(ShoppingListGroupTitle.Done, done)
}

private fun group(
    rows: List<ShoppingListRow>,
    grouping: ShoppingListGrouping,
): List<ShoppingListGroup> {
    if (rows.isEmpty()) return emptyList()
    if (grouping == ShoppingListGrouping.NONE) return listOf(ShoppingListGroup(null, rows))
    return rows.groupBy { row ->
        val value = when (grouping) {
            ShoppingListGrouping.PRODUCT_GROUP -> row.productGroupName
            ShoppingListGrouping.DEFAULT_STORE -> row.defaultStoreName
            ShoppingListGrouping.NONE -> null
        }
        when {
            !value.isNullOrBlank() -> ShoppingListGroupTitle.Text(value)
            grouping == ShoppingListGrouping.PRODUCT_GROUP -> ShoppingListGroupTitle.Ungrouped
            else -> ShoppingListGroupTitle.NotSet
        }
    }
        .map { (title, groupRows) -> ShoppingListGroup(title, groupRows) }
        // Unlike Grocy, which sorts "Ungrouped" among the names, the rest comes last
        .sortedWith(
            compareBy<ShoppingListGroup> { it.title !is ShoppingListGroupTitle.Text }
                .thenBy { (it.title as? ShoppingListGroupTitle.Text)?.text?.normalizedForSearch() },
        )
}
