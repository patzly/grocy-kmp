package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.model.text.FuzzySearch
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_add_typed_text
import com.patrickzedler.grocy.core.resources.action_show_choices
import com.patrickzedler.grocy.core.resources.ic_rounded_add
import com.patrickzedler.grocy.core.resources.ic_rounded_arrow_drop_down
import com.patrickzedler.grocy.core.resources.msg_choose_from_list
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** A choice of a [SearchableDropdownField]; [searchTexts] are found besides the [label]. */
@Immutable
data class DropdownOption(
    val id: Int,
    val label: String,
    val supporting: String? = null,
    val searchTexts: List<String> = emptyList(),
)

/**
 * A combobox like Grocy's pickers: the text in the field is the value. Text that names an
 * option (ignoring case) chooses it, an empty field chooses nothing; other text chooses nothing
 * either, keeps standing and shows an error once no suggestion is open (unless
 * [submitsTextOnLeave]), and [onUnmatchedChange] reports it, so a form can refuse to save. The
 * menu only helps typing: it suggests the options that fit the text (forgiving small typos), the
 * arrow shows all of them, and choosing one or typing one completely closes it. Tapping the
 * field itself only focuses it for typing; the arrow opens the menu without focusing it, so
 * choosing needs no keyboard. The keyboard's action takes the best suggestion for typed text and
 * goes on to the next field, the last field of a form submits it instead. Without [searchable]
 * it is a plain choice like Grocy's selects: no cursor or keyboard, a tap anywhere on the field
 * opens all options.
 *
 * @param required marks a choice the form needs with an asterisk ([FieldLabel]).
 * @param noneLabel makes the choice optional: offered as first suggestion, it clears the field.
 * @param help explains the field in the tooltip of a [HelpButton], the first of its actions.
 * @param fullLabel the full name where the group around the field gives the short [label] its
 *   meaning: what screen readers say and the title of the [help].
 * @param trailingAction e.g. a scan button, placed before the dropdown arrow.
 * @param focusRequester focuses the field for typing, e.g. the first field of a new object.
 * @param autoFocus takes the focus once when the form opens.
 * @param isLastField the keyboard's action submits the form of [LocalFormFocus].
 * @param onSubmitText can use text submitted by the keyboard itself, e.g. as a code, with whether
 *   a suggestion containing that text would take it otherwise; true when it did.
 * @param submitsTextOnLeave text naming no option also goes to [onSubmitText] when the field loses
 *   the focus, like Grocy's product picker; it is no error then, the form asks what it means.
 * @param textResetKey a new value replaces typed text with the current choice's label.
 * @param onKeyboardNext replaces going on to the next field, e.g. for a field whose next field
 *   only takes the focus after a choice.
 * @param onFocusChange whether the field has the focus.
 * @param onChosen an option was chosen: tapped, taken by the keyboard or with the arrow keys, also
 *   a typed name confirmed by the keyboard. Text that only names one reports it through
 *   [onSelectedIdChange] alone, so typing on, e.g. to "Cucumber organic" past "Cucumber", stays
 *   in the field; the form goes on to its next field only here (issue #37).
 * @param onUnmatchedTextChange the typed text naming no option, empty without such text.
 * @param searchable whether text can be typed, like Grocy's comboboxes of products and recipes;
 *   always for fields taking codes ([onSubmitText]).
 */
