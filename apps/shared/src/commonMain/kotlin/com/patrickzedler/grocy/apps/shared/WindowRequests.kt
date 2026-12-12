package com.patrickzedler.grocy.apps.shared

import com.patrickzedler.grocy.core.model.notifications.NotificationKind
import com.patrickzedler.grocy.core.navigation.Route
import com.patrickzedler.grocy.core.navigation.WindowOpener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The pages one window was asked to show: by a notification, a widget, a link or Android's
 * settings, until its navigation showed them. Every window (activity, browser tab) has its own,
 * so a link opened in one window never moves another.
 */
class WindowRequests {
    private val mutableOpenedNotification = MutableStateFlow<NotificationKind?>(null)

    /** The notification the user opened, until the navigation showed its feature. */
    internal val openedNotification: StateFlow<NotificationKind?> =
        mutableOpenedNotification.asStateFlow()

    private val mutableOpenedRoute = MutableStateFlow<Route?>(null)

    /** The screen a widget or link opened, until the navigation showed it. */
    internal val openedRoute: StateFlow<Route?> = mutableOpenedRoute.asStateFlow()

    /** The user opened the notification of [kind]: shows its feature. */
    fun openNotification(kind: NotificationKind) {
        mutableOpenedNotification.value = kind
    }

    internal fun notificationOpened() {
        mutableOpenedNotification.value = null
    }

    /** The user tapped something of a widget that leads to [link] ([WidgetLinks]). */
    internal fun openWidgetLink(link: String) {
        WidgetLinks.routeOfLink(link)?.let { mutableOpenedRoute.value = it }
    }

    /** An NFC tag, QR code or another app opened [link] ([DeepLinks]); others are ignored. */
    internal fun openDeepLink(link: String) {
        DeepLinks.routeOf(link)?.let { mutableOpenedRoute.value = it }
    }

    /** Shows [route], e.g. a page of the app that Android's settings opened. */
    internal fun openRoute(route: Route) {
        mutableOpenedRoute.value = route
    }

    internal fun routeOpened() {
        mutableOpenedRoute.value = null
    }

    /**
     * The page this window shows as a `grocy://` link ([DeepLinks.handoffLinkOf]) and the server
     * it shows it of, while logged in: what another device continues (Android's handoff).
     */
    internal var shownPage: ShownPage? = null
}

/** A page of the window, [link] of the server at [serverUrl]. */
internal data class ShownPage(val link: String, val serverUrl: String)

/** Opens the pages that have a `grocy://` link ([DeepLinks.linkOf]) with [openWindow]. */
internal fun linkWindowOpener(openWindow: (link: String) -> Unit): WindowOpener =
    object : WindowOpener {
        override fun canOpen(route: Route) = DeepLinks.linkOf(route) != null

        override fun open(route: Route) {
            DeepLinks.linkOf(route)?.let(openWindow)
        }
    }
