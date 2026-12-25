package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.TextFieldLabelScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_error
import org.jetbrains.compose.resources.painterResource

object FormTextFieldDefaults {

    /**
     * The least space between two fields one below the other, Material's: a line of hint or
     * error fits in it without moving what follows ([ReservedSupportingLine]).
     */
    val Spacing = 20.dp

    /**
     * The space between an item and a field below it. Only below a field Material's [Spacing]
     * matters, for a hint or error that appears; above it the room of 16 dp is enough.
     */
    val SpacingAbove = 16.dp
}

/**
 * Material's outlined text field in its Expressive style, as Material ships it: its rounded
 * shape, its tonal colors and the label inside the field they go with, and the error icon before
 * the [trailingIcon] in an error. Without a hint or error it keeps the room of one
 * ([reservesSupportingLine]), Material's least spacing to the next field. A number's text is
 * selected when it takes the focus, so typing replaces it like in Grocy's forms; in a form
 * ([LocalFormFocus]) it takes part in Enter and in finding the first invalid field.
 *
 * @param autoFocus takes the focus once when the form opens.
 * @param reservesSupportingLine keeps the room of a hint below the field without one, off for
 *   fields that never show one and stand alone, like a list's search.
 * @param onEnterKey lets the field use a hardware Enter itself, true when it did.
 * @param overlay lies over the field without its supporting text, e.g. a button that makes the
 *   field one; it gets the field's shape.
 */
@Composable
fun FormTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable (TextFieldLabelScope.() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    inputTransformation: InputTransformation? = null,
    outputTransformation: OutputTransformation? = null,
    readOnly: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    autoFocus: Boolean = false,
    reservesSupportingLine: Boolean = true,
    onEnterKey: (() -> Boolean)? = null,
    overlay: (@Composable BoxScope.(shape: Shape) -> Unit)? = null,
) {
    val form = LocalFormFocus.current
    val shape = OutlinedTextFieldDefaults.roundedShape
    val focusRequester = remember { FocusRequester() }
    AutoFocusEffect(autoFocus, focusRequester)
    InvalidFieldFocusEffect(form, isError, focusRequester)
    var isFocused by remember { mutableStateOf(false) }
    if (isFocused && selectsOnFocus(keyboardOptions.keyboardType)) {
        LaunchedEffect(Unit) {
            // After a tap's own cursor placement
            withFrameNanos {}
            state.edit { selectAll() }
        }
    }
    var supportingHeight by remember { mutableIntStateOf(0) }
    val supporting = supportingLine(
        supportingText = supportingText ?: ReservedSupportingLine.takeIf { reservesSupportingLine },
        onHeightChange = if (overlay != null) ({ supportingHeight = it }) else null,
    )
    Box {
        OutlinedTextField(
            state = state,
            modifier = modifier
                .focusRequester(focusRequester)
                .onFocusChanged { isFocused = it.isFocused }
                .submitOnEnter(form, lineLimits != TextFieldLineLimits.SingleLine, onEnterKey),
            enabled = enabled,
            labelPosition = TextFieldLabelPosition.Inside(),
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            trailingIcon = withErrorIcon(isError, trailingIcon),
            suffix = suffix,
            supportingText = supporting,
            isError = isError,
            inputTransformation = inputTransformation,
            outputTransformation = outputTransformation,
            readOnly = readOnly,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            lineLimits = lineLimits,
            shape = shape,
            colors = OutlinedTextFieldDefaults.tonalColors(),
        )
        if (overlay != null) {
            val bottom = with(LocalDensity.current) { supportingHeight.toDp() }
            Box(
                Modifier
                    .matchParentSize()
                    .padding(bottom = if (supporting == null) 0.dp else bottom + SupportingTop),
            ) {
                overlay(shape)
            }
        }
    }
}

/**
 * The field for secrets such as API keys, looking like a [FormTextField].
 *
 * @param autoFocus takes the focus once when the form opens.
 */
@Composable
fun FormSecureTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable (TextFieldLabelScope.() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    autoFocus: Boolean = false,
) {
    val form = LocalFormFocus.current
    val focusRequester = remember { FocusRequester() }
    AutoFocusEffect(autoFocus, focusRequester)
    InvalidFieldFocusEffect(form, isError, focusRequester)
    OutlinedSecureTextField(
        state = state,
        modifier = modifier
            .focusRequester(focusRequester)
            .submitOnEnter(form, isMultiLine = false, onEnter = null),
        enabled = enabled,
        labelPosition = TextFieldLabelPosition.Inside(),
        label = label,
        trailingIcon = withErrorIcon(isError, null),
        supportingText = supportingText ?: ReservedSupportingLine,
        isError = isError,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        shape = OutlinedTextFieldDefaults.roundedShape,
        colors = OutlinedTextFieldDefaults.tonalColors(),
    )
}

/**
 * The room of one line of hint below a field without one: Material's spacing between fields,
 * so a hint or error that appears moves nothing. Screen readers skip it.
 */
private val ReservedSupportingLine: @Composable () -> Unit = {
    Text(text = "", modifier = Modifier.clearAndSetSemantics {})
}

/** The supporting text, with its height to [onHeightChange]. */
private fun supportingLine(
    supportingText: @Composable (() -> Unit)?,
    onHeightChange: ((Int) -> Unit)?,
): @Composable (() -> Unit)? {
    if (supportingText == null || onHeightChange == null) return supportingText
    return { Box(Modifier.onSizeChanged { onHeightChange(it.height) }) { supportingText() } }
}

/** Material's error icon as the first action of a field in an error, like the guidelines. */
private fun withErrorIcon(
    isError: Boolean,
    trailingIcon: @Composable (() -> Unit)?,
): @Composable (() -> Unit)? {
    if (!isError) return trailingIcon
    return {
        TextFieldActions {
            Box(fieldActionSize(), contentAlignment = Alignment.Center) {
                // The error's text says what is wrong
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_error),
                    contentDescription = null,
                )
            }
            trailingIcon?.invoke()
        }
    }
}

/** Takes the focus when a refused submit looks for the first invalid field and this is it. */
@Composable
private fun InvalidFieldFocusEffect(
    form: FormFocus?,
    isError: Boolean,
    focusRequester: FocusRequester,
) {
    if (form != null && isError && form.isSeekingError) {
        LaunchedEffect(Unit) {
            if (form.claimError()) focusRequester.requestFocus()
        }
    }
}

internal fun selectsOnFocus(keyboardType: KeyboardType): Boolean =
    keyboardType == KeyboardType.Number || keyboardType == KeyboardType.Decimal

// Material's padding above the supporting text of a field, which it keeps internal
private val SupportingTop = 4.dp
