package com.patrickzedler.grocy.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PicturePreparationTest {

    @Test
    fun phonePhotoIsScaledToTheLongestEdgeKeepingItsAspectRatio() {
        val size = scaledSize(width = 4032, height = 3024)

        assertEquals(PixelSize(2048, 1536), size)
    }

    @Test
    fun portraitPhotoIsScaledByItsHeight() {
        val size = scaledSize(width = 3000, height = 4000)

        assertEquals(PixelSize(1536, 2048), size)
    }

    @Test
    fun smallPictureIsNeverScaledUp() {
        val size = scaledSize(width = 800, height = 600)

        assertEquals(PixelSize(800, 600), size)
    }

    @Test
    fun veryNarrowPictureKeepsAtLeastOnePixel() {
        val size = scaledSize(width = 10_000, height = 2)

        assertEquals(PixelSize(2048, 1), size)
    }

    @Test
    fun sampleSizeDecodesLargePicturesSmallerButNotBelowTheLongestEdge() {
        assertEquals(1, sampleSizeFor(width = 4032, height = 3024))
        assertEquals(2, sampleSizeFor(width = 4096, height = 3072))
        assertEquals(4, sampleSizeFor(width = 9000, height = 12_000))
        assertEquals(1, sampleSizeFor(width = 800, height = 600))
    }

    @Test
    fun exifOrientationsTurnThePictureUpright() {
        assertEquals(PictureOrientation(0, mirrored = false), pictureOrientationOf(1))
        assertEquals(PictureOrientation(0, mirrored = true), pictureOrientationOf(2))
        assertEquals(PictureOrientation(180, mirrored = false), pictureOrientationOf(3))
        assertEquals(PictureOrientation(180, mirrored = true), pictureOrientationOf(4))
        assertEquals(PictureOrientation(90, mirrored = true), pictureOrientationOf(5))
        assertEquals(PictureOrientation(90, mirrored = false), pictureOrientationOf(6))
        assertEquals(PictureOrientation(270, mirrored = true), pictureOrientationOf(7))
        assertEquals(PictureOrientation(270, mirrored = false), pictureOrientationOf(8))
    }

    @Test
    fun missingOrUnknownExifOrientationLeavesThePictureAsItIs() {
        assertEquals(PictureOrientation(0, mirrored = false), pictureOrientationOf(0))
        assertEquals(PictureOrientation(0, mirrored = false), pictureOrientationOf(9))
    }

    @Test
    fun fileNameGetsTheExtensionOfTheNewFormat() {
        assertEquals("IMG_1234.jpg", preparedFileName("IMG_1234.HEIC", "jpg"))
        assertEquals("Brot ä.v2.png", preparedFileName("Brot ä.v2.webp", "png"))
        assertEquals("Foto.jpg", preparedFileName("Foto", "jpg"))
        assertEquals("picture.jpg", preparedFileName(".jpg", "jpg"))
    }

    @Test
    fun gifIsRecognizedByItsSignature() {
        assertTrue(isGif("GIF89a...".encodeToByteArray()))
        assertFalse(isGif(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())))
        assertFalse(isGif(byteArrayOf()))
    }
}
