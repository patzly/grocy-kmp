package com.patrickzedler.grocy.core.forms

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.patrickzedler.grocy.core.data.settings.ScannerFormsRepository
import com.patrickzedler.grocy.core.model.scanner.ScannerForm

/** The field a form with a scanner wants the focus in. */
enum class FormFocusTarget {
    /** The field that can be typed or scanned: the keyboard is the way to enter it. */
    CODE_FIELD,

    /** The field to fill next, once the code field has its value. */
    NEXT_FIELD,
}

/**
 * The scanner of a form's first field and where the focus goes around it: a form starts with what
 * the user entered with last, the scanner or the keyboard. A scan closes the scanner without
 * changing that, so it opens again for the next object; typing in the field, or the button, does.
 *
 * @param rememberedOpen the user used the scanner in this form last.
 * @param onRememberedChange stores what the user used last.
 * @param hasValue the form opens with its value (a preset product, an edited object), which
 *   needs neither the scanner nor the keyboard in the field.
 * @param opensScanner the form was opened to scan (the stock overview's scan button): it scans
 *   until the user chooses the keyboard, without changing what is remembered, so the form opens
 *   as before the next time. Only the user's own choice there (button, typing) is remembered.
 */
@Stable
class ScannerFieldState(
    rememberedOpen: Boolean = false,
    private val onRememberedChange: (Boolean) -> Unit = {},
    hasValue: Boolean = false,
    opensScanner: Boolean = false,
) {
    private var rememberedOpen = rememberedOpen
    private var opensScanner = opensScanner
    private var isFieldFocused = false

    // What the form starts with, now and after each booking
    private val startsOpen: Boolean
        get() = rememberedOpen || opensScanner

    var isOpen by mutableStateOf(opensScanner || rememberedOpen && !hasValue)
        private set

    /** Where the focus should go, until [onFocusHandled]. */
    var focusTarget by mutableStateOf(
        FormFocusTarget.CODE_FIELD.takeIf { !opensScanner && !rememberedOpen && !hasValue },
    )
        private set

    fun onFocusHandled() {
        focusTarget = null
    }

    fun requestFocus(target: FormFocusTarget) {
        focusTarget = target
    }

    /** The field's button: closing it means typing instead, so the keyboard comes right away. */
    fun toggle() {
        isOpen = !isOpen
        opensScanner = false
        remember(isOpen)
        focusTarget = FormFocusTarget.CODE_FIELD.takeIf { !isOpen }
    }

    /**
     * A code was scanned and used; a page that keeps scanning leaves the scanner open. A code of
     * a hardware scanner, with the camera closed, leaves the camera closed and remembered so.
     */
    fun onScanned(staysOpen: Boolean = false) {
        // Opened to scan, a scan is no choice of the user's
        if (isOpen && !opensScanner) remember(true)
        isOpen = isOpen && staysOpen
    }

    /** A scan that needs the user's answer first closes the scanner, without a next field. */
    fun closeWithoutFocus() {
        isOpen = false
    }

    /**
     * Back closes the camera on the way out of the form: no choice of the keyboard, so nothing is
     * remembered and the keyboard stays closed, and the next back leaves the form.
     */
    fun onBack() {
        isOpen = false
        focusTarget = null
    }

    /** Tapping into the field while scanning means typing instead. */
    fun onFieldFocusChange(isFocused: Boolean) {
        isFieldFocused = isFocused
        if (isFocused && isOpen) {
            isOpen = false
            opensScanner = false
            remember(false)
        }
    }

    /**
     * Option [id] was chosen in the field, not only typed (issue #37): the next field takes over.
     * Chosen with the arrow, without the field having the focus, the keyboard stays closed.
     */
    fun onChosen(id: Int?) {
        if (id != null && isFieldFocused) focusTarget = FormFocusTarget.NEXT_FIELD
    }

    /** The form is empty again for the next object: back to what the user entered with last. */
    fun onFormReset() {
        isOpen = startsOpen
        focusTarget = FormFocusTarget.CODE_FIELD.takeIf { !startsOpen }
    }

    private fun remember(open: Boolean) {
        if (rememberedOpen == open) return
        rememberedOpen = open
        onRememberedChange(open)
    }
}

/**
 * The state of the scanner of [form], which opens as the user left it there last, or scanning
 * this time only ([opensScanner]).
 */
fun ScannerFormsRepository.fieldState(
    form: ScannerForm,
    hasValue: Boolean,
    opensScanner: Boolean = false,
) = ScannerFieldState(
    rememberedOpen = isOpen(form),
    onRememberedChange = { setOpen(form, it) },
    hasValue = hasValue,
    opensScanner = opensScanner,
)
