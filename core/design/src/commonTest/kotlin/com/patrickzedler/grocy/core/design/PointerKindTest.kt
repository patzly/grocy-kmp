package com.patrickzedler.grocy.core.design

import androidx.compose.ui.input.pointer.PointerType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PointerKindTest {

    @Test
    fun mouseCountsAsMouse() {
        assertEquals(true, usesMouse(PointerType.Mouse))
    }

    @Test
    fun touchAndStylusCountAsTouch() {
        assertEquals(false, usesMouse(PointerType.Touch))
        assertEquals(false, usesMouse(PointerType.Stylus))
        assertEquals(false, usesMouse(PointerType.Eraser))
    }

    @Test
    fun unknownPointerKeepsTheCurrentKind() {
        assertNull(usesMouse(PointerType.Unknown))
    }

    @Test
    fun aMouseAndAStylusHover() {
        assertTrue(PointerType.Mouse.hovers())
        assertTrue(PointerType.Stylus.hovers())
        assertFalse(PointerType.Touch.hovers())
    }

    @Test
    fun fingersAndAStylusSwipe() {
        assertTrue(PointerType.Touch.swipes())
        assertTrue(PointerType.Stylus.swipes())
        assertFalse(PointerType.Mouse.swipes())
    }
}
