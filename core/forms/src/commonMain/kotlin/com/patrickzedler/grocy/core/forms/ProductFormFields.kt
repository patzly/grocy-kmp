package com.patrickzedler.grocy.core.forms

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.component.ConnectedButtonGroup
import com.patrickzedler.grocy.core.design.component.DropdownOption
import com.patrickzedler.grocy.core.design.component.FieldLabel
import com.patrickzedler.grocy.core.design.component.HelpButton
import com.patrickzedler.grocy.core.design.component.LocalFieldPlacement
import com.patrickzedler.grocy.core.design.component.LocalFormFocus
import com.patrickzedler.grocy.core.design.component.NumberStepper
import com.patrickzedler.grocy.core.design.component.NumberStepperActions
import com.patrickzedler.grocy.core.design.component.RoundedTextField
import com.patrickzedler.grocy.core.design.component.RoundedTextFieldDefaults
import com.patrickzedler.grocy.core.design.component.SearchableDropdownField
import com.patrickzedler.grocy.core.design.component.SegmentedContainer
import com.patrickzedler.grocy.core.design.component.SegmentedTexts
import com.patrickzedler.grocy.core.design.component.TextFieldActions
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.requiredDescription
import com.patrickzedler.grocy.core.design.component.stepsWithArrowKeys
import com.patrickzedler.grocy.core.model.text.CALCULATION_DECIMALS
import com.patrickzedler.grocy.core.model.text.Calculation
import com.patrickzedler.grocy.core.model.text.calculate
import com.patrickzedler.grocy.core.model.text.formatDecimal
import com.patrickzedler.grocy.core.model.text.platformDecimalSeparator
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.calculation_invalid
import com.patrickzedler.grocy.core.resources.data_date_invalid
import com.patrickzedler.grocy.core.resources.data_datetime_invalid
import com.patrickzedler.grocy.core.resources.data_none
import com.patrickzedler.grocy.core.resources.data_not_before_now
import com.patrickzedler.grocy.core.resources.data_number_invalid
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The message of [error], with [requiredMessage] for a missing value. */
@Composable
fun fieldErrorText(error: FieldError?, requiredMessage: StringResource? = null): String? =
    when (error) {
        null -> null
        FieldError.Required -> requiredMessage?.let { stringResource(it) }
        is FieldError.InvalidNumber ->
            stringResource(Res.string.data_number_invalid, error.min, error.decimals.toString())
        FieldError.InvalidDateTime -> stringResource(Res.string.data_datetime_invalid)
        FieldError.InvalidDate -> stringResource(Res.string.data_date_invalid)
        FieldError.NotBeforeNow -> stringResource(Res.string.data_not_before_now)
    }

/**
 * A text field on its own (see [GroupItems]): [error] below it, else [hint], and [below] for what
 * belongs to the field in a container of its own (e.g. the scanner of [trailingAction]). With
 * [stepper] it gets buttons to count up and down as its last actions, and the arrow keys do so too.
 *
 * @param autoFocus takes the focus once when the form opens; for fields the user types into
 *   right away, see `docs/focus.md`.
 * @param isLastField the keyboard's action submits the form instead of going on, outside of a
 *   form it closes the keyboard.
 * @param keyboardPass the keyboard's action goes past the fields this passes, e.g. a unit after an
 *   amount that is already chosen.
 * @param autoCorrect off for what is no language, like codes.
 * @param onFieldClick makes the field a button instead of an input, e.g. for a date picker: it
 *   shows its value, tapping it calls this, and the keyboard's way through the form passes it.
 * @param trailingButton a button after [trailingAction] that keeps its own click when
 *   [onFieldClick] makes the rest of the field a button, e.g. a date field's scanner.
 * @param calculates lets the user type a calculation such as "2 × 1,5 + 3", which Enter or the
 *   keyboard's action replaces by its result before going on with the next press, and so does
 *   leaving the field; a wrong one shows an error. Saving reads a calculation as its result too
 *   (`parseNumberInput`). On for number fields with a [stepper].
 * @param required marks a field the form needs with an asterisk ([FieldLabel]).
 * @param help explains the field like Grocy's question mark: the tooltip of a [HelpButton], the
 *   first of the field's actions. [hint] stays for what the user should see without asking, e.g.
 *   what an entered value means.
 */
