package com.patrickzedler.grocy.apps.shared

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import com.patrickzedler.grocy.core.model.LauncherShortcut
import com.patrickzedler.grocy.core.ui.label
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/**
 * The launcher icon's shortcuts as dynamic shortcuts: they follow the login, the server's
 * features and the user's choice, which a fixed list in the manifest could not.
 */
internal object AndroidLauncherShortcuts {

    fun start(context: Context, shortcuts: Flow<LauncherShortcuts>, scope: CoroutineScope) {
        scope.launch {
            shortcuts.collect { apply(context, it) }
        }
    }

    /** The system's limit, launchers may show fewer, which none tells; Android 7.0 has none. */
    fun max(context: Context): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            ShortcutManagerCompat.getMaxShortcutCountPerActivity(context)
        } else {
            0
        }

    private suspend fun apply(context: Context, shortcuts: LauncherShortcuts) {
        val infos = shortcuts.available.mapIndexed { rank, shortcut ->
            val label = getString(shortcut.label)
            ShortcutInfoCompat.Builder(context, shortcut.id)
                .setShortLabel(label)
                .setLongLabel(label)
                .setIcon(IconCompat.createWithResource(context, shortcut.icon))
                .setIntent(
                    Intent(context, MainActivity::class.java)
                        .setAction(Intent.ACTION_VIEW)
                        .setData(shortcut.link.toUri()),
                )
                .setRank(rank)
                .build()
        }
        val shown = shortcuts.shown.take(max(context)).map { it.id }.toSet()
        ShortcutManagerCompat.setDynamicShortcuts(context, infos.filter { it.id in shown })
        // Pinned to the home screen they stay, greyed out only while they would open nothing:
        // one the user turned off in the settings still works there
        val gone = LauncherShortcut.entries - shortcuts.available.toSet()
        ShortcutManagerCompat.disableShortcuts(context, gone.map { it.id }, null)
        ShortcutManagerCompat.enableShortcuts(context, infos)
    }

    private val LauncherShortcut.id: String
        get() = name.lowercase()

    @get:DrawableRes
    private val LauncherShortcut.icon: Int
        get() = when (this) {
            LauncherShortcut.SHOPPING_LIST -> R.drawable.shortcut_shopping_list
            LauncherShortcut.PURCHASE -> R.drawable.shortcut_purchase
            LauncherShortcut.CONSUME -> R.drawable.shortcut_consume
            LauncherShortcut.NEW_TASK -> R.drawable.shortcut_new_task
            LauncherShortcut.CHORE_TRACKING -> R.drawable.shortcut_chore_tracking
            LauncherShortcut.SHOPPING_LIST_ITEM -> R.drawable.shortcut_shopping_list_item
            LauncherShortcut.SHOPPING_MODE -> R.drawable.shortcut_shopping_mode
            LauncherShortcut.STOCK_OVERVIEW -> R.drawable.shortcut_stock_overview
            LauncherShortcut.INVENTORY -> R.drawable.shortcut_inventory
            LauncherShortcut.TRANSFER -> R.drawable.shortcut_transfer
            LauncherShortcut.RECIPES -> R.drawable.shortcut_recipes
            LauncherShortcut.MEAL_PLAN -> R.drawable.shortcut_meal_plan
            LauncherShortcut.BATTERY_TRACKING -> R.drawable.shortcut_battery_tracking
            LauncherShortcut.BATTERIES -> R.drawable.shortcut_batteries
            LauncherShortcut.EQUIPMENT -> R.drawable.shortcut_equipment
            LauncherShortcut.CALENDAR -> R.drawable.shortcut_calendar
            LauncherShortcut.STOCK_ENTRIES -> R.drawable.shortcut_stock_entries
            LauncherShortcut.STOCK_JOURNAL -> R.drawable.shortcut_stock_journal
            LauncherShortcut.LOCATION_CONTENT_SHEET -> R.drawable.shortcut_location_content_sheet
            LauncherShortcut.SPENDINGS -> R.drawable.shortcut_spendings
            // The icons of their areas
            LauncherShortcut.CHORES -> R.drawable.shortcut_chore_tracking
            LauncherShortcut.TASKS -> R.drawable.shortcut_new_task
        }
}
