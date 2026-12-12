package com.patrickzedler.grocy.core.ui

import androidx.lifecycle.ViewModel

/** Keeps the file to save while the system's "Save as" is open, also across a new activity. */
internal class PendingFileHolder : ViewModel() {
    private var file: SavedFile? = null

    fun put(file: SavedFile) {
        this.file = file
    }

    /** The waiting file, then nothing until the next [put]. */
    fun take(): SavedFile? = file.also { file = null }
}

/** What to do with the result of "Save as". */
internal sealed interface SaveOutcome<out T> {
    /** Write [file] to [target]. */
    class Write<T>(val target: T, val file: SavedFile) : SaveOutcome<T>

    /** A target but no file: the process ended meanwhile, so saving failed. */
    class Lost<T>(val target: T) : SaveOutcome<T>

    /** The user chose no target. */
    data object Cancelled : SaveOutcome<Nothing>
}

internal fun <T : Any> saveOutcome(target: T?, file: SavedFile?): SaveOutcome<T> = when {
    target == null -> SaveOutcome.Cancelled
    file == null -> SaveOutcome.Lost(target)
    else -> SaveOutcome.Write(target, file)
}
