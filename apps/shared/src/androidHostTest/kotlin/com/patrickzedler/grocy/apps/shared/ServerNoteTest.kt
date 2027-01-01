package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** The login's note about the own server leads to the answer that helps those without one. */
class ServerNoteTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    private fun source(path: String): String = File(root, path).readText()

    @Test
    fun theNoteOpensTheHelpAboutHosting() {
        val note = source(LOGIN).substringAfter("private fun ServerNoteItem(")
            .substringBefore("\n}\n")

        assertTrue("HostingHelpDialog(onDismissRequest = { isHelpOpen = false })" in note)
        assertTrue("isHelpOpen = true" in note)
        // Its text takes several lines, so the icon stays beside the title
        assertTrue("verticalAlignment = Alignment.Top," in note)
        assertTrue("LeadingTrailingContentWrapper {" in note)
    }

    @Test
    fun theHelpScrollsToItsOpenAnswer() {
        val help = source(HELP)

        assertTrue("openIndex = HostingHelpIndex," in help)
        assertTrue("mutableStateOf(setOfNotNull(openIndex))" in help)
        assertTrue("rememberLazyListState(openIndex ?: 0)" in help)
    }

    private companion object {
        const val LOGIN = "feature/login/impl/src/commonMain/kotlin/com/patrickzedler/grocy/" +
            "feature/login/impl/choice/LoginChoiceScreen.kt"
        const val HELP = "core/ui/src/commonMain/kotlin/com/patrickzedler/grocy/core/ui/" +
            "dialog/HelpDialog.kt"
    }
}
