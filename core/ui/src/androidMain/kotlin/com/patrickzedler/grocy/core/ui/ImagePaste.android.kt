package com.patrickzedler.grocy.core.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun rememberImagePaste(onPicked: (PickedImage) -> Unit): ImagePaste {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember(context, scope) {
        object : ImagePaste {
            override val canPaste = true

            override var problem by mutableStateOf<PasteProblem?>(null)
                private set

            override fun paste() {
                scope.launch {
                    val image = withContext(Dispatchers.IO) { clipboardImage(context) }
                    problem = if (image == null) PasteProblem.NO_PICTURE else null
                    image?.let(currentOnPicked)
                }
            }
        }
    }
}

/** The clipboard's first picture; other apps put it there as a content URI we may read. */
private fun clipboardImage(context: Context): PickedImage? {
    val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip ?: return null
    val uris = (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
    val types = uris.map { uri ->
        try {
            context.contentResolver.getType(uri)
        } catch (_: SecurityException) {
            null
        }
    }
    return pictureIndexOf(types)?.let { readImage(context, uris[it]) }
}
