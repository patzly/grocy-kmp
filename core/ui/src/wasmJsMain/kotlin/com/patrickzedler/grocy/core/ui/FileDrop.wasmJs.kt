@file:OptIn(ExperimentalWasmJsInterop::class, ExperimentalComposeUiApi::class)

package com.patrickzedler.grocy.core.ui

import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.domDataTransferOrNull
import kotlin.io.encoding.Base64

@Composable
actual fun Modifier.fileDropTarget(
    mimeType: String,
    state: DropTargetState,
    onDropped: (PickedFile) -> Unit,
): Modifier {
    val currentOnDropped by rememberUpdatedState(onDropped)
    return browserDropTarget(mimeType, state) { file ->
        val name = fileName(file)
        readFileBase64(file) { base64 -> currentOnDropped(PickedFile(Base64.decode(base64), name)) }
    }
}

@Composable
actual fun Modifier.imageDropTarget(
    state: DropTargetState,
    onDropped: (PickedImage) -> Unit,
): Modifier {
    val currentOnDropped by rememberUpdatedState(onDropped)
    return browserDropTarget("image/*", state) { file ->
        prepareImage(file) { currentOnDropped(it) }
    }
}

/** The files of the browser's `DataTransfer`, which only tells their types before the drop. */
@Composable
private fun Modifier.browserDropTarget(
    mimeType: String,
    state: DropTargetState,
    read: (file: JsAny) -> Unit,
): Modifier {
    val currentRead by rememberUpdatedState(read)
    val target = remember(state) {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) = state.hover(true)

            override fun onExited(event: DragAndDropEvent) = state.hover(false)

            override fun onEnded(event: DragAndDropEvent) = state.hover(false)

            override fun onDrop(event: DragAndDropEvent): Boolean {
                val transfer = event.transferData?.domDataTransferOrNull ?: return false
                val rejection = dropRejectionOf(droppedFileCount(transfer))
                state.dropped(rejection)
                if (rejection == null) droppedFile(transfer)?.let(currentRead)
                return true
            }
        }
    }
    return dragAndDropTarget(
        shouldStartDragAndDrop = { event ->
            val transfer = event.transferData?.domDataTransferOrNull
            transfer != null && acceptsDrop(offeredFileTypes(transfer).split('\n'), mimeType)
        },
        target = target,
    )
}

/** The types of the dragged files, one per line; text and links dragged along are left out. */
@JsFun(
    """(transfer) => Array.from(transfer.items || [])
        .filter((item) => item.kind === 'file')
        .map((item) => item.type)
        .join('\n')""",
)
private external fun offeredFileTypes(transfer: JsAny): String

@JsFun("(transfer) => transfer.files ? transfer.files.length : 0")
private external fun droppedFileCount(transfer: JsAny): Int

@JsFun("(transfer) => (transfer.files && transfer.files[0]) || null")
private external fun droppedFile(transfer: JsAny): JsAny?
