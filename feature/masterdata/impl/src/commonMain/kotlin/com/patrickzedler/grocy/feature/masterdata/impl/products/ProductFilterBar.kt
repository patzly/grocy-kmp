package com.patrickzedler.grocy.feature.masterdata.impl.products

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.patrickzedler.grocy.core.forms.ClearFilterButton
import com.patrickzedler.grocy.core.forms.DropdownFilterChip
import com.patrickzedler.grocy.core.forms.FilterChipRow
import com.patrickzedler.grocy.core.forms.ProductGroupFilterChip
import com.patrickzedler.grocy.core.forms.ShowDisabledChip
import com.patrickzedler.grocy.core.forms.SortChip
import com.patrickzedler.grocy.core.forms.label
import com.patrickzedler.grocy.core.model.masterdata.ProductGroup
import com.patrickzedler.grocy.core.model.masterdata.Userfield
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.data_all
import com.patrickzedler.grocy.core.resources.products_filter_in_stock
import com.patrickzedler.grocy.core.resources.products_filter_out_of_stock
import com.patrickzedler.grocy.core.resources.products_filter_status
import com.patrickzedler.grocy.core.resources.products_sort_location
import com.patrickzedler.grocy.core.resources.products_sort_min_stock_amount
import com.patrickzedler.grocy.core.resources.products_sort_name
import com.patrickzedler.grocy.core.resources.products_sort_product_group
import com.patrickzedler.grocy.core.resources.products_sort_qu_stock
import com.patrickzedler.grocy.core.resources.products_sort_store
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Grocy's filter row of the product list as chips: product group (with Grocy's "Ungrouped" of
 * its spendings report) and stock status as dropdown chips, "Show disabled" as toggle chip, the
 * sort order, and "Clear filter" while anything is filtered.
 */
@Composable
internal fun ProductFilterBar(
    filter: ProductFilter,
    sort: ProductSort,
    productGroups: List<ProductGroup>,
    showClear: Boolean,
    showLocationSort: Boolean,
    showStoreSort: Boolean,
    userfieldColumns: List<Userfield>,
    onFilterChange: ((ProductFilter) -> ProductFilter) -> Unit,
    onSortChange: (ProductSort) -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val all = stringResource(Res.string.data_all)

    FilterChipRow(modifier = modifier, contentPadding = contentPadding) {
        ProductGroupFilterChip(
            productGroups = productGroups,
            selected = filter.productGroup,
            onSelect = { group -> onFilterChange { it.copy(productGroup = group) } },
        )
        DropdownFilterChip(
            label = stringResource(Res.string.products_filter_status),
            options = StockStatusFilter.entries,
            selected = filter.stockStatus,
            isDefault = { it == StockStatusFilter.ALL },
            optionLabel = { status ->
                when (status) {
                    StockStatusFilter.ALL -> all
                    StockStatusFilter.IN_STOCK ->
                        stringResource(Res.string.products_filter_in_stock)
                    StockStatusFilter.OUT_OF_STOCK ->
                        stringResource(Res.string.products_filter_out_of_stock)
                }
            },
            onSelect = { status -> onFilterChange { it.copy(stockStatus = status) } },
        )
        ShowDisabledChip(
            selected = filter.showDisabled,
            onSelectedChange = { show -> onFilterChange { it.copy(showDisabled = show) } },
        )
        SortChip(
            fields = productSortColumns(showLocationSort, showStoreSort, userfieldColumns),
            field = sort.column,
            ascending = sort.ascending,
            isDefault = sort == ProductSort(),
            fieldLabel = { column ->
                column.label(userfieldColumns) { stringResource(it.label) }
            },
            onSortChange = { column, ascending -> onSortChange(ProductSort(column, ascending)) },
        )
        if (showClear) {
            ClearFilterButton(onClick = onClearClick)
        }
    }
}

private val ProductSortField.label: StringResource
    get() = when (this) {
        ProductSortField.NAME -> Res.string.products_sort_name
        ProductSortField.LOCATION -> Res.string.products_sort_location
        ProductSortField.MIN_STOCK_AMOUNT -> Res.string.products_sort_min_stock_amount
        ProductSortField.PRODUCT_GROUP -> Res.string.products_sort_product_group
        ProductSortField.QU_STOCK -> Res.string.products_sort_qu_stock
        ProductSortField.STORE -> Res.string.products_sort_store
    }
