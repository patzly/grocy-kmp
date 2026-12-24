package com.patrickzedler.grocy.feature.settings.impl.shoppingmode

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.design.component.NumberStepper
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.forms.GroupItems
import com.patrickzedler.grocy.core.forms.fieldItem
import com.patrickzedler.grocy.core.forms.rowItem
import com.patrickzedler.grocy.core.model.shoppinglist.ShoppingModeSettings
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.shopping_list_list
import com.patrickzedler.grocy.core.resources.shopping_list_unknown_as_note
import com.patrickzedler.grocy.core.resources.shopping_list_unknown_as_note_hint
import com.patrickzedler.grocy.core.resources.shopping_mode
import com.patrickzedler.grocy.core.resources.shopping_mode_auto_sync
import com.patrickzedler.grocy.core.resources.shopping_mode_auto_sync_hint
import com.patrickzedler.grocy.core.resources.shopping_mode_done_last
import com.patrickzedler.grocy.core.resources.shopping_mode_keep_screen_on
import com.patrickzedler.grocy.core.resources.shopping_mode_keep_screen_on_hint
import com.patrickzedler.grocy.core.resources.shopping_mode_settings
import com.patrickzedler.grocy.core.resources.shopping_mode_show_when_locked
import com.patrickzedler.grocy.core.resources.shopping_mode_show_when_locked_hint
import com.patrickzedler.grocy.core.resources.shopping_mode_smaller_text
import com.patrickzedler.grocy.core.resources.shopping_mode_smaller_text_hint
import com.patrickzedler.grocy.core.resources.shopping_mode_sync_interval
import com.patrickzedler.grocy.core.ui.isShowWhenLockedSupported
import com.patrickzedler.grocy.feature.settings.impl.SettingNumberItem
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuActions
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuViewModel
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffold
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The shopping mode's settings: auto sync with its interval in seconds, then keeping the screen
 * on, showing it above the lock screen (Android), the place of done items and the smaller text.
 * Each change is saved at once.
 */
@Composable
internal fun ShoppingModeSettingsScreen(
    viewModel: ShoppingModeSettingsViewModel,
    menuViewModel: SettingsMenuViewModel,
    menuActions: SettingsMenuActions,
    onBackClick: () -> Unit,
    inSettings: Boolean,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
    hasBackButton: Boolean = pane != ScreenPane.Detail,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    SettingsScaffold(
        title = stringResource(shoppingModeSettingsTitle(inSettings)),
        menuViewModel = menuViewModel,
        menuActions = menuActions,
        onBackClick = onBackClick,
        modifier = modifier,
        pane = pane,
        hasBackButton = hasBackButton,
    ) {
        // Empty for the moment until the stored settings are read
        settings?.let { shoppingModeSettings(viewModel, it, inSettings) }
    }
}

/** In the settings it is the shopping list's page, from the shopping mode only that one's. */
internal fun shoppingModeSettingsTitle(inSettings: Boolean): StringResource =
    if (inSettings) Res.string.shopping_list_list else Res.string.shopping_mode_settings

private fun LazyListScope.shoppingModeSettings(
    viewModel: ShoppingModeSettingsViewModel,
    settings: ShoppingModeSettings,
    inSettings: Boolean,
) {
    if (inSettings) {
        segmentedGroup(key = "items") {
            SegmentedSwitchItem(
                headline = stringResource(Res.string.shopping_list_unknown_as_note),
                supporting = stringResource(Res.string.shopping_list_unknown_as_note_hint),
                checked = settings.unknownProductAsNote,
                onCheckedChange = viewModel::setUnknownProductAsNote,
                index = 0,
                count = 1,
            )
        }
    }
    segmentedGroup(key = "shopping_mode", title = Res.string.shopping_mode.takeIf { inSettings }) {
        GroupItems(
            rowItem { index, count ->
                SegmentedSwitchItem(
                    headline = stringResource(Res.string.shopping_mode_auto_sync),
                    supporting = stringResource(Res.string.shopping_mode_auto_sync_hint),
                    checked = settings.autoSync,
                    onCheckedChange = viewModel::setAutoSync,
                    index = index,
                    count = count,
                )
            },
            fieldItem {
                SettingNumberItem(
                    label = stringResource(Res.string.shopping_mode_sync_interval),
                    state = viewModel.syncInterval,
                    stepper = NumberStepper(min = MinSyncInterval),
                    error = viewModel.syncIntervalError,
                    enabled = settings.autoSync,
                )
            },
            rowItem { index, count ->
                SegmentedSwitchItem(
                    headline = stringResource(Res.string.shopping_mode_keep_screen_on),
                    supporting = stringResource(Res.string.shopping_mode_keep_screen_on_hint),
                    checked = settings.keepScreenOn,
                    onCheckedChange = viewModel::setKeepScreenOn,
                    index = index,
                    count = count,
                )
            },
            // Above the lock screen only where Android allows it without deprecated window flags
            if (isShowWhenLockedSupported) {
                rowItem { index, count ->
                    SegmentedSwitchItem(
                        headline = stringResource(Res.string.shopping_mode_show_when_locked),
                        supporting = stringResource(Res.string.shopping_mode_show_when_locked_hint),
                        checked = settings.showWhenLocked,
                        onCheckedChange = viewModel::setShowWhenLocked,
                        index = index,
                        count = count,
                    )
                }
            } else {
                null
            },
            rowItem { index, count ->
                SegmentedSwitchItem(
                    headline = stringResource(Res.string.shopping_mode_done_last),
                    checked = settings.doneItemsLast,
                    onCheckedChange = viewModel::setDoneItemsLast,
                    index = index,
                    count = count,
                )
            },
            rowItem { index, count ->
                SegmentedSwitchItem(
                    headline = stringResource(Res.string.shopping_mode_smaller_text),
                    supporting = stringResource(Res.string.shopping_mode_smaller_text_hint),
                    checked = settings.smallerText,
                    onCheckedChange = viewModel::setSmallerText,
                    index = index,
                    count = count,
                )
            },
        )
    }
}

// The stepper counts in decimals
private val MinSyncInterval = ShoppingModeSettings.MIN_SYNC_INTERVAL_SECONDS.toDouble()
