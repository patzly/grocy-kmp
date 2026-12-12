package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable

/** Whether a hardware keyboard is there: plugged into the device, or in front of a browser. */
@Composable
internal expect fun hasHardwareKeyboard(): Boolean
