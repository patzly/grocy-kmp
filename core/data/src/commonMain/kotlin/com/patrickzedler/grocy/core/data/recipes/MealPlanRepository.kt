package com.patrickzedler.grocy.core.data.recipes

import androidx.room3.withWriteTransaction
import com.patrickzedler.grocy.core.data.sync.PendingFailures
import com.patrickzedler.grocy.core.data.sync.PendingRetry
import com.patrickzedler.grocy.core.data.sync.PendingSender
import com.patrickzedler.grocy.core.data.sync.ignoringServerErrors
import com.patrickzedler.grocy.core.data.util.ServerChanges
import com.patrickzedler.grocy.core.database.GrocyDatabase
import com.patrickzedler.grocy.core.database.PendingMealPlanDoneEntity
import com.patrickzedler.grocy.core.database.toEntity
import com.patrickzedler.grocy.core.database.toModel
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.recipes.MealPlanEntry
import com.patrickzedler.grocy.core.model.recipes.MealPlanRecipe
import com.patrickzedler.grocy.core.model.recipes.MealPlanSection
import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.network.GrocyApi
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Grocy's meal plan, offline first: its entries and sections as last downloaded, and through
 * [recipes] what the server computed for the recipes it keeps per entry, day and week (costs,
 * energy, fulfillment). Marking an entry done or undone works offline: stored at once and
 * queued, sent once the server can be reached. Every other change is online only and downloads
 * the meal plan and those recipes again, never computing anything itself.
 *
 * @param scope where queued changes are sent, the app's scope.
 * @param connection the logged in server, null after a logout.
 * @param networkAvailable emits whenever the device gets a network, which sends the queue.
 * @param firstRetryDelay how long a change that failed waits for the next attempt, see
 *   [PendingSender]; null never retries by itself.
 */
