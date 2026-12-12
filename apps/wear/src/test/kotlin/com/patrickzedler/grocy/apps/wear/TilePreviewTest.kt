package com.patrickzedler.grocy.apps.wear

import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Google's rules for the full screen picker's previews: 400 × 400 px, round on black. */
class TilePreviewTest {

    // Unit tests run in the module's directory
    private val res = File("src/main/res")

    private val previews: List<String> =
        Regex(
            """android:name="androidx\.wear\.tiles\.PREVIEW"\s+""" +
                """android:resource="@drawable/(\w+)"""",
        )
            .findAll(File("src/main/AndroidManifest.xml").readText())
            .map { it.groupValues[1] }
            .toList()

    @Test
    fun everyWidgetServiceHasItsTilePreview() {
        assertEquals(7, previews.size)
        assertTrue(previews.all { it.endsWith("_tile_preview") }, "$previews")
    }

    @Test
    fun everyTilePreviewIsFourHundredPixelsSquareOnBlack() {
        previews.forEach { name ->
            val image = ImageIO.read(File(res, "drawable-nodpi/$name.png"))
            assertEquals(400 to 400, image.width to image.height, name)
            // The corners lie outside the round screen
            listOf(0 to 0, 399 to 0, 0 to 399, 399 to 399).forEach { (x, y) ->
                assertEquals(0, image.getRGB(x, y) and 0xFFFFFF, name)
            }
        }
    }
}
