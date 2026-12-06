package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.data.chores.ChoresRepository
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.model.chores.choreTrackedTime
import com.patrickzedler.grocy.core.model.masterdata.ChorePeriodType
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.sync.TrackedExecution
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The chores of the watch: Grocy's overview as last downloaded with the users they are assigned
 * to, tracked like Grocy's main button of a row (the next schedule unless the user swapped the
 * buttons), offline through the queue.
 */
class WearChores(
    private val chores: ChoresRepository,
    private val masterData: MasterDataRepository,
) : WearDueSource {

    // The chores and users once per process, again only when the overview names unknown ones
    private var namesDownloaded = false

    private val assigns = masterData.serverConfig.combine(chores.currentUserId) { config, user ->
        user.takeIf { config.choresAssignments }
    }

    private val items: Flow<List<WearDueItem>> = combine(
        chores.current,
        chores.queuedExecutions,
        chores.syncStates,
        masterData.users,
        masterData.serverConfig,
    ) { current, queued, syncStates, users, config ->
        val names = users.associate { it.id to it.displayName }
        current.map { chore ->
            val waiting = queued.lastOrNull { it.choreId == chore.choreId }
            val assigned = chore.assignedUserId.takeIf { config.choresAssignments }
            WearDueItem(
                id = chore.choreId,
                name = chore.name,
                next = chore.nextEstimatedExecutionTime,
                lastTracked = chore.lastTrackedTime,
                dateOnly = chore.trackDateOnly,
                assignedUserId = assigned,
                assignedTo = assigned?.let(names::get),
                queued = waiting?.let {
                    WearQueued(it.skipped, syncStates[it.queueId] ?: SyncState.SENDING)
                },
            )
        }
    }

    override val data: Flow<WearDueData> = combine(
        items,
        masterData.userSettings,
        assigns,
    ) { items, settings, userId ->
        WearDueData(items, settings.choresDueSoonDays, userId)
    }

    override fun detail(id: Int): Flow<WearDueDetail?> = combine(
        items,
        chores.details(id),
        masterData.chores,
    ) { items, details, definitions ->
        items.firstOrNull { it.id == id }?.let { item ->
            WearDueDetail(
                item = item,
                lastDoneBy = details?.lastDoneByName,
                count = details?.trackedCount,
                // Like Grocy, which offers no skipping of chores without a schedule
                canSkip = item.next != null &&
                    definitions.firstOrNull { it.id == id }?.periodType !=
                    ChorePeriodType.MANUALLY,
            )
        }
    }

    override suspend fun refresh() {
        if (!namesDownloaded) {
            coroutineScope {
                launch { masterData.refreshChoresAndUsers() }
                chores.refresh()
            }
            namesDownloaded = true
        } else {
            chores.refresh()
            if (namesUnknown()) masterData.refreshChoresAndUsers()
        }
    }

    private suspend fun namesUnknown(): Boolean {
        val current = chores.current.first()
        val choreIds = masterData.chores.first().map { it.id }.toSet()
        val userIds = masterData.users.first().map { it.id }.toSet()
        return current.any {
            it.choreId !in choreIds || (it.assignedUserId != null && it.assignedUserId !in userIds)
        }
    }

    override suspend fun refreshDetail(id: Int) {
        chores.refreshDetails(id)
    }

    override suspend fun track(item: WearDueItem, skipped: Boolean, now: String): TrackedExecution {
        val swapped = masterData.userSettings.first().choresOverviewSwapTrackingButtons
        val trackedTime = choreTrackedTime(
            next = item.next,
            trackDateOnly = item.dateOnly,
            now = now,
            // Grocy skips the next schedule, its main button tracks that one unless swapped
            atNextSchedule = skipped || !swapped,
        )
        return chores.track(item.id, trackedTime, skipped = skipped)
    }

    override suspend fun undo(tracked: TrackedExecution, id: Int) {
        chores.undo(tracked, id)
    }
}
