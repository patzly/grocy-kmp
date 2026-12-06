package com.patrickzedler.grocy.core.model.sync

import com.patrickzedler.grocy.core.model.batteries.CurrentBattery
import com.patrickzedler.grocy.core.model.chores.CurrentChore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QueuedExecutionsTest {

    @Test
    fun nothingTrackedOnTheServerSends() {
        val replay = queuedExecutionReplayOf(
            knownLastTracked = null,
            serverLastTracked = null,
            trackedTime = "2026-12-05 10:00:00",
        )

        assertEquals(QueuedExecutionReplay.SEND, replay)
    }

    @Test
    fun theServerStillAtTheKnownExecutionSends() {
        val replay = queuedExecutionReplayOf(
            knownLastTracked = "2026-12-01 08:00:00",
            serverLastTracked = "2026-12-01 08:00:00",
            trackedTime = "2026-12-05 10:00:00",
        )

        assertEquals(QueuedExecutionReplay.SEND, replay)
    }

    @Test
    fun theKnownExecutionUndoneMeanwhileSends() {
        val replay = queuedExecutionReplayOf(
            knownLastTracked = "2026-12-01 08:00:00",
            serverLastTracked = "2026-11-24 08:00:00",
            trackedTime = "2026-12-05 10:00:00",
        )

        assertEquals(QueuedExecutionReplay.SEND, replay)
    }

    @Test
    fun anExecutionOfSomeoneElseMeanwhileDiscards() {
        val replay = queuedExecutionReplayOf(
            knownLastTracked = "2026-12-01 08:00:00",
            serverLastTracked = "2026-12-05 09:30:00",
            trackedTime = "2026-12-05 10:00:00",
        )

        assertEquals(QueuedExecutionReplay.DISCARD, replay)
    }

    @Test
    fun aFirstExecutionOfSomeoneElseMeanwhileDiscards() {
        val replay = queuedExecutionReplayOf(
            knownLastTracked = null,
            serverLastTracked = "2026-12-05 09:30:00",
            trackedTime = "2026-12-05 10:00:00",
        )

        assertEquals(QueuedExecutionReplay.DISCARD, replay)
    }

    @Test
    fun anExecutionAfterOwnTimeOfSomeoneElseDiscardsToo() {
        val replay = queuedExecutionReplayOf(
            knownLastTracked = "2026-12-01 08:00:00",
            serverLastTracked = "2026-12-05 11:00:00",
            trackedTime = "2026-12-05 10:00:00",
        )

        assertEquals(QueuedExecutionReplay.DISCARD, replay)
    }

    @Test
    fun theOwnExecutionOnTheServerAlreadyIsNotSentAgain() {
        val replay = queuedExecutionReplayOf(
            knownLastTracked = "2026-12-01 08:00:00",
            serverLastTracked = "2026-12-05 10:00:00",
            trackedTime = "2026-12-05 10:00:00",
        )

        assertEquals(QueuedExecutionReplay.ALREADY_SENT, replay)
    }

    @Test
    fun datesOfTrackDateOnlyChoresCompareAsTheirDaysStart() {
        val replay = queuedExecutionReplayOf(
            knownLastTracked = "2026-12-01",
            serverLastTracked = "2026-12-01 00:00:00",
            trackedTime = "2026-12-05",
        )

        assertEquals(QueuedExecutionReplay.SEND, replay)
    }

    @Test
    fun theOwnDateOnTheServerAlreadyIsNotSentAgain() {
        val replay = queuedExecutionReplayOf(
            knownLastTracked = "2026-12-01",
            serverLastTracked = "2026-12-05 00:00:00",
            trackedTime = "2026-12-05",
        )

        assertEquals(QueuedExecutionReplay.ALREADY_SENT, replay)
    }

    @Test
    fun theNewestQueuedExecutionIsTheKnownOne() {
        val known = knownLastTrackedOf(
            downloaded = "2026-12-01 08:00:00",
            queued = listOf("2026-12-05 10:00:00", "2026-12-04 10:00:00"),
        )

        assertEquals("2026-12-05 10:00:00", known)
    }

    @Test
    fun aDownloadedExecutionNewerThanTheQueuedOnesIsTheKnownOne() {
        val known = knownLastTrackedOf(
            downloaded = "2026-12-06 08:00:00",
            queued = listOf("2026-12-05 10:00:00"),
        )

        assertEquals("2026-12-06 08:00:00", known)
    }

    @Test
    fun nothingKnownWithoutExecutions() {
        assertNull(knownLastTrackedOf(downloaded = null, queued = emptyList()))
    }

    @Test
    fun aChoreWithAQueuedExecutionIsNoLongerDue() {
        val chores = listOf(CurrentChore(1, "Vacuum"), CurrentChore(3, "Water plants"))

        val due = chores.withoutQueued(listOf(QueuedChoreExecution(5, 1, "2026-12-05 10:00:00")))

        assertEquals(listOf(3), due.map { it.choreId })
    }

    @Test
    fun aBatteryWithAQueuedChargeCycleIsNoLongerDue() {
        val batteries = listOf(CurrentBattery(1), CurrentBattery(2))

        val due = batteries.withoutQueuedCycles(listOf(QueuedChargeCycle(5, 2, "2026-12-05")))

        assertEquals(listOf(1), due.map { it.batteryId })
    }
}
