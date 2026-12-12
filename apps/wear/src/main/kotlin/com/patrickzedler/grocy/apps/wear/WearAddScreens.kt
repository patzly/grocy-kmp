package com.patrickzedler.grocy.apps.wear

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.FailureConfirmationDialog
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Stepper
import androidx.wear.compose.material3.SuccessConfirmationDialog
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.confirmationDialogCurvedText
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_add
import com.patrickzedler.grocy.core.resources.action_decrease
import com.patrickzedler.grocy.core.resources.action_increase
import com.patrickzedler.grocy.core.resources.data_amount
import com.patrickzedler.grocy.core.resources.ic_rounded_add
import com.patrickzedler.grocy.core.resources.ic_rounded_remove
import com.patrickzedler.grocy.core.resources.wear_add_as_note
import com.patrickzedler.grocy.core.resources.wear_add_failed
import com.patrickzedler.grocy.core.resources.wear_added
import com.patrickzedler.grocy.core.resources.wear_in_stock
import com.patrickzedler.grocy.core.wear.WEAR_ADD_AMOUNTS
import com.patrickzedler.grocy.core.wear.WearAddChoice
import com.patrickzedler.grocy.core.wear.WearAddEvent
import com.patrickzedler.grocy.core.wear.WearAddState
import com.patrickzedler.grocy.core.wear.WearAddViewModel
import kotlin.math.abs
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * What was said with the products it matches and the note to choose from, the amount above them;
 * the edge button adds the choice to the shown list.
 */
@Composable
internal fun WearAddScreen(
    viewModel: WearAddViewModel,
    onAmountClick: () -> Unit,
    onAdded: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val event by viewModel.event.collectAsStateWithLifecycle()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current
    val select: (WearAddChoice) -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        viewModel.select(it)
    }

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    viewModel.add()
                },
                enabled = state.choice != null && !state.isSaving,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_add),
                    contentDescription = null,
                )
                Text(stringResource(Res.string.action_add))
            }
        },
    ) { contentPadding ->
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item(key = "text") {
                ListHeader(
                    modifier = Modifier
                        .transformedHeight(this, spec)
                        .semantics { heading() },
                ) {
                    Text(state.text, maxLines = 3, textAlign = TextAlign.Center)
                }
            }
            if (state.suggestions.isNotEmpty() && state.choice != WearAddChoice.Note) {
                item(key = "amount") {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            onAmountClick()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, spec),
                        transformation = SurfaceTransformation(spec),
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        secondaryLabel = { Text(stringResource(Res.string.data_amount)) },
                        label = { Text(amountText(state)) },
                    )
                }
            }
            items(state.suggestions, key = { "product-${it.productId}" }) { suggestion ->
                val choice = WearAddChoice.Product(suggestion.productId)
                RadioButton(
                    selected = state.choice == choice,
                    onSelect = { select(choice) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    secondaryLabel = suggestion.stock?.let { stock ->
                        { Text(stringResource(Res.string.wear_in_stock, stock), maxLines = 2) }
                    },
                    label = { Text(suggestion.name, maxLines = 3) },
                )
            }
            item(key = "note") {
                RadioButton(
                    selected = state.choice == WearAddChoice.Note,
                    onSelect = { select(WearAddChoice.Note) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    secondaryLabel = { Text(state.text, maxLines = 2) },
                    label = { Text(stringResource(Res.string.wear_add_as_note), maxLines = 2) },
                )
            }
        }
    }
    AddEventConfirmation(
        event = event,
        onShown = viewModel::onEventShown,
        onAdded = onAdded,
    )
}

/** The amount in the unit it is added in, e.g. "2 Packs". */
private fun amountText(state: WearAddState): String =
    listOfNotNull(state.amount.toString(), state.unit).joinToString(" ")

/** The amount on its own page: the stepper's buttons, the crown and the bezel change it. */
@Composable
internal fun WearAddAmountScreen(viewModel: WearAddViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val focusRequester = remember { FocusRequester() }
    val scrolled = remember { mutableFloatStateOf(0f) }
    val change: (Int) -> Unit = { amount ->
        if (amount in WEAR_ADD_AMOUNTS && amount != state.amount) {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            viewModel.setAmount(amount)
        }
    }

    ScreenScaffold {
        Stepper(
            value = state.amount,
            onValueChange = change,
            valueProgression = WEAR_ADD_AMOUNTS,
            decreaseIcon = {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_remove),
                    contentDescription = stringResource(Res.string.action_decrease),
                )
            },
            increaseIcon = {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_add),
                    contentDescription = stringResource(Res.string.action_increase),
                )
            },
            modifier = Modifier
                .onRotaryScrollEvent { rotary ->
                    val (steps, rest) =
                        rotarySteps(scrolled.floatValue, rotary.verticalScrollPixels)
                    scrolled.floatValue = rest
                    if (steps != 0) {
                        change((state.amount + steps).coerceIn(WEAR_ADD_AMOUNTS))
                    }
                    true
                }
                .focusRequester(focusRequester)
                .focusable(),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = state.amount.toString(),
                    style = MaterialTheme.typography.displayMedium,
                )
                state.unit?.let {
                    // Large text wraps a long unit instead of cutting it
                    Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                }
            }
        }
    }
    // The crown and the bezel reach only what has the focus
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
}

/**
 * The whole steps [delta] pixels of the crown or bezel make together with what [accumulated]
 * from before, and what is left towards the next step.
 */
internal fun rotarySteps(accumulated: Float, delta: Float): Pair<Int, Float> {
    val total = accumulated + delta
    val steps = (total / ROTARY_STEP_PIXELS).toInt()
    val rest = total - steps * ROTARY_STEP_PIXELS
    // A turn the other way starts over instead of first using up the rest
    return steps to if (abs(delta) > 0 && rest * delta < 0) 0f else rest
}

private const val ROTARY_STEP_PIXELS = 60f

@Composable
private fun AddEventConfirmation(
    event: WearAddEvent?,
    onShown: () -> Unit,
    onAdded: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    // The text stays while the dialog fades out after the event was shown
    val lastEvent = remember { mutableStateOf(event) }
    SideEffect { if (event != null) lastEvent.value = event }
    val text = when (event ?: lastEvent.value) {
        WearAddEvent.ADDED -> stringResource(Res.string.wear_added)
        WearAddEvent.FAILED -> stringResource(Res.string.wear_add_failed)
        null -> ""
    }
    val failed = event == WearAddEvent.FAILED
    LaunchedEffect(failed) {
        if (failed) haptic.performHapticFeedback(HapticFeedbackType.Reject)
    }
    val style = ConfirmationDialogDefaults.curvedTextStyle
    SuccessConfirmationDialog(
        visible = event == WearAddEvent.ADDED,
        onDismissRequest = {
            onShown()
            // Back to the list, where the new item shows up
            onAdded()
        },
        curvedText = { confirmationDialogCurvedText(text, style) },
    )
    FailureConfirmationDialog(
        visible = failed,
        onDismissRequest = onShown,
        curvedText = { confirmationDialogCurvedText(text, style) },
    )
}
