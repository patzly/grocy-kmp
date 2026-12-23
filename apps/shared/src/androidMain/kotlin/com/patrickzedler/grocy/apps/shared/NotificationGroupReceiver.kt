package com.patrickzedler.grocy.apps.shared

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** A notification was swiped away: the summary of the group follows what is left. */
class NotificationGroupReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        AndroidNotifier.updateGroupSummary(context, AndroidNotifier.notificationIdOf(intent))
    }
}
