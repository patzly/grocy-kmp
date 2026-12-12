package com.patrickzedler.grocy.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame

class BrowserLoginHolderTest {

    private class FakeView

    private val destroyed = mutableListOf<FakeView>()
    private val holder = BrowserLoginHolder<FakeView>(destroy = { destroyed += it })

    @Test
    fun sameViewIsReturnedAfterDetach() {
        val first = holder.view(::FakeView)

        val second = holder.view(::FakeView)

        assertSame(first, second)
    }

    @Test
    fun preparationRunsOncePerBrowser() {
        var prepared = 0

        repeat(2) { holder.prepare { prepared++; {} } }

        assertEquals(1, prepared)
    }

    @Test
    fun cleanUpRunsOnlyWhenClosed() {
        var cleaned = 0
        holder.prepare { { cleaned++ } }
        val view = holder.view(::FakeView)
        holder.view(::FakeView)
        assertEquals(0 to emptyList<FakeView>(), cleaned to destroyed)

        holder.close()

        assertEquals(1 to listOf(view), cleaned to destroyed)
        assertNull(holder.current)
    }

    @Test
    fun aClosedBrowserStartsAnew() {
        val first = holder.view(::FakeView)
        holder.state = BrowserState.Ready
        holder.progress = 1f

        holder.close()

        assertNotSame(first, holder.view(::FakeView))
        assertEquals(BrowserState.Preparing to 0f, holder.state to holder.progress)
    }
}
