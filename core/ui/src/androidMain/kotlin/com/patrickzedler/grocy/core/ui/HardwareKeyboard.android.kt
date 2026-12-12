package com.patrickzedler.grocy.core.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

// Plugging a keyboard in changes the configuration without recreating the activity
@Composable
internal actual fun hasHardwareKeyboard(): Boolean =
    LocalConfiguration.current.keyboard == Configuration.KEYBOARD_QWERTY
