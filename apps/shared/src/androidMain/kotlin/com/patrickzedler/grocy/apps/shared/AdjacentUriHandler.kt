package com.patrickzedler.grocy.apps.shared

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.ui.platform.UriHandler
import androidx.core.net.toUri
import com.patrickzedler.grocy.core.ui.viewIntentFlags

/**
 * Compose's [UriHandler] of the window that opens links beside the app while it shares the
 * screen ([viewIntentFlags]); like Compose's own it throws [IllegalArgumentException] when no
 * app opens the link (`tryOpenUri`).
 */
internal class AdjacentUriHandler(
    private val activity: Activity,
    private val isPc: Boolean,
) : UriHandler {

    override fun openUri(uri: String) {
        val intent = Intent(Intent.ACTION_VIEW, uri.toUri())
            .addFlags(viewIntentFlags(activity.isInMultiWindowMode, isPc))
        try {
            activity.startActivity(intent)
        } catch (error: ActivityNotFoundException) {
            throw IllegalArgumentException("No app opens the link", error)
        }
    }
}
