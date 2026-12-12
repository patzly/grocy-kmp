package com.patrickzedler.grocy.feature.settings.impl.backup

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.settings.BackupContent
import com.patrickzedler.grocy.core.data.settings.SettingsBackup
import com.patrickzedler.grocy.core.model.text.isoDateOf
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import kotlinx.coroutines.launch

/** What the page tells after saving or restoring. */
internal enum class BackupMessage { SAVED, SAVE_FAILED, RESTORED, INVALID, FROM_NEWER_VERSION }

/** A backup file to write: its suggested [name] and its [text]. */
internal class BackupFile(val name: String, val text: String)

/**
 * Saves the device's settings to a file and restores them from one. A read file waits as
 * [pendingRestore] until the user confirms that it replaces the settings. [restartRequired]
 * tells whether restored network settings apply only after a restart.
 */
internal class BackupSettingsViewModel(
    private val backup: SettingsBackup,
    private val restartRequired: () -> Boolean,
    /** A backup another app opened with this one, asked about at once like a chosen one. */
    openedFile: ByteArray? = null,
    private val today: () -> Long = ::todayEpochDay,
) : ViewModel() {

    var pendingRestore by mutableStateOf<BackupContent.Settings?>(null)
        private set

    var isRestoring by mutableStateOf(false)
        private set

    /** Whether restored network settings wait for a restart. */
    var isRestartOffered by mutableStateOf(false)
        private set

    var message by mutableStateOf<BackupMessage?>(null)
        private set

    init {
        openedFile?.let(::onPicked)
    }

    /** The file of the current settings, named after today. */
    suspend fun backupFile(): BackupFile =
        BackupFile(
            name = "grocy-settings-${isoDateOf(today())}.${SettingsBackup.EXTENSION}",
            text = backup.export(),
        )

    fun onSaved(success: Boolean) {
        message = if (success) BackupMessage.SAVED else BackupMessage.SAVE_FAILED
    }

    /** A file the user chose to restore; asks first, unless it is no backup. */
    fun onPicked(bytes: ByteArray) {
        when (val content = backup.read(bytes.decodeToString())) {
            is BackupContent.Settings -> pendingRestore = content
            BackupContent.Invalid -> message = BackupMessage.INVALID
            BackupContent.FromNewerVersion -> message = BackupMessage.FROM_NEWER_VERSION
        }
    }

    fun confirmRestore() {
        val content = pendingRestore ?: return
        if (isRestoring) return
        isRestoring = true
        viewModelScope.launch {
            try {
                backup.restore(content)
                isRestartOffered = restartRequired()
                message = BackupMessage.RESTORED
            } finally {
                isRestoring = false
                pendingRestore = null
            }
        }
    }

    fun dismissRestore() {
        if (!isRestoring) pendingRestore = null
    }

    fun onMessageShown() {
        message = null
    }
}
