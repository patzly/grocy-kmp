package com.patrickzedler.grocy.core.data.util

import com.patrickzedler.grocy.core.data.equipment.EquipmentRepository
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.network.GrocyApiException
import com.patrickzedler.grocy.core.testing.FakeGrocyServer
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpStatusCode
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

class ServerChangesTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)
    private val server = environment.server
    private val connection = { ServerConnection.ApiKey("https://grocy.test", "key") }
    private var today = 100L
    private val changes = ServerChanges(server.api, environment.database) { today }
    private val equipment = EquipmentRepository(
        api = server.api,
        database = environment.database,
        connection = connection,
        changes = changes,
    )

    @AfterTest
    fun tearDown() {
        environment.close()
    }

    private fun downloads(path: String = EQUIPMENT_PATH) =
        server.requestedPaths.count { it == path }

    private fun changeChecks() =
        server.requestedPaths.count { it == FakeGrocyServer.DB_CHANGED_TIME_PATH }

    private suspend fun opening(block: suspend () -> Unit) =
        withContext(ServerChanges.SkipUnchanged) { block() }

    private fun serverChanges() {
        server.respond(
            FakeGrocyServer.DB_CHANGED_TIME_PATH,
            body = FakeGrocyServer.dbChangedTimeJson("2026-11-04 11:00:00"),
        )
    }

    @Test
    fun aScreenThatOpensWithoutChangesDownloadsNothing() = runTest(dispatcher) {
        equipment.refresh()

        opening { equipment.refresh() }

        assertEquals(1, downloads())
        assertEquals(2, changeChecks())
    }

    @Test
    fun aScreenThatOpensAfterAChangeDownloads() = runTest(dispatcher) {
        equipment.refresh()
        serverChanges()

        opening { equipment.refresh() }

        assertEquals(2, downloads())
    }

    @Test
    fun aScreenThatOpensOnAnotherDayDownloads() = runTest(dispatcher) {
        equipment.refresh()
        today = 101

        opening { equipment.refresh() }

        assertEquals(2, downloads())
    }

    @Test
    fun aScreenThatOpensForTheFirstTimeDownloads() = runTest(dispatcher) {
        opening { equipment.refresh() }

        assertEquals(1, downloads())
    }

    @Test
    fun pullingToRefreshDownloadsWithoutChanges() = runTest(dispatcher) {
        equipment.refresh()

        equipment.refresh()

        assertEquals(2, downloads())
    }

    @Test
    fun theStateOfAnotherDownloadDoesNotCount() = runTest(dispatcher) {
        environment.tasksRepository.refresh()

        opening { equipment.refresh() }

        assertEquals(1, downloads())
    }

    @Test
    fun theMasterDataDownloadOnceAfterEachAppStart() = runTest(dispatcher) {
        environment.repository.refresh()
        val restarted = MasterDataRepository(
            api = server.api,
            database = environment.database,
            connection = connection,
            changes = ServerChanges(server.api, environment.database),
        )

        opening { restarted.refresh() }
        opening { restarted.refresh() }

        assertEquals(2, downloads(FakeGrocyServer.PRODUCTS_PATH))
    }

    @Test
    fun partsThatStartTogetherAskForTheChangeOnce() = runTest(dispatcher) {
        environment.calendarRepository.refresh()
        val before = changeChecks()

        opening { environment.calendarRepository.refresh() }

        assertEquals(1, changeChecks() - before)
        assertEquals(1, downloads(FakeGrocyServer.PRODUCTS_PATH))
    }

    @Test
    fun aServerThatRefusesTheChangeTimeAlwaysGetsDownloaded() = runTest(dispatcher) {
        server.respond(FakeGrocyServer.DB_CHANGED_TIME_PATH, HttpStatusCode.NotFound)
        equipment.refresh()

        opening { equipment.refresh() }

        assertEquals(2, downloads())
    }

    @Test
    fun anUnreachableServerFailsWithoutDownloading() = runTest(dispatcher) {
        server.unreachable = true

        assertFailsWith<GrocyApiException.Unreachable> { opening { equipment.refresh() } }

        assertEquals(0, downloads())
    }

    private companion object {
        const val EQUIPMENT_PATH = "/api/objects/equipment"
    }
}
