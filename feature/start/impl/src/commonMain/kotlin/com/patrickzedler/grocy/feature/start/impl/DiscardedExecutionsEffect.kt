package com.patrickzedler.grocy.feature.start.impl

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.patrickzedler.grocy.core.design.component.showNewestSnackbar
import com.patrickzedler.grocy.core.model.sync.DiscardedExecution
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.pending_discarded_message
import com.patrickzedler.grocy.core.resources.pending_discarded_messages
import com.patrickzedler.grocy.core.resources.pending_not_sent_messages
import com.patrickzedler.grocy.core.resources.pending_refused_message
import com.patrickzedler.grocy.core.resources.pending_show
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString

/**
 * Tells once when executions tracked offline were not sent because someone else tracked them
 * meanwhile or the server refused them, with "Show" opening the page of pending changes, where
 * they stay until hidden.
 */
@Composable
internal fun DiscardedExecutionsEffect(
    discarded: List<DiscardedExecution>,
    snackbarHostState: SnackbarHostState,
    onShowClick: () -> Unit,
) {
    // The newest one told about, so a recreated screen does not tell again
    var told by rememberSaveable { mutableLongStateOf(0L) }
    val news = discardedNews(discarded, told)
    LaunchedEffect(news) {
        if (news.isEmpty()) return@LaunchedEffect
        told = news.maxOf { it.id }
        val name = news.singleOrNull()?.name
        val anyRefused = news.any { it.serverLastTracked == null }
        val message = if (name != null) {
            getString(
                if (anyRefused) {
                    Res.string.pending_refused_message
                } else {
                    Res.string.pending_discarded_message
                },
                name,
            )
        } else {
            getPluralString(
                if (anyRefused) {
                    Res.plurals.pending_not_sent_messages
                } else {
                    Res.plurals.pending_discarded_messages
                },
                news.size,
                news.size,
            )
        }
        val result = snackbarHostState.showNewestSnackbar(
            message = message,
            actionLabel = getString(Res.string.pending_show),
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) onShowClick()
    }
}

/** The discarded executions newer than [toldId], the newest one told about before. */
internal fun discardedNews(
    discarded: List<DiscardedExecution>,
    toldId: Long,
): List<DiscardedExecution> = discarded.filter { it.id > toldId }
