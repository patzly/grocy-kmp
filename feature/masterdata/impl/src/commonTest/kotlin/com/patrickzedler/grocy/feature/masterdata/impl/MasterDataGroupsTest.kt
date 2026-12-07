package com.patrickzedler.grocy.feature.masterdata.impl

import kotlin.test.Test
import kotlin.test.assertEquals

class MasterDataGroupsTest {

    @Test
    fun categoriesAreGroupedLikeTheStartScreensSections() {
        val groups = groupedCategories(MasterDataCategory.entries)

        assertEquals(
            listOf(
                listOf(
                    MasterDataCategory.PRODUCTS,
                    MasterDataCategory.LOCATIONS,
                    MasterDataCategory.STORES,
                    MasterDataCategory.QUANTITY_UNITS,
                    MasterDataCategory.PRODUCT_GROUPS,
                ),
                listOf(
                    MasterDataCategory.CHORES,
                    MasterDataCategory.BATTERIES,
                    MasterDataCategory.TASK_CATEGORIES,
                ),
                listOf(MasterDataCategory.USERFIELDS, MasterDataCategory.USERENTITIES),
            ),
            groups,
        )
    }

    @Test
    fun aGroupWhoseFeaturesAreAllOffIsLeftOut() {
        val categories = MasterDataCategory.entries.filter {
            it.group != MasterDataGroup.HOUSEHOLD
        }

        val groups = groupedCategories(categories)

        assertEquals(
            listOf(MasterDataGroup.STOCK, MasterDataGroup.USERFIELDS),
            groups.map { it.first().group },
        )
    }
}
