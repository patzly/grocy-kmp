package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonDefaults.IconButtonWidthOption
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.field_help
import com.patrickzedler.grocy.core.resources.ic_rounded_help
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * The question mark of Grocy's forms: an icon button whose rich tooltip explains a field, with
 * [title] (the field's label) above [text]. A tap or click opens it until a tap beside it or on
 * the button again, the mouse shows it while hovering (a click keeps it open),
 * keyboard focus shows it while focused and Escape closes it. Screen readers announce it when it
 * opens, Material's tooltip is a live region.
 *
 * It is a narrow small button everywhere, like the actions of [TextFieldActions] beside it, so a
 * field gives it as little room as one more action. Its touch target still reaches 48.dp,
 * Compose's hit test extends small targets.
 *
 * @param lineHeight lets it take only this height in the layout, e.g. beside a headline, which it
 *   must not make higher; it overlaps the padding above and below instead.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HelpButton(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    lineHeight: Dp = Dp.Unspecified,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val keyboardInput = rememberKeyboardInput()
    val state = rememberTooltipState(isPersistent = true)
    val toggle = remember { HelpTooltipToggle() }
    fun show() {
        // The priority of hover: the default one could not take over from another tooltip
        // shown by hovering, e.g. the FAB's under the mouse, so the help would not open
        if (!state.isVisible) scope.launch { state.show(MutatePriority.UserInput) }
    }

    val density = LocalDensity.current
    val position = remember(density) {
        with(density) {
            HelpTooltipPosition(
                spacing = TooltipSpacing.roundToPx(),
                margin = WindowMargin.roundToPx(),
            )
        }
    }

    TooltipBox(
        positionProvider = position,
        tooltip = {
            // Material 3 Expressive's rich tooltips are a container without caret
            RichTooltip(
                title = { Text(title) },
            ) {
                Text(text)
            }
        },
        state = state,
        modifier = modifier
            .lineHeight(lineHeight)
            // Sees presses before the button takes them; a tap beside an open tooltip closes it
            // on touch down already, so the click must know whether its own press did that
            .pointerInput(toggle) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    toggle.onPress()
                }
            }
            .pointerInput(toggle, state) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.firstOrNull()?.type != PointerType.Mouse) continue
                        when (event.type) {
                            PointerEventType.Enter -> show()
                            PointerEventType.Exit -> if (toggle.onHoverExit()) state.dismiss()
                        }
                    }
                }
            }
            .onFocusChanged { focus ->
                // Not for the focus a click gives a button in browsers, the click decides then
                if (focus.hasFocus && keyboardInput()) {
                    show()
                } else if (!focus.hasFocus && state.isVisible) {
                    toggle.onClose()
                    state.dismiss()
                }
            }
            .onPreviewKeyEvent { event ->
                val closes = event.type == KeyEventType.KeyDown && event.key == Key.Escape &&
                    state.isVisible
                if (closes) {
                    toggle.onClose()
                    state.dismiss()
                }
                closes
            },
        onDismissRequest = {
            toggle.onDismissRequest()
            state.dismiss()
        },
        enableUserInput = false,
    ) {
        IconButton(
            onClick = {
                haptic.confirm()
                if (toggle.onClick()) show() else state.dismiss()
            },
            modifier = Modifier
                .size(IconButtonDefaults.smallContainerSize(IconButtonWidthOption.Narrow))
                .clickCursor(),
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_rounded_help),
                contentDescription = stringResource(Res.string.field_help, title),
            )
        }
    }
}

// Takes only [height] in the layout and centers itself on it
private fun Modifier.lineHeight(height: Dp): Modifier =
    if (height == Dp.Unspecified) {
        this
    } else {
        layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            val lineHeight = height.roundToPx()
            layout(placeable.width, lineHeight) {
                placeable.place(0, (lineHeight - placeable.height) / 2)
            }
        }
    }

/**
 * Whether a help tooltip stays open: hover and keyboard focus show it for as long as they last,
 * a click keeps it open ("pinned") until the next click or a tap beside it. A tap on the button
 * of an open tooltip is also a tap beside the tooltip, which closes it on touch down, before the
 * click; that click must not open it again.
 */
internal class HelpTooltipToggle(
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    /** Kept open by a click. */
    var isPinned = false
        private set

    private var pressStart: TimeMark? = null
    private var closedBeside: TimeMark? = null
    private var wasPinnedBeforeClose = false

    fun onPress() {
        pressStart = timeSource.markNow()
    }

    /** A tap beside the open tooltip closes it. */
    fun onDismissRequest() {
        closedBeside = timeSource.markNow()
        wasPinnedBeforeClose = isPinned
        isPinned = false
    }

    /** Escape or the focus leaving close it. */
    fun onClose() {
        isPinned = false
    }

    /** Whether the mouse leaving closes it: not after a click. */
    fun onHoverExit(): Boolean = !isPinned

    /** Whether the click opens the tooltip (true) or closes it (false). */
    fun onClick(): Boolean {
        val press = pressStart
        val closed = closedBeside
        pressStart = null
        closedBeside = null
        // The press of this click closed it, possibly reported a moment before the press itself
        val closedByThisPress = press != null && closed != null &&
            closed.elapsedNow() <= press.elapsedNow() + SAME_PRESS_TOLERANCE
        isPinned = if (closedByThisPress) !wasPinnedBeforeClose else !isPinned
        return isPinned
    }

    private companion object {
        val SAME_PRESS_TOLERANCE = 100.milliseconds
    }
}

/**
 * Places a help tooltip above its button (below if it does not fit), centered on it but at
 * least [margin] from the window's sides. Material's placement lets it touch the window's edge.
 */
internal class HelpTooltipPosition(
    private val spacing: Int,
    private val margin: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val center = (anchorBounds.left + anchorBounds.right) / 2
        val maxX = (windowSize.width - margin - popupContentSize.width).coerceAtLeast(margin)
        val x = (center - popupContentSize.width / 2).coerceIn(margin, maxX)
        val aboveY = anchorBounds.top - spacing - popupContentSize.height
        val above = aboveY >= 0 ||
            anchorBounds.bottom + spacing + popupContentSize.height > windowSize.height
        return IntOffset(x, if (above) aboveY else anchorBounds.bottom + spacing)
    }
}

// Between the tooltip and the button, Material's spacing
private val TooltipSpacing = 4.dp

// Keeps the tooltip off the window's edges, Material's margin of a compact window
private val WindowMargin = 16.dp
