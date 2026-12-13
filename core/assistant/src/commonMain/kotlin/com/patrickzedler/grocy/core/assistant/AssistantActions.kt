package com.patrickzedler.grocy.core.assistant

import com.patrickzedler.grocy.core.data.batteries.BatteriesRepository
import com.patrickzedler.grocy.core.data.chores.ChoresRepository
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.shoppinglist.ShoppingListRepository
import com.patrickzedler.grocy.core.data.stock.StockRepository
import com.patrickzedler.grocy.core.data.tasks.TasksRepository
import com.patrickzedler.grocy.core.model.chores.choreTrackedTime
import com.patrickzedler.grocy.core.model.masterdata.Product
import com.patrickzedler.grocy.core.model.masterdata.nameFor
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingItemAmounts
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingList
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingListItem
import com.patrickzedler.grocy.core.model.stock.ConsumeBooking
import com.patrickzedler.grocy.core.model.stock.PurchaseBooking
import com.patrickzedler.grocy.core.model.text.formatDecimal
import com.patrickzedler.grocy.core.model.text.grocyDateTimeOf
import com.patrickzedler.grocy.core.model.text.localNowMillis
import com.patrickzedler.grocy.core.model.text.platformDecimalSeparator
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first

/** An item of a shopping list as an assistant reads it out. */
data class AssistantShoppingItem(
    /** The product's name, or the note of an item without product. */
    val name: String,
    /** E.g. "2 Packs", null for an item without product. */
    val amount: String?,
    /** The note of an item with product. */
    val note: String?,
    val done: Boolean,
)

/** A shopping list with its items as an assistant reads it out. */
data class AssistantShoppingList(val name: String, val items: List<AssistantShoppingItem>)

/** What is in stock of a product, sub products included like Grocy's stock overview. */
data class AssistantStock(
    val product: String,
    /** E.g. "3 Pieces". */
    val amount: String,
    /** E.g. "1 Piece", null when nothing is opened. */
    val opened: String?,
)

/**
 * What an assistant (Gemini through Android's AppFunctions) can do with Grocy: what the user would
 * do with a few taps in the app, found by the names the user says. Shopping lists, chores, tasks
 * and batteries work offline like in the app, stock bookings need the server.
 *
 * Every function throws [AssistantException] with a reason the assistant can tell the user.
 */
