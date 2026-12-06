package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.text.epochDayOf
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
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

class WearTasksTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)
    private val server = environment.server
    private val tasks = WearTasks(
        tasks = environment.tasksRepository,
        masterData = environment.repository,
        now = { "2026-11-02 12:00:00" },
    )
    private val today = { epochDayOf("2026-11-02")!! }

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

    private fun TestScope.list(): WearTasksViewModel =
        WearTasksViewModel(tasks, today).also { collect(it.state) }

    @Test
    fun theListShowsTheOpenTasksWithTheirCategory() = runTest(dispatcher) {
        val viewModel = list()
        advanceUntilIdle()

        val state = viewModel.state.first { it.sections.isNotEmpty() }
        assertEquals(
            listOf(WearTaskGroup.OVERDUE, WearTaskGroup.NO_DATE),
            state.sections.map { it.group },
        )
        val mow = state.sections.first().items.single()
        assertEquals("Garden", mow.category)
        assertEquals("Mind the roses", mow.description)
    }

    @Test
    fun checkingOffCompletesTheTaskNow() = runTest(dispatcher) {
        val viewModel = list()
        advanceUntilIdle()

        viewModel.setDone(1, true)
        advanceUntilIdle()

        val body = server.requestsTo("/api/tasks/1/complete", HttpMethod.Post).single().body
        assertEquals("""{"done_time":"2026-11-02 12:00:00"}""", (body as TextContent).text)
    }

    @Test
    fun uncheckingIsGrocysUndo() = runTest(dispatcher) {
        val viewModel = list()
        advanceUntilIdle()
        server.respond("/api/objects/tasks/1", body = COMPLETED_MOW)

        viewModel.setDone(1, false)
        advanceUntilIdle()

        assertEquals(1, server.requestsTo("/api/tasks/1/undo", HttpMethod.Post).size)
    }

    @Test
    fun offlineTheCheckStaysWithItsSyncStateAtTheEnd() = runTest(dispatcher) {
        val viewModel = list()
        advanceUntilIdle()
        server.unreachable = true

        viewModel.setDone(1, true)
        advanceUntilIdle()

        val state = viewModel.state.first { it.sections.last().group == WearTaskGroup.DONE }
        val mow = state.sections.last().items.single()
        assertTrue(mow.done)
        assertEquals(SyncState.FAILED, mow.sync)
    }

    @Test
    fun aNewVisitOfTheListStartsWithoutTheFormerChecks() = runTest(dispatcher) {
        list()
        advanceUntilIdle()
        server.unreachable = true
        tasks.setDone(1, true)

        val viewModel = list()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(listOf(WearTaskGroup.NO_DATE), state.sections.map { it.group })
    }

    @Test
    fun theDetailCanCheckOffTooAndTheListKeepsIt() = runTest(dispatcher) {
        val list = list()
        advanceUntilIdle()
        server.unreachable = true
        val detail = WearTaskViewModel(tasks, 1)
        collect(detail.task)

        detail.setDone(true)
        advanceUntilIdle()

        assertTrue(detail.task.first { it?.done == true }!!.done)
        assertEquals(WearTaskGroup.DONE, list.state.value.sections.last().group)
    }

    private companion object {
        const val COMPLETED_MOW =
            """{"id":1,"name":"Mow the lawn","due_date":"2026-11-01","done":1,""" +
                """"done_timestamp":"2026-11-02 12:00:00","category_id":1}"""
    }
}
