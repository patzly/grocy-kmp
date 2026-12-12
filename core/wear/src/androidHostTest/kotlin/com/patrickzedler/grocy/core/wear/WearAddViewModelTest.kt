package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.data.settings.ShoppingListOptionsRepository
import com.patrickzedler.grocy.core.data.settings.ShoppingModeSettingsRepository
import com.patrickzedler.grocy.core.testing.FakeSettingsStore
import com.patrickzedler.grocy.core.testing.MasterDataJson
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import androidx.lifecycle.SavedStateHandle
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class WearAddViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)
    private val server = environment.server
    private val settings = FakeSettingsStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        environment.close()
        Dispatchers.resetMain()
    }

    private suspend fun TestScope.viewModel(
        savedState: SavedStateHandle = SavedStateHandle(),
    ): WearAddViewModel {
        val scope = backgroundScope + UnconfinedTestDispatcher(testScheduler)
        val shoppingList = WearShoppingList(
            shopping = environment.shoppingListRepository,
            masterData = environment.repository,
            options = ShoppingListOptionsRepository(settings, scope),
            modeSettings = ShoppingModeSettingsRepository(settings, scope),
            language = "en",
            decimalSeparator = '.',
        )
        shoppingList.refresh()
        val add = WearShoppingAdd(
            shopping = environment.shoppingListRepository,
            masterData = environment.repository,
            shoppingList = shoppingList,
            language = "en",
            decimalSeparator = '.',
        )
        return WearAddViewModel(add, savedState).also { viewModel ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.state.collect {}
            }
        }
    }

    private fun addedProductBody(): String {
        val request = server.requestsTo("/api/stock/shoppinglist/add-product", HttpMethod.Post)
        return (request.single().body as TextContent).text
    }

    @Test
    fun whatWasSaidItsAmountAndChoiceAreKeptForAfterTheProcessEnded() = runTest(dispatcher) {
        val savedState = SavedStateHandle()
        val viewModel = viewModel(savedState)

        viewModel.start("mil")
        viewModel.select(WearAddChoice.Product(1))
        viewModel.setAmount(4)
        advanceUntilIdle()

        assertEquals("mil", savedState[TEXT_KEY])
        assertEquals(4, savedState[AMOUNT_KEY])
        assertEquals("product:1", savedState[CHOICE_KEY])
    }

    @Test
    fun theAddPageShowsWhatWasKeptAgain() = runTest(dispatcher) {
        val savedState = SavedStateHandle(
            mapOf(TEXT_KEY to "mil", AMOUNT_KEY to 3, CHOICE_KEY to "product:1"),
        )

        val viewModel = viewModel(savedState)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("mil", state.text)
        assertEquals(3, state.amount)
        assertEquals(WearAddChoice.Product(1), state.choice)
    }

    @Test
    fun theExactMatchIsAddedInItsPurchaseUnit() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.start("2 milk")
        advanceUntilIdle()

        viewModel.add()
        advanceUntilIdle()

        val body = addedProductBody()
        assertTrue(""""product_id":1""" in body && """"list_id":1""" in body, body)
        assertTrue(""""qu_id":2""" in body, body)
        // 2 packs of 6 pieces, in the stock unit
        val amount = Regex(""""product_amount":([\d.]+)""").find(body)!!.groupValues[1]
        assertEquals(12.0, amount.toDouble(), 0.0001)
        assertEquals(WearAddEvent.ADDED, viewModel.event.value)
    }

    @Test
    fun aNoteKeepsWhatWasSaid() = runTest(dispatcher) {
        server.respond(
            "/api/objects/shopping_list/${MasterDataJson.CREATED_ID}",
            body = """{"id":${MasterDataJson.CREATED_ID},"shopping_list_id":1,""" +
                """"note":"2 batteries","amount":"1","done":0}""",
        )
        val viewModel = viewModel()
        viewModel.start("2 batteries")
        advanceUntilIdle()

        viewModel.add()
        advanceUntilIdle()

        val body = server.requestsTo("/api/objects/shopping_list", HttpMethod.Post).single().body
        assertTrue(""""note":"2 batteries"""" in (body as TextContent).text, body.text)
        assertEquals(WearAddEvent.ADDED, viewModel.event.value)
    }

    @Test
    fun withoutAnExactMatchTheProductMustBeChosen() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.start("mil")
        advanceUntilIdle()

        viewModel.add()
        advanceUntilIdle()
        val path = "/api/stock/shoppinglist/add-product"
        assertTrue(server.requestsTo(path, HttpMethod.Post).isEmpty())

        viewModel.select(WearAddChoice.Product(1))
        viewModel.setAmount(1)
        viewModel.add()
        advanceUntilIdle()
        assertTrue(""""product_id":1""" in addedProductBody())
    }

    @Test
    fun theAmountStaysWithinWhatTheStepperOffers() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.start("milk")

        viewModel.setAmount(0)
        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.amount)

        viewModel.setAmount(500)
        advanceUntilIdle()
        assertEquals(99, viewModel.state.value.amount)
    }

    @Test
    fun offlineTheItemIsQueuedLikeOnThePhone() = runTest(dispatcher) {
        val viewModel = viewModel()
        viewModel.start("milk")
        advanceUntilIdle()
        server.unreachable = true

        viewModel.add()
        advanceUntilIdle()

        assertEquals(WearAddEvent.ADDED, viewModel.event.value)
        assertEquals(false, viewModel.state.value.isSaving)
        val queued = environment.database.shoppingListDao().pendingAdditions().single()
        assertEquals(1, queued.productId)
    }
}
