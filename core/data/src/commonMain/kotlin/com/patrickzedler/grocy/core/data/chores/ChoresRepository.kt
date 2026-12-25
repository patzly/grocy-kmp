package com.patrickzedler.grocy.core.data.chores

import androidx.room3.withWriteTransaction
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.sync.DiscardedExecutionsRepository
import com.patrickzedler.grocy.core.data.sync.PendingFailures
import com.patrickzedler.grocy.core.data.sync.PendingRetry
import com.patrickzedler.grocy.core.data.sync.PendingSender
import com.patrickzedler.grocy.core.data.sync.ignoringServerErrors
import com.patrickzedler.grocy.core.data.sync.isRejectedForGood
import com.patrickzedler.grocy.core.data.sync.sendingWhileReachable
import com.patrickzedler.grocy.core.data.util.ServerChanges
import com.patrickzedler.grocy.core.database.GrocyDatabase
import com.patrickzedler.grocy.core.database.PendingChoreExecutionEntity
import com.patrickzedler.grocy.core.database.PendingExecutionUndoEntity
import com.patrickzedler.grocy.core.database.ServerValueEntity
import com.patrickzedler.grocy.core.database.pendingChoreExecutionEntity
import com.patrickzedler.grocy.core.database.toEntity
import com.patrickzedler.grocy.core.database.toModel
import com.patrickzedler.grocy.core.database.userfieldValues
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.chores.ChoreDetails
import com.patrickzedler.grocy.core.model.chores.ChoreExecution
import com.patrickzedler.grocy.core.model.chores.CurrentChore
import com.patrickzedler.grocy.core.model.sync.DiscardedExecution
import com.patrickzedler.grocy.core.model.sync.ExecutionKind
import com.patrickzedler.grocy.core.model.sync.QueuedChoreExecution
import com.patrickzedler.grocy.core.model.sync.QueuedExecutionReplay
import com.patrickzedler.grocy.core.model.sync.QueuedUndo
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.sync.TrackedExecution
import com.patrickzedler.grocy.core.model.sync.knownLastTrackedOf
import com.patrickzedler.grocy.core.model.sync.queuedExecutionReplayOf
import com.patrickzedler.grocy.core.model.sync.withoutQueued
import com.patrickzedler.grocy.core.network.GrocyApi
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Grocy's chores, offline first: its overview, journal and overview cards as last downloaded.
 * Tracking and undoing work offline: what the server cannot take now is queued with its time and
 * sent once the server can be reached; an execution someone else tracked meanwhile discards it
 * ([DiscardedExecutionsRepository]), so nothing is done twice, as does one the server refuses.
 * Rescheduling is online only. The next execution is always what the server computed, never
 * computed here.
 *
 * @param scope where queued changes are sent, the app's scope.
 * @param connection the logged in server, null after a logout.
 * @param networkAvailable emits whenever the device gets a network, which sends the queue.
 * @param firstRetryDelay how long a change that failed waits for the next attempt, see
 *   [PendingSender]; null never retries by itself.
 */
