package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.form_field_required
import com.patrickzedler.grocy.core.resources.form_required_note
import org.jetbrains.compose.resources.stringResource

/**
 * The label of a field, with Material's asterisk when the form needs it ([required]); screen
 * readers say "required" instead of the asterisk, and the form explains it
 * ([RequiredFieldsNote]). A field's label is short and keeps one line ([maxLines]), a longer
 * translation ends in an ellipsis; [accessibleText] is the full name screen readers say where the
 * group around the field gives the short one its meaning, e.g. "Default quantity unit purchase"
 * for "Purchase" in the quantity units.
 */
@Composable
fun FieldLabel(
    text: String,
    required: Boolean = false,
    modifier: Modifier = Modifier,
    accessibleText: String? = null,
    maxLines: Int = 1,
) {
    val spoken = accessibleText ?: text
    if (!required) {
        Text(
            text = text,
            modifier = if (accessibleText != null) {
                modifier.semantics { contentDescription = spoken }
            } else {
                modifier
            },
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
        return
    }
    RequiredFieldEffect()
    val description = requiredDescription(spoken)
    Text(
        text = requiredLabel(text),
        modifier = modifier.semantics { contentDescription = description },
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** What screen readers say for the label of a required field, e.g. "Name, required". */
@Composable
fun requiredDescription(label: String): String =
    stringResource(Res.string.form_field_required, label)

/** The shown label of a required field: the asterisk after it, like Material's guidelines. */
internal fun requiredLabel(label: String): String = "$label $REQUIRED_MARK"

/** Counts a required field shown in the form of [LocalFormFocus] while it is in the composition. */
@Composable
internal fun RequiredFieldEffect() {
    val form = LocalFormFocus.current ?: return
    DisposableEffect(form) {
        form.requiredFieldCount++
        onDispose { form.requiredFieldCount-- }
    }
}

/**
 * Explains the asterisk of required fields, once at the top of a form and only while the form of
 * [LocalFormFocus] shows such a field; [always] for forms without one whose fields are all shown.
 */
@Composable
fun RequiredFieldsNote(modifier: Modifier = Modifier, always: Boolean = false) {
    if (!always && LocalFormFocus.current?.hasRequiredFields != true) return
    Text(
        text = stringResource(Res.string.form_required_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** [RequiredFieldsNote] as the first item of a form's list, while [form] shows a required field. */
fun LazyListScope.requiredFieldsNote(form: FormFocus) {
    if (form.hasRequiredFields) {
        insetItem(key = "required_note") { RequiredFieldsNote(always = true) }
    }
}

private const val REQUIRED_MARK = "*"
