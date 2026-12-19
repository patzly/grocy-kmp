package com.patrickzedler.grocy.core.assistant

import com.patrickzedler.grocy.core.testing.MasterDataJson
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class AssistantActionsTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)
    private val server = environment.server
    private var loggedIn = true
    private val actions = AssistantActions(
        masterData = environment.repository,
        stock = environment.stockRepository,
        shopping = environment.shoppingListRepository,
        chores = environment.choresRepository,
        tasks = environment.tasksRepository,
        batteries = environment.batteriesRepository,
        isLoggedIn = { loggedIn },
        language = { "en" },
        now = { "2026-11-02 12:00:00" },
        decimalSeparator = '.',
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        environment.close()
        Dispatchers.resetMain()
    }

    private fun bodies(path: String) =
        server.requestsTo(path, HttpMethod.Post).map { (it.body as TextContent).text }

    @Test
    fun aProductGoesOnTheListInItsPurchaseUnitDownloadingWhatIsMissing() = runTest(dispatcher) {
        val name = actions.addToShoppingList("milk", amount = 2.0, listName = null)

        assertEquals("Milk", name)
        assertEquals(
            listOf(
                """{"product_id":1,"list_id":1,"product_amount":12.0,"qu_id":2,""" +
                    """"note":"Low fat"}""",
            ),
            bodies("/api/stock/shoppinglist/add-product"),
        )
    }

    @Test
    fun somethingThatIsNoProductGoesOnTheNamedListAsNote() = runTest(dispatcher) {
        server.respond(
            "/api/objects/shopping_list/${MasterDataJson.CREATED_ID}",
            body = """{"id":${MasterDataJson.CREATED_ID},"shopping_list_id":2,""" +
                """"note":"Light bulbs","amount":"1","done":0}""",
        )

        val name = actions.addToShoppingList("Light bulbs", amount = null, listName = "hardware")

        assertEquals("Light bulbs", name)
        val created = bodies("/api/objects/shopping_list").single()
        assertTrue(""""shopping_list_id":2""" in created, created)
        assertTrue(""""note":"Light bulbs"""" in created, created)
    }

    @Test
    fun severalMatchingProductsAreNamedToAskWhichOne() = runTest(dispatcher) {
        server.respond(
            "/api/objects/products",
            body = """[{"id":1,"name":"Apple juice","active":1,"qu_id_stock":1},""" +
                """{"id":2,"name":"Orange juice","active":1,"qu_id_stock":1}]""",
        )

        val error = assertFailsWith<AssistantException.Ambiguous> {
            actions.addToShoppingList("juice", amount = 1.0, listName = null)
        }

        assertEquals(listOf("Apple juice", "Orange juice"), error.candidates)
        assertEquals(emptyList(), bodies("/api/stock/shoppinglist/add-product"))
    }

    @Test
    fun aZeroAmountIsRejected() = runTest(dispatcher) {
        assertFailsWith<AssistantException.InvalidAmount> {
            actions.addToShoppingList("Milk", amount = 0.0, listName = null)
        }
    }

    @Test
    fun theShoppingListIsReadOutWithAmountsOpenItemsFirst() = runTest(dispatcher) {
        environment.repository.refresh()
        environment.shoppingListRepository.refresh()

        val list = actions.shoppingList(listName = null)

        assertEquals("Shopping list", list.name)
        assertEquals(
            listOf(
                AssistantShoppingItem("Milk", amount = "1 Pack", note = "Low fat", done = false),
                AssistantShoppingItem("Batteries", amount = null, note = null, done = true),
            ),
            list.items,
        )
    }

    @Test
    fun anItemIsCheckedOffByItsProductsName() = runTest(dispatcher) {
        environment.repository.refresh()
        environment.shoppingListRepository.refresh()

        val name = actions.checkOffShoppingListItem("Milk", listName = null)
        advanceUntilIdle()

        assertEquals("Milk", name)
        val checkOffs = server.requestsTo("/api/objects/shopping_list/5", HttpMethod.Put)
            .map { (it.body as TextContent).text }
        assertEquals(listOf("""{"done":1}"""), checkOffs)
    }

    @Test
    fun consumingWithoutAmountTakesGrocysDefaultConsumeAmount() = runTest(dispatcher) {
        environment.repository.refresh()

        actions.consumeProduct("Milk", amount = null)

        val body = bodies("/api/stock/products/1/consume").single()
        assertTrue(body.startsWith("""{"amount":1.0,"""), body)
    }

    @Test
    fun consumingOfflineSaysTheServerIsNeeded() = runTest(dispatcher) {
        environment.repository.refresh()
        server.unreachable = true

        assertFailsWith<AssistantException.Offline> {
            actions.consumeProduct("Milk", amount = 1.0)
        }
    }

    @Test
    fun grocysReasonForRefusingABookingIsPassedOn() = runTest(dispatcher) {
        environment.repository.refresh()
        server.respond(
            "/api/stock/products/1/consume",
            status = HttpStatusCode.BadRequest,
            body = """{"error_message":"Amount to be consumed cannot be > current stock amount"}""",
            method = HttpMethod.Post,
        )

        val error = assertFailsWith<AssistantException.Rejected> {
            actions.consumeProduct("Milk", amount = 10.0)
        }

        assertEquals("Amount to be consumed cannot be > current stock amount", error.message)
    }

    @Test
    fun aPurchaseIsBookedInThePurchaseUnitWithTheProductsDefaults() = runTest(dispatcher) {
        server.respond(
            "/api/stock/products/1/add",
            body = MasterDataJson.BOOKING,
            method = HttpMethod.Post,
        )

        actions.purchaseProduct("Milk", amount = 1.0)

        assertEquals(
            listOf("""{"amount":6.0,"price":0.0,"note":""}"""),
            bodies("/api/stock/products/1/add"),
        )
    }

    @Test
    fun theStockIsReadWithItsUnitAndWhatIsOpened() = runTest(dispatcher) {
        val stock = actions.productStock("Milk")

        assertEquals(AssistantStock("Milk", amount = "3 Pieces", opened = "1 Piece"), stock)
    }

    @Test
    fun aChoreIsTrackedAtItsNextScheduleLikeGrocysMainButton() = runTest(dispatcher) {
        val name = actions.trackChore("vacuum")
        advanceUntilIdle()

        assertEquals("Vacuum", name)
        assertEquals(
            listOf("""{"tracked_time":"2026-11-02 08:00:00","skipped":false}"""),
            bodies("/api/chores/1/execute"),
        )
    }

    @Test
    fun anOpenTaskIsCompletedNow() = runTest(dispatcher) {
        val name = actions.completeTask("mow the lawn")
        advanceUntilIdle()

        assertEquals("Mow the lawn", name)
        assertEquals(1, server.requestsTo("/api/tasks/1/complete", HttpMethod.Post).size)
    }

    @Test
    fun aBatteryIsChargedNow() = runTest(dispatcher) {
        val name = actions.chargeBattery("Remote")
        advanceUntilIdle()

        assertEquals("Remote", name)
        assertEquals(
            listOf("""{"tracked_time":"2026-11-02 12:00:00"}"""),
            bodies("/api/batteries/1/charge"),
        )
    }

    @Test
    fun nothingHappensWithoutLogin() = runTest(dispatcher) {
        loggedIn = false

        assertFailsWith<AssistantException.NotLoggedIn> { actions.trackChore("Vacuum") }
        assertEquals(emptyList(), bodies("/api/chores/1/execute"))
    }
}