@Composable
fun SearchableDropdownField(
    label: String,
    options: List<DropdownOption>,
    selectedId: Int?,
    onSelectedIdChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    fullLabel: String? = null,
    required: Boolean = false,
    onUnmatchedChange: (Boolean) -> Unit = {},
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
    noneLabel: String? = null,
    help: String? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    autoFocus: Boolean = false,
    isLastField: Boolean = false,
    onSubmitText: ((text: String, hasSuggestion: Boolean) -> Boolean)? = null,
    submitsTextOnLeave: Boolean = false,
    textResetKey: Any? = null,
    onKeyboardNext: (() -> Unit)? = null,
    onFocusChange: (Boolean) -> Unit = {},
    onUnmatchedTextChange: (String) -> Unit = {},
    onChosen: (Int?) -> Unit = {},
    searchable: Boolean = onSubmitText != null,
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val inputModeManager = LocalInputModeManager.current
    val form = LocalFormFocus.current
    val selectedLabel = options.firstOrNull { it.id == selectedId }?.label.orEmpty()
    val textState = rememberTextFieldState(selectedLabel)
    val currentOptions by rememberUpdatedState(options)
    val currentOnSelectedIdChange by rememberUpdatedState(onSelectedIdChange)
    val currentOnUnmatchedChange by rememberUpdatedState(onUnmatchedChange)
    var expanded by remember { mutableStateOf(false) }
    var lastClose by remember { mutableStateOf<TimeMark?>(null) }
    fun close() {
        if (expanded) lastClose = TimeSource.Monotonic.markNow()
        expanded = false
    }
    var isFocused by remember { mutableStateOf(false) }
    // Saved like the text, so typed text survives a configuration change
    val dropdownText = rememberSaveable(saver = DropdownTextState.Saver) {
        DropdownTextState(writtenText = selectedLabel, reportedId = selectedId)
    }
    var writtenText by dropdownText::writtenText
    var isTyped by dropdownText::isTyped
    var reportedId by dropdownText::reportedId
    val isUnmatched = isTyped && dropdownTextMatch(options, textState.text) == NoMatch
    var submittedText by dropdownText::submittedText
    var resetKey by remember { mutableStateOf(textResetKey) }

    fun write(text: String) {
        writtenText = text
        isTyped = false
        textState.setTextAndPlaceCursorAtEnd(text)
    }

    LaunchedEffect(selectedId, selectedLabel) {
        dropdownText.onSelection(selectedId, selectedLabel)?.let(::write)
    }
    LaunchedEffect(textResetKey) {
        if (textResetKey != resetKey) {
            resetKey = textResetKey
            write(selectedLabel)
        }
    }
    LaunchedEffect(isUnmatched) { currentOnUnmatchedChange(isUnmatched) }
    LaunchedEffect(isUnmatched, textState.text) {
        onUnmatchedTextChange(if (isUnmatched) textState.text.toString().trim() else "")
    }
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect { text ->
            if (text == writtenText) return@collect
            writtenText = text
            isTyped = true
            submittedText = null
            val match = dropdownTextMatch(currentOptions, text)
            // A fully typed option needs no suggestions anymore, unless others go on with it
            if (isFocused) expanded = showsSuggestionsFor(currentOptions, text, match)
            val id = if (match == NoMatch) null else match
            if (id != reportedId) {
                reportedId = id
                currentOnSelectedIdChange(id)
            }
        }
    }

    val query = if (isTyped) textState.text.toString() else ""
    // Prepared once per list, each key press only searches it
    val searchIndex = remember(options) {
        FuzzySearch.Index(options) { listOf(it.label) + it.searchTexts }
    }
    val matches = remember(searchIndex, query) {
        searchIndex.filter(query).take(MAX_SHOWN_OPTIONS)
    }
    val showNone = noneLabel != null && query.isBlank()
    val typedText = query.trim()
    val offersTypedText = offersTypedText(
        asksAboutText = submitsTextOnLeave && onSubmitText != null,
        isUnmatched = isUnmatched,
        text = typedText,
        hasMatches = matches.isNotEmpty(),
    )
    val suggestionCount = matches.size + (if (showNone) 1 else 0) + if (offersTypedText) 1 else 0
    // The suggestion the arrow keys moved to, -1 for none; new text or a closed menu start over
    var highlighted by remember(query, expanded) { mutableIntStateOf(-1) }
    // Esc closed the menu on its key down, its key up must not go back either
    var escapeHandled by remember { mutableStateOf(false) }

    fun choose(id: Int?) {
        haptic.confirm()
        close()
        reportedId = id
        onSelectedIdChange(id)
        write(options.firstOrNull { it.id == id }?.label.orEmpty())
        onChosen(id)
    }

    fun submitText(text: String): Boolean {
        val used = onSubmitText?.invoke(text, hasLiteralSuggestion(matches, text)) == true
        if (used) submittedText = text
        return used
    }

    // What the keyboard's action makes of typed text; true when that gave the field its value
    fun useTypedText(): Boolean {
        if (!isTyped) return false
        val text = textState.text.toString().trim()
        val named = dropdownTextMatch(options, text)
        if (named != NoMatch && named != null) {
            close()
            write(selectedLabel)
            onChosen(named)
            return true
        }
        if (text.isNotEmpty() && submitText(text)) {
            close()
            return true
        }
        val suggested = typedChoice(isTyped, text, matches) ?: return false
        choose(suggested)
        return true
    }

    fun goOn() {
        when {
            onKeyboardNext != null -> onKeyboardNext()
            isLastField && form != null -> form.submit()
            else -> focusManager.moveFocus(FocusDirection.Next)
        }
    }

    // The typed text's own entry: the form asks what it means, like on leaving the field
    fun submitTypedText() {
        haptic.confirm()
        close()
        // Without a suggestion the form asks, so leaving the field must not ask again
        if (onSubmitText?.invoke(typedText, false) == true) submittedText = typedText
    }

    // A suggestion tapped while typing goes on to the next field, the keyboard stays open for it
    fun chooseFromMenu(id: Int?) {
        choose(id)
        // A plain choice keeps the focus: going on would open the keyboard of the next field
        if (!searchable || !isFocused || inputModeManager.inputMode != InputMode.Touch) return
        if (isLastField) focusManager.clearFocus() else goOn()
    }

    val unmatchedText = stringResource(Res.string.msg_choose_from_list)
    val typedTextLabel = stringResource(Res.string.action_add_typed_text, typedText)
    val typedTextIndex = suggestionCount - 1
    val isMenuShown = expanded && enabled && (matches.isNotEmpty() || showNone)
    // The id of a highlighted suggestion, null for "None"
    fun highlightedId(): Int? = if (showNone && highlighted == 0) {
        null
    } else {
        matches[highlighted - if (showNone) 1 else 0].id
    }
    val highlightedLabel = when {
        !isMenuShown || highlighted !in 0 until suggestionCount -> null
        showNone && highlighted == 0 -> noneLabel
        offersTypedText && highlighted == typedTextIndex -> typedTextLabel
        else -> matches[highlighted - if (showNone) 1 else 0].label
    }
    val showUnmatched = showsUnmatchedError(isUnmatched, isMenuShown, submitsTextOnLeave)
    // Material's ExposedDropdownMenuBox focuses the field whenever its menu opens, which opened
    // the keyboard for a tap on the arrow, and the menu jumped up once it was there
    var fieldBounds by remember { mutableStateOf(Rect.Zero) }
    var trailingWidth by remember { mutableIntStateOf(0) }
    val ownFocusRequester = remember { FocusRequester() }
    fun toggleMenu() {
        haptic.confirm()
        // A tap on the field of an open menu closes it on touch down already (outside the
        // menu); that tap must not open it again
        val justClosed = lastClose?.elapsedNow()?.let { it < ReopenDelay }
        expanded = !expanded && justClosed != true
    }
    val menu: @Composable () -> Unit = {
        // An expressive menu group instead of ExposedDropdownMenu: that one wraps its items in
        // the padding of the old menus outside the scrolling, which cuts them off and breaks
        // the group's concentric corners. Not focusable, so the keyboard stays for typing; a tap
        // beside it (also on the field) closes it.
        val density = LocalDensity.current
        val visibleBounds = visibleWindowBounds()
        // Only as high as the room the keyboard leaves, which also fits a dialog's menu
        val menuMaxHeight = with(density) {
            fieldMenuMaxHeight(
                fieldTop = fieldBounds.top,
                fieldBottom = fieldBounds.bottom,
                visible = visibleBounds,
                margin = MenuWindowMargin.toPx(),
                minHeight = MenuMinHeight.toPx(),
                maxHeight = MenuMaxHeight.toPx(),
            ).toDp()
        }
        DropdownMenuPopup(
            expanded = isMenuShown,
            onDismissRequest = { close() },
            modifier = Modifier.width(with(density) { fieldBounds.width.toDp() }),
            popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
                MenuAnchorPosition.Below,
            ),
            properties = fieldMenuPopupProperties(),
        ) {
            val menuScrollState = rememberScrollState()
            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 0, count = 1),
                // Scrolls inside the group, so the group's padding scrolls with the items
                modifier = Modifier
                    .heightIn(max = menuMaxHeight)
                    .verticalScrollbar(menuScrollState)
                    .verticalScroll(menuScrollState),
            ) {
                val count = suggestionCount
                if (showNone) {
                    OptionItem(
                        text = noneLabel,
                        supporting = null,
                        index = 0,
                        count = count,
                        highlighted = highlighted == 0,
                        onClick = { chooseFromMenu(null) },
                    )
                }
                val offset = if (showNone) 1 else 0
                matches.forEachIndexed { index, option ->
                    OptionItem(
                        text = option.label,
                        supporting = option.supporting,
                        index = index + offset,
                        count = count,
                        highlighted = highlighted == index + offset,
                        onClick = { chooseFromMenu(option.id) },
                    )
                }
                if (offersTypedText) {
                    OptionItem(
                        text = typedTextLabel,
                        supporting = null,
                        index = typedTextIndex,
                        count = count,
                        highlighted = highlighted == typedTextIndex,
                        onClick = ::submitTypedText,
                        leadingIcon = Res.drawable.ic_rounded_add,
                    )
                }
            }
        }
    }
    Box(modifier = modifier) {
        FormTextField(
            state = textState,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester ?: ownFocusRequester)
                // A combobox: the arrows move through the suggestions, the focus stays here
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Escape && event.type == KeyEventType.KeyUp) {
                        return@onPreviewKeyEvent escapeHandled.also { escapeHandled = false }
                    }
                    if (event.type != KeyEventType.KeyDown || !enabled) {
                        return@onPreviewKeyEvent false
                    }
                    when (
                        val action = suggestionKeyAction(
                            key = event.key,
                            isMenuShown = isMenuShown,
                            highlighted = highlighted,
                            count = suggestionCount,
                        )
                    ) {
                        null -> false
                        SuggestionKeyAction.Open -> {
                            expanded = true
                            true
                        }
                        SuggestionKeyAction.Close -> {
                            close()
                            escapeHandled = true
                            true
                        }
                        SuggestionKeyAction.Choose -> {
                            if (offersTypedText && highlighted == typedTextIndex) {
                                submitTypedText()
                            } else {
                                choose(highlightedId())
                            }
                            true
                        }
                        is SuggestionKeyAction.Highlight -> {
                            highlighted = action.index
                            true
                        }
                    }
                }
                .semantics {
                    // Announced while the arrows move, Compose has no active descendant
                    highlightedLabel?.let { stateDescription = it }
                    if (enabled) {
                        if (isMenuShown) {
                            collapse {
                                close()
                                true
                            }
                        } else {
                            expand {
                                expanded = true
                                true
                            }
                        }
                    }
                }
                .onFocusChanged { focus ->
                    if (isFocused && !focus.isFocused) {
                        close()
                        // A matching text shows the option's own spelling
                        if (isTyped && !isUnmatched) write(selectedLabel)
                        val text = textState.text.toString().trim()
                        if (submitsTextOnLeave && isUnmatched && text != submittedText) {
                            submitText(text)
                        }
                    } else if (!isFocused && focus.isFocused && submittedText != null) {
                        // Back from the question about it, typing replaces it like in Grocy
                        textState.edit { selection = TextRange(0, length) }
                    }
                    if (isFocused != focus.isFocused) onFocusChange(focus.isFocused)
                    isFocused = focus.isFocused
                },
            enabled = enabled,
            readOnly = !searchable,
            label = { FieldLabel(label, required, accessibleText = fullLabel) },
            trailingIcon = {
                val arrow = @Composable {
                    DropdownArrow(
                        expanded = isMenuShown,
                        enabled = enabled,
                        onClick = ::toggleMenu,
                    )
                }
                // Measured, so the tap area of a plain choice leaves the buttons to themselves
                Box(Modifier.onSizeChanged { trailingWidth = it.width }) {
                    if (help != null || trailingAction != null) {
                        TextFieldActions {
                            if (help != null) HelpButton(title = fullLabel ?: label, text = help)
                            trailingAction?.invoke()
                            arrow()
                        }
                    } else {
                        arrow()
                    }
                }
            },
            supportingText = (if (showUnmatched) unmatchedText else supportingText)
                ?.let { { Text(it) } },
            isError = isError || showUnmatched,
            errorMessage = if (showUnmatched) unmatchedText else supportingText.takeIf { isError },
            // Names are chosen from the suggestions, autocorrect would only change what they find
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                imeAction = if (isLastField && form != null) ImeAction.Done else ImeAction.Next,
            ),
            onKeyboardAction = {
                // Enter takes the best suggestion, like picking it from the list
                useTypedText()
                goOn()
            },
            autoFocus = autoFocus,
            onEnterKey = {
                // Like Grocy's picker: a suggestion first, Enter again submits the form
                useTypedText() || onKeyboardNext?.let { next ->
                    next()
                    true
                } == true
            },
            // Over the field without its supporting line, so the menu opens right at the field
            overlay = { shape ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { fieldBounds = it.boundsInWindow() },
                ) {
                    if (!searchable && enabled) {
                        // The whole field opens the choices; the field takes the focus without
                        // a keyboard, so one being typed into elsewhere closes. Screen readers
                        // use the field's actions.
                        FieldClickArea(
                            shape = shape,
                            excludedEnd = with(LocalDensity.current) { trailingWidth.toDp() },
                            onClick = {
                                (focusRequester ?: ownFocusRequester).requestFocus()
                                toggleMenu()
                            },
                            // Hover and press like a field that opens a date picker
                            clickModifier = Modifier
                                .focusProperties { canFocus = false }
                                .clearAndSetSemantics {}
                                .clickCursor(),
                        )
                    }
                    menu()
                }
            },
        )
    }
}

