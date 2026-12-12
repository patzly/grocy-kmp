package com.patrickzedler.grocy.core.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun rememberImagePicker(onPicked: (PickedImage) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                withContext(Dispatchers.IO) { readImage(context, uri) }?.let(currentOnPicked)
            }
        }
    }
    return remember(launcher) {
        {
            launcher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
    }
}

/**
 * Decodes [bytes], turns them upright after their EXIF orientation, scales them down and encodes
 * them again, which also drops the location in their metadata. Pictures Android cannot decode
 * and GIFs stay as they are.
 */
internal fun preparedImage(bytes: ByteArray, fileName: String): PickedImage {
    if (isGif(bytes)) return PickedImage(bytes, fileName)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return PickedImage(bytes, fileName)
    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight)
    }
    val decoded = try {
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    } catch (_: OutOfMemoryError) {
        null
    } ?: return PickedImage(bytes, fileName)
    val upright = uprightScaled(decoded, pictureOrientationOf(exifOrientation(bytes)))
    val png = upright.hasAlpha()
    val out = ByteArrayOutputStream()
    upright.compress(
        if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,
        PICTURE_QUALITY,
        out,
    )
    if (upright !== decoded) upright.recycle()
    decoded.recycle()
    return PickedImage(out.toByteArray(), preparedFileName(fileName, if (png) "png" else "jpg"))
}

private fun exifOrientation(bytes: ByteArray): Int = try {
    ExifInterface(ByteArrayInputStream(bytes))
        .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
} catch (_: IOException) {
    ExifInterface.ORIENTATION_NORMAL
}

private fun uprightScaled(bitmap: Bitmap, orientation: PictureOrientation): Bitmap {
    val target = scaledSize(bitmap.width, bitmap.height)
    val matrix = Matrix().apply {
        setScale(
            target.width.toFloat() / bitmap.width,
            target.height.toFloat() / bitmap.height,
        )
        postRotate(orientation.rotationDegrees.toFloat())
        if (orientation.mirrored) postScale(-1f, 1f)
    }
    return if (matrix.isIdentity) {
        bitmap
    } else {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

internal fun readImage(context: Context, uri: Uri): PickedImage? = try {
    val resolver = context.contentResolver
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    bytes?.let { preparedImage(it, name ?: "$DEFAULT_PICTURE_NAME.jpg") }
} catch (_: IOException) {
    null
} catch (_: SecurityException) {
    null
}
