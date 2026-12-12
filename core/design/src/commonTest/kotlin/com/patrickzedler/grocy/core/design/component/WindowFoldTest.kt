package com.patrickzedler.grocy.core.design.component

import androidx.compose.material3.adaptive.HingeInfo
import androidx.compose.material3.adaptive.Posture
import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WindowFoldTest {

    private val verticalBounds = Rect(1000f, 0f, 1010f, 1800f)
    private val horizontalBounds = Rect(0f, 900f, 2000f, 910f)

    private fun hinge(bounds: Rect, isVertical: Boolean, isSeparating: Boolean) = HingeInfo(
        bounds = bounds,
        isFlat = !isSeparating,
        isVertical = isVertical,
        isSeparating = isSeparating,
        isOccluding = false,
    )

    @Test
    fun bookPostureDividesLeftAndRight() {
        val posture = Posture(hingeList = listOf(hinge(verticalBounds, true, isSeparating = true)))

        val fold = windowFoldOf(posture)

        assertEquals(WindowFold(verticalHinge = verticalBounds, horizontalHinge = null), fold)
    }

    @Test
    fun flatFoldableDividesNothing() {
        val posture = Posture(hingeList = listOf(hinge(verticalBounds, true, isSeparating = false)))

        val fold = windowFoldOf(posture)

        assertEquals(WindowFold.None, fold)
    }

    @Test
    fun tabletopPostureDividesTopAndBottom() {
        val posture = Posture(
            isTabletop = true,
            hingeList = listOf(hinge(horizontalBounds, false, isSeparating = true)),
        )

        val fold = windowFoldOf(posture)

        assertEquals(WindowFold(verticalHinge = null, horizontalHinge = horizontalBounds), fold)
    }

    @Test
    fun horizontalHingeOutsideTabletopPostureDividesNothing() {
        val posture = Posture(
            hingeList = listOf(hinge(horizontalBounds, false, isSeparating = true)),
        )

        val fold = windowFoldOf(posture)

        assertEquals(WindowFold.None, fold)
    }

    @Test
    fun hingeSplitDividesAtTheHinge() {
        val split = hingeSplit(0f, 2000f, hingeStart = 990f, hingeEnd = 1010f, spacing = 24f)

        assertEquals(978f to 978f, split)
    }

    @Test
    fun hingeSplitMeasuresFromTheAreasStart() {
        val split = hingeSplit(200f, 1800f, hingeStart = 1000f, hingeEnd = 1000f, spacing = 0f)

        assertEquals(800f to 1000f, split)
    }

    @Test
    fun hingeOutsideTheAreaSplitsNothing() {
        val split = hingeSplit(1200f, 800f, hingeStart = 1000f, hingeEnd = 1010f, spacing = 24f)

        assertNull(split)
    }
}
