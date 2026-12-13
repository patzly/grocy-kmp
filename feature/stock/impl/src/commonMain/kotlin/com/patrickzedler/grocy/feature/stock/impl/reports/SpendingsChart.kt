package com.patrickzedler.grocy.feature.stock.impl.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.rememberEqualToneChartColors
import com.patrickzedler.grocy.core.design.withTabularNumbers
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** The color of [slot], one tone for all so no slice looks more important; gray for "Other". */
@Composable
internal fun spendingsColor(slot: Int?): Color {
    val colors = rememberEqualToneChartColors()
    return slot?.let { colors.series[it % colors.series.size] } ?: colors.other
}

/**
 * How many degrees each slice of [totals] covers: its share, but at least [MIN_SLICE_SWEEP], so a
 * slice of a few cents keeps its rounded shape and stays tappable. The others give way evenly.
 */
internal fun sliceSweeps(totals: List<Double>): List<Float> {
    var enlarged = emptySet<Int>()
    while (true) {
        val rest = totals.indices.filter { it !in enlarged }
        val restTotal = rest.sumOf { totals[it] }
        val available = FULL_CIRCLE - enlarged.size * MIN_SLICE_SWEEP
        val tooSmall = rest.filter { totals[it] / restTotal * available < MIN_SLICE_SWEEP }
        if (tooSmall.isEmpty()) {
            return totals.indices.map { index ->
                if (index in enlarged) {
                    MIN_SLICE_SWEEP.toFloat()
                } else {
                    (totals[index] / restTotal * available).toFloat()
                }
            }
        }
        enlarged = enlarged + tooSmall
    }
}

/**
 * The slice of the chart at [angle] (degrees clockwise from the top), null outside every
 * slice; the slices follow each other clockwise from the top in [chart]'s order.
 */
internal fun sliceAt(chart: SpendingsChart, angle: Float): Int? {
    if (chart.total <= 0.0) return null
    var start = 0f
    sliceSweeps(chart.slices.map { it.total }).forEachIndexed { index, sweep ->
        if (angle >= start && angle < start + sweep) return index
        start += sweep
    }
    return null
}

/**
 * The slice under [position] of a chart drawn into [size]: on the ring, which leaves the middle
 * free for the total, null beside it.
 */
internal fun sliceAt(chart: SpendingsChart, position: Offset, size: Size): Int? {
    val center = Offset(size.width / 2f, size.height / 2f)
    val outer = min(size.width, size.height) / 2f
    val distance = hypot(position.x - center.x, position.y - center.y)
    if (distance !in outer * (1 - RING_SHARE)..outer) return null
    // Clockwise from the top, like the slices are drawn
    val angle = (atan2(position.y - center.y, position.x - center.x) * 180 / PI + QUARTER_CIRCLE)
        .let { if (it < 0) it + FULL_CIRCLE else it }
        .toFloat()
    return sliceAt(chart, angle)
}

/**
 * The corner radius a slice of [sweep] radians can have, at most [wanted]: half of the ring and
 * what still fits between its two sides at the inner and the outer edge.
 */
internal fun sliceCornerRadius(
    wanted: Float,
    outer: Float,
    inner: Float,
    gap: Float,
    sweep: Float,
): Float {
    val spread = sin(min(sweep / 2f, (PI / 2).toFloat()))
    val atOuter = (spread * outer - gap / 2f) / (1f + spread)
    val atInner = if (spread < 1f) (spread * inner - gap / 2f) / (1f - spread) else wanted
    return minOf(wanted, (outer - inner) / 2f, atOuter, atInner).coerceAtLeast(0f)
}

/** The slice a key selects in the doughnut; null leaves the key to others. */
internal data class SliceKeySelection(val index: Int?)

/**
 * What [key] selects among [count] slices with [selected] chosen: the arrows walk around the ring,
 * right and down clockwise (in reading direction, [isLtr]), Esc clears a selection; without one
 * Esc goes back as usual.
 */
internal fun sliceKeySelection(
    key: Key,
    selected: Int?,
    count: Int,
    isLtr: Boolean,
): SliceKeySelection? {
    if (key == Key.Escape) return SliceKeySelection(null).takeIf { selected != null }
    if (count == 0) return null
    val forward = when (key) {
        Key.DirectionRight -> isLtr
        Key.DirectionLeft -> !isLtr
        Key.DirectionDown -> true
        Key.DirectionUp -> false
        else -> return null
    }
    val current = selected ?: if (forward) -1 else count
    return SliceKeySelection((current + if (forward) 1 else -1).mod(count))
}

