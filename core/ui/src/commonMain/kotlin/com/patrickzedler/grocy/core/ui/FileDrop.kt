package com.patrickzedler.grocy.core.ui

import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.drop_only_one
import com.patrickzedler.grocy.core.resources.drop_unreadable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Why a file dropped on a [fileDropTarget] or [imageDropTarget] was not taken. */
enum class DropRejection {
    /** Several files, where an object has exactly one picture or manual. */
    TooMany,

    /** The file could not be read. */
    Unreadable,
}

/**
 * Whether a file is dragged over a drop target, to highlight it ([dropHighlight]) and say what
 * dropping does, and why the last drop was refused, until the next one.
 */
@Stable
class DropTargetState {
    var isHovered by mutableStateOf(false)
        internal set

    var rejection by mutableStateOf<DropRejection?>(null)
        internal set
}

@Composable
fun rememberDropTargetState(): DropTargetState = remember { DropTargetState() }

/**
 * What the target says now: [hint] (e.g. "Drop to set the picture") while a file is above it,
 * why the last drop was refused after it, null otherwise.
 */
@Composable
fun DropTargetState.message(hint: StringResource): String? = when {
    isHovered -> stringResource(hint)
    else -> rejection?.let { stringResource(it.text) }
}

private val DropRejection.text: StringResource
    get() = when (this) {
        DropRejection.TooMany -> Res.string.drop_only_one
        DropRejection.Unreadable -> Res.string.drop_unreadable
    }

/** The primary outline of a drop target while a file is dragged over it. */
@Composable
fun Modifier.dropHighlight(state: DropTargetState, shape: Shape): Modifier =
    if (state.isHovered) {
        border(DropOutlineWidth, MaterialTheme.colorScheme.primary, shape)
    } else {
        this
    }

private val DropOutlineWidth = 3.dp

/**
 * Takes one file of [mimeType] (a star as subtype takes every one of the type) dragged onto the
 * element from another app or the browser, with mouse, touch or stylus; [state] follows the drag.
 */
@Composable
expect fun Modifier.fileDropTarget(
    mimeType: String,
    state: DropTargetState,
    onDropped: (PickedFile) -> Unit,
): Modifier

/**
 * Takes one picture dragged onto the element, prepared like a chosen one
 * ([rememberImagePicker]): upright, scaled down, without its metadata.
 */
@Composable
expect fun Modifier.imageDropTarget(
    state: DropTargetState,
    onDropped: (PickedImage) -> Unit,
): Modifier

/**
 * Whether a drag offering [offered] MIME types has one [accepted] takes: a star as subtype takes
 * every one of the type, stars for both everything; case and parameters (`; charset=utf-8`) do
 * not matter.
 */
internal fun acceptsDrop(offered: List<String>, accepted: String): Boolean {
    val (type, subtype) = mimeParts(accepted) ?: return false
    return offered.any { mime ->
        val (offeredType, offeredSubtype) = mimeParts(mime) ?: return@any false
        (type == "*" || type == offeredType) && (subtype == "*" || subtype == offeredSubtype)
    }
}

private fun mimeParts(mime: String): Pair<String, String>? {
    val parts = mime.substringBefore(';').trim().lowercase().split('/')
    if (parts.size != 2 || parts.any { it.isEmpty() }) return null
    return parts[0] to parts[1]
}

/** What a drop of [count] files leads to: null to read the one, otherwise why it is refused. */
internal fun dropRejectionOf(count: Int): DropRejection? = when {
    count == 1 -> null
    count > 1 -> DropRejection.TooMany
    else -> DropRejection.Unreadable
}

/** A drag entered or left the target. */
internal fun DropTargetState.hover(isHovered: Boolean) {
    this.isHovered = isHovered
    if (isHovered) rejection = null
}

/** A drop ended, taken ([rejection] null) or refused. */
internal fun DropTargetState.dropped(rejection: DropRejection?) {
    isHovered = false
    this.rejection = rejection
}
