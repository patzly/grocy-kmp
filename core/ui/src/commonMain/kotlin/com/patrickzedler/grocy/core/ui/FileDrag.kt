package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Lets the user drag [bytes] as the file [fileName] out of the element into another app, e.g. a
 * product's picture into a chat, with a long press on touch or right away with a mouse. Nothing
 * while [bytes] is null, and nothing in browsers, which take no files out of a canvas.
 */
@Composable
expect fun Modifier.fileDragSource(bytes: ByteArray?, fileName: String): Modifier

/**
 * The name of a dragged file: [fileName] without folders and characters file systems refuse, or
 * [fallback] when nothing is left.
 */
internal fun dragFileName(fileName: String, fallback: String = DEFAULT_DRAG_FILE_NAME): String {
    val name = fileName
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .filterNot { it in REFUSED_CHARACTERS || it.code < ' '.code }
        .trim()
        .trimStart('.')
    return name.ifEmpty { fallback }
}

private const val REFUSED_CHARACTERS = ":*?\"<>|"
private const val DEFAULT_DRAG_FILE_NAME = "picture.jpg"

/**
 * Lets the user drag [text] out of the element into another app or a field, e.g. a shopping
 * list item into a note, with a long press on touch or right away with a mouse. Nothing in
 * browsers, which take nothing out of a canvas.
 */
expect fun Modifier.textDragSource(text: String): Modifier
