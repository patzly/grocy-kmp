package com.patrickzedler.grocy.core.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun rememberCameraCapture(onPicked: (PickedImage) -> Unit): CameraCapture? {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnPicked by rememberUpdatedState(onPicked)
    // Android tells "denied for good" only through a missing rationale after a request
    var deniedForGood by rememberSaveable { mutableStateOf(false) }

    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { taken ->
        scope.launch {
            val file = captureFile(context)
            val image = withContext(Dispatchers.IO) {
                try {
                    if (taken && file.length() > 0) {
                        preparedImage(file.readBytes(), "$DEFAULT_PICTURE_NAME.jpg")
                    } else {
                        null
                    }
                } catch (_: IOException) {
                    null
                } finally {
                    // The full-size original stays nowhere on the device
                    file.delete()
                }
            }
            image?.let(currentOnPicked)
        }
    }
    val requestPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            launchCamera(context, takePicture::launch)
        } else {
            deniedForGood = context.findActivity()
                ?.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) == false
        }
    }

    val hasCamera = remember(context) {
        Intent(MediaStore.ACTION_IMAGE_CAPTURE).resolveActivity(context.packageManager) != null
    }
    if (!hasCamera) return null
    return remember(context, takePicture, requestPermission) {
        object : CameraCapture {
            override val isDenied get() = deniedForGood

            override fun capture() {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    launchCamera(context, takePicture::launch)
                } else {
                    requestPermission.launch(Manifest.permission.CAMERA)
                }
            }

            override fun openSettings() {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                // Asked again when the user comes back and taps
                deniedForGood = false
            }
        }
    }
}

private fun launchCamera(context: Context, launch: (Uri) -> Unit) {
    try {
        launch(captureUri(context))
    } catch (_: ActivityNotFoundException) {
        // The camera app was removed since the dialog opened
    } catch (_: IOException) {
        // No room for the picture in the cache
    }
}

/** Where the camera app writes the picture; the same file, so a restarted app still finds it. */
private fun captureFile(context: Context) =
    File(File(context.cacheDir, CAPTURE_DIRECTORY), "camera.jpg")

private fun captureUri(context: Context): Uri {
    val file = captureFile(context)
    file.parentFile?.mkdirs()
    if (!file.exists() && !file.createNewFile()) throw IOException("No capture file")
    return FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", file)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

// Both are in the manifest of apps/shared, which declares the provider
private const val CAPTURE_DIRECTORY = "pictures"
private const val AUTHORITY_SUFFIX = ".pictures"
