package com.patrickzedler.grocy.core.data.batteries

import com.patrickzedler.grocy.core.data.sync.DiscardedExecutionsRepository
import com.patrickzedler.grocy.core.database.createInMemoryGrocyDatabase
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.sync.DiscardedExecution
import com.patrickzedler.grocy.core.model.sync.ExecutionKind
import com.patrickzedler.grocy.core.model.sync.QueuedChargeCycle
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class BatteriesRepositoryTest {

    // Unconfined everywhere, so what is sent in the background is done right away
    private val dispatcher = UnconfinedTestDispatcher()
    private val server = FakeGrocyServer(requestDispatcher = dispatcher)
    private val database = createInMemoryGrocyDatabase(queryContext = dispatcher)
    private val repository = BatteriesRepository(
        api = server.api,
        database = database,
        scope = CoroutineScope(dispatcher),
        connection = { ServerConnection.ApiKey("https://grocy.test", "k") },
        firstRetryDelay = null,
    )

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun refreshStoresWhatTheServerComputedAndTheBatteries() = runTest(dispatcher) {
        repository.refresh()

        val current = repository.current.first().associateBy { it.batteryId }
        assertEquals("2026-10-31 08:00:00", current.getValue(1).nextEstimatedChargeTime)
        assertEquals("2026-10-01 08:00:00", current.getValue(1).lastTrackedTime)
        // Grocy's date for batteries without an interval means there is no next charge cycle
        assertNull(current.getValue(2).nextEstimatedChargeTime)
        assertEquals(2, database.masterDataDao().observeBatteries().first().size)
    }

    @Test
    fun aRefreshReplacesWhatIsNoLongerOnTheServer() = runTest(dispatcher) {
        repository.refresh()
        server.respond("/api/batteries", body = "[]")

        repository.refresh()

        assertTrue(repository.current.first().isEmpty())
    }

    @Test
    fun trackingSendsTheTimeAndDownloadsWhatTheServerComputed() = runTest(dispatcher) {
        val tracked = repository.track(1, "2026-11-02 08:00:00")

        assertEquals(TrackedExecution.Sent(23), tracked)
        val body = server.requestsTo("/api/batteries/1/charge", HttpMethod.Post).single().body
        assertEquals(
            "2026-11-02 08:00:00",
            Json.parseToJsonElement((body as TextContent).text).jsonObject
                .getValue("tracked_time").jsonPrimitive.content,
        )
        assertEquals(2, repository.current.first().size)
        assertEquals(4, repository.details(1).first()?.chargeCyclesCount)
        assertEquals(listOf(23), repository.chargeCycles(null).first().map { it.id })
    }

    @Test
    fun trackingSendsOnlyChangedUserfields() = runTest(dispatcher) {
        repository.track(1, "2026-11-02 08:00:00", userfields = mapOf("voltage" to "1.4"))

        assertEquals(
            1,
            server.requestsTo("/api/userfields/battery_charge_cycles/23", HttpMethod.Put).size,
        )
    }

    @Test
    fun aFailedDownloadAfterTrackingDoesNotFailIt() = runTest(dispatcher) {
        server.respond("/api/batteries", status = HttpStatusCode.InternalServerError)

        assertEquals(TrackedExecution.Sent(23), repository.track(1, "2026-11-02 08:00:00"))
    }

    @Test
    fun aRejectedTrackingFails() = runTest(dispatcher) {
        server.respond(
            "/api/batteries/1/charge",
            status = HttpStatusCode.BadRequest,
            method = HttpMethod.Post,
        )

        assertFailsWith<GrocyApiException> { repository.track(1, "2026-11-02 08:00:00") }
    }

    @Test
    fun trackingOfflineQueuesTheChargeCycleWithItsTime() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true

        val tracked = repository.track(1, "2026-11-02 10:00:00")

        val queued = repository.queuedChargeCycles.first().single()
        assertEquals(TrackedExecution.Queued(queued.queueId), tracked)
        assertEquals(QueuedChargeCycle(queued.queueId, 1, "2026-11-02 10:00:00"), queued)
        assertEquals(mapOf(queued.queueId to SyncState.FAILED), repository.syncStates.first())
    }

    @Test
    fun aQueuedChargeCycleIsSentWithItsTimeOnceTheServerCanBeReached() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.track(1, "2026-11-02 10:00:00", userfields = mapOf("voltage" to "1.4"))
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        val body = server.requestsTo("/api/batteries/1/charge", HttpMethod.Post).single().body
        assertEquals(
            "2026-11-02 10:00:00",
            Json.parseToJsonElement((body as TextContent).text).jsonObject
                .getValue("tracked_time").jsonPrimitive.content,
        )
        assertEquals(
            1,
            server.requestsTo("/api/userfields/battery_charge_cycles/23", HttpMethod.Put).size,
        )
        assertEquals(emptyList(), repository.queuedChargeCycles.first())
    }

    @Test
    fun aChargeCycleSomeoneElseTrackedMeanwhileDiscardsTheQueuedOne() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.track(1, "2026-11-02 10:00:00")
        server.respond("/api/batteries/1", body = """{"last_charged":"2026-11-02 09:30:00"}""")
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        assertTrue(server.requestsTo("/api/batteries/1/charge", HttpMethod.Post).isEmpty())
        assertEquals(emptyList(), repository.queuedChargeCycles.first())
        assertEquals(
            DiscardedExecution(
                id = 1,
                kind = ExecutionKind.BATTERY,
                objectId = 1,
                name = "Remote",
                trackedTime = "2026-11-02 10:00:00",
                serverLastTracked = "2026-11-02 09:30:00",
            ),
            DiscardedExecutionsRepository(database).discarded.first().single(),
        )
    }

    @Test
    fun theOwnChargeCycleAlreadyOnTheServerIsNotSentAgain() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        repository.track(1, "2026-11-02 10:00:00")
        server.respond("/api/batteries/1", body = """{"last_charged":"2026-11-02 10:00:00"}""")
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        assertTrue(server.requestsTo("/api/batteries/1/charge", HttpMethod.Post).isEmpty())
        assertEquals(emptyList(), DiscardedExecutionsRepository(database).discarded.first())
    }

    @Test
    fun undoingAQueuedChargeCycleForgetsIt() = runTest(dispatcher) {
        repository.refresh()
        server.unreachable = true
        val tracked = repository.track(1, "2026-11-02 10:00:00")

        repository.undo(tracked, 1)
        server.unreachable = false
        server.requests.clear()
        repository.sendPendingInBackground()

        assertEquals(emptyList(), repository.queuedChargeCycles.first())
        assertTrue(server.requestsTo("/api/batteries/1/charge", HttpMethod.Post).isEmpty())
    }

    @Test
    fun undoingOfflineShowsTheChargeCycleUndoneAndSendsItLater() = runTest(dispatcher) {
        repository.refreshChargeCycles(null)
        server.unreachable = true

        repository.undo(22, 1)

        assertTrue(repository.chargeCycles(null).first().first { it.id == 22 }.undone)
        assertEquals(mapOf(22 to SyncState.FAILED), repository.undoSyncStates.first())
        server.unreachable = false
        server.requests.clear()

        repository.sendPendingInBackground()

        assertEquals(
            1,
            server.requestsTo("/api/batteries/charge-cycles/22/undo", HttpMethod.Post).size,
        )
        assertEquals(emptyMap(), repository.undoSyncStates.first())
    }

    @Test
    fun undoingStoresTheCycleAsTheServerAnswers() = runTest(dispatcher) {
        server.respond(
            "/api/objects/battery_charge_cycles/23",
            body = """{"id":23,"battery_id":1,"tracked_time":"2026-11-02 08:00:00",""" +
                """"undone":1,"undone_timestamp":"2026-11-02 09:00:00"}""",
        )
        repository.track(1, "2026-11-02 08:00:00")

        repository.undo(23, 1)

        val cycle = repository.chargeCycles(null).first().single()
        assertTrue(cycle.undone)
        assertEquals("2026-11-02 09:00:00", cycle.undoneTimestamp)
    }

    @Test
    fun theJournalAsksForItsRangeAndKeepsOlderCycles() = runTest(dispatcher) {
        repository.refreshChargeCycles(null)
        server.respond("/api/objects/battery_charge_cycles", body = "[]")

        repository.refreshChargeCycles("2026-09-15")

        val request = server.requestsTo("/api/objects/battery_charge_cycles", HttpMethod.Get).last()
        assertTrue(
            "tracked_time>=2026-09-15" in request.url.parameters.getAll("query[]").orEmpty(),
        )
        // The one in the range was replaced, the older one stays
        assertEquals(listOf(21), repository.chargeCycles(null).first().map { it.id })
        assertTrue(repository.chargeCycles("2026-09-15").first().isEmpty())
    }

    @Test
    fun printingAsksTheServer() = runTest(dispatcher) {
        server.respond("/api/batteries/1/printlabel", body = "{}")

        repository.printLabel(1)

        assertEquals(1, server.requestsTo("/api/batteries/1/printlabel", HttpMethod.Get).size)
    }

    @Test
    fun withoutALoginNothingIsSent() = runTest(dispatcher) {
        val loggedOut =
            BatteriesRepository(server.api, database, CoroutineScope(dispatcher), { null })

        assertFailsWith<GrocyApiException.Unauthorized> { loggedOut.refresh() }
    }

    @Test
    fun cancellingAQueuedUndoShowsTheChargeCycleAgain() = runTest(dispatcher) {
        repository.refreshChargeCycles(null)
        server.unreachable = true
        repository.undo(22, 1)

        repository.cancelQueuedUndo(22)

        assertFalse(repository.chargeCycles(null).first().first { it.id == 22 }.undone)
        assertEquals(emptyList(), repository.queuedUndos.first())
    }
}
