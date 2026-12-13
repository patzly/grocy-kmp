package com.patrickzedler.grocy.core.design.component

import androidx.compose.ui.window.DialogProperties

/** Full-width dialog that handles window insets itself. */
internal expect fun scrollableAlertDialogProperties(): DialogProperties

/** A dialog over the whole window that handles window insets itself, e.g. a picture viewer. */
fun fullScreenDialogProperties(): DialogProperties = scrollableAlertDialogProperties()
