package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.ScrollIndicatorState
import kotlin.test.Test
import kotlin.test.assertEquals

class ScrollbarDragTest {

    private fun state(offset: Int, content: Int = 1_000, viewport: Int = 200) =
        object : ScrollIndicatorState {
            override val scrollOffset = offset
            override val contentSize = content
            override val viewportSize = viewport
        }

    @Test
    fun aFractionOfTheWayScrollsByTheRestFromTheCurrentOffset() {
        assertEquals(400, state(0).scrollDeltaTo(0.5f))
        assertEquals(-300, state(700).scrollDeltaTo(0.5f))
        assertEquals(0, state(800).scrollDeltaTo(1f))
    }

    @Test
    fun fractionsOutsideTheTrackStopAtItsEnds() {
        assertEquals(-100, state(100).scrollDeltaTo(-0.2f))
        assertEquals(700, state(100).scrollDeltaTo(1.5f))
    }

    @Test
    fun contentThatFitsDoesNotScroll() {
        assertEquals(0, state(0, content = 100).scrollDeltaTo(0.7f))
    }
}
