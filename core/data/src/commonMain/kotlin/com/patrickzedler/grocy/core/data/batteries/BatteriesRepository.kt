package com.patrickzedler.grocy.core.data.batteries

import androidx.room3.withWriteTransaction
import com.patrickzedler.grocy.core.data.sync.DiscardedExecutionsRepository
import com.patrickzedler.grocy.core.data.sync.PendingFailures
import com.patrickzedler.grocy.core.data.sync.PendingRetry
import com.patrickzedler.grocy.core.data.sync.PendingSender
import com.patrickzedler.grocy.core.data.sync.ignoringServerErrors
import com.patrickzedler.grocy.core.data.sync.sendingWhileReachable
import com.patrickzedler.grocy.core.data.util.ServerChanges
import com.patrickzedler.grocy.core.database.GrocyDatabase
import com.patrickzedler.grocy.core.database.PendingChargeCycleEntity
import com.patrickzedler.grocy.core.database.PendingExecutionUndoEntity
import com.patrickzedler.grocy.core.database.pendingChargeCycleEntity
import com.patrickzedler.grocy.core.database.toEntity
import com.patrickzedler.grocy.core.database.toModel
import com.patrickzedler.grocy.core.database.userfieldValues
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.batteries.BatteryChargeCycle
import com.patrickzedler.grocy.core.model.batteries.BatteryDetails
import com.patrickzedler.grocy.core.model.batteries.CurrentBattery
import com.patrickzedler.grocy.core.model.sync.DiscardedExecution
import com.patrickzedler.grocy.core.model.sync.ExecutionKind
import com.patrickzedler.grocy.core.model.sync.QueuedChargeCycle
import com.patrickzedler.grocy.core.model.sync.QueuedExecutionReplay
import com.patrickzedler.grocy.core.model.sync.QueuedUndo
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.sync.TrackedExecution
import com.patrickzedler.grocy.core.model.sync.knownLastTrackedOf
import com.patrickzedler.grocy.core.model.sync.queuedExecutionReplayOf
import com.patrickzedler.grocy.core.model.sync.withoutQueuedCycles
import com.patrickzedler.grocy.core.network.GrocyApi
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Grocy's batteries, offline first: its overview, journal and overview cards as last downloaded.
 * Tracking and undoing work offline: what the server cannot take now is queued with its time and
 * sent once the server can be reached; a charge cycle someone else tracked meanwhile discards it
 * ([DiscardedExecutionsRepository]), so nothing is tracked twice. The next charge cycle is always
 * what the server computed, never computed here.
 *
 * @param scope where queued changes are sent, the app's scope.
 * @param connection the logged in server, null after a logout.
 * @param networkAvailable emits whenever the device gets a network, which sends the queue.
 * @param firstRetryDelay how long a change that failed waits for the next attempt, see
 *   [PendingSender]; null never retries by itself.
 */
