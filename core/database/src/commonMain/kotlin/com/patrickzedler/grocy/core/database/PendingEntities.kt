package com.patrickzedler.grocy.core.database

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.patrickzedler.grocy.core.model.sync.DiscardedExecution
import com.patrickzedler.grocy.core.model.sync.ExecutionKind
import com.patrickzedler.grocy.core.model.sync.QueuedChargeCycle
import com.patrickzedler.grocy.core.model.sync.QueuedChoreExecution
import com.patrickzedler.grocy.core.model.sync.QueuedUndo

/**
 * The user's own "Mark task as completed" ([done]) at [doneTime] or "Undo task", kept until the
 * server took it: it works offline and is sent once the server can be reached again.
 */
@Entity(tableName = "pending_task_done")
data class PendingTaskDoneEntity(
    @PrimaryKey @ColumnInfo(name = "task_id") val taskId: Int,
    val done: Boolean,
    @ColumnInfo(name = "done_time") val doneTime: String?,
    /** What the task was before the user's first change, which discarding it brings back. */
    @ColumnInfo(name = "previous_done") val previousDone: Boolean = !done,
    @ColumnInfo(name = "previous_done_time") val previousDoneTime: String? = null,
)

/** The user's own "Mark this item as done" ([done]) or "... as undone" of a meal plan entry. */
@Entity(tableName = "pending_meal_plan_done")
data class PendingMealPlanDoneEntity(
    @PrimaryKey @ColumnInfo(name = "entry_id") val entryId: Int,
    val done: Boolean,
    /** What the entry was before the user's first change, which discarding it brings back. */
    @ColumnInfo(name = "previous_done") val previousDone: Boolean = !done,
)

/**
 * A chore execution tracked offline, sent once the server can be reached; [knownLastTracked] is
 * the last execution the device knew then, a newer one on the server discards it.
 */
@Entity(tableName = "pending_chore_executions")
data class PendingChoreExecutionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "chore_id") val choreId: Int,
    @ColumnInfo(name = "tracked_time") val trackedTime: String,
    @ColumnInfo(name = "done_by_user_id") val doneByUserId: Int?,
    val skipped: Boolean,
    val userfields: String,
    @ColumnInfo(name = "known_last_tracked") val knownLastTracked: String?,
)

/** A battery charge cycle tracked offline, like [PendingChoreExecutionEntity]. */
@Entity(tableName = "pending_charge_cycles")
data class PendingChargeCycleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "battery_id") val batteryId: Int,
    @ColumnInfo(name = "tracked_time") val trackedTime: String,
    val userfields: String,
    @ColumnInfo(name = "known_last_tracked") val knownLastTracked: String?,
)

/**
 * The undo of a chore execution or charge cycle the server has ([executionId], of chore or
 * battery [objectId]), done offline and sent once the server can be reached.
 */
@Entity(tableName = "pending_execution_undos", primaryKeys = ["kind", "execution_id"])
data class PendingExecutionUndoEntity(
    val kind: String,
    @ColumnInfo(name = "execution_id") val executionId: Int,
    @ColumnInfo(name = "object_id") val objectId: Int,
)

/** Maps the undo of a sent execution or charge cycle to the model. */
fun PendingExecutionUndoEntity.toModel() = QueuedUndo(executionId, objectId)

/** An execution or charge cycle tracked offline that was not sent, until the user saw it. */
@Entity(tableName = "discarded_executions")
data class DiscardedExecutionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    @ColumnInfo(name = "object_id") val objectId: Int,
    val name: String?,
    @ColumnInfo(name = "tracked_time") val trackedTime: String,
    /** Null when the server refused it. */
    @ColumnInfo(name = "server_last_tracked") val serverLastTracked: String?,
    @ColumnInfo(name = "server_done_by") val serverDoneBy: String?,
    @ColumnInfo(name = "server_message") val serverMessage: String? = null,
)

/** The execution's userfields as stored, for the replay. */
fun PendingChoreExecutionEntity.userfieldValues(): Map<String, String?> =
    decodeUserfieldValues(userfields)

fun PendingChargeCycleEntity.userfieldValues(): Map<String, String?> =
    decodeUserfieldValues(userfields)

fun pendingChoreExecutionEntity(
    choreId: Int,
    trackedTime: String,
    doneByUserId: Int?,
    skipped: Boolean,
    userfields: Map<String, String?>,
    knownLastTracked: String?,
) = PendingChoreExecutionEntity(
    choreId = choreId,
    trackedTime = trackedTime,
    doneByUserId = doneByUserId,
    skipped = skipped,
    userfields = encodeUserfieldValues(userfields),
    knownLastTracked = knownLastTracked,
)

fun pendingChargeCycleEntity(
    batteryId: Int,
    trackedTime: String,
    userfields: Map<String, String?>,
    knownLastTracked: String?,
) = PendingChargeCycleEntity(
    batteryId = batteryId,
    trackedTime = trackedTime,
    userfields = encodeUserfieldValues(userfields),
    knownLastTracked = knownLastTracked,
)

fun PendingChoreExecutionEntity.toModel() =
    QueuedChoreExecution(id, choreId, trackedTime, doneByUserId, skipped)

fun PendingChargeCycleEntity.toModel() = QueuedChargeCycle(id, batteryId, trackedTime)

fun DiscardedExecution.toEntity() = DiscardedExecutionEntity(
    id = id,
    kind = kind.name,
    objectId = objectId,
    name = name,
    trackedTime = trackedTime,
    serverLastTracked = serverLastTracked,
    serverDoneBy = serverDoneBy,
    serverMessage = serverMessage,
)

/** Null for a kind a newer app version stored. */
fun DiscardedExecutionEntity.toModel(): DiscardedExecution? {
    val kind = ExecutionKind.entries.firstOrNull { it.name == kind } ?: return null
    return DiscardedExecution(
        id = id,
        kind = kind,
        objectId = objectId,
        name = name,
        trackedTime = trackedTime,
        serverLastTracked = serverLastTracked,
        serverDoneBy = serverDoneBy,
        serverMessage = serverMessage,
    )
}
