package com.patrickzedler.grocy.core.testing

import com.patrickzedler.grocy.core.data.calendar.CalendarRepository
import com.patrickzedler.grocy.core.data.batteries.BatteriesRepository
import com.patrickzedler.grocy.core.data.chores.ChoresRepository
import com.patrickzedler.grocy.core.data.equipment.EquipmentRepository
import com.patrickzedler.grocy.core.data.tasks.TasksRepository
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.recipes.MealPlanRepository
import com.patrickzedler.grocy.core.data.recipes.RecipesRepository
import com.patrickzedler.grocy.core.data.shoppinglist.ShoppingListRepository
import com.patrickzedler.grocy.core.data.stock.StockRepository
import com.patrickzedler.grocy.core.data.util.ServerChanges
import com.patrickzedler.grocy.core.database.createInMemoryGrocyDatabase
import com.patrickzedler.grocy.core.model.ServerConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.TestDispatcher

/**
 * The repositories of the screens on [FakeGrocyServer] and a real in-memory database, both
 * running on [dispatcher]. Android only: Room needs a real SQLite, which host tests load.
 */
class RepositoryTestEnvironment(dispatcher: TestDispatcher) {
    val server = FakeGrocyServer(requestDispatcher = dispatcher)
    val database = createInMemoryGrocyDatabase(queryContext = dispatcher)
    private val connection = { ServerConnection.ApiKey("https://grocy.test", "key") }

    /** Whether the server changed, one for all repositories like in the app. */
    val serverChanges = ServerChanges(server.api, database)
    val repository = MasterDataRepository(
        api = server.api,
        database = database,
        connection = connection,
        changes = serverChanges,
    )
    val stockRepository = StockRepository(
        api = server.api,
        database = database,
        connection = connection,
        changes = serverChanges,
    )

    val recipesRepository = RecipesRepository(
        api = server.api,
        database = database,
        connection = connection,
        changes = serverChanges,
    )

    // What was done offline is sent on the test dispatcher too, so advanceUntilIdle finishes it;
    // retries would keep it from ever being idle while offline
    private val sendingScope = CoroutineScope(dispatcher)

    val mealPlanRepository = MealPlanRepository(
        api = server.api,
        database = database,
        scope = sendingScope,
        connection = connection,
        recipes = recipesRepository,
        firstRetryDelay = null,
        changes = serverChanges,
    )

    val shoppingListRepository = ShoppingListRepository(
        api = server.api,
        database = database,
        scope = sendingScope,
        connection = connection,
        firstRetryDelay = null,
        changes = serverChanges,
    )

    val choresRepository = ChoresRepository(
        api = server.api,
        database = database,
        scope = sendingScope,
        connection = connection,
        firstRetryDelay = null,
        changes = serverChanges,
    )

    val tasksRepository = TasksRepository(
        api = server.api,
        database = database,
        scope = sendingScope,
        connection = connection,
        firstRetryDelay = null,
        changes = serverChanges,
    )

    val batteriesRepository = BatteriesRepository(
        api = server.api,
        database = database,
        scope = sendingScope,
        connection = connection,
        firstRetryDelay = null,
        changes = serverChanges,
    )

    val equipmentRepository = EquipmentRepository(
        api = server.api,
        database = database,
        connection = connection,
        changes = serverChanges,
    )

    val calendarRepository = CalendarRepository(
        api = server.api,
        connection = connection,
        masterData = repository,
        stock = stockRepository,
        chores = choresRepository,
        tasks = tasksRepository,
        batteries = batteriesRepository,
        recipes = recipesRepository,
        mealPlan = mealPlanRepository,
    )

    fun close() = database.close()
}
