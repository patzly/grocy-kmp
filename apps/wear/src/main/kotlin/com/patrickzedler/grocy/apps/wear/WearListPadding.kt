package com.patrickzedler.grocy.apps.wear

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max

/**
 * The scaffold's padding of a list without an edge button, with room below the last item so it
 * can be scrolled up to the middle of the round screen, where it is shown whole and large; the
 * scaffold's own padding leaves it at the bottom, cut off by the screen's curve.
 */
@Composable
internal fun PaddingValues.withCenteredEnd(): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    val screenHeight = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }
    return PaddingValues(
        start = calculateStartPadding(layoutDirection),
        top = calculateTopPadding(),
        end = calculateEndPadding(layoutDirection),
        bottom = centeredEndPadding(screenHeight, calculateBottomPadding()),
    )
}

/**
 * The space below the last item of a list on a screen [screenHeight] high that brings an item of
 * usual height to its middle, at least the scaffold's [bottom].
 */
internal fun centeredEndPadding(screenHeight: Dp, bottom: Dp): Dp =
    max(bottom, screenHeight / 2 - LastItemHalfHeight)

// Half of a button with two lines, the usual last item
private val LastItemHalfHeight = 28.dp
