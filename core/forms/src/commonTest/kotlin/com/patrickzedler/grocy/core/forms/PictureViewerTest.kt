package com.patrickzedler.grocy.core.forms

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PictureViewerTest {

    @Test
    fun aPhoneShowsTheStoredPicture() {
        assertNull(viewerPictureWidth(windowWidth = 1080, storedWidth = 1200))
    }

    @Test
    fun aWiderWindowDownloadsThePictureAtItsWidth() {
        assertEquals(1600, viewerPictureWidth(windowWidth = 1600, storedWidth = 1200))
    }

    @Test
    fun largeScreensGetAtMostTheViewersWidth() {
        assertEquals(
            MAX_VIEWER_PICTURE_WIDTH,
            viewerPictureWidth(windowWidth = 3840, storedWidth = 1200),
        )
    }

    @Test
    fun aStoredPictureAsWideAsTheLimitIsNeverDownloadedAgain() {
        assertNull(viewerPictureWidth(windowWidth = 3840, storedWidth = MAX_VIEWER_PICTURE_WIDTH))
    }
}
