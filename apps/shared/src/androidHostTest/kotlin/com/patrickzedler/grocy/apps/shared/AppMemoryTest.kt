package com.patrickzedler.grocy.apps.shared

import android.content.ComponentCallbacks2
import kotlin.test.Test
import kotlin.test.assertEquals

class AppMemoryTest {

    private var released = 0

    @Test
    fun hiddenUiReleasesThePictures() {
        trimAppMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) { released++ }

        assertEquals(1, released)
    }

    @Test
    fun backgroundReleasesThePictures() {
        trimAppMemory(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) { released++ }

        assertEquals(1, released)
    }

    @Test
    fun aVisibleAppKeepsThePictures() {
        // The running levels lie below UI_HIDDEN; their constants are deprecated
        trimAppMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN - 5) { released++ }

        assertEquals(0, released)
    }
}
