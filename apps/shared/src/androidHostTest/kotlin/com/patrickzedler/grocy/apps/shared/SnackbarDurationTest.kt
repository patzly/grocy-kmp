package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A booking's message with "Undo" closes by itself like the app's other ones and Grocy's
 * (issue #34), and the setting "Short messages" closes every message after the short time.
 */
class SnackbarDurationTest {

    // Gradle runs host tests in the module directory
    private val root = File("../..")

    private fun source(path: String): String = File(root, path).readText()

    @Test
    fun bookingMessagesCloseAfterTheLongTime() {
        val booking = source("$STOCK/booking/BookingScreen.kt")
        val withUndo = booking.substringAfter("suspend fun withUndo(")
            .substringBefore("\n            }")
        val handover = source("$DESIGN/SnackbarHandover.kt")
            .substringAfter("private suspend fun SnackbarHostState.show(")

        assertTrue("duration = SnackbarDuration.Long," in withUndo)
        assertTrue("SnackbarDuration.Long" in handover)
    }

    @Test
    fun theSettingReachesTheOneSnackbarOfEveryScreen() {
        val theme = source("$DESIGN/../GrocyTheme.kt")
        val snackbar = source("$DESIGN/ScreenSnackbar.kt")
            .substringAfter("internal fun ScreenSnackbar(")

        assertTrue("LocalShortSnackbars provides appearance.shortMessages," in theme)
        assertTrue(
            "forcedSnackbarMillis(visuals.duration, LocalShortSnackbars.current)" in snackbar,
        )
        // Android's time to take action lengthens it like Material's own timer
        assertTrue("calculateRecommendedTimeoutMillis(" in snackbar)
        assertTrue("data.dismiss()" in snackbar)
    }

    private companion object {
        const val STOCK =
            "feature/stock/impl/src/commonMain/kotlin/com/patrickzedler/grocy/feature/stock/impl"
        const val DESIGN =
            "core/design/src/commonMain/kotlin/com/patrickzedler/grocy/core/design/component"
    }
}
