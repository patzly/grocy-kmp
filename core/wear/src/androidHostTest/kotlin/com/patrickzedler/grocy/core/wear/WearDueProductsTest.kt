package com.patrickzedler.grocy.core.wear

import com.patrickzedler.grocy.core.model.text.epochDayOf
import com.patrickzedler.grocy.core.testing.MasterDataJson
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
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

class WearDueProductsTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)
    private val server = environment.server
    private val products = WearDueProducts(
        stock = environment.stockRepository,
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

    private fun TestScope.list(): WearDueProductsViewModel =
        WearDueProductsViewModel(products, today).also { collect(it.state) }

    private fun TestScope.detail(): WearProductViewModel {
        list()
        advanceUntilIdle()
        return WearProductViewModel(products, 1, today).also { viewModel ->
            collect(viewModel.detail)
            collect(viewModel.canUndo)
            advanceUntilIdle()
        }
    }

    private fun consumeBody(): String {
        val request = server.requestsTo("/api/stock/products/1/consume", HttpMethod.Post)
        return (request.single().body as TextContent).text
    }

    @Test
    fun theListDownloadsTheAmountsTheProductsAndTheLocations() = runTest(dispatcher) {
        val viewModel = list()
        advanceUntilIdle()

        val milk = viewModel.state.value.sections.single().items.single()
        assertEquals(WearProductGroup.OVERDUE, viewModel.state.value.sections.single().group)
        assertEquals("Milk", milk.name)
        assertEquals("3 Pieces", milk.amount)
        assertEquals("Fridge", milk.location)
    }

    @Test
    fun consumingBooksTheQuickConsumeAmountAndCanBeUndone() = runTest(dispatcher) {
        val viewModel = detail()

        viewModel.consume()
        advanceUntilIdle()

        assertTrue(""""amount":1.0""" in consumeBody() && """"spoiled":false""" in consumeBody())
        assertEquals(WearProductEvent.CONSUMED, viewModel.event.value)
        assertTrue(viewModel.canUndo.value)

        viewModel.undo()
        advanceUntilIdle()

        val undo = "/api/stock/transactions/${MasterDataJson.TRANSACTION_ID}/undo"
        assertEquals(1, server.requestsTo(undo, HttpMethod.Post).size)
        assertEquals(WearProductEvent.UNDONE, viewModel.event.value)
        assertFalse(viewModel.canUndo.value)
    }

    @Test
    fun spoiledConsumesTheQuickAmountAsSpoiled() = runTest(dispatcher) {
        val viewModel = detail()

        viewModel.consumeSpoiled()
        advanceUntilIdle()

        assertTrue(""""spoiled":true""" in consumeBody())
        assertEquals(WearProductEvent.SPOILED, viewModel.event.value)
    }

    @Test
    fun consumeAllBooksTheWholeStock() = runTest(dispatcher) {
        val viewModel = detail()

        viewModel.consumeAll()
        advanceUntilIdle()

        assertTrue(""""amount":3.0""" in consumeBody())
    }

    @Test
    fun openingBooksTheQuickOpenAmount() = runTest(dispatcher) {
        val viewModel = detail()

        viewModel.open()
        advanceUntilIdle()

        val request = server.requestsTo("/api/stock/products/1/open", HttpMethod.Post)
        assertTrue(""""amount":1.0""" in (request.single().body as TextContent).text)
        assertEquals(WearProductEvent.OPENED, viewModel.event.value)
    }

    @Test
    fun offlineNothingIsBookedAndTheWatchSaysSo() = runTest(dispatcher) {
        val viewModel = detail()
        server.unreachable = true

        viewModel.consume()
        advanceUntilIdle()

        assertEquals(WearProductEvent.OFFLINE, viewModel.event.value)
        assertFalse(viewModel.canUndo.value)
        assertFalse(viewModel.isBusy.value)
    }
}
