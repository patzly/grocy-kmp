package com.patrickzedler.grocy.apps.shared

import android.view.KeyEvent
import androidx.compose.ui.input.key.Key
import com.patrickzedler.grocy.core.design.component.KeyChord
import kotlin.test.Test
import kotlin.test.assertEquals

class KeyboardShortcutGroupsTest {

    @Test
    fun modifiersBecomeAndroidsMetaState() {
        assertEquals(0, metaStateOf(KeyChord(Key.F5)))
        assertEquals(KeyEvent.META_CTRL_ON, metaStateOf(KeyChord(Key.F, ctrl = true)))
        assertEquals(
            KeyEvent.META_CTRL_ON or KeyEvent.META_SHIFT_ON,
            metaStateOf(KeyChord(Key.Z, ctrl = true, shift = true)),
        )
    }
}
