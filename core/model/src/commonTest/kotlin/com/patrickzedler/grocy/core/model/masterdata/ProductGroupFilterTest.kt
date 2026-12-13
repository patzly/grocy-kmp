package com.patrickzedler.grocy.core.model.masterdata

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProductGroupFilterTest {

    @Test
    fun allLetsEveryProductPass() {
        assertTrue(ProductGroupFilter.All.matches(1))
        assertTrue(ProductGroupFilter.All.matches(null))
    }

    @Test
    fun ungroupedLetsOnlyProductsWithoutGroupPass() {
        assertTrue(ProductGroupFilter.Ungrouped.matches(null))
        assertFalse(ProductGroupFilter.Ungrouped.matches(1))
    }

    @Test
    fun aGroupLetsOnlyItsProductsPass() {
        assertTrue(ProductGroupFilter.Group(1).matches(1))
        assertFalse(ProductGroupFilter.Group(1).matches(2))
        assertFalse(ProductGroupFilter.Group(1).matches(null))
    }
}
