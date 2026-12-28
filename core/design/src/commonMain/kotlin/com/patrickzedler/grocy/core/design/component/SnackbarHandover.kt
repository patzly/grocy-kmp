package com.patrickzedler.grocy.core.design.component

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.mapNotNull

/**
 * A snackbar of a page that closes right after it, shown by the page that follows instead: a
 * purchase from the shopping list leaves at once, and its "Undo" appears there, like Grocy shows
 * the message on the shopping list behind its purchase dialog. [onAction] runs for the action and
 * returns what to show then.
 */
class HandedOverSnackbar(
    val message: String,
    val actionLabel: String? = null,
    val onAction: suspend () -> String? = { null },
)

/** Keeps the last [HandedOverSnackbar] until one page takes it. */
class SnackbarHandover {
    private val pending = MutableStateFlow<HandedOverSnackbar?>(null)

    /** Replaces a snackbar no page took yet, it belongs to an older action. */
    fun handOver(snackbar: HandedOverSnackbar) {
        pending.value = snackbar
    }

    /** The snackbar waiting now, which no other page gets then. */
    fun take(): HandedOverSnackbar? = pending.value?.takeIf { pending.compareAndSet(it, null) }

    /** Every snackbar handed over from now on, each taken from the others like with [take]. */
    val snackbars: Flow<HandedOverSnackbar> = pending.filterNotNull()
        .mapNotNull { snackbar -> snackbar.takeIf { pending.compareAndSet(it, null) } }
}

/** The app's one [SnackbarHandover], shared by all its pages. */
val LocalSnackbarHandover = staticCompositionLocalOf { SnackbarHandover() }

/**
 * Shows handed over snackbars in [snackbarHostState]: the one waiting when the page opens, and
 * with [whileShown] also those handed over later, e.g. by a page beside it.
 */
@Composable
fun HandedOverSnackbarEffect(snackbarHostState: SnackbarHostState, whileShown: Boolean = false) {
    val handover = LocalSnackbarHandover.current
    LaunchedEffect(handover, snackbarHostState, whileShown) {
        if (whileShown) {
            handover.snackbars.collectLatest { snackbarHostState.show(it) }
        } else {
            handover.take()?.let { snackbarHostState.show(it) }
        }
    }
}

private suspend fun SnackbarHostState.show(snackbar: HandedOverSnackbar) {
    val result = showNewestSnackbar(
        message = snackbar.message,
        actionLabel = snackbar.actionLabel,
        withDismissAction = snackbar.actionLabel != null,
        // A booking's message like on its own page
        duration = if (snackbar.actionLabel == null) {
            SnackbarDuration.Short
        } else {
            SnackbarDuration.Long
        },
    )
    if (result == SnackbarResult.ActionPerformed) {
        snackbar.onAction()?.let { showNewestSnackbar(it) }
    }
}
