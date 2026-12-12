package com.patrickzedler.grocy.apps.wear

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The start page, or the login while there is none. */
@Serializable
internal data object HomeRoute : NavKey

@Serializable
internal data object ShoppingListRoute : NavKey

/** The shopping lists to choose the shown one from. */
@Serializable
internal data object ListChoiceRoute : NavKey

/** The options of the shopping list. */
@Serializable
internal data object OptionsRoute : NavKey

/** A setting of the shopping list with several values. */
@Serializable
internal data class OptionRoute(val option: WearOption) : NavKey

/** The login entered on the phone's keyboard. */
@Serializable
internal data object ManualLoginRoute : NavKey

/** What was done offline and waits to be sent. */
@Serializable
internal data object PendingRoute : NavKey

/** The chores that are due. */
@Serializable
internal data object ChoresRoute : NavKey

/**
 * Chore [id] with its card and Grocy's buttons; [name] from the list is its title until its data is
 * there.
 */
@Serializable
internal data class ChoreRoute(val id: Int, val name: String? = null) : NavKey

/** The batteries that are due. */
@Serializable
internal data object BatteriesRoute : NavKey

/**
 * Battery [id] with its card and "Charged"; [name] from the list is its title until its data is
 * there.
 */
@Serializable
internal data class BatteryRoute(val id: Int, val name: String? = null) : NavKey

/** The tasks still to do. */
@Serializable
internal data object TasksRoute : NavKey

/**
 * Task [id] with its description; [name] from the list is its title until its data is
 * there.
 */
@Serializable
internal data class TaskRoute(val id: Int, val name: String? = null) : NavKey

/** What was said or typed for the shopping list, with the products it matches. */
@Serializable
internal data object AddRoute : NavKey

/** The amount of what is added to the shopping list. */
@Serializable
internal data object AddAmountRoute : NavKey

/** The products that are expired, overdue or due soon. */
@Serializable
internal data object DueProductsRoute : NavKey

/**
 * Product [id] with Grocy's quick buttons; [name] from the list is its title until its data is
 * there.
 */
@Serializable
internal data class ProductRoute(val id: Int, val name: String? = null) : NavKey

/** Today's and tomorrow's meal plan. */
@Serializable
internal data object MealPlanRoute : NavKey

/**
 * Meal plan entry [id], a recipe with its ingredients; [name] from the list is its title until
 * its data is there.
 */
@Serializable
internal data class MealEntryRoute(val id: Int, val name: String? = null) : NavKey

/** The cooking steps of the recipe of meal plan entry [id]. */
@Serializable
internal data class CookingRoute(val id: Int) : NavKey
