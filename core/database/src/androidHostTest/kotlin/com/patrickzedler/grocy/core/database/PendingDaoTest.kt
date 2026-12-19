package com.patrickzedler.grocy.core.database

import com.patrickzedler.grocy.core.model.sync.DiscardedExecution
import com.patrickzedler.grocy.core.model.sync.ExecutionKind
import com.patrickzedler.grocy.core.model.sync.QueuedChoreExecution
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class PendingDaoTest {

    private val database = createInMemoryGrocyDatabase()
    private val dao = database.pendingDao()

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun pendingTaskIsOnlyForgottenWhileUnchanged() = runTest {
        dao.upsertPendingTaskDone(PendingTaskDoneEntity(3, done = true, "2026-12-05 10:00:00"))

        // Completed once more at another time after the first was sent
        dao.deletePendingTaskDone(3, done = true, doneTime = "2026-12-05 09:00:00")
        assertEquals(1, dao.pendingTaskDone().size)

        dao.deletePendingTaskDone(3, done = true, doneTime = "2026-12-05 10:00:00")
        assertEquals(emptyList(), dao.pendingTaskDone())
    }

    @Test
    fun pendingTaskUndoWithoutTimeIsForgotten() = runTest {
        dao.upsertPendingTaskDone(PendingTaskDoneEntity(3, done = false, doneTime = null))

        dao.deletePendingTaskDone(3, done = false, doneTime = null)

        assertEquals(emptyList(), dao.observePendingTaskDone().first())
    }

    @Test
    fun pendingMealPlanEntryIsOnlyForgottenWhileUnchanged() = runTest {
        dao.upsertPendingMealPlanDone(PendingMealPlanDoneEntity(7, done = true))

        dao.deletePendingMealPlanDone(7, done = false)
        assertEquals(1, dao.pendingMealPlanDone().size)

        dao.deletePendingMealPlanDone(7, done = true)
        assertEquals(emptyList(), dao.pendingMealPlanDone())
    }

    @Test
    fun choreExecutionsKeepTheirOrderAndUserfields() = runTest {
        val first = dao.insertPendingChoreExecution(
            pendingChoreExecutionEntity(
                choreId = 1,
                trackedTime = "2026-12-05 10:00:00",
                doneByUserId = 2,
                skipped = true,
                userfields = mapOf("room" to "Kitchen"),
                knownLastTracked = "2026-12-01 08:00:00",
            ),
        )
        dao.insertPendingChoreExecution(
            pendingChoreExecutionEntity(1, "2026-12-05 11:00:00", null, false, emptyMap(), null),
        )

        val pending = dao.pendingChoreExecutions()

        assertEquals(
            listOf("2026-12-05 10:00:00", "2026-12-05 11:00:00"),
            pending.map { it.trackedTime },
        )
        assertEquals(mapOf("room" to "Kitchen"), pending.first().userfieldValues())
        assertEquals(
            QueuedChoreExecution(first, 1, "2026-12-05 10:00:00", 2, skipped = true),
            pending.first().toModel(),
        )
    }

    @Test
    fun undosAreKeptPerKind() = runTest {
        dao.upsertPendingUndo(PendingExecutionUndoEntity(ExecutionKind.CHORE.name, 13, 1))
        dao.upsertPendingUndo(PendingExecutionUndoEntity(ExecutionKind.BATTERY.name, 13, 1))

        dao.deletePendingUndo(ExecutionKind.CHORE.name, 13)

        assertEquals(emptyList(), dao.pendingUndos(ExecutionKind.CHORE.name))
        assertEquals(1, dao.pendingUndos(ExecutionKind.BATTERY.name).size)
    }

    @Test
    fun discardedExecutionKeepsEveryPropertyThroughTheDatabase() = runTest {
        val discarded = DiscardedExecution(
            id = 0,
            kind = ExecutionKind.CHORE,
            objectId = 1,
            name = "Vacuum",
            trackedTime = "2026-12-05 10:00:00",
            serverLastTracked = "2026-12-05 09:30:00",
            serverDoneBy = "Alice",
            serverMessage = "Refused",
        )

        val id = dao.insertDiscardedExecution(discarded.toEntity())

        assertEquals(
            discarded.copy(id = id),
            dao.observeDiscardedExecutions().first().single().toModel(),
        )
    }

    @Test
    fun aDiscardedExecutionOfAnUnknownKindIsLeftOut() {
        val entity =
            DiscardedExecutionEntity(1, "EQUIPMENT", 1, null, "2026-12-05", "2026-12-04", null)

        assertNull(entity.toModel())
    }
}
