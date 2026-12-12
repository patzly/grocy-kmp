package com.patrickzedler.grocy.apps.shared

import android.content.ContentResolver
import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Build
import androidx.lifecycle.ViewModel
import com.patrickzedler.grocy.core.model.notifications.NotificationKind
import com.patrickzedler.grocy.feature.recipes.api.RecipeFormRoute

/** The [WindowRequests] of one window, kept across a recreation of its activity. */
internal class WindowRequestsViewModel : ViewModel() {
    val requests = WindowRequests()
}

/**
 * A task of its own beside the current window: `singleInstancePerTask` (API 31) lets the
 * activity be the root of another task only with [Intent.FLAG_ACTIVITY_MULTIPLE_TASK].
 */
internal fun newWindowIntentFlags(): Int = Intent.FLAG_ACTIVITY_NEW_TASK or
    Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT

/**
 * Whether the app offers to open pages in a new window: from Android 12 on, where the device
 * shows windows side by side or as free windows (desktop) or the screen is a tablet's.
 */
internal fun offersNewWindows(
    sdkInt: Int,
    isInMultiWindowMode: Boolean,
    isPc: Boolean,
    smallestScreenWidthDp: Int,
): Boolean = sdkInt >= Build.VERSION_CODES.S &&
    (isInMultiWindowMode || isPc || smallestScreenWidthDp >= TABLET_SMALLEST_WIDTH_DP)

private const val TABLET_SMALLEST_WIDTH_DP = 600

/**
 * Asks this window to show the page an intent opens: of a widget ([widgetLink]), a `grocy://`
 * link of an NFC tag, QR code or another app, Android's app info, a recipe page shared from a
 * browser ([sharedText]) or a notification ([notification]).
 */
internal fun WindowRequests.openPageOf(
    action: String?,
    dataString: String?,
    categories: Set<String>?,
    widgetLink: String?,
    sharedText: String?,
    notification: NotificationKind?,
) {
    widgetLink?.let(::openWidgetLink)
    // grocy:// links only open a page
    if (action == Intent.ACTION_VIEW || action == NfcAdapter.ACTION_NDEF_DISCOVERED) {
        dataString?.let(::openDeepLink)
    }
    systemSettingsRouteOf(action, categories)?.let(::openRoute)
    // A recipe page shared from a browser or recipe app becomes a new recipe
    if (action == Intent.ACTION_SEND) {
        sharedRecipeLinkOf(sharedText)?.let { openRoute(RecipeFormRoute(importUrl = it)) }
    }
    notification?.let(::openNotification)
}

/**
 * Whether an intent hands over a file to open, a settings backup by the manifest's filter: only
 * a content URI, which comes with read permission; `grocy://` links open a page instead.
 */
internal fun opensFile(action: String?, scheme: String?): Boolean =
    action == Intent.ACTION_VIEW && scheme == ContentResolver.SCHEME_CONTENT
