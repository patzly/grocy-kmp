package com.patrickzedler.grocy.core.model

import com.patrickzedler.grocy.core.model.server.ServerConfig

/**
 * A shortcut of the app's launcher icon (Android), in the order launchers show them, which
 * have room for the first few only: those on by default, then the others, most used first.
 * Each is a `grocy://` [link], so it opens a page like one and books nothing by itself. The
 * names are stored.
 */
enum class LauncherShortcut(val link: String) {
    SHOPPING_LIST("grocy://shoppingList"),
    PURCHASE("grocy://purchase"),
    CONSUME("grocy://consume"),
    NEW_TASK("grocy://task"),
    CHORE_TRACKING("grocy://choreTracking"),
    SHOPPING_LIST_ITEM("grocy://shoppingListItem"),
    SHOPPING_MODE("grocy://shoppingMode"),
    STOCK_OVERVIEW("grocy://stockOverview"),
    INVENTORY("grocy://inventory"),
    TRANSFER("grocy://transfer"),
    RECIPES("grocy://recipes"),
    MEAL_PLAN("grocy://mealPlan"),
    CHORES("grocy://chores"),
    TASKS("grocy://tasks"),
    BATTERY_TRACKING("grocy://batteryTracking"),
    BATTERIES("grocy://batteries"),
    EQUIPMENT("grocy://equipment"),
    CALENDAR("grocy://calendar"),
    STOCK_ENTRIES("grocy://stockEntries"),
    STOCK_JOURNAL("grocy://stockJournal"),
    LOCATION_CONTENT_SHEET("grocy://locationContentSheet"),
    SPENDINGS("grocy://spendings"),
    ;

    /** Whether the server has the feature turned on; others are hidden like in its frontend. */
    fun isAvailable(config: ServerConfig): Boolean = when (this) {
        SHOPPING_LIST, SHOPPING_LIST_ITEM, SHOPPING_MODE -> config.shoppingList
        PURCHASE, CONSUME, STOCK_OVERVIEW, INVENTORY, STOCK_ENTRIES, STOCK_JOURNAL -> config.stock
        TRANSFER, LOCATION_CONTENT_SHEET -> config.stock && config.stockLocationTracking
        SPENDINGS -> config.stock && config.stockPriceTracking
        RECIPES -> config.recipes
        MEAL_PLAN -> config.recipes && config.recipesMealPlan
        CHORES, CHORE_TRACKING -> config.chores
        TASKS, NEW_TASK -> config.tasks
        BATTERIES, BATTERY_TRACKING -> config.batteries
        EQUIPMENT -> config.equipment
        CALENDAR -> config.calendar
    }

    companion object {
        /** On until the user chooses, as many as launchers have room for. */
        val DEFAULT: Set<LauncherShortcut> =
            setOf(SHOPPING_LIST, PURCHASE, CONSUME, NEW_TASK, CHORE_TRACKING)
    }
}
