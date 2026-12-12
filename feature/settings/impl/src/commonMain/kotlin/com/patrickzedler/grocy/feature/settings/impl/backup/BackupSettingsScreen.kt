package com.patrickzedler.grocy.feature.settings.impl.backup

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.patrickzedler.grocy.core.data.log.LogSource
import com.patrickzedler.grocy.core.data.settings.SettingsBackup
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.design.component.showNewestSnackbar
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_cancel
import com.patrickzedler.grocy.core.resources.action_restore
import com.patrickzedler.grocy.core.resources.drop_backup_here
import com.patrickzedler.grocy.core.resources.ic_rounded_save
import com.patrickzedler.grocy.core.resources.ic_rounded_settings_backup_restore
import com.patrickzedler.grocy.core.resources.settings_backup
import com.patrickzedler.grocy.core.resources.settings_backup_from_newer_version
import com.patrickzedler.grocy.core.resources.settings_backup_invalid
import com.patrickzedler.grocy.core.resources.settings_backup_restore
import com.patrickzedler.grocy.core.resources.settings_backup_restore_description
import com.patrickzedler.grocy.core.resources.settings_backup_restore_message
import com.patrickzedler.grocy.core.resources.settings_backup_restore_title
import com.patrickzedler.grocy.core.resources.settings_backup_restored
import com.patrickzedler.grocy.core.resources.settings_backup_save
import com.patrickzedler.grocy.core.resources.settings_backup_save_description
import com.patrickzedler.grocy.core.resources.settings_backup_save_failed
import com.patrickzedler.grocy.core.resources.settings_backup_saved
import com.patrickzedler.grocy.core.ui.PickedFile
import com.patrickzedler.grocy.core.ui.SavedFile
import com.patrickzedler.grocy.core.ui.dropHighlight
import com.patrickzedler.grocy.core.ui.fileDropTarget
import com.patrickzedler.grocy.core.ui.message
import com.patrickzedler.grocy.core.ui.rememberDropTargetState
import com.patrickzedler.grocy.core.ui.rememberFilePicker
import com.patrickzedler.grocy.core.ui.rememberFileSaver
import com.patrickzedler.grocy.feature.settings.impl.QuestionDialog
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuActions
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuViewModel
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffold
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffoldContent
import com.patrickzedler.grocy.feature.settings.impl.network.RestartItem
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Saves the settings of the device to a file, where the user chooses, and restores them from
 * one after asking. Restored network settings that need a restart offer it below.
 */
@Composable
internal fun BackupSettingsScreen(
    viewModel: BackupSettingsViewModel,
    menuViewModel: SettingsMenuViewModel,
    menuActions: SettingsMenuActions,
    onBackClick: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val save = rememberFileSaver(mimeType = SettingsBackup.MIME_TYPE, onSaved = viewModel::onSaved)
    val onPicked = { file: PickedFile -> viewModel.onPicked(file.bytes) }
    val pick = rememberFilePicker(
        mimeType = SettingsBackup.MIME_TYPE,
        extension = SettingsBackup.EXTENSION,
        onPicked = onPicked,
    )
    val dropState = rememberDropTargetState()
    val dropMessage = dropState.message(Res.string.drop_backup_here)
    // A backup file dragged from the desktop or another app asks like a chosen one
    val restoreModifier = Modifier
        .dropHighlight(dropState, SegmentedListDefaults.contentShape(index = 1, count = 2))
        // Any file: systems and browsers do not know the backup's type; its content tells
        .fileDropTarget(ANY_FILE, dropState, onPicked)

    viewModel.pendingRestore?.let {
        QuestionDialog(
            title = stringResource(Res.string.settings_backup_restore_title),
            message = stringResource(Res.string.settings_backup_restore_message),
            confirmText = stringResource(Res.string.action_restore),
            dismissText = stringResource(Res.string.action_cancel),
            onConfirm = viewModel::confirmRestore,
            onDismiss = viewModel::dismissRestore,
            isConfirming = viewModel.isRestoring,
        )
    }

    val message = viewModel.message
    LaunchedEffect(message) {
        if (message != null) {
            // Cleared afterwards, a new key would cancel the snackbar while it shows
            snackbarHostState.showNewestSnackbar(getString(message.text))
            viewModel.onMessageShown()
        }
    }

    SettingsScaffold(
        title = stringResource(Res.string.settings_backup),
        menuViewModel = menuViewModel,
        menuActions = menuActions,
        onBackClick = onBackClick,
        modifier = modifier,
        pane = pane,
        snackbarHostState = snackbarHostState,
    ) {
        backupSettings(
            isRestartOffered = viewModel.isRestartOffered,
            onSaveClick = {
                scope.launch {
                    val file = viewModel.backupFile()
                    save(SavedFile(file.name, file.text.encodeToByteArray()))
                }
            },
            onRestoreClick = pick,
            onRestartClick = onRestart,
            restoreModifier = restoreModifier,
            restoreMessage = dropMessage,
        )
    }
}

private val BackupMessage.text: StringResource
    get() = when (this) {
        BackupMessage.SAVED -> Res.string.settings_backup_saved
        BackupMessage.SAVE_FAILED -> Res.string.settings_backup_save_failed
        BackupMessage.RESTORED -> Res.string.settings_backup_restored
        BackupMessage.INVALID -> Res.string.settings_backup_invalid
        BackupMessage.FROM_NEWER_VERSION -> Res.string.settings_backup_from_newer_version
    }

private fun LazyListScope.backupSettings(
    isRestartOffered: Boolean,
    onSaveClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onRestartClick: () -> Unit,
    restoreModifier: Modifier = Modifier,
    restoreMessage: String? = null,
) {
    segmentedGroup(key = "backup") {
        BackupItem(
            title = Res.string.settings_backup_save,
            description = Res.string.settings_backup_save_description,
            icon = Res.drawable.ic_rounded_save,
            index = 0,
            onClick = onSaveClick,
        )
        BackupItem(
            title = Res.string.settings_backup_restore,
            description = Res.string.settings_backup_restore_description,
            icon = Res.drawable.ic_rounded_settings_backup_restore,
            index = 1,
            onClick = onRestoreClick,
            modifier = restoreModifier,
            message = restoreMessage,
        )
    }
    if (isRestartOffered) {
        segmentedGroup(key = "restart") {
            RestartItem(onClick = onRestartClick)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BackupItem(
    title: StringResource,
    description: StringResource,
    icon: DrawableResource,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
) {
    val haptic = LocalHapticFeedback.current
    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = 2),
        colors = SegmentedListDefaults.colors(),
        modifier = modifier.fillMaxWidth().clickCursor(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            LeadingTrailingContentWrapper {
                Icon(painter = painterResource(icon), contentDescription = null)
            }
        },
        supportingContent = {
            Text(
                text = message ?: stringResource(description),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        content = { Text(stringResource(title)) },
    )
}

@Preview
@Composable
private fun BackupSettingsPreview() {
    GrocyTheme {
        SettingsScaffoldContent(
            title = stringResource(Res.string.settings_backup),
            menuActions = SettingsMenuActions(onLogClick = {}, logSource = LogSource.LOGCAT),
            onBackClick = {},
            onHelpClick = {},
            onFeedbackClick = {},
        ) {
            backupSettings(
                isRestartOffered = true,
                onSaveClick = {},
                onRestoreClick = {},
                onRestartClick = {},
            )
        }
    }
}

private const val ANY_FILE = "*/*"
