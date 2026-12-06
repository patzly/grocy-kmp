package com.patrickzedler.grocy.core.data.sync

import com.patrickzedler.grocy.core.data.batteries.BatteriesRepository
import com.patrickzedler.grocy.core.data.chores.ChoresRepository
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.recipes.MealPlanRepository
import com.patrickzedler.grocy.core.data.recipes.RecipesRepository
import com.patrickzedler.grocy.core.data.shoppinglist.ShoppingListRepository
import com.patrickzedler.grocy.core.data.tasks.TasksRepository
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntry
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntryType
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingList
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListItem
import com.patrickzedler.grocy.core.model.sync.DiscardedExecution
import com.patrickzedler.grocy.core.model.sync.PendingChange
import com.patrickzedler.grocy.core.model.sync.PendingChangeKind
import com.patrickzedler.grocy.core.model.sync.PendingOverview
import com.patrickzedler.grocy.core.model.sync.PendingTarget
import com.patrickzedler.grocy.core.model.sync.QueuedChargeCycle
import com.patrickzedler.grocy.core.model.sync.QueuedChoreExecution
import com.patrickzedler.grocy.core.model.sync.QueuedUndo
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.tasks.Task
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Everything done offline that waits to be sent, from every repository with a queue, and the
 * executions discarded meanwhile: what the page of pending changes shows and acts on.
 *
 * @param scope the app's scope, where [overview] is kept from app start, so the entries leading
 *   to the page show in the first frame.
 */
class PendingRepository(
    scope: CoroutineScope,
    private val shoppingLists: ShoppingListRepository,
    private val tasks: TasksRepository,
    private val mealPlan: MealPlanRepository,
    recipes: RecipesRepository,
    private val chores: ChoresRepository,
    private val batteries: BatteriesRepository,
    masterData: MasterDataRepository,
    private val discardedExecutions: DiscardedExecutionsRepository,
) {

    private val choreSources = combine(
        chores.queuedExecutions,
        chores.syncStates,
        chores.queuedUndos,
        chores.undoSyncStates,
        chores.current,
    ) { executions, sync, undos, undoSync, current ->
        QueueSources(
            executions = executions,
            sync = sync,
            undos = undos,
            undoSync = undoSync,
            names = current.associate { it.choreId to it.name },
        )
    }

    private val batterySources = combine(
        batteries.queuedChargeCycles,
        batteries.syncStates,
        batteries.queuedUndos,
        batteries.undoSyncStates,
        masterData.batteries,
    ) { cycles, sync, undos, undoSync, all ->
        QueueSources(
            executions = cycles,
            sync = sync,
            undos = undos,
            undoSync = undoSync,
            names = all.associate { it.id to it.name },
        )
    }

    private val mealPlanSources = combine(
        mealPlan.entries,
        mealPlan.syncStates,
        recipes.recipes,
        masterData.products,
    ) { entries, sync, recipeList, products ->
        MealPlanSources(
            entries = entries,
            sync = sync,
            recipeNames = recipeList.associate { it.id to it.name },
            productNames = products.associate { it.id to it.name },
        )
    }

    private val shoppingSources = combine(
        shoppingLists.items,
        shoppingLists.syncStates,
        shoppingLists.lists,
        shoppingLists.notesSyncStates,
    ) { items, sync, lists, notesSync -> ShoppingSources(items, sync, lists, notesSync) }

    private val taskSources = combine(tasks.tasks, tasks.syncStates, ::Pair)

    /** What waits and what was discarded, kept current from app start. */
    val overview: StateFlow<PendingOverview> = combine(
        combine(choreSources, batterySources, ::Pair),
        taskSources,
        mealPlanSources,
        shoppingSources,
        discardedExecutions.discarded,
    ) { (choreQueue, batteryQueue), (taskList, taskSync), meals, shopping, discarded ->
        pendingOverviewOf(
            PendingSources(
                choreExecutions = choreQueue.executions,
                choreSync = choreQueue.sync,
                choreUndos = choreQueue.undos,
                choreUndoSync = choreQueue.undoSync,
                choreNames = choreQueue.names,
                chargeCycles = batteryQueue.executions,
                chargeCycleSync = batteryQueue.sync,
                batteryUndos = batteryQueue.undos,
                batteryUndoSync = batteryQueue.undoSync,
                batteryNames = batteryQueue.names,
                tasks = taskList,
                taskSync = taskSync,
                mealPlan = meals,
                shopping = shopping,
                discarded = discarded,
            ),
        )
    }.stateIn(scope, SharingStarted.Eagerly, PendingOverview())

    /** Sends everything queued at once and returns when every attempt is done or failed. */
    suspend fun sendAll() = coroutineScope {
        launch { shoppingLists.sendPendingNow() }
        launch { tasks.sendPendingNow() }
        launch { mealPlan.sendPendingNow() }
        launch { chores.sendPendingNow() }
        launch { batteries.sendPendingNow() }
    }

    /** Forgets the change of [target] so it is never sent; what it changed is as before. */
    suspend fun discard(target: PendingTarget) {
        when (target) {
            is PendingTarget.ChoreExecution -> chores.cancelQueued(target.queueId)
            is PendingTarget.ChoreUndo -> chores.cancelQueuedUndo(target.executionId)
            is PendingTarget.ChargeCycle -> batteries.cancelQueued(target.queueId)
            is PendingTarget.ChargeCycleUndo -> batteries.cancelQueuedUndo(target.cycleId)
            is PendingTarget.Task -> tasks.discardPending(target.taskId)
            is PendingTarget.MealPlanEntry -> mealPlan.discardPending(target.entryId)
            is PendingTarget.ShoppingListItems -> shoppingLists.discardPendingDone(target.listId)
            is PendingTarget.ShoppingListNotes -> shoppingLists.discardPendingNotes(target.listId)
        }
    }

    /** The user saw the discarded executions [ids]. */
    suspend fun dismiss(ids: List<Long>) {
        discardedExecutions.dismiss(ids)
    }

    // A queue of executions or charge cycles with the names of what they track
    private class QueueSources<E>(
        val executions: List<E>,
        val sync: Map<Long, SyncState>,
        val undos: List<QueuedUndo>,
        val undoSync: Map<Int, SyncState>,
        val names: Map<Int, String>,
    )
}

