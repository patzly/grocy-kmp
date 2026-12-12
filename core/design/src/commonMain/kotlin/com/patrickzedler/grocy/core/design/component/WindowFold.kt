package com.patrickzedler.grocy.core.design.component

import androidx.compose.material3.adaptive.Posture
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.separatingVerticalHingeBounds
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect

/**
 * The fold of a half opened foldable that divides the window, in window coordinates: a
 * [verticalHinge] in book posture (left and right half), a [horizontalHinge] in tabletop
 * posture (top and bottom half). Both are null in a flat window and on the web.
 */
@Immutable
class WindowFold(val verticalHinge: Rect?, val horizontalHinge: Rect?) {

    override fun equals(other: Any?): Boolean = other is WindowFold &&
        other.verticalHinge == verticalHinge && other.horizontalHinge == horizontalHinge

    override fun hashCode(): Int = 31 * verticalHinge.hashCode() + horizontalHinge.hashCode()

    companion object {
        /** No fold divides the window. */
        val None = WindowFold(verticalHinge = null, horizontalHinge = null)
    }
}

/** The fold of the current window, [WindowFold.None] where none divides it. */
@Composable
fun currentWindowFold(): WindowFold = windowFoldOf(currentWindowAdaptiveInfoV2().windowPosture)

/**
 * The separating hinges of [posture]: a fully opened foldable has none, a horizontal one counts
 * only in tabletop posture, where the device stands on its lower half.
 */
internal fun windowFoldOf(posture: Posture): WindowFold {
    val vertical = posture.separatingVerticalHingeBounds.firstOrNull()
    val horizontal = posture.hingeList
        .firstOrNull { !it.isVertical && it.isSeparating }
        ?.bounds
        ?.takeIf { posture.isTabletop }
    if (vertical == null && horizontal == null) return WindowFold.None
    return WindowFold(verticalHinge = vertical, horizontalHinge = horizontal)
}

/**
 * The lengths of the two parts an area from [start] with [length] is divided into by a hinge
 * from [hingeStart] to [hingeEnd] (the same axis and coordinates), [spacing] apart from it
 * beside the hinge; null when the hinge does not divide the area into two usable parts.
 */
internal fun hingeSplit(
    start: Float,
    length: Float,
    hingeStart: Float,
    hingeEnd: Float,
    spacing: Float,
): Pair<Float, Float>? {
    val first = hingeStart - start - spacing / 2
    val second = start + length - hingeEnd - spacing / 2
    return if (first > 0f && second > 0f) first to second else null
}