@Composable
fun TextItem(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    hint: String? = null,
    help: String? = null,
    error: String? = null,
    suffix: String? = null,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    multiLine: Boolean = false,
    trailingAction: (@Composable () -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
    stepper: NumberStepper? = null,
    focusRequester: FocusRequester? = null,
    autoFocus: Boolean = false,
    isLastField: Boolean = false,
    keyboardPass: KeyboardPass? = null,
    autoCorrect: Boolean = true,
    inputTransformation: InputTransformation? = null,
    outputTransformation: OutputTransformation? = null,
    onFieldClick: (() -> Unit)? = null,
    onFocusChange: (Boolean) -> Unit = {},
    trailingButton: (@Composable () -> Unit)? = null,
    calculates: Boolean = stepper != null,
) {
    val form = LocalFormFocus.current
    val focusManager = LocalFocusManager.current
    val isDone = isLastField && !multiLine
    // The keyboard's action goes past fields only where it goes on
    val pass = keyboardPass?.takeIf { !isDone && !multiLine }
    val haptic = LocalHapticFeedback.current
    // The text whose calculation is wrong, the error goes once the user changes it
    var invalidCalculation by remember(state) { mutableStateOf<String?>(null) }
    val shownError = if (invalidCalculation == state.text.toString()) {
        stringResource(Res.string.calculation_invalid)
    } else {
        error
    }
    val separator = platformDecimalSeparator()
    var wasFocused by remember { mutableStateOf(false) }
    // True when the text was a calculation and Enter or the keyboard's action is used up by it;
    // leaving the field calculates too, without the haptic of a key the user just pressed
    val calculateText: (pressed: Boolean) -> Boolean = calculate@{ pressed ->
        if (!calculates) return@calculate false
        val text = state.text.toString()
        when (val calculation = calculate(text)) {
            Calculation.None -> false
            is Calculation.Result -> {
                state.setTextAndPlaceCursorAtEnd(
                    formatDecimal(calculation.value, CALCULATION_DECIMALS, separator),
                )
                true
            }
            Calculation.Invalid -> {
                invalidCalculation = text
                if (pressed) haptic.performHapticFeedback(HapticFeedbackType.Reject)
                true
            }
        }
    }
    // Where the buttons at the end start, so the field's button leaves their clicks to them
    val buttonArea = remember { TrailingButtonArea() }
    val end = fieldEndOf(
        hasHelp = help != null,
        hasAction = trailingAction != null,
        hasButton = trailingButton != null,
        hasStepper = stepper != null,
        isFieldButton = onFieldClick != null,
    )
    val parts = end.parts.map<FieldEndPart, @Composable () -> Unit> { part ->
        val content: @Composable () -> Unit = when (part) {
            FieldEndPart.HELP -> { { HelpButton(title = label, text = help.orEmpty()) } }
            FieldEndPart.ACTION -> trailingAction ?: {}
            FieldEndPart.BUTTON -> trailingButton ?: {}
            FieldEndPart.STEPPER -> {
                { stepper?.let { NumberStepperActions(state, it, enabled) } }
            }
        }
        when {
            part == end.measured -> {
                { Box(Modifier.onGloballyPositioned(buttonArea::onButtonPlaced)) { content() } }
            }
            part == FieldEndPart.ACTION && end.actionOpensField -> {
                {
                    // Outside of the field's button, it opens what the rest of the field does
                    Box(
                        Modifier
                            .focusProperties { canFocus = false }
                            .clearAndSetSemantics {}
                            .clickable(
                                enabled = enabled,
                                interactionSource = null,
                                // Hover and press around the action like an icon button's
                                indication = ripple(bounded = false),
                            ) {
                                haptic.confirm()
                                onFieldClick?.invoke()
                            },
                    ) { content() }
                }
            }
            else -> content
        }
    }
    val trailing: (@Composable () -> Unit)? = when {
        parts.isEmpty() -> null
        // The stepper's two buttons are a group of actions on their own
        parts.size == 1 && stepper == null -> parts.single()
        else -> {
            { TextFieldActions { parts.forEach { it() } } }
        }
    }
    val supporting = supportingTextOf(shownError, hint)
    FieldWithBelow(below = below, modifier = modifier) {
        val description = listOfNotNull(
            if (required) requiredDescription(label) else label,
            state.text.toString().ifEmpty { null },
            shownError,
        )
            .joinToString(", ")
        RoundedTextField(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
                .then(
                    if (onFieldClick != null) {
                        // The button above it takes focus and semantics
                        Modifier
                            .focusProperties { canFocus = false }
                            .clearAndSetSemantics {}
                    } else {
                        Modifier
                    },
                )
                .stepsWithArrowKeys(state, stepper.takeIf { !multiLine }, enabled)
                .onFocusChanged {
                    if (wasFocused && !it.isFocused) {
                        val _ = calculateText(false)
                    }
                    wasFocused = it.isFocused
                    onFocusChange(it.isFocused)
                },
            enabled = enabled,
            readOnly = onFieldClick != null,
            inputTransformation = inputTransformation,
            outputTransformation = outputTransformation,
            label = { FieldLabel(label, required) },
            trailingIcon = trailing,
            suffix = suffix?.let { { Text(it) } },
            supportingText = supporting?.let { text ->
                {
                    Text(
                        text = text,
                        modifier = if (shownError != null) {
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        } else {
                            Modifier
                        },
                    )
                }
            },
            isError = shownError != null,
            keyboardOptions = KeyboardOptions(
                capitalization = if (keyboardType == KeyboardType.Text && autoCorrect) {
                    KeyboardCapitalization.Sentences
                } else {
                    KeyboardCapitalization.None
                },
                autoCorrectEnabled = autoCorrect,
                keyboardType = keyboardType,
                imeAction = when {
                    multiLine -> ImeAction.Default
                    isDone -> ImeAction.Done
                    else -> ImeAction.Next
                },
            ),
            // Outside of a form Done only closes the keyboard, its default
            onKeyboardAction = when {
                calculates -> KeyboardActionHandler { performDefaultAction ->
                    when {
                        calculateText(true) -> Unit
                        isDone && form != null -> form.submit()
                        pass != null -> pass.pass {
                            focusManager.moveFocus(FocusDirection.Next)
                        }
                        else -> performDefaultAction()
                    }
                }
                isDone && form != null -> KeyboardActionHandler { form.submit() }
                pass != null -> KeyboardActionHandler {
                    pass.pass { focusManager.moveFocus(FocusDirection.Next) }
                }
                else -> null
            },
            onEnterKey = if (calculates) ({ calculateText(true) }) else null,
            autoFocus = autoFocus,
            // Multi-line fields start as high as the others and grow with their paragraphs
            lineLimits = if (multiLine) {
                TextFieldLineLimits.MultiLine(minHeightInLines = 1)
            } else {
                TextFieldLineLimits.SingleLine
            },
            overlay = onFieldClick?.let { onClick ->
                { shape ->
                    val excludedEnd = with(LocalDensity.current) { buttonArea.endWidth.toDp() }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .onGloballyPositioned(buttonArea::onFieldPlaced)
                            .padding(end = excludedEnd)
                            .clickCursor(enabled)
                            .semantics { contentDescription = description }
                            .clickable(
                                enabled = enabled,
                                role = Role.Button,
                                interactionSource = null,
                                // Hover and the keyboard's focus ring in the field's shape
                                indication = ripple(focusRingShape = shape),
                            ) {
                                haptic.confirm()
                                onClick()
                            },
                    )
                }
            },
        )
    }
}

