package com.patrickzedler.grocy.core.model.sync

/** The areas of the page of what waits to be sent, in its order. */
enum class PendingGroup { CHORES, BATTERIES, TASKS, MEAL_PLAN, SHOPPING_LIST }

/** What a change made offline is. */
enum class PendingChangeKind(val group: PendingGroup) {
    CHORE_DONE(PendingGroup.CHORES),
    CHORE_SKIPPED(PendingGroup.CHORES),
    CHORE_UNDONE(PendingGroup.CHORES),
    BATTERY_CHARGED(PendingGroup.BATTERIES),
    BATTERY_UNDONE(PendingGroup.BATTERIES),
    TASK_DONE(PendingGroup.TASKS),
    TASK_UNDONE(PendingGroup.TASKS),
    MEAL_PLAN_DONE(PendingGroup.MEAL_PLAN),
    MEAL_PLAN_UNDONE(PendingGroup.MEAL_PLAN),

    /** Items of one list checked off or on, counted. */
    SHOPPING_LIST_ITEMS(PendingGroup.SHOPPING_LIST),
    SHOPPING_LIST_NOTES(PendingGroup.SHOPPING_LIST),
}

/** What discarding a change forgets: the queue entry it was stored as. */
sealed interface PendingTarget {
    data class ChoreExecution(val queueId: Long) : PendingTarget

    data class ChoreUndo(val executionId: Int) : PendingTarget

    data class ChargeCycle(val queueId: Long) : PendingTarget

    data class ChargeCycleUndo(val cycleId: Int) : PendingTarget

    data class Task(val taskId: Int) : PendingTarget

    data class MealPlanEntry(val entryId: Int) : PendingTarget

    /** Every check off of the list. */
    data class ShoppingListItems(val listId: Int) : PendingTarget

    data class ShoppingListNotes(val listId: Int) : PendingTarget
}

/**
 * A change made offline the server has not taken yet: what ([kind]) of [name] at [time]
 * ("YYYY-MM-DD HH:MM:SS", null where the change has none), [count] of them for check offs of a
 * list, and where it stands.
 */
data class PendingChange(
    val target: PendingTarget,
    val kind: PendingChangeKind,
    val name: String?,
    val time: String? = null,
    val count: Int = 1,
    val sync: SyncState = SyncState.SENDING,
)

/**
 * Everything that waits to be sent and the executions that were discarded, for the page of what
 * waits, the entries leading there and the watch.
 */
data class PendingOverview(
    val changes: List<PendingChange> = emptyList(),
    val discarded: List<DiscardedExecution> = emptyList(),
) {
    /** The changes by area, in the page's order, only areas with changes. */
    val groups: List<Pair<PendingGroup, List<PendingChange>>>
        get() = PendingGroup.entries.mapNotNull { group ->
            changes.filter { it.kind.group == group }.takeIf { it.isNotEmpty() }
                ?.let { group to it }
        }

    /** How many changes wait, every check off counted. */
    val count: Int
        get() = changes.sumOf { it.count }

    /** The last attempt to send something failed. */
    val hasFailed: Boolean
        get() = changes.any { it.sync == SyncState.FAILED }

    /** Nothing waits and nothing was discarded: the page has nothing to show. */
    val isEmpty: Boolean
        get() = changes.isEmpty() && discarded.isEmpty()
}
