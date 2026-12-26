package com.patrickzedler.grocy.feature.settings.impl

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.patrickzedler.grocy.core.design.component.FieldLabel
import com.patrickzedler.grocy.core.design.component.HelpButton
import com.patrickzedler.grocy.core.design.component.NumberStepper
import com.patrickzedler.grocy.core.design.component.NumberStepperActions
import com.patrickzedler.grocy.core.design.component.FormTextField
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.TextFieldActions
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.stepsWithArrowKeys
import com.patrickzedler.grocy.core.design.withTabularNumbers
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.data_number_invalid
import com.patrickzedler.grocy.core.resources.data_number_range_invalid
import org.jetbrains.compose.resources.stringResource

/**
 * A number of Grocy's settings pages as its number picker: the field with minus and plus as its
 * last actions, the [error] of the typed number below it; [help] is Grocy's help text of the
 * setting, the tooltip of a [HelpButton] in the field. [fullLabel] is the full name where the
 * group gives the short [label] its meaning, what screen readers say and the help's title.
 */
@Composable
internal fun SettingNumberItem(
    label: String,
    state: TextFieldState,
    stepper: NumberStepper,
    error: SettingError?,
    enabled: Boolean = true,
    help: String? = null,
    fullLabel: String? = null,
) {
    val errorText = error?.let { settingErrorText(it) }
    FormTextField(
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .stepsWithArrowKeys(state, stepper, enabled),
        enabled = enabled,
        label = { FieldLabel(label, accessibleText = fullLabel) },
        trailingIcon = {
            TextFieldActions {
                if (help != null) HelpButton(title = fullLabel ?: label, text = help)
                NumberStepperActions(state = state, stepper = stepper, enabled = enabled)
            }
        },
        supportingText = errorText?.let { text ->
            {
                Text(
                    text = text,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        },
        isError = errorText != null,
        errorMessage = errorText,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Next,
        ),
    )
}

@Composable
internal fun settingErrorText(error: SettingError): String = when (error) {
    is SettingError.InvalidNumber -> if (error.max == null) {
        stringResource(Res.string.data_number_invalid, error.min, error.decimals.toString())
    } else {
        stringResource(
            Res.string.data_number_range_invalid,
            error.min,
            error.max,
            error.decimals.toString(),
        )
    }
}

/**
 * An item that opens a dialog of switches or a choice, [supporting] telling which are on or the
 * chosen one; item [index] of [count] in its group, alone by default.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingDialogItem(
    headline: String,
    supporting: String,
    onClick: () -> Unit,
    index: Int = 0,
    count: Int = 1,
    enabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        enabled = enabled,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(enabled = enabled),
        verticalAlignment = Alignment.CenterVertically,
        supportingContent = {
            Text(text = supporting, style = LocalTextStyle.current.withTabularNumbers())
        },
        content = { Text(headline) },
    )
}
