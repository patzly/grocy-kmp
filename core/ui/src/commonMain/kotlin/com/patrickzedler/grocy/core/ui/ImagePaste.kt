package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/** Why pasting brought no picture. */
enum class PasteProblem {
    /** The clipboard holds no picture. */
    NO_PICTURE,

    /** The browser or the user did not allow reading the clipboard. */
    BLOCKED,
}

/** Takes a picture from the clipboard, see [rememberImagePaste]. */
@Stable
interface ImagePaste {
    /** False in browsers that let pages read the clipboard only through their own paste command. */
    val canPaste: Boolean

    /** What went wrong with the last [paste], null once a picture was pasted. */
    val problem: PasteProblem?

    /** Reads the clipboard, only ever on the user's tap. */
    fun paste()
}

/**
 * Remembers how to take a picture copied in another app, prepared like one of
 * [rememberImagePicker]. In browsers their own paste command (Ctrl+V) brings it too while this is
 * shown. The clipboard is never read before the user asks for it.
 */
@Composable
expect fun rememberImagePaste(onPicked: (PickedImage) -> Unit): ImagePaste

/** The index of the first picture among the [mimeTypes] of the clipboard's items, null if none. */
internal fun pictureIndexOf(mimeTypes: List<String?>): Int? =
    mimeTypes.indexOfFirst { it?.startsWith("image/") == true }.takeIf { it >= 0 }
