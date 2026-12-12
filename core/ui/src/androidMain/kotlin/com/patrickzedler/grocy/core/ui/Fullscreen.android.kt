package com.patrickzedler.grocy.core.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

@Composable
actual fun rememberFullscreenController(): FullscreenController {
    val context = LocalContext.current
    return remember(context) { AndroidFullscreen(context.findActivity()) }
}

private class AndroidFullscreen(private val activity: Activity?) : FullscreenController {
    override fun enter() {
        val activity = activity ?: return
        if (requestsFullscreenMode(Build.VERSION.SDK_INT, activity.isInMultiWindowMode)) {
            activity.requestFullscreenMode(Activity.FULLSCREEN_MODE_REQUEST_ENTER, null)
        }
        insetsController(activity).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun exit() {
        val activity = activity ?: return
        insetsController(activity).show(WindowInsetsCompat.Type.systemBars())
        // Android only restores a window it took to full screen itself
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activity.requestFullscreenMode(Activity.FULLSCREEN_MODE_REQUEST_EXIT, null)
        }
    }

    private fun insetsController(activity: Activity) =
        WindowCompat.getInsetsController(activity.window, activity.window.decorView)
}

/**
 * Whether a window should ask to fill the display: from Android 14, and only from split screen
 * or a desktop window, a window that fills it already just hides the bars.
 */
internal fun requestsFullscreenMode(sdk: Int, isInMultiWindowMode: Boolean): Boolean =
    sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && isInMultiWindowMode

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
