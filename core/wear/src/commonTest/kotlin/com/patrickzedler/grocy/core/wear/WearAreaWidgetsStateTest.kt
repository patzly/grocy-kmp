package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.model.text.epochDayOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class WearAreaWidgetsStateTest {

    private val today = epochDayOf("2026-11-02")!!
    private val now = "2026-11-02 12:00:00"
    private val home = WearHomeState(
        sections = listOf(
            WearHomeSection(WearSection.CHORES, WearSectionStatus.Due(1, 1, 1)),
            WearHomeSection(WearSection.TASKS, WearSectionStatus.Due(0, 1, 0)),
            WearHomeSection(WearSection.DUE_PRODUCTS, WearSectionStatus.DueProducts(1, 0, 1)),
            WearHomeSection(WearSection.MEAL_PLAN, WearSectionStatus.Planned(3, 1)),
        ),
    )
    private val data = WearAreaData(
        chores = WearDueData(
            items = listOf(
                WearDueItem(1, "Vacuum", next = "2026-11-01 08:00:00"),
                WearDueItem(2, "Dishes", next = "2026-11-02 18:00:00"),
                WearDueItem(3, "Windows", next = "2026-11-04 08:00:00"),
                WearDueItem(4, "Garage", next = "2026-12-24 08:00:00"),
            ),
            dueSoonDays = 5,
        ),
        tasks = listOf(
            WearTaskItem(1, "Call mom", dueDate = "2026-11-02"),
            WearTaskItem(2, "Someday", dueDate = null),
        ),
        tasksDueSoonDays = 5,
        products = listOf(
            WearProductSection(
                WearProductGroup.EXPIRED,
                listOf(WearDueProduct(1, "Yoghurt", "1 Piece", "2026-10-31", null)),
            ),
            WearProductSection(
                WearProductGroup.DUE_SOON,
                listOf(WearDueProduct(2, "Bread", "1 Piece", "2026-11-03", null)),
            ),
        ),
        mealPlan = listOf(
            WearMealPlanDay(
                WearMealDay.TODAY,
                listOf(
                    WearMealSection(
                        name = null,
                        time = null,
                        entries = listOf(
                            WearMealEntry(1, WearMealKind.NOTE, "Coffee", done = true),
                            WearMealEntry(2, WearMealKind.RECIPE, "Pancakes"),
                        ),
                    ),
                    WearMealSection(
                        name = "Dinner",
                        time = null,
                        entries = listOf(WearMealEntry(3, WearMealKind.NOTE, "Soup")),
                    ),
                ),
            ),
            WearMealPlanDay(
                WearMealDay.TOMORROW,
                listOf(
                    WearMealSection(null, null, listOf(WearMealEntry(4, WearMealKind.NOTE, "Out"))),
                ),
            ),
        ),
    )

    private fun shown(widget: WearAreaWidget) =
        assertIs<WearWidgetState.Shown>(wearWidgetState(widget, home, data, today, now))

    @Test
    fun aWidgetOfAnAreaTheServerSwitchedOffSaysSo() {
        val noBatteries = wearWidgetState(WearAreaWidget.BATTERIES, home, data, today, now)

        assertEquals(WearWidgetState.Unavailable, noBatteries)
    }

    @Test
    fun choresShowTheStartPagesCountsAndWhatIsDueInTheirOrder() {
        val widget = shown(WearAreaWidget.CHORES)

        assertEquals(WearSectionStatus.Due(1, 1, 1), widget.status)
        assertEquals(
            listOf(
                WearWidgetLine("Vacuum", WearWidgetTarget(WearSection.CHORES, 1), alert = true),
                WearWidgetLine("Dishes", WearWidgetTarget(WearSection.CHORES, 2), alert = false),
                WearWidgetLine("Windows", WearWidgetTarget(WearSection.CHORES, 3), alert = false),
            ),
            widget.lines,
        )
    }

    @Test
    fun dueTodayJoinsChoresAndTasksWithoutWhatIsDueLater() {
        val widget = shown(WearAreaWidget.DUE_TODAY)

        assertEquals(WearSectionStatus.Due(overdue = 1, dueToday = 2, dueSoon = 0), widget.status)
        assertEquals(listOf("Vacuum", "Dishes", "Call mom"), widget.lines.map { it.title })
        assertEquals(WearWidgetTarget(WearSection.TASKS, 1), widget.lines.last().target)
    }

    @Test
    fun dueTodayWithoutChoresOpensTheTasks() {
        val tasksOnly = WearHomeState(home.sections.filter { it.section != WearSection.CHORES })

        val widget = assertIs<WearWidgetState.Shown>(
            wearWidgetState(WearAreaWidget.DUE_TODAY, tasksOnly, data, today, now),
        )

        assertEquals(WearSection.TASKS, widget.section)
        assertEquals(WearSectionStatus.Due(overdue = 0, dueToday = 1, dueSoon = 0), widget.status)
        assertEquals(listOf("Call mom"), widget.lines.map { it.title })
    }

    @Test
    fun tasksLeaveOutTheOnesWithoutDate() {
        assertEquals(listOf("Call mom"), shown(WearAreaWidget.TASKS).lines.map { it.title })
    }

    @Test
    fun expiredProductsAreAlerts() {
        val widget = shown(WearAreaWidget.DUE_PRODUCTS)

        assertEquals(listOf(true, false), widget.lines.map { it.alert })
        assertEquals(WearWidgetTarget(WearSection.DUE_PRODUCTS, 2), widget.lines[1].target)
    }

    @Test
    fun theMealPlanWidgetShowsWhatIsLeftForToday() {
        val widget = shown(WearAreaWidget.MEAL_PLAN)

        assertEquals(WearSectionStatus.Planned(3, 1), widget.status)
        assertEquals(listOf("Pancakes", "Soup"), widget.lines.map { it.title })
    }
}
