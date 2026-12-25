package com.patrickzedler.grocy.feature.settings.impl.scanner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.data.log.LogSource
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.FormTextField
import com.patrickzedler.grocy.core.design.component.FormTextFieldDefaults
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.design.component.tryOpenUri
import com.patrickzedler.grocy.core.forms.GroupItems
import com.patrickzedler.grocy.core.forms.connectedFields
import com.patrickzedler.grocy.core.forms.fieldItem
import com.patrickzedler.grocy.core.model.ScannerEngine
import com.patrickzedler.grocy.core.model.scanner.CameraLens
import com.patrickzedler.grocy.core.model.scanner.ScannerOptions
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.app_vending_key
import com.patrickzedler.grocy.core.resources.ic_rounded_key
import com.patrickzedler.grocy.core.resources.msg_unlock_description
import com.patrickzedler.grocy.core.resources.scanner_back_camera
import com.patrickzedler.grocy.core.resources.scanner_back_camera_description
import com.patrickzedler.grocy.core.resources.scanner_camera
import com.patrickzedler.grocy.core.resources.scanner_camera_used
import com.patrickzedler.grocy.core.resources.scanner_due_dates
import com.patrickzedler.grocy.core.resources.scanner_engine
import com.patrickzedler.grocy.core.resources.scanner_engine_ml_kit
import com.patrickzedler.grocy.core.resources.scanner_engine_ml_kit_description
import com.patrickzedler.grocy.core.resources.scanner_engine_ml_kit_locked
import com.patrickzedler.grocy.core.resources.scanner_engine_zxing
import com.patrickzedler.grocy.core.resources.scanner_engine_zxing_description
import com.patrickzedler.grocy.core.resources.scanner_external_camera
import com.patrickzedler.grocy.core.resources.scanner_external_camera_description
import com.patrickzedler.grocy.core.resources.scanner_front_camera
import com.patrickzedler.grocy.core.resources.scanner_front_camera_description
import com.patrickzedler.grocy.core.resources.scanner_hardware
import com.patrickzedler.grocy.core.resources.scanner_hardware_action
import com.patrickzedler.grocy.core.resources.scanner_hardware_builtin
import com.patrickzedler.grocy.core.resources.scanner_hardware_builtin_description
import com.patrickzedler.grocy.core.resources.scanner_hardware_extra
import com.patrickzedler.grocy.core.resources.scanner_scan_due_dates
import com.patrickzedler.grocy.core.resources.scanner_scan_due_dates_description
import com.patrickzedler.grocy.core.resources.scanner_sound
import com.patrickzedler.grocy.core.resources.scanner_sound_description
import com.patrickzedler.grocy.core.resources.scanner_unlock_ml_kit
import com.patrickzedler.grocy.core.resources.settings_scanner
import com.patrickzedler.grocy.feature.settings.impl.ChoiceDialog
import com.patrickzedler.grocy.feature.settings.impl.SettingDialogItem
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuActions
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuViewModel
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffold
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffoldContent
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The scanner's engine as a single choice, saved at once. A locked ML Kit stays visible and
 * disabled, with the way to unlock it below. Where the app can read text, a switch for scanning
 * due dates follows, then the camera, the sound and the hardware scanner.
 */
@Composable
internal fun ScannerSettingsScreen(
    viewModel: ScannerSettingsViewModel,
    menuViewModel: SettingsMenuViewModel,
    menuActions: SettingsMenuActions,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
) {
    val activeEngine by viewModel.activeEngine.collectAsStateWithLifecycle()
    val unlockState by viewModel.unlockState.collectAsStateWithLifecycle()
    val scanDueDates by viewModel.scanDueDates.collectAsStateWithLifecycle()
    val options by viewModel.options.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val appVendingKey = stringResource(Res.string.app_vending_key)
    var showsCamera by rememberSaveable { mutableStateOf(false) }

    val shownOptions = options
    if (showsCamera && shownOptions != null) {
        ChoiceDialog(
            title = stringResource(Res.string.scanner_camera_used),
            options = CameraLens.entries,
            selected = shownOptions.camera,
            label = { stringResource(it.title) },
            description = { stringResource(it.description) },
            onSelect = viewModel::setCamera,
            onDismissRequest = { showsCamera = false },
        )
    }

    // The user comes back from Google Play with the key installed
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshUnlockState()
        onPauseOrDispose {}
    }

    SettingsScaffold(
        title = stringResource(Res.string.settings_scanner),
        menuViewModel = menuViewModel,
        menuActions = menuActions,
        onBackClick = onBackClick,
        modifier = modifier,
        pane = pane,
    ) {
        // Empty for the moment until the stored engine and options are read
        val currentOptions = options ?: return@SettingsScaffold
        activeEngine?.let { active ->
            scannerSettings(
                engines = viewModel.engines,
                activeEngine = active,
                isSelectable = { viewModel.isSelectable(it, unlockState) },
                showsUnlockHint = viewModel.showsUnlockHint(unlockState),
                onEngineClick = viewModel::selectEngine,
                onUnlockClick = { uriHandler.tryOpenUri(appVendingKey) },
                scanDueDates = scanDueDates.takeIf { viewModel.showsDueDates(unlockState) },
                onScanDueDatesChange = viewModel::setScanDueDates,
            )
            scannerOptions(
                options = currentOptions,
                actions = ScannerOptionActions(
                    onCameraClick = { showsCamera = true },
                    onScanSoundChange = viewModel::setScanSound,
                    onHardwareScannerChange = viewModel::setHardwareScanner,
                ),
                hardwareFields = HardwareScannerFields(
                    action = viewModel.hardwareScannerAction,
                    extra = viewModel.hardwareScannerExtra,
                ).takeIf { viewModel.showsHardwareScanner },
            )
        }
    }
}