class BatteriesRepository(
    private val api: GrocyApi,
    private val database: GrocyDatabase,
    scope: CoroutineScope,
    private val connection: suspend () -> ServerConnection?,
    networkAvailable: Flow<Unit> = emptyFlow(),
    firstRetryDelay: Duration? = PendingRetry.FIRST_DELAY,
    // One for all repositories, so downloads that start together ask the server once
    private val changes: ServerChanges = ServerChanges(api, database),
) {

    private val dao = database.batteryDao()
    private val pendingDao = database.pendingDao()
    private val masterDataDao = database.masterDataDao()

    /** The active batteries with when they are due. */
    val current: Flow<List<CurrentBattery>> =
        dao.observeCurrent().map { list -> list.map { it.toModel() } }

    // Tracking and sending one at a time, so nothing queued is sent twice or overtaken
    private val mutex = Mutex()

    private val cycleFailures = PendingFailures<Long>()
    private val undoFailures = PendingFailures<Int>()

    // Queue entries sent meanwhile with the charge cycles they became, for a late undo
    private val sentFromQueue = mutableMapOf<Long, Int>()

    private val sender = PendingSender(
        scope = scope,
        networkAvailable = networkAvailable,
        firstRetryDelay = firstRetryDelay,
        failing = combine(cycleFailures.isFailing, undoFailures.isFailing) { a, b -> a || b },
    ) {
        val batteryIds = mutex.withLock { sendPending(requireConnection()) }
        batteryIds.forEach { afterChange(it) }
    }

    /** The charge cycles tracked offline and not sent yet, in the order they were tracked. */
    val queuedChargeCycles: Flow<List<QueuedChargeCycle>> =
        pendingDao.observePendingChargeCycles().map { list -> list.map { it.toModel() } }

    /**
     * [current] without the batteries tracked offline: charged until the server has the charge
     * cycle, what summaries, notifications and the calendar count.
     */
    val currentNotQueued: Flow<List<CurrentBattery>> =
        combine(current, queuedChargeCycles) { batteries, queued ->
            batteries.withoutQueuedCycles(queued)
        }

    /** Where each queued charge cycle stands, by its queue id. */
    val syncStates: Flow<Map<Long, SyncState>> = cycleFailures.states(
        pendingDao.observePendingChargeCycles().map { list -> list.map { it.id } },
    )

    /** The undos of sent charge cycles queued offline. */
    val queuedUndos: Flow<List<QueuedUndo>> =
        pendingDao.observePendingUndos(KIND).map { list -> list.map { it.toModel() } }

    /** The charge cycles whose undo the server has not taken yet, by charge cycle id. */
    val undoSyncStates: Flow<Map<Int, SyncState>> = undoFailures.states(
        pendingDao.observePendingUndos(KIND).map { list -> list.map { it.executionId } },
    )

    /** The journal since [since] ("YYYY-MM-DD", everything without), newest first. */
    fun chargeCycles(since: String?): Flow<List<BatteryChargeCycle>> =
        dao.observeChargeCycles(since.orEmpty()).map { list -> list.map { it.toModel() } }

    /** Battery [batteryId]'s overview card, null until it was downloaded once. */
    fun details(batteryId: Int): Flow<BatteryDetails?> =
        dao.observeDetails(batteryId).map { it?.toModel() }

    /**
     * Sends what was queued, then downloads the overview and the batteries it names.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline.
     */
    suspend fun refresh() {
        val connection = requireConnection()
        mutex.withLock { sendPending(connection) }
        changes.download("batteries", connection) { download(connection) }
    }

    private suspend fun download(connection: ServerConnection) {
        val (current, batteries) = coroutineScope {
            val current = async { api.currentBatteries(connection) }
            val batteries = async { api.batteries(connection) }
            current.await() to batteries.await()
        }
        database.withWriteTransaction {
            dao.deleteCurrent()
            dao.insertCurrent(current.map { it.toEntity() })
            masterDataDao.deleteBatteries()
            masterDataDao.insertBatteries(batteries.map { it.toEntity() })
        }
    }

    /** Downloads the journal since [since] ("YYYY-MM-DD", everything without). */
    suspend fun refreshChargeCycles(since: String?) {
        changes.download("charge_cycles $since", requireConnection()) {
            val cycles = api.batteryChargeCycles(requireConnection(), since)
            database.withWriteTransaction {
                val undone = pendingDao.pendingUndos(KIND).map { it.executionId }.toSet()
                dao.deleteChargeCycles(since.orEmpty())
                dao.insertChargeCycles(
                    cycles.map { it.copy(undone = it.undone || it.id in undone).toEntity() },
                )
            }
        }
    }

    /** Downloads battery [batteryId]'s overview card. */
    suspend fun refreshDetails(batteryId: Int) {
        changes.download("battery_details $batteryId", requireConnection()) {
            dao.upsertDetails(api.batteryDetails(requireConnection(), batteryId).toEntity())
        }
    }

    /**
     * Grocy's "Track charge cycle" of battery [batteryId] at [trackedTime] with the changed values
     * of its [userfields]. Sent at once when the server can be reached and nothing of the battery
     * waits before it, otherwise queued: [TrackedExecution.Sent] has the id [undo] takes,
     * [TrackedExecution.Queued] the one [cancelQueued] takes.
     *
     * @throws GrocyApiException if the server rejects it.
     */
    suspend fun track(
        batteryId: Int,
        trackedTime: String,
        userfields: Map<String, String?> = emptyMap(),
    ): TrackedExecution {
        val connection = requireConnection()
        val tracked = mutex.withLock {
            val queued = pendingDao.pendingChargeCycles().filter { it.batteryId == batteryId }
            val sent = if (queued.isEmpty()) {
                sendingWhileReachable { send(connection, batteryId, trackedTime, userfields) }
            } else {
                null
            }
            sent?.let { TrackedExecution.Sent(it) } ?: TrackedExecution.Queued(
                pendingDao.insertPendingChargeCycle(
                    pendingChargeCycleEntity(
                        batteryId = batteryId,
                        trackedTime = trackedTime,
                        userfields = userfields,
                        knownLastTracked = knownLastTrackedOf(
                            downloaded = dao.current(batteryId)?.lastTrackedTime,
                            queued = queued.map { it.trackedTime },
                        ),
                    ),
                ),
            )
        }
        if (tracked is TrackedExecution.Sent) afterChange(batteryId) else sendPendingInBackground()
        return tracked
    }

    /**
     * Undoes what [track] did: Grocy's undo once it was sent, also when that happened from the
     * queue meanwhile; forgetting it while it is still queued.
     *
     * @throws GrocyApiException if the server rejects it.
     */
    suspend fun undo(tracked: TrackedExecution, batteryId: Int) {
        val id = when (tracked) {
            is TrackedExecution.Sent -> tracked.id
            is TrackedExecution.Queued -> mutex.withLock {
                val isQueued = pendingDao.pendingChargeCycles().any { it.id == tracked.queueId }
                if (isQueued) pendingDao.deletePendingChargeCycle(tracked.queueId)
                sentFromQueue[tracked.queueId].takeUnless { isQueued }
            } ?: return
        }
        undo(id, batteryId)
    }

    /** Forgets the charge cycle queued as [queueId] before it was sent. */
    suspend fun cancelQueued(queueId: Long) {
        mutex.withLock { pendingDao.deletePendingChargeCycle(queueId) }
    }

    /**
     * Grocy's "Undo charge cycle" of charge cycle [cycleId] of battery [batteryId]; queued when
     * the server cannot be reached, the journal shows it undone meanwhile.
     *
     * @throws GrocyApiException if the server rejects it.
     */
    suspend fun undo(cycleId: Int, batteryId: Int) {
        val connection = requireConnection()
        val sent = mutex.withLock {
            val sent = sendingWhileReachable { sendUndo(connection, cycleId) } != null
            if (!sent) {
                database.withWriteTransaction {
                    pendingDao.upsertPendingUndo(
                        PendingExecutionUndoEntity(KIND, cycleId, batteryId),
                    )
                    dao.chargeCycle(cycleId)?.let { dao.upsertChargeCycle(it.copy(undone = true)) }
                }
            }
            sent
        }
        if (sent) afterChange(batteryId) else sendPendingInBackground()
    }

    /** Forgets the undo of charge cycle [id] not sent yet; it is not undone again. */
    suspend fun cancelQueuedUndo(id: Int) {
        mutex.withLock {
            database.withWriteTransaction {
                pendingDao.deletePendingUndo(KIND, id)
                dao.chargeCycle(id)?.let { dao.upsertChargeCycle(it.copy(undone = false)) }
            }
        }
        undoFailures.clear(id)
    }

    /** Sends what was queued in the background, e.g. at app start; offline it waits. */
    fun sendPendingInBackground() {
        sender.sendInBackground()
    }

    /** Sends what was queued and returns once that is done or failed, e.g. "Send now". */
    suspend fun sendPendingNow() {
        sender.sendNow()
    }

    private suspend fun send(
        connection: ServerConnection,
        batteryId: Int,
        trackedTime: String,
        userfields: Map<String, String?>,
    ): Int {
        val cycle = api.trackChargeCycle(connection, batteryId, trackedTime)
        dao.upsertChargeCycle(cycle.toEntity())
        if (userfields.isNotEmpty()) {
            api.setUserfields(connection, CHARGE_CYCLES, cycle.id, userfields)
        }
        return cycle.id
    }

    private suspend fun sendUndo(connection: ServerConnection, cycleId: Int) {
        api.undoChargeCycle(connection, cycleId)
        ignoringServerErrors {
            dao.upsertChargeCycle(api.batteryChargeCycle(connection, cycleId).toEntity())
        }
    }

    /**
     * Replays the queue against the server's current state: first the undos, then the charge
     * cycles in the order they were tracked. A charge cycle is sent only while the server has
     * none newer than the one the device knew when it was tracked; otherwise someone else
     * tracked it meanwhile and it is discarded, with a notice. Returns the batteries that changed.
     */
    private suspend fun sendPending(connection: ServerConnection): Set<Int> {
        val undos = pendingDao.pendingUndos(KIND)
        undoFailures.replay(
            pending = undos,
            key = { it.executionId },
            send = { sendUndo(connection, it.executionId) },
            remove = { pendingDao.deletePendingUndo(KIND, it.executionId) },
        )
        val cycles = pendingDao.pendingChargeCycles()
        cycleFailures.replay(
            pending = cycles,
            key = { it.id },
            send = { replay(connection, it) },
            remove = { pendingDao.deletePendingChargeCycle(it.id) },
        )
        return (undos.map { it.objectId } + cycles.map { it.batteryId }).toSet()
    }

    private suspend fun replay(connection: ServerConnection, pending: PendingChargeCycleEntity) {
        val details = api.batteryDetails(connection, pending.batteryId)
        val replay = queuedExecutionReplayOf(
            knownLastTracked = pending.knownLastTracked,
            serverLastTracked = details.lastCharged,
            trackedTime = pending.trackedTime,
        )
        when (replay) {
            QueuedExecutionReplay.SEND -> {
                val cycle = api.trackChargeCycle(connection, pending.batteryId, pending.trackedTime)
                dao.upsertChargeCycle(cycle.toEntity())
                sentFromQueue[pending.id] = cycle.id
                val userfields = pending.userfieldValues()
                // Sent is sent: the queue entry must go even when its userfields fail, or the
                // next attempt would find the charge cycle and drop them anyway
                if (userfields.isNotEmpty()) {
                    ignoringServerErrors {
                        api.setUserfields(connection, CHARGE_CYCLES, cycle.id, userfields)
                    }
                }
            }
            QueuedExecutionReplay.ALREADY_SENT -> Unit
            QueuedExecutionReplay.DISCARD -> pendingDao.insertDiscardedExecution(
                DiscardedExecution(
                    id = 0,
                    kind = ExecutionKind.BATTERY,
                    objectId = pending.batteryId,
                    name = masterDataDao.observeBatteries().first()
                        .firstOrNull { it.id == pending.batteryId }?.name,
                    trackedTime = pending.trackedTime,
                    serverLastTracked = checkNotNull(details.lastCharged),
                ).toEntity(),
            )
        }
    }

    /** Prints battery [batteryId]'s grocycode on the server's label printer. */
    suspend fun printLabel(batteryId: Int) {
        api.printBatteryLabel(requireConnection(), batteryId)
    }

    /**
     * What the server computed from a change; a failed download never fails the change, which
     * would invite doing it twice. The next refresh gets it.
     */
    private suspend fun afterChange(batteryId: Int) {
        ignoringServerErrors {
            download(requireConnection())
            refreshDetails(batteryId)
        }
    }

    private suspend fun requireConnection(): ServerConnection =
        connection() ?: throw GrocyApiException.Unauthorized()

    private companion object {
        val KIND = ExecutionKind.BATTERY.name
        const val CHARGE_CYCLES = "battery_charge_cycles"
    }
}
