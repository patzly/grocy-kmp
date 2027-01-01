package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The demo's warning opens a dialog that warns in detail, wherever it stands, with logging out
 * as its main action: the way out of the demo to an own server.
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
    fun loggingOutIsTheDialogsPrimaryButtonBesideClose() {
        val dialog = warning.substring(warning.indexOf("private fun DemoServerDialog("))
        val confirm = dialog.substringAfter("confirmButton = {").substringBefore("dismissButton")
        val dismiss = dialog.substringAfter("dismissButton = {")

        // Material's filled button, the way out of the demo stands out from closing
        assertTrue("Button(" in confirm && "TextButton(" !in confirm)
        assertTrue("Res.string.settings_server_logout" in confirm)
        assertTrue("TextButton(" in dismiss && "Res.string.action_close" in dismiss)
        // Its actions are the dialog's own buttons, none in the text
        assertTrue("FilledTonalButton" !in warning && "extraButton" !in dialog)
    }

    @Test
    fun theWarningIsFilledWithTheErrorColor() {
        val demo = warning.substringAfter("fun DemoServerWarning(").substringBefore("\n}\n")
        val filled = warning.substringAfter("if (isFilled) {").substringBefore("} else {")

        assertTrue("isFilled = true," in demo)
        assertTrue("containerColor = error," in filled)
        listOf("contentColor", "leadingContentColor", "supportingContentColor").forEach {
            assertTrue(" $it = onError," in filled, it)
        }
    }

    @Test
    fun theDialogsButtonsHaveTheErrorColor() {
        val dialog = warning.substringAfter("private fun DemoServerDialog(")
        val confirm = dialog.substringAfter("confirmButton = {").substringBefore("dismissButton")
        val dismiss = dialog.substringAfter("dismissButton = {").substringBefore("\n}\n")

        assertTrue("containerColor = MaterialTheme.colorScheme.error," in confirm)
        assertTrue("contentColor = MaterialTheme.colorScheme.onError," in confirm)
        assertTrue("contentColor = MaterialTheme.colorScheme.error," in dismiss)
    }

    @Test
    fun bothScreensLogOutOfTheDemo() {
        val start = source("$START/StartScreen.kt")
        val server = source("$SETTINGS/server/ServerSettingsScreen.kt")

        assertTrue("DemoServerWarning(onLogoutClick = onDemoLogoutClick)" in start)
        assertTrue("onDemoLogoutClick = sessionsViewModel::logout," in start)
        assertTrue("DemoServerWarning(onLogoutClick = onLogoutClick)" in server)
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
