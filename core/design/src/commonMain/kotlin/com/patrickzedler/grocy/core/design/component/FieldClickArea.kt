package com.patrickzedler.grocy.core.design.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp

/**
 * The click of a field that opens something, e.g. a date picker or its choices, as the overlay
 * of a [FormTextField]: hover and press fill the whole field in its [shape], like Material's
 * fields, while the click is taken only before [excludedEnd], where the field's own buttons are.
 * [clickModifier] comes before the click, e.g. its semantics or cursor.
 */
@Composable
fun FieldClickArea(
    shape: Shape,
    excludedEnd: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: Role? = null,
    clickModifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier
            .fillMaxSize()
            // Inside the field's rounded corners, also over its buttons
            .clip(shape)
            .indication(interactionSource, ripple(focusRingShape = shape)),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(end = excludedEnd)
                .then(clickModifier)
                .clickable(
                    interactionSource = interactionSource,
                    // The whole field above draws it
                    indication = null,
                    enabled = enabled,
                    role = role,
                    onClick = onClick,
                ),
        )
    }
}
