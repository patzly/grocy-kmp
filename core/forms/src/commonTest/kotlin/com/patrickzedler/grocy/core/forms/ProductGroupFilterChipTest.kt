package com.patrickzedler.grocy.core.forms

import com.patrickzedler.grocy.core.model.masterdata.ProductGroup
import com.patrickzedler.grocy.core.model.masterdata.ProductGroupFilter
import kotlin.test.Test
import kotlin.test.assertEquals

class ProductGroupFilterChipTest {

    @Test
    fun ungroupedComesAfterTheGroupsLikeInGrocy() {
        val options = productGroupFilterOptions(listOf(ProductGroup(2, "Dairy")))

        assertEquals(
            listOf(
                listOf(ProductGroupFilter.All),
                listOf(ProductGroupFilter.Group(2)),
                listOf(ProductGroupFilter.Ungrouped),
            ),
            options,
        )
    }
}