class AssistantActions(
    private val masterData: MasterDataRepository,
    private val stock: StockRepository,
    private val shopping: ShoppingListRepository,
    private val chores: ChoresRepository,
    private val tasks: TasksRepository,
    private val batteries: BatteriesRepository,
    private val isLoggedIn: suspend () -> Boolean,
    /** The app language, whose rules name the units. */
    private val language: () -> String,
    private val now: () -> String = { grocyDateTimeOf(localNowMillis()) },
    private val decimalSeparator: Char = platformDecimalSeparator(),
) {

    /**
     * Grocy's "Add to shopping list": [amount] (1 without one) of the product called
     * [productName] in its purchase unit on the list called [listName] (the shown list without
     * one); the server adds it to an item of the product on the list. Something that is no
     * product goes on the list as a note, like adding by voice on the watch.
     *
     * @return the product's name, or the note.
     */
    suspend fun addToShoppingList(productName: String, amount: Double?, listName: String?): String =
        guarded {
            val count = positive(amount) ?: 1.0
            val listId = list(listName).id
            val product = try {
                product(productName)
            } catch (_: AssistantException.NotFound) {
                null
            }
            if (product == null) {
                val note = productName.trim()
                shopping.saveItem(
                    ShoppingListItem(
                        id = MasterDataRepository.NEW_OBJECT_ID,
                        listId = listId,
                        productId = null,
                        note = note,
                        amount = count,
                        quId = null,
                        done = false,
                    ),
                    userfields = emptyMap(),
                )
                note
            } else {
                val unit = product.quIdPurchase ?: product.quIdStock
                shopping.addProduct(
                    productId = product.id,
                    listId = listId,
                    // Grocy takes the amount in the stock unit and shows it in the given one
                    amount = count * toStockUnit(product, unit),
                    quId = unit,
                    note = null,
                    userfields = emptyMap(),
                )
                product.name
            }
        }

    /**
     * Checks off the item called [itemName] (its product or its note) on the list called
     * [listName] (the shown list without one), like tapping it in the shopping mode.
     *
     * @return the item's name.
     */
    suspend fun checkOffShoppingListItem(itemName: String, listName: String?): String = guarded {
        val list = list(listName)
        val products = masterData.products.first().associateBy { it.id }
        val open = shopping.items.first().filter { it.listId == list.id && !it.done }
        val nameOf = { item: ShoppingListItem ->
            item.productId?.let { products[it]?.name } ?: item.note.orEmpty().trim()
        }
        val item = matchByName(open, itemName, nameOf).require("item on ${list.name}", itemName)
        shopping.setDone(item.id, done = true)
        nameOf(item)
    }

    /** The items of the list called [listName] (the shown list without one), open ones first. */
    suspend fun shoppingList(listName: String?): AssistantShoppingList = guarded {
        val list = list(listName)
        val products = masterData.products.first()
        val byId = products.associateBy { it.id }
        val amounts = ShoppingItemAmounts(
            products = products,
            quantityUnits = masterData.quantityUnits.first(),
            conversions = masterData.resolvedQuantityUnitConversions.first(),
            settings = masterData.userSettings.first(),
            language = language(),
            decimalSeparator = decimalSeparator,
        )
        val items = shopping.items.first()
            .filter { it.listId == list.id }
            .sortedBy { it.done }
            .map { item ->
                val product = item.productId?.let { byId[it] }
                val note = item.note?.trim()?.ifEmpty { null }
                AssistantShoppingItem(
                    name = product?.name ?: note.orEmpty(),
                    amount = amounts.of(item),
                    note = note.takeIf { product != null },
                    done = item.done,
                )
            }
        AssistantShoppingList(list.name, items)
    }

    /**
     * Grocy's "Consume" of [amount] of the product called [productName] in its stock unit, by
     * Grocy's default consume rule; without an amount what Grocy's consume page suggests. Online
     * only.
     *
     * @return the product's name.
     */
    suspend fun consumeProduct(productName: String, amount: Double?): String = guarded {
        val product = product(productName)
        val settings = masterData.userSettings.first()
        val suggested = if (settings.stockDefaultConsumeAmountUseQuickConsumeAmount) {
            product.quickConsumeAmount
        } else {
            settings.stockDefaultConsumeAmount
        }
        val count = positive(amount) ?: suggested
        stock.consume(product.id, ConsumeBooking(amount = count, spoiled = false))
        product.name
    }

    /**
     * Grocy's "Purchase" of [amount] of the product called [productName] in its purchase unit,
     * with the product's defaults (due date, store, location) and without a price; without an
     * amount Grocy's default purchase amount, otherwise 1. Online only.
     *
     * @return the product's name.
     */
    suspend fun purchaseProduct(productName: String, amount: Double?): String = guarded {
        val product = product(productName)
        val default = masterData.userSettings.first().stockDefaultPurchaseAmount
        val count = positive(amount) ?: default.takeIf { it > 0 } ?: 1.0
        val unit = product.quIdPurchase ?: product.quIdStock
        stock.purchase(
            productId = product.id,
            booking = PurchaseBooking(
                amount = count * toStockUnit(product, unit),
                price = null,
                bestBeforeDate = null,
                purchasedDate = null,
                storeId = product.storeId,
                locationId = null,
                labelType = null,
                note = "",
            ),
            userfields = emptyMap(),
        )
        product.name
    }

    /** What is in stock of the product called [productName], as current as the server allows. */
    suspend fun productStock(productName: String): AssistantStock = guarded {
        val product = product(productName)
        // Others book too; offline the stored amounts answer
        ignoringServerErrors { stock.refreshAmounts() }
        val amount = masterData.stock.first().firstOrNull { it.productId == product.id }
        val decimals = masterData.userSettings.first().stockDecimalPlacesAmounts
        val unit = masterData.quantityUnits.first().firstOrNull { it.id == product.quIdStock }
        val text = { value: Double ->
            listOfNotNull(
                formatDecimal(value, decimals, decimalSeparator),
                unit?.nameFor(value, language()),
            ).joinToString(" ")
        }
        val opened = amount?.amountOpenedAggregated ?: 0.0
        AssistantStock(
            product = product.name,
            amount = text(amount?.amountAggregated ?: 0.0),
            opened = opened.takeIf { it > 0 }?.let(text),
        )
    }

    /**
     * Tracks the chore called [choreName] like the main button of Grocy's chores overview (the
     * next schedule, now when the user swapped the buttons), offline too.
     *
     * @return the chore's name.
     */
    suspend fun trackChore(choreName: String): String = guarded {
        val chore = find(
            kind = "chore",
            name = choreName,
            load = { chores.current.first() },
            refresh = { chores.refresh() },
            nameOf = { it.name },
        )
        val swapped = masterData.userSettings.first().choresOverviewSwapTrackingButtons
        val trackedTime = choreTrackedTime(
            next = chore.nextEstimatedExecutionTime,
            trackDateOnly = chore.trackDateOnly,
            now = now(),
            atNextSchedule = !swapped,
        )
        chores.track(chore.choreId, trackedTime)
        chore.name
    }

    /**
     * Grocy's "Mark task as completed" now of the open task called [taskName], offline too.
     *
     * @return the task's name.
     */
    suspend fun completeTask(taskName: String): String = guarded {
        val task = find(
            kind = "open task",
            name = taskName,
            load = { tasks.tasks.first().filter { !it.done } },
            refresh = { tasks.refresh() },
            nameOf = { it.name },
        )
        tasks.complete(task.id, now())
        task.name
    }

    /**
     * Grocy's "Track charge cycle" now of the battery called [batteryName], offline too.
     *
     * @return the battery's name.
     */
    suspend fun chargeBattery(batteryName: String): String = guarded {
        val battery = find(
            kind = "battery",
            name = batteryName,
            load = { masterData.batteries.first().filter { it.active } },
            refresh = { batteries.refresh() },
            nameOf = { it.name },
        )
        batteries.track(battery.id, now())
        battery.name
    }

    private suspend fun product(name: String): Product = find(
        kind = "product",
        name = name,
        load = { masterData.products.first().filter { it.active } },
        refresh = { masterData.refresh() },
        nameOf = { it.name },
    )

    private suspend fun list(name: String?): ShoppingList {
        val lists = shopping.lists.first()
        if (name.isNullOrBlank()) {
            val id = shopping.selectedListId.value ?: ShoppingList.DEFAULT_ID
            return lists.firstOrNull { it.id == id } ?: lists.firstOrNull()
                ?: ShoppingList(id, name = "")
        }
        return find(
            kind = "shopping list",
            name = name,
            load = { shopping.lists.first() },
            refresh = { shopping.refresh() },
            nameOf = { it.name },
        )
    }

    /**
     * What one [unit] of the product is in its stock unit, 1 without a conversion. Grocy resolves
     * both directions, the one to the stock unit is exact (6, not 1 / 0.1666666667).
     */
    private suspend fun toStockUnit(product: Product, unit: Int?): Double {
        if (unit == null || unit == product.quIdStock) return 1.0
        val conversions = masterData.resolvedQuantityUnitConversions.first()
            .filter { it.productId == product.id && it.factor > 0 }
        conversions.firstOrNull { it.fromQuId == unit && it.toQuId == product.quIdStock }
            ?.let { return it.factor }
        return conversions.firstOrNull { it.fromQuId == product.quIdStock && it.toQuId == unit }
            ?.let { 1 / it.factor } ?: 1.0
    }

    /**
     * The item meant by [name] in what [load] reads from the database; what was added on the
     * server since the last download is downloaded once when nothing matches.
     */
    private suspend fun <T> find(
        kind: String,
        name: String,
        load: suspend () -> List<T>,
        refresh: suspend () -> Unit,
        nameOf: (T) -> String,
    ): T {
        val stored = matchByName(load(), name, nameOf)
        if (stored != NameMatch.None) return stored.require(kind, name)
        // Offline it stays what the device knows
        if (!ignoringServerErrors { refresh() }) return stored.require(kind, name)
        return matchByName(load(), name, nameOf).require(kind, name)
    }

    private suspend fun <T> guarded(block: suspend () -> T): T {
        if (!isLoggedIn()) throw AssistantException.NotLoggedIn()
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: AssistantException) {
            throw e
        } catch (e: GrocyApiException.Unreachable) {
            throw AssistantException.Offline(e)
        } catch (e: GrocyApiException.HttpError) {
            throw AssistantException.Rejected(e.serverMessage ?: e.message.orEmpty(), e)
        } catch (e: GrocyApiException) {
            throw AssistantException.Rejected(e.message.orEmpty(), e)
        }
    }
}

/** [amount] when it is given, null without one; 0 and less are no amount the user meant. */
private fun positive(amount: Double?): Double? {
    if (amount == null) return null
    if (amount <= 0 || amount.isNaN()) throw AssistantException.InvalidAmount(amount)
    return amount
}

/** Runs [block]; whether it reached the server, which offline it does not. */
private suspend fun ignoringServerErrors(block: suspend () -> Unit): Boolean = try {
    block()
    true
} catch (e: CancellationException) {
    throw e
} catch (_: GrocyApiException) {
    false
}
