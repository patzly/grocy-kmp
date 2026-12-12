package com.patrickzedler.grocy.core.design.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue

/**
 * What a [SearchableDropdownField] knows about its text besides the text itself. It is saved
 * with the text, so typed text naming no option survives rotating, folding or a new window size
 * instead of being replaced by the choice's label.
 */
internal class DropdownTextState(
    writtenText: String,
    reportedId: Int?,
    isTyped: Boolean = false,
    submittedText: String? = null,
) {
    /** Text the field wrote itself, so it is not taken as typing. */
    var writtenText by mutableStateOf(writtenText)

    /** True from typing until the text is replaced by a choice. */
    var isTyped by mutableStateOf(isTyped)

    /** The choice the field reported last; other changes come from outside (e.g. a scan). */
    var reportedId by mutableStateOf(reportedId)

    /** Text handed to `onSubmitText` already, so losing the focus to its answer asks no more. */
    var submittedText by mutableStateOf(submittedText)

    /**
     * The label to write after the choice or its label changed: a choice from outside, or the
     * options arriving, replace text the user did not type. Null keeps the typed text.
     */
    fun onSelection(selectedId: Int?, selectedLabel: String): String? {
        if (selectedId == reportedId && isTyped) return null
        reportedId = selectedId
        return selectedLabel
    }

    companion object {
        val Saver: Saver<DropdownTextState, Any> = listSaver(
            save = { listOf(it.writtenText, it.reportedId, it.isTyped, it.submittedText) },
            restore = {
                DropdownTextState(
                    writtenText = it[0] as String,
                    reportedId = it[1] as Int?,
                    isTyped = it[2] as Boolean,
                    submittedText = it[3] as String?,
                )
            },
        )
    }
}
