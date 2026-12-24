package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.form_field_required
import com.patrickzedler.grocy.core.resources.form_required_note
import org.jetbrains.compose.resources.stringResource

/**
 * The label of a field, with Material's asterisk when the form needs it ([required]); screen
 * readers say "required" instead of the asterisk, and the form explains it
 * ([RequiredFieldsNote]).
 */
@Composable
fun FieldLabel(text: String, required: Boolean = false, modifier: Modifier = Modifier) {
    if (!required) {
        Text(text = text, modifier = modifier)
        return
    }
    RequiredFieldEffect()
    val description = requiredDescription(text)
    Text(
        text = requiredLabel(text),
        modifier = modifier.semantics { contentDescription = description },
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