@Composable
private fun DropdownArrow(
    expanded: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    // A button of its own, so the field keeps its label as accessible name
    IconButton(
        onClick = onClick,
        modifier = fieldActionSize().clickCursor(enabled = enabled),
        enabled = enabled,
    ) {
        Icon(
            painter = painterResource(Res.drawable.ic_rounded_arrow_drop_down),
            contentDescription = stringResource(Res.string.action_show_choices),
            modifier = Modifier.rotate(if (expanded) 180f else 0f),
        )
    }
}

@Composable
private fun OptionItem(
    text: String,
    supporting: String?,
    index: Int,
    count: Int,
    highlighted: Boolean,
    onClick: () -> Unit,
    leadingIcon: DrawableResource? = null,
) {
    val shape = menuItemShape(index = index, count = count)
    val bringIntoView = remember { BringIntoViewRequester() }
    LaunchedEffect(highlighted) {
        if (highlighted) bringIntoView.bringIntoView()
    }
    DropdownMenuItem(
        onClick = onClick,
        modifier = Modifier
            .bringIntoViewRequester(bringIntoView)
            .clickCursor()
            // The state layer of a focused item, the field keeps the real focus
            .then(
                if (highlighted) {
                    Modifier.background(
                        MaterialTheme.colorScheme.onSurface.copy(alpha = FOCUS_ALPHA),
                        shape,
                    )
                } else {
                    Modifier
                },
            ),
        text = { Text(text) },
        shape = shape,
        supportingText = supporting?.let { { Text(it) } },
        leadingIcon = leadingIcon?.let { { Icon(painterResource(it), contentDescription = null) } },
    )
}

