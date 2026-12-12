package com.patrickzedler.grocy.core.forms

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/**
 * Back (gesture, button, Esc of a hardware keyboard, the browser's back) closes the open camera
 * of a scanner field first, like its button, instead of leaving the form. Placed next to the
 * scanner, so it only exists while the camera is open and comes before the form's own handler.
 */
@Composable
fun ScannerBackHandler(onClose: () -> Unit) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = onClose,
    )
}