class MealPlanRepository(
    private val api: GrocyApi,
    private val database: GrocyDatabase,
    scope: CoroutineScope,
    private val connection: suspend () -> ServerConnection?,
    private val recipes: RecipesRepository,
    networkAvailable: Flow<Unit> = emptyFlow(),
    firstRetryDelay: Duration? = PendingRetry.FIRST_DELAY,
    // One for all repositories, so downloads that start together ask the server once
    private val changes: ServerChanges = ServerChanges(api, database),
) {

    private val dao = database.mealPlanDao()
    private val pendingDao = database.pendingDao()

    // Sending and storing downloads one at a time, so a download never overwrites a change that
    // is being sent
    private val mutex = Mutex()

    private val failures = PendingFailures<Int>()

    private val sender = PendingSender(
        scope = scope,
        networkAvailable = networkAvailable,
        firstRetryDelay = firstRetryDelay,
        failing = failures.isFailing,
    ) {
        val sent = mutex.withLock { sendPending(requireConnection()) }
        // The recipes Grocy keeps for the entries changed with them
        if (sent) afterChange()
    }

    /** Every entry of the meal plan, by day, done as the user last chose here. */
    val entries: Flow<List<MealPlanEntry>> =
        dao.observeEntries().map { list -> list.map { it.toModel() } }

    /** The entries whose done the server has not taken yet, by id. */
    val syncStates: Flow<Map<Int, SyncState>> = failures.states(
        pendingDao.observePendingMealPlanDone().map { list -> list.map { it.entryId } },
    )

    /** The sections in Grocy's order, by sort number; the default one among them. */
    val sections: Flow<List<MealPlanSection>> =
        dao.observeSections().map { list -> list.map { it.toModel() } }

    /** The recipes Grocy keeps for the meal plan with what it computed for them. */
    val mealPlanRecipes: Flow<List<MealPlanRecipe>> =
        dao.observeRecipes().map { list -> list.mapNotNull { it.toModel() } }

    /**
     * Sends what was queued, then downloads the entries and sections and replaces the stored
     * ones in one transaction, what is still queued stays as the user chose; the recipes Grocy
     * keeps for them come with [RecipesRepository.refresh].
     *
     * @throws GrocyApiException e.g. [GrocyApiException.Unreachable] when offline.
     */
    suspend fun refresh(): Unit = mutex.withLock {
        val connection = requireConnection()
        sendPending(connection)
        changes.download("meal_plan", connection) {
            val (entries, sections) = coroutineScope {
                val entries = async { api.mealPlan(connection) }
                val sections = async { api.mealPlanSections(connection) }
                entries.await() to sections.await()
            }
            database.withWriteTransaction {
                val pending = pendingDao.pendingMealPlanDone().associate { it.entryId to it.done }
                dao.deleteEntries()
                dao.insertEntries(
                    entries.map { it.copy(done = pending[it.id] ?: it.done).toEntity() },
                )
                dao.deleteSections()
                dao.insertSections(sections.map { it.toEntity() })
            }
        }
    }

    /**
     * Creates the entry (id [GrocyApi.NEW_OBJECT_ID]) or saves it like Grocy's dialogs; returns
     * its id.
     *
     * @throws GrocyApiException if the server cannot be reached or rejects it.
     */
    suspend fun saveEntry(entry: MealPlanEntry): Int {
        val connection = requireConnection()
        val id = api.saveMealPlanEntry(connection, entry)
        val saved = api.mealPlanEntry(connection, id)
        mutex.withLock {
            val pending = pendingDao.pendingMealPlanDone().firstOrNull { it.entryId == id }
            dao.upsertEntry(saved.copy(done = pending?.done ?: saved.done).toEntity())
        }
        afterChange()
        return id
    }

    suspend fun deleteEntry(id: Int) {
        api.deleteObject(requireConnection(), MEAL_PLAN, id)
        database.withWriteTransaction {
            dao.deleteEntry(id)
            pendingDao.deletePendingMealPlanDoneOf(id)
        }
        failures.clear(id)
        afterChange()
    }

    /**
     * Grocy's "Mark this item as done" ([done]) and "... as undone", offline too: stored at once,
     * sent in the background, queued until the server can be reached.
     */
    suspend fun setDone(id: Int, done: Boolean) {
        database.withWriteTransaction {
            val entry = dao.entry(id)
            // What the server has is what the entry was before the first change queued
            val previous = pendingDao.pendingMealPlanDoneOf(id)?.previousDone
                ?: entry?.done
                ?: !done
            entry?.let { dao.upsertEntry(it.copy(done = done)) }
            pendingDao.upsertPendingMealPlanDone(PendingMealPlanDoneEntity(id, done, previous))
        }
        failures.clear(id)
        sendPendingInBackground()
    }

    /** Forgets the done or undone of entry [id] not sent yet; it is as before again. */
    suspend fun discardPending(id: Int) {
        mutex.withLock {
            database.withWriteTransaction {
                val pending = pendingDao.pendingMealPlanDoneOf(id) ?: return@withWriteTransaction
                dao.entry(id)?.let { dao.upsertEntry(it.copy(done = pending.previousDone)) }
                pendingDao.deletePendingMealPlanDoneOf(id)
            }
        }
        failures.clear(id)
    }

    /** Sends what was queued in the background, e.g. at app start; offline it waits. */
    fun sendPendingInBackground() {
        sender.sendInBackground()
    }

    /** Sends what was queued and returns once that is done or failed, e.g. "Send now". */
    suspend fun sendPendingNow() {
        sender.sendNow()
    }

    /**
     * Replays the user's own done and undone: each entry gets what the user chose last; an entry
     * that is gone drops it. Returns whether there was anything to send.
     */
    private suspend fun sendPending(connection: ServerConnection): Boolean = failures.replay(
        pending = pendingDao.pendingMealPlanDone(),
        key = { it.entryId },
        send = { api.setMealPlanEntryDone(connection, it.entryId, it.done) },
        remove = { pendingDao.deletePendingMealPlanDone(it.entryId, it.done) },
    )

    /**
     * Grocy's "Copy this day": every entry the server has on [fromDay] once more on [toDay],
     * not done ("YYYY-MM-DD" both).
     */
    suspend fun copyDay(fromDay: String, toDay: String) {
        val connection = requireConnection()
        try {
            api.mealPlanOfDay(connection, fromDay).forEach { entry ->
                api.saveMealPlanEntry(
                    connection,
                    entry.copy(id = GrocyApi.NEW_OBJECT_ID, day = toDay, done = false),
                )
            }
        } finally {
            // What was copied shows even when a later entry failed
            afterChange()
        }
    }

    /**
     * Grocy's "Consume all ingredients needed by this recipe" of a planned recipe: its shadow
     * recipe [shadowRecipeId] at the entry's servings, then entry [entryId] is done.
     */
    suspend fun consumeRecipe(entryId: Int, shadowRecipeId: Int) {
        val connection = requireConnection()
        api.consumeRecipe(connection, shadowRecipeId)
        api.setMealPlanEntryDone(connection, entryId, true)
        // Done on the server now, whatever was queued
        pendingDao.deletePendingMealPlanDoneOf(entryId)
        failures.clear(entryId)
        afterChange()
    }

    /**
     * Grocy's "Put missing products on shopping list" of a planned recipe or a whole week
     * ([recipeId] its shadow or week recipe), at the planned servings.
     */
    suspend fun putMissingOnShoppingList(recipeId: Int) {
        api.addMissingRecipeProductsToShoppingList(requireConnection(), recipeId, emptyList())
        afterChange()
    }

    /** Grocy's "Consume all ingredients needed by this weeks recipes or products". */
    suspend fun consumeWeek(weekRecipeId: Int) {
        api.consumeRecipe(requireConnection(), weekRecipeId)
        afterChange()
    }

    /** Creates the section (id [GrocyApi.NEW_OBJECT_ID]) or saves it; returns its id. */
    suspend fun saveSection(section: MealPlanSection): Int {
        val connection = requireConnection()
        val id = api.saveMealPlanSection(connection, section)
        dao.upsertSection(api.mealPlanSection(connection, id).toEntity())
        return id
    }

    /** Deletes the section; Grocy keeps its entries, the app shows them in the default one. */
    suspend fun deleteSection(id: Int) {
        api.deleteObject(requireConnection(), MEAL_PLAN_SECTIONS, id)
        dao.deleteSection(id)
        afterChange()
    }

    /**
     * Downloads what changed with the meal plan: its entries and the recipes Grocy computes
     * for them; a failure never fails the change itself, the next refresh gets it.
     */
    private suspend fun afterChange() {
        ignoringServerErrors {
            coroutineScope {
                async { refresh() }
                async { recipes.refresh() }
            }
        }
    }

    private suspend fun requireConnection(): ServerConnection =
        connection() ?: throw GrocyApiException.Unauthorized()

    companion object {
        const val MEAL_PLAN = "meal_plan"
        const val MEAL_PLAN_SECTIONS = "meal_plan_sections"
    }
}
