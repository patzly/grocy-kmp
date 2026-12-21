package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Launchers color the launcher shortcuts like themed app icons only with a monochrome layer. */
class ShortcutIconsTest {

    // Gradle runs host tests in the module directory
    private val adaptive = File("src/androidMain/res/drawable-anydpi-v26")

    @Test
    fun everyShortcutIconHasItsSymbolAsMonochromeLayer() {
        val icons = adaptive.listFiles { file -> file.name.startsWith("shortcut_") }.orEmpty()
        assertTrue(icons.isNotEmpty(), "no shortcut icons found in $adaptive")

        icons.forEach { icon ->
            val name = icon.nameWithoutExtension
            val layers = Regex("""<(foreground|monochrome) android:drawable="([^"]+)"""")
                .findAll(icon.readText())
                .associate { it.groupValues[1] to it.groupValues[2] }

            assertEquals("@drawable/${name}_foreground", layers["foreground"], icon.name)
            assertEquals(layers["foreground"], layers["monochrome"], icon.name)
        }
    }

    @Test
    fun everyShortcutIconIsAdaptive() {
        // Android 7.1's round fallbacks in drawable/ each need their adaptive icon
        val fallbacks = File("src/androidMain/res/drawable")
            .listFiles { file ->
                file.name.startsWith("shortcut_") && !file.name.endsWith("_foreground.xml")
            }
            .orEmpty()
            .map { it.name }
            .sorted()
        val icons = adaptive.listFiles().orEmpty().map { it.name }.sorted()

        assertEquals(fallbacks, icons)
    }
}
