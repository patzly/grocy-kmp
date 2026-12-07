package com.patrickzedler.grocy.core.ui

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

@get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.O_MR1)
actual val isShowWhenLockedSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1

@Composable
actual fun ShowWhenLocked(enabled: Boolean) {
    val activity = LocalActivity.current
    DisposableEffect(activity, enabled) {
        if (!enabled || activity == null || !isShowWhenLockedSupported) {
            return@DisposableEffect onDispose {}
        }
        activity.setShowWhenLocked(true)
        onDispose { activity.setShowWhenLocked(false) }
    }
}
