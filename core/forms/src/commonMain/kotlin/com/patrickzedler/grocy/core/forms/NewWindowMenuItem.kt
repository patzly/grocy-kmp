package com.patrickzedler.grocy.core.forms

import androidx.compose.runtime.Composable
import com.patrickzedler.grocy.core.design.component.AppBarMenuItem
import com.patrickzedler.grocy.core.navigation.LocalWindowOpener
import com.patrickzedler.grocy.core.navigation.Route
import com.patrickzedler.grocy.core.navigation.WindowOpener
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_open_in_new_window
import org.jetbrains.compose.resources.stringResource

/**
 * "Open in new window" for [route], like a link opened in a new browser tab of Grocy; null
 * where the window has no others beside it or the page cannot be opened alone.
 */
@Composable
fun newWindowMenuItem(route: Route): AppBarMenuItem? =
    newWindowMenuItemOf(
        route = route,
        opener = LocalWindowOpener.current,
        text = stringResource(Res.string.action_open_in_new_window),
    )

internal fun newWindowMenuItemOf(
    route: Route,
    opener: WindowOpener?,
    text: String,
): AppBarMenuItem? {
    if (opener == null || !opener.canOpen(route)) return null
    return AppBarMenuItem(text) { opener.open(route) }
}
