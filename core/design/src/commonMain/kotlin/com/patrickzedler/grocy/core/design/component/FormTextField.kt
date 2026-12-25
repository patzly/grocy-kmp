package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SecureTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.TextFieldLabelScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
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

    /** The space between connected fields, like between segmented items. */
    val ConnectedGap = 2.dp

    /**
     * The fill of the fields on a page instead of the tonal colors' surfaceContainer, which is
     * the page's own background.
     */
    @Composable
    fun filledColors(): TextFieldColors {
        val tonal = TextFieldDefaults.tonalColors()
        val fill = MaterialTheme.colorScheme.surfaceContainerHighest
        return tonal.copy(
            focusedContainerColor = fill,
            unfocusedContainerColor = fill,
            disabledContainerColor = fill.copy(alpha = tonal.disabledContainerColor.alpha),
        )
    }
}

/** How the fields look: filled on a page, outlined in a dialog ([LocalFormFieldStyle]). */
enum class FormFieldStyle { Filled, Outlined }

/** The style of the fields here; [ScrollableAlertDialog] provides [FormFieldStyle.Outlined]. */
val LocalFormFieldStyle = staticCompositionLocalOf { FormFieldStyle.Filled }

/** Which corners of a connected field are the group's outer ones, rounded like a field alone. */
@Immutable
data class OuterCorners(
    val topStart: Boolean,
    val topEnd: Boolean,
    val bottomEnd: Boolean,
    val bottomStart: Boolean,
)

/**
 * Where a filled field stands among connected fields: its [corners], and whether it is in the
 * group's last line ([isLast]), the only one that keeps a hint line below it.
 */
@Immutable
data class FieldConnection(val corners: OuterCorners, val isLast: Boolean)

/** The place of the fields in connected fields, null for a field on its own. */
val LocalFieldConnection = compositionLocalOf<FieldConnection?> { null }

/**
 * The shape of a connected field: Material's rounded shape at the group's outer [corners], the
 * small corners of segmented items inside it.
 */
@Composable
fun connectedFieldShape(corners: OuterCorners): Shape {
    val rounded = TextFieldDefaults.roundedShape as? CornerBasedShape ?: MaterialTheme.shapes.medium
    val inner = MaterialTheme.shapes.extraSmall.topStart
    return rounded.copy(
        topStart = if (corners.topStart) rounded.topStart else inner,
        topEnd = if (corners.topEnd) rounded.topEnd else inner,
        bottomEnd = if (corners.bottomEnd) rounded.bottomEnd else inner,
        bottomStart = if (corners.bottomStart) rounded.bottomStart else inner,
    )
}

