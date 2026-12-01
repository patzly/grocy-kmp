package com.patrickzedler.grocy.feature.shoppinglist.api

import androidx.navigation3.runtime.NavKey
import com.patrickzedler.grocy.core.navigation.DetailRoute
import com.patrickzedler.grocy.core.navigation.Route
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * The list-detail scene of the shopping list: details of other features with this key open
 * beside it, e.g. the purchase of "Add this item to stock".
 */
const val SHOPPING_LIST_SCENE = "shoppinglist"

/** Grocy's "Shopping list", the list [listId] (the first one without). */
@Serializable
@SerialName("shoppinglist")
data class ShoppingListRoute(val listId: Int? = null) : Route

/**
 * Grocy's shopping list item form: edits item [id], or creates an item on list [listId] (the
 * first one without) with product [productId] preselected if given.
 */
@Serializable
@SerialName("shoppinglist/item")
data class ShoppingListItemRoute(
    val id: Int? = null,
    val listId: Int? = null,
    val productId: Int? = null,
) : DetailRoute

/** Grocy's shopping list form: renames list [id], or creates a list without. */
@Serializable
@SerialName("shoppinglist/list")
data class ShoppingListFormRoute(val id: Int? = null) : DetailRoute

/**
 * The shopping mode: list [listId] (the shown one without) in large type for the store, checked
 * off with a tap and synced while people shop together; beside the list it was opened from.
 */
@Serializable
@SerialName("shoppinglist/shopping-mode")
data class ShoppingModeRoute(val listId: Int? = null) : DetailRoute

val shoppingListRouteSerializers = SerializersModule {
    polymorphic(NavKey::class) {
        subclass(ShoppingListRoute::class, ShoppingListRoute.serializer())
        subclass(ShoppingListItemRoute::class, ShoppingListItemRoute.serializer())
        subclass(ShoppingListFormRoute::class, ShoppingListFormRoute.serializer())
        subclass(ShoppingModeRoute::class, ShoppingModeRoute.serializer())
    }
}
