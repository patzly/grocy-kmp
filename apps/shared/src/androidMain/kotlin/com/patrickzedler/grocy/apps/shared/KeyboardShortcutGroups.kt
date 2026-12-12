package com.patrickzedler.grocy.apps.shared

import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import androidx.compose.ui.input.key.nativeKeyCode
import com.patrickzedler.grocy.core.design.component.KeyChord
import com.patrickzedler.grocy.core.design.component.ShortcutGroup

/** [group] for Android's Keyboard Shortcuts Helper, a line per key of each shortcut. */
internal fun keyboardShortcutGroupOf(group: ShortcutGroup): KeyboardShortcutGroup =
    KeyboardShortcutGroup(
        group.title,
        group.entries.flatMap { entry ->
            entry.chords.map { chord ->
                KeyboardShortcutInfo(entry.label, chord.key.nativeKeyCode, metaStateOf(chord))
            }
        },
    )

/** The modifier keys of [chord] as Android's meta state. */
internal fun metaStateOf(chord: KeyChord): Int =
    (if (chord.ctrl) KeyEvent.META_CTRL_ON else 0) or
        (if (chord.shift) KeyEvent.META_SHIFT_ON else 0)
