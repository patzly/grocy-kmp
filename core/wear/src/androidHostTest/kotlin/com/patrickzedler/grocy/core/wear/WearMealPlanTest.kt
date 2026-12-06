package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.model.recipes.RecipeStatus
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.model.text.epochDayOf
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpMethod
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class WearMealPlanTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)
    private val server = environment.server
    private val mealPlan = WearMealPlan(
        mealPlan = environment.mealPlanRepository,
        recipes = environment.recipesRepository,
        masterData = environment.repository,
        language = "en",
        decimalSeparator = '.',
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

    private fun TestScope.list(): WearMealPlanViewModel =
        WearMealPlanViewModel(mealPlan, today).also { collect(it.state) }

    private fun TestScope.entry(id: Int): WearMealEntryViewModel {
        list()
        advanceUntilIdle()
        return WearMealEntryViewModel(mealPlan, id).also { viewModel ->
            collect(viewModel.detail)
            advanceUntilIdle()
        }
    }

    @Test
    fun theListShowsTodayWithTheRecipesStatusAndTomorrow() = runTest(dispatcher) {
        val viewModel = list()
        advanceUntilIdle()

        val (today, tomorrow) = viewModel.state.value.days
        assertEquals(
            listOf(null to listOf("Milk"), "Breakfast" to listOf("Pancakes")),
            today.sections.map { section -> section.name to section.entries.map { it.title } },
        )
        val pancakes = today.sections[1].entries.single()
        assertEquals(RecipeStatus.ON_SHOPPING_LIST, pancakes.status)
        assertEquals("2", pancakes.servings)
        assertEquals(listOf("Eat out"), tomorrow.sections.single().entries.map { it.title })
    }

    @Test
    fun aRecipeEntryHasItsIngredientsAndSteps() = runTest(dispatcher) {
        val viewModel = entry(1)

        val detail = viewModel.detail.value!!
        assertEquals(listOf("2 Pieces Milk", "a slice Bread"), detail.ingredients.map { it.text })
        assertEquals(listOf(false, true), detail.ingredients.map { it.missing })
        assertEquals(listOf("Mix and fry"), detail.steps)
        assertTrue(detail.canConsume)
    }

    @Test
    fun markingDoneWorksOfflineAndWaitsToBeSent() = runTest(dispatcher) {
        val viewModel = entry(2)
        server.unreachable = true

        viewModel.setDone(true)
        advanceUntilIdle()

        val entry = viewModel.detail.value!!.entry
        assertTrue(entry.done)
        assertEquals(SyncState.FAILED, entry.sync)
    }

    @Test
    fun consumingBooksThePlannedRecipeAndMarksItDone() = runTest(dispatcher) {
        val viewModel = entry(1)

        viewModel.consume()
        advanceUntilIdle()

        assertEquals(1, server.requestsTo("/api/recipes/-3/consume", HttpMethod.Post).size)
        assertEquals(1, server.requestsTo("/api/objects/meal_plan/1", HttpMethod.Put).size)
        assertEquals(WearMealEvent.CONSUMED, viewModel.event.value)
    }

    @Test
    fun consumingOfflineBooksNothingAndSaysSo() = runTest(dispatcher) {
        val viewModel = entry(1)
        server.unreachable = true

        viewModel.consume()
        advanceUntilIdle()

        assertEquals(WearMealEvent.OFFLINE, viewModel.event.value)
        assertFalse(viewModel.isBusy.value)
        assertFalse(viewModel.detail.value!!.entry.done)
    }
}
