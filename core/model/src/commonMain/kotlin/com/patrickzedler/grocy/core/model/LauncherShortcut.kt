package com.patrickzedler.grocy.core.model

import com.patrickzedler.grocy.core.model.server.ServerConfig

/** The groups the settings show the shortcuts in. */
enum class LauncherShortcutGroup { SHOPPING, STOCK, RECIPES, HOUSEHOLD }

/**
 * A shortcut of the app's launcher icon (Android), in the order of the settings and of the
 * launchers, which have room for the first few only. Each is a `grocy://` [link], so it opens a
 * page like one and books nothing by itself. The names are stored.
 */
enum class LauncherShortcut(val link: String, val group: LauncherShortcutGroup) {
    SHOPPING_LIST("grocy://shoppingList", LauncherShortcutGroup.SHOPPING),
    SHOPPING_LIST_ITEM("grocy://shoppingListItem", LauncherShortcutGroup.SHOPPING),
    SHOPPING_MODE("grocy://shoppingMode", LauncherShortcutGroup.SHOPPING),
    PURCHASE("grocy://purchase", LauncherShortcutGroup.STOCK),
    CONSUME("grocy://consume", LauncherShortcutGroup.STOCK),
    STOCK_OVERVIEW("grocy://stockOverview", LauncherShortcutGroup.STOCK),
    INVENTORY("grocy://inventory", LauncherShortcutGroup.STOCK),
    TRANSFER("grocy://transfer", LauncherShortcutGroup.STOCK),
    STOCK_ENTRIES("grocy://stockEntries", LauncherShortcutGroup.STOCK),
    STOCK_JOURNAL("grocy://stockJournal", LauncherShortcutGroup.STOCK),
    LOCATION_CONTENT_SHEET("grocy://locationContentSheet", LauncherShortcutGroup.STOCK),
    SPENDINGS("grocy://spendings", LauncherShortcutGroup.STOCK),
    RECIPES("grocy://recipes", LauncherShortcutGroup.RECIPES),
    MEAL_PLAN("grocy://mealPlan", LauncherShortcutGroup.RECIPES),
    CHORE_TRACKING("grocy://choreTracking", LauncherShortcutGroup.HOUSEHOLD),
    CHORES("grocy://chores", LauncherShortcutGroup.HOUSEHOLD),
    NEW_TASK("grocy://task", LauncherShortcutGroup.HOUSEHOLD),
    TASKS("grocy://tasks", LauncherShortcutGroup.HOUSEHOLD),
    BATTERY_TRACKING("grocy://batteryTracking", LauncherShortcutGroup.HOUSEHOLD),
    BATTERIES("grocy://batteries", LauncherShortcutGroup.HOUSEHOLD),
    EQUIPMENT("grocy://equipment", LauncherShortcutGroup.HOUSEHOLD),
    CALENDAR("grocy://calendar", LauncherShortcutGroup.HOUSEHOLD),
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
            setOf(SHOPPING_LIST, PURCHASE, CONSUME, CHORE_TRACKING, NEW_TASK)
    }
}
