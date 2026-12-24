package com.patrickzedler.grocy.feature.settings.impl

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.patrickzedler.grocy.core.design.component.HelpButton
import com.patrickzedler.grocy.core.design.component.NumberStepper
import com.patrickzedler.grocy.core.design.component.NumberStepperActions
import com.patrickzedler.grocy.core.design.component.RoundedTextField
import com.patrickzedler.grocy.core.design.component.TextFieldActions
import com.patrickzedler.grocy.core.design.component.stepsWithArrowKeys
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.data_number_invalid
import com.patrickzedler.grocy.core.resources.data_number_range_invalid
import org.jetbrains.compose.resources.stringResource

/**
 * A number of Grocy's settings pages as its number picker: the field with minus and plus as its
 * last actions, the [error] of the typed number below it; [help] is Grocy's help text of the
 * setting, the tooltip of a [HelpButton] in the field.
 */
@Composable
internal fun SettingNumberItem(
    label: String,
    state: TextFieldState,
    stepper: NumberStepper,
    error: SettingError?,
    enabled: Boolean = true,
    help: String? = null,
) {
    val errorText = error?.let { settingErrorText(it) }
    RoundedTextField(
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .stepsWithArrowKeys(state, stepper, enabled),
        enabled = enabled,
        label = { Text(label) },
        trailingIcon = {
            TextFieldActions {
                if (help != null) HelpButton(title = label, text = help)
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
