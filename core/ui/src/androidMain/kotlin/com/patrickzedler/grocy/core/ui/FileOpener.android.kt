package com.patrickzedler.grocy.core.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

@Composable
actual fun rememberFileOpener(): FileOpener {
    val context = LocalContext.current
    val activity = LocalActivity.current
    return remember(context, activity) { AndroidFileOpener(context, activity) }
}

private class AndroidFileOpener(
    private val context: Context,
    private val activity: Activity?,
) : FileOpener {

    override val opensEveryFile = true

    override fun open(file: SavedFile, isPdf: Boolean): Boolean {
        val name = cacheFileNameOf(file.name)
        val uri = openedUri(context, file.bytes, name) ?: return false
        val isPc = context.packageManager.hasSystemFeature(PackageManager.FEATURE_PC)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mimeTypeOf(name, isPdf))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .addFlags(viewIntentFlags(activity?.isInMultiWindowMode == true, isPc))
        // The system's chooser, so the user picks the app like "Open with" on a desktop
        val chooser = Intent.createChooser(intent, null)
            .addFlags(viewIntentFlags(activity?.isInMultiWindowMode == true, isPc))
        return try {
            (activity ?: context).startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}

/** The file's type by its extension, so the viewers of that type are offered. */
private fun mimeTypeOf(name: String, isPdf: Boolean): String {
    if (isPdf) return PDF_TYPE
    val extension = name.substringAfterLast('.', "").lowercase()
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: ANY_TYPE
}

/** Keeps only the latest opened file, so the cache does not fill up with old ones. */
private fun openedUri(context: Context, bytes: ByteArray, name: String): Uri? = try {
    val directory = File(context.cacheDir, OPENED_DIRECTORY)
    directory.deleteRecursively()
    directory.mkdirs()
    val file = File(directory, name)
    file.writeBytes(bytes)
    FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file)
} catch (_: IOException) {
    // No room in the cache
    null
}

// Both are in the manifest and file paths of apps/shared, which declare the provider
private const val OPENED_DIRECTORY = "opened"
private const val AUTHORITY_SUFFIX = ".pictures"
private const val PDF_TYPE = "application/pdf"
private const val ANY_TYPE = "*/*"
