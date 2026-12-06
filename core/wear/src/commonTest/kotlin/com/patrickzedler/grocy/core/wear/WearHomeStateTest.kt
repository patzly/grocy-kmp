package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.model.batteries.CurrentBattery
import com.patrickzedler.grocy.core.model.chores.CurrentChore
import com.patrickzedler.grocy.core.model.masterdata.DueType
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.StockAmount
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntry
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntryType
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.model.server.UserSettings
import com.patrickzedler.grocy.core.model.tasks.Task
import com.patrickzedler.grocy.core.model.text.epochDayOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WearHomeStateTest {

    private val today = epochDayOf("2026-12-05")!!
    private val now = "2026-12-05 12:00:00"
    private val settings = UserSettings(
        stockDueSoonDays = 3,
        choresDueSoonDays = 3,
        tasksDueSoonDays = 3,
        batteriesDueSoonDays = 3,
    )
    private val everything = WearSection.entries.toSet()

    private fun state(data: WearHomeData) =
        wearHomeState(data.copy(settings = settings), today = today, now = now)

    private fun WearHomeState.status(section: WearSection) =
        sections.single { it.section == section }.status

    @Test
    fun everyAreaOfTheServerShowsInThePhonesOrder() {
        val state = state(WearHomeData())

        assertEquals(
            listOf(
                WearSection.DUE_PRODUCTS,
                WearSection.SHOPPING_LIST,
                WearSection.MEAL_PLAN,
                WearSection.CHORES,
                WearSection.TASKS,
                WearSection.BATTERIES,
            ),
            state.sections.map { it.section },
        )
        assertFalse(state.isOnlyShoppingList)
    }

    @Test
    fun areasTheServerTurnedOffAreLeftOut() {
        val config = ServerConfig(
            chores = false,
            batteries = false,
            recipesMealPlan = false,
            stockBestBeforeDateTracking = false,
        )

        val state = state(WearHomeData(config = config))

        assertEquals(
            listOf(WearSection.SHOPPING_LIST, WearSection.TASKS),
            state.sections.map { it.section },
        )
    }

    @Test
    fun withOnlyTheShoppingListLeftTheAppOpensIt() {
        val config = ServerConfig(
            chores = false,
            tasks = false,
            batteries = false,
            recipes = false,
            stockBestBeforeDateTracking = false,
        )

        assertTrue(state(WearHomeData(config = config)).isOnlyShoppingList)
    }

    @Test
    fun anAreaTellsNothingUntilItIsKnown() {
        val state = state(WearHomeData())

        assertTrue(state.sections.all { it.status == WearSectionStatus.Unknown })
    }

    @Test
    fun anEmptyAreaDownloadedNowTellsThatNothingIsDue() {
        val state = state(WearHomeData(downloaded = everything))

        assertEquals(WearSectionStatus.Due(0, 0, 0), state.status(WearSection.CHORES))
        assertEquals(WearSectionStatus.Planned(0, 0), state.status(WearSection.MEAL_PLAN))
    }

    @Test
    fun theShoppingListCountsWhatIsLeftToBuy() {
        val summary = WearWidgetSummary("Shop", total = 5, left = 2, nextItems = emptyList())

        val state = state(WearHomeData(shoppingList = summary))

        assertEquals(WearSectionStatus.ToBuy(2), state.status(WearSection.SHOPPING_LIST))
    }

    @Test
    fun choresCountDueSoonWithoutTheOnesOfToday() {
        val chores = listOf(
            CurrentChore(1, "Vacuum", nextEstimatedExecutionTime = "2026-12-04 08:00:00"),
            CurrentChore(2, "Dishes", nextEstimatedExecutionTime = "2026-12-05 18:00:00"),
            CurrentChore(3, "Windows", nextEstimatedExecutionTime = "2026-12-07 08:00:00"),
            CurrentChore(4, "Attic", nextEstimatedExecutionTime = "2026-12-20 08:00:00"),
            CurrentChore(5, "Plants"),
        )

        val section = state(WearHomeData(chores = chores)).sections
            .single { it.section == WearSection.CHORES }

        assertEquals(WearSectionStatus.Due(overdue = 1, dueToday = 1, dueSoon = 1), section.status)
    }

    @Test
    fun tasksCountOnlyWhatIsStillToDo() {
        val tasks = listOf(
            Task(1, "Mow", dueDate = "2026-12-05"),
            Task(2, "Seeds", dueDate = "2026-12-06"),
            Task(3, "Old", dueDate = "2026-12-01", done = true),
        )

        val section = state(WearHomeData(tasks = tasks)).sections
            .single { it.section == WearSection.TASKS }

        assertEquals(WearSectionStatus.Due(overdue = 0, dueToday = 1, dueSoon = 1), section.status)
    }

    @Test
    fun batteriesCountLikeChores() {
        val batteries = listOf(
            CurrentBattery(1, nextEstimatedChargeTime = "2026-12-01 08:00:00"),
            CurrentBattery(2, nextEstimatedChargeTime = "2999-12-31 23:59:59"),
        )

        val status = state(WearHomeData(batteries = batteries)).status(WearSection.BATTERIES)

        assertEquals(WearSectionStatus.Due(overdue = 1, dueToday = 0, dueSoon = 0), status)
    }

    @Test
    fun dueProductsCountByTheirKindOfDueDate() {
        val products = listOf(
            Product(id = 1, name = "Milk", dueType = DueType.EXPIRATION),
            Product(id = 2, name = "Rice"),
            Product(id = 3, name = "Bread"),
            Product(id = 4, name = "Hidden", hideOnStockOverview = true),
        )
        val stock = listOf(
            StockAmount(1, 1.0, 1.0, bestBeforeDate = "2026-12-01"),
            StockAmount(2, 1.0, 1.0, bestBeforeDate = "2026-12-02"),
            StockAmount(3, 1.0, 1.0, bestBeforeDate = "2026-12-07"),
            StockAmount(4, 1.0, 1.0, bestBeforeDate = "2026-12-01"),
        )

        val section = state(WearHomeData(products = products, stock = stock)).sections
            .single { it.section == WearSection.DUE_PRODUCTS }

        assertEquals(
            WearSectionStatus.DueProducts(expired = 1, overdue = 1, dueSoon = 1),
            section.status,
        )
    }

    @Test
    fun dueProductsWaitForTheProductsThatNameThem() {
        val stock = listOf(StockAmount(1, 1.0, 1.0, bestBeforeDate = "2026-12-01"))

        val status = state(WearHomeData(stock = stock)).status(WearSection.DUE_PRODUCTS)

        assertEquals(WearSectionStatus.Unknown, status)
    }

    @Test
    fun theMealPlanCountsTodaysEntriesAndTheDoneOnes() {
        val entries = listOf(
            MealPlanEntry(1, "2026-12-05", MealPlanEntryType.RECIPE, recipeId = 1, done = true),
            MealPlanEntry(2, "2026-12-05", MealPlanEntryType.NOTE, note = "Salad"),
            MealPlanEntry(3, "2026-12-06", MealPlanEntryType.NOTE, note = "Tomorrow"),
        )

        val status = state(WearHomeData(mealPlan = entries)).status(WearSection.MEAL_PLAN)

        assertEquals(WearSectionStatus.Planned(count = 2, done = 1), status)
    }
}
