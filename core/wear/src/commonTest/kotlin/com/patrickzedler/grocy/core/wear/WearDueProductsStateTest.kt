package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.model.masterdata.DueType
import com.patrickzedler.grocy.core.model.masterdata.Location
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnit
import com.patrickzedler.grocy.core.model.masterdata.ResolvedQuantityUnitConversion
import com.patrickzedler.grocy.core.model.masterdata.StockAmount
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.text.epochDayOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WearDueProductsStateTest {

    private val today = epochDayOf("2026-11-02")!!
    private val data = WearStockData(
        products = listOf(
            product(1, "Milk", quIdConsume = 2, quickConsumeAmount = 6.0),
            product(2, "Yoghurt", dueType = DueType.EXPIRATION),
            product(3, "Bread"),
            product(4, "Cheese"),
            product(5, "Hidden").copy(hideOnStockOverview = true),
            product(6, "Apples"),
        ),
        stock = listOf(
            stock(1, 12.0, "2026-10-30", opened = 6.0),
            stock(2, 1.0, "2026-10-31"),
            stock(3, 2.0, "2026-11-03"),
            stock(4, 1.0, "2026-12-24"),
            stock(5, 1.0, "2026-10-01"),
            stock(6, 3.0, "2026-11-01"),
        ),
        units = listOf(
            QuantityUnit(id = 1, name = "Piece", namePlural = "Pieces"),
            QuantityUnit(id = 2, name = "Pack", namePlural = "Packs"),
        ),
        locations = listOf(Location(id = 1, name = "Fridge")),
        conversions = listOf(
            ResolvedQuantityUnitConversion(productId = 1, fromQuId = 2, toQuId = 1, factor = 6.0),
        ),
        config = ServerConfig(),
        settings = UserSettings(stockDueSoonDays = 5),
    )

    private fun product(
        id: Int,
        name: String,
        dueType: DueType = DueType.BEST_BEFORE,
        quIdConsume: Int = 1,
        quickConsumeAmount: Double = 1.0,
    ) = Product(
        id = id,
        name = name,
        locationId = 1,
        dueType = dueType,
        quIdStock = 1,
        quIdConsume = quIdConsume,
        quickConsumeAmount = quickConsumeAmount,
    )

    private fun stock(productId: Int, amount: Double, due: String, opened: Double = 0.0) =
        StockAmount(
            productId = productId,
            amount = amount,
            amountAggregated = amount,
            amountOpened = opened,
            amountOpenedAggregated = opened,
            bestBeforeDate = due,
        )

    private fun sections(data: WearStockData = this.data) =
        wearDueProducts(data, today, "en", '.')

    private fun detail(id: Int, data: WearStockData = this.data) =
        wearProductDetail(data, id, today, "en", '.')!!

    @Test
    fun productsAreGroupedLikeGrocysFilterAndSortedByDueDate() {
        val sections = sections()

        assertEquals(
            listOf(
                WearProductGroup.EXPIRED to listOf("Yoghurt"),
                WearProductGroup.OVERDUE to listOf("Milk", "Apples"),
                WearProductGroup.DUE_SOON to listOf("Bread"),
            ),
            sections.map { section -> section.group to section.items.map { it.name } },
        )
    }

    @Test
    fun aRowNamesItsAmountDueDateAndDefaultLocation() {
        val milk = sections()[1].items.first()

        assertEquals("12 Pieces", milk.amount)
        assertEquals("2026-10-30", milk.dueDate)
        assertEquals("Fridge", milk.location)
    }

    @Test
    fun withoutLocationTrackingNoLocationIsNamed() {
        val untracked = data.copy(config = ServerConfig(stockLocationTracking = false))

        assertNull(sections(untracked).first().items.single().location)
        assertNull(detail(1, untracked).location)
    }

    @Test
    fun theButtonsNameTheirAmountsInTheConsumeUnit() {
        val milk = detail(1)

        assertEquals("1 Pack", milk.quickConsume)
        assertEquals(6.0, milk.quickConsumeAmount)
        assertEquals("12 Pieces", milk.consumeAll)
        assertEquals("6 Pieces", milk.opened)
        assertEquals(WearProductGroup.OVERDUE, milk.group)
        assertTrue(milk.canConsume && milk.canOpen && milk.canConsumeAll)
    }

    @Test
    fun whatIsAllOpenedCannotBeOpenedAgain() {
        val opened = data.copy(stock = listOf(stock(1, 12.0, "2026-10-30", opened = 12.0)))

        assertFalse(detail(1, opened).canOpen)
    }

    @Test
    fun tareWeightHandlingNeedsTheConsumePage() {
        val tare = data.copy(
            products = data.products.map {
                if (it.id == 3) it.copy(enableTareWeightHandling = true, tareWeight = 150.0) else it
            },
        )

        val bread = detail(3, tare)

        assertFalse(bread.canConsume)
        assertFalse(bread.canOpen)
        assertEquals(150.0, bread.consumeAllAmount)
    }

    @Test
    fun onceEverythingIsConsumedNothingIsLeftToBook() {
        val consumed = data.copy(stock = data.stock.filter { it.productId != 3 })

        val bread = detail(3, consumed)

        assertEquals("0 Pieces", bread.amount)
        assertNull(bread.group)
        assertFalse(bread.canConsume || bread.canOpen || bread.canConsumeAll)
        assertTrue(sections(consumed).none { section -> section.items.any { it.id == 3 } })
    }
}
