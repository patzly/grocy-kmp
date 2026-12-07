package com.patrickzedler.grocy.apps.shared

import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.chore_tracking_title
import com.patrickzedler.grocy.core.resources.shopping_list_list
import com.patrickzedler.grocy.core.resources.stock_consume
import com.patrickzedler.grocy.core.resources.stock_purchase
import com.patrickzedler.grocy.core.resources.task_create
import org.jetbrains.compose.resources.StringResource

/**
 * A shortcut of the app's launcher icon (Android), most used first: a [DeepLinks] page, so it
 * opens like a link and books nothing by itself.
 */
enum class LauncherShortcut(val link: String, val label: StringResource) {
    SHOPPING_LIST("grocy://shoppingList", Res.string.shopping_list_list),
    PURCHASE("grocy://purchase", Res.string.stock_purchase),
    CONSUME("grocy://consume", Res.string.stock_consume),
    NEW_TASK("grocy://task", Res.string.task_create),
    CHORE_TRACKING("grocy://choreTracking", Res.string.chore_tracking_title),
}

/**
 * The shortcuts to offer: none while logged out, where a link opens nothing, and only those of
 * the features the server has turned on.
 */
internal fun launcherShortcutsOf(
    isLoggedIn: Boolean,
    config: ServerConfig,
): List<LauncherShortcut> {
    if (!isLoggedIn) return emptyList()
    return LauncherShortcut.entries.filter { shortcut ->
        when (shortcut) {
            LauncherShortcut.SHOPPING_LIST -> config.shoppingList
            LauncherShortcut.PURCHASE, LauncherShortcut.CONSUME -> config.stock
            LauncherShortcut.NEW_TASK -> config.tasks
            LauncherShortcut.CHORE_TRACKING -> config.chores
        }
    }
}
