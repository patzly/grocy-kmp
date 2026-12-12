package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/** Whether the browser may load: its proxy is set up, or there is none to set up. */
internal sealed interface BrowserState {
    data object Preparing : BrowserState

    data object Ready : BrowserState

    /** The app sends requests through a proxy this device's WebView cannot use. */
    data object ProxyUnsupported : BrowserState
}

/**
 * Keeps the browser of a login with its page and session while the activity is recreated
 * (rotating, folding, a new window size), so a half typed login stays. Its [close] cleans up
 * once the browser really closes, or when the screen is gone.
 */
internal class BrowserLoginHolder<V : Any>(private val destroy: (V) -> Unit) : ViewModel() {
    var state by mutableStateOf<BrowserState>(BrowserState.Preparing)
    var progress by mutableFloatStateOf(0f)

    /** The callback of the dialog shown now, not of the one before the activity was recreated. */
    var onServerPage: (String) -> Unit = {}

    /** The browser, null until [view] created it. */
    var current: V? = null
        private set
    private var cleanUp: (() -> Unit)? = null

    /** Runs [prepare] once per browser; what it returns runs on [close]. */
    fun prepare(prepare: () -> () -> Unit) {
        if (cleanUp == null) cleanUp = prepare()
    }

    /** The kept browser, or a new one from [create]. */
    fun view(create: () -> V): V = current ?: create().also { current = it }

    /** Destroys the browser and cleans up its session; the next [view] starts anew. */
    fun close() {
        current?.let(destroy)
        current = null
        cleanUp?.invoke()
        cleanUp = null
        state = BrowserState.Preparing
        progress = 0f
    }

    override fun onCleared() {
        close()
    }
}
