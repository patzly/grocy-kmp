package com.patrickzedler.grocy.core.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

class BrowserHistoryInputTest {

    private val dispatcher = NavigationEventDispatcher()
    private var userAgentTransitions = 0

    // Not backgroundScope: advanceUntilIdle leaves its work undone
    private var inputScope: CoroutineScope? = null
    private lateinit var input: BrowserHistoryInput
    private lateinit var app: FakeApp

    @AfterTest
    fun tearDown() {
        inputScope?.cancel()
        dispatcher.dispose()
    }

    private fun TestScope.connect(
        browser: FakeBrowser = FakeBrowser(),
        stack: List<NavKey> = listOf(START),
    ) {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler) + Job())
        inputScope = scope
        app = FakeApp(stack, scope)
        dispatcher.addHandler(app)
        input = BrowserHistoryInput(
            history = browser,
            backStack = { app.stack },
            restore = app::show,
            scope = scope,
            awaitFrame = { delay(FRAME) },
            isScreen = { it is ScreenInfo },
            onUserAgentTransition = { userAgentTransitions++ },
        )
        app.input = input
        dispatcher.addInput(input)
        advanceUntilIdle()
    }

    @Test
    fun everyScreenOpenedGetsOneEntry() = runTest {
        val browser = FakeBrowser()
        connect(browser)

        app.show(listOf(START, RECIPES))
        app.show(listOf(START, RECIPES, RECIPE_A))
        advanceUntilIdle()

        assertEquals(3, browser.entries.size)
        assertEquals(2, browser.position)
        assertEquals(listOf(START, RECIPES, RECIPE_A), browser.shown.stack)
    }

    @Test
    fun screensOpenedAtOnceAreOneStep() = runTest {
        val browser = FakeBrowser()
        connect(browser)

        app.show(listOf(START, RECIPES, RECIPE_A))
        advanceUntilIdle()

        assertEquals(2, browser.entries.size)
    }

    @Test
    fun anotherDetailBesideTheListRewritesItsEntry() = runTest {
        val browser = FakeBrowser()
        connect(browser, listOf(START, RECIPES))
        app.show(listOf(START, RECIPES, RECIPE_A))
        advanceUntilIdle()

        app.show(listOf(START, RECIPES, RECIPE_B))
        advanceUntilIdle()

        assertEquals(2, browser.entries.size)
        assertEquals(listOf(START, RECIPES, RECIPE_B), browser.shown.stack)
    }

    @Test
    fun browserBackIsTheAppsBack() = runTest {
        val browser = FakeBrowser()
        connect(browser, listOf(START, RECIPES))
        app.show(listOf(START, RECIPES, RECIPE_A))
        app.show(listOf(START, RECIPES, RECIPE_B))
        advanceUntilIdle()

        browser.userBack()
        advanceUntilIdle()

        // Like Android's back: the detail closes, not the detail looked at before
        assertEquals(listOf(START, RECIPES), app.stack)
        assertEquals(0, browser.position)
    }

    @Test
    fun appBackMovesTheBrowserBackAndKeepsForward() = runTest {
        val browser = FakeBrowser()
        connect(browser)
        app.show(listOf(START, RECIPES))
        app.show(listOf(START, RECIPES, RECIPE_A))
        advanceUntilIdle()

        // The list pane's back arrow leaves list and detail
        app.show(listOf(START))
        advanceUntilIdle()

        assertEquals(0, browser.position)
        assertEquals(3, browser.entries.size)
        assertEquals(listOf(START), app.stack)
    }

    @Test
    fun browserForwardShowsTheScreensAgain() = runTest {
        val browser = FakeBrowser()
        connect(browser)
        app.show(listOf(START, RECIPES))
        app.show(listOf(START, RECIPES, RECIPE_A))
        app.show(listOf(START))
        advanceUntilIdle()

        browser.userForward()
        advanceUntilIdle()
        val afterFirst = app.stack
        browser.userForward()
        advanceUntilIdle()

        assertEquals(listOf(START, RECIPES), afterFirst)
        assertEquals(listOf(START, RECIPES, RECIPE_A), app.stack)
        assertEquals(2, browser.position)
        assertEquals(3, browser.entries.size)
    }

    @Test
    fun browserForwardAfterBrowserBackShowsTheScreenAgain() = runTest {
        val browser = FakeBrowser()
        connect(browser)
        app.show(listOf(START, RECIPES))
        advanceUntilIdle()
        browser.userBack()
        advanceUntilIdle()

        browser.userForward()
        advanceUntilIdle()

        assertEquals(listOf(START, RECIPES), app.stack)
        assertEquals(1, browser.position)
    }

    @Test
    fun jumpBackSeveralEntriesShowsThatScreen() = runTest {
        val browser = FakeBrowser()
        connect(browser)
        app.show(listOf(START, RECIPES))
        app.show(listOf(START, RECIPES, RECIPE_A))
        advanceUntilIdle()

        browser.userGo(-2)
        advanceUntilIdle()

        assertEquals(listOf(START), app.stack)
        assertEquals(0, browser.position)
    }

    @Test
    fun appStayingOnBackPutsItsScreenBackIntoTheHistory() = runTest {
        val browser = FakeBrowser()
        connect(browser)
        app.show(listOf(START, RECIPES))
        advanceUntilIdle()
        // E.g. it asks about unsaved changes first
        app.refusesBack = true

        browser.userBack()
        advanceUntilIdle()

        assertEquals(listOf(START, RECIPES), app.stack)
        assertEquals(1, browser.position)
        assertEquals(listOf(START, RECIPES), browser.shown.stack)
    }

    @Test
    fun browserBackOnTheFirstScreenLeavesTheApp() = runTest {
        val browser = FakeBrowser()
        connect(browser)

        // No entry of the app is left to go back to, so the browser leaves the page
        assertEquals(1, browser.entries.size)
        assertEquals(0, browser.position)
    }

    @Test
    fun browserBackClosesADialogBeforeTheScreen() = runTest {
        val browser = FakeBrowser()
        connect(browser)
        app.show(listOf(START, RECIPES))
        val dialog = FakeDialog()
        dispatcher.addHandler(dialog)
        advanceUntilIdle()
        assertEquals(2, browser.position)

        browser.userBack()
        advanceUntilIdle()

        assertTrue(dialog.isDismissed)
        assertEquals(listOf(START, RECIPES), app.stack)
        assertEquals(1, browser.position)
    }

    @Test
    fun dialogClosedInTheAppLeavesItsEntry() = runTest {
        val browser = FakeBrowser()
        connect(browser)
        val dialog = FakeDialog()
        dispatcher.addHandler(dialog)
        advanceUntilIdle()

        dialog.remove()
        advanceUntilIdle()

        assertEquals(0, browser.position)
    }

    @Test
    fun forwardToAClosedDialogsEntryShowsItsScreen() = runTest {
        val browser = FakeBrowser()
        connect(browser)
        app.show(listOf(START, RECIPES))
        val dialog = FakeDialog()
        dispatcher.addHandler(dialog)
        advanceUntilIdle()
        dialog.remove()
        advanceUntilIdle()

        browser.userForward()
        advanceUntilIdle()

        assertEquals(listOf(START, RECIPES), app.stack)
        assertFalse(browser.shown.isOverlay)
    }

    @Test
    fun dialogOpeningAScreenReplacesItsEntry() = runTest {
        val browser = FakeBrowser()
        connect(browser)
        val dialog = FakeDialog()
        dispatcher.addHandler(dialog)
        advanceUntilIdle()

        dialog.remove()
        app.show(listOf(START, RECIPES))
        advanceUntilIdle()

        assertEquals(1, browser.position)
        assertEquals(listOf(START, RECIPES), browser.shown.stack)
        assertFalse(browser.shown.isOverlay)
    }

    @Test
    fun anotherLoginStateIsNotShownByForward() = runTest {
        val browser = FakeBrowser()
        connect(browser)
        app.show(listOf(START, RECIPES))
        advanceUntilIdle()
        // Logout: the login replaces everything
        app.show(listOf(LOGIN))
        advanceUntilIdle()

        browser.userForward()
        advanceUntilIdle()

        assertEquals(listOf(LOGIN), app.stack)
        assertEquals(0, browser.position)
    }

    @Test
    fun newFirstScreenRewritesTheFirstEntry() = runTest {
        val browser = FakeBrowser()
        connect(browser, listOf(LOGIN))

        app.show(listOf(START))
        advanceUntilIdle()

        assertEquals(1, browser.entries.size)
        assertEquals(listOf(START), browser.shown.stack)
    }

    @Test
    fun reloadKeepsTheBrowserOnItsEntry() = runTest {
        val entries = listOf(
            HistoryEntry(listOf(START), listOf(1)),
            HistoryEntry(listOf(START, RECIPES), listOf(1, 2)),
        )
        val browser = FakeBrowser(entries)

        connect(browser, listOf(START, RECIPES))
        val afterReload = browser.position
        browser.userBack()
        advanceUntilIdle()

        assertEquals(1, afterReload)
        assertEquals(listOf(START), app.stack)
        assertEquals(0, browser.position)
    }

    @Test
    fun reloadWithoutRestoredScreensReturnsToTheFirstEntry() = runTest {
        val entries = listOf(
            HistoryEntry(listOf(START), listOf(1)),
            HistoryEntry(listOf(START, RECIPES), listOf(1, 2)),
        )
        val browser = FakeBrowser(entries)

        // The app could not restore the back stack, e.g. after a logout in another tab
        connect(browser, listOf(START))

        assertEquals(0, browser.position)
    }

    @Test
    fun reloadOnADialogsEntryReturnsToItsScreen() = runTest {
        val entries = listOf(
            HistoryEntry(listOf(START), listOf(1)),
            HistoryEntry(listOf(START), listOf(1, HistoryEntry.OVERLAY)),
        )
        val browser = FakeBrowser(entries)

        connect(browser, listOf(START))

        assertEquals(0, browser.position)
    }

    @Test
    fun animatedBrowserBackIsReported() = runTest {
        val browser = FakeBrowser()
        connect(browser)
        app.show(listOf(START, RECIPES))
        advanceUntilIdle()

        browser.userBack(hasUserAgentTransition = true)
        advanceUntilIdle()

        assertEquals(1, userAgentTransitions)
    }

    @Test
    fun plainBrowserBackIsNotReportedAsAnimated() = runTest {
        val browser = FakeBrowser()
        connect(browser)
        app.show(listOf(START, RECIPES))
        advanceUntilIdle()

        browser.userBack()
        advanceUntilIdle()

        assertEquals(0, userAgentTransitions)
    }

    private data class Screen(val name: String) : NavKey

    private object ScreenInfo : NavigationEventInfo()

    private object DialogInfo : NavigationEventInfo()

    /**
     * The app's back stack with NavDisplay's back handling: back closes the top screen. Changes
     * reach the input a moment later, like the snapshot flow of the real one.
     */
    private class FakeApp(
        initial: List<NavKey>,
        private val scope: CoroutineScope,
    ) : NavigationEventHandler<NavigationEventInfo>(
        initialInfo = ScreenInfo,
        isBackEnabled = initial.size > 1,
    ) {
        var stack = initial
            private set
        var refusesBack = false
        lateinit var input: BrowserHistoryInput

        fun show(newStack: List<NavKey>) {
            stack = newStack
            isBackEnabled = newStack.size > 1
            scope.launch { input.onBackStackChanged(newStack) }
        }

        override fun onBackCompleted() {
            if (!refusesBack) show(stack.dropLast(1))
        }
    }

    /** A dialog with its own back handling, like Compose dialogs and popups on the web. */
    private class FakeDialog : NavigationEventHandler<NavigationEventInfo>(
        initialInfo = DialogInfo,
        isBackEnabled = true,
    ) {
        var isDismissed = false
            private set

        override fun onBackCompleted() {
            isDismissed = true
            remove()
        }
    }

    /** Browser history that reports moves asynchronously, like real browsers. */
    private class FakeBrowser(
        entries: List<HistoryEntry?> = listOf(null),
        position: Int = entries.lastIndex,
    ) : BrowserHistory {
        val entries = entries.toMutableList()
        var position = position
            private set

        val shown: HistoryEntry get() = entries[position]!!

        override val popStates = MutableSharedFlow<PopState>(extraBufferCapacity = 16)

        override val current: HistoryEntry?
            get() = entries[position]

        override fun pushState(entry: HistoryEntry) {
            while (entries.lastIndex > position) entries.removeAt(entries.lastIndex)
            entries += entry
            position++
        }

        override fun replaceState(entry: HistoryEntry) {
            entries[position] = entry
        }

        override fun go(delta: Int) {
            val target = position + delta
            if (delta == 0 || target !in entries.indices) return
            position = target
            popStates.tryEmit(PopState(entries[target], hasUserAgentTransition = false))
        }

        fun userBack(hasUserAgentTransition: Boolean = false) {
            position--
            popStates.tryEmit(PopState(entries[position], hasUserAgentTransition))
        }

        fun userForward() = userGo(1)

        fun userGo(delta: Int) {
            position += delta
            popStates.tryEmit(PopState(entries[position], hasUserAgentTransition = false))
        }
    }

    private companion object {
        const val FRAME = 16L

        val LOGIN = Screen("login")
        val START = Screen("start")
        val RECIPES = Screen("recipes")
        val RECIPE_A = Screen("recipe a")
        val RECIPE_B = Screen("recipe b")
    }
}
