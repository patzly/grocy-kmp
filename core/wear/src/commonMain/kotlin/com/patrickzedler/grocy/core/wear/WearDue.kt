package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.model.chores.ChoreDueStatus
import com.patrickzedler.grocy.core.model.chores.choreDueStatusOf
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.sync.TrackedExecution
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlinx.coroutines.flow.Flow

/**
 * The groups of the watch's chores and batteries: Grocy's due statuses, the rest only under "Show
 * all", and what was tracked offline at the end.
 */
enum class WearDueGroup { OVERDUE, DUE_TODAY, DUE_SOON, LATER, SENDING }

/** What was tracked of an item offline and waits to be sent. */
data class WearQueued(val skipped: Boolean, val sync: SyncState)

/** A chore or battery as the watch shows it. */
data class WearDueItem(
    val id: Int,
    val name: String,
    /** Grocy's next time ("YYYY-MM-DD HH:MM:SS"), null without a schedule. */
    val next: String? = null,
    /** When it was done or charged last, null for never. */
    val lastTracked: String? = null,
    /** The chore tracks dates only, so its times show no time of day. */
    val dateOnly: Boolean = false,
    val assignedUserId: Int? = null,
    /** The name of [assignedUserId], null while it is unknown. */
    val assignedTo: String? = null,
    val queued: WearQueued? = null,
)

/** One group of the list with its items in their order. */
data class WearDueSection(val group: WearDueGroup, val items: List<WearDueItem>)

/** The list of chores or batteries. */
data class WearDueListState(
    val sections: List<WearDueSection> = emptyList(),
    /** Nothing is stored and the first download has not answered yet. */
    val isLoading: Boolean = true,
    /** Nothing is stored and the download failed, e.g. without a network. */
    val isFailed: Boolean = false,
    val showsAll: Boolean = false,
    /** Grocy's "Assigned to me", null when the server assigns nothing. */
    val onlyMine: Boolean? = null,
    /** How many items wait under "Show all". */
    val hiddenCount: Int = 0,
)

/** What the detail page of a chore or battery shows. */
data class WearDueDetail(
    val item: WearDueItem,
    /** Who did a chore last, as the server names them. */
    val lastDoneBy: String? = null,
    /** Executions of a chore, charge cycles of a battery; null until downloaded. */
    val count: Int? = null,
    /** Grocy's "Skip", for scheduled chores only. */
    val canSkip: Boolean = false,
)

/** What the list of an area is built from, as the database has it. */
data class WearDueData(
    val items: List<WearDueItem> = emptyList(),
    val dueSoonDays: Int = 0,
    /** The logged in user while the server assigns chores, otherwise null. */
    val currentUserId: Int? = null,
)

/**
 * Chores or batteries for the watch's shared list and detail pages: the database's state, the
 * downloads the pages need and Grocy's bookings, which work offline through the queue.
 */
interface WearDueSource {
    val data: Flow<WearDueData>

    fun detail(id: Int): Flow<WearDueDetail?>

    /** @throws GrocyApiException e.g. when offline; what is stored stays. */
    suspend fun refresh()

    /** @throws GrocyApiException e.g. when offline; what is stored stays. */
    suspend fun refreshDetail(id: Int)

    /**
     * Tracks [item] like Grocy's main button at [now], or skips its next schedule.
     *
     * @throws GrocyApiException if the server rejects it.
     */
    suspend fun track(item: WearDueItem, skipped: Boolean, now: String): TrackedExecution

    /** @throws GrocyApiException if the server rejects it. */
    suspend fun undo(tracked: TrackedExecution, id: Int)
}

/**
 * The list of [data] at [now] ("YYYY-MM-DD HH:MM:SS"): what is due grouped like Grocy's overview
 * and sorted by its next time, the rest only with [showAll], only the user's own with [onlyMine]
 * (when the server assigns), what was tracked offline last.
 */
internal fun wearDueList(
    data: WearDueData,
    now: String,
    showAll: Boolean,
    onlyMine: Boolean,
): WearDueListState {
    val assigns = data.currentUserId != null
    val groups = data.items
        .filter { !onlyMine || !assigns || it.assignedUserId == data.currentUserId }
        .groupBy { wearDueGroupOf(it, now, data.dueSoonDays) }
    val sections = WearDueGroup.entries
        .filter { showAll || it != WearDueGroup.LATER }
        .mapNotNull { group ->
            groups[group]?.let { items ->
                WearDueSection(
                    group = group,
                    items = items.sortedWith(
                        compareBy<WearDueItem, String?>(nullsLast()) { it.next }
                            .thenBy { it.name.lowercase() },
                    ),
                )
            }
        }
    return WearDueListState(
        sections = sections,
        isLoading = false,
        showsAll = showAll,
        onlyMine = onlyMine.takeIf { assigns },
        hiddenCount = if (showAll) 0 else groups[WearDueGroup.LATER].orEmpty().size,
    )
}

private fun wearDueGroupOf(item: WearDueItem, now: String, dueSoonDays: Int): WearDueGroup =
    if (item.queued != null) {
        WearDueGroup.SENDING
    } else {
        when (choreDueStatusOf(item.next, now, dueSoonDays)) {
            ChoreDueStatus.OVERDUE -> WearDueGroup.OVERDUE
            ChoreDueStatus.DUE_TODAY -> WearDueGroup.DUE_TODAY
            ChoreDueStatus.DUE_SOON -> WearDueGroup.DUE_SOON
            null -> WearDueGroup.LATER
        }
    }
