package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.model.text.epochDayOf
import kotlin.test.Test
import kotlin.test.assertEquals

class WearTasksStateTest {

    private val today = epochDayOf("2026-11-02")!!

    private val items = listOf(
        WearTaskItem(1, "Mow the lawn", dueDate = "2026-11-01"),
        WearTaskItem(2, "Buy seeds"),
        WearTaskItem(3, "Water plants", dueDate = "2026-11-02"),
        WearTaskItem(4, "Clean gutters", dueDate = "2026-11-04"),
        WearTaskItem(5, "Paint fence", dueDate = "2026-12-01"),
        WearTaskItem(6, "Repair bike", dueDate = "2026-10-01"),
        WearTaskItem(7, "Old task", dueDate = "2026-09-30", done = true),
        WearTaskItem(8, "Archive", done = true),
    )

    private fun state(
        items: List<WearTaskItem> = this.items,
        doneHere: Set<Int> = emptySet(),
        dueSoonDays: Int = 5,
        showAll: Boolean = false,
    ) = wearTasksState(items, doneHere, today, dueSoonDays, showAll)

    private fun WearTasksState.names() =
        sections.associate { section -> section.group to section.items.map { it.name } }

    @Test
    fun openTasksAreGroupedLikeGrocysPageAndSortedByDueDate() {
        assertEquals(
            mapOf(
                WearTaskGroup.OVERDUE to listOf("Repair bike", "Mow the lawn"),
                WearTaskGroup.DUE_TODAY to listOf("Water plants"),
                WearTaskGroup.DUE_SOON to listOf("Clean gutters"),
                WearTaskGroup.NO_DATE to listOf("Buy seeds"),
            ),
            state().names(),
        )
    }

    @Test
    fun tasksDueLaterWaitUnderShowAll() {
        assertEquals(1, state().hiddenCount)

        val all = state(showAll = true)

        assertEquals(listOf("Paint fence"), all.names()[WearTaskGroup.LATER])
        assertEquals(WearTaskGroup.NO_DATE, all.sections[all.sections.size - 1].group)
    }

    @Test
    fun dueSoonFollowsTheUsersDays() {
        assertEquals(null, state(dueSoonDays = 0).names()[WearTaskGroup.DUE_SOON])
        assertEquals(2, state(dueSoonDays = 0).hiddenCount)
    }

    @Test
    fun whatWasCheckedOffHereStaysLastAndTheRestOfTheDoneIsHidden() {
        val checked = items.map { if (it.id == 1) it.copy(done = true) else it }

        val state = state(checked, doneHere = setOf(1, 7))

        assertEquals(WearTaskGroup.DONE, state.sections.last().group)
        assertEquals(listOf("Old task", "Mow the lawn"), state.names()[WearTaskGroup.DONE])
        assertEquals(listOf("Repair bike"), state.names()[WearTaskGroup.OVERDUE])
    }

    @Test
    fun aTaskUncheckedAgainGoesBackToItsGroup() {
        val state = state(doneHere = setOf(1))

        assertEquals(null, state.names()[WearTaskGroup.DONE])
        assertEquals(listOf("Repair bike", "Mow the lawn"), state.names()[WearTaskGroup.OVERDUE])
    }
}
