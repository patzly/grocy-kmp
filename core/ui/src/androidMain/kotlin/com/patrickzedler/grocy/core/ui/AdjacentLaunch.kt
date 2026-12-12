package com.patrickzedler.grocy.core.ui

import android.content.Intent

/**
 * The flags of a page or file the app opens in another app: beside the app while it shares the
 * screen (split screen, a free window, a desktop), so both stay side by side, e.g. to copy an API
 * key over; in front of the app otherwise.
 */
fun viewIntentFlags(isInMultiWindowMode: Boolean, isPc: Boolean): Int {
    val adjacent = if (isInMultiWindowMode || isPc) Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT else 0
    return Intent.FLAG_ACTIVITY_NEW_TASK or adjacent
}
