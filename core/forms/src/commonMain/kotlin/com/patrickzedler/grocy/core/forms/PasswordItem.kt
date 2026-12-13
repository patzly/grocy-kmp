package com.patrickzedler.grocy.core.forms

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.patrickzedler.grocy.core.design.component.FocusRequestEffect
import com.patrickzedler.grocy.core.design.component.LocalFormFocus
import com.patrickzedler.grocy.core.design.component.RoundedSecureTextField
import com.patrickzedler.grocy.core.design.component.SegmentedContainer

/**
 * A field for a new password as segmented item [index] of [count], hidden while typed; password
 * managers offer to generate and keep it.
 *
 * @param requestFocus takes the focus, e.g. when "Change password" turns the field on;
 *   [onFocused] ends the request.
 * @param isLastField the keyboard's action submits the form instead of going on.
 */
@Composable
fun PasswordItem(
    state: TextFieldState,
    label: String,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    error: String? = null,
    requestFocus: Boolean = false,
    onFocused: () -> Unit = {},
    isLastField: Boolean = false,
) {
    val form = LocalFormFocus.current
    val focusRequester = remember { FocusRequester() }
    FocusRequestEffect(requestFocus, focusRequester, onFocused)
    SegmentedContainer(index = index, count = count, modifier = modifier) {
        RoundedSecureTextField(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .semantics { contentType = ContentType.NewPassword },
            label = { Text(label) },
            supportingText = error?.let { text ->
                {
                    Text(
                        text = text,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            },
            isError = error != null,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                autoCorrectEnabled = false,
                imeAction = if (isLastField) ImeAction.Done else ImeAction.Next,
            ),
            // Outside of a form Done only closes the keyboard, its default
            onKeyboardAction = if (isLastField && form != null) {
                KeyboardActionHandler { form.submit() }
            } else {
                null
            },
        )
    }
}
