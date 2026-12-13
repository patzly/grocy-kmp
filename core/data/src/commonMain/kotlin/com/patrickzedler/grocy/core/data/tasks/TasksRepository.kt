package com.patrickzedler.grocy.core.data.tasks

import androidx.room3.withWriteTransaction
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.sync.PendingFailures
import com.patrickzedler.grocy.core.data.sync.PendingRetry
import com.patrickzedler.grocy.core.data.sync.PendingSender
import com.patrickzedler.grocy.core.data.sync.ignoringServerErrors
import com.patrickzedler.grocy.core.data.util.ServerChanges
import com.patrickzedler.grocy.core.database.GrocyDatabase
import com.patrickzedler.grocy.core.database.PendingTaskDoneEntity
import com.patrickzedler.grocy.core.database.ServerValueEntity
import com.patrickzedler.grocy.core.database.toEntity
import com.patrickzedler.grocy.core.database.toModel
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.tasks.Task
import com.patrickzedler.grocy.core.network.GrocyApi
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Grocy's tasks, offline first: as last downloaded, also the done ones. Completing and undoing
 * work offline: stored at once and queued, sent once the server can be reached, only while the
 * server's task is not as the user chose already. Saving is online only and stores what the
 * server answers, deleting goes through
 * [com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository.deleteObject].
 *
 * @param scope where queued changes are sent, the app's scope.
 * @param connection the logged in server, null after a logout.
 * @param networkAvailable emits whenever the device gets a network, which sends the queue.
 * @param firstRetryDelay how long a change that failed waits for the next attempt, see
 *   [PendingSender]; null never retries by itself.
 */
