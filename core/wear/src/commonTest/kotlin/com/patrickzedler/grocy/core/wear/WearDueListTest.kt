package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.model.sync.SyncState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WearDueListTest {

    private val now = "2026-11-02 12:00:00"

    private fun item(id: Int, name: String, next: String?, assignedUserId: Int? = null) =
        WearDueItem(id = id, name = name, next = next, assignedUserId = assignedUserId)

    private val items = listOf(
        item(1, "Vacuum", "2026-11-01 08:00:00"),
        item(2, "Dishes", "2026-11-02 18:00:00"),
        item(3, "Bins", "2026-11-02 09:00:00"),
        item(4, "Windows", "2026-11-05 08:00:00"),
        item(5, "Gutters", "2026-12-01 08:00:00"),
        item(6, "Plants", null),
    )

    private fun list(
        data: WearDueData = WearDueData(items, dueSoonDays = 5),
        showAll: Boolean = false,
        onlyMine: Boolean = false,
    ) = wearDueList(data, now, showAll, onlyMine)

    private fun WearDueListState.names() =
        sections.associate { section -> section.group to section.items.map { it.name } }

    @Test
    fun whatIsDueIsGroupedLikeGrocysOverviewAndSortedByItsNextTime() {
        val list = list()

        assertEquals(
            mapOf(
                WearDueGroup.OVERDUE to listOf("Vacuum", "Bins"),
                WearDueGroup.DUE_TODAY to listOf("Dishes"),
                WearDueGroup.DUE_SOON to listOf("Windows"),
            ),
            list.names(),
        )
    }

    @Test
    fun whatIsNotDueAndWhatHasNoScheduleWaitUnderShowAll() {
        assertEquals(2, list().hiddenCount)

        val all = list(showAll = true)

        assertEquals(listOf("Gutters", "Plants"), all.names()[WearDueGroup.LATER])
        assertEquals(0, all.hiddenCount)
    }

    @Test
    fun dueSoonFollowsTheUsersDays() {
        val list = list(WearDueData(items, dueSoonDays = 0))

        assertNull(list.names()[WearDueGroup.DUE_SOON])
        assertEquals(3, list.hiddenCount)
    }

    @Test
    fun whatWasTrackedOfflineIsDoneAndComesLast() {
        val queued = WearQueued(skipped = false, sync = SyncState.FAILED)
        val data = WearDueData(
            items.map { if (it.id == 1) it.copy(queued = queued) else it },
            dueSoonDays = 5,
        )

        val list = list(data)

        assertEquals(listOf("Bins"), list.names()[WearDueGroup.OVERDUE])
        assertEquals(WearDueGroup.SENDING, list.sections.last().group)
        assertEquals(listOf("Vacuum"), list.names()[WearDueGroup.SENDING])
    }

    @Test
    fun assignedToMeKeepsOnlyTheUsersOwn() {
        val data = WearDueData(
            listOf(item(1, "Vacuum", now, assignedUserId = 1), item(2, "Bins", now, 2)),
            dueSoonDays = 5,
            currentUserId = 1,
        )

        val list = list(data, onlyMine = true)

        assertEquals(mapOf(WearDueGroup.DUE_TODAY to listOf("Vacuum")), list.names())
        assertEquals(true, list.onlyMine)
    }

    @Test
    fun withoutAssignmentsThereIsNoFilter() {
        val list = list(onlyMine = true)

        assertNull(list.onlyMine)
        assertEquals(listOf("Vacuum", "Bins"), list.names()[WearDueGroup.OVERDUE])
    }

    @Test
    fun anEmptyListIsLoadedButEmpty() {
        val list = list(WearDueData())

        assertEquals(emptyList(), list.sections)
        assertEquals(false, list.isLoading)
    }
}