/**
 * What [text] chooses among [options]: the id of the option it names (ignoring case and
 * surrounding spaces), null for an empty text, or [NoMatch].
 */
internal fun dropdownTextMatch(options: List<DropdownOption>, text: CharSequence): Int? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    return options.firstOrNull { it.label.trim().equals(trimmed.toString(), ignoreCase = true) }
        ?.id ?: NoMatch
}

/**
 * Whether typing [text] shows the suggestions: while it names no option ([match]) and while it
 * names one that others contain too, e.g. "Cucumber" besides "Cucumber organic" (issue #37).
 */
internal fun showsSuggestionsFor(
    options: List<DropdownOption>,
    text: CharSequence,
    match: Int?,
): Boolean {
    if (match == null || match == NoMatch) return true
    val trimmed = text.trim()
    return options.any { it.id != match && it.label.contains(trimmed, ignoreCase = true) }
}

/**
 * The option the keyboard's action chooses: the best of [matches] for [text] the user typed. Text
 * that is only shown, or nothing at all, chooses nothing, so going on through a form changes
 * nothing.
 */
internal fun typedChoice(
    isTyped: Boolean,
    text: CharSequence,
    matches: List<DropdownOption>,
): Int? = if (isTyped && text.isNotBlank()) matches.firstOrNull()?.id else null