/** What the items of camera, sound and hardware scanner change. */
private class ScannerOptionActions(
    val onCameraClick: () -> Unit,
    val onScanSoundChange: (Boolean) -> Unit,
    val onHardwareScannerChange: (Boolean) -> Unit,
)

/** The broadcast a hardware scanner of another make sends. */
private class HardwareScannerFields(val action: TextFieldState, val extra: TextFieldState)

/**
 * The camera used, chosen in its dialog, and the sound, then the hardware scanner where the
 * platform has one ([hardwareFields] not null), whose broadcast fields show below its switch
 * while it is on.
 */
private fun LazyListScope.scannerOptions(
    options: ScannerOptions,
    actions: ScannerOptionActions,
    hardwareFields: HardwareScannerFields?,
) {
    segmentedGroup(key = "camera", title = Res.string.scanner_camera) {
        SettingDialogItem(
            headline = stringResource(Res.string.scanner_camera_used),
            supporting = stringResource(options.camera.title),
            onClick = actions.onCameraClick,
            index = 0,
            count = 2,
        )
        SegmentedSwitchItem(
            headline = stringResource(Res.string.scanner_sound),
            supporting = stringResource(Res.string.scanner_sound_description),
            checked = options.scanSound,
            onCheckedChange = actions.onScanSoundChange,
            index = 1,
            count = 2,
        )
    }
    if (hardwareFields == null) return
    segmentedGroup(key = "hardware", title = Res.string.scanner_hardware) {
        SegmentedSwitchItem(
            headline = stringResource(Res.string.scanner_hardware_builtin),
            supporting = stringResource(Res.string.scanner_hardware_builtin_description),
            checked = options.hardwareScanner,
            onCheckedChange = actions.onHardwareScannerChange,
            index = 0,
            count = 1,
        )
        val motionScheme = MaterialTheme.motionScheme
        AnimatedVisibility(
            visible = options.hardwareScanner,
            enter = expandVertically(
                animationSpec = motionScheme.defaultSpatialSpec(),
                expandFrom = Alignment.Top,
            ) + fadeIn(motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(
                animationSpec = motionScheme.defaultSpatialSpec(),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(motionScheme.defaultEffectsSpec()),
        ) {
            // Below the switch, on their own like a form's fields: the group's segmented gap
            // and this make the space above a field
            val top = FormTextFieldDefaults.SpacingAbove - ListItemDefaults.SegmentedGap
            Column(Modifier.padding(top = top)) {
                // The broadcast's action and extra belong together
                GroupItems(
                    connectedFields(
                        fieldItem {
                            BroadcastField(
                                state = hardwareFields.action,
                                label = stringResource(Res.string.scanner_hardware_action),
                                imeAction = ImeAction.Next,
                            )
                        },
                        // The last field of the page: done closes the keyboard
                        fieldItem {
                            BroadcastField(
                                state = hardwareFields.extra,
                                label = stringResource(Res.string.scanner_hardware_extra),
                                imeAction = ImeAction.Done,
                            )
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun BroadcastField(
    state: TextFieldState,
    label: String,
    imeAction: ImeAction,
) {
    FormTextField(
        state = state,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Uri,
            imeAction = imeAction,
        ),
    )
}

private fun LazyListScope.scannerSettings(
    engines: List<ScannerEngine>,
    activeEngine: ScannerEngine,
    isSelectable: (ScannerEngine) -> Boolean,
    showsUnlockHint: Boolean,
    onEngineClick: (ScannerEngine) -> Unit,
    onUnlockClick: () -> Unit,
    scanDueDates: Boolean?,
    onScanDueDatesChange: (Boolean) -> Unit,
) {
    segmentedGroup(key = "engine", title = Res.string.scanner_engine) {
        ScannerEngineChoices(
            engines = engines,
            activeEngine = activeEngine,
            isSelectable = isSelectable,
            onEngineClick = onEngineClick,
        )
    }
    if (showsUnlockHint) {
        segmentedGroup(key = "unlock") {
            UnlockItem(onClick = onUnlockClick)
        }
    }
    // Null where the app cannot read text, and for the moment until the choice is read
    if (scanDueDates != null) {
        segmentedGroup(key = "dueDates", title = Res.string.scanner_due_dates) {
            SegmentedSwitchItem(
                headline = stringResource(Res.string.scanner_scan_due_dates),
                supporting = stringResource(Res.string.scanner_scan_due_dates_description),
                checked = scanDueDates,
                onCheckedChange = onScanDueDatesChange,
                index = 0,
                count = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScannerEngineChoices(
    engines: List<ScannerEngine>,
    activeEngine: ScannerEngine,
    isSelectable: (ScannerEngine) -> Boolean,
    onEngineClick: (ScannerEngine) -> Unit,
) {
    // Announced together as one choice
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    ) {
        engines.forEachIndexed { index, engine ->
            val enabled = isSelectable(engine)
            ScannerChoiceItem(
                title = stringResource(engine.title),
                description = stringResource(engine.description(enabled)),
                selected = engine == activeEngine,
                enabled = enabled,
                index = index,
                count = engines.size,
                onClick = { onEngineClick(engine) },
            )
        }
    }
}

/** One of the options of the engine's single choice. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ScannerChoiceItem(
    title: String,
    description: String,
    selected: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current

    SegmentedListItem(
        selected = selected,
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(enabled = enabled),
        enabled = enabled,
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            LeadingTrailingContentWrapper {
                // The item handles the click, the radio button only shows the choice
                RadioButton(selected = selected, enabled = enabled, onClick = null)
            }
        },
        supportingContent = { Text(description) },
        content = { Text(title) },
    )
}

private val CameraLens.title: StringResource
    get() = when (this) {
        CameraLens.BACK -> Res.string.scanner_back_camera
        CameraLens.FRONT -> Res.string.scanner_front_camera
        CameraLens.EXTERNAL -> Res.string.scanner_external_camera
    }

private val CameraLens.description: StringResource
    get() = when (this) {
        CameraLens.BACK -> Res.string.scanner_back_camera_description
        CameraLens.FRONT -> Res.string.scanner_front_camera_description
        CameraLens.EXTERNAL -> Res.string.scanner_external_camera_description
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UnlockItem(onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current

    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(),
        // Its text always takes several lines, so the icon stays beside the title
        verticalAlignment = Alignment.Top,
        leadingContent = {
            LeadingTrailingContentWrapper {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_key),
                    contentDescription = null,
                )
            }
        },
        supportingContent = { Text(stringResource(Res.string.msg_unlock_description)) },
        content = { Text(stringResource(Res.string.scanner_unlock_ml_kit)) },
    )
}

private val ScannerEngine.title
    get() = when (this) {
        ScannerEngine.ZXING -> Res.string.scanner_engine_zxing
        ScannerEngine.ML_KIT -> Res.string.scanner_engine_ml_kit
    }

private fun ScannerEngine.description(isSelectable: Boolean) = when (this) {
    ScannerEngine.ZXING -> Res.string.scanner_engine_zxing_description
    ScannerEngine.ML_KIT -> if (isSelectable) {
        Res.string.scanner_engine_ml_kit_description
    } else {
        Res.string.scanner_engine_ml_kit_locked
    }
}

@Preview
@Composable
private fun ScannerSettingsLockedPreview() {
    ScannerSettingsPreview(isMlKitUnlocked = false)
}

@Preview
@Composable
private fun ScannerSettingsUnlockedPreview() {
    ScannerSettingsPreview(isMlKitUnlocked = true)
}

@Composable
private fun ScannerSettingsPreview(isMlKitUnlocked: Boolean) {
    GrocyTheme {
        SettingsScaffoldContent(
            title = stringResource(Res.string.settings_scanner),
            menuActions = SettingsMenuActions(
                onLogClick = {},
                logSource = LogSource.LOGCAT,
            ),
            onBackClick = {},
            onHelpClick = {},
            onFeedbackClick = {},
        ) {
            scannerSettings(
                engines = ScannerEngine.entries,
                activeEngine = ScannerEngine.ZXING,
                isSelectable = { it == ScannerEngine.ZXING || isMlKitUnlocked },
                showsUnlockHint = !isMlKitUnlocked,
                onEngineClick = {},
                onUnlockClick = {},
                scanDueDates = true,
                onScanDueDatesChange = {},
            )
            scannerOptions(
                options = ScannerOptions(hardwareScanner = true),
                actions = ScannerOptionActions({}, {}, {}),
                hardwareFields = HardwareScannerFields(
                    action = TextFieldState(ScannerOptions.DEFAULT_HARDWARE_SCANNER_ACTION),
                    extra = TextFieldState(ScannerOptions.DEFAULT_HARDWARE_SCANNER_EXTRA),
                ),
            )
        }
    }
}
