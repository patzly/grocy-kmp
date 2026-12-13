package com.patrickzedler.grocy.core.forms

import androidx.compose.runtime.Composable
import com.patrickzedler.grocy.core.model.masterdata.ProductGroup
import com.patrickzedler.grocy.core.model.masterdata.ProductGroupFilter
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.data_all
import com.patrickzedler.grocy.core.resources.data_product_group
import com.patrickzedler.grocy.core.resources.shopping_list_ungrouped
import org.jetbrains.compose.resources.stringResource

/**
 * The product group filter of a list like Grocy's spendings report has it: "All", the
 * [productGroups] and "Ungrouped" for the products without group.
 */
@Composable
fun ProductGroupFilterChip(
    productGroups: List<ProductGroup>,
    selected: ProductGroupFilter,
    onSelect: (ProductGroupFilter) -> Unit,
) {
    val all = stringResource(Res.string.data_all)
    val ungrouped = stringResource(Res.string.shopping_list_ungrouped)
    DropdownFilterChip(
        label = stringResource(Res.string.data_product_group),
        optionGroups = productGroupFilterOptions(productGroups),
        selected = selected,
        optionLabel = { option ->
            when (option) {
                ProductGroupFilter.All -> all
                ProductGroupFilter.Ungrouped -> ungrouped
                is ProductGroupFilter.Group ->
                    productGroups.firstOrNull { it.id == option.id }?.name.orEmpty()
            }
        },
        onSelect = onSelect,
        isDefault = { it == ProductGroupFilter.All },
    )
}

/** The menu groups of [ProductGroupFilterChip]: "All", the groups, then "Ungrouped". */
internal fun productGroupFilterOptions(
    productGroups: List<ProductGroup>,
): List<List<ProductGroupFilter>> = listOf(
    listOf(ProductGroupFilter.All),
    productGroups.map { ProductGroupFilter.Group(it.id) },
    listOf(ProductGroupFilter.Ungrouped),
)
