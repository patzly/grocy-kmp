package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The demo's warning opens a dialog that warns in detail, wherever it stands: its way to the
 * server settings is a button below the text, the dialog's own button only closes it.
 */
class DemoServerDialogTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    private fun source(path: String): String = File(root, path).readText()

    private val warning by lazy {
        source("$DESIGN/DemoServerWarning.kt")
    }

    @Test
    fun theWarningAlwaysOpensItsDialog() {
        val item = warning.substring(warning.indexOf("fun DemoServerWarning("))
            .substringBefore("\n}\n")

        assertTrue("onClick = { showDialog = true }," in item)
        assertTrue("DemoServerDialog(" in item)
        assertTrue("rememberSaveable { mutableStateOf(false) }" in item)
    }

    @Test
    fun theServerSettingsAreAButtonBelowTheTextAndCloseTheDialogsButton() {
        val dialog = warning.substring(warning.indexOf("private fun DemoServerDialog("))
        val text = dialog.indexOf("Res.string.settings_server_demo_dialog")
        val settings = dialog.indexOf("FilledTonalButton(")

        assertTrue(text in 0 until settings, "the button stands below the text")
        assertTrue("Text(stringResource(Res.string.action_close))" in dialog)
        // The only button of the dialog's own, the button to the settings is in its content
        assertTrue("dismissButton" !in dialog && "extraButton" !in dialog)
    }

    @Test
    fun onlyTheStartScreenLeadsToTheServerSettings() {
        val start = source("$START/StartScreen.kt")
        val server = source("$SETTINGS/server/ServerSettingsScreen.kt")

        assertTrue("DemoServerWarning(onServerSettingsClick = onWarningClick)" in start)
        // Already there, its dialog only warns
        assertTrue("DemoServerWarning()" in server)
    }

    private companion object {
        const val DESIGN = "core/design/src/commonMain/kotlin/com/patrickzedler/grocy/core/" +
            "design/component"
        const val START = "feature/start/impl/src/commonMain/kotlin/com/patrickzedler/grocy/" +
            "feature/start/impl"
        const val SETTINGS = "feature/settings/impl/src/commonMain/kotlin/com/patrickzedler/" +
            "grocy/feature/settings/impl"
    }
}
