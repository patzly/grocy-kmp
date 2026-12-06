package com.patrickzedler.grocy.feature.settings.impl.pending

import com.patrickzedler.grocy.core.data.sync.DiscardedExecutionsRepository
import com.patrickzedler.grocy.core.data.sync.PendingRepository
import com.patrickzedler.grocy.core.model.sync.PendingChangeKind
import com.patrickzedler.grocy.core.model.sync.PendingGroup
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpMethod
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class PendingViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        environment.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): PendingViewModel {
        val pending = PendingRepository(
            scope = backgroundScope + UnconfinedTestDispatcher(testScheduler),
            shoppingLists = environment.shoppingListRepository,
            tasks = environment.tasksRepository,
            mealPlan = environment.mealPlanRepository,
            recipes = environment.recipesRepository,
            chores = environment.choresRepository,
            batteries = environment.batteriesRepository,
            masterData = environment.repository,
            discardedExecutions = DiscardedExecutionsRepository(environment.database),
        )
        return PendingViewModel(pending)
    }

    private suspend fun TestScope.trackOffline() {
        environment.choresRepository.refresh()
        environment.tasksRepository.refresh()
        environment.server.unreachable = true
        environment.choresRepository.track(1, "2026-12-05 10:00:00")
        environment.tasksRepository.complete(1, "2026-12-05 11:00:00")
        advanceUntilIdle()
    }

    @Test
    fun whatWasDoneOfflineShowsByArea() = runTest(dispatcher) {
        trackOffline()

        val viewModel = viewModel()

        // Room answers some of its many queries on a thread of its own
        val overview = viewModel.overview.first { !it.isEmpty }
        assertEquals(
            listOf(PendingGroup.CHORES, PendingGroup.TASKS),
            overview.groups.map { it.first },
        )
        assertEquals(PendingChangeKind.CHORE_DONE, overview.changes.first().kind)
        assertEquals("Vacuum", overview.changes.first().name)
        assertTrue(overview.hasFailed)
    }

    @Test
    fun sendingNowSendsEverythingOnceTheServerCanBeReached() = runTest(dispatcher) {
        trackOffline()
        val viewModel = viewModel()
        environment.server.unreachable = false
        environment.server.requests.clear()

        viewModel.sendNow()
        assertTrue(viewModel.isSending)
        advanceUntilIdle()

        assertFalse(viewModel.isSending)
        environment.choresRepository.queuedExecutions.first { it.isEmpty() }
        assertEquals(
            1,
            environment.server.requestsTo("/api/chores/1/execute", HttpMethod.Post).size,
        )
    }

    @Test
    fun discardingAsksFirstAndThenForgetsTheChange() = runTest(dispatcher) {
        trackOffline()
        val viewModel = viewModel()
        val chore = viewModel.overview.first { !it.isEmpty }.changes.first()

        viewModel.askDiscard(chore)
        assertEquals(chore, viewModel.discarding)
        viewModel.confirmDiscard()
        advanceUntilIdle()

        assertNull(viewModel.discarding)
        assertEquals(emptyList(), environment.choresRepository.queuedExecutions.first())
        val groups = viewModel.overview.first { it.groups.size == 1 }.groups
        assertEquals(listOf(PendingGroup.TASKS), groups.map { it.first })
    }

    @Test
    fun cancellingTheQuestionKeepsTheChange() = runTest(dispatcher) {
        trackOffline()
        val viewModel = viewModel()

        viewModel.askDiscard(viewModel.overview.first { !it.isEmpty }.changes.first())
        viewModel.cancelDiscard()
        advanceUntilIdle()

        assertNull(viewModel.discarding)
        assertEquals(1, environment.choresRepository.queuedExecutions.first().size)
    }
}
