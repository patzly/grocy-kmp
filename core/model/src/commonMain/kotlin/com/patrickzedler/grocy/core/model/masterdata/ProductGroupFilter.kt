package com.patrickzedler.grocy.core.model.masterdata

/**
 * A product group filter of a list: every product, one group, or the products without group,
 * the "Ungrouped" Grocy offers on its spendings report.
 */
sealed interface ProductGroupFilter {
    data object All : ProductGroupFilter

    data object Ungrouped : ProductGroupFilter

    data class Group(val id: Int) : ProductGroupFilter

    /** Whether a product of the group [groupId] passes; null is a product without group. */
    fun matches(groupId: Int?): Boolean = when (this) {
        All -> true
        Ungrouped -> groupId == null
        is Group -> groupId == id
    }
}
