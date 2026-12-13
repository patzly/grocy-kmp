package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.testing.FakeGrocyServer
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class WearChoresTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)
    private val server = environment.server
    private val chores = WearChores(environment.choresRepository, environment.repository)
    private val now = { "2026-11-02 12:00:00" }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        environment.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.collect(flow: Flow<*>) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }
    }

    private fun TestScope.list(): WearDueListViewModel =
        WearDueListViewModel(chores, now).also { collect(it.state) }

    private fun TestScope.vacuum(): WearDueDetailViewModel =
        WearDueDetailViewModel(chores, id = 1, now = now).also { collect(it.detail) }

    private fun trackedBodies() = server.requestsTo("/api/chores/1/execute", HttpMethod.Post)
        .map { (it.body as TextContent).text }

    private fun body(trackedTime: String, skipped: Boolean) =
        """{"tracked_time":"$trackedTime","skipped":$skipped}"""

    @Test
    fun theListShowsWhatIsDueWithWhoItIsAssignedTo() = runTest(dispatcher) {
        val viewModel = list()
        advanceUntilIdle()

        val state = viewModel.state.first { it.sections.isNotEmpty() }
        val vacuum = state.sections.single().items.single()
        assertEquals(WearDueGroup.OVERDUE, state.sections.single().group)
        assertEquals("Vacuum", vacuum.name)
        assertEquals("Alice", vacuum.assignedTo)
        // Water plants has no schedule
        assertEquals(1, state.hiddenCount)
        assertEquals(false, state.onlyMine)
    }

    @Test
    fun choresAndUsersAreDownloadedOncePerProcess() = runTest(dispatcher) {
        server.respond(
            "/api/objects/chores",
            body = """[{"id":1,"name":"Vacuum"},{"id":3,"name":"Water plants"}]""",
        )
        list()
        advanceUntilIdle()
        server.requests.clear()

        list()
        advanceUntilIdle()

        assertEquals(
            listOf("/api/chores", FakeGrocyServer.DB_CHANGED_TIME_PATH, "/api/user"),
            server.requestedPaths.sorted(),
        )
    }

    @Test
    fun aChoreNobodyKnowsYetBringsTheChoresAgain() = runTest(dispatcher) {
        list()
        advanceUntilIdle()
        server.requests.clear()

        // Water plants is not among the chores the fake server lists
        list()
        advanceUntilIdle()

        assertTrue("/api/objects/chores" in server.requestedPaths)
    }

    @Test
    fun withoutANetworkAndNothingStoredTheListSaysSo() = runTest(dispatcher) {
        server.unreachable = true

        val viewModel = list()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isFailed)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun theDetailShowsTheServersCard() = runTest(dispatcher) {
        environment.choresRepository.refresh()
        environment.repository.refreshChoresAndUsers()

        val viewModel = vacuum()
        advanceUntilIdle()

        val detail = viewModel.detail.first { it?.count != null }!!
        assertEquals("Alice", detail.lastDoneBy)
        assertEquals(4, detail.count)
        assertEquals("2026-10-20 08:00:00", detail.item.lastTracked)
        assertTrue(detail.canSkip)
    }

    @Test
    fun aChoreWithoutScheduleCannotBeSkipped() = runTest(dispatcher) {
        environment.choresRepository.refresh()

        val viewModel = WearDueDetailViewModel(chores, id = 3, now = now)
        collect(viewModel.detail)
        advanceUntilIdle()

        assertFalse(viewModel.detail.first { it != null }!!.canSkip)
    }

    @Test
    fun doneTracksTheNextScheduleLikeGrocysMainButton() = runTest(dispatcher) {
        environment.choresRepository.refresh()
        val viewModel = vacuum()
        advanceUntilIdle()

        viewModel.track(skipped = false)
        advanceUntilIdle()

        assertEquals(listOf(body("2026-11-02 08:00:00", skipped = false)), trackedBodies())
        assertEquals(WearDueEvent.TRACKED, viewModel.event.value)
        assertTrue(viewModel.canUndo.value)
    }

    @Test
    fun swappedButtonsTrackNow() = runTest(dispatcher) {
        server.respond(
            "/api/user/settings",
            body = """{"chores_overview_swap_tracking_buttons":"1"}""",
        )
        environment.repository.reloadConfiguration()
        environment.choresRepository.refresh()
        val viewModel = vacuum()
        advanceUntilIdle()

        viewModel.track(skipped = false)
        advanceUntilIdle()

        assertEquals(listOf(body("2026-11-02 12:00:00", skipped = false)), trackedBodies())
    }

    @Test
    fun skippingSkipsTheNextSchedule() = runTest(dispatcher) {
        environment.choresRepository.refresh()
        val viewModel = vacuum()
        advanceUntilIdle()

        viewModel.track(skipped = true)
        advanceUntilIdle()

        assertEquals(listOf(body("2026-11-02 08:00:00", skipped = true)), trackedBodies())
        assertEquals(WearDueEvent.SKIPPED, viewModel.event.value)
    }

    @Test
    fun undoTakesTheExecutionBack() = runTest(dispatcher) {
        environment.choresRepository.refresh()
        val viewModel = vacuum()
        advanceUntilIdle()
        viewModel.track(skipped = false)
        advanceUntilIdle()

        viewModel.undo()
        advanceUntilIdle()

        assertEquals(
            1,
            server.requestsTo("/api/chores/executions/13/undo", HttpMethod.Post).size,
        )
        assertEquals(WearDueEvent.UNDONE, viewModel.event.value)
        assertFalse(viewModel.canUndo.value)
    }

    @Test
    fun offlineTheExecutionWaitsAsDoneAndUndoForgetsIt() = runTest(dispatcher) {
        environment.choresRepository.refresh()
        val list = list()
        val viewModel = vacuum()
        advanceUntilIdle()
        server.unreachable = true

        viewModel.track(skipped = false)
        advanceUntilIdle()

        assertEquals(WearDueEvent.TRACKED, viewModel.event.value)
        val sending = list.state.first { it.sections.any { s -> s.group == WearDueGroup.SENDING } }
        assertEquals(listOf("Vacuum"), sending.sections.single().items.map { it.name })

        viewModel.undo()
        advanceUntilIdle()

        assertEquals(emptyList(), environment.choresRepository.queuedExecutions.first())
        assertEquals(WearDueEvent.UNDONE, viewModel.event.value)
    }

    @Test
    fun aRejectedExecutionSaysSo() = runTest(dispatcher) {
        environment.choresRepository.refresh()
        server.respond(
            "/api/chores/1/execute",
            status = HttpStatusCode.BadRequest,
            method = HttpMethod.Post,
        )
        val viewModel = vacuum()
        advanceUntilIdle()

        viewModel.track(skipped = false)
        advanceUntilIdle()

        assertEquals(WearDueEvent.TRACK_FAILED, viewModel.event.value)
        assertFalse(viewModel.canUndo.value)
        viewModel.onEventShown()
        assertEquals(null, viewModel.event.value)
    }
}
