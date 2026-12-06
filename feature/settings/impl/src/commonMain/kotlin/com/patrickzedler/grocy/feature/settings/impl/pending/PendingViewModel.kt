package com.patrickzedler.grocy.feature.settings.impl.pending

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.sync.PendingRepository
import com.patrickzedler.grocy.core.data.util.MINIMUM_LOADING_DURATION
import com.patrickzedler.grocy.core.data.util.withMinimumDuration
import com.patrickzedler.grocy.core.model.sync.PendingChange
import com.patrickzedler.grocy.core.model.sync.PendingOverview
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * The page of what was done offline and waits to be sent: sends it at once, discards a change
 * after asking and hides the executions that were not sent.
 */
internal class PendingViewModel(
    private val pending: PendingRepository,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) : ViewModel() {

    /** What waits and what was discarded, read at app start. */
    val overview: StateFlow<PendingOverview> = pending.overview

    var isSending by mutableStateOf(false)
        private set

    /** The change the user asked to discard, until confirmed or cancelled. */
    var discarding by mutableStateOf<PendingChange?>(null)
        private set

    /** Sends everything that waits, as long as that takes but at least long enough to see. */
    fun sendNow() {
        if (isSending) return
        isSending = true
        viewModelScope.launch {
            withMinimumDuration(MINIMUM_LOADING_DURATION, timeSource) { pending.sendAll() }
            isSending = false
        }
    }

    fun askDiscard(change: PendingChange) {
        discarding = change
    }

    fun cancelDiscard() {
        discarding = null
    }

    fun confirmDiscard() {
        val change = discarding ?: return
        discarding = null
        viewModelScope.launch { pending.discard(change.target) }
    }

    /** The user read the notice about the discarded execution [id]. */
    fun dismiss(id: Long) {
        viewModelScope.launch { pending.dismiss(listOf(id)) }
    }

    fun dismissAll() {
        val ids = overview.value.discarded.map { it.id }
        if (ids.isNotEmpty()) viewModelScope.launch { pending.dismiss(ids) }
    }
}
