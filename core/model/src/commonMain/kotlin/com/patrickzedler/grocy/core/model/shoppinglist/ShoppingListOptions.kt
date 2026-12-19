package com.patrickzedler.grocy.core.model.shoppinglist

import com.patrickzedler.grocy.core.model.masterdata.TableColumn
import kotlinx.serialization.Serializable

/**
 * The columns of Grocy's shopping list table besides product and note, in its order, then the
 * picture, which Grocy shows only in its stock overview.
 */
enum class ShoppingListField {
    AMOUNT,
    PRODUCT_GROUP,
    LAST_PRICE_UNIT,
    LAST_PRICE_TOTAL,
    DEFAULT_STORE,
    BARCODES,
    /** The item's and its product's userfields Grocy shows as table columns. */
    USERFIELDS,
    PICTURE,
}

/**
 * Grocy's status filter of the shopping list: its products below their min. stock amount, only
 * done or only undone items.
 */
enum class ShoppingListStatus { BELOW_MIN_STOCK, DONE, UNDONE }

/** The columns Grocy's "Table options" can group the shopping list by. */
enum class ShoppingListGrouping {
    NONE,
    PRODUCT_GROUP,
    DEFAULT_STORE,
}

/** The columns of Grocy's shopping list table it can be sorted by, besides userfields. */
enum class ShoppingListSortField {
    NAME,
    AMOUNT,
    PRODUCT_GROUP,
    LAST_PRICE_UNIT,
    LAST_PRICE_TOTAL,
    DEFAULT_STORE,
}

/**
 * How the user set up the shopping list, kept across app starts like Grocy keeps its table
 * options: the shown fields besides product and note, the grouping and the order within the
 * groups. The defaults are Grocy's: the amount and the userfield columns shown, grouped by
 * product group, by product name.
 */
@Serializable
data class ShoppingListOptions(
    val fields: Set<ShoppingListField> = DEFAULT_FIELDS,
    val grouping: ShoppingListGrouping = ShoppingListGrouping.PRODUCT_GROUP,
    val sortField: ShoppingListSortField = ShoppingListSortField.NAME,
    val ascending: Boolean = true,
    /** The userfield column it is sorted by instead of [sortField]. */
    val sortUserfield: String? = null,
) {
    val sortColumn: TableColumn<ShoppingListSortField>
        get() = sortUserfield?.let { TableColumn.OfUserfield(it) } ?: TableColumn.Own(sortField)

    fun withSort(column: TableColumn<ShoppingListSortField>, ascending: Boolean) =
        when (column) {
            is TableColumn.Own ->
                copy(sortField = column.column, sortUserfield = null, ascending = ascending)
            is TableColumn.OfUserfield -> copy(sortUserfield = column.name, ascending = ascending)
        }

    companion object {
        val DEFAULT_FIELDS = setOf(ShoppingListField.AMOUNT, ShoppingListField.USERFIELDS)

        /** Options from their stored parts; missing or unknown values fall back to defaults. */
        fun of(
            fields: String?,
            grouping: String?,
            sortField: String? = null,
            ascending: Boolean? = null,
            sortUserfield: String? = null,
        ): ShoppingListOptions {
            val default = ShoppingListOptions()
            return ShoppingListOptions(
                fields = fields?.let { stored ->
                    stored.split(SEPARATOR).mapNotNull { name ->
                        ShoppingListField.entries.firstOrNull { it.name == name }
                    }.toSet()
                } ?: default.fields,
                grouping = ShoppingListGrouping.entries.firstOrNull { it.name == grouping }
                    ?: default.grouping,
                sortField = ShoppingListSortField.entries.firstOrNull { it.name == sortField }
                    ?: default.sortField,
                ascending = ascending ?: default.ascending,
                sortUserfield = sortUserfield?.ifEmpty { null },
            )
        }

        /** [ShoppingListOptions.fields] as stored, read back by [of]. */
        fun storedFields(fields: Set<ShoppingListField>): String =
            fields.sortedBy { it.ordinal }.joinToString(SEPARATOR) { it.name }

        private const val SEPARATOR = ","
    }
}
