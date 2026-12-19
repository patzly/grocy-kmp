package com.patrickzedler.grocy.core.model.shoppinglist

import com.patrickzedler.grocy.core.model.masterdata.TableColumn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShoppingListOptionsTest {

    @Test
    fun nothingStoredMeansGrocysDefaults() {
        val options = ShoppingListOptions.of(null, null)

        assertEquals(
            setOf(ShoppingListField.AMOUNT, ShoppingListField.USERFIELDS),
            options.fields,
        )
        assertEquals(ShoppingListGrouping.PRODUCT_GROUP, options.grouping)
        assertEquals(TableColumn.Own(ShoppingListSortField.NAME), options.sortColumn)
        assertTrue(options.ascending)
    }

    @Test
    fun aStoredSortIsReadBack() {
        val options = ShoppingListOptions.of(
            fields = null,
            grouping = null,
            sortField = "LAST_PRICE_TOTAL",
            ascending = false,
            sortUserfield = "",
        )

        assertEquals(TableColumn.Own(ShoppingListSortField.LAST_PRICE_TOTAL), options.sortColumn)
        assertFalse(options.ascending)
    }

    @Test
    fun aUserfieldSortWinsOverTheOwnColumnUntilAnOwnIsChosen() {
        val byUserfield = ShoppingListOptions()
            .withSort(TableColumn.OfUserfield("brand"), ascending = false)

        val byAmount = byUserfield.withSort(
            TableColumn.Own(ShoppingListSortField.AMOUNT),
            ascending = true,
        )

        assertEquals(TableColumn.OfUserfield("brand"), byUserfield.sortColumn)
        assertEquals(TableColumn.Own(ShoppingListSortField.AMOUNT), byAmount.sortColumn)
        assertEquals(null, byAmount.sortUserfield)
    }

    @Test
    fun storedOptionsAreReadBack() {
        val options = ShoppingListOptions(
            fields = setOf(ShoppingListField.BARCODES, ShoppingListField.LAST_PRICE_UNIT),
            grouping = ShoppingListGrouping.DEFAULT_STORE,
        )

        val stored = ShoppingListOptions.storedFields(options.fields)

        assertEquals("LAST_PRICE_UNIT,BARCODES", stored)
        assertEquals(options, ShoppingListOptions.of(stored, "DEFAULT_STORE"))
    }

    @Test
    fun unknownValuesOfANewerVersionAreLeftOut() {
        val options = ShoppingListOptions.of("AMOUNT,CALORIES", "CALENDAR")

        assertEquals(setOf(ShoppingListField.AMOUNT), options.fields)
        assertEquals(ShoppingListGrouping.PRODUCT_GROUP, options.grouping)
        assertEquals(
            ShoppingListSortField.NAME,
            ShoppingListOptions.of(null, null, sortField = "PRICE").sortField,
        )
    }

    @Test
    fun noFieldsStaysNoFields() {
        assertEquals(emptySet(), ShoppingListOptions.of("", null).fields)
    }
}
