package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable

/** Opens a file of the app, e.g. a manual, in another app. */
interface FileOpener {
    /** Whether files other than PDFs open too; browsers only show PDFs safely. */
    val opensEveryFile: Boolean

    /** Opens [file], a PDF when [isPdf]; false when no app opens it. */
    fun open(file: SavedFile, isPdf: Boolean): Boolean
}

/**
 * Remembers what opens a file in another app: on Android the app the user picks for its type,
 * beside this one while it shares the screen; in browsers a PDF in a new tab.
 */
@Composable
expect fun rememberFileOpener(): FileOpener

/**
 * [name] as name of a file in the cache: no directories, nothing hidden, never empty, so a
 * server's file name cannot write elsewhere.
 */
fun cacheFileNameOf(name: String): String {
    val base = name.substringAfterLast('/').substringAfterLast('\\')
        .filter { it >= ' ' && it !in "<>:\"|?*" }
        .trim()
        .trimStart('.')
    return base.ifEmpty { "file" }.take(MAX_FILE_NAME)
}

private const val MAX_FILE_NAME = 120