/** The meal plan's entries with what names them. */
internal class MealPlanSources(
    val entries: List<MealPlanEntry> = emptyList(),
    val sync: Map<Int, SyncState> = emptyMap(),
    val recipeNames: Map<Int, String> = emptyMap(),
    val productNames: Map<Int, String> = emptyMap(),
)

/** The shopping lists and their items with what of them waits. */
internal class ShoppingSources(
    val items: List<ShoppingListItem> = emptyList(),
    val sync: Map<Int, SyncState> = emptyMap(),
    val lists: List<ShoppingList> = emptyList(),
    val notesSync: Map<Int, SyncState> = emptyMap(),
)

/** Every queue with what names its entries, what [pendingOverviewOf] is built from. */
internal class PendingSources(
    val choreExecutions: List<QueuedChoreExecution> = emptyList(),
    val choreSync: Map<Long, SyncState> = emptyMap(),
    val choreUndos: List<QueuedUndo> = emptyList(),
    val choreUndoSync: Map<Int, SyncState> = emptyMap(),
    val choreNames: Map<Int, String> = emptyMap(),
    val chargeCycles: List<QueuedChargeCycle> = emptyList(),
    val chargeCycleSync: Map<Long, SyncState> = emptyMap(),
    val batteryUndos: List<QueuedUndo> = emptyList(),
    val batteryUndoSync: Map<Int, SyncState> = emptyMap(),
    val batteryNames: Map<Int, String> = emptyMap(),
    val tasks: List<Task> = emptyList(),
    val taskSync: Map<Int, SyncState> = emptyMap(),
    val mealPlan: MealPlanSources = MealPlanSources(),
    val shopping: ShoppingSources = ShoppingSources(),
    val discarded: List<DiscardedExecution> = emptyList(),
)

/**
 * The changes waiting in [sources], named: executions and charge cycles with their time, tasks
 * and meal plan entries as done or undone, a list's check offs together and its notes; a sync
 * state missing means sending, which is what the queue does next.
 */
