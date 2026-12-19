package com.patrickzedler.grocy.core.data

import com.patrickzedler.grocy.core.data.auth.AuthRepository
import com.patrickzedler.grocy.core.data.batteries.BatteriesRepository
import com.patrickzedler.grocy.core.data.calendar.CalendarRepository
import com.patrickzedler.grocy.core.data.chores.ChoresRepository
import com.patrickzedler.grocy.core.data.equipment.EquipmentRepository
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository.Companion.NEW_OBJECT_ID
import com.patrickzedler.grocy.core.data.recipes.MealPlanRepository
import com.patrickzedler.grocy.core.data.recipes.RecipesRepository
import com.patrickzedler.grocy.core.data.shoppinglist.ShoppingListRepository
import com.patrickzedler.grocy.core.data.stock.StockRepository
import com.patrickzedler.grocy.core.data.tasks.TasksRepository
import com.patrickzedler.grocy.core.data.util.ServerChanges
import com.patrickzedler.grocy.core.database.createInMemoryGrocyDatabase
import com.patrickzedler.grocy.core.model.GrocyVersions
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.masterdata.Location
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.ProductBarcode
import com.patrickzedler.grocy.core.model.masterdata.QuantityUnitConversion
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntry
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntryType
import com.patrickzedler.grocy.core.model.recipes.Recipe
import com.patrickzedler.grocy.core.model.recipes.RecipeIngredient
import com.patrickzedler.grocy.core.model.server.UserSettingValue
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingList
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListItem
import com.patrickzedler.grocy.core.model.stock.ConsumeBooking
import com.patrickzedler.grocy.core.model.stock.InventoryBooking
import com.patrickzedler.grocy.core.model.stock.OpenBooking
import com.patrickzedler.grocy.core.model.stock.PurchaseBooking
import com.patrickzedler.grocy.core.model.stock.TransferBooking
import com.patrickzedler.grocy.core.model.sync.TrackedExecution
import com.patrickzedler.grocy.core.model.tasks.Task
import com.patrickzedler.grocy.core.network.GrocyApi
import com.patrickzedler.grocy.core.network.GrocyApiException
import com.patrickzedler.grocy.core.network.createGrocyHttpClient
import com.patrickzedler.grocy.core.testing.FakeCredentialStore
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assume.assumeTrue

/**
 * The repositories on a real Grocy, started by `tools/grocy-server/start.sh`: every version the
 * app supports has to understand what it sends and answer what it reads. Skipped without
 * GROCY_TEST_URL; `.github/workflows/grocy.yml` runs it on the oldest and the newest version.
 */
class GrocyServerTest {

