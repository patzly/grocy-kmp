package com.patrickzedler.grocy.core.forms

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.patrickzedler.grocy.core.model.masterdata.Userfield
import com.patrickzedler.grocy.core.model.masterdata.UserfieldType

/**
 * Input of one userfield; [value] is what Grocy stores for it. Files and pictures are chosen
 * where [filesEditable] (forms that save online, through [savingFiles]), else shown only. A value
 * differing from [stored], the server's (by default the [initial] one), is sent.
 */
@Stable
class UserfieldInput(
    val userfield: Userfield,
    private val initial: String?,
    val filesEditable: Boolean = false,
    private val stored: String? = initial,
) {
    val text = TextFieldState(
        if (userfield.type == UserfieldType.LINK_WITH_TITLE) "" else initial.orEmpty(),
    )
    val title = TextFieldState(decodeLinkWithTitle(initial).first)
    val link = TextFieldState(decodeLinkWithTitle(initial).second)
    var checked by mutableStateOf(initial == "1")
    var selectedOption by mutableStateOf(initial?.takeIf { it.isNotBlank() })
    var checklist by mutableStateOf(decodeChecklist(initial))

    /** True while the text of a preset list names none of its options. */
    var isUnmatched by mutableStateOf(false)

    /** The value of a file or picture as it is on the server, until a save changes it. */
    var savedValue by mutableStateOf(initial)
        private set

    /** The file or picture chosen or deleted since, null to keep [savedValue]. */
    var fileChange by mutableStateOf<UserfieldFileChange?>(null)

    /** The file or picture that is shown: the chosen one, none once deleted, else the saved. */
    val file: UserfieldFile?
        get() = when (val change = fileChange) {
            is UserfieldFileChange.Replace -> change.file
            UserfieldFileChange.Delete -> null
            null -> decodeUserfieldFile(savedValue)
        }

    /** After [savingFiles] saved the change: it is what the server has now. */
    internal fun fileSaved() {
        savedValue = value
        fileChange = null
    }

    val value: String?
        get() = when (userfield.type) {
            UserfieldType.CHECKBOX -> if (checked) "1" else "0"
            UserfieldType.PRESET_LIST -> selectedOption
            UserfieldType.PRESET_CHECKLIST -> encodeChecklist(checklist, userfield.options)
            UserfieldType.LINK_WITH_TITLE ->
                encodeLinkWithTitle(title.text.toString(), link.text.toString())
            UserfieldType.NUMBER_INTEGRAL, UserfieldType.NUMBER_DECIMAL,
            UserfieldType.NUMBER_CURRENCY ->
                text.text.toString().takeIf { it.isNotBlank() }
                    ?.let { normalizeUserfieldNumber(userfield.type, it) }
            UserfieldType.FILE, UserfieldType.IMAGE -> when (val change = fileChange) {
                is UserfieldFileChange.Replace -> encodeUserfieldFile(change.file)
                UserfieldFileChange.Delete -> ""
                null -> savedValue
            }
            else -> text.text.toString()
        }

    /** Only touched values are sent, like Grocy sends only changed userfields. */
    val isChanged: Boolean
        get() = if (userfield.type.isEditable) {
            !sameUserfieldValue(value, stored) &&
                !(userfield.type == UserfieldType.CHECKBOX && stored == null && !checked)
        } else {
            fileChange != null
        }
}
