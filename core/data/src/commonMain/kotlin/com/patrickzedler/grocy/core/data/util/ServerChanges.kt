package com.patrickzedler.grocy.core.data.util

import com.patrickzedler.grocy.core.database.GROCY_DATABASE_VERSION
import com.patrickzedler.grocy.core.database.GrocyDatabase
import com.patrickzedler.grocy.core.database.ServerValueEntity
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.text.todayEpochDay
import com.patrickzedler.grocy.core.network.GrocyApi
import com.patrickzedler.grocy.core.network.GrocyApiException
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.completeWith
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Lets downloads skip what did not change: Grocy moves its database's change time with every
 * change (not with the use of an API key or session), so one small request tells whether a
 * download would bring anything new.
 *
 * A download only skips inside [SkipUnchanged], which a screen sets when it opens; pulling to
 * refresh, saving and the background work always download. What the server computes from the
 * day (due dates, the calendar) is downloaded again on another day.
 */
class ServerChanges(
    private val api: GrocyApi,
    private val database: GrocyDatabase,
    private val today: () -> Long = ::todayEpochDay,
) {

    private val mutex = Mutex()

    // One request for downloads that start together, e.g. the parts of the calendar
    private var pending: CompletableDeferred<String?>? = null

    // Downloads of [download]'s onlyOncePerProcess kind that ran since the app started
    private val downloadedThisProcess = mutableSetOf<String>()

    /**
     * Runs [download] unless it is skippable ([SkipUnchanged]) and the server did not change since
     * it last ran completely for [key] (with its arguments, e.g. a journal's start). With
     * [oncePerProcess] it runs at least once per app start, for what Grocy keeps outside its
     * database (config.php, its version).
     *
     * @throws GrocyApiException.Unreachable when the server cannot be reached.
     */
    suspend fun download(
        key: String,
        connection: ServerConnection,
        oncePerProcess: Boolean = false,
        download: suspend () -> Unit,
    ) {
        // Asked before downloading: a change during the download makes the next one run again
        val known = currentCoroutineContext()[KnownChangeTime]?.time
        val state = (known ?: changedTime(connection))
            ?.let { "$GROCY_DATABASE_VERSION $it ${today()}" }
        val storageKey = "$KEY_PREFIX$key"
        val skippable = currentCoroutineContext()[SkipUnchanged] != null && state != null &&
            (!oncePerProcess || mutex.withLock { key in downloadedThisProcess }) &&
            database.masterDataDao().observeServerValue(storageKey).first()?.json == state
        if (skippable) return
        download()
        if (oncePerProcess) mutex.withLock { downloadedThisProcess += key }
        if (state != null) {
            database.masterDataDao().upsertServerValue(ServerValueEntity(storageKey, state))
        }
    }

    // Null when the server refuses it, then everything is downloaded as before
    private suspend fun changedTime(connection: ServerConnection): String? {
        val (request, owner) = mutex.withLock {
            pending?.let { return@withLock it to false }
            CompletableDeferred<String?>().also { pending = it } to true
        }
        if (!owner) return request.await()
        val result = try {
            Result.success(api.dbChangedTime(connection))
        } catch (e: CancellationException) {
            // The others download as if the server had refused
            withContext(NonCancellable) { finish(request, Result.success(null)) }
            throw e
        } catch (e: GrocyApiException.Unreachable) {
            Result.failure(e)
        } catch (_: GrocyApiException) {
            Result.success(null)
        }
        finish(request, result)
        return result.getOrThrow()
    }

    private suspend fun finish(request: CompletableDeferred<String?>, result: Result<String?>) {
        mutex.withLock { pending = null }
        request.completeWith(result)
    }

    /** Set by a screen that opens: its downloads skip what the server did not change. */
    object SkipUnchanged : CoroutineContext.Element, CoroutineContext.Key<SkipUnchanged> {
        override val key: CoroutineContext.Key<*> get() = this
    }

    /**
     * The change time a caller asked for just before, e.g. the widgets' check, so the downloads it
     * starts need no request of their own.
     */
    class KnownChangeTime(val time: String) : CoroutineContext.Element {
        override val key: CoroutineContext.Key<*> get() = Key

        companion object Key : CoroutineContext.Key<KnownChangeTime>
    }

    private companion object {
        const val KEY_PREFIX = "downloaded_state "
    }
}
