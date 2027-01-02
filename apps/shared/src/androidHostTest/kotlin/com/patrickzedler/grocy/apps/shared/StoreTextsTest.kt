package com.patrickzedler.grocy.apps.shared

import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The stores refuse longer texts, and both entries must say that the app is unofficial. */
class StoreTextsTest {

    // Gradle runs host tests in the module directory
    private val fdroid = File("../../fastlane/metadata/android/en-US")
    private val play = File("../../assets/google-play/en-US")
    private val unlock = File("../../assets/google-play/unlock/en-US")

    private fun File.text(name: String): String = File(this, "$name.txt").readText().trim()

    @Test
    fun textsKeepTheStoresLimits() {
        listOf(fdroid, play, unlock).forEach { store ->
            LIMITS.forEach { (name, limit) ->
                val length = store.text(name).length
                assertTrue(length in 1..limit, "$store/$name has $length characters")
            }
        }
    }

    @Test
    fun changelogsKeepTheStoresLimit() {
        // Play's folder has only the watch's, the phone's are the same in both stores
        listOf(fdroid, play).forEach { store ->
            val changelogs = File(store, "changelogs").listFiles().orEmpty()

            assertTrue(changelogs.isNotEmpty())
            val long = changelogs.filter { it.readText().trim().length > MAX_CHANGELOG }
            assertEquals(emptyList(), long.map { it.name })
        }
    }

    @Test
    fun bothStoresSayThatTheAppIsUnofficial() {
        listOf(fdroid, play).forEach { store ->
            assertTrue("Unofficial" in store.text("short_description"))
            assertTrue("not affiliated with the Grocy project" in store.text("full_description"))
        }
    }

    @Test
    fun bothStoresSayFirstThatTheAppNeedsAServer() {
        listOf(fdroid, play).forEach { store ->
            val text = store.text("short_description")
            assertTrue("Requires your own self-hosted Grocy server" in text)
        }
    }

    @Test
    fun titlesAreNotTheServersName() {
        assertTrue(play.text("title").startsWith("Grocy KMP: "))
        assertEquals(play.text("title"), fdroid.text("title"))
    }

    @Test
    fun unlockAppsTextNamesTheAppItBelongsTo() {
        val text = unlock.text("full_description")

        assertTrue(unlock.text("title").startsWith("Grocy KMP: "))
        assertTrue("/store/apps/details?id=com.patrickzedler.grocy\n" in text)
        assertTrue("not affiliated with the Grocy project" in text)
    }

    @Test
    fun playsTextHasNoHtml() {
        assertTrue(Regex("</?[a-z]").find(play.text("full_description")) == null)
        // Headings are plain words with a colon, not capitals
        assertTrue(play.text("full_description").lines().none { Regex("[A-Z ]+").matches(it) })
    }

    @Test
    fun reviewersFindTheLoginsButtonsAndFields() {
        val resources = File("../../core/resources/src/commonMain/composeResources")
        val strings = File(resources, "values/strings.xml").readText()
        fun string(name: String) =
            Regex("name=\"$name\">([^<]+)<").find(strings)!!.groupValues[1]
        val instructions = play.text("app_access")

        // Once for the phone, once for the watch
        val demoButton = "tap \"${string("login_choice_demo_server")}\""
        assertEquals(2, instructions.split(demoButton).size - 1)
        assertTrue("\"${string("login_title")}\" form" in instructions)
        assertTrue("${string("login_manual_server_url")} = " in instructions)
        assertTrue("${string("login_manual_api_key")} = " in instructions)
        assertTrue("tap \"${string("login_manual_connect")}\"" in instructions)
        assertTrue(instructions.length <= MAX_APP_ACCESS)
    }

    @Test
    fun featureGraphicKeepsPlaysRules() {
        val image = ImageIO.read(File("../../assets/google-play/featured.png"))

        assertEquals(1024 to 500, image.width to image.height)
        assertFalse(image.colorModel.hasAlpha())
    }

    @Test
    fun phoneAndTabletScreenshotsKeepPlaysRules() {
        mapOf("phone" to (9 to 16), "tablet" to (16 to 9)).forEach { (device, ratio) ->
            val screenshots = File("../../assets/screenshots/generated")
                .listFiles { file -> file.name.startsWith("${device}_") }
                .orEmpty()

            // Rendered on GitHub, so they may be missing right after a new raw screenshot
            assertTrue(screenshots.size <= MAX_SCREENSHOTS)
            screenshots.forEach { file ->
                val image = ImageIO.read(file)
                val (width, height) = ratio
                assertEquals(image.width * height, image.height * width, "${file.name}: ratio")
                assertTrue(minOf(image.width, image.height) >= MIN_PIXELS, "${file.name}: size")
                assertFalse(image.colorModel.hasAlpha(), "${file.name} can be transparent")
            }
        }
    }

    @Test
    fun watchScreenshotsKeepPlaysRules() {
        val screenshots = File("../../assets/screenshots/generated")
            .listFiles { file -> file.name.startsWith("wear_") }
            .orEmpty()

        assertTrue(screenshots.size <= MAX_SCREENSHOTS)
        screenshots.forEach { file ->
            val image = ImageIO.read(file)
            assertEquals(image.width, image.height, "${file.name} is not 1:1")
            assertTrue(image.width >= MIN_WATCH_PIXELS, "${file.name} is too small")
            assertFalse(image.colorModel.hasAlpha(), "${file.name} can be transparent")
        }
    }

    private companion object {
        val LIMITS = mapOf("title" to 30, "short_description" to 80, "full_description" to 4000)
        const val MAX_CHANGELOG = 500
        const val MAX_APP_ACCESS = 500
        const val MAX_SCREENSHOTS = 8
        const val MIN_PIXELS = 1080
        const val MIN_WATCH_PIXELS = 384
    }
}
