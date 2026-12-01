package com.patrickzedler.grocy.core.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventHistory
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventInput
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * An entry of the browser history the app wrote: the back stack it shows and the [trail] of the
 * back stack sizes of this entry and all entries of the app before it, [OVERLAY] for the entry of
 * a dialog. Its place in the history is [index], the first entry of the app being 0.
 */
internal data class HistoryEntry(
    val stack: List<NavKey>,
    val trail: List<Int>,
) {
    val index: Int get() = trail.lastIndex

    /** The entry of a dialog or popup on top of the screen of the entry before it. */
    val isOverlay: Boolean get() = trail.last() == OVERLAY

    /** The entry after this one, showing [newStack]. */
    fun next(newStack: List<NavKey>) = HistoryEntry(newStack, trail + newStack.size)

    /** This entry showing [newStack] instead. */
    fun showing(newStack: List<NavKey>) = HistoryEntry(newStack, trail.dropLast(1) + newStack.size)

    /** The entry of a dialog on top of this one. */
    fun withOverlay() = HistoryEntry(stack, trail + OVERLAY)

    /** The entry before this one, back from a dialog: it shows the same back stack. */
    fun withoutOverlay() = HistoryEntry(stack, trail.dropLast(1))

    companion object {
        const val OVERLAY = -1

        /** The first entry of the app. */
        fun first(stack: List<NavKey>) = HistoryEntry(stack, listOf(stack.size))
    }
}

/** A move through the browser history, e.g. by the back gesture of an installed web app. */
internal data class PopState(
    /** The entry arrived at, null for entries the app did not write. */
    val entry: HistoryEntry?,
    /** True if the browser animated the change already, e.g. with a back gesture preview. */
    val hasUserAgentTransition: Boolean,
)

/** The browser's history API as far as [BrowserHistoryInput] needs it. */
internal interface BrowserHistory {

    /** The current entry, null if [BrowserHistoryInput] did not write it. */
    val current: HistoryEntry?

    val popStates: Flow<PopState>

    fun pushState(entry: HistoryEntry)

    fun replaceState(entry: HistoryEntry)

    /** Moves [delta] entries; browsers do that asynchronously and report it in [popStates]. */
    fun go(delta: Int)
}

/**
 * Mirrors the app's back stack into the browser history, so the browser's back and forward
 * buttons (and the back gesture of an installed web app) move through the app like on Android,
 * independent of how many panes the window shows.
 *
 * - Every navigation step gets one entry storing its back stack: a screen opened on top or
 *   several opened at once. A detail replaced beside its list, or any other change that keeps the
 *   number of screens, rewrites the current entry, so back never walks through the details
 *   looked at before.
 * - Back in the app (its back arrows, a saved form closing) moves the browser back to the entry
 *   of the same number of screens, so the entries after it stay for the forward button.
 * - Browser back by one entry is the system back: the app handles it like Android's back gesture
 *   (closing a dialog first, asking about unsaved changes, closing a detail before its list).
 *   Where the app ends up decides the browser's entry, which is rewritten or added if the app
 *   went elsewhere, e.g. stayed to ask about unsaved changes.
 * - Browser forward and jumps of several entries show the back stack their entry stored; entries
 *   of another login state (before a logout) are refused.
 * - An open dialog or popup ([isScreen] false) gets one more entry, so back closes it first.
 *
 * @param backStack the app's current back stack.
 * @param restore shows a back stack the browser history stored.
 * @param awaitFrame waits for the next frame: dialogs are looked at after it, because screens
 *   being replaced briefly look like dialogs; the app's answer to a back after two of them.
 * @param onUserAgentTransition called before a back the browser has animated already.
 */
