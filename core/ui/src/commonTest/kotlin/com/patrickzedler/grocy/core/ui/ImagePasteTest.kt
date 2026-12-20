package com.patrickzedler.grocy.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ImagePasteTest {

    @Test
    fun theFirstPictureOfTheClipboardIsTaken() {
        assertEquals(1, pictureIndexOf(listOf("text/plain", "image/png", "image/jpeg")))
    }

    @Test
    fun textAndUnknownContentAreNoPicture() {
        assertNull(pictureIndexOf(listOf("text/html", null)))
        assertNull(pictureIndexOf(emptyList()))
    }
}
