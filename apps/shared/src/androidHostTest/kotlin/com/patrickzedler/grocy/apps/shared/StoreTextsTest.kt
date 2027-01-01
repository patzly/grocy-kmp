package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The stores refuse longer texts, and both entries must say that the app is unofficial. */
class StoreTextsTest {

    // Gradle runs host tests in the module directory
    private val fdroid = File("../../fastlane/metadata/android/en-US")
    private val play = File("../../assets/google-play/en-US")

    private fun File.text(name: String): String = File(this, "$name.txt").readText().trim()

    @Test
    fun textsKeepTheStoresLimits() {
        listOf(fdroid, play).forEach { store ->
            LIMITS.forEach { (name, limit) ->
                val length = store.text(name).length
                assertTrue(length in 1..limit, "$store/$name has $length characters")
            }
        }
    }

    @Test
    fun changelogsKeepTheStoresLimit() {
        val changelogs = File(fdroid, "changelogs").listFiles().orEmpty()

        assertTrue(changelogs.isNotEmpty())
        val long = changelogs.filter { it.readText().trim().length > MAX_CHANGELOG }
        assertEquals(emptyList(), long.map { it.name })
    }

    @Test
    fun bothStoresSayThatTheAppIsUnofficial() {
        listOf(fdroid, play).forEach { store ->
            assertTrue("Unofficial" in store.text("short_description"))
            assertTrue("not affiliated with the Grocy project" in store.text("full_description"))
        }
    }

    @Test
    fun playsTextHasNoHtml() {
        assertTrue(Regex("</?[a-z]").find(play.text("full_description")) == null)
    }

    private companion object {
        val LIMITS = mapOf("title" to 30, "short_description" to 80, "full_description" to 4000)
        const val MAX_CHANGELOG = 500
    }
}
