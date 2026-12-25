package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A dialog's subtitle stays short; a longer explanation is an item of its own above the content
 * (`SegmentedHint`), or the subtitle leaves the content little room to scroll.
 */
class DialogSubtitleTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    private val english by lazy {
        val text = File(root, STRINGS).readText()
        STRING.findAll(text).associate { it.groupValues[1] to it.groupValues[2] }
    }

    private val subtitles by lazy {
        listOf("apps", "core", "feature")
            .flatMap { File(root, it).walk().filter { file -> file.isSource() }.toList() }
            .flatMap { file ->
                SUBTITLE.findAll(file.readText()).map { file.name to it.groupValues[1] }
            }
    }

    @Test
    fun subtitlesAreShort() {
        val long = subtitles.filter { (_, key) -> english.getValue(key).length > MAX_LENGTH }

        assertEquals(emptyList(), long)
    }

    @Test
    fun theSourcesHaveSubtitlesFromStrings() {
        assertTrue(subtitles.size >= SUBTITLES)
    }

    @Test
    fun aSubtitleOfAStringIsFound() {
        val found = SUBTITLE.findAll(
            """
            subtitle = { Text(stringResource(Res.string.notifications_shopping_hint)) },
            subtitle = stringResource(Res.string.grocy_language_info),
            """,
        ).map { it.groupValues[1] }.toList()

        assertEquals(listOf("notifications_shopping_hint", "grocy_language_info"), found)
    }

    // Without tests, whose examples break the rules on purpose
    private fun File.isSource(): Boolean = extension == "kt" &&
        "/build/" !in invariantSeparatorsPath && "Test/" !in invariantSeparatorsPath

    private companion object {
        const val STRINGS = "core/resources/src/commonMain/composeResources/values/strings.xml"
        // The language's note on its translations (125) fits, the shopping list's hint (151) not
        const val MAX_LENGTH = 130
        const val SUBTITLES = 3
        val STRING = Regex("""<string name="(\w+)">([^<]*)</string>""")
        val SUBTITLE = Regex(
            """subtitle = (?:\{ Text\()?stringResource\(\s*Res\.string\.(\w+)[,)]""",
        )
    }
}
