package com.patrickzedler.grocy.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.SceneInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

@Composable
internal actual fun BrowserBackIntegration(
    navigator: Navigator,
    onUserAgentTransition: () -> Unit,
) {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
        ?: return
    // Has a frame clock, which awaitFrame needs
    val scope = rememberCoroutineScope()
    val currentOnUserAgentTransition by rememberUpdatedState(onUserAgentTransition)

    val input = remember(scope, navigator) {
        BrowserHistoryInput(
            history = WindowBrowserHistory(navigator.backStackCodec),
            backStack = { navigator.backStack.toList() },
            restore = navigator::restore,
            scope = scope,
            awaitFrame = { withFrameNanos {} },
            isScreen = { it is SceneInfo<*> },
            onUserAgentTransition = { currentOnUserAgentTransition() },
        )
    }
    DisposableEffect(dispatcher, input) {
        dispatcher.addInput(input)
        onDispose { dispatcher.removeInput(input) }
    }
    LaunchedEffect(input) {
        snapshotFlow { navigator.backStack.toList() }
            .collect { input.onBackStackChanged(it) }
    }
}

internal actual fun restoredBackStack(codec: BackStackCodec): List<NavKey>? =
    historyStateBackStack()?.let(codec::decode)

/** Entries store `{ index, stack, trail }`, the URL shows the screen as hash. */
@OptIn(ExperimentalWasmJsInterop::class)
private class WindowBrowserHistory(private val codec: BackStackCodec?) : BrowserHistory {

    init {
        trackPageLeave()
    }

    override val current: HistoryEntry?
        get() = entryOf(historyStateBackStack(), historyStateTrail())

    override val popStates: Flow<PopState> = callbackFlow {
        val listener = addPopStateListener { stack, trail, hasUserAgentTransition ->
            trySend(PopState(entryOf(stack, trail), hasUserAgentTransition))
        }
        awaitClose { removePopStateListener(listener) }
    }

    // A move while the page is being left, e.g. closing the dialog of a language change that
    // reloads, would cancel that navigation

    override fun pushState(entry: HistoryEntry) {
        if (!isLeavingPage()) write(entry, ::historyPushState)
    }

    override fun replaceState(entry: HistoryEntry) {
        if (!isLeavingPage()) write(entry, ::historyReplaceState)
    }

    override fun go(delta: Int) {
        // go(0) would reload the page
        if (delta != 0 && !isLeavingPage()) historyGo(delta)
    }

    private fun write(
        entry: HistoryEntry,
        state: (index: Int, stack: String?, trail: String, hash: String) -> Unit,
    ) {
        state(
            entry.index,
            codec?.encode(entry.stack),
            entry.trail.joinToString(","),
            codec?.hash(entry.stack).orEmpty(),
        )
    }

    /** Null for entries of others or of another app version. */
    private fun entryOf(stack: String?, trail: String?): HistoryEntry? {
        val backStack = stack?.let { codec?.decode(it) } ?: return null
        val sizes = trail?.split(',')?.map { it.toIntOrNull() ?: return null } ?: return null
        return HistoryEntry(backStack, sizes).takeIf { sizes.isNotEmpty() }
    }
}

/** Marks the page as being left from beforeunload until it shows again (back-forward cache). */
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """() => {
        if (window.grocyLeavingPage !== undefined) return;
        window.grocyLeavingPage = false;
        window.addEventListener('beforeunload', () => { window.grocyLeavingPage = true; });
        window.addEventListener('pageshow', () => { window.grocyLeavingPage = false; });
    }""",
)
private external fun trackPageLeave()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.grocyLeavingPage === true")
private external fun isLeavingPage(): Boolean

/** Back stack stored in the current history entry, null if it holds none. */
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """() => {
        const state = history.state;
        return state !== null && typeof state === 'object' && typeof state.stack === 'string'
            ? state.stack
            : null;
    }""",
)
private external fun historyStateBackStack(): String?

/** Back stack sizes stored in the current history entry, null if it holds none. */
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """() => {
        const state = history.state;
        return state !== null && typeof state === 'object' && typeof state.trail === 'string'
            ? state.trail
            : null;
    }""",
)
private external fun historyStateTrail(): String?

/** An empty [hash] removes the hash, path and query stay. */
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """(index, stack, trail, hash) => history.pushState(
        { index, stack, trail },
        '',
        location.pathname + location.search + hash,
    )""",
)
private external fun historyPushState(index: Int, stack: String?, trail: String, hash: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """(index, stack, trail, hash) => history.replaceState(
        { index, stack, trail },
        '',
        location.pathname + location.search + hash,
    )""",
)
private external fun historyReplaceState(index: Int, stack: String?, trail: String, hash: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(delta) => history.go(delta)")
private external fun historyGo(delta: Int)

/** hasUAVisualTransition is true when the browser animated the move, e.g. Chrome on Android. */
@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """(callback) => {
        const listener = (event) => {
            const state = event.state;
            const isApp = state !== null && typeof state === 'object';
            const stack = isApp && typeof state.stack === 'string' ? state.stack : null;
            const trail = isApp && typeof state.trail === 'string' ? state.trail : null;
            callback(stack, trail, event.hasUAVisualTransition === true);
        };
        window.addEventListener('popstate', listener);
        return listener;
    }""",
)
private external fun addPopStateListener(
    callback: (stack: String?, trail: String?, hasUserAgentTransition: Boolean) -> Unit,
): JsAny

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(listener) => window.removeEventListener('popstate', listener)")
private external fun removePopStateListener(listener: JsAny)