/** Part of a ring from [start] over [sweep] radians, its sides [gap] apart from the next part. */
private fun slicePath(
    center: Offset,
    outer: Float,
    inner: Float,
    gap: Float,
    wantedCorner: Float,
    start: Float,
    sweep: Float,
): Path {
    val corner = sliceCornerRadius(wantedCorner, outer, inner, gap, sweep)
    val end = start + sweep
    val outerCenter = outer - corner
    val innerCenter = inner + corner
    // How far the corners' circles lie inside the slice's two sides
    val outerAngle = asin((corner + gap / 2f) / outerCenter).coerceAtMost(sweep / 2f)
    val innerAngle = asin((corner + gap / 2f) / innerCenter).coerceAtMost(sweep / 2f)
    val quarter = (PI / 2).toFloat()
    val half = PI.toFloat()

    fun at(angle: Float, radius: Float) =
        center + Offset(cos(angle) * radius, sin(angle) * radius)

    fun Path.arc(around: Offset, radius: Float, from: Float, over: Float) {
        arcToRad(Rect(around, radius), from, over, forceMoveTo = false)
    }

    return Path().apply {
        moveTo(at(start + outerAngle, outer).x, at(start + outerAngle, outer).y)
        arc(center, outer, start + outerAngle, sweep - 2f * outerAngle)
        arc(at(end - outerAngle, outerCenter), corner, end - outerAngle, quarter + outerAngle)
        arc(at(end - innerAngle, innerCenter), corner, end + quarter, quarter - innerAngle)
        arc(center, inner, end - innerAngle, -(sweep - 2f * innerAngle))
        arc(
            at(start + innerAngle, innerCenter),
            corner,
            start + innerAngle + half,
            quarter - innerAngle,
        )
        arc(at(start + outerAngle, outerCenter), corner, start - quarter, quarter + outerAngle)
        close()
    }
}

/**
 * Grocy's doughnut of the spendings: rounded slices clockwise from the top with a gap between
 * them, the total in the middle, or the [selected] slice's [selectedText]. A
 * tap on a slice selects it, again or beside the ring shows the total again; the arrow keys walk
 * around the ring, Esc shows the total. The table below is the accessible view, so the chart is
 * one image to screen readers, which hear the selected slice as its state.
 */
@Composable
internal fun SpendingsDonut(
    chart: SpendingsChart,
    totalText: String,
    totalLabel: String,
    selected: Int?,
    selectedText: Pair<String, String>?,
    description: String,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val layoutDirection = LocalLayoutDirection.current
    val interactionSource = remember { MutableInteractionSource() }
    val colors = chart.slices.map { spendingsColor(it.slot) }
    val sweeps = remember(chart) { sliceSweeps(chart.slices.map { it.total }) }
    // The slice under the mouse stands out like a selected one, without selecting it
    var hovered by remember(chart) { mutableStateOf<Int?>(null) }
    Box(
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxWidth()
            .aspectRatio(1f)
            .semantics {
                contentDescription = description
                selectedText?.let { (amount, name) -> stateDescription = "$name, $amount" }
            }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val result = sliceKeySelection(
                    key = event.key,
                    selected = selected,
                    count = chart.slices.size,
                    isLtr = layoutDirection == LayoutDirection.Ltr,
                ) ?: return@onKeyEvent false
                if (result.index != null) {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                }
                onSelect(result.index)
                true
            }
            // Material's focus ring around the ring for the keyboard, the slices show the rest
            .indication(
                interactionSource = interactionSource,
                indication = ripple(
                    focusRingShape = CircleShape,
                    enablePressIndication = false,
                    enableHoverIndication = false,
                    enableDragIndication = false,
                ),
            )
            .focusable(enabled = chart.total > 0.0, interactionSource = interactionSource),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clickCursor(enabled = hovered != null)
                .pointerInput(chart, selected) {
                    detectTapGestures { position ->
                        val slice = sliceAt(chart, position, size.toSize())
                        haptic.confirm()
                        onSelect(slice.takeIf { it != selected })
                    }
                }
                .pointerInput(chart) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val mouse = event.changes.firstOrNull { it.type == PointerType.Mouse }
                                ?: continue
                            hovered = if (event.type == PointerEventType.Exit) {
                                null
                            } else {
                                sliceAt(chart, mouse.position, size.toSize())
                            }
                        }
                    }
                },
        ) {
            if (chart.total <= 0.0) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            val outer = min(size.width, size.height) / 2f
            val ring = outer * RING_SHARE
            val shown = listOfNotNull(selected, hovered)
            fun colorOf(index: Int): Color {
                val isShown = shown.isEmpty() || index in shown
                return colors[index].copy(alpha = if (isShown) 1f else DIMMED_ALPHA)
            }
            // A single slice is the whole ring, it has no sides to round
            if (chart.slices.size == 1) {
                drawCircle(colorOf(0), outer - ring / 2f, center, style = Stroke(width = ring))
                return@Canvas
            }
            var start = (-QUARTER_CIRCLE * PI / HALF_CIRCLE).toFloat()
            sweeps.forEachIndexed { index, degrees ->
                val sweep = (degrees * PI / HALF_CIRCLE).toFloat()
                drawPath(
                    path = slicePath(
                        center,
                        outer,
                        outer - ring,
                        GAP.toPx(),
                        CORNER.toPx(),
                        start,
                        sweep,
                    ),
                    color = colorOf(index),
                )
                start += sweep
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val (headline, label) = selectedText ?: (totalText to totalLabel)
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall.withTabularNumbers(),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val FULL_CIRCLE = 360.0
private const val HALF_CIRCLE = 180.0
private const val QUARTER_CIRCLE = 90.0

// The narrowest slice that still fits both sides' gap on a small ring
private const val MIN_SLICE_SWEEP = 6.0

// The ring's width as share of the radius
private const val RING_SHARE = 0.32f

// What the other slices keep of their color while one is selected
private const val DIMMED_ALPHA = 0.35f

private val GAP = 4.dp
// Material's extra small shape
private val CORNER = 4.dp
