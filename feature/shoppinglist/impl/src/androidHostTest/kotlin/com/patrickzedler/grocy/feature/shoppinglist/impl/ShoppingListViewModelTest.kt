package com.patrickzedler.grocy.feature.shoppinglist.impl

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import app.cash.turbine.test
import com.patrickzedler.grocy.core.data.settings.ShoppingListOptionsRepository
import com.patrickzedler.grocy.core.data.util.RefreshError
import com.patrickzedler.grocy.core.forms.ChangeError
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListField
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListGrouping
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListStatus
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.testing.FakeGrocyServer
import com.patrickzedler.grocy.core.testing.FakeSettingsStore
import com.patrickzedler.grocy.core.testing.MasterDataJson
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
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

class ShoppingListViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)
    private val settingsStore = FakeSettingsStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        environment.close()
        Dispatchers.resetMain()
    }

    private var options: ShoppingListOptionsRepository? = null

    private fun TestScope.viewModel(listId: Int? = null): ShoppingListViewModel {
        val options = ShoppingListOptionsRepository(
            settingsStore,
            // Unconfined, so the options are read right away like at app start
            backgroundScope + UnconfinedTestDispatcher(testScheduler),
        )
        this@ShoppingListViewModelTest.options = options
        return ShoppingListViewModel(
            listId = listId,
            masterData = environment.repository,
            stock = environment.stockRepository,
            shoppingLists = environment.shoppingListRepository,
            optionsRepository = options,
            computeDispatcher = dispatcher,
            decimalSeparator = '.',
            language = "en",
        ).also {
            backgroundScope.launch { it.state.collect {} }
            advanceUntilIdle()
        }
    }

    private val ShoppingListViewModel.rows
        get() = state.value?.groups?.flatMap { it.rows }.orEmpty()

    private fun doneRequests(itemId: Int) = environment.server
        .requestsTo("/api/objects/shopping_list/$itemId", HttpMethod.Put)
        .map { (it.body as TextContent).text }

    @Test
    fun listIsDownloadedAndShownByProductGroup() = runTest(dispatcher) {
        val viewModel = viewModel()

        val state = viewModel.state.value!!
        assertEquals(1, state.list?.id)
        assertEquals(
            listOf(ShoppingListGroupTitle.Text("Dairy"), ShoppingListGroupTitle.Ungrouped),
            state.groups.map { it.title },
        )
        // Milk's 6 pieces in packs of 6; only its sub product is below its min. stock amount
        val milk = viewModel.rows.first { it.id == 5 }
        assertEquals("1 Pack", milk.amount)
        assertFalse(milk.isBelowMinStock)
        assertEquals("Bring bags", state.notes)
        assertEquals(
            listOf(
                ShoppingListChoice(2, "Hardware store", 0),
                ShoppingListChoice(1, "Shopping list", 2),
            ),
            state.lists,
        )
        // Milk's last price of 1 per piece
        assertEquals(6.0, state.totalValue)
    }

    @Test
    fun anotherListIsShownWhenChosen() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.selectList(2)
        advanceUntilIdle()

        assertEquals("Hardware store", viewModel.state.value?.list?.name)
        assertTrue(viewModel.state.value!!.isEmpty)
    }

    @Test
    fun checkingOffWorksOfflineAndIsSentOnceOnline() = runTest(dispatcher) {
        val viewModel = viewModel()
        environment.server.unreachable = true

        viewModel.toggleDone(viewModel.rows.first { it.id == 5 })
        advanceUntilIdle()

        assertTrue(viewModel.rows.first { it.id == 5 }.done)
        assertEquals(
            mapOf(5 to SyncState.FAILED),
            viewModel.state.value?.syncStates,
        )

        environment.server.unreachable = false
        environment.server.requests.clear()
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(listOf("""{"done":1}"""), doneRequests(5))
        assertEquals(emptyMap(), viewModel.state.value?.syncStates)
    }

    @Test
    fun offlineRefreshKeepsTheStoredList() = runTest(dispatcher) {
        val viewModel = viewModel()
        environment.server.unreachable = true

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(RefreshError.OFFLINE, viewModel.refresh.value.error)
        assertEquals(2, viewModel.rows.size)
    }

    @Test
    fun deletingOfflineReportsIt() = runTest(dispatcher) {
        val viewModel = viewModel()
        environment.server.unreachable = true

        viewModel.events.test {
            viewModel.delete(viewModel.rows.first())
            advanceUntilIdle()

            val event = assertIs<ShoppingListEvent.Failed>(awaitItem())
            assertEquals(ChangeError.Offline, event.error)
        }
        assertEquals(2, viewModel.rows.size)
    }

    @Test
    fun clearingAsksFirstNamingTheList() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.requestClear()
        val dialog = assertIs<ShoppingListDialog.ClearList>(viewModel.dialog)
        assertEquals("Shopping list", dialog.name)
        viewModel.clear(dialog.listId)
        advanceUntilIdle()

        assertNull(viewModel.dialog)
        val clear = environment.server
            .requestsTo("/api/stock/shoppinglist/clear", HttpMethod.Post).single()
        assertEquals("""{"list_id":1,"done_only":false}""", (clear.body as TextContent).text)
    }

    @Test
    fun clearingDoneItemsAsksNothing() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.clearDone()
        advanceUntilIdle()

        val clear = environment.server
            .requestsTo("/api/stock/shoppinglist/clear", HttpMethod.Post).single()
        assertEquals("""{"list_id":1,"done_only":true}""", (clear.body as TextContent).text)
    }

    @Test
    fun theFirstListCannotBeDeleted() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.requestDeleteList()

        assertNull(viewModel.dialog)
    }

    @Test
    fun deletedListShowsTheFirstOneAgain() = runTest(dispatcher) {
        val viewModel = viewModel(listId = 2)

        viewModel.requestDeleteList()
        val dialog = assertIs<ShoppingListDialog.DeleteList>(viewModel.dialog)
        viewModel.deleteList(dialog.listId)
        advanceUntilIdle()

        assertEquals(
            1,
            environment.server.requestsTo("/api/objects/shopping_lists/2", HttpMethod.Delete).size,
        )
        assertEquals(1, viewModel.state.value?.list?.id)
    }

    @Test
    fun copiedListIsShownOnceGrocyCreatedIt() = runTest(dispatcher) {
        environment.server.respond(
            FakeGrocyServer.SYSTEM_INFO_PATH,
            body = """{"grocy_version":{"Version":"4.8.0","ReleaseDate":"2026-12-18"}}""",
        )
        val viewModel = viewModel(listId = 2)
        environment.server.respond(
            "/api/stock/shoppinglist/copy",
            body = """{"created_object_id":3}""",
            method = HttpMethod.Post,
        )
        environment.server.respond(
            "/api/objects/shopping_lists",
            body = MasterDataJson.SHOPPING_LISTS.dropLast(1) +
                """,{"id":3,"name":"Copy of Hardware store","description":null}]""",
        )

        viewModel.copyList()
        advanceUntilIdle()

        val copies = environment.server.requestsTo("/api/stock/shoppinglist/copy", HttpMethod.Post)
        assertEquals("""{"list_id":2}""", (copies.single().body as TextContent).text)
        assertEquals("Copy of Hardware store", viewModel.state.value?.list?.name)
    }

    @Test
    fun copyingListsOnAnOlderGrocyTellsItNeedsAnUpdate() = runTest(dispatcher) {
        val viewModel = viewModel(listId = 2)

        viewModel.events.test {
            viewModel.copyList()
            advanceUntilIdle()

            // The fake server is Grocy 4.7.1, whose API cannot copy lists yet
            assertEquals(ShoppingListEvent.NeedsGrocy("4.8.0"), awaitItem())
        }
        val copies = environment.server.requestsTo("/api/stock/shoppinglist/copy", HttpMethod.Post)
        assertTrue(copies.isEmpty())
    }

    @Test
    fun statusFilterShowsOnlyDoneItems() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.setStatus(ShoppingListStatus.DONE)
        advanceUntilIdle()

        assertEquals(listOf(6), viewModel.rows.map { it.id })
        viewModel.clearFilter()
        advanceUntilIdle()
        assertEquals(2, viewModel.rows.size)
    }

    @Test
    fun picturesAreStoredForOfflineOnlyWhileShown() = runTest(dispatcher) {
        environment.server.respond(BREAD_PICTURE, body = "jpeg")
        val viewModel = viewModel()
        assertFalse(BREAD_PICTURE in environment.server.requestedPaths)

        viewModel.setFieldShown(ShoppingListField.PICTURE, shown = true)
        advanceUntilIdle()
        environment.server.unreachable = true

        assertEquals("jpeg", viewModel.pictures.thumbnail("x1bread.jpg")?.decodeToString())
        // The viewer has no sharper picture offline
        assertEquals("jpeg", viewModel.pictures.picture("x1bread.jpg", 1200)?.decodeToString())
        assertNull(viewModel.pictures.thumbnail("unknown.jpg"))
    }

    @Test
    fun tableOptionsAreKept() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.setGrouping(ShoppingListGrouping.NONE)
        viewModel.setFieldShown(ShoppingListField.BARCODES, shown = true)
        advanceUntilIdle()

        val options = settingsStore.shoppingListOptions.value
        assertEquals(ShoppingListGrouping.NONE, options.grouping)
        assertTrue(ShoppingListField.BARCODES in options.fields)
        assertNull(viewModel.state.value!!.groups.single().title)
    }

    @Test
    fun notesOfflineCloseTheirDialogAndAreSentOnceOnline() = runTest(dispatcher) {
        val viewModel = viewModel()
        environment.server.unreachable = true

        viewModel.editNotes()
        viewModel.notes!!.text.setTextAndPlaceCursorAtEnd("Bring bags\nand coins")
        viewModel.saveNotes()
        advanceUntilIdle()

        assertNull(viewModel.notes)
        assertEquals("Bring bags\nand coins", viewModel.state.value?.notes)
        assertEquals(SyncState.FAILED, viewModel.state.value?.notesSync)
        environment.server.unreachable = false
        viewModel.refresh()
        advanceUntilIdle()
        assertNull(viewModel.state.value?.notesSync)
    }

    @Test
    fun statusFilterIsTheOneTheShoppingModeShares() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.setStatus(ShoppingListStatus.DONE)
        advanceUntilIdle()

        assertEquals(ShoppingListStatus.DONE, options?.status?.value)
        assertEquals(listOf(6), viewModel.rows.map { it.id })
    }

    @Test
    fun notesAreSavedAsHtml() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.editNotes()
        assertEquals("Bring bags", viewModel.notes?.text?.text.toString())
        viewModel.saveNotes(clear = true)
        advanceUntilIdle()

        assertNull(viewModel.notes)
        val put = environment.server
            .requestsTo("/api/objects/shopping_lists/1", HttpMethod.Put).single()
        assertEquals("""{"description":""}""", (put.body as TextContent).text)
    }

    private fun savedSetting(key: String) = environment.server
        .requestsTo("/api/user/settings/$key", HttpMethod.Put)
        .map { (it.body as TextContent).text }

    @Test
    fun printOpensWithGrocysDefaultLayout() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.openPrint()

        assertEquals(
            ShoppingListPrintLayout(showHeader = true, groupByProductGroup = true, asList = false),
            viewModel.print?.layout,
        )
    }

    @Test
    fun printOptionsAreSavedAsGrocysUserSettings() = runTest(dispatcher) {
        val viewModel = viewModel()

        viewModel.openPrint()
        viewModel.setPrintGrouped(false)
        viewModel.setPrintAsList(true)
        advanceUntilIdle()

        assertEquals(
            ShoppingListPrintLayout(showHeader = true, groupByProductGroup = false, asList = true),
            viewModel.print?.layout,
        )
        assertEquals(
            listOf("""{"value":false}"""),
            savedSetting("shopping_list_print_group_by_product_group"),
        )
        assertEquals(
            listOf("""{"value":"list"}"""),
            savedSetting("shopping_list_print_layout_type"),
        )
    }

    @Test
    fun printRowsAreEveryItemOfTheListWhateverTheFilter() = runTest(dispatcher) {
        val viewModel = viewModel()
        val all = viewModel.state.value?.allRows?.map { it.id }

        viewModel.setStatus(ShoppingListStatus.DONE)
        advanceUntilIdle()

        assertEquals(listOf(6), viewModel.rows.map { it.id })
        assertEquals(all, viewModel.state.value?.allRows?.map { it.id })
        assertTrue(all.orEmpty().size > 1)
    }

    @Test
    fun failedPrintStaysInItsDialog() = runTest(dispatcher) {
        val viewModel = viewModel()
        environment.server.respond(
            "/api/print/shoppinglist/thermal",
            HttpStatusCode.BadRequest,
            """{"error_message":"No printer"}""",
        )

        viewModel.openPrint()
        viewModel.printThermal()
        advanceUntilIdle()

        assertEquals(ChangeError.Failed("No printer"), viewModel.print?.error)
    }

    @Test
    fun addingDoneItemsToStockTakesOnlyTheDoneOnesWhateverIsShown() = runTest(dispatcher) {
        environment.server.respond(
            "/api/objects/shopping_list",
            body = """[{"id":5,"product_id":1,"shopping_list_id":1,"amount":6,"qu_id":2,""" +
                """"done":1},{"id":6,"product_id":2,"shopping_list_id":1,"amount":1,"qu_id":1,""" +
                """"done":0},{"id":7,"product_id":2,"shopping_list_id":1,"amount":2,"qu_id":1,""" +
                """"done":1}]""",
        )
        val viewModel = viewModel()
        viewModel.setStatus(ShoppingListStatus.UNDONE)
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.addDoneToStock()
            advanceUntilIdle()

            // By name: Bread, then Milk; the open Bread stays on the list
            val first = assertIs<ShoppingListEvent.OpenPurchase>(awaitItem())
            assertEquals(7, first.purchase.itemId)
            assertEquals(
                PurchaseProgress(position = 1, count = 2, queue = listOf(5)),
                first.progress,
            )
        }
    }

    @Test
    fun addingAllToStockOpensTheFirstPurchaseWithTheOthersQueued() = runTest(dispatcher) {
        environment.server.respond(
            "/api/objects/shopping_list",
            body = """[{"id":5,"product_id":1,"shopping_list_id":1,"amount":6,"qu_id":2},""" +
                """{"id":7,"product_id":2,"shopping_list_id":1,"amount":1,"qu_id":1}]""",
        )
        val viewModel = viewModel()

        viewModel.events.test {
            viewModel.addAllToStock()
            advanceUntilIdle()

            // Dairy first, then the ungrouped Bread
            val first = assertIs<ShoppingListEvent.OpenPurchase>(awaitItem())
            assertEquals(ShoppingListPurchase(5, 1, 6.0, 2), first.purchase)
            assertEquals(
                PurchaseProgress(position = 1, count = 2, queue = listOf(7)),
                first.progress,
            )
        }
    }

    @Test
    fun addingOneItemToStockHasNoProgress() = runTest(dispatcher) {
        environment.server.respond(
            "/api/objects/shopping_list",
            body = """[{"id":5,"product_id":1,"shopping_list_id":1,"amount":6,"qu_id":2}]""",
        )
        val viewModel = viewModel()
        advanceUntilIdle()
        val row = viewModel.state.value!!.groups.flatMap { it.rows }.single()

        viewModel.events.test {
            viewModel.addToStock(row)
            advanceUntilIdle()

            assertNull(assertIs<ShoppingListEvent.OpenPurchase>(awaitItem()).progress)
        }
    }

    private companion object {
        /** Grocy's path of "x1bread.jpg", whose name it takes in Base64. */
        const val BREAD_PICTURE = "/api/files/productpictures/eDFicmVhZC5qcGc="
    }
}