internal class BrowserHistoryInput(
    private val history: BrowserHistory,
    private val backStack: () -> List<NavKey>,
    private val restore: (List<NavKey>) -> Unit,
    private val scope: CoroutineScope,
    private val awaitFrame: suspend () -> Unit,
    private val isScreen: (NavigationEventInfo) -> Boolean,
    private val onUserAgentTransition: () -> Unit,
) : NavigationEventInput() {

    /** The entry the browser shows once the queued [operations] are done. */
    private var entry = HistoryEntry.first(emptyList())

    /** Changes of the browser history, run in order; a move waits for the browser's arrival. */
    private val operations = ArrayDeque<Operation>()

    /** Index of the entry a move of this input is going to; no user action arrives there. */
    private var awaitedArrival: Int? = null

    /** A back stack this input shows because the browser moved, no change of the app. */
    private var restoring: List<NavKey>? = null

    /** The app's answer to a browser back is looked at once this finishes. */
    private var browserBack: Job? = null

    /** Whether the dispatcher reports a dialog or popup on top of the screen. */
    private var showsOverlay = false

    /** Where the browser is once the operations run so far have arrived. */
    private var browserIndex = 0

    private var popStateJob: Job? = null
    private var overlayJob: Job? = null
    private var arrivalJob: Job? = null

    override fun onAdded(dispatcher: NavigationEventDispatcher) {
        // Undispatched, so no pop state is missed from here on
        popStateJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            history.popStates.collect(::onPopState)
        }
        val stack = backStack()
        val restored = history.current
        if (restored == null) {
            entry = HistoryEntry.first(stack)
            history.replaceState(entry)
        } else {
            // A reload stays on its entry: on a dialog's entry the dialog is gone, and a back
            // stack the app could not restore (another login) returns to the matching entry
            entry = restored
            browserIndex = restored.index
            if (restored.isOverlay) {
                entry = restored.withoutOverlay()
                enqueue(Operation.Go(entry.index))
            }
            applyAppChange(stack)
        }
        run()
    }

    override fun onRemoved() {
        popStateJob?.cancel()
        overlayJob?.cancel()
        arrivalJob?.cancel()
        browserBack?.cancel()
        operations.clear()
        awaitedArrival = null
    }

    override fun onHistoryChanged(history: NavigationEventHistory) {
        val current = history.mergedHistory.getOrNull(history.currentIndex)
        showsOverlay = current != null && !isScreen(current)
        overlayJob?.cancel()
        overlayJob = scope.launch {
            awaitFrame()
            syncOverlay()
        }
    }

    /** Called with every new back stack of the app. */
    fun onBackStackChanged(stack: List<NavKey>) {
        if (stack == restoring) {
            restoring = null
            return
        }
        // Looked at together with the rest of the app's answer
        if (browserBack != null) return
        applyAppChange(stack)
        run()
    }

    private fun syncOverlay() {
        if (browserBack != null) return
        if (showsOverlay && !entry.isOverlay) {
            entry = entry.withOverlay()
            enqueue(Operation.Push(entry))
        } else if (!showsOverlay && entry.isOverlay) {
            // Closed in the app, e.g. by its buttons
            entry = entry.withoutOverlay()
            enqueue(Operation.Go(entry.index))
        }
        run()
    }

    /** Moves [entry] to where [stack] belongs after the app changed its back stack. */
    private fun applyAppChange(stack: List<NavKey>) {
        if (stack == entry.stack) return
        if (entry.isOverlay) {
            // The dialog's entry goes, its screen changes
            entry = entry.withoutOverlay()
            enqueue(Operation.Go(entry.index))
        }
        val old = entry.stack
        val earlier = entry.trail.withIndex().lastOrNull { (index, size) ->
            index < entry.index && size == stack.size
        }?.index
        when {
            stack.size > old.size -> {
                entry = entry.next(stack)
                enqueue(Operation.Push(entry))
            }

            stack.size < old.size && earlier != null -> {
                // Back to the entry of as many screens, the later ones stay for forward
                entry = HistoryEntry(stack, entry.trail.take(earlier + 1))
                enqueue(Operation.Go(entry.index))
                enqueue(Operation.Replace(entry))
            }

            else -> {
                entry = entry.showing(stack)
                enqueue(Operation.Replace(entry))
            }
        }
    }

    private fun onPopState(popState: PopState) {
        val arrived = popState.entry
        val awaited = awaitedArrival
        if (awaited != null) {
            if (arrived?.index == awaited) {
                awaitedArrival = null
                arrivalJob?.cancel()
                run()
                return
            }
            // The user moved while the browser was still busy with a move of this input
            awaitedArrival = null
            arrivalJob?.cancel()
            operations.clear()
        }
        // Entries of other pages, before the app's first one
        if (arrived == null) return
        browserIndex = arrived.index
        if (arrived.index == entry.index) return

        if (arrived.index == entry.index - 1) {
            onBrowserBack(arrived, popState.hasUserAgentTransition)
        } else {
            onBrowserJump(arrived)
        }
    }

    /** Hands a back of the browser to the app, which decides where it goes like on Android. */
    private fun onBrowserBack(arrived: HistoryEntry, hasUserAgentTransition: Boolean) {
        entry = arrived
        browserBack?.cancel()
        browserBack = scope.launch {
            repeat(ANSWER_FRAMES) { awaitFrame() }
            browserBack = null
            applyAppChange(backStack())
            syncOverlay()
        }
        if (hasUserAgentTransition) onUserAgentTransition()
        dispatchOnBackCompleted()
    }

    /** Forward, or back by several entries at once: shows what the entry stored. */
    private fun onBrowserJump(arrived: HistoryEntry) {
        val current = backStack()
        if (arrived.stack.firstOrNull() != current.firstOrNull()) {
            // Another login state, e.g. a screen before a logout
            enqueue(Operation.Go(entry.index))
            run()
            return
        }
        entry = arrived
        if (arrived.isOverlay) {
            // Its dialog cannot open again, the entry becomes its screen's
            entry = arrived.showing(arrived.stack)
            enqueue(Operation.Replace(entry))
        }
        if (arrived.stack != current) {
            restoring = arrived.stack
            restore(arrived.stack)
        }
        run()
    }

    private fun enqueue(operation: Operation) {
        operations.addLast(operation)
    }

    /** Runs the queued operations until a move has to wait for the browser. */
    private fun run() {
        while (awaitedArrival == null) {
            when (val operation = operations.removeFirstOrNull() ?: return) {
                is Operation.Push -> {
                    history.pushState(operation.entry)
                    browserIndex = operation.entry.index
                }

                is Operation.Replace -> history.replaceState(operation.entry)
                is Operation.Go -> go(operation.index)
            }
        }
    }

    private fun go(index: Int) {
        val delta = index - browserIndex
        browserIndex = index
        if (delta == 0) return
        awaitedArrival = index
        history.go(delta)
        // Browsers ignore moves past the end of the history without telling
        arrivalJob?.cancel()
        arrivalJob = scope.launch {
            delay(ARRIVAL_TIMEOUT)
            if (awaitedArrival == index) {
                awaitedArrival = null
                run()
            }
        }
    }

    /** A change of the browser history. */
    private sealed interface Operation {
        data class Push(val entry: HistoryEntry) : Operation
        data class Replace(val entry: HistoryEntry) : Operation
        data class Go(val index: Int) : Operation
    }

    private companion object {
        val ARRIVAL_TIMEOUT = 1.seconds

        // The back stack changes before the frame that composes it reports the new history
        const val ANSWER_FRAMES = 2
    }
}
