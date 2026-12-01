package com.patrickzedler.grocy.core.navigation

import androidx.navigation3.runtime.NavKey

/**
 * Base contract for all destinations, implemented in the feature api modules. The `@SerialName`
 * of a route is its URL path on the web ("settings/general"), and the back stack is kept in the
 * browser history, so routes must never carry secrets.
 */
interface Route : NavKey

/**
 * A route shown as detail pane beside a list where the window allows two panes: beside its own
 * list ([detailPaneMetadata]), or, without one, beside the list it was opened from
 * ([scenePlacements]). Every route but lists and screens of their own is one. Opened from a list
 * with [Navigator.openDetail], so choosing another item replaces it instead of piling up.
 */
interface DetailRoute : Route
