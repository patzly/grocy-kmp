package com.patrickzedler.grocy.core.forms

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import com.patrickzedler.grocy.core.design.component.DropdownOption

/**
 * Lets the keyboard's action of one field ([TextItem]'s `keyboardPass`) go past fields that need
 * no input, like a unit already chosen ([DropdownItem]'s `keyboardPass`). Only that action passes
 * them: Tab and taps still reach them (`docs/focus.md`).
 */
@Stable
class KeyboardPass {
    /** True while the keyboard's action moves the focus, only then the passed fields refuse it. */
    var isPassing: Boolean = false
        private set

    /** Runs [move] with the passed fields refusing the focus. */
    fun pass(move: () -> Unit) {
        isPassing = true
        try {
            move()
        } finally {
            isPassing = false
        }
    }
}

@Composable
fun rememberKeyboardPass(): KeyboardPass = remember { KeyboardPass() }

/** Whether a choice needs no input: it names one of its [options] and shows no error. */
internal fun isChoiceMade(
    selectedId: Int?,
    options: List<DropdownOption>,
    isUnmatched: Boolean,
    hasError: Boolean,
): Boolean = selectedId != null && !isUnmatched && !hasError && options.any { it.id == selectedId }

/** The field refuses the focus while [pass] passes it, if it is [passed]. */
internal fun Modifier.passedBy(pass: KeyboardPass?, passed: Boolean): Modifier =
    if (pass == null || !passed) {
        this
    } else {
        // Read when the focus moves, so the flag counts without a recomposition
        focusProperties { if (pass.isPassing) canFocus = false }
    }
