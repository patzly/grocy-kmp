package com.patrickzedler.grocy.apps.wear

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.patrickzedler.grocy.core.data.auth.AuthState
import com.patrickzedler.grocy.core.model.sync.PendingOverview
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/**
 * Sends what was done offline once a network is there, also when the app's process has ended
 * since: the system starts it for this. Runs only while something waits, never on a timer.
 */
class WearPendingWorker(
    context: Context,
    parameters: WorkerParameters,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val graph = (applicationContext as? WearApplication)?.graph ?: return Result.success()
        // Logged out the queue waits for the next login, which sends it
        if (graph.auth.authState.first() !is AuthState.LoggedIn) return Result.success()
        graph.pending.sendAll()
        // What the server could not take yet is tried again later, a little later each time
        return if (needsSend(graph.pending.overview.value)) Result.retry() else Result.success()
    }

    companion object {
        /** Asks the system to send the queue as soon as a network is there. */
        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<WearPendingWorker>()
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }

        private const val WORK_NAME = "wear_pending"
        private const val BACKOFF_SECONDS = 30L
    }
}

/** Whether anything done offline still waits for the server. */
internal fun needsSend(overview: PendingOverview): Boolean = overview.changes.isNotEmpty()
