package com.patrickzedler.grocy.core.data.chores

import com.patrickzedler.grocy.core.data.sync.DiscardedExecutionsRepository
import com.patrickzedler.grocy.core.database.createInMemoryGrocyDatabase
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.sync.ExecutionKind
import com.patrickzedler.grocy.core.model.sync.QueuedChoreExecution
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.sync.TrackedExecution
import com.patrickzedler.grocy.core.network.GrocyApiException
import com.patrickzedler.grocy.core.testing.FakeGrocyServer
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class ChoresRepositoryTest {

    // Unconfined everywhere, so what is sent in the background is done right away
    private val dispatcher = UnconfinedTestDispatcher()
    private val server = FakeGrocyServer(requestDispatcher = dispatcher)
    private val database = createInMemoryGrocyDatabase(queryContext = dispatcher)
    private val repository = ChoresRepository(
        api = server.api,
        database = database,
        scope = CoroutineScope(dispatcher),
        connection = { ServerConnection.ApiKey("https://grocy.test", "k") },
        firstRetryDelay = null,
    )

    private val discarded = DiscardedExecutionsRepository(database)

    @AfterTest
    fun tearDown() {
        database.close()
    }

    private fun bodyOf(path: String, method: HttpMethod = HttpMethod.Post) =
        server.requestsTo(path, method).map {
            Json.parseToJsonElement((it.body as TextContent).text).jsonObject
        }

    @Test
    fun refreshStoresTheOverviewAndTheUser() = runTest(dispatcher) {
        repository.refresh()

        val chores = repository.current.first()
        assertEquals(listOf("Vacuum", "Water plants"), chores.map { it.name })
        val vacuum = chores.first()
        assertEquals("2026-11-02 08:00:00", vacuum.nextEstimatedExecutionTime)
        assertEquals("2026-10-20 08:00:00", vacuum.lastTrackedTime)
        assertEquals(1, vacuum.assignedUserId)
        assertTrue(vacuum.isRescheduled)
        assertFalse(vacuum.isReassigned)
        assertNull(chores.last().nextEstimatedExecutionTime)
        assertTrue(chores.last().trackDateOnly)
        assertEquals(1, repository.currentUserId.first())
    }

    @Test
    fun theDateOlderServersAnswerWithoutScheduleMeansNoSchedule() = runTest(dispatcher) {
        server.respond(
            "/api/chores",
            body = """[{"chore_id":1,"chore_name":"Vacuum",""" +
                """"next_estimated_execution_time":"2999-12-31 23:59:59"}]""",
        )

        repository.refresh()

        assertNull(repository.current.first().single().nextEstimatedExecutionTime)
    }

    @Test
    fun aFailedRefreshKeepsWhatIsStored() = runTest(dispatcher) {
        repository.refresh()

        server.unreachable = true
        assertFailsWith<GrocyApiException.Unreachable> { repository.refresh() }

        assertEquals(2, repository.current.first().size)
    }

    @Test
    fun detailsComeFromTheServer() = runTest(dispatcher) {
        repository.refreshDetails(1)

        val details = repository.details(1).first()!!
        assertEquals(4, details.trackedCount)
        assertEquals("Alice", details.lastDoneByName)
        assertEquals(72.5, details.averageFrequencyHours)
        assertEquals("2026-10-20 08:00:00", details.lastTracked)
        assertNull(repository.details(3).first())
    }

    @Test
    fun journalAsksForItsRangeNewestFirst() = runTest(dispatcher) {
        repository.refreshExecutions("2026-01-01")

        val request = server.requestsTo("/api/objects/chores_log", HttpMethod.Get).single()
        assertEquals(
            listOf("tracked_time>=2026-01-01"),
            request.url.parameters.getAll("query[]"),
        )
        val executions = repository.executions("2026-01-01").first()
        assertEquals(listOf(12, 11, 10), executions.map { it.id })
        assertEquals("Good", executions.first().userfields["mood"])
        assertTrue(executions[1].isLate)
        assertTrue(executions[2].skipped)
        assertTrue(executions[2].undone)
        assertEquals("2026-10-02 10:00:00", executions[2].undoneTimestamp)
    }

    @Test
    fun aDownloadReplacesOnlyItsRange() = runTest(dispatcher) {
        repository.refreshExecutions(null)
        server.respond("/api/objects/chores_log", body = "[]")

        repository.refreshExecutions("2026-10-15")

        assertEquals(listOf(11, 10), repository.executions(null).first().map { it.id })
    }

    @Test
    fun theJournalShowsARangeOnly() = runTest(dispatcher) {
        repository.refreshExecutions(null)

        assertEquals(listOf(12), repository.executions("2026-10-15").first().map { it.id })
    }

    @Test
    fun trackingSendsLikeGrocyAndStoresWhatTheServerComputed() = runTest(dispatcher) {
        val tracked = repository.track(1, "2026-11-02 08:00:00", doneByUserId = 2, skipped = true)

        assertEquals(TrackedExecution.Sent(13), tracked)
        val body = bodyOf("/api/chores/1/execute").single()
        assertEquals("2026-11-02 08:00:00", body["tracked_time"]!!.jsonPrimitive.content)
        assertEquals(2, body["done_by"]!!.jsonPrimitive.int)
        assertTrue(body["skipped"]!!.jsonPrimitive.boolean)
        // The next execution comes from the server, the journal knows the execution at once
        assertEquals(2, repository.current.first().size)
        assertEquals(4, repository.details(1).first()!!.trackedCount)
        assertEquals(listOf(13), repository.executions(null).first().map { it.id })
    }

    @Test
    fun trackingWithoutUserLeavesItToTheServer() = runTest(dispatcher) {
        repository.track(1, "2026-11-02 08:00:00")

        assertFalse("done_by" in bodyOf("/api/chores/1/execute").single())
    }

    @Test
    fun onlyChangedUserfieldsAreSentAfterTracking() = runTest(dispatcher) {
        repository.track(1, "2026-11-02 08:00:00")
        assertTrue(server.requestsTo("/api/userfields/chores_log/13", HttpMethod.Put).isEmpty())

        repository.track(1, "2026-11-02 08:00:00", userfields = mapOf("mood" to "Good"))

        val body = bodyOf("/api/userfields/chores_log/13", HttpMethod.Put).single()
        assertEquals("Good", body["mood"]!!.jsonPrimitive.content)
    }

    @Test
    fun aFailedDownloadAfterTrackingDoesNotFailTheTracking() = runTest(dispatcher) {
        server.respond("/api/chores", status = HttpStatusCode.InternalServerError)

        assertEquals(TrackedExecution.Sent(13), repository.track(1, "2026-11-02 08:00:00"))
    }

    @Test
    fun trackingOfflineQueuesTheExecutionWithItsTime() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true

        val tracked = repository.track(1, "2026-11-02 10:00:00", doneByUserId = 2)

        val queued = repository.queuedExecutions.first().single()
        assertEquals(TrackedExecution.Queued(queued.queueId), tracked)
        assertEquals(QueuedChoreExecution(queued.queueId, 1, "2026-11-02 10:00:00", 2), queued)
        assertEquals(mapOf(queued.queueId to SyncState.FAILED), repository.syncStates.first())
    }

    @Test
    fun aRejectedTrackingFailsAndQueuesNothing() = runTest(dispatcher) {
        server.respond(
            "/api/chores/1/execute",
            status = HttpStatusCode.BadRequest,
            body = """{"error_message":"Chore does not exist"}""",
            method = HttpMethod.Post,
        )

        assertFailsWith<GrocyApiException.HttpError> {
            repository.track(1, "2026-11-02 08:00:00")
        }
        assertEquals(emptyList(), repository.queuedExecutions.first())
    }

    @Test
    fun aQueuedExecutionIsSentWithItsTimeOnceTheServerCanBeReached() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.track(1, "2026-11-02 10:00:00", doneByUserId = 2, skipped = true)
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        val body = bodyOf("/api/chores/1/execute").single()
        assertEquals("2026-11-02 10:00:00", body["tracked_time"]!!.jsonPrimitive.content)
        assertEquals(2, body["done_by"]!!.jsonPrimitive.int)
        assertTrue(body["skipped"]!!.jsonPrimitive.boolean)
        assertEquals(emptyList(), repository.queuedExecutions.first())
        assertEquals(emptyList(), discarded.discarded.first())
    }

    @Test
    fun aQueuedExecutionSendsItsUserfieldsAfterIt() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.track(1, "2026-11-02 10:00:00", userfields = mapOf("mood" to "Good"))
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        val body = bodyOf("/api/userfields/chores_log/13", HttpMethod.Put).single()
        assertEquals("Good", body["mood"]!!.jsonPrimitive.content)
    }

    @Test
    fun anExecutionSomeoneElseTrackedMeanwhileDiscardsTheQueuedOne() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.track(1, "2026-11-02 10:00:00")
        server.respond(
            "/api/chores/1",
            body = """{"last_tracked":"2026-11-02 09:30:00","tracked_count":"5",""" +
                """"last_done_by":{"id":2,"username":"bob","display_name":"Bob"}}""",
        )
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        assertTrue(server.requestsTo("/api/chores/1/execute", HttpMethod.Post).isEmpty())
        assertEquals(emptyList(), repository.queuedExecutions.first())
        val notice = discarded.discarded.first().single()
        assertEquals(ExecutionKind.CHORE, notice.kind)
        assertEquals(1, notice.objectId)
        assertEquals("Vacuum", notice.name)
        assertEquals("2026-11-02 10:00:00", notice.trackedTime)
        assertEquals("2026-11-02 09:30:00", notice.serverLastTracked)
        assertEquals("Bob", notice.serverDoneBy)
    }

    @Test
    fun aQueuedExecutionTheServerRefusesLeavesANoticeWithItsReason() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.track(1, "2026-11-02 10:00:00")
        server.respond(
            "/api/chores/1/execute",
            HttpStatusCode.BadRequest,
            """{"error_message":"Not enough in stock"}""",
            HttpMethod.Post,
        )
        server.unreachable = false

        repository.sendPendingInBackground()

        assertEquals(emptyList(), repository.queuedExecutions.first())
        val notice = discarded.discarded.first().single()
        assertEquals("Vacuum", notice.name)
        assertEquals("2026-11-02 10:00:00", notice.trackedTime)
        assertNull(notice.serverLastTracked)
        assertEquals("Not enough in stock", notice.serverMessage)
    }

    @Test
    fun anExecutionOlderGrocyTracksDespiteItsErrorLeavesNoNotice() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.track(1, "2026-11-02 10:00:00")
        server.respond(
            "/api/chores/1/execute",
            HttpStatusCode.BadRequest,
            """{"error_message":"Not enough in stock"}""",
            HttpMethod.Post,
        )
        server.unreachable = false
        server.onRequest = { request ->
            if (request.url.encodedPath == "/api/chores/1/execute") {
                server.respond("/api/chores/1", body = """{"last_tracked":"2026-11-02 10:00:00"}""")
            }
        }

        repository.sendPendingInBackground()

        assertEquals(emptyList(), repository.queuedExecutions.first())
        assertEquals(emptyList(), discarded.discarded.first())
    }

    @Test
    fun theOwnExecutionAlreadyOnTheServerIsNotSentAgain() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.track(1, "2026-11-02 10:00:00")
        // An earlier attempt got through, only its answer was lost
        server.respond("/api/chores/1", body = """{"last_tracked":"2026-11-02 10:00:00"}""")
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        assertTrue(server.requestsTo("/api/chores/1/execute", HttpMethod.Post).isEmpty())
        assertEquals(emptyList(), repository.queuedExecutions.first())
        assertEquals(emptyList(), discarded.discarded.first())
    }

    @Test
    fun twoQueuedExecutionsOfAChoreAreBothSent() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.track(1, "2026-11-02 10:00:00")
        val second = repository.track(1, "2026-11-03 10:00:00")
        assertIs<TrackedExecution.Queued>(second)
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        assertEquals(
            listOf("2026-11-02 10:00:00", "2026-11-03 10:00:00"),
            bodyOf("/api/chores/1/execute").map { it["tracked_time"]!!.jsonPrimitive.content },
        )
        assertEquals(emptyList(), discarded.discarded.first())
    }

    @Test
    fun trackingWhileAnExecutionOfTheChoreWaitsQueuesItBehind() = runTest(dispatcher) {
        repository.refresh()
        server.respond(
            "/api/chores/1/execute",
            status = HttpStatusCode.InternalServerError,
            method = HttpMethod.Post,
        )
        repository.track(1, "2026-11-02 10:00:00")
        server.requests.clear()

        val second = repository.track(1, "2026-11-03 10:00:00")

        assertIs<TrackedExecution.Queued>(second)
        assertEquals(2, repository.queuedExecutions.first().size)
        // Only the background attempt of the first one went out, the second never overtook it
        assertEquals(
            listOf("2026-11-02 10:00:00"),
            bodyOf("/api/chores/1/execute").map { it["tracked_time"]!!.jsonPrimitive.content },
        )
    }

    @Test
    fun aQueuedExecutionOfAChoreGoneMeanwhileIsDropped() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.track(3, "2026-11-02")
        server.unreachable = false
        server.requests.clear()

        // Grocy has no chore 3 to answer with
        repository.sendPendingInBackground()

        assertTrue(server.requestsTo("/api/chores/3/execute", HttpMethod.Post).isEmpty())
        assertEquals(emptyList(), repository.queuedExecutions.first())
        assertEquals(emptyList(), discarded.discarded.first())
    }

    @Test
    fun undoingAQueuedExecutionForgetsIt() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        val tracked = repository.track(1, "2026-11-02 10:00:00")

        repository.undo(tracked, 1)
        server.unreachable = false
        server.requests.clear()
        repository.sendPendingInBackground()

        assertEquals(emptyList(), repository.queuedExecutions.first())
        assertTrue(server.requestsTo("/api/chores/1/execute", HttpMethod.Post).isEmpty())
    }

    @Test
    fun undoingAQueuedExecutionSentMeanwhileUndoesItOnTheServer() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        val tracked = repository.track(1, "2026-11-02 10:00:00")
        server.unreachable = false
        server.requests.clear()
        repository.sendPendingInBackground()

        repository.undo(tracked, 1)

        assertEquals(1, server.requestsTo("/api/chores/executions/13/undo", HttpMethod.Post).size)
    }

    @Test
    fun undoingOfflineShowsTheExecutionUndoneAndSendsItLater() = runTest(dispatcher) {
        repository.refreshExecutions(null)
        server.unreachable = true

        repository.undo(TrackedExecution.Sent(12), 1)

        assertTrue(repository.executions(null).first().first { it.id == 12 }.undone)
        assertEquals(mapOf(12 to SyncState.FAILED), repository.undoSyncStates.first())
        server.respond(
            "/api/chores/executions/12/undo",
            status = HttpStatusCode.NoContent,
            method = HttpMethod.Post,
        )
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        assertEquals(1, server.requestsTo("/api/chores/executions/12/undo", HttpMethod.Post).size)
        assertEquals(emptyMap(), repository.undoSyncStates.first())
    }

    @Test
    fun aDownloadedJournalKeepsAQueuedUndo() = runTest(dispatcher) {
        repository.refreshExecutions(null)
        server.unreachable = true
        repository.undo(12, 1)
        server.unreachable = false
        server.requests.clear()
        // The undo keeps failing while the journal comes again
        server.respond(
            "/api/chores/executions/12/undo",
            status = HttpStatusCode.InternalServerError,
            method = HttpMethod.Post,
        )

        repository.refreshExecutions(null)

        assertTrue(repository.executions(null).first().first { it.id == 12 }.undone)
    }

    @Test
    fun undoingStoresTheExecutionAsTheServerHasItNow() = runTest(dispatcher) {
        repository.track(1, "2026-11-02 08:00:00")
        server.respond(
            "/api/objects/chores_log/13",
            body = """{"id":13,"chore_id":1,"tracked_time":"2026-11-02 08:00:00","undone":1,""" +
                """"undone_timestamp":"2026-11-02 09:00:00"}""",
        )

        repository.undo(13, 1)

        assertEquals(1, server.requestsTo("/api/chores/executions/13/undo", HttpMethod.Post).size)
        assertTrue(repository.executions(null).first().single().undone)
    }

    @Test
    fun reschedulingSavesTheChoreThenAssignsAgain() = runTest(dispatcher) {
        repository.reschedule(1, "2026-12-24 10:00:00", 2)

        val body = bodyOf("/api/objects/chores/1", HttpMethod.Put).single()
        assertEquals("2026-12-24 10:00:00", body["rescheduled_date"]!!.jsonPrimitive.content)
        assertEquals(
            2,
            body["rescheduled_next_execution_assigned_to_user_id"]!!.jsonPrimitive.int,
        )
        val assignment = bodyOf("/api/chores/executions/calculate-next-assignments").single()
        assertEquals(1, assignment["chore_id"]!!.jsonPrimitive.int)
    }

    @Test
    fun resettingForgetsDateAndUser() = runTest(dispatcher) {
        repository.reschedule(1, null, null)

        val body = bodyOf("/api/objects/chores/1", HttpMethod.Put).single()
        assertEquals(JsonNull, body["rescheduled_date"])
        assertEquals(JsonNull, body["rescheduled_next_execution_assigned_to_user_id"])
    }

    @Test
    fun labelsPrintOnTheServer() = runTest(dispatcher) {
        server.respond("/api/chores/1/printlabel", body = "{}")

        repository.printLabel(1)

        assertEquals(1, server.requestsTo("/api/chores/1/printlabel", HttpMethod.Get).size)
    }

    @Test
    fun theServerMayNotBeReadWithoutLogin() = runTest(dispatcher) {
        val loggedOut = ChoresRepository(server.api, database, CoroutineScope(dispatcher), { null })

        assertFailsWith<GrocyApiException.Unauthorized> { loggedOut.refresh() }
    }

    @Test
    fun cancellingAQueuedUndoShowsTheExecutionAgain() = runTest(dispatcher) {
        repository.refreshExecutions(null)
        server.unreachable = true
        repository.undo(12, 1)

        repository.cancelQueuedUndo(12)
        server.unreachable = false
        server.requests.clear()
        repository.sendPendingInBackground()

        assertFalse(repository.executions(null).first().first { it.id == 12 }.undone)
        assertEquals(emptyList(), repository.queuedUndos.first())
        assertTrue(server.requestsTo("/api/chores/executions/12/undo", HttpMethod.Post).isEmpty())
    }
}
