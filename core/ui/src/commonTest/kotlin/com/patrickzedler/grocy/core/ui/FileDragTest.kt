package com.patrickzedler.grocy.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class FileDragTest {

    @Test
    fun aPlainNameStaysAsItIs() {
        assertEquals("milk.jpg", dragFileName("milk.jpg"))
    }

    @Test
    fun foldersAreDropped() {
        assertEquals("milk.jpg", dragFileName("../pictures/milk.jpg"))
        assertEquals("milk.jpg", dragFileName("C:\\pictures\\milk.jpg"))
    }

    @Test
    fun refusedCharactersAreRemoved() {
        assertEquals("milk 12.jpg", dragFileName("milk: 1*2?.jpg"))
    }

    @Test
    fun aNameStartingWithADotIsNotHidden() {
        assertEquals("jpg", dragFileName(".jpg"))
    }

    @Test
    fun anEmptyNameFallsBack() {
        assertEquals("picture.jpg", dragFileName(""))
        assertEquals("manual.pdf", dragFileName("..", fallback = "manual.pdf"))
    }
}
