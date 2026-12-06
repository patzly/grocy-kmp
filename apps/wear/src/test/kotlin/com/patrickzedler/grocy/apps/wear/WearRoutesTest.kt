package com.patrickzedler.grocy.apps.wear

import com.patrickzedler.grocy.core.wear.WearSection
import com.patrickzedler.grocy.core.wear.WearTileTarget
import kotlin.test.Test
import kotlin.test.assertEquals

class WearRoutesTest {

    @Test
    fun everyAreaOfTheStartPageOpensItsPage() {
        assertEquals(
            mapOf(
                WearSection.SHOPPING_LIST to ShoppingListRoute,
                WearSection.CHORES to ChoresRoute,
                WearSection.TASKS to TasksRoute,
                WearSection.DUE_PRODUCTS to DueProductsRoute,
                WearSection.MEAL_PLAN to MealPlanRoute,
                WearSection.BATTERIES to BatteriesRoute,
            ),
            WearSection.entries.associateWith { it.route() },
        )
    }

    @Test
    fun aTileOpensTheItemAboveItsArea() {
        assertEquals(
            listOf(ChoresRoute, ChoreRoute(3)),
            WearTileTarget(WearSection.CHORES, 3).routes(),
        )
        assertEquals(
            listOf(MealPlanRoute, MealEntryRoute(5)),
            WearTileTarget(WearSection.MEAL_PLAN, 5).routes(),
        )
        assertEquals(listOf(TasksRoute), WearTileTarget(WearSection.TASKS).routes())
    }

    @Test
    fun theTapsExtrasNameTheTargetAgain() {
        val target = WearTileTarget(WearSection.DUE_PRODUCTS, 7)

        assertEquals(target, wearTileTargetOf(WearSection.DUE_PRODUCTS.name, 7))
        assertEquals(null, wearTileTargetOf("REMOVED_AREA", 7))
    }
}
