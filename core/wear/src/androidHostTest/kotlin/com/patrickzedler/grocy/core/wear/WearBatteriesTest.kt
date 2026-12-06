package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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

class WearBatteriesTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)
    private val server = environment.server
    private val batteries = WearBatteries(environment.batteriesRepository, environment.repository)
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

    private fun TestScope.remote(): WearDueDetailViewModel =
        WearDueDetailViewModel(batteries, id = 1, now = now).also { collect(it.detail) }

    @Test
    fun theListShowsTheBatteriesToChargeAndHidesTheOnesWithoutInterval() = runTest(dispatcher) {
        val viewModel = WearDueListViewModel(batteries, now)
        collect(viewModel.state)
        advanceUntilIdle()

        val state = viewModel.state.first { it.sections.isNotEmpty() }
        assertEquals(WearDueGroup.OVERDUE, state.sections.single().group)
        assertEquals(listOf("Remote"), state.sections.single().items.map { it.name })
        assertEquals(1, state.hiddenCount)
        // Batteries are nobody's
        assertNull(state.onlyMine)
    }

    @Test
    fun theDetailShowsTheChargeCycles() = runTest(dispatcher) {
        environment.batteriesRepository.refresh()

        val viewModel = remote()
        advanceUntilIdle()

        val detail = viewModel.detail.first { it?.count != null }!!
        assertEquals(4, detail.count)
        assertEquals("2026-10-01 08:00:00", detail.item.lastTracked)
        assertFalse(detail.canSkip)
    }

    @Test
    fun chargedTracksAChargeCycleNow() = runTest(dispatcher) {
        environment.batteriesRepository.refresh()
        val viewModel = remote()
        advanceUntilIdle()

        viewModel.track(skipped = false)
        advanceUntilIdle()

        val body = server.requestsTo("/api/batteries/1/charge", HttpMethod.Post).single().body
        assertEquals(
            """{"tracked_time":"2026-11-02 12:00:00"}""",
            (body as TextContent).text,
        )
        assertEquals(WearDueEvent.TRACKED, viewModel.event.value)
    }

    @Test
    fun undoTakesTheChargeCycleBack() = runTest(dispatcher) {
        environment.batteriesRepository.refresh()
        val viewModel = remote()
        advanceUntilIdle()
        viewModel.track(skipped = false)
        advanceUntilIdle()

        viewModel.undo()
        advanceUntilIdle()

        assertEquals(
            1,
            server.requestsTo("/api/batteries/charge-cycles/23/undo", HttpMethod.Post).size,
        )
        assertEquals(WearDueEvent.UNDONE, viewModel.event.value)
    }

    @Test
    fun offlineTheChargeCycleWaitsAsCharged() = runTest(dispatcher) {
        environment.batteriesRepository.refresh()
        val list = WearDueListViewModel(batteries, now)
        collect(list.state)
        val viewModel = remote()
        advanceUntilIdle()
        server.unreachable = true

        viewModel.track(skipped = false)
        advanceUntilIdle()

        val state = list.state.first { it.sections.any { s -> s.group == WearDueGroup.SENDING } }
        assertEquals(WearDueGroup.SENDING, state.sections.single().group)
        assertEquals(1, environment.batteriesRepository.queuedChargeCycles.first().size)
    }
}