/**
 * Whether the suggestions end with an entry for the typed [text] itself: in a field that asks
 * what text naming no product means ([asksAboutText]), where suggestions containing it would
 * otherwise keep the question from coming (Grocy asks only when no option contains the text).
 */
internal fun offersTypedText(
    asksAboutText: Boolean,
    isUnmatched: Boolean,
    text: String,
    hasMatches: Boolean,
): Boolean = asksAboutText && isUnmatched && text.isNotBlank() && hasMatches

/** Whether one of the [matches] contains [text], unlike those only found by forgiving a typo. */
internal fun hasLiteralSuggestion(matches: List<DropdownOption>, text: String): Boolean =
    matches.any { option ->
        (listOf(option.label) + option.searchTexts).any { it.contains(text, ignoreCase = true) }
    }

/**
 * Whether text naming no option is an error: as soon as no suggestion is left, because a tap beside
 * the field does not take its focus away. Not where [asksAboutText], there it is a valid input the
 * form asks about.
 */
internal fun showsUnmatchedError(
    isUnmatched: Boolean,
    isMenuShown: Boolean,
    asksAboutText: Boolean,
): Boolean = isUnmatched && !isMenuShown && !asksAboutText

/** What a key does to the suggestions of a [SearchableDropdownField]. */
internal sealed interface SuggestionKeyAction {
    data object Open : SuggestionKeyAction

