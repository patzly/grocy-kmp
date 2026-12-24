package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.TextFieldLabelScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_error
import org.jetbrains.compose.resources.painterResource

/**
 * Where a field stands: item [index] of [count] connected fields, and whether it keeps the line
 * of its supporting text free even while it has none ([reservesSupportingLine]), so a hint or an
 * error fills it instead of moving what follows.
 */
@Immutable
data class FieldPlacement(
    val index: Int = 0,
    val count: Int = 1,
    val reservesSupportingLine: Boolean = false,
) {
    companion object {
        /** A field on its own with nothing reserved, e.g. the last of a group. */
        val Single = FieldPlacement()
    }
}

/** The [FieldPlacement] of the fields inside, given by the form's groups. */
val LocalFieldPlacement = staticCompositionLocalOf { FieldPlacement.Single }

object RoundedTextFieldDefaults {

    /**
     * The room below a field that keeps its supporting line, Material's 4.dp above the text and
     * one line of it: the least distance to what follows a field.
     */
    val FieldSpacing = 20.dp

    /**
     * The space from segmented rows to a field in a column spaced by the segmented gap, so it is
     * as far as from a field to what follows it.
     */
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    val RowToFieldSpacing = FieldSpacing - ListItemDefaults.SegmentedGap

    /** Corners of a field on its own and the outer ones of connected fields. */
    val OuterCorner = 12.dp

    /** Corners between two connected fields. */
    val InnerCorner = 4.dp

    /** The shape of a field at [placement]: rounded, connected fields less between them. */
    fun shape(placement: FieldPlacement = FieldPlacement.Single): Shape {
        val corners = fieldCorners(placement)
        return RoundedCornerShape(
            topStart = corners.top,
            topEnd = corners.top,
            bottomStart = corners.bottom,
            bottomEnd = corners.bottom,
        )
    }

    /**
     * Material's filled field in our layout: the item color [ColorScheme.surface] instead of a
     * container color that would vanish on the surfaceContainer background, no line, a 2.dp
     * primary border while focused and the error container in an error.
     */
    @Composable
    fun colors(): TextFieldColors {
        val scheme = MaterialTheme.colorScheme
        return OutlinedTextFieldDefaults.colors(
            focusedContainerColor = scheme.surface,
            unfocusedContainerColor = scheme.surface,
            disabledContainerColor = scheme.surface.copy(alpha = DisabledContainerAlpha),
            errorContainerColor = scheme.errorContainer,
            focusedBorderColor = scheme.primary,
            unfocusedBorderColor = Color.Transparent,
            disabledBorderColor = Color.Transparent,
            // On the error container; error itself is too weak there in higher contrasts
            errorBorderColor = scheme.onErrorContainer,
            errorTextColor = scheme.onErrorContainer,
            errorLabelColor = scheme.onErrorContainer,
            errorLeadingIconColor = scheme.onErrorContainer,
            errorTrailingIconColor = scheme.onErrorContainer,
            errorCursorColor = scheme.onErrorContainer,
            errorPrefixColor = scheme.onErrorContainer,
            errorSuffixColor = scheme.onErrorContainer,
            errorPlaceholderColor = scheme.onErrorContainer,
        )
    }

    private const val DisabledContainerAlpha = 0.38f
}

/** The top and bottom corners of a field at [placement]. */
internal data class FieldCorners(val top: Dp, val bottom: Dp)

internal fun fieldCorners(placement: FieldPlacement): FieldCorners = FieldCorners(
    top = if (placement.index == 0) {
        RoundedTextFieldDefaults.OuterCorner
    } else {
        RoundedTextFieldDefaults.InnerCorner
    },
    bottom = if (placement.index >= placement.count - 1) {
        RoundedTextFieldDefaults.OuterCorner
    } else {
        RoundedTextFieldDefaults.InnerCorner
    },
)

/**
 * Material's expressive filled text field: rounded, the label inside, a 2.dp border while focused
 * and the error icon before the [trailingIcon] in an error; its [LocalFieldPlacement] gives the
 * shape and the reserved supporting line. A number's text is selected when it takes the focus,
 * so typing replaces it like in Grocy's forms; in a form ([LocalFormFocus]) it takes part in Enter
 * and in finding the first invalid field.
 *
 * Technically an outlined field whose border only shows with the focus or an error, the filled
 * one has a line instead.
 *
 * @param autoFocus takes the focus once when the form opens.
 * @param onEnterKey lets the field use a hardware Enter itself, true when it did.
 * @param overlay lies over the field without its supporting text, e.g. a button that makes the
 *   field one; it gets the field's shape.
 */
@Composable
fun RoundedTextField(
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
    onEnterKey: (() -> Boolean)? = null,
    overlay: (@Composable BoxScope.(shape: Shape) -> Unit)? = null,
) {
    val form = LocalFormFocus.current
    val placement = LocalFieldPlacement.current
    val shape = RoundedTextFieldDefaults.shape(placement)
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
        supportingText = supportingText,
        reserves = placement.reservesSupportingLine,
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
            colors = RoundedTextFieldDefaults.colors(),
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
 * The field for secrets such as API keys, looking like a [RoundedTextField].
 *
 * @param autoFocus takes the focus once when the form opens.
 */
@Composable
fun RoundedSecureTextField(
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
    val placement = LocalFieldPlacement.current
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
        supportingText = supportingLine(
            supportingText = supportingText,
            reserves = placement.reservesSupportingLine,
            onHeightChange = null,
        ),
        isError = isError,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        shape = RoundedTextFieldDefaults.shape(placement),
        colors = RoundedTextFieldDefaults.colors(),
    )
}

/**
 * The supporting text, or an empty line while [reserves] keeps it free; [onHeightChange] gets its
 * height.
 */
private fun supportingLine(
    supportingText: @Composable (() -> Unit)?,
    reserves: Boolean,
    onHeightChange: ((Int) -> Unit)?,
): @Composable (() -> Unit)? {
    val content: @Composable () -> Unit = supportingText
        ?: if (reserves) {
            // Only room, nothing to read
            { Text(text = "", modifier = Modifier.clearAndSetSemantics {}) }
        } else {
            return null
        }
    if (onHeightChange == null) return content
    return { Box(Modifier.onSizeChanged { onHeightChange(it.height) }) { content() } }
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