class ChoresRepository(
    private val api: GrocyApi,
    private val database: GrocyDatabase,
    scope: CoroutineScope,
    private val connection: suspend () -> ServerConnection?,
    networkAvailable: Flow<Unit> = emptyFlow(),
    firstRetryDelay: Duration? = PendingRetry.FIRST_DELAY,
    // One for all repositories, so downloads that start together ask the server once
    private val changes: ServerChanges = ServerChanges(api, database),
) {

    private val dao = database.choreDao()
    private val pendingDao = database.pendingDao()
    private val masterDataDao = database.masterDataDao()

    /** The active chores with when they are due, by name. */
    val current: Flow<List<CurrentChore>> =
        dao.observeCurrent().map { list -> list.map { it.toModel() } }

    // Tracking and sending one at a time, so nothing queued is sent twice or overtaken
    private val mutex = Mutex()

    private val executionFailures = PendingFailures<Long>()
    private val undoFailures = PendingFailures<Int>()

    // Queue entries sent meanwhile with the execution they became, so a late undo still finds them
    private val sentFromQueue = mutableMapOf<Long, Int>()

    private val sender = PendingSender(
        scope = scope,
        networkAvailable = networkAvailable,
        firstRetryDelay = firstRetryDelay,
        failing = combine(executionFailures.isFailing, undoFailures.isFailing) { a, b -> a || b },
    ) {
        val choreIds = mutex.withLock { sendPending(requireConnection()) }
        choreIds.forEach { afterChange(it) }
    }

    /** The executions tracked offline and not sent yet, in the order they were tracked. */
    val queuedExecutions: Flow<List<QueuedChoreExecution>> =
        pendingDao.observePendingChoreExecutions().map { list -> list.map { it.toModel() } }

    /**
     * [current] without the chores tracked offline: done until the server has the execution,
     * what summaries, notifications and the calendar count.
     */
    val currentNotQueued: Flow<List<CurrentChore>> =
        combine(current, queuedExecutions) { chores, queued -> chores.withoutQueued(queued) }

    /** Where each queued execution stands, by its queue id. */
    val syncStates: Flow<Map<Long, SyncState>> = executionFailures.states(
        pendingDao.observePendingChoreExecutions().map { list -> list.map { it.id } },
    )

    /** The undos of sent executions queued offline. */
    val queuedUndos: Flow<List<QueuedUndo>> =
        pendingDao.observePendingUndos(KIND).map { list -> list.map { it.toModel() } }

    /** The executions whose undo the server has not taken yet, by execution id. */
    val undoSyncStates: Flow<Map<Int, SyncState>> = undoFailures.states(
        pendingDao.observePendingUndos(KIND).map { list -> list.map { it.executionId } },
    )

    /** The logged in user, who Grocy's "assigned to me" and "Done by" mean. */
    val currentUserId: Flow<Int?> =
        masterDataDao.observeServerValue(CURRENT_USER).map { it?.json?.toIntOrNull() }

    /** The journal since [since] ("YYYY-MM-DD", everything without), newest first. */
    fun executions(since: String?): Flow<List<ChoreExecution>> =
        dao.observeExecutions(since.orEmpty()).map { list -> list.map { it.toModel() } }

    /** Chore [choreId]'s overview card, null until it was downloaded once. */
    fun details(choreId: Int): Flow<ChoreDetails?> =
        dao.observeDetails(choreId).map { it?.toModel() }

    /**
     * Sends what was queued, then downloads the overview and the logged in user.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline.
     */
    suspend fun refresh() {
        val connection = requireConnection()
        mutex.withLock { sendPending(connection) }
        changes.download("chores", connection) { download(connection) }
    }

    private suspend fun download(connection: ServerConnection) {
        val (chores, user) = coroutineScope {
            val chores = async { api.currentChores(connection) }
            val user = async { api.currentUser(connection) }
            chores.await() to user.await()
        }
        database.withWriteTransaction {
            dao.deleteCurrent()
            dao.insertCurrent(chores.map { it.toEntity() })
            masterDataDao.upsertServerValue(ServerValueEntity(CURRENT_USER, user.id.toString()))
        }
    }

    /** Downloads the journal since [since] ("YYYY-MM-DD", everything without). */
    suspend fun refreshExecutions(since: String?) {
        changes.download("chore_executions $since", requireConnection()) {
            val executions = api.choreExecutions(requireConnection(), since)
            database.withWriteTransaction {
                val undone = pendingDao.pendingUndos(KIND).map { it.executionId }.toSet()
                dao.deleteExecutions(since.orEmpty())
                dao.insertExecutions(
                    executions.map { it.copy(undone = it.undone || it.id in undone).toEntity() },
                )
            }
        }
    }

    /** Downloads chore [choreId]'s overview card. */
    suspend fun refreshDetails(choreId: Int) {
        changes.download("chore_details $choreId", requireConnection()) {
            val details = api.choreDetails(requireConnection(), choreId)
            dao.upsertDetails(details.toEntity())
        }
    }

    /**
     * Tracks an execution of chore [choreId] at [trackedTime] (Grocy's tracked time) with the
     * changed values of its [userfields]. Sent at once when the server can be reached and nothing
     * of the chore waits before it, otherwise queued: [TrackedExecution.Sent] has the id [undo]
     * takes, [TrackedExecution.Queued] the one [cancelQueued] takes.
     *
     * @throws GrocyApiException if the server rejects it.
     */
    suspend fun track(
        choreId: Int,
        trackedTime: String,
        doneByUserId: Int? = null,
        skipped: Boolean = false,
        userfields: Map<String, String?> = emptyMap(),
    ): TrackedExecution {
        val connection = requireConnection()
        val tracked = mutex.withLock {
            val queued = pendingDao.pendingChoreExecutions().filter { it.choreId == choreId }
            val sent = if (queued.isEmpty()) {
                sendingWhileReachable {
                    send(connection, choreId, trackedTime, doneByUserId, skipped, userfields)
                }
            } else {
                null
            }
            sent?.let { TrackedExecution.Sent(it) } ?: TrackedExecution.Queued(
                pendingDao.insertPendingChoreExecution(
                    pendingChoreExecutionEntity(
                        choreId = choreId,
                        trackedTime = trackedTime,
                        doneByUserId = doneByUserId,
                        skipped = skipped,
                        userfields = userfields,
                        knownLastTracked = knownLastTrackedOf(
                            downloaded = dao.current(choreId)?.lastTrackedTime,
                            queued = queued.map { it.trackedTime },
                        ),
                    ),
                ),
            )
        }
        if (tracked is TrackedExecution.Sent) afterChange(choreId) else sendPendingInBackground()
        return tracked
    }

    /**
     * Undoes what [track] did: Grocy's undo once it was sent, also when that happened from the
     * queue meanwhile; forgetting it while it is still queued.
     *
     * @throws GrocyApiException if the server rejects it.
     */
    suspend fun undo(tracked: TrackedExecution, choreId: Int) {
        val id = when (tracked) {
            is TrackedExecution.Sent -> tracked.id
            is TrackedExecution.Queued -> mutex.withLock {
                val isQueued = pendingDao.pendingChoreExecutions().any { it.id == tracked.queueId }
                if (isQueued) pendingDao.deletePendingChoreExecution(tracked.queueId)
                sentFromQueue[tracked.queueId].takeUnless { isQueued }
            } ?: return
        }
        undo(id, choreId)
    }

    /** Forgets the execution queued as [queueId] before it was sent. */
    suspend fun cancelQueued(queueId: Long) {
        mutex.withLock { pendingDao.deletePendingChoreExecution(queueId) }
    }

    /**
     * Grocy's "Undo" of execution [executionId] of chore [choreId]; queued when the server cannot
     * be reached, the journal shows it undone meanwhile.
     *
     * @throws GrocyApiException if the server rejects it.
     */
    suspend fun undo(executionId: Int, choreId: Int) {
        val connection = requireConnection()
        val sent = mutex.withLock {
            val sent = sendingWhileReachable { sendUndo(connection, executionId) } != null
            if (!sent) {
                database.withWriteTransaction {
                    pendingDao.upsertPendingUndo(
                        PendingExecutionUndoEntity(KIND, executionId, choreId),
                    )
                    dao.execution(executionId)?.let { dao.upsertExecution(it.copy(undone = true)) }
                }
            }
            sent
        }
        if (sent) afterChange(choreId) else sendPendingInBackground()
    }

    /** Forgets the undo of execution [id] not sent yet; it is not undone again. */
    suspend fun cancelQueuedUndo(id: Int) {
        mutex.withLock {
            database.withWriteTransaction {
                pendingDao.deletePendingUndo(KIND, id)
                dao.execution(id)?.let { dao.upsertExecution(it.copy(undone = false)) }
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
        choreId: Int,
        trackedTime: String,
        doneByUserId: Int?,
        skipped: Boolean,
        userfields: Map<String, String?>,
    ): Int {
        val execution = api.trackChore(connection, choreId, trackedTime, doneByUserId, skipped)
        dao.upsertExecution(execution.toEntity())
        if (userfields.isNotEmpty()) {
            api.setUserfields(connection, CHORES_LOG, execution.id, userfields)
        }
        return execution.id
    }

    private suspend fun sendUndo(connection: ServerConnection, executionId: Int) {
        api.undoChoreExecution(connection, executionId)
        ignoringServerErrors {
            dao.upsertExecution(api.choreExecution(connection, executionId).toEntity())
        }
    }

    /**
     * Replays the queue against the server's current state: first the undos, then the executions
     * in the order they were tracked. An execution is sent only while the server has none newer
     * than the one the device knew when it was tracked; otherwise someone else did it meanwhile
     * and it is discarded, with a notice. Returns the chores that changed.
     */
    private suspend fun sendPending(connection: ServerConnection): Set<Int> {
        val undos = pendingDao.pendingUndos(KIND)
        undoFailures.replay(
            pending = undos,
            key = { it.executionId },
            send = { sendUndo(connection, it.executionId) },
            remove = { pendingDao.deletePendingUndo(KIND, it.executionId) },
        )
        val executions = pendingDao.pendingChoreExecutions()
        executionFailures.replay(
            pending = executions,
            key = { it.id },
            send = { replay(connection, it) },
            remove = { pendingDao.deletePendingChoreExecution(it.id) },
        )
        return (undos.map { it.objectId } + executions.map { it.choreId }).toSet()
    }

    private suspend fun replay(connection: ServerConnection, pending: PendingChoreExecutionEntity) {
        val details = api.choreDetails(connection, pending.choreId)
        val replay = queuedExecutionReplayOf(
            knownLastTracked = pending.knownLastTracked,
            serverLastTracked = details.lastTracked,
            trackedTime = pending.trackedTime,
        )
        when (replay) {
            QueuedExecutionReplay.SEND -> {
                val execution = try {
                    api.trackChore(
                        connection,
                        pending.choreId,
                        pending.trackedTime,
                        pending.doneByUserId,
                        pending.skipped,
                    )
                } catch (e: GrocyApiException.HttpError) {
                    if (!e.isRejectedForGood) throw e
                    noticeRefusal(connection, pending, e.serverMessage)
                    return
                }
                dao.upsertExecution(execution.toEntity())
                sentFromQueue[pending.id] = execution.id
                val userfields = pending.userfieldValues()
                // Sent is sent: the queue entry must go even when its userfields fail, or the
                // next attempt would find the execution and drop them anyway
                if (userfields.isNotEmpty()) {
                    ignoringServerErrors {
                        api.setUserfields(connection, CHORES_LOG, execution.id, userfields)
                    }
                }
            }
            QueuedExecutionReplay.ALREADY_SENT -> Unit
            QueuedExecutionReplay.DISCARD -> pendingDao.insertDiscardedExecution(
                DiscardedExecution(
                    id = 0,
                    kind = ExecutionKind.CHORE,
                    objectId = pending.choreId,
                    name = dao.current(pending.choreId)?.name,
                    trackedTime = pending.trackedTime,
                    serverLastTracked = checkNotNull(details.lastTracked),
                    serverDoneBy = details.lastDoneByName,
                ).toEntity(),
            )
        }
    }

    /** Keeps why the server refused [pending], e.g. the product it consumes is not in stock. */
    private suspend fun noticeRefusal(
        connection: ServerConnection,
        pending: PendingChoreExecutionEntity,
        serverMessage: String?,
    ) {
        // Grocy before 4.8 tracks the chore first and fails then, which is no refusal
        val replay = queuedExecutionReplayOf(
            knownLastTracked = pending.knownLastTracked,
            serverLastTracked = api.choreDetails(connection, pending.choreId).lastTracked,
            trackedTime = pending.trackedTime,
        )
        if (replay == QueuedExecutionReplay.ALREADY_SENT) return
        pendingDao.insertDiscardedExecution(
            DiscardedExecution(
                id = 0,
                kind = ExecutionKind.CHORE,
                objectId = pending.choreId,
                name = dao.current(pending.choreId)?.name,
                trackedTime = pending.trackedTime,
                serverLastTracked = null,
                serverMessage = serverMessage,
            ).toEntity(),
        )
    }

    /** Grocy's "Reschedule next execution"; both null is its "Reset". */
    suspend fun reschedule(choreId: Int, date: String?, assignedUserId: Int?) {
        api.rescheduleChore(requireConnection(), choreId, date, assignedUserId)
        afterChange(choreId)
    }

    /** Prints chore [choreId]'s grocycode on the server's label printer. */
    suspend fun printLabel(choreId: Int) {
        api.printChoreLabel(requireConnection(), choreId)
    }

    /**
     * What the server computed from a change; a failed download never fails the change, which
     * would invite doing it twice. The next refresh gets it.
     */
    private suspend fun afterChange(choreId: Int) {
        ignoringServerErrors {
            val connection = requireConnection()
            download(connection)
            refreshDetails(choreId)
        }
    }

    private suspend fun requireConnection(): ServerConnection =
        connection() ?: throw GrocyApiException.Unauthorized()

    private companion object {
        val KIND = ExecutionKind.CHORE.name
        const val CHORES_LOG = "chores_log"
        const val CURRENT_USER = MasterDataRepository.CURRENT_USER_ID
    }
}
