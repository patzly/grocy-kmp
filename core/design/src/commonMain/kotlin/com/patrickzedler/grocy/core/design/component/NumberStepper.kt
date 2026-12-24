package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import com.patrickzedler.grocy.core.model.text.platformDecimalSeparator
import com.patrickzedler.grocy.core.model.text.steppedDecimal
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_decrease
import com.patrickzedler.grocy.core.resources.action_increase
import com.patrickzedler.grocy.core.resources.ic_rounded_add
import com.patrickzedler.grocy.core.resources.ic_rounded_remove
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The values the buttons of a number field step within; null is unbounded. */
@Immutable
data class NumberStepper(val min: Double? = null, val max: Double? = null) {
    companion object {
        /** For amounts that must be above zero, e.g. 1 can not go down to 0. */
        val Positive = NumberStepper(min = Double.MIN_VALUE)
    }
}

/**
 * Grocy's number picker buttons inside a field, as its last actions in [TextFieldActions]: minus
 * and plus as narrow icon buttons without a container, so a value can be changed by one without
 * the keyboard. Each is off where the next step would leave the [stepper]'s bounds.
 */
@Composable
fun NumberStepperActions(
    state: TextFieldState,
    stepper: NumberStepper,
    enabled: Boolean = true,
) {
    val separator = platformDecimalSeparator()
    val text = state.text.toString()
    StepIconButton(
        painter = painterResource(Res.drawable.ic_rounded_remove),
        description = stringResource(Res.string.action_decrease),
        result = steppedDecimal(text, -1, stepper.min, stepper.max, separator),
        enabled = enabled,
        state = state,
    )
    StepIconButton(
        painter = painterResource(Res.drawable.ic_rounded_add),
        description = stringResource(Res.string.action_increase),
        result = steppedDecimal(text, 1, stepper.min, stepper.max, separator),
        enabled = enabled,
        state = state,
    )
}

/**
 * Arrow up and down in a focused single-line field step its number like the buttons of
 * [NumberStepperActions], within the [stepper]'s bounds.
 */
@Composable
fun Modifier.stepsWithArrowKeys(
    state: TextFieldState,
    stepper: NumberStepper?,
    enabled: Boolean = true,
): Modifier {
    if (stepper == null || !enabled) return this
    val separator = platformDecimalSeparator()
    return onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val hasModifier = event.isAltPressed || event.isCtrlPressed || event.isMetaPressed ||
            event.isShiftPressed
        val step = arrowKeyStep(event.key, hasModifier) ?: return@onPreviewKeyEvent false
        steppedDecimal(state.text.toString(), step, stepper.min, stepper.max, separator)
            ?.let(state::setTextAndPlaceCursorAtEnd)
        // At a bound the key does nothing else either, the cursor stays where it is
        true
    }
}

/** The step of a pressed [key], null for other keys and with a modifier, e.g. for selecting. */
internal fun arrowKeyStep(key: Key, hasModifier: Boolean): Int? = when {
    hasModifier -> null
    key == Key.DirectionUp -> 1
    key == Key.DirectionDown -> -1
    else -> null
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StepIconButton(
    painter: Painter,
    description: String,
    result: String?,
    enabled: Boolean,
    state: TextFieldState,
) {
    val haptic = LocalHapticFeedback.current
    val isEnabled = enabled && result != null
    HapticTooltipBox(text = description) {
        IconButton(
            onClick = {
                haptic.confirm()
                result?.let(state::setTextAndPlaceCursorAtEnd)
            },
            enabled = isEnabled,
            modifier = fieldActionSize().clickCursor(enabled = isEnabled),
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            Icon(painter = painter, contentDescription = description)
        }
    }
}
