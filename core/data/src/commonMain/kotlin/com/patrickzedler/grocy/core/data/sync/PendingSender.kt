package com.patrickzedler.grocy.core.data.sync

import com.patrickzedler.grocy.core.model.sync.SyncState
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** How often queued changes are tried again while the device keeps its network. */
object PendingRetry {
    /** The wait after the first failed attempt, doubled with every further one. */
    val FIRST_DELAY = 15.seconds

    /** The longest wait between two attempts. */
    val MAX_DELAY = 5.minutes
}

/**
 * Sends a repository's queue of changes made offline in the background: when asked (a change,
 * the app's start), whenever the device gets a network ([networkAvailable]) and, while an attempt
 * left something unsent ([failing]), by itself after [firstRetryDelay], doubled up to
 * [PendingRetry.MAX_DELAY]; null never retries by itself.
 *
 * @param scope the app's scope, so leaving a screen never stops sending.
 * @param send sends what is queued; throws [GrocyApiException] when the server cannot take it now.
 */
internal class PendingSender(
    private val scope: CoroutineScope,
    networkAvailable: Flow<Unit>,
    firstRetryDelay: Duration?,
    failing: Flow<Boolean>,
    private val send: suspend () -> Unit,
) {
    init {
        scope.launch { networkAvailable.collect { sendInBackground() } }
        // Also where the network stays but the server was down, ever less often
        if (firstRetryDelay != null) {
            scope.launch { retryWhileFailing(failing, firstRetryDelay) }
        }
    }

    /** Sends the queue in the background; offline it waits. */
    fun sendInBackground() {
        scope.launch { sendNow() }
    }

    /** Sends the queue and returns once that is done or failed; offline it waits. */
    suspend fun sendNow() {
        ignoringServerErrors { send() }
    }

    private suspend fun retryWhileFailing(failing: Flow<Boolean>, firstDelay: Duration) {
        failing.distinctUntilChanged().collectLatest { isFailing ->
            var wait = firstDelay
            while (isFailing) {
                delay(wait)
                sendInBackground()
                wait = (wait * 2).coerceAtMost(PendingRetry.MAX_DELAY)
            }
        }
    }
}

/**
 * The queued changes, by key [K], whose last attempt failed; they show as [SyncState.FAILED]
 * until they are sent or changed again. Kept in memory: after a restart they are sending until
 * tried.
 */
internal class PendingFailures<K> {
    private val failed = MutableStateFlow(emptySet<K>())

    /** Whether something waits for another attempt. */
    val isFailing: Flow<Boolean> = failed.map { it.isNotEmpty() }

    /** The sync state of every key in [pending]. */
    fun states(pending: Flow<Collection<K>>): Flow<Map<K, SyncState>> =
        combine(pending, failed) { keys, failed ->
            keys.associateWith { if (it in failed) SyncState.FAILED else SyncState.SENDING }
        }

    /** A new choice for [key] is being sent, whatever happened to the last one. */
    fun clear(key: K) {
        failed.update { it - key }
    }

    /**
     * Replays [pending] in order: each is sent with [send] and then forgotten with [remove]. One
     * the server rejects for good (a 4xx, e.g. removed by someone else) is forgotten too;
     * offline or a server error marks it and all after it failed and rethrows, they wait for the
     * next attempt. Returns whether there was anything to send.
     */
    suspend fun <E> replay(
        pending: List<E>,
        key: (E) -> K,
        send: suspend (E) -> Unit,
        remove: suspend (E) -> Unit,
    ): Boolean {
        for ((index, entry) in pending.withIndex()) {
            try {
                send(entry)
            } catch (e: GrocyApiException) {
                if (!e.isRejectedForGood) {
                    failed.update { failed -> failed + pending.drop(index).map(key) }
                    throw e
                }
            }
            remove(entry)
            clear(key(entry))
        }
        return pending.isNotEmpty()
    }
}

/** Grocy refused it and will keep refusing it, unlike a server that may recover. */
internal val GrocyApiException.isRejectedForGood: Boolean
    get() = this is GrocyApiException.HttpError && statusCode < HTTP_SERVER_ERROR

/**
 * Runs [block] at once; null when the server cannot take it now (offline or a server error), so
 * the caller queues it instead. Every other failure is thrown, e.g. a rejected API key.
 */
internal suspend fun <T : Any> sendingWhileReachable(block: suspend () -> T): T? = try {
    block()
} catch (e: GrocyApiException) {
    // A redirect stays until the user enters the new address, the actions wait for it
    val isTemporary = e is GrocyApiException.Unreachable ||
        e is GrocyApiException.Redirected ||
        (e is GrocyApiException.HttpError && e.statusCode >= HTTP_SERVER_ERROR)
    if (!isTemporary) throw e
    null
}

/** Runs [block]; a server that cannot be reached or refuses leaves things for later. */
internal suspend fun ignoringServerErrors(block: suspend () -> Unit) {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: GrocyApiException) {
        // The next attempt tries again
    }
}

private const val HTTP_SERVER_ERROR = 500
