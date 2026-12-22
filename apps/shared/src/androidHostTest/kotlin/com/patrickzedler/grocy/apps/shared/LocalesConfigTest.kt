package com.patrickzedler.grocy.apps.shared

import com.patrickzedler.grocy.core.model.AppLanguages
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The language lists of the app, Android's system settings and the translations must match. */
class LocalesConfigTest {

    // Gradle runs host tests in the module directory
    private val resources = File("../../core/resources/src/commonMain/composeResources")

    // Compiling this test ran the copy of core:resources that Compose Resources reads
    private val generated =
        File("../../core/resources/build/generated/composeResourcesWithHebrew/commonMain")

    /** Translations kept under the old code Android reports; the build adds the new one. */
    private val legacyCodes = mapOf("he" to "iw")

    @Test
    fun localesConfigListsEveryAppLanguage() {
        val config = File("src/androidMain/res/xml/locales_config.xml").readText()
        val configTags = Regex("""<locale android:name="([^"]+)"""").findAll(config)
            .map { it.groupValues[1] }
            .toList()

        assertEquals(AppLanguages.sorted(), configTags.sorted())
    }

    @Test
    fun phoneAppsDeclareTheLocalesConfig() {
        // The manifest merger rejects android:localeConfig from libraries like this module
        listOf("android-foss", "android-play").forEach { app ->
            val manifest = File("../$app/src/main/AndroidManifest.xml").readText()

            assertTrue(
                """android:localeConfig="@xml/locales_config"""" in manifest,
                "$app must declare the locales config for the system language settings",
            )
        }
    }

    @Test
    fun everyAppLanguageAndNothingElseHasATranslation() {
        // English is the base in values/, every other language needs values-<qualifier>/
        val expected = AppLanguages.drop(1).map { legacyCodes[it] ?: qualifierOf(it) }

        assertEquals(expected.sorted(), translationDirectories().sorted())
    }

    @Test
    fun groupByChipsSayWhatGrocySaysInEveryLanguage() {
        fun String.value(name: String) =
            Regex("""name="$name">([^<]*)<""").find(this)?.groupValues?.get(1)

        resources.listFiles { file -> file.name.startsWith("values") }!!.forEach { directory ->
            val strings = File(directory, "strings.xml").readText()
            val groupBy = assertNotNull(strings.value("stock_overview_group_by"), directory.name)
            val chip = assertNotNull(strings.value("stock_overview_grouped_by"), directory.name)

            assertTrue(chip.startsWith(groupBy), "${directory.name}: $chip")
        }
    }

    @Test
    fun buildAddsTheNewCodeOfLegacyTranslations() {
        legacyCodes.forEach { (tag, legacy) ->
            assertEquals(
                File(generated, "values-$legacy/strings.xml").readText(),
                File(generated, "values-$tag/strings.xml").readText(),
                "values-$tag must be built from values-$legacy",
            )
        }
    }

    @Test
    fun everyQuoteIsEscapedAsTransifexReadsAndroidStrings() {
        // Transifex rejects a file with an unescaped apostrophe, Android drops unescaped quotes
        resources.listFiles { file -> file.name.startsWith("values") }!!.forEach { directory ->
            val unescaped = File(directory, "strings.xml").texts()
                .filter { Regex("""(?<!\\)['"]""").containsMatchIn(it) }

            assertEquals(emptyList(), unescaped, directory.name)
        }
    }

    @Test
    fun pluralsUseOnlyTheFormsTransifexKnows() {
        // Transifex rejects a whole file with another form, e.g. Catalan "many" of newer CLDR
        val forms = mapOf(
            "cs" to "few many one other", "es" to "many one other", "fr" to "many one other",
            "iw" to "one other two", "it" to "many one other", "ja" to "other",
            "pl" to "few many one other", "pt-rBR" to "many one other",
            "pt-rPT" to "many one other", "ro" to "few one other", "ru" to "few many one other",
            "sk" to "few many one other", "uk" to "few many one other", "zh-rCN" to "other",
            "zh-rTW" to "other",
        )
        translationDirectories().forEach { qualifier ->
            val used = Regex("""<item quantity="([a-z]+)"""")
                .findAll(File(resources, "values-$qualifier/strings.xml").readText())
                .map { it.groupValues[1] }
                .toSet()
            val known = (forms[qualifier] ?: "one other").split(' ').toSet()

            assertEquals(emptySet(), used - known, qualifier)
        }
    }

    @Test
    fun theAppNameIsNeverTranslated() {
        // Transifex would count it as missing in every language
        val sources = listOf(
            File(resources, "values/strings.xml"),
            File("src/androidMain/res/values/strings.xml"),
            File("../wear/src/main/res/values/strings.xml"),
        )

        sources.forEach { source ->
            assertTrue(
                """<string name="app_name" translatable="false">""" in source.readText(),
                source.path,
            )
        }
    }

    @Test
    fun buildShowsTheTextsWithoutAndroidsEscapes() {
        val english = File(generated, "values/strings.xml").strings()

        assertEquals(
            "Are you sure you want to delete user \"%1\$s\"?",
            english["objects_delete_user"],
        )
        assertEquals("Can't be opened", english["product_disable_open"])
    }

    @Test
    fun translationsKeepTheTextsAndPlaceholdersOfEnglish() {
        val english = File(resources, "values/strings.xml").strings()
        val translatable = english.filterKeys { it !in untranslatable() }
        translationDirectories().forEach { qualifier ->
            val translation = File(resources, "values-$qualifier/strings.xml").strings()
            // Missing texts fall back to English, unknown ones are leftovers
            assertEquals(emptySet(), translation.keys - translatable.keys, "Unknown in $qualifier")
            translation.forEach { (name, text) ->
                assertEquals(
                    placeholders(translatable.getValue(name)),
                    placeholders(text),
                    "Placeholders of $name in $qualifier",
                )
            }
        }
    }

    /** Texts of strings and of plural and array items. */
    private fun File.texts(): List<String> =
        Regex("""<(string|item)(?=[\s>])[^>]*>(.*?)</\1>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(readText())
            .map { it.groupValues[2] }
            .toList()

    /** Qualifiers of the translated values directories, e.g. "de" or "pt-rBR". */
    private fun translationDirectories(): List<String> =
        resources.listFiles().orEmpty()
            .filter { it.isDirectory && it.name.startsWith("values-") }
            .map { it.name.removePrefix("values-") }

    /** "pt-BR" becomes "pt-rBR", the region qualifier of resource directories. */
    private fun qualifierOf(tag: String): String =
        tag.split('-').let { parts ->
            if (parts.size == 2) "${parts[0]}-r${parts[1]}" else tag
        }

    private fun File.strings(): Map<String, String> =
        Regex("""<string name="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    private fun untranslatable(): Set<String> =
        Regex("""<string name="([^"]+)" translatable="false"""")
            .findAll(File(resources, "values/strings.xml").readText())
            .map { it.groupValues[1] }
            .toSet()

    private fun placeholders(text: String): List<String> =
        Regex("""%\d+\$[sd]""").findAll(text).map { it.value }.sorted().toList()
}
