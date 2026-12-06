package com.patrickzedler.grocy.core.data.sync

import com.patrickzedler.grocy.core.model.recipes.MealPlanEntry
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntryType
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingList
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListItem
import com.patrickzedler.grocy.core.model.sync.DiscardedExecution
import com.patrickzedler.grocy.core.model.sync.ExecutionKind
import com.patrickzedler.grocy.core.model.sync.PendingChange
import com.patrickzedler.grocy.core.model.sync.PendingChangeKind
import com.patrickzedler.grocy.core.model.sync.PendingGroup
import com.patrickzedler.grocy.core.model.sync.PendingTarget
import com.patrickzedler.grocy.core.model.sync.QueuedChargeCycle
import com.patrickzedler.grocy.core.model.sync.QueuedChoreExecution
import com.patrickzedler.grocy.core.model.sync.QueuedUndo
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.tasks.Task
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PendingOverviewTest {

    @Test
    fun nothingQueuedIsEmpty() {
        val overview = pendingOverviewOf(PendingSources())

        assertTrue(overview.isEmpty)
        assertEquals(0, overview.count)
        assertFalse(overview.hasFailed)
    }

    @Test
    fun choreExecutionsAndUndosAreNamedWithTheirTime() {
        val overview = pendingOverviewOf(
            PendingSources(
                choreExecutions = listOf(
                    QueuedChoreExecution(5, 1, "2026-12-05 10:00:00"),
                    QueuedChoreExecution(6, 3, "2026-12-05 11:00:00", skipped = true),
                ),
                choreSync = mapOf(5L to SyncState.FAILED),
                choreUndos = listOf(QueuedUndo(executionId = 12, objectId = 1)),
                choreNames = mapOf(1 to "Vacuum", 3 to "Water plants"),
            ),
        )

        assertEquals(
            listOf(
                PendingChange(
                    target = PendingTarget.ChoreExecution(5),
                    kind = PendingChangeKind.CHORE_DONE,
                    name = "Vacuum",
                    time = "2026-12-05 10:00:00",
                    sync = SyncState.FAILED,
                ),
                PendingChange(
                    target = PendingTarget.ChoreExecution(6),
                    kind = PendingChangeKind.CHORE_SKIPPED,
                    name = "Water plants",
                    time = "2026-12-05 11:00:00",
                ),
                PendingChange(
                    target = PendingTarget.ChoreUndo(12),
                    kind = PendingChangeKind.CHORE_UNDONE,
                    name = "Vacuum",
                ),
            ),
            overview.changes,
        )
        assertTrue(overview.hasFailed)
    }

    @Test
    fun chargeCyclesAndTheirUndosAreNamed() {
        val overview = pendingOverviewOf(
            PendingSources(
                chargeCycles = listOf(QueuedChargeCycle(7, 1, "2026-12-05 09:00:00")),
                batteryUndos = listOf(QueuedUndo(executionId = 22, objectId = 1)),
                batteryUndoSync = mapOf(22 to SyncState.FAILED),
                batteryNames = mapOf(1 to "Remote"),
            ),
        )

        assertEquals(
            listOf(
                PendingChange(
                    target = PendingTarget.ChargeCycle(7),
                    kind = PendingChangeKind.BATTERY_CHARGED,
                    name = "Remote",
                    time = "2026-12-05 09:00:00",
                ),
                PendingChange(
                    target = PendingTarget.ChargeCycleUndo(22),
                    kind = PendingChangeKind.BATTERY_UNDONE,
                    name = "Remote",
                    sync = SyncState.FAILED,
                ),
            ),
            overview.changes,
        )
    }

    @Test
    fun tasksAreDoneOrUndoneAsTheyAreHere() {
        val overview = pendingOverviewOf(
            PendingSources(
                tasks = listOf(
                    Task(1, "Mow the lawn", done = true, doneTimestamp = "2026-12-05 12:00:00"),
                    Task(3, "Old task", done = false),
                    Task(4, "Not queued", done = true),
                ),
                taskSync = mapOf(1 to SyncState.SENDING, 3 to SyncState.FAILED),
            ),
        )

        assertEquals(
            listOf(
                PendingChange(
                    target = PendingTarget.Task(1),
                    kind = PendingChangeKind.TASK_DONE,
                    name = "Mow the lawn",
                    time = "2026-12-05 12:00:00",
                ),
                PendingChange(
                    target = PendingTarget.Task(3),
                    kind = PendingChangeKind.TASK_UNDONE,
                    name = "Old task",
                    sync = SyncState.FAILED,
                ),
            ),
            overview.changes,
        )
    }

    @Test
    fun mealPlanEntriesAreNamedLikeTheMealPlan() {
        val overview = pendingOverviewOf(
            PendingSources(
                mealPlan = MealPlanSources(
                    entries = listOf(
                        MealPlanEntry(1, "2026-12-05", MealPlanEntryType.RECIPE, recipeId = 2),
                        MealPlanEntry(
                            id = 2,
                            day = "2026-12-05",
                            type = MealPlanEntryType.PRODUCT,
                            productId = 1,
                            done = true,
                        ),
                        MealPlanEntry(3, "2026-12-05", MealPlanEntryType.NOTE, note = "Eat out"),
                    ),
                    sync = mapOf(
                        1 to SyncState.SENDING,
                        2 to SyncState.SENDING,
                        3 to SyncState.SENDING,
                    ),
                    recipeNames = mapOf(2 to "Pancakes"),
                    productNames = mapOf(1 to "Milk"),
                ),
            ),
        )

        assertEquals(
            listOf("Pancakes", "Milk", "Eat out"),
            overview.changes.map { it.name },
        )
        assertEquals(
            listOf(
                PendingChangeKind.MEAL_PLAN_UNDONE,
                PendingChangeKind.MEAL_PLAN_DONE,
                PendingChangeKind.MEAL_PLAN_UNDONE,
            ),
            overview.changes.map { it.kind },
        )
    }

    @Test
    fun checkOffsOfAListCountTogetherAndFailWithOneOfThem() {
        val overview = pendingOverviewOf(
            PendingSources(
                shopping = ShoppingSources(
                    items = listOf(
                        ShoppingListItem(5, 1, null, "a", 1.0, null, true),
                        ShoppingListItem(6, 1, null, "b", 1.0, null, true),
                        ShoppingListItem(7, 2, null, "c", 1.0, null, false),
                        ShoppingListItem(8, 2, null, "d", 1.0, null, false),
                    ),
                    sync = mapOf(
                        5 to SyncState.SENDING,
                        6 to SyncState.FAILED,
                        7 to SyncState.SENDING,
                    ),
                    lists = listOf(
                        ShoppingList(1, "Supermarket"),
                        ShoppingList(2, "Hardware store"),
                    ),
                    notesSync = mapOf(2 to SyncState.SENDING),
                ),
            ),
        )

        assertEquals(
            listOf(
                PendingChange(
                    target = PendingTarget.ShoppingListItems(1),
                    kind = PendingChangeKind.SHOPPING_LIST_ITEMS,
                    name = "Supermarket",
                    count = 2,
                    sync = SyncState.FAILED,
                ),
                PendingChange(
                    target = PendingTarget.ShoppingListItems(2),
                    kind = PendingChangeKind.SHOPPING_LIST_ITEMS,
                    name = "Hardware store",
                ),
                PendingChange(
                    target = PendingTarget.ShoppingListNotes(2),
                    kind = PendingChangeKind.SHOPPING_LIST_NOTES,
                    name = "Hardware store",
                ),
            ),
            overview.changes,
        )
        // Every check off counts
        assertEquals(4, overview.count)
    }

    @Test
    fun groupsFollowThePagesOrderAndLeaveOutEmptyOnes() {
        val overview = pendingOverviewOf(
            PendingSources(
                tasks = listOf(Task(1, "Mow the lawn", done = true)),
                taskSync = mapOf(1 to SyncState.SENDING),
                choreExecutions = listOf(QueuedChoreExecution(5, 1, "2026-12-05 10:00:00")),
            ),
        )

        assertEquals(
            listOf(PendingGroup.CHORES, PendingGroup.TASKS),
            overview.groups.map { it.first },
        )
    }

    @Test
    fun discardedExecutionsAloneAreNotEmpty() {
        val discarded = DiscardedExecution(
            id = 1,
            kind = ExecutionKind.CHORE,
            objectId = 1,
            name = "Vacuum",
            trackedTime = "2026-12-05 10:00:00",
            serverLastTracked = "2026-12-05 09:30:00",
        )

        val overview = pendingOverviewOf(PendingSources(discarded = listOf(discarded)))

        assertFalse(overview.isEmpty)
        assertEquals(0, overview.count)
        assertEquals(listOf(discarded), overview.discarded)
    }
}