/**
 * A field from [field] and, when there is [below], its own container below it: the field keeps
 * its supporting line before it, and the container keeps the room after it that the field would
 * have kept.
 */
@Composable
private fun FieldWithBelow(
    below: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    field: @Composable () -> Unit,
) {
    if (below == null) {
        Box(modifier.fillMaxWidth()) { field() }
        return
    }
    val placement = LocalFieldPlacement.current
    Column(modifier.fillMaxWidth()) {
        CompositionLocalProvider(
            LocalFieldPlacement provides placement.copy(reservesSupportingLine = true),
        ) {
            field()
        }
        SegmentedContainer(index = 0, count = 1) {
            below()
        }
        if (placement.reservesSupportingLine) {
            Spacer(Modifier.height(RoundedTextFieldDefaults.FieldSpacing))
        }
    }
}

/** What a [TextItem] shows at its end, in this order. */
internal enum class FieldEndPart { HELP, ACTION, BUTTON, STEPPER }

/**
 * The [parts] at the end of a [TextItem]. A field that is a button keeps its click away from
 * the [measured] part and all after it; an action among them ([actionOpensField]) then opens
 * what the rest of the field does, e.g. a date field's calendar icon after its help.
 */
internal data class FieldEnd(
    val parts: List<FieldEndPart>,
    val measured: FieldEndPart?,
    val actionOpensField: Boolean,
)

internal fun fieldEndOf(
    hasHelp: Boolean,
    hasAction: Boolean,
    hasButton: Boolean,
    isFieldButton: Boolean,
    hasStepper: Boolean = false,
): FieldEnd {
    val parts = listOfNotNull(
        FieldEndPart.HELP.takeIf { hasHelp },
        FieldEndPart.ACTION.takeIf { hasAction },
        FieldEndPart.BUTTON.takeIf { hasButton },
        FieldEndPart.STEPPER.takeIf { hasStepper },
    )
    // The first part with its own click; the field's button covers everything before it
    val measured = if (isFieldButton) {
        parts.firstOrNull { it != FieldEndPart.ACTION }
    } else {
        null
    }
    return FieldEnd(
        parts = parts,
        measured = measured,
        actionOpensField = measured == FieldEndPart.HELP && hasAction,
    )
}

