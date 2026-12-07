package com.patrickzedler.grocy.feature.settings.impl.reset

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

/** What resetting did: done, or done with network settings that apply after a restart. */
internal enum class ResetResult { RESET, RESET_RESTART_REQUIRED }

/**
 * "Reset all" of the settings overview: asks first ([isAsking]), then [reset]s the settings of
 * this device. [restartRequired] tells whether the network settings apply only after a restart.
 */
internal class ResetSettingsViewModel(
    private val reset: suspend () -> Unit,
    private val restartRequired: () -> Boolean,
) : ViewModel() {

    var isAsking by mutableStateOf(false)
        private set

    var isResetting by mutableStateOf(false)
        private set

    var result by mutableStateOf<ResetResult?>(null)
        private set

    fun onResetClick() {
        isAsking = true
    }

    fun confirm() {
        if (!isAsking || isResetting) return
        isResetting = true
        viewModelScope.launch {
            try {
                reset()
                result = if (restartRequired()) {
                    ResetResult.RESET_RESTART_REQUIRED
                } else {
                    ResetResult.RESET
                }
            } finally {
                isResetting = false
                isAsking = false
            }
        }
    }

    fun dismiss() {
        if (!isResetting) isAsking = false
    }

    fun onResultShown() {
        result = null
    }
}
