package com.patrickzedler.grocy.apps.shared

import com.patrickzedler.grocy.core.model.notifications.NotificationKind
import com.patrickzedler.grocy.feature.recipes.api.RecipeRoute
import com.patrickzedler.grocy.feature.stock.api.StockOverviewRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WindowRequestsTest {

    @Test
    fun linkOpenedInOneWindowLeavesTheOtherAlone() {
        val first = WindowRequests()
        val second = WindowRequests()

        first.openDeepLink("grocy://recipe?id=5")

        assertEquals(RecipeRoute(5), first.openedRoute.value)
        assertNull(second.openedRoute.value)
    }

    @Test
    fun shownRouteClearsOnlyItsOwnWindow() {
        val first = WindowRequests()
        val second = WindowRequests()
        first.openDeepLink("grocy://recipe?id=5")
        second.openDeepLink("grocy://recipe?id=6")

        first.routeOpened()

        assertNull(first.openedRoute.value)
        assertEquals(RecipeRoute(6), second.openedRoute.value)
    }

    @Test
    fun notificationReachesOnlyItsWindowUntilShown() {
        val first = WindowRequests()
        val second = WindowRequests()

        first.openNotification(NotificationKind.entries.first())

        assertEquals(NotificationKind.entries.first(), first.openedNotification.value)
        assertNull(second.openedNotification.value)
        first.notificationOpened()
        assertNull(first.openedNotification.value)
    }

    @Test
    fun unknownLinkOpensNothing() {
        val requests = WindowRequests()

        requests.openDeepLink("https://example.com")

        assertNull(requests.openedRoute.value)
    }

    @Test
    fun openerOpensTheLinkOfPagesThatHaveOne() {
        val opened = mutableListOf<String>()
        val opener = linkWindowOpener { opened += it }

        opener.open(RecipeRoute(5))
        opener.open(StockOverviewRoute)

        assertEquals(listOf("grocy://recipe?id=5"), opened)
        assertTrue(opener.canOpen(RecipeRoute(5)))
        assertFalse(opener.canOpen(StockOverviewRoute))
    }
}
