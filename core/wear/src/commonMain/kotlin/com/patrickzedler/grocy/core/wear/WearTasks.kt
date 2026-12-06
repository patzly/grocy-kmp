package com.patrickzedler.grocy.core.wear

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.tasks.TasksRepository
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.tasks.TaskDueStatus
import com.patrickzedler.grocy.core.model.tasks.taskDueStatusOf
import com.patrickzedler.grocy.core.model.text.grocyDateTimeOf
import com.patrickzedler.grocy.core.model.text.htmlToPlainText
import com.patrickzedler.grocy.core.model.text.localNowMillis
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The groups of the watch's tasks: Grocy's due statuses, the ones due later only under "Show
 * all", those without a date, and what was checked off on the list until it is left.
 */
enum class WearTaskGroup { OVERDUE, DUE_TODAY, DUE_SOON, LATER, NO_DATE, DONE }

/** A task as the watch shows it. */
data class WearTaskItem(
    val id: Int,
    val name: String,
    /** Grocy's "YYYY-MM-DD", null without one. */
    val dueDate: String? = null,
    val category: String? = null,
    /** The description as plain text, null without one. */
    val description: String? = null,
    val done: Boolean = false,
    /** Checked or unchecked here and not on the server yet. */
    val sync: SyncState? = null,
)

/** One group of the list with its tasks in their order. */
data class WearTaskSection(val group: WearTaskGroup, val items: List<WearTaskItem>)

/** The list of tasks. */
data class WearTasksState(
    val sections: List<WearTaskSection> = emptyList(),
    /** Nothing is stored and the first download has not answered yet. */
    val isLoading: Boolean = true,
    /** Nothing is stored and the download failed, e.g. without a network. */
    val isFailed: Boolean = false,
    val showsAll: Boolean = false,
    /** How many tasks wait under "Show all". */
    val hiddenCount: Int = 0,
)

/**
 * The tasks of the watch: Grocy's tasks as last downloaded with their categories, checked off
 * now and unchecked with Grocy's undo, offline through the queue of [TasksRepository].
 */
class WearTasks(
    private val tasks: TasksRepository,
    masterData: MasterDataRepository,
    private val now: () -> String = { grocyDateTimeOf(localNowMillis()) },
) {
    /** The tasks checked off since the list was opened, which it keeps at its end. */
    internal val doneHere = MutableStateFlow(emptySet<Int>())

    internal val items: Flow<List<WearTaskItem>> = combine(
        tasks.tasks,
        masterData.taskCategories,
        tasks.syncStates,
    ) { tasks, categories, syncStates ->
        val names = categories.associate { it.id to it.name }
        tasks.map { task ->
            WearTaskItem(
                id = task.id,
                name = task.name,
                dueDate = task.dueDate,
                category = task.categoryId?.let(names::get),
                description = task.description?.let(::htmlToPlainText)?.ifEmpty { null },
                done = task.done,
                sync = syncStates[task.id],
            )
        }
    }

    internal val dueSoonDays: Flow<Int> = masterData.userSettings.map { it.tasksDueSoonDays }

    /** @throws GrocyApiException e.g. when offline; what is stored stays. */
    internal suspend fun refresh() {
        tasks.refresh()
    }

    /** Grocy's "Mark task as completed" now or its "Undo task", offline too. */
    internal suspend fun setDone(id: Int, done: Boolean) {
        if (done) {
            doneHere.update { it + id }
            tasks.complete(id, now())
        } else {
            tasks.undo(id)
        }
    }
}

/**
 * The tasks of [items] on the day [today]: what is not done grouped like Grocy's tasks page and
 * sorted by due date, those due later only with [showAll], those without a date after them, the
 * ones checked off in [doneHere] last.
 */
internal fun wearTasksState(
    items: List<WearTaskItem>,
    doneHere: Set<Int>,
    today: Long,
    dueSoonDays: Int,
    showAll: Boolean,
): WearTasksState {
    val groups = items
        .filter { !it.done || it.id in doneHere }
        .groupBy { item ->
            when {
                item.done -> WearTaskGroup.DONE
                item.dueDate == null -> WearTaskGroup.NO_DATE
                else -> when (taskDueStatusOf(item.dueDate, today, dueSoonDays)) {
                    TaskDueStatus.OVERDUE -> WearTaskGroup.OVERDUE
                    TaskDueStatus.DUE_TODAY -> WearTaskGroup.DUE_TODAY
                    TaskDueStatus.DUE_SOON -> WearTaskGroup.DUE_SOON
                    null -> WearTaskGroup.LATER
                }
            }
        }
    val sections = WearTaskGroup.entries
        .filter { showAll || it != WearTaskGroup.LATER }
        .mapNotNull { group ->
            groups[group]?.let { tasks ->
                WearTaskSection(
                    group = group,
                    items = tasks.sortedWith(
                        compareBy<WearTaskItem, String?>(nullsLast()) { it.dueDate }
                            .thenBy { it.name.lowercase() },
                    ),
                )
            }
        }
    return WearTasksState(
        sections = sections,
        isLoading = false,
        showsAll = showAll,
        hiddenCount = if (showAll) 0 else groups[WearTaskGroup.LATER].orEmpty().size,
    )
}

/**
 * The list of tasks: a check mark completes a task now, taking it away is Grocy's undo; what was
 * checked off stays at the end, crossed out, until the list is left. Downloads the tasks when it
 * opens; offline the stored list stays.
 */
class WearTasksViewModel(
    private val source: WearTasks,
    private val today: () -> Long = ::todayEpochDay,
) : ViewModel() {

    private val showAll = MutableStateFlow(false)

    // Null until the first download answered, then whether it worked
    private val downloaded = MutableStateFlow<Boolean?>(null)

    val state: StateFlow<WearTasksState> = combine(
        source.items,
        source.doneHere,
        source.dueSoonDays,
        showAll,
        downloaded,
    ) { items, doneHere, dueSoonDays, showAll, downloaded ->
        val empty = items.isEmpty()
        wearTasksState(items, doneHere, today(), dueSoonDays, showAll).copy(
            isLoading = empty && downloaded == null,
            isFailed = empty && downloaded == false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = WearTasksState(),
    )

    init {
        // What was checked off when the list was open last is gone from it now
        source.doneHere.value = emptySet()
        viewModelScope.launch {
            downloaded.value = try {
                source.refresh()
                true
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException) {
                false
            }
        }
    }

    fun setShowAll(showAll: Boolean) {
        this.showAll.value = showAll
    }

    fun setDone(id: Int, done: Boolean) {
        viewModelScope.launch { source.setDone(id, done) }
    }
}

/** The detail page of task [id]: its description, and checking it off or back. */
class WearTaskViewModel(private val source: WearTasks, private val id: Int) : ViewModel() {

    /** Null while loading or when the task is gone. */
    val task: StateFlow<WearTaskItem?> = source.items
        .map { items -> items.firstOrNull { it.id == id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    fun setDone(done: Boolean) {
        viewModelScope.launch { source.setDone(id, done) }
    }
}

private const val STOP_TIMEOUT_MILLIS = 5_000L
