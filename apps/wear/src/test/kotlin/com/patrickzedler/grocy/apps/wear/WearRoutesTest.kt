package com.patrickzedler.grocy.apps.wear

import com.patrickzedler.grocy.core.wear.WearSection
import com.patrickzedler.grocy.core.wear.WearWidgetTarget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json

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
    fun aWidgetOpensTheItemAboveItsArea() {
        assertEquals(
            listOf(ChoresRoute, ChoreRoute(3)),
            WearWidgetTarget(WearSection.CHORES, 3).routes(),
        )
        assertEquals(
            listOf(MealPlanRoute, MealEntryRoute(5)),
            WearWidgetTarget(WearSection.MEAL_PLAN, 5).routes(),
        )
        assertEquals(listOf(TasksRoute), WearWidgetTarget(WearSection.TASKS).routes())
    }

    @Test
    fun theTapsExtrasNameTheTargetAgain() {
        val target = WearWidgetTarget(WearSection.DUE_PRODUCTS, 7)

        assertEquals(target, wearWidgetTargetOf(WearSection.DUE_PRODUCTS.name, 7))
        assertEquals(null, wearWidgetTargetOf("REMOVED_AREA", 7))
    }

    @Test
    fun theListsNameStaysTheTitleAcrossTheEndOfTheProcess() {
        val route = ChoreRoute(3, "Mow the lawn")

        val restored = Json.decodeFromString<ChoreRoute>(Json.encodeToString(route))

        assertEquals("Mow the lawn", restored.name)
    }

    @Test
    fun aPageSavedBeforeTitlesFromTheListOpensWithoutOne() {
        val restored = Json.decodeFromString<MealEntryRoute>("""{"id":5}""")

        assertEquals(MealEntryRoute(5), restored)
        assertEquals(null, restored.name)
    }
}