/**
 * Material's text field in its Expressive style: on a page the filled field with its rounded
 * shape, tonal colors in [FormTextFieldDefaults.filledColors] and the label inside; in a dialog
 * ([LocalFormFieldStyle]) the outlined field with its rounded shape and tonal colors, its outline
 * 1 dp also with the focus like Expressive's dialogs. In an error the error icon comes before the
 * [trailingIcon]. Without a hint or error it keeps the room of one ([reservesSupportingLine]),
 * Material's least spacing to the next field; connected fields ([LocalFieldConnection]) only
 * below the last of them, between them [FormTextFieldDefaults.ConnectedGap]. A number's text is
 * selected when it takes the focus, so typing replaces it like in Grocy's forms; in a form
 * ([LocalFormFocus]) it takes part in Enter and in finding the first invalid field.
 *
 * @param errorMessage what screen readers say of the field in an error ([isError]).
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
    errorMessage: String? = null,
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
    val look = fieldLook(reservesSupportingLine)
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
        supportingText = supportingText ?: ReservedSupportingLine.takeIf { look.reservesLine },
        onHeightChange = if (overlay != null) ({ supportingHeight = it }) else null,
    )
    val fieldModifier = modifier
        .focusRequester(focusRequester)
        .onFocusChanged { isFocused = it.isFocused }
        .submitOnEnter(form, lineLimits != TextFieldLineLimits.SingleLine, onEnterKey)
    val trailing = withErrorIcon(isError, trailingIcon)
    Box(Modifier.padding(bottom = if (supporting == null) look.gapBelow else 0.dp)) {
        if (look.style == FormFieldStyle.Filled) {
            TextField(
                state = state,
                modifier = fieldModifier,
                enabled = enabled,
                readOnly = readOnly,
                labelPosition = TextFieldLabelPosition.Inside(),
                label = label,
                placeholder = placeholder,
                leadingIcon = leadingIcon,
                trailingIcon = trailing,
                suffix = suffix,
                supportingText = supporting,
                isError = isError,
                inputTransformation = inputTransformation,
                outputTransformation = outputTransformation,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onKeyboardAction,
                lineLimits = lineLimits,
                shape = look.shape,
                colors = FormTextFieldDefaults.filledColors(),
            )
        } else {
            val interactionSource = remember { MutableInteractionSource() }
            val colors = OutlinedTextFieldDefaults.tonalColors()
            OutlinedField(
                colors = colors,
                isError = isError,
                errorMessage = errorMessage,
                interactionSource = interactionSource,
                enabled = enabled,
            ) { textStyle, cursor, fieldSemantics ->
                BasicTextField(
                    state = state,
                    modifier = fieldModifier.then(fieldSemantics),
                    enabled = enabled,
                    readOnly = readOnly,
                    textStyle = textStyle,
                    cursorBrush = cursor,
                    keyboardOptions = keyboardOptions,
                    onKeyboardAction = onKeyboardAction,
                    lineLimits = lineLimits,
                    interactionSource = interactionSource,
                    inputTransformation = inputTransformation,
                    outputTransformation = outputTransformation,
                    decorator = outlinedDecorator(
                        state = state,
                        enabled = enabled,
                        lineLimits = lineLimits,
                        outputTransformation = outputTransformation,
                        interactionSource = interactionSource,
                        label = label,
                        placeholder = placeholder,
                        leadingIcon = leadingIcon,
                        trailingIcon = trailing,
                        suffix = suffix,
                        supportingText = supporting,
                        isError = isError,
                        colors = colors,
                        shape = look.shape,
                    ),
                )
            }
        }
        if (overlay != null) {
            val bottom = with(LocalDensity.current) { supportingHeight.toDp() }
            Box(
                Modifier
                    .matchParentSize()
                    .padding(bottom = if (supporting == null) 0.dp else bottom + SupportingTop),
            ) {
                overlay(look.shape)
            }
        }
    }
}

/**
 * The field for secrets such as API keys, looking like a [FormTextField].
 *
 * @param errorMessage what screen readers say of the field in an error ([isError]).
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
    errorMessage: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    autoFocus: Boolean = false,
) {
    val form = LocalFormFocus.current
    val look = fieldLook(reservesSupportingLine = true)
    val focusRequester = remember { FocusRequester() }
    AutoFocusEffect(autoFocus, focusRequester)
    InvalidFieldFocusEffect(form, isError, focusRequester)
    val supporting = supportingText ?: ReservedSupportingLine.takeIf { look.reservesLine }
    val fieldModifier = modifier
        .focusRequester(focusRequester)
        .submitOnEnter(form, isMultiLine = false, onEnter = null)
    val trailing = withErrorIcon(isError, null)
    Box(Modifier.padding(bottom = if (supporting == null) look.gapBelow else 0.dp)) {
        if (look.style == FormFieldStyle.Filled) {
            SecureTextField(
                state = state,
                modifier = fieldModifier,
                enabled = enabled,
                labelPosition = TextFieldLabelPosition.Inside(),
                label = label,
                trailingIcon = trailing,
                supportingText = supporting,
                isError = isError,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onKeyboardAction,
                shape = look.shape,
                colors = FormTextFieldDefaults.filledColors(),
            )
        } else {
            val interactionSource = remember { MutableInteractionSource() }
            val colors = OutlinedTextFieldDefaults.tonalColors()
            OutlinedField(
                colors = colors,
                isError = isError,
                errorMessage = errorMessage,
                interactionSource = interactionSource,
                enabled = enabled,
            ) { textStyle, cursor, fieldSemantics ->
                BasicSecureTextField(
                    state = state,
                    modifier = fieldModifier.then(fieldSemantics),
                    enabled = enabled,
                    textStyle = textStyle,
                    cursorBrush = cursor,
                    keyboardOptions = keyboardOptions,
                    onKeyboardAction = onKeyboardAction,
                    interactionSource = interactionSource,
                    decorator = outlinedDecorator(
                        state = state,
                        enabled = enabled,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        outputTransformation = null,
                        interactionSource = interactionSource,
                        label = label,
                        trailingIcon = trailing,
                        supportingText = supporting,
                        isError = isError,
                        colors = colors,
                        shape = look.shape,
                    ),
                )
            }
        }
    }
}

/**
 * How a field looks where it stands: its [style], [shape], whether it keeps a hint line
 * ([reservesLine]) and the gap below it without supporting text ([gapBelow]).
 */