    private val url: String? = System.getenv("GROCY_TEST_URL")
    private val connection by lazy { ServerConnection.ApiKey(url!!, API_KEY) }
    private val httpClient = lazy { createGrocyHttpClient() }
    private val api by lazy { GrocyApi(httpClient.value) }
    private val database = lazy { createInMemoryGrocyDatabase(queryContext = Dispatchers.IO) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val changes by lazy { ServerChanges(api, database.value) }

    private val auth by lazy { AuthRepository(FakeCredentialStore(), api) }
    private val masterData by lazy {
        MasterDataRepository(api, database.value, connection = { connection }, changes = changes)
    }
    private val stock by lazy {
        StockRepository(api, database.value, connection = { connection }, changes = changes)
    }
    private val shoppingLists by lazy {
        ShoppingListRepository(
            api, database.value, scope, connection = { connection }, changes = changes,
        )
    }
    private val chores by lazy {
        ChoresRepository(api, database.value, scope, connection = { connection }, changes = changes)
    }
    private val batteries by lazy {
        BatteriesRepository(
            api, database.value, scope, connection = { connection }, changes = changes,
        )
    }
    private val tasks by lazy {
        TasksRepository(api, database.value, scope, connection = { connection }, changes = changes)
    }
    private val recipes by lazy {
        RecipesRepository(api, database.value, connection = { connection }, changes = changes)
    }
    private val mealPlan by lazy {
        MealPlanRepository(
            api = api,
            database = database.value,
            scope = scope,
            connection = { connection },
            recipes = recipes,
            changes = changes,
        )
    }
    private val equipment by lazy {
        EquipmentRepository(api, database.value, connection = { connection }, changes = changes)
    }

    @BeforeTest
    fun skipWithoutServer() = assumeTrue("GROCY_TEST_URL is not set", url != null)

    @AfterTest
    fun tearDown() {
        scope.cancel()
        if (database.isInitialized()) database.value.close()
        if (httpClient.isInitialized()) httpClient.value.close()
    }

    // Real time: requests take theirs, and no timeout may fire early
    private fun serverTest(test: suspend () -> Unit) = runTest(timeout = 2.minutes) {
        withContext(Dispatchers.Default) {
            try {
                test()
            } catch (e: GrocyApiException.HttpError) {
                // Grocy's own explanation says which version lacks what
                throw AssertionError("HTTP ${e.statusCode}: ${e.serverMessage}", e)
            }
        }
    }

    @Test
    fun theLoginAcceptsTheKeyAndRejectsAWrongOne() = serverTest {
        assertEquals(1, auth.verify(connection).id)

        assertFailsWith<GrocyApiException.Unauthorized> {
            auth.verify(connection.copy(apiKey = "wrong"))
        }
    }

    @Test
    fun everyPageLoadsItsData() = serverTest {
        masterData.refresh()
        stock.refreshStockEntries()
        stock.refreshOverview(withShoppingLists = true)
        stock.refreshStockLog(since = null)
        shoppingLists.refresh()
        chores.refresh()
        chores.refreshExecutions(since = null)
        batteries.refresh()
        batteries.refreshChargeCycles(since = null)
        tasks.refresh()
        recipes.refresh()
        mealPlan.refresh()
        equipment.refresh()

        // The demo data has something on every page
        val loaded = mapOf(
            "products" to masterData.products.first(),
            "units" to masterData.quantityUnits.first(),
            "locations" to masterData.locations.first(),
            "stock" to masterData.stock.first(),
            "conversions" to masterData.resolvedQuantityUnitConversions.first(),
            "users" to masterData.users.first(),
            "stock entries" to stock.stockEntries.first(),
            "stock info" to stock.productStockInfo.first(),
            "stock journal" to stock.stockLog(since = "").first(),
            "shopping list items" to shoppingLists.items.first(),
            "chores" to chores.current.first(),
            "batteries" to batteries.current.first(),
            "tasks" to tasks.tasks.first(),
            "recipes" to recipes.recipes.first(),
            "ingredients" to recipes.ingredients.first(),
            "fulfillment" to recipes.fulfillment.first(),
            "meal plan" to mealPlan.entries.first(),
            "equipment" to equipment.equipment.first(),
        )
        assertEquals(emptySet(), loaded.filterValues { it.isEmpty() }.keys)
        assertNotNull(masterData.systemInfo.first())
        assertNotNull(masterData.currentUserId.first())
    }

    @Test
    fun theDetailsOfEveryObjectLoad() = serverTest {
        masterData.refresh()
        chores.refresh()
        batteries.refresh()
        recipes.refresh()

        masterData.products.first().forEach {
            stock.productStockDetails(it.id)
            masterData.refreshProductOverview(it.id, withPriceHistory = true)
        }
        chores.current.first().forEach { chores.refreshDetails(it.choreId) }
        batteries.current.first().forEach { batteries.refreshDetails(it.batteryId) }
        assertTrue(masterData.permissions().isNotEmpty())
        assertTrue(masterData.userPermissions(userId = 1).isNotEmpty())
        val calendar = CalendarRepository(
            api = api,
            connection = { connection },
            masterData = masterData,
            stock = stock,
            chores = chores,
            tasks = tasks,
            batteries = batteries,
            recipes = recipes,
            mealPlan = mealPlan,
        )
        assertTrue(calendar.sharingLink().startsWith("http"))
    }

    @Test
    fun stockBookingsChangeTheStockAndCanBeUndone() = serverTest {
        val (product, other) = newProduct()
        suspend fun amount() = stock.productStockDetails(product.id).stockAmount

        val purchase = stock.purchase(product.id, purchaseOf(10.0), emptyMap())
        assertEquals(10.0, amount())
        assertEquals(1.5, stock.productStockDetails(product.id).lastPrice)

        stock.consume(product.id, ConsumeBooking(amount = 2.0, spoiled = false))
        stock.open(product.id, OpenBooking(amount = 1.0))
        assertEquals(8.0, amount())
        assertEquals(1.0, stock.productStockDetails(product.id).stockAmountOpened)

        stock.transfer(
            product.id,
            TransferBooking(
                amount = 3.0,
                fromLocationId = product.locationId!!,
                toLocationId = other,
            ),
        )
        val locations = stock.productLocationAmounts(product.id, includeSubProducts = false)
        assertEquals(3.0, locations.single { it.locationId == other }.amount)

        val inventory = stock.inventory(
            product.id,
            InventoryBooking(
                newAmount = 20.0,
                bestBeforeDate = "2999-12-31",
                purchasedDate = null,
                price = 2.0,
                storeId = null,
                locationId = product.locationId,
                labelType = null,
                note = "",
            ),
            emptyMap(),
        )
        assertEquals(20.0, amount())

        stock.undoTransaction(inventory.transactionId!!, withShoppingLists = false)
        assertEquals(8.0, amount())
        assertNotNull(purchase.transactionId)
    }

    @Test
    fun aStockEntryIsEditedOpenedAndConsumed() = serverTest {
        val (product, _) = newProduct()
        stock.purchase(product.id, purchaseOf(4.0), emptyMap())
        suspend fun entry() =
            stock.productStockEntries(product.id, includeSubProducts = false).single()

        stock.edit(entry().copy(amount = 3.0, note = "Edited"), emptyMap())
        assertEquals(3.0, entry().amount)
        assertEquals("Edited", entry().note)

        stock.open(entry())
        assertTrue(entry().open)

        val booking = stock.consume(entry(), spoiled = true)
        assertEquals(0.0, stock.productStockDetails(product.id).stockAmount)

        stock.undo(booking!!)
        assertEquals(3.0, stock.productStockDetails(product.id).stockAmount)
    }

    @Test
    fun masterDataIsCreatedChangedAndDeleted() = serverTest {
        val (product, _) = newProduct()
        masterData.saveProduct(product.copy(description = "Changed", calories = 12.5))
        val changed = api.product(connection, product.id)
        assertEquals("Changed", changed.description)
        assertEquals(12.5, changed.calories)

        val barcode = masterData.saveProductBarcode(
            ProductBarcode(
                id = NEW_OBJECT_ID,
                productId = product.id,
                barcode = uniqueName("code"),
                amount = 2.0,
                quId = product.quIdStock,
            ),
            emptyMap(),
        )
        assertEquals(2.0, api.productBarcode(connection, barcode).amount)

        val otherUnit = api.quantityUnits(connection).first { it.id != product.quIdStock }
        masterData.saveQuantityUnitConversion(
            QuantityUnitConversion(
                id = NEW_OBJECT_ID,
                fromQuId = otherUnit.id,
                toQuId = product.quIdStock!!,
                factor = 6.0,
                productId = product.id,
            ),
            emptyMap(),
        )
        val resolved = api.resolvedQuantityUnitConversions(connection)
            .single { it.productId == product.id && it.fromQuId == otherUnit.id }
        assertEquals(6.0, resolved.factor)

        val version = api.systemInfo(connection).grocyVersion
        if (GrocyVersions.isAtLeast(version, GrocyVersions.PRODUCT_COPY)) {
            val copy = masterData.copyProduct(product.id)
            assertTrue(copy != product.id)
        }

        masterData.deleteObject(MasterDataRepository.PRODUCTS, product.id)
        assertNull(api.products(connection).firstOrNull { it.id == product.id })
    }

    @Test
    fun userSettingsAreSaved() = serverTest {
        masterData.reloadConfiguration()

        masterData.saveUserSetting("stock_due_soon_days", UserSettingValue.Whole(9))

        assertEquals(9, api.userSettings(connection).stockDueSoonDays)
    }

    @Test
    fun shoppingListsTakeItemsProductsAndNotes() = serverTest {
        val (product, _) = newProduct()
        val listId = shoppingLists.saveList(
            ShoppingList(id = NEW_OBJECT_ID, name = uniqueName("list")), emptyMap(),
        )
        suspend fun items() = api.shoppingListItems(connection).filter { it.listId == listId }

        shoppingLists.addProduct(product.id, listId, 2.0, product.quIdStock, null, emptyMap())
        shoppingLists.addProduct(product.id, listId, 3.0, product.quIdStock, null, emptyMap())
        assertEquals(5.0, items().single().amount)

        val note = shoppingLists.saveItem(
            ShoppingListItem(
                id = NEW_OBJECT_ID,
                listId = listId,
                productId = null,
                note = "Batteries",
                amount = 1.0,
                quId = null,
                done = false,
            ),
            emptyMap(),
        )
        shoppingLists.setDone(note, done = true)
        shoppingLists.sendPendingNow()
        assertTrue(items().single { it.id == note }.done)

        shoppingLists.saveNotes(listId, "<p>Note</p>")
        shoppingLists.sendPendingNow()
        assertEquals("<p>Note</p>", api.shoppingList(connection, listId).description)

        val version = api.systemInfo(connection).grocyVersion
        if (GrocyVersions.isAtLeast(version, GrocyVersions.SHOPPING_LIST_COPY)) {
            val copy = shoppingLists.copyList(listId)
            assertEquals(2, api.shoppingListItems(connection).count { it.listId == copy })
        }

        shoppingLists.clear(listId, doneOnly = true)
        assertEquals(listOf<Int?>(product.id), items().map { it.productId })
        shoppingLists.addMissingProducts(listId)
        shoppingLists.addOverdueAndExpiredProducts(listId)
        shoppingLists.clear(listId, doneOnly = false)
        assertEquals(emptyList(), items())
        shoppingLists.deleteList(listId)
    }

    @Test
    fun choresBatteriesAndTasksAreTrackedAndUndone() = serverTest {
        masterData.refresh()
        chores.refresh()
        batteries.refresh()
        val chore = chores.current.first().first().choreId
        val battery = batteries.current.first().first().batteryId
        suspend fun executions() = api.choreDetails(connection, chore).trackedCount
        suspend fun cycles() = api.batteryDetails(connection, battery).chargeCyclesCount

        val executionsBefore = executions()
        val execution = chores.track(chore, "2026-12-01 10:00:00", doneByUserId = 1)
        assertIs<TrackedExecution.Sent>(execution)
        assertEquals(executionsBefore + 1, executions())
        chores.undo(execution, chore)
        assertEquals(executionsBefore, executions())
        assertIs<TrackedExecution.Sent>(chores.track(chore, "2026-12-02 10:00:00", skipped = true))
        chores.reschedule(chore, date = "2999-01-01", assignedUserId = null)

        val cyclesBefore = cycles()
        val cycle = batteries.track(battery, "2026-12-01 10:00:00")
        assertIs<TrackedExecution.Sent>(cycle)
        assertEquals(cyclesBefore + 1, cycles())
        batteries.undo(cycle, battery)
        assertEquals(cyclesBefore, cycles())

        val task = tasks.save(
            Task(id = NEW_OBJECT_ID, name = uniqueName("task"), dueDate = "2026-12-24"),
        )
        tasks.complete(task, "2026-12-01 10:00:00")
        tasks.sendPendingNow()
        assertTrue(api.task(connection, task).done)
        tasks.undo(task)
        tasks.sendPendingNow()
        assertEquals(false, api.task(connection, task).done)
    }

    @Test
    fun recipesAreCookedCopiedAndPlanned() = serverTest {
        val (product, _) = newProduct()
        stock.purchase(product.id, purchaseOf(5.0), emptyMap())
        val recipe = recipes.saveRecipe(Recipe(id = NEW_OBJECT_ID, name = uniqueName("recipe")))
        recipes.saveIngredient(
            RecipeIngredient(
                id = NEW_OBJECT_ID,
                recipeId = recipe,
                productId = product.id,
                amount = 2.0,
                quId = product.quIdStock,
            ),
        )
        recipes.setDesiredServings(recipe, 2.0)

        recipes.consumeRecipe(recipe)
        assertEquals(1.0, stock.productStockDetails(product.id).stockAmount)
        recipes.addMissingProductsToShoppingList(recipe, excludedProductIds = emptyList())
        assertTrue(recipes.copyRecipe(recipe) != recipe)

        val entry = mealPlan.saveEntry(
            MealPlanEntry(
                id = NEW_OBJECT_ID,
                day = "2026-12-24",
                type = MealPlanEntryType.RECIPE,
                recipeId = recipe,
            ),
        )
        mealPlan.setDone(entry, done = true)
        mealPlan.sendPendingNow()
        assertTrue(api.mealPlanEntry(connection, entry).done)
        mealPlan.refresh()
        assertTrue(mealPlan.mealPlanRecipes.first().isNotEmpty())
        mealPlan.deleteEntry(entry)
        recipes.deleteRecipe(recipe)
    }

    private fun purchaseOf(amount: Double) = PurchaseBooking(
        amount = amount,
        price = 1.5,
        bestBeforeDate = "2999-12-31",
        purchasedDate = null,
        storeId = null,
        locationId = null,
        labelType = null,
        note = "",
    )

    /** A product of its own per test, and another location than the product's. */
    private suspend fun newProduct(): Pair<Product, Int> {
        val unit = api.quantityUnits(connection).first().id
        val location = masterData.saveLocation(
            Location(id = NEW_OBJECT_ID, name = uniqueName("location")), emptyMap(),
        )
        val other = masterData.saveLocation(
            Location(id = NEW_OBJECT_ID, name = uniqueName("other")), emptyMap(),
        )
        val id = masterData.saveProduct(
            Product(
                id = NEW_OBJECT_ID,
                name = uniqueName("product"),
                locationId = location,
                quIdStock = unit,
                quIdPurchase = unit,
                quIdConsume = unit,
                quIdPrice = unit,
            ),
        )
        return api.product(connection, id) to other
    }

    // Grocy refuses a name twice, also from an earlier run on the same server
    private fun uniqueName(kind: String) = "Test $kind ${System.nanoTime()}"

    private companion object {
        /** Of `tools/grocy-server/start.sh`. */
        const val API_KEY = "grocy-kmp-test-key"
    }
}