class TasksRepository(
    private val api: GrocyApi,
    private val database: GrocyDatabase,
    scope: CoroutineScope,
    private val connection: suspend () -> ServerConnection?,
    networkAvailable: Flow<Unit> = emptyFlow(),
    firstRetryDelay: Duration? = PendingRetry.FIRST_DELAY,
    // One for all repositories, so downloads that start together ask the server once
    private val changes: ServerChanges = ServerChanges(api, database),
) {

    private val dao = database.taskDao()
    private val pendingDao = database.pendingDao()
    private val masterDataDao = database.masterDataDao()

    // Sending and storing downloads one at a time, so a download never overwrites a change that
    // is being sent
    private val mutex = Mutex()

    private val failures = PendingFailures<Int>()

    private val sender = PendingSender(
        scope = scope,
        networkAvailable = networkAvailable,
        firstRetryDelay = firstRetryDelay,
        failing = failures.isFailing,
    ) {
        val sent = mutex.withLock { sendPending(requireConnection()) }
        // What the server made of it, also of what it rejected, and what others changed
        if (sent) ignoringServerErrors { refresh() }
    }

    /** Every task, by name, done as the user last chose here. */
    val tasks: Flow<List<Task>> = dao.observeTasks().map { list -> list.map { it.toModel() } }

    /** The tasks whose completing or undoing the server has not taken yet, by id. */
    val syncStates: Flow<Map<Int, SyncState>> =
        failures.states(pendingDao.observePendingTaskDone().map { list -> list.map { it.taskId } })

    /** The logged in user, who Grocy's form assigns a new task to. */
    val currentUserId: Flow<Int?> =
        masterDataDao.observeServerValue(CURRENT_USER).map { it?.json?.toIntOrNull() }

    /**
     * Sends what was queued, then downloads the tasks, their categories and the logged in user;
     * what is still queued stays as the user chose.
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline.
     */
    suspend fun refresh(): Unit = mutex.withLock {
        val connection = requireConnection()
        sendPending(connection)
        changes.download("tasks", connection) {
            val (tasks, categories, user) = coroutineScope {
                val tasks = async { api.tasks(connection) }
                val categories = async { api.taskCategories(connection) }
                val user = async { api.currentUser(connection) }
                Triple(tasks.await(), categories.await(), user.await())
            }
            database.withWriteTransaction {
                val pending = pendingDao.pendingTaskDone().associateBy { it.taskId }
                dao.deleteTasks()
                dao.insertTasks(tasks.map { it.withPending(pending[it.id]).toEntity() })
                masterDataDao.deleteTaskCategories()
                masterDataDao.insertTaskCategories(categories.map { it.toEntity() })
                masterDataDao.upsertServerValue(ServerValueEntity(CURRENT_USER, user.id.toString()))
            }
        }
    }

    /**
     * Saves [task], a new one for the id of a new object, with the changed values of its
     * [userfields]; returns its id.
     *
     * @throws GrocyApiException if the server cannot be reached or rejects it.
     */
    suspend fun save(task: Task, userfields: Map<String, String?> = emptyMap()): Int {
        val connection = requireConnection()
        val id = api.saveTask(connection, task)
        if (userfields.isNotEmpty()) api.setUserfields(connection, TASKS, id, userfields)
        val saved = api.task(connection, id)
        mutex.withLock {
            val pending = pendingDao.pendingTaskDone().firstOrNull { it.taskId == id }
            dao.upsertTask(saved.withPending(pending).toEntity())
        }
        return id
    }

    /**
     * Grocy's "Mark task as completed" at [doneTime] ("YYYY-MM-DD HH:MM:SS"), offline too: stored
     * at once, sent in the background, queued until the server can be reached.
     */
    suspend fun complete(taskId: Int, doneTime: String) {
        setDone(taskId, done = true, doneTime = doneTime)
    }

    /** Grocy's "Undo task": it is to do again, offline too like [complete]. */
    suspend fun undo(taskId: Int) {
        setDone(taskId, done = false, doneTime = null)
    }

    private suspend fun setDone(taskId: Int, done: Boolean, doneTime: String?) {
        database.withWriteTransaction {
            val task = dao.task(taskId)?.toModel()
            // What the server has is what the task was before the first change queued
            val first = pendingDao.pendingTaskDoneOf(taskId)
            val previousTime = if (first != null) first.previousDoneTime else task?.doneTimestamp
            val pending = PendingTaskDoneEntity(
                taskId = taskId,
                done = done,
                doneTime = doneTime,
                previousDone = first?.previousDone ?: task?.done ?: !done,
                previousDoneTime = previousTime,
            )
            if (task != null) dao.upsertTask(task.withPending(pending).toEntity())
            pendingDao.upsertPendingTaskDone(pending)
        }
        failures.clear(taskId)
        sendPendingInBackground()
    }

    /** Forgets the completing or undoing of task [taskId] not sent yet; it is as before again. */
    suspend fun discardPending(taskId: Int) {
        mutex.withLock {
            database.withWriteTransaction {
                val pending = pendingDao.pendingTaskDoneOf(taskId) ?: return@withWriteTransaction
                dao.task(taskId)?.toModel()?.let { task ->
                    val previous = task.copy(
                        done = pending.previousDone,
                        doneTimestamp = pending.previousDoneTime,
                    )
                    dao.upsertTask(previous.toEntity())
                }
                pendingDao.deletePendingTaskDoneOf(taskId)
            }
        }
        failures.clear(taskId)
    }

    /** Sends what was queued in the background, e.g. at app start; offline it waits. */
    fun sendPendingInBackground() {
        sender.sendInBackground()
    }

    /** Sends what was queued and returns once that is done or failed, e.g. "Send now". */
    suspend fun sendPendingNow() {
        sender.sendNow()
    }

    /**
     * Replays the user's own completing and undoing against the server's current state: a task
     * that is as the user chose already is left as it is, so the time someone else completed it
     * stays; a task that is gone drops it. Returns whether there was anything to send.
     */
    private suspend fun sendPending(connection: ServerConnection): Boolean = failures.replay(
        pending = pendingDao.pendingTaskDone(),
        key = { it.taskId },
        send = { pending ->
            val task = api.task(connection, pending.taskId)
            when {
                task.done == pending.done -> Unit
                pending.done -> api.completeTask(connection, task.id, pending.doneTime.orEmpty())
                else -> api.undoTask(connection, task.id)
            }
        },
        remove = { pendingDao.deletePendingTaskDone(it.taskId, it.done, it.doneTime) },
    )

    private suspend fun requireConnection(): ServerConnection =
        connection() ?: throw GrocyApiException.Unauthorized()

    // What the user chose and the server has not taken yet goes first
    private fun Task.withPending(pending: PendingTaskDoneEntity?): Task = when {
        pending == null -> this
        pending.done -> copy(done = true, doneTimestamp = pending.doneTime)
        else -> copy(done = false, doneTimestamp = null)
    }

    private companion object {
        const val TASKS = "tasks"
        const val CURRENT_USER = MasterDataRepository.CURRENT_USER_ID
    }
}
