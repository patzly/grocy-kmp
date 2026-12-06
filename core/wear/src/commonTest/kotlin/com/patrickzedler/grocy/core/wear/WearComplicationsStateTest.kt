package com.patrickzedler.grocy.core.wear

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class WearComplicationsStateTest {

    private val home = WearHomeState(
        sections = listOf(
            WearHomeSection(WearSection.SHOPPING_LIST, WearSectionStatus.ToBuy(3)),
            WearHomeSection(WearSection.CHORES, WearSectionStatus.Due(1, 2, 4)),
            WearHomeSection(WearSection.TASKS, WearSectionStatus.Due(0, 1, 2)),
            WearHomeSection(WearSection.DUE_PRODUCTS, WearSectionStatus.DueProducts(1, 2, 3)),
        ),
    )
    private val summary = WearWidgetSummary("Groceries", total = 5, left = 3, nextItems = listOf())

    private fun shown(complication: WearComplication, home: WearHomeState = this.home) =
        assertIs<WearComplicationState.Shown>(wearComplicationState(complication, home, summary))

    @Test
    fun theShoppingListCountsWhatIsLeftAndHowMuchIsDone() {
        val complication = shown(WearComplication.SHOPPING_LIST)

        assertEquals(3, complication.count)
        assertEquals(WearComplicationProgress(done = 2, total = 5), complication.progress)
        assertEquals(WearSection.SHOPPING_LIST, complication.section)
    }

    @Test
    fun dueTodayCountsChoresAndTasksWithoutWhatIsDueLater() {
        val complication = shown(WearComplication.DUE_TODAY)

        assertEquals(4, complication.count)
        assertEquals(WearSectionStatus.Due(1, 3, 0), complication.status)
        assertNull(complication.progress)
    }

    @Test
    fun dueTodayWithoutChoresOpensTheTasks() {
        val tasksOnly = WearHomeState(home.sections.filter { it.section != WearSection.CHORES })

        val complication = shown(WearComplication.DUE_TODAY, tasksOnly)

        assertEquals(WearSection.TASKS, complication.section)
        assertEquals(1, complication.count)
    }

    @Test
    fun dueProductsCountExpiredOverdueAndDueSoon() {
        assertEquals(6, shown(WearComplication.DUE_PRODUCTS).count)
    }

    @Test
    fun nothingDownloadedYetHasNoNumber() {
        val unknown = WearHomeState(
            listOf(WearHomeSection(WearSection.SHOPPING_LIST, WearSectionStatus.Unknown)),
        )

        val complication = shown(WearComplication.SHOPPING_LIST, unknown)

        assertNull(complication.count)
        assertNull(complication.progress)
    }

    @Test
    fun anAreaTheServerSwitchedOffSaysSo() {
        val noStock = WearHomeState(
            listOf(WearHomeSection(WearSection.CHORES, WearSectionStatus.Due(0, 0, 0))),
        )

        assertEquals(
            WearComplicationState.Unavailable,
            wearComplicationState(WearComplication.DUE_PRODUCTS, noStock, summary),
        )
    }
}
