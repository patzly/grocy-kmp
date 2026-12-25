package com.patrickzedler.grocy.core.ui.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.GroupTitle
import com.patrickzedler.grocy.core.design.component.KeyCapPart
import com.patrickzedler.grocy.core.design.component.KeyChord
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialog
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialogContent
import com.patrickzedler.grocy.core.design.component.SegmentedContainer
import com.patrickzedler.grocy.core.design.component.ShortcutEntry
import com.patrickzedler.grocy.core.design.component.ShortcutGroup
import com.patrickzedler.grocy.core.design.component.chordParts
import com.patrickzedler.grocy.core.design.component.chordText
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.dialogListScrollbar
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.ic_rounded_keyboard_command_key
import com.patrickzedler.grocy.core.resources.ic_rounded_shift
import com.patrickzedler.grocy.core.resources.shortcuts_title
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The keyboard's shortcuts in [groups], for browsers, which have no list of their own like
 * Android's Keyboard Shortcuts Helper.
 */
@Composable
fun KeyboardShortcutsDialog(
    groups: List<ShortcutGroup>,
    onDismissRequest: () -> Unit,
    isApple: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        KeyboardShortcutsContent(groups, isApple) {
            haptic.confirm()
            onDismissRequest()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun KeyboardShortcutsContent(
    groups: List<ShortcutGroup>,
    isApple: Boolean,
    onCloseClick: () -> Unit,
) {
    ScrollableAlertDialogContent(
        title = { Text(stringResource(Res.string.shortcuts_title)) },
        confirmButton = {
            TextButton(
                onClick = onCloseClick,
                modifier = Modifier.clickCursor(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(Res.string.action_close))
            }
        },
        isScrollableControlledByContent = true,
    ) {
        val listState = rememberLazyListState()
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .dialogListScrollbar(listState),
            state = listState,
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            groups.forEachIndexed { groupIndex, group ->
                item(key = "title $groupIndex") {
                    GroupTitle(
                        text = group.title,
                        modifier = Modifier.padding(top = if (groupIndex == 0) 0.dp else 16.dp),
                    )
                }
                itemsIndexed(
                    items = group.entries,
                    key = { index, _ -> "$groupIndex $index" },
                ) { index, entry ->
                    ShortcutItem(entry, index, group.entries.size, isApple)
                }
            }
        }
    }
}

/** What a shortcut does at the start, its keys at the end, read as one line. */
@Composable
private fun ShortcutItem(entry: ShortcutEntry, index: Int, count: Int, isApple: Boolean) {
    val keys = entry.chords.map { chordText(it, isApple) }
    val caps = entry.chords.map { chordParts(it, isApple) }
    SegmentedContainer(
        index = index,
        count = count,
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = "${entry.label}: ${keys.joinToString()}"
        },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = entry.label,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                caps.forEach { KeyCap(it) }
            }
        }
    }
}

/**
 * Keys like on a key cap, set apart from the text by their own container; macOS's modifiers as
 * icons of the text's line height.
 */
@Composable
private fun KeyCap(parts: List<KeyCapPart>) {
    val style = MaterialTheme.typography.labelLarge
    val iconSize = with(LocalDensity.current) { style.lineHeight.toDp() }
    CompositionLocalProvider(
        LocalContentColor provides MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier
                .background(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            parts.forEachIndexed { index, part ->
                if (index > 0) Text(text = " + ", style = style)
                when (part) {
                    is KeyCapPart.Name -> Text(text = part.text, style = style)
                    is KeyCapPart.Symbol -> Icon(
                        painter = painterResource(part.icon()),
                        // The item reads its keys as one line
                        contentDescription = null,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
        }
    }
}

private fun KeyCapPart.Symbol.icon(): DrawableResource = when (this) {
    KeyCapPart.Symbol.Command -> Res.drawable.ic_rounded_keyboard_command_key
    KeyCapPart.Symbol.Shift -> Res.drawable.ic_rounded_shift
}

@Preview
@Composable
private fun KeyboardShortcutsDialogPreview() {
    GrocyTheme {
        KeyboardShortcutsContent(
            groups = listOf(
                ShortcutGroup(
                    title = "Grocy",
                    entries = listOf(
                        ShortcutEntry("Search", listOf(KeyChord(Key.F, ctrl = true))),
                        ShortcutEntry(
                            "Reload",
                            listOf(KeyChord(Key.R, ctrl = true), KeyChord(Key.F5)),
                        ),
                    ),
                ),
                ShortcutGroup(
                    title = "General",
                    entries = listOf(ShortcutEntry("Back", listOf(KeyChord(Key.Escape)))),
                ),
            ),
            isApple = false,
            onCloseClick = {},
        )
    }
}
