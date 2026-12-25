package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalWindowInfo
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_save
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.stringResource

/**
 * The form around its text fields, which find it in [LocalFormFocus]: "Done" and Enter submit it,
 * and a submit that finds invalid input takes the focus to the first invalid field.
 *
 * @param onSubmit saves the form; false when invalid input kept it from being sent.
 */
@Stable
class FormFocus(private val onSubmit: () -> Boolean) {

    /** Whether Ctrl+S submits the form, also from its fields. */
    internal var savesOnShortcut = true

    /** The required fields shown now, which [RequiredFieldEffect] counts. */
    internal var requiredFieldCount by mutableIntStateOf(0)

    /** Whether a required field is shown, so the form explains its asterisk. */
    val hasRequiredFields: Boolean
        get() = requiredFieldCount > 0

    /** True from a refused submit until a field with an error took the focus. */
    var isSeekingError by mutableStateOf(false)
        private set

    fun submit() {
        isSeekingError = !onSubmit()
    }

    /** Whether the asking field takes the focus; only the first one with an error gets it. */
    fun claimError(): Boolean {
        val claimed = isSeekingError
        isSeekingError = false
        return claimed
    }

    /** No field of the form has an error to focus. */
    fun stopSeekingError() {
        isSeekingError = false
    }
}

/** The form of the text fields below it, null outside of forms. */
val LocalFormFocus = staticCompositionLocalOf<FormFocus?> { null }

/**
 * A [FormFocus] for [onSubmit]. With [listState] it looks for an invalid field that lies outside
 * of the composed part of a long form: from the top, a page at a time. Ctrl+S submits it too,
 * [saveLabel] naming that in the list of shortcuts; null for forms that save nothing (a login).
 */
@Composable
fun rememberFormFocus(
    listState: LazyListState? = null,
    saveLabel: String? = stringResource(Res.string.action_save),
    onSubmit: () -> Boolean,
): FormFocus {
    val currentOnSubmit by rememberUpdatedState(onSubmit)
    val form = remember { FormFocus { currentOnSubmit() } }
    form.savesOnShortcut = saveLabel != null
    if (saveLabel != null) {
        KeyboardShortcutEffect(ShortcutAction.Save, saveLabel, onAction = form::submit)
    }
    if (listState != null) RequiredNoteInViewEffect(form, listState)
    LaunchedEffect(form, listState) {
        snapshotFlow { form.isSeekingError }.collect { isSeeking ->
            if (!isSeeking) return@collect
            withFrameNanos {}
            if (listState != null && form.isSeekingError) {
                listState.scrollToItem(0)
                withFrameNanos {}
                while (form.isSeekingError && listState.canScrollForward) {
                    val page = listState.layoutInfo.viewportSize.height * SEEK_PAGE
                    listState.animateScrollBy(page)
                    withFrameNanos {}
                }
            }
            form.stopSeekingError()
        }
    }
    return form
}

/**
 * Keeps the note on required fields ([requiredFieldsNote]) in view when it appears above a form
 * at its top: the fields that need it come first, and the list would keep its first item at the
 * top, the note pushed out above it.
 */
@Composable
private fun RequiredNoteInViewEffect(form: FormFocus, listState: LazyListState) {
    LaunchedEffect(form, listState) {
        snapshotFlow { form.hasRequiredFields }.collect { isShown ->
            val index = listState.firstVisibleItemIndex
            if (isShown && showsTopForNote(index, listState.firstVisibleItemScrollOffset)) {
                listState.requestScrollToItem(0)
            }
        }
    }
}

/**
 * Whether a list at [index] and [offset] shows its top when the note appears: before it measured
 * the note or after, with the item the note pushed down at the top.
 */
internal fun showsTopForNote(index: Int, offset: Int): Boolean = index <= 1 && offset == 0

/**
 * Whether the screen around is still moving in. A field focused meanwhile showed its selection
 * and its handles, which Android draws in windows of their own that do not follow the screen's
 * scaling, jumping on every frame of it.
 */
val LocalIsScreenEntering = staticCompositionLocalOf<() -> Boolean> { { false } }

/**
 * Focuses [focusRequester] while [isRequested], once its window has the focus and its screen
 * stands still ([LocalIsScreenEntering]): the keyboard does not open for a window that is still
 * appearing, like a dialog, and a selected number does not flicker. [onFocused] ends the request.
 */
@Composable
fun FocusRequestEffect(
    isRequested: Boolean,
    focusRequester: FocusRequester,
    onFocused: () -> Unit = {},
) {
    if (!isRequested) return
    val windowInfo = LocalWindowInfo.current
    val isScreenEntering = LocalIsScreenEntering.current
    LaunchedEffect(Unit) {
        withTimeoutOrNull(WindowFocusTimeout) {
            snapshotFlow { windowInfo.isWindowFocused }.first { it }
        }
        withTimeoutOrNull(ScreenEnterTimeout) {
            snapshotFlow { isScreenEntering() }.first { !it }
        }
        withFrameNanos {}
        focusRequester.requestFocus()
        onFocused()
    }
}

/** [FocusRequestEffect] for a field of a just opened form: once, not when it scrolls back. */
@Composable
fun AutoFocusEffect(enabled: Boolean, focusRequester: FocusRequester) {
    var isDone by rememberSaveable { mutableStateOf(false) }
    FocusRequestEffect(enabled && !isDone, focusRequester) { isDone = true }
}

/**
 * A key on a hardware keyboard or in the browser, like Grocy's forms: Enter submits, also where
 * the soft keyboard's action only goes on, unless [onEnter] uses it; a multi-line field keeps it
 * for its line breaks, Ctrl or Cmd with Enter submits from there too.
 */
internal fun Modifier.submitOnEnter(
    form: FormFocus?,
    isMultiLine: Boolean,
    onEnter: (() -> Boolean)?,
): Modifier {
    if (form == null) return this
    return onPreviewKeyEvent { event ->
        // Here as well, for forms in dialogs, whose keys never reach the window's shortcuts
        if (form.savesOnShortcut && shortcutActionOf(event) == ShortcutAction.Save) {
            form.submit()
            return@onPreviewKeyEvent true
        }
        if (event.key != Key.Enter && event.key != Key.NumPadEnter) return@onPreviewKeyEvent false
        val withModifier = event.isCtrlPressed || event.isMetaPressed
        if (isMultiLine && !withModifier) return@onPreviewKeyEvent false
        if (event.type == KeyEventType.KeyDown && (withModifier || onEnter?.invoke() != true)) {
            form.submit()
        }
        true
    }
}

private const val SEEK_PAGE = 0.75f

private val WindowFocusTimeout = 500.milliseconds

// Longer than the slow spatial spring of a screen change
private val ScreenEnterTimeout = 1500.milliseconds