private data class FieldLook(
    val style: FormFieldStyle,
    val shape: Shape,
    val reservesLine: Boolean,
    val gapBelow: Dp,
)

@Composable
private fun fieldLook(reservesSupportingLine: Boolean): FieldLook {
    val style = LocalFormFieldStyle.current
    if (style == FormFieldStyle.Outlined) {
        // Dialogs connect no fields
        val shape = OutlinedTextFieldDefaults.roundedShape
        return FieldLook(style, shape, reservesSupportingLine, gapBelow = 0.dp)
    }
    val connection = LocalFieldConnection.current
        ?: return FieldLook(style, TextFieldDefaults.roundedShape, reservesSupportingLine, 0.dp)
    return FieldLook(
        style = style,
        shape = connectedFieldShape(connection.corners),
        reservesLine = reservesSupportingLine && connection.isLast,
        // An error below a field that is not the last makes the space Material's again
        gapBelow = if (connection.isLast) 0.dp else FormTextFieldDefaults.ConnectedGap,
    )
}

/**
 * What Material's outlined fields do around their basic field, which [content] gets: the text's
 * color, the cursor and the error's semantics, in the selection's colors. Material's own field
 * keeps its outline 2 dp with the focus, Expressive's dialogs 1 dp, so it is built from Material's
 * parts here.
 */
@Composable
private fun OutlinedField(
    colors: TextFieldColors,
    isError: Boolean,
    errorMessage: String?,
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    content: @Composable (textStyle: TextStyle, cursor: Brush, semantics: Modifier) -> Unit,
) {
    val focused by interactionSource.collectIsFocusedAsState()
    val textStyle = LocalTextStyle.current.merge(
        TextStyle(color = colors.textColor(enabled, isError, focused)),
    )
    val semantics = Modifier
        .then(
            if (isError) Modifier.semantics { error(errorMessage.orEmpty()) } else Modifier,
        )
        .defaultMinSize(
            minWidth = OutlinedTextFieldDefaults.MinWidth,
            minHeight = OutlinedTextFieldDefaults.MinHeight,
        )
    CompositionLocalProvider(LocalTextSelectionColors provides colors.textSelectionColors) {
        content(textStyle, SolidColor(colors.cursorColor(isError)), semantics)
    }
}

/** Material's outlined decoration with the label inside, its outline 1 dp in every state. */
@Composable
private fun outlinedDecorator(
    state: TextFieldState,
    enabled: Boolean,
    lineLimits: TextFieldLineLimits,
    outputTransformation: OutputTransformation?,
    interactionSource: MutableInteractionSource,
    label: @Composable (TextFieldLabelScope.() -> Unit)?,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)?,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)?,
    isError: Boolean,
    colors: TextFieldColors,
    shape: Shape,
): TextFieldDecorator = OutlinedTextFieldDefaults.decorator(
    state = state,
    enabled = enabled,
    lineLimits = lineLimits,
    outputTransformation = outputTransformation,
    interactionSource = interactionSource,
    labelPosition = TextFieldLabelPosition.Inside(),
    label = label,
    placeholder = placeholder,
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    suffix = suffix,
    supportingText = supportingText,
    isError = isError,
    colors = colors,
    contentPadding = if (label != null) {
        OutlinedTextFieldDefaults.contentPaddingWithLabel()
    } else {
        OutlinedTextFieldDefaults.contentPaddingWithoutLabel()
    },
    container = {
        OutlinedTextFieldDefaults.Container(
            enabled = enabled,
            isError = isError,
            interactionSource = interactionSource,
            colors = colors,
            shape = shape,
            focusedBorderThickness = OutlinedTextFieldDefaults.UnfocusedBorderThickness,
            unfocusedBorderThickness = OutlinedTextFieldDefaults.UnfocusedBorderThickness,
        )
    },
)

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
