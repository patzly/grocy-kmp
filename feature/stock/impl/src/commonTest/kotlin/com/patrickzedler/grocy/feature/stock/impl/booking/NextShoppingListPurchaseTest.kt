package com.patrickzedler.grocy.feature.stock.impl.booking

import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListItem
import com.patrickzedler.grocy.feature.stock.api.PurchaseRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NextShoppingListPurchaseTest {

    private fun item(id: Int, productId: Int?) = ShoppingListItem(
        id = id,
        listId = 1,
        productId = productId,
        note = null,
        amount = 2.0,
        quId = 3,
        done = false,
    )

    private val first = PurchaseRoute(
        productId = 10,
        shoppingListItemId = 5,
        shoppingListPosition = 1,
        shoppingListCount = 3,
        shoppingListQueue = listOf(7, 9),
    )

    @Test
    fun theNextQueuedItemOpensInThePurchasesPlace() {
        val items = listOf(item(7, productId = 11), item(9, productId = 12))

        val next = nextShoppingListPurchase(first, items)

        assertEquals(
            PurchaseRoute(
                productId = 11,
                amount = 2.0,
                quId = 3,
                shoppingListItemId = 7,
                shoppingListPosition = 2,
                shoppingListCount = 3,
                shoppingListQueue = listOf(9),
                    ),
            next,
        )
    }

    @Test
    fun anItemRemovedMeanwhileCountsAsDone() {
        val items = listOf(item(9, productId = 12))

        val next = nextShoppingListPurchase(first, items)

        assertEquals(9, next?.shoppingListItemId)
        assertEquals(3, next?.shoppingListPosition)
        assertEquals(emptyList(), next?.shoppingListQueue)
    }

    @Test
    fun anItemWithoutProductIsPassedOver() {
        val items = listOf(item(7, productId = null), item(9, productId = 12))

        assertEquals(9, nextShoppingListPurchase(first, items)?.shoppingListItemId)
    }

    @Test
    fun theLastItemHasNoNext() {
        val last = first.copy(shoppingListPosition = 3, shoppingListQueue = emptyList())

        assertNull(nextShoppingListPurchase(last, listOf(item(7, productId = 11))))
    }

    @Test
    fun aSingleItemsPurchaseHasNoNext() {
        val single = PurchaseRoute(productId = 10, shoppingListItemId = 5)

        assertNull(nextShoppingListPurchase(single, listOf(item(7, productId = 11))))
    }
}
