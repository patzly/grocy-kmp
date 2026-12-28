package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.ic_rounded_close
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The margin of a snackbar in its parent, Material's. */
internal val SnackbarMargin = 12.dp

// Material's largest snackbar: 600 dp of content, 16 dp before and 8 dp after it
private val SnackbarMaxWidth = 624.dp

/**
 * How wide a snackbar gets: one of two panes spans it from edge to edge, everywhere else it has
 * Material's limit, so it stays readable in a wide window.
 */
internal fun snackbarMaxWidth(pane: ScreenPane?): Dp =
    if (pane == ScreenPane.List || pane == ScreenPane.Detail) Dp.Unspecified else SnackbarMaxWidth

/**
 * Shows a snackbar at once, in place of the one on screen: Material shows only one at a time, and
 * Android's own snackbars replace the current one too. [SnackbarHostState.showSnackbar] instead
 * waits in line, so a few quick actions would keep messages coming long after they happened.
 * Event loops collect with `collectLatest`, so that the next event ends the wait for this result.
 */
suspend fun SnackbarHostState.showNewestSnackbar(
    message: String,
    actionLabel: String? = null,
    withDismissAction: Boolean = false,
    duration: SnackbarDuration = if (actionLabel == null) {
        SnackbarDuration.Short
    } else {
        SnackbarDuration.Indefinite
    },
): SnackbarResult {
    currentSnackbarData?.dismiss()
    return showSnackbar(message, actionLabel, withDismissAction, duration)
}

/**
 * Whether every snackbar closes after Material's short time, the appearance setting "Short
 * messages"; [GrocyTheme][com.patrickzedler.grocy.core.design.GrocyTheme] provides it.
 */
val LocalShortSnackbars = staticCompositionLocalOf { false }

/**
 * How long a snackbar of [duration] stays with [shortOnly] before the app closes it itself: null
 * where Material's own timer already is the short one. [recommended] is Android's time to take
 * action for it, which may make even the short time longer.
 */
internal fun forcedSnackbarMillis(
    duration: SnackbarDuration,
    shortOnly: Boolean,
    recommended: (Long) -> Long = { it },
): Long? = if (shortOnly && duration != SnackbarDuration.Short) {
    recommended(SHORT_SNACKBAR_MILLIS)
} else {
    null
}

// Material's SnackbarDuration.Short
private const val SHORT_SNACKBAR_MILLIS = 4_000L

/** Whether a snackbar offers to undo what was just done, its action named [undoLabel]. */
internal fun isUndoSnackbar(visuals: SnackbarVisuals, undoLabel: String): Boolean =
    visuals.actionLabel == undoLabel

/**
 * Material's snackbar, whose own composable always has its width limit, with [maxWidth], the
 * haptics of the app's buttons, and swiping it away to either side.
 */
@Composable
internal fun ScreenSnackbar(data: SnackbarData, maxWidth: Dp) {
    // One state per message, the next one must not start out swiped away
    key(data) {
        val swipeState = rememberSwipeToDismissBoxState()
        val haptic = LocalHapticFeedback.current
        val accessibility = LocalAccessibilityManager.current
        val visuals = data.visuals
        val forcedMillis = forcedSnackbarMillis(visuals.duration, LocalShortSnackbars.current) {
            accessibility?.calculateRecommendedTimeoutMillis(
                originalTimeoutMillis = it,
                containsIcons = visuals.withDismissAction,
                containsText = true,
                containsControls = visuals.actionLabel != null,
            ) ?: it
        }
        // Before Material's own timer of the longer duration, which stays as it is
        if (forcedMillis != null) {
            LaunchedEffect(Unit) {
                delay(forcedMillis)
                data.dismiss()
            }
        }

        LaunchedEffect(swipeState.currentValue) {
            if (swipeState.currentValue != SwipeToDismissBoxValue.Settled) {
                haptic.confirm()
                data.dismiss()
            }
        }

        SwipeToDismissBox(
            state = swipeState,
            backgroundContent = {},
            modifier = Modifier
                .padding(SnackbarMargin)
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
        ) {
            SnackbarSurface(data)
        }
    }
}

@Composable
private fun SnackbarSurface(data: SnackbarData) {
    val haptic = LocalHapticFeedback.current
    val visuals = data.visuals

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = SnackbarDefaults.color,
        contentColor = SnackbarDefaults.contentColor,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(start = 16.dp, end = if (visuals.withDismissAction) 0.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = visuals.message,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
            visuals.actionLabel?.let { label ->
                TextButton(
                    onClick = {
                        haptic.confirm()
                        data.performAction()
                    },
                    modifier = Modifier.clickCursor(),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = SnackbarDefaults.actionContentColor,
                    ),
                ) {
                    Text(label)
                }
            }
            if (visuals.withDismissAction) {
                val description = stringResource(Res.string.action_close)
                HapticTooltipBox(text = description) {
                    IconButton(
                        onClick = {
                            haptic.confirm()
                            data.dismiss()
                        },
                        modifier = Modifier.clickCursor(),
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = SnackbarDefaults.dismissActionContentColor,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_rounded_close),
                            contentDescription = description,
                        )
                    }
                }
            }
        }
    }
}
