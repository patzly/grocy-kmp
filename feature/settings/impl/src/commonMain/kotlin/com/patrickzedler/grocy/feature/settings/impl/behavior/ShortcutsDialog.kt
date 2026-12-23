package com.patrickzedler.grocy.feature.settings.impl.behavior

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialog
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialogContent
import com.patrickzedler.grocy.core.design.component.SegmentedGroup
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.withTabularNumbers
import com.patrickzedler.grocy.core.model.LauncherShortcut
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.behavior_shortcuts
import com.patrickzedler.grocy.core.resources.behavior_shortcuts_hint
import com.patrickzedler.grocy.core.resources.behavior_shortcuts_selected
import com.patrickzedler.grocy.core.ui.label
import org.jetbrains.compose.resources.stringResource

/**
 * The app icon's shortcuts, grouped like the master data, in the order of the launcher, which
 * the note refers to. Every switch counts at once, the dialog only closes.
 */
@Composable
internal fun ShortcutsDialog(
    selection: ShortcutSelection,
    onChange: (LauncherShortcut, Boolean) -> Unit,
    onDismissRequest: () -> Unit,
) {
    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        ShortcutsContent(selection, onChange, onCloseClick = onDismissRequest)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ShortcutsContent(
    selection: ShortcutSelection,
    onChange: (LauncherShortcut, Boolean) -> Unit,
    onCloseClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    ScrollableAlertDialogContent(
        title = { Text(stringResource(Res.string.behavior_shortcuts)) },
        subtitle = {
            Column(verticalArrangement = Arrangement.spacedBy(ShortcutCountSpacing)) {
                Text(stringResource(Res.string.behavior_shortcuts_hint))
                // Read out when it changes, it also tells why the other switches are off limits
                Text(
                    text = shortcutCountText(selection),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.titleSmall.withTabularNumbers(),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    haptic.confirm()
                    onCloseClick()
                },
                modifier = Modifier.clickCursor(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(Res.string.action_close))
            }
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SegmentedListDefaults.GroupSpacing),
        ) {
            selection.groups.forEach { shortcuts ->
                SegmentedGroup {
                    shortcuts.forEachIndexed { index, shortcut ->
                        SegmentedSwitchItem(
                            headline = stringResource(shortcut.label),
                            checked = shortcut in selection.selected,
                            onCheckedChange = { onChange(shortcut, it) },
                            index = index,
                            count = shortcuts.size,
                            enabled = selection.canChange(shortcut),
                        )
                    }
                }
            }
        }
    }
}

/** "3 of 15 selected", also the supporting text of the item that opens the dialog. */
@Composable
internal fun shortcutCountText(selection: ShortcutSelection): String =
    stringResource(Res.string.behavior_shortcuts_selected, selection.selected.size, selection.max)

private val ShortcutCountSpacing = 8.dp

@Preview
@Composable
private fun ShortcutsPreview() {
    GrocyTheme {
        ShortcutsContent(
            selection = ShortcutSelection.of(
                config = ServerConfig(),
                chosen = LauncherShortcut.DEFAULT,
                max = 15,
            ),
            onChange = { _, _ -> },
            onCloseClick = {},
        )
    }
}
