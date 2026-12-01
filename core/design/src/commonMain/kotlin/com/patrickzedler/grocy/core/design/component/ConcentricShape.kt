package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.max

/**
 * The shape of content, e.g. a picture, that lies [start], [top], [end] and [bottom] inside a
 * container of [outer]: each corner's radius is the container's radius at that corner minus the
 * padding there (`inner = max(outer - padding, 0)`), so both curves share one center, every
 * corner on its own. A padding that differs horizontally and vertically makes the corner
 * elliptical. A null side is no edge of the container, e.g. the bottom of a picture with text
 * below it; its corners take the radii of the opposite ones.
 */
@Immutable
class ConcentricShape(
    private val outer: CornerBasedShape,
    private val start: Dp?,
    private val top: Dp?,
    private val end: Dp?,
    private val bottom: Dp?,
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Rounded(roundRect(size, layoutDirection, density))

    /** The outline of [size]; apart, since Android builds a path of it for [Outline.Rounded]. */
    internal fun roundRect(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): RoundRect = with(density) {
        val startPx = start?.toPx()
        val topPx = top?.toPx()
        val endPx = end?.toPx()
        val bottomPx = bottom?.toPx()
        val outerSize = Size(
            width = size.width + (startPx ?: 0f) + (endPx ?: 0f),
            height = size.height + (topPx ?: 0f) + (bottomPx ?: 0f),
        )
        var topStart = outer.topStart.toPx(outerSize, density)
        var topEnd = outer.topEnd.toPx(outerSize, density)
        var bottomEnd = outer.bottomEnd.toPx(outerSize, density)
        var bottomStart = outer.bottomStart.toPx(outerSize, density)
        // Shrunk like CornerBasedShape does, so the radii are those the container shows
        val minDimension = outerSize.minDimension
        if (topStart + bottomStart > minDimension) {
            val scale = minDimension / (topStart + bottomStart)
            topStart *= scale
            bottomStart *= scale
        }
        if (topEnd + bottomEnd > minDimension) {
            val scale = minDimension / (topEnd + bottomEnd)
            topEnd *= scale
            bottomEnd *= scale
        }

        val ts = inset(topStart, startPx, topPx)
        val te = inset(topEnd, endPx, topPx)
        val be = inset(bottomEnd, endPx, bottomPx)
        val bs = inset(bottomStart, startPx, bottomPx)
        // Corners away from the container mirror the opposite edge, else the other side
        val topStartRadius = ts ?: bs ?: te ?: be ?: CornerRadius.Zero
        val topEndRadius = te ?: be ?: ts ?: bs ?: CornerRadius.Zero
        val bottomEndRadius = be ?: te ?: bs ?: ts ?: CornerRadius.Zero
        val bottomStartRadius = bs ?: ts ?: be ?: te ?: CornerRadius.Zero
        val isLtr = layoutDirection == LayoutDirection.Ltr
        RoundRect(
            left = 0f,
            top = 0f,
            right = size.width,
            bottom = size.height,
            topLeftCornerRadius = if (isLtr) topStartRadius else topEndRadius,
            topRightCornerRadius = if (isLtr) topEndRadius else topStartRadius,
            bottomRightCornerRadius = if (isLtr) bottomEndRadius else bottomStartRadius,
            bottomLeftCornerRadius = if (isLtr) bottomStartRadius else bottomEndRadius,
        )
    }

    override fun equals(other: Any?): Boolean =
        other is ConcentricShape && outer == other.outer && start == other.start &&
            top == other.top && end == other.end && bottom == other.bottom

    override fun hashCode(): Int {
        var result = outer.hashCode()
        result = 31 * result + start.hashCode()
        result = 31 * result + top.hashCode()
        result = 31 * result + end.hashCode()
        result = 31 * result + bottom.hashCode()
        return result
    }

    override fun toString(): String =
        "ConcentricShape(outer=$outer, start=$start, top=$top, end=$end, bottom=$bottom)"
}

// The radius of a corner inset by its two paddings, null where one of them is no container edge
private fun inset(radius: Float, horizontal: Float?, vertical: Float?): CornerRadius? {
    if (horizontal == null || vertical == null) return null
    return CornerRadius(max(radius - horizontal, 0f), max(radius - vertical, 0f))
}
