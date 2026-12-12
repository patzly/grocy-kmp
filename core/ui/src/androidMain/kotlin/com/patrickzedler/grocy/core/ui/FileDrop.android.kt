package com.patrickzedler.grocy.core.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun Modifier.fileDropTarget(
    mimeType: String,
    state: DropTargetState,
    onDropped: (PickedFile) -> Unit,
): Modifier = uriDropTarget(mimeType, state, ::readFile, onDropped)

@Composable
actual fun Modifier.imageDropTarget(
    state: DropTargetState,
    onDropped: (PickedImage) -> Unit,
): Modifier = uriDropTarget(IMAGES, state, ::readImage, onDropped)

/**
 * Reads the one content URI of a drop with [read] on the IO dispatcher, with the permission
 * the dragging app grants for the drop, which is given back afterwards.
 */
@Composable
private fun <T : Any> Modifier.uriDropTarget(
    mimeType: String,
    state: DropTargetState,
    read: (Context, Uri) -> T?,
    onDropped: (T) -> Unit,
): Modifier {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val currentOnDropped by rememberUpdatedState(onDropped)
    val target = remember(state, activity, read) {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) = state.hover(true)

            override fun onExited(event: DragAndDropEvent) = state.hover(false)

            override fun onEnded(event: DragAndDropEvent) = state.hover(false)

            override fun onDrop(event: DragAndDropEvent): Boolean {
                val dragEvent = event.toAndroidDragEvent()
                val clip = dragEvent.clipData
                val rejection = dropRejectionOf(clip?.itemCount ?: 0)
                val uri = clip?.takeIf { rejection == null }?.getItemAt(0)?.uri
                if (uri == null) {
                    state.dropped(rejection ?: DropRejection.Unreadable)
                    return true
                }
                // Must be asked for during the drop, before the URI is read
                val permissions = activity?.requestDragAndDropPermissions(dragEvent)
                state.dropped(null)
                scope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) { read(context, uri) }
                        if (result != null) {
                            currentOnDropped(result)
                        } else {
                            state.dropped(DropRejection.Unreadable)
                        }
                    } finally {
                        permissions?.release()
                    }
                }
                return true
            }
        }
    }
    return dragAndDropTarget(
        shouldStartDragAndDrop = { event -> acceptsDrop(event.mimeTypes().toList(), mimeType) },
        target = target,
    )
}

private const val IMAGES = "image/*"
