package com.patrickzedler.grocy.apps.shared

import com.patrickzedler.grocy.core.model.LauncherShortcut
import com.patrickzedler.grocy.core.model.server.ServerConfig

/**
 * The shortcuts of the app's launcher icon.
 *
 * @param shown those the user chose, in the launcher's order.
 * @param available all that open something, also those only pinned to the home screen.
 */
data class LauncherShortcuts(
    val shown: List<LauncherShortcut>,
    val available: List<LauncherShortcut>,
)

/**
 * The shortcuts to offer: none while logged out, where a link opens nothing, and only those of
 * the features the server has turned on; of them those [chosen] in the settings are shown.
 */
internal fun launcherShortcutsOf(
    isLoggedIn: Boolean,
    config: ServerConfig,
    chosen: Set<LauncherShortcut>,
): LauncherShortcuts {
    val available = LauncherShortcut.entries.filter { isLoggedIn && it.isAvailable(config) }
    return LauncherShortcuts(shown = available.filter { it in chosen }, available = available)
}
