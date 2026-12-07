package com.patrickzedler.grocy.apps.shared

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/**
 * The launcher icon's shortcuts as dynamic shortcuts: they follow the login and the server's
 * features, which a fixed list in the manifest could not.
 */
internal object AndroidLauncherShortcuts {

    fun start(context: Context, shortcuts: Flow<List<LauncherShortcut>>, scope: CoroutineScope) {
        scope.launch {
            shortcuts.collect { apply(context, it) }
        }
    }

    private suspend fun apply(context: Context, shortcuts: List<LauncherShortcut>) {
        val max = ShortcutManagerCompat.getMaxShortcutCountPerActivity(context)
        val shown = shortcuts.take(max)
        val infos = shown.mapIndexed { rank, shortcut ->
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
        ShortcutManagerCompat.setDynamicShortcuts(context, infos)
        // Pinned to the home screen they stay, greyed out while they would open nothing
        val gone = LauncherShortcut.entries - shown.toSet()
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
        }
}
