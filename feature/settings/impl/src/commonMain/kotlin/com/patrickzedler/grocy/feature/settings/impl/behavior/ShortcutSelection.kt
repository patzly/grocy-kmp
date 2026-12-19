package com.patrickzedler.grocy.feature.settings.impl.behavior

import com.patrickzedler.grocy.core.model.LauncherShortcut
import com.patrickzedler.grocy.core.model.LauncherShortcutGroup
import com.patrickzedler.grocy.core.model.server.ServerConfig

/**
 * The app icon's shortcuts as the settings show them.
 *
 * @param groups those the server's features allow, without empty groups.
 * @param selected the ones of them turned on.
 * @param max how many the system takes.
 */
internal data class ShortcutSelection(
    val groups: List<List<LauncherShortcut>>,
    val selected: Set<LauncherShortcut>,
    val max: Int,
) {
    /** Once the system takes no more, the others wait until one is turned off. */
    fun canChange(shortcut: LauncherShortcut): Boolean =
        shortcut in selected || selected.size < max

    companion object {
        fun of(
            config: ServerConfig,
            chosen: Set<LauncherShortcut>,
            max: Int,
        ): ShortcutSelection {
            val available = LauncherShortcut.entries.filter { it.isAvailable(config) }
            return ShortcutSelection(
                groups = LauncherShortcutGroup.entries
                    .map { group -> available.filter { it.group == group } }
                    .filter { it.isNotEmpty() },
                // A feature the server turned off takes no place, its choice stays stored
                selected = available.filter { it in chosen }.toSet(),
                max = max,
            )
        }
    }
}
