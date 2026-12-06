package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.data.batteries.BatteriesRepository
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.sync.TrackedExecution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The batteries of the watch: Grocy's overview as last downloaded, a charge cycle tracked now,
 * offline through the queue.
 */
class WearBatteries(
    private val batteries: BatteriesRepository,
    private val masterData: MasterDataRepository,
) : WearDueSource {

    private val items: Flow<List<WearDueItem>> = combine(
        batteries.current,
        batteries.queuedChargeCycles,
        batteries.syncStates,
        masterData.batteries,
    ) { current, queued, syncStates, definitions ->
        val names = definitions.associate { it.id to it.name }
        // The overview's download brings the names along, a battery without one is gone
        current.mapNotNull { battery ->
            val name = names[battery.batteryId] ?: return@mapNotNull null
            val waiting = queued.lastOrNull { it.batteryId == battery.batteryId }
            WearDueItem(
                id = battery.batteryId,
                name = name,
                next = battery.nextEstimatedChargeTime,
                lastTracked = battery.lastTrackedTime,
                queued = waiting?.let {
                    WearQueued(skipped = false, syncStates[it.queueId] ?: SyncState.SENDING)
                },
            )
        }
    }

    override val data: Flow<WearDueData> =
        combine(items, masterData.userSettings) { items, settings ->
            WearDueData(items, settings.batteriesDueSoonDays)
        }

    override fun detail(id: Int): Flow<WearDueDetail?> =
        combine(items, batteries.details(id)) { items, details ->
            items.firstOrNull { it.id == id }?.let {
                WearDueDetail(item = it, count = details?.chargeCyclesCount)
            }
        }

    override suspend fun refresh() {
        batteries.refresh()
    }

    override suspend fun refreshDetail(id: Int) {
        batteries.refreshDetails(id)
    }

    override suspend fun track(item: WearDueItem, skipped: Boolean, now: String): TrackedExecution =
        batteries.track(item.id, now)

    override suspend fun undo(tracked: TrackedExecution, id: Int) {
        batteries.undo(tracked, id)
    }
}
