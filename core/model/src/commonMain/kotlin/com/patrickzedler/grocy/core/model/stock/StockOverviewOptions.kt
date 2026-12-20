package com.patrickzedler.grocy.core.model.stock

import com.patrickzedler.grocy.core.model.masterdata.TableColumn
import kotlinx.serialization.Serializable

/** The columns of Grocy's stock overview table, in its order. */
enum class StockOverviewField {
    NAME,
    PRODUCT_GROUP,
    AMOUNT,
    VALUE,
    NEXT_DUE_DATE,
    CALORIES_PER_UNIT,
    CALORIES,
    LAST_PURCHASED,
    LAST_PRICE,
    MIN_STOCK_AMOUNT,
    DESCRIPTION,
    PARENT_PRODUCT,
    DEFAULT_LOCATION,
    PICTURE,
    AVERAGE_PRICE,
    DEFAULT_STORE,

    /** The products' userfields Grocy shows as table columns. */
    USERFIELDS,
}

/** The columns Grocy's "Table options" can group the stock overview by. */
enum class StockOverviewGrouping {
    NONE,
    PRODUCT_GROUP,
    NEXT_DUE_DATE,
    LAST_PURCHASED,
    MIN_STOCK_AMOUNT,
    PARENT_PRODUCT,
    DEFAULT_LOCATION,
    DEFAULT_STORE,
}

/**
 * How the user set up the stock overview, kept across app starts like Grocy keeps its table
 * options: the shown fields besides the name (always the item's title), grouping and sort.
 * The defaults are Grocy's: amount, next due date and userfields shown, sorted by the next due
 * date.
 */
@Serializable
data class StockOverviewOptions(
    val fields: Set<StockOverviewField> = DEFAULT_FIELDS,
    val grouping: StockOverviewGrouping = StockOverviewGrouping.NONE,
    val sortField: StockOverviewField = StockOverviewField.NEXT_DUE_DATE,
    val ascending: Boolean = true,
    /** The userfield column it is sorted by instead of [sortField]. */
    val sortUserfield: String? = null,
    /** The userfield column it is grouped by instead of [grouping]. */
    val groupingUserfield: String? = null,
) {
    val sortColumn: TableColumn<StockOverviewField>
        get() = sortUserfield?.let { TableColumn.OfUserfield(it) }
            ?: TableColumn.Own(sortField)

    val groupingColumn: TableColumn<StockOverviewGrouping>
        get() = groupingUserfield?.let { TableColumn.OfUserfield(it) }
            ?: TableColumn.Own(grouping)

    fun withSort(
        column: TableColumn<StockOverviewField>,
        ascending: Boolean,
    ): StockOverviewOptions =
        when (column) {
            is TableColumn.Own ->
                copy(sortField = column.column, sortUserfield = null, ascending = ascending)
            is TableColumn.OfUserfield -> copy(sortUserfield = column.name, ascending = ascending)
        }

    fun withGrouping(column: TableColumn<StockOverviewGrouping>): StockOverviewOptions =
        when (column) {
            is TableColumn.Own -> copy(grouping = column.column, groupingUserfield = null)
            is TableColumn.OfUserfield -> copy(groupingUserfield = column.name)
        }

    companion object {
        val DEFAULT_FIELDS = setOf(
            StockOverviewField.AMOUNT,
            StockOverviewField.NEXT_DUE_DATE,
            StockOverviewField.USERFIELDS,
        )

        /** Options from their stored parts; missing or unknown values fall back to defaults. */
        fun of(
            fields: String?,
            grouping: String?,
            sortField: String?,
            ascending: String?,
            sortUserfield: String? = null,
            groupingUserfield: String? = null,
        ): StockOverviewOptions {
            val default = StockOverviewOptions()
            return StockOverviewOptions(
                fields = fields?.let { stored ->
                    stored.split(SEPARATOR).mapNotNull { name ->
                        StockOverviewField.entries.firstOrNull { it.name == name }
                    }.toSet()
                } ?: default.fields,
                grouping = StockOverviewGrouping.entries.firstOrNull { it.name == grouping }
                    ?: default.grouping,
                sortField = StockOverviewField.entries.firstOrNull { it.name == sortField }
                    ?: default.sortField,
                ascending = ascending?.toBooleanStrictOrNull() ?: default.ascending,
                sortUserfield = sortUserfield?.ifEmpty { null },
                groupingUserfield = groupingUserfield?.ifEmpty { null },
            )
        }

        /** [StockOverviewOptions.fields] as stored, read back by [of]. */
        fun storedFields(fields: Set<StockOverviewField>): String =
            fields.sortedBy { it.ordinal }.joinToString(SEPARATOR) { it.name }

        private const val SEPARATOR = ","
    }
}
