package com.patrickzedler.grocy.core.design.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SplitColumnsTest {

    @Test
    fun columnsStartHalfAndHalf() {
        assertEquals(0.5f, SplitAnchors.first())
    }

    @Test
    fun arrowKeysMoveToTheNeighbouringAnchor() {
        assertEquals(2f / 3, neighbourSplit(0.5f, towardsEnd = true))
        assertEquals(1f / 3, neighbourSplit(0.5f, towardsEnd = false))
    }

    @Test
    fun arrowKeysStopAtTheEdges() {
        assertNull(neighbourSplit(2f / 3, towardsEnd = true))
        assertNull(neighbourSplit(1f / 3, towardsEnd = false))
    }

    @Test
    fun aSplitBetweenAnchorsMovesToHalfAndHalfByKey() {
        assertEquals(0.5f, neighbourSplit(0.42f, towardsEnd = true))
    }

    @Test
    fun aSlowDragSettlesOnTheNearestAnchor() {
        assertEquals(1f / 3, settledSplit(0.4f, flingDirection = 0))
        assertEquals(0.5f, settledSplit(0.45f, flingDirection = 0))
    }

    @Test
    fun aFlingGoesOnToTheNextAnchorInItsDirection() {
        assertEquals(0.5f, settledSplit(0.36f, flingDirection = 1))
        assertEquals(1f / 3, settledSplit(0.48f, flingDirection = -1))
    }

    @Test
    fun aFlingPastTheLastAnchorSettlesOnIt() {
        assertEquals(2f / 3, settledSplit(2f / 3, flingDirection = 1))
    }

    @Test
    fun theScreenReaderSaysWholePercent() {
        assertEquals(33, splitPercent(1f / 3))
        assertEquals(67, splitPercent(2f / 3))
    }
}
