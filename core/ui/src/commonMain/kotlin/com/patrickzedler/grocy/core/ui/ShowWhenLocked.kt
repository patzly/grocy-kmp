package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable

/**
 * Whether the app can show a screen above the lock screen: Android 8.1 and newer, whose
 * `setShowWhenLocked` needs no deprecated window flags; browsers never can.
 */
expect val isShowWhenLockedSupported: Boolean

/**
 * Shows the app above the lock screen while this is shown and [enabled], e.g. the shopping mode,
 * so the list is there after pressing the power button. Leaving the screen brings the lock screen
 * back, so nothing else of the app is reachable without unlocking.
 */
@Composable
expect fun ShowWhenLocked(enabled: Boolean)
