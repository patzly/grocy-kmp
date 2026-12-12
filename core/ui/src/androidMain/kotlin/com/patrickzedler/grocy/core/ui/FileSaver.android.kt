package com.patrickzedler.grocy.core.ui

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.currentCompositeKeyHashCode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun rememberFileSaver(
    mimeType: String,
    onSaved: (success: Boolean) -> Unit,
): (SavedFile) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnSaved by rememberUpdatedState(onSaved)
    // The file waits outside the activity while the system asks where to save it, so turning
    // the device meanwhile still saves it; one holder per saver of the screen
    val pending = viewModel(key = "file saver ${currentCompositeKeyHashCode}") {
        PendingFileHolder()
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(mimeType),
    ) { uri ->
        when (val outcome = saveOutcome(uri, pending.take())) {
            is SaveOutcome.Write -> scope.launch {
                val written = withContext(Dispatchers.IO) {
                    write(context, outcome.target, outcome.file.bytes)
                }
                currentOnSaved(written)
            }
            is SaveOutcome.Lost -> scope.launch {
                withContext(Dispatchers.IO) { delete(context, outcome.target) }
                currentOnSaved(false)
            }
            SaveOutcome.Cancelled -> Unit
        }
    }
    return remember(launcher) {
        { file ->
            pending.put(file)
            launcher.launch(file.name)
        }
    }
}

private fun write(context: Context, uri: Uri, bytes: ByteArray): Boolean = try {
    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } != null
} catch (_: IOException) {
    false
} catch (_: SecurityException) {
    false
}

// The system created the file already; without its bytes it would stay empty
private fun delete(context: Context, uri: Uri) {
    try {
        DocumentsContract.deleteDocument(context.contentResolver, uri)
    } catch (_: FileNotFoundException) {
        // Gone already
    } catch (_: SecurityException) {
        // Not ours to delete, the user sees the failure
    }
}
