package com.patrickzedler.grocy.core.model.sync

import com.patrickzedler.grocy.core.model.batteries.CurrentBattery
import com.patrickzedler.grocy.core.model.chores.CurrentChore

/** What tracking is about: a chore's execution or a battery's charge cycle. */
enum class ExecutionKind { CHORE, BATTERY }

/** What tracking a chore or a battery did: sent at once, or queued while offline. */
sealed interface TrackedExecution {
    /** The server took it as execution or charge cycle [id], which its undo takes. */
    data class Sent(val id: Int) : TrackedExecution

    /** Waiting to be sent as queue entry [queueId], which cancelling it takes. */
    data class Queued(val queueId: Long) : TrackedExecution
}

/**
 * A chore execution tracked offline and not sent yet, at [trackedTime] ("YYYY-MM-DD HH:MM:SS"),
 * done by [doneByUserId] (the logged in user without), [skipped] like Grocy's "Skip".
 */
data class QueuedChoreExecution(
    val queueId: Long,
    val choreId: Int,
    val trackedTime: String,
    val doneByUserId: Int? = null,
    val skipped: Boolean = false,
)

/** A battery charge cycle tracked offline at [trackedTime] and not sent yet. */
data class QueuedChargeCycle(
    val queueId: Long,
    val batteryId: Int,
    val trackedTime: String,
)

/** The undo of execution or charge cycle [executionId] of chore or battery [objectId], queued. */
data class QueuedUndo(val executionId: Int, val objectId: Int)

/**
 * An execution or charge cycle tracked offline at [trackedTime] that was not sent: the server
 * got another one of [name] at [serverLastTracked] meanwhile, by [serverDoneBy] for chores, or
 * refused it ([serverLastTracked] is null then) with [serverMessage], e.g. because the product
 * the chore consumes is not in stock.
 */
data class DiscardedExecution(
    val id: Long,
    val kind: ExecutionKind,
    val objectId: Int,
    val name: String?,
    val trackedTime: String,
    val serverLastTracked: String?,
    val serverDoneBy: String? = null,
    val serverMessage: String? = null,
)

/** What happens to a queued execution or charge cycle once the server can be reached. */
enum class QueuedExecutionReplay {
    /** Nothing was tracked since: it is sent with its own time. */
    SEND,

    /** It is there already: an earlier attempt reached the server, its answer did not. */
    ALREADY_SENT,

    /** Someone else tracked it meanwhile: sending it would do it twice. */
    DISCARD,
}

/**
 * What happens to an execution or charge cycle tracked offline at [trackedTime], when the last
 * one the device knew at that moment was at [knownLastTracked] and the server's last one now is
 * at [serverLastTracked] (both null without any; undone ones never count, like Grocy's). A
 * newer one on the server means someone else tracked it meanwhile, unless it is this one.
 * Times are Grocy's "YYYY-MM-DD HH:MM:SS"; a date alone means its start.
 */
fun queuedExecutionReplayOf(
    knownLastTracked: String?,
    serverLastTracked: String?,
    trackedTime: String,
): QueuedExecutionReplay {
    val server = serverLastTracked?.let(::fullDateTime) ?: return QueuedExecutionReplay.SEND
    val known = knownLastTracked?.let(::fullDateTime)
    return when {
        known != null && server <= known -> QueuedExecutionReplay.SEND
        server == fullDateTime(trackedTime) -> QueuedExecutionReplay.ALREADY_SENT
        else -> QueuedExecutionReplay.DISCARD
    }
}

/**
 * The last tracked time the device knows of an object: the downloaded one or the newest it
 * queued itself, which goes first, so a second offline execution is not taken for someone
 * else's.
 */
fun knownLastTrackedOf(downloaded: String?, queued: List<String>): String? =
    (listOfNotNull(downloaded) + queued).maxByOrNull(::fullDateTime)

/**
 * The chores without an execution queued here: until the server has it, they count as done, not
 * due, also where the next execution is not known yet (the server computes it).
 */
fun List<CurrentChore>.withoutQueued(queued: List<QueuedChoreExecution>): List<CurrentChore> {
    val ids = queued.map { it.choreId }.toSet()
    return filter { it.choreId !in ids }
}

/** The batteries without a charge cycle queued here, like [withoutQueued] of chores. */
fun List<CurrentBattery>.withoutQueuedCycles(
    queued: List<QueuedChargeCycle>,
): List<CurrentBattery> {
    val ids = queued.map { it.batteryId }.toSet()
    return filter { it.batteryId !in ids }
}

// Track date only chores have dates, which compare as their day's start
private fun fullDateTime(time: String): String =
    if (time.length == DATE_LENGTH) "$time 00:00:00" else time

private const val DATE_LENGTH = 10