internal fun pendingOverviewOf(sources: PendingSources): PendingOverview {
    val changes = buildList {
        sources.choreExecutions.forEach { pending ->
            add(
                PendingChange(
                    target = PendingTarget.ChoreExecution(pending.queueId),
                    kind = if (pending.skipped) {
                        PendingChangeKind.CHORE_SKIPPED
                    } else {
                        PendingChangeKind.CHORE_DONE
                    },
                    name = sources.choreNames[pending.choreId],
                    time = pending.trackedTime,
                    sync = sources.choreSync[pending.queueId] ?: SyncState.SENDING,
                ),
            )
        }
        sources.choreUndos.forEach { undo ->
            add(
                PendingChange(
                    target = PendingTarget.ChoreUndo(undo.executionId),
                    kind = PendingChangeKind.CHORE_UNDONE,
                    name = sources.choreNames[undo.objectId],
                    sync = sources.choreUndoSync[undo.executionId] ?: SyncState.SENDING,
                ),
            )
        }
        sources.chargeCycles.forEach { pending ->
            add(
                PendingChange(
                    target = PendingTarget.ChargeCycle(pending.queueId),
                    kind = PendingChangeKind.BATTERY_CHARGED,
                    name = sources.batteryNames[pending.batteryId],
                    time = pending.trackedTime,
                    sync = sources.chargeCycleSync[pending.queueId] ?: SyncState.SENDING,
                ),
            )
        }
        sources.batteryUndos.forEach { undo ->
            add(
                PendingChange(
                    target = PendingTarget.ChargeCycleUndo(undo.executionId),
                    kind = PendingChangeKind.BATTERY_UNDONE,
                    name = sources.batteryNames[undo.objectId],
                    sync = sources.batteryUndoSync[undo.executionId] ?: SyncState.SENDING,
                ),
            )
        }
        val tasks = sources.tasks.associateBy { it.id }
        sources.taskSync.forEach { (taskId, sync) ->
            val task = tasks[taskId]
            add(
                PendingChange(
                    target = PendingTarget.Task(taskId),
                    kind = if (task?.done == true) {
                        PendingChangeKind.TASK_DONE
                    } else {
                        PendingChangeKind.TASK_UNDONE
                    },
                    name = task?.name,
                    time = task?.doneTimestamp?.takeIf { task.done },
                    sync = sync,
                ),
            )
        }
        val meals = sources.mealPlan
        val entries = meals.entries.associateBy { it.id }
        meals.sync.forEach { (entryId, sync) ->
            val entry = entries[entryId]
            add(
                PendingChange(
                    target = PendingTarget.MealPlanEntry(entryId),
                    kind = if (entry?.done == true) {
                        PendingChangeKind.MEAL_PLAN_DONE
                    } else {
                        PendingChangeKind.MEAL_PLAN_UNDONE
                    },
                    name = entry?.let { mealPlanName(it, meals) },
                    sync = sync,
                ),
            )
        }
        val shopping = sources.shopping
        val listNames = shopping.lists.associate { it.id to it.name }
        shopping.items.filter { it.id in shopping.sync }.groupBy { it.listId }
            .forEach { (listId, items) ->
                val states = items.mapNotNull { shopping.sync[it.id] }
                add(
                    PendingChange(
                        target = PendingTarget.ShoppingListItems(listId),
                        kind = PendingChangeKind.SHOPPING_LIST_ITEMS,
                        name = listNames[listId],
                        count = items.size,
                        sync = if (SyncState.FAILED in states) {
                            SyncState.FAILED
                        } else {
                            SyncState.SENDING
                        },
                    ),
                )
            }
        shopping.notesSync.forEach { (listId, sync) ->
            add(
                PendingChange(
                    target = PendingTarget.ShoppingListNotes(listId),
                    kind = PendingChangeKind.SHOPPING_LIST_NOTES,
                    name = listNames[listId],
                    sync = sync,
                ),
            )
        }
    }
    return PendingOverview(changes = changes, discarded = sources.discarded)
}

// What Grocy's meal plan shows as the entry's name
private fun mealPlanName(entry: MealPlanEntry, sources: MealPlanSources): String? =
    when (entry.type) {
        MealPlanEntryType.RECIPE -> entry.recipeId?.let { sources.recipeNames[it] }
        MealPlanEntryType.PRODUCT -> entry.productId?.let { sources.productNames[it] }
        MealPlanEntryType.NOTE -> entry.note
    }
