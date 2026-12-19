package com.patrickzedler.grocy.core.ui

import com.patrickzedler.grocy.core.model.LauncherShortcut
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.batteries_overview_title
import com.patrickzedler.grocy.core.resources.battery_tracking_title
import com.patrickzedler.grocy.core.resources.calendar_title
import com.patrickzedler.grocy.core.resources.chore_tracking_title
import com.patrickzedler.grocy.core.resources.chores_overview_title
import com.patrickzedler.grocy.core.resources.equipment_title
import com.patrickzedler.grocy.core.resources.meal_plan_title
import com.patrickzedler.grocy.core.resources.product_overview_add_to_shopping_list
import com.patrickzedler.grocy.core.resources.product_stock_entries
import com.patrickzedler.grocy.core.resources.product_stock_journal
import com.patrickzedler.grocy.core.resources.recipes_title
import com.patrickzedler.grocy.core.resources.shopping_list_list
import com.patrickzedler.grocy.core.resources.shopping_mode
import com.patrickzedler.grocy.core.resources.stock_consume
import com.patrickzedler.grocy.core.resources.stock_inventory
import com.patrickzedler.grocy.core.resources.stock_overview_title
import com.patrickzedler.grocy.core.resources.stock_purchase
import com.patrickzedler.grocy.core.resources.stock_report_location_content_sheet
import com.patrickzedler.grocy.core.resources.stock_report_spendings
import com.patrickzedler.grocy.core.resources.stock_transfer
import com.patrickzedler.grocy.core.resources.task_create
import com.patrickzedler.grocy.core.resources.tasks_title
import org.jetbrains.compose.resources.StringResource

/** The same name in the launcher and in the settings. */
val LauncherShortcut.label: StringResource
    get() = when (this) {
        LauncherShortcut.SHOPPING_LIST -> Res.string.shopping_list_list
        LauncherShortcut.PURCHASE -> Res.string.stock_purchase
        LauncherShortcut.CONSUME -> Res.string.stock_consume
        LauncherShortcut.NEW_TASK -> Res.string.task_create
        LauncherShortcut.CHORE_TRACKING -> Res.string.chore_tracking_title
        LauncherShortcut.SHOPPING_LIST_ITEM -> Res.string.product_overview_add_to_shopping_list
        LauncherShortcut.SHOPPING_MODE -> Res.string.shopping_mode
        LauncherShortcut.STOCK_OVERVIEW -> Res.string.stock_overview_title
        LauncherShortcut.INVENTORY -> Res.string.stock_inventory
        LauncherShortcut.TRANSFER -> Res.string.stock_transfer
        LauncherShortcut.RECIPES -> Res.string.recipes_title
        LauncherShortcut.MEAL_PLAN -> Res.string.meal_plan_title
        LauncherShortcut.CHORES -> Res.string.chores_overview_title
        LauncherShortcut.TASKS -> Res.string.tasks_title
        LauncherShortcut.BATTERY_TRACKING -> Res.string.battery_tracking_title
        LauncherShortcut.BATTERIES -> Res.string.batteries_overview_title
        LauncherShortcut.EQUIPMENT -> Res.string.equipment_title
        LauncherShortcut.CALENDAR -> Res.string.calendar_title
        LauncherShortcut.STOCK_ENTRIES -> Res.string.product_stock_entries
        LauncherShortcut.STOCK_JOURNAL -> Res.string.product_stock_journal
        LauncherShortcut.LOCATION_CONTENT_SHEET -> Res.string.stock_report_location_content_sheet
        LauncherShortcut.SPENDINGS -> Res.string.stock_report_spendings
    }
