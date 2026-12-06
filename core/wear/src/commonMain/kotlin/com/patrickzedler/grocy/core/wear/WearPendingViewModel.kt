package com.patrickzedler.grocy.core.wear

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.sync.PendingRepository
import com.patrickzedler.grocy.core.data.util.MINIMUM_LOADING_DURATION
import com.patrickzedler.grocy.core.data.util.withMinimumDuration
import com.patrickzedler.grocy.core.model.sync.PendingChange
import com.patrickzedler.grocy.core.model.sync.PendingOverview
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * What was done offline and waits to be sent, for the card of the start page and its list: like
 * the phone's page, it sends everything at once, discards a change after asking and hides the
 * executions that were not sent.
 */
class WearPendingViewModel(
    private val pending: PendingRepository,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) : ViewModel() {

    /** What waits and what was discarded, kept current from the start of the process. */
    val overview: StateFlow<PendingOverview> = pending.overview

    private val mutableIsSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = mutableIsSending.asStateFlow()

    private val mutableDiscarding = MutableStateFlow<PendingChange?>(null)

    /** The change the user asked to discard, until confirmed or cancelled. */
    val discarding: StateFlow<PendingChange?> = mutableDiscarding.asStateFlow()

    /** Sends everything that waits, as long as that takes but at least long enough to see. */
    fun sendNow() {
        if (mutableIsSending.value) return
        mutableIsSending.value = true
        viewModelScope.launch {
            withMinimumDuration(MINIMUM_LOADING_DURATION, timeSource) { pending.sendAll() }
            mutableIsSending.value = false
        }
    }

    fun askDiscard(change: PendingChange) {
        mutableDiscarding.value = change
    }

    fun cancelDiscard() {
        mutableDiscarding.value = null
    }

    fun confirmDiscard() {
        val change = mutableDiscarding.value ?: return
        mutableDiscarding.value = null
        viewModelScope.launch { pending.discard(change.target) }
    }

    /** The user read the notice about the discarded execution [id]. */
    fun dismiss(id: Long) {
        viewModelScope.launch { pending.dismiss(listOf(id)) }
    }
}