/** The width at the end of a field that its trailing button takes, up to the field's end. */
private class TrailingButtonArea {
    private var field: LayoutCoordinates? = null
    private var button: LayoutCoordinates? = null

    var endWidth by mutableIntStateOf(0)
        private set

    fun onFieldPlaced(coordinates: LayoutCoordinates) {
        field = coordinates
        update()
    }

    fun onButtonPlaced(coordinates: LayoutCoordinates) {
        button = coordinates
        update()
    }

    private fun update() {
        val field = field?.takeIf { it.isAttached } ?: return
        val button = button?.takeIf { it.isAttached } ?: return
        val start = field.localBoundingBoxOf(button, clipBounds = false).left
        endWidth = (field.size.width - start).roundToInt().coerceAtLeast(0)
    }
}

/**
 * A choice of objects as a field on its own like [TextItem], Grocy's combobox picker: the text
 * names the option; [optional] ones offer "None". [onUnmatchedChange] reports text naming no
 * option, so the form can refuse to save; [focusRequester] focuses the field for typing.
 * [required] and [help] are like [TextItem]'s. [keyboardPass] lets the keyboard's action of a
 * field before it go past it while a choice is made. The other focus parameters and
 * [searchable] are [SearchableDropdownField]'s.
 */
@Composable
fun DropdownItem(
    label: String,
    options: List<DropdownOption>,
    selectedId: Int?,
    onSelectedIdChange: (Int?) -> Unit,
    onUnmatchedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    hint: String? = null,
    help: String? = null,
    error: String? = null,
    optional: Boolean = false,
    enabled: Boolean = true,
    trailingAction: (@Composable () -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    autoFocus: Boolean = false,
    isLastField: Boolean = false,
    onSubmitText: ((text: String, hasSuggestion: Boolean) -> Boolean)? = null,
    submitsTextOnLeave: Boolean = false,
    textResetKey: Any? = null,
    onKeyboardNext: (() -> Unit)? = null,
    onFocusChange: (Boolean) -> Unit = {},
    onUnmatchedTextChange: (String) -> Unit = {},
    searchable: Boolean = onSubmitText != null,
    keyboardPass: KeyboardPass? = null,
) {
    var isUnmatched by remember { mutableStateOf(false) }
    FieldWithBelow(below = below, modifier = modifier) {
        SearchableDropdownField(
            label = label,
            required = required,
            options = options,
            selectedId = selectedId,
            onSelectedIdChange = onSelectedIdChange,
            modifier = Modifier.passedBy(
                keyboardPass,
                isChoiceMade(selectedId, options, isUnmatched, hasError = error != null),
            ),
            onUnmatchedChange = {
                isUnmatched = it
                onUnmatchedChange(it)
            },
            enabled = enabled,
            isError = error != null,
            supportingText = supportingTextOf(error, hint),
            noneLabel = if (optional) stringResource(Res.string.data_none) else null,
            help = help,
            trailingAction = trailingAction,
            focusRequester = focusRequester,
            autoFocus = autoFocus,
            isLastField = isLastField,
            onSubmitText = onSubmitText,
            submitsTextOnLeave = submitsTextOnLeave,
            textResetKey = textResetKey,
            onKeyboardNext = onKeyboardNext,
            onFocusChange = onFocusChange,
            onUnmatchedTextChange = onUnmatchedTextChange,
            searchable = searchable,
        )
    }
}

/**
 * A choice between a few values as connected buttons, with a headline and [hint] above; [help]
 * explains it in the tooltip of a [HelpButton] at the end of the headline.
 */
@Composable
fun <T> ChoiceItem(
    label: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    optionLabel: @Composable (T) -> String,
    index: Int,
    count: Int,
    hint: String? = null,
    help: String? = null,
) {
    SegmentedContainer(index = index, count = count) {
        if (help == null) {
            SegmentedTexts(headline = label, supporting = hint)
        } else {
            Row(verticalAlignment = Alignment.Top) {
                SegmentedTexts(modifier = Modifier.weight(1f), headline = label, supporting = hint)
                HelpButton(
                    title = label,
                    text = help,
                    // Beside the headline's first line, without making the item higher
                    lineHeight = with(LocalDensity.current) {
                        MaterialTheme.typography.bodyLarge.lineHeight.toDp()
                    },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        ConnectedButtonGroup(
            options = options,
            checked = selected,
            onCheckedChange = onSelect,
            modifier = Modifier.fillMaxWidth(),
            label = optionLabel,
        )
    }
}

