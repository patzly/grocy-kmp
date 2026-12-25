package com.patrickzedler.grocy.feature.settings.impl.behavior

import com.patrickzedler.grocy.core.model.ProductFactsSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProductDatabasesTest {

    @Test
    fun theItemNamesTheDatabasesTurnedOnInTheirOrder() {
        val sources = setOf(ProductFactsSource.PET_FOOD, ProductFactsSource.FOOD)

        assertEquals("Open Food Facts, Open Pet Food Facts", sourceTitles(sources))
    }

    @Test
    fun noDatabaseLeavesTheItemToSayNone() {
        assertNull(sourceTitles(emptySet()))
    }
}
