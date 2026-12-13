package com.patrickzedler.grocy.apps.android.play

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionAppUnknownException
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionPermissionRequiredException
import androidx.appfunctions.AppFunctionSerializable
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.patrickzedler.grocy.apps.shared.AppGraphOwner
import com.patrickzedler.grocy.core.assistant.AssistantActions
import com.patrickzedler.grocy.core.assistant.AssistantException
import com.patrickzedler.grocy.core.assistant.AssistantShoppingList
import com.patrickzedler.grocy.core.assistant.AssistantStock

/**
 * Grocy's everyday actions for Gemini and other assistants through Android's AppFunctions: the
 * compiler generates `GrocyAppFunctionService` from it, declared in the manifest. The KDoc of
 * every function is what the assistant reads to choose it, so it stays short and in English.
 */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@AppFunctionServiceEntryPoint(
    serviceName = "GrocyAppFunctionService",
    appFunctionXmlFileName = "grocy_app_functions",
)
abstract class GrocyAppFunctions : AppFunctionService() {

    // Units are named in the app's language, which Android 13+ applies to the whole app
    private val actions: AssistantActions by lazy {
        (application as AppGraphOwner).graph.assistantActions {
            resources.configuration.locales[0].language
        }
    }

    /**
     * Adds a product to a Grocy shopping list, or adds the text as a note if no product has this
     * name. Works offline too.
     *
     * @param productName The product as the user named it, e.g. "milk".
     * @param amount How many of the product's purchase unit, 1 if not given.
     * @param shoppingListName The shopping list, the one shown in the app if not given.
     * @return The name of the product that was added, or the note.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun addToShoppingList(
        productName: String,
        amount: Double?,
        shoppingListName: String?,
    ): String = answering { actions.addToShoppingList(productName, amount, shoppingListName) }

    /**
     * Checks off an item of a Grocy shopping list as bought. Works offline too.
     *
     * @param itemName The item's product or note, e.g. "milk".
     * @param shoppingListName The shopping list, the one shown in the app if not given.
     * @return The name of the item that was checked off.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun checkOffShoppingListItem(itemName: String, shoppingListName: String?): String =
        answering { actions.checkOffShoppingListItem(itemName, shoppingListName) }

    /**
     * Reads the items of a Grocy shopping list, the ones still to buy first.
     *
     * @param shoppingListName The shopping list, the one shown in the app if not given.
     * @return The list with its items.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getShoppingList(shoppingListName: String?): ShoppingListResult =
        answering { ShoppingListResult.of(actions.shoppingList(shoppingListName)) }

    /**
     * Consumes a product from the Grocy stock, e.g. when it was eaten or used up. Needs the
     * server.
     *
     * @param productName The product as the user named it, e.g. "milk".
     * @param amount How many of the product's stock unit, Grocy's default consume amount if not
     *   given.
     * @return The name of the product that was consumed.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun consumeProduct(productName: String, amount: Double?): String =
        answering { actions.consumeProduct(productName, amount) }

    /**
     * Adds a purchased product to the Grocy stock with the product's default due date, store and
     * location, without a price. Needs the server.
     *
     * @param productName The product as the user named it, e.g. "milk".
     * @param amount How many of the product's purchase unit, Grocy's default purchase amount if
     *   not given.
     * @return The name of the product that was purchased.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun purchaseProduct(productName: String, amount: Double?): String =
        answering { actions.purchaseProduct(productName, amount) }

    /**
     * Reads how much of a product is in the Grocy stock, sub products included.
     *
     * @param productName The product as the user named it, e.g. "milk".
     * @return The amount in stock and how much of it is opened.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getProductStock(productName: String): ProductStockResult =
        answering { ProductStockResult.of(actions.productStock(productName)) }

    /**
     * Tracks a Grocy chore as done, like its main button in Grocy. Works offline too.
     *
     * @param choreName The chore as the user named it, e.g. "vacuum".
     * @return The name of the chore that was tracked.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun trackChore(choreName: String): String =
        answering { actions.trackChore(choreName) }

    /**
     * Marks an open Grocy task as completed now. Works offline too.
     *
     * @param taskName The task as the user named it, e.g. "mow the lawn".
     * @return The name of the task that was completed.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun completeTask(taskName: String): String =
        answering { actions.completeTask(taskName) }

    /**
     * Tracks a charge cycle of a Grocy battery now, e.g. after it was charged or replaced. Works
     * offline too.
     *
     * @param batteryName The battery as the user named it, e.g. "remote".
     * @return The name of the battery that was tracked.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun chargeBattery(batteryName: String): String =
        answering { actions.chargeBattery(batteryName) }
}

/**
 * An item of a Grocy shopping list.
 *
 * @property name The product's name, or the note of an item without product.
 * @property amount The amount with its unit, e.g. "2 Packs"; null for an item without product.
 * @property note The note of an item with product.
 * @property done Whether it is checked off as bought.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ShoppingListItemResult(
    val name: String,
    val amount: String?,
    val note: String?,
    val done: Boolean,
)

/**
 * A Grocy shopping list.
 *
 * @property name The list's name.
 * @property items Its items, the ones still to buy first.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ShoppingListResult(val name: String, val items: List<ShoppingListItemResult>) {
    internal companion object {
        fun of(list: AssistantShoppingList) = ShoppingListResult(
            name = list.name,
            items = list.items.map {
                ShoppingListItemResult(it.name, it.amount, it.note, it.done)
            },
        )
    }
}

/**
 * What is in the Grocy stock of a product.
 *
 * @property productName The product's name.
 * @property amount The amount in stock with its unit, e.g. "3 Pieces".
 * @property opened How much of it is opened, e.g. "1 Piece"; null when nothing is.
 */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class ProductStockResult(val productName: String, val amount: String, val opened: String?) {
    internal companion object {
        fun of(stock: AssistantStock) =
            ProductStockResult(stock.product, stock.amount, stock.opened)
    }
}

/** How the assistant learns why something could not be done. */
internal enum class AppFunctionError { NOT_FOUND, INVALID_ARGUMENT, LOGIN_REQUIRED, UNAVAILABLE }

/** The kind of AppFunction error the assistant gets for [this]. */
internal fun AssistantException.appFunctionError(): AppFunctionError = when (this) {
    is AssistantException.NotFound -> AppFunctionError.NOT_FOUND
    // The user has to say it more precisely, or Grocy refused it, e.g. more than is in stock
    is AssistantException.Ambiguous,
    is AssistantException.InvalidAmount,
    is AssistantException.Rejected,
    -> AppFunctionError.INVALID_ARGUMENT
    is AssistantException.NotLoggedIn -> AppFunctionError.LOGIN_REQUIRED
    is AssistantException.Offline -> AppFunctionError.UNAVAILABLE
}

/** Runs [block], turning why it failed into the AppFunction error the assistant understands. */
private suspend fun <T> answering(block: suspend () -> T): T = try {
    block()
} catch (e: AssistantException) {
    throw e.toAppFunctionException()
}

private fun AssistantException.toAppFunctionException(): AppFunctionException =
    when (appFunctionError()) {
        AppFunctionError.NOT_FOUND -> AppFunctionElementNotFoundException(message)
        AppFunctionError.INVALID_ARGUMENT -> AppFunctionInvalidArgumentException(message)
        AppFunctionError.LOGIN_REQUIRED -> AppFunctionPermissionRequiredException(message)
        AppFunctionError.UNAVAILABLE -> AppFunctionAppUnknownException(message)
    }