    data object Close : SuggestionKeyAction

    /** Takes the highlighted suggestion. */
    data object Choose : SuggestionKeyAction

    /** Moves the highlight to [index], -1 back to the text. */
    data class Highlight(val index: Int) : SuggestionKeyAction
}

/**
 * What [key] does with the menu ([isMenuShown]) of [count] suggestions, [highlighted] of them
 * (-1 for none); null leaves the key to the field, e.g. Esc goes back while no menu is open.
 * Like a combobox the arrows stop at the ends, up from the first goes back to the text.
 */
internal fun suggestionKeyAction(
    key: Key,
    isMenuShown: Boolean,
    highlighted: Int,
    count: Int,
): SuggestionKeyAction? = when {
    !isMenuShown -> SuggestionKeyAction.Open.takeIf { key == Key.DirectionDown }
    key == Key.Escape -> SuggestionKeyAction.Close
    key == Key.DirectionDown && count > 0 ->
        SuggestionKeyAction.Highlight((highlighted + 1).coerceAtMost(count - 1))
    key == Key.DirectionUp && highlighted >= 0 -> SuggestionKeyAction.Highlight(highlighted - 1)
    key == Key.MoveHome && highlighted >= 0 && count > 0 -> SuggestionKeyAction.Highlight(0)
    key == Key.MoveEnd && highlighted >= 0 && count > 0 -> SuggestionKeyAction.Highlight(count - 1)
    (key == Key.Enter || key == Key.NumPadEnter) && highlighted in 0 until count ->
        SuggestionKeyAction.Choose
    else -> null
}

/** Result of [dropdownTextMatch] for a text that names no option. */
internal const val NoMatch = Int.MIN_VALUE

// A list of thousands of products only shows the best matches, typing narrows them down
private const val MAX_SHOWN_OPTIONS = 50

private val MenuMaxHeight = 320.dp

// Below the field while about three suggestions fit there
private val MenuMinHeight = 160.dp

// Material's menu keeps this to the window's edges and moves above the field to keep it
private val MenuWindowMargin = 48.dp

// Material's state layer of a focused element
private const val FOCUS_ALPHA = 0.1f

// Longer than a tap, shorter than a deliberate second tap
private val ReopenDelay = 400.milliseconds
