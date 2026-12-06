package com.patrickzedler.grocy.core.wear

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.model.sync.TrackedExecution
import com.patrickzedler.grocy.core.model.text.grocyDateTimeOf
import com.patrickzedler.grocy.core.model.text.localNowMillis
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The list of chores or batteries: what is due, the rest under "Show all", and Grocy's "Assigned
 * to me" while the server assigns. Downloads the area when it opens; offline the stored list
 * stays.
 */
class WearDueListViewModel(
    private val source: WearDueSource,
    private val now: () -> String = { grocyDateTimeOf(localNowMillis()) },
) : ViewModel() {

    private val showAll = MutableStateFlow(false)
    private val onlyMine = MutableStateFlow(false)

    // Null until the first download answered, then whether it worked
    private val downloaded = MutableStateFlow<Boolean?>(null)

    val state: StateFlow<WearDueListState> = combine(
        source.data,
        showAll,
        onlyMine,
        downloaded,
    ) { data, showAll, onlyMine, downloaded ->
        val empty = data.items.isEmpty()
        wearDueList(data, now(), showAll, onlyMine).copy(
            isLoading = empty && downloaded == null,
            isFailed = empty && downloaded == false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = WearDueListState(),
    )

    init {
        viewModelScope.launch {
            downloaded.value = attempt { source.refresh() }
        }
    }

    fun setShowAll(showAll: Boolean) {
        this.showAll.value = showAll
    }

    fun setOnlyMine(onlyMine: Boolean) {
        this.onlyMine.value = onlyMine
    }
}

/** What a booking on the detail page did, for its confirmation. */
enum class WearDueEvent { TRACKED, SKIPPED, UNDONE, TRACK_FAILED, UNDO_FAILED }

/**
 * The detail page of chore or battery [id]: its overview card, Grocy's main button and "Skip",
 * then "Undo" of that booking until the page is left, also while it is still queued.
 */
class WearDueDetailViewModel(
    private val source: WearDueSource,
    private val id: Int,
    private val now: () -> String = { grocyDateTimeOf(localNowMillis()) },
) : ViewModel() {

    /** Null while loading or when the item is gone. */
    val detail: StateFlow<WearDueDetail?> = source.detail(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    private val tracked = MutableStateFlow<TrackedExecution?>(null)

    /** The booking made on this page can be taken back. */
    val canUndo: StateFlow<Boolean> = tracked
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val mutableIsBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = mutableIsBusy.asStateFlow()

    private val mutableEvent = MutableStateFlow<WearDueEvent?>(null)

    /** What the last booking did, until [onEventShown]. */
    val event: StateFlow<WearDueEvent?> = mutableEvent.asStateFlow()

    init {
        // The card of the server; without it the page shows what the list knows
        viewModelScope.launch { attempt { source.refreshDetail(id) } }
    }

    /** Grocy's main button, or [skipped] its "Skip"; one booking at a time. */
    fun track(skipped: Boolean) {
        val item = detail.value?.item ?: return
        busy {
            val ok = attempt { tracked.value = source.track(item, skipped, now()) }
            mutableEvent.value = when {
                !ok -> WearDueEvent.TRACK_FAILED
                skipped -> WearDueEvent.SKIPPED
                else -> WearDueEvent.TRACKED
            }
        }
    }

    /** Takes back the booking of this page: Grocy's undo, or forgetting it while queued. */
    fun undo() {
        val booking = tracked.value ?: return
        busy {
            val ok = attempt { source.undo(booking, id) }
            if (ok) tracked.value = null
            mutableEvent.value = if (ok) WearDueEvent.UNDONE else WearDueEvent.UNDO_FAILED
        }
    }

    fun onEventShown() {
        mutableEvent.value = null
    }

    private fun busy(block: suspend () -> Unit) {
        if (mutableIsBusy.value) return
        mutableIsBusy.value = true
        viewModelScope.launch {
            block()
            mutableIsBusy.value = false
        }
    }
}

/** Runs [block], false when the server could not be reached or rejected it. */
private suspend fun attempt(block: suspend () -> Unit): Boolean = try {
    block()
    true
} catch (e: CancellationException) {
    throw e
} catch (_: GrocyApiException) {
    false
}

private const val STOP_TIMEOUT_MILLIS = 5_000L
