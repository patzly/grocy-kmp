package com.patrickzedler.grocy.core.forms

import com.patrickzedler.grocy.core.navigation.Route
import com.patrickzedler.grocy.core.navigation.WindowOpener
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NewWindowMenuItemTest {

    private object PageWithLink : Route

    private object PageWithoutLink : Route

    private class FakeOpener : WindowOpener {
        val opened = mutableListOf<Route>()

        override fun canOpen(route: Route) = route == PageWithLink

        override fun open(route: Route) {
            opened += route
        }
    }

    @Test
    fun itemOpensThePageInANewWindow() {
        val opener = FakeOpener()

        newWindowMenuItemOf(PageWithLink, opener, "Open in new window")?.onClick?.invoke()

        assertEquals(listOf<Route>(PageWithLink), opener.opened)
    }

    @Test
    fun windowWithoutOthersHasNoItem() {
        val item = newWindowMenuItemOf(PageWithLink, opener = null, text = "Open in new window")

        assertNull(item)
    }

    @Test
    fun pageWithoutLinkHasNoItem() {
        val item = newWindowMenuItemOf(PageWithoutLink, FakeOpener(), "Open in new window")

        assertNull(item)
    }
}
