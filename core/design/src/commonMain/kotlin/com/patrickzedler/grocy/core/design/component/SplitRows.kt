package com.patrickzedler.grocy.core.design.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

/**
 * Two rows divided by the horizontal [hinge] (tabletop posture, window coordinates): [top] on
 * the upright half to read, [bottom] on the half the device stands on, to work with; each puts
 * the given modifier on its outermost layout. The split is fixed, so there is no handle; half
 * and half until the rows know where they lie.
 */
@Composable
internal fun SplitRows(
    hinge: Rect,
    modifier: Modifier = Modifier,
    top: @Composable (Modifier) -> Unit,
    bottom: @Composable (Modifier) -> Unit,
) {
    // Where the rows start in the window, to find the hinge between them
    var originY by remember { mutableFloatStateOf(Float.NaN) }
    Layout(
        modifier = modifier.onPlaced { originY = it.positionInWindow().y },
        content = {
            top(Modifier)
            bottom(Modifier)
        },
    ) { measurables, constraints ->
        val spacing = SplitSpacing.roundToPx()
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val split = originY.takeUnless { it.isNaN() }?.let {
            hingeSplit(it, height.toFloat(), hinge.top, hinge.bottom, spacing.toFloat())
        }
        val topHeight = split?.first?.roundToInt() ?: ((height - spacing) / 2).coerceAtLeast(0)
        val bottomHeight =
            split?.second?.roundToInt() ?: (height - spacing - topHeight).coerceAtLeast(0)
        val topRow = measurables[0].measure(Constraints.fixed(width, topHeight))
        val bottomRow = measurables[1].measure(Constraints.fixed(width, bottomHeight))
        layout(width, height) {
            topRow.place(0, 0)
            bottomRow.place(0, height - bottomHeight)
        }
    }
}
