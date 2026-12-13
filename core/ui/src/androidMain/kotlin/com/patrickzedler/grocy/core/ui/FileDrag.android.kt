package com.patrickzedler.grocy.core.ui

import android.content.ClipData
import android.content.Context
import android.net.Uri
import android.view.View
import androidx.compose.foundation.draganddrop.dragAndDropSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropTransferData
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
actual fun Modifier.fileDragSource(bytes: ByteArray?, fileName: String): Modifier {
    val context = LocalContext.current
    var uri by remember { mutableStateOf<Uri?>(null) }
    // Written ahead, so the drag starts at once and nothing is written on the main thread
    LaunchedEffect(bytes, fileName) {
        uri = null
        if (bytes != null) uri = withContext(Dispatchers.IO) { sharedUri(context, bytes, fileName) }
    }
    val current = uri ?: return this
    return dragAndDropSource { _ ->
        DragAndDropTransferData(
            clipData = ClipData.newUri(context.contentResolver, fileName, current),
            flags = View.DRAG_FLAG_GLOBAL or View.DRAG_FLAG_GLOBAL_URI_READ,
        )
    }
}

actual fun Modifier.textDragSource(text: String): Modifier = dragAndDropSource { _ ->
    DragAndDropTransferData(
        clipData = ClipData.newPlainText(text, text),
        flags = View.DRAG_FLAG_GLOBAL,
    )
}

/** Keeps only the latest dragged file, so the cache does not fill up with old ones. */
private fun sharedUri(context: Context, bytes: ByteArray, fileName: String): Uri? = try {
    val directory = File(context.cacheDir, SHARED_DIRECTORY)
    directory.deleteRecursively()
    directory.mkdirs()
    val file = File(directory, dragFileName(fileName))
    file.writeBytes(bytes)
    FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file)
} catch (_: IOException) {
    // No room in the cache; the picture just cannot be dragged
    null
}

// Both are in the manifest and file paths of apps/shared, which declare the provider
private const val SHARED_DIRECTORY = "shared"
private const val AUTHORITY_SUFFIX = ".pictures"
