package com.patrickzedler.grocy.apps.shared

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NotificationGroupTest {

    private val chores = ShownNotification(2, "daily_chores", "Chores", 0x112233)
    private val tasks = ShownNotification(3, "daily_tasks", "Tasks", 0x445566)
    private val shopping = ShownNotification(1000, "shopping_list_changes", "Shopping list", 0)

    @Test
    fun oneNotificationNeedsNoSummary() {
        assertNull(groupSummaryOf(listOf(chores)))
    }

    @Test
    fun twoNotificationsGetASummaryOnTheFirstOnesChannel() {
        val summary = groupSummaryOf(listOf(tasks, chores))

        assertEquals(GroupSummary("daily_chores", 0x112233, listOf("Chores", "Tasks")), summary)
    }

    @Test
    fun theNotificationGoingAwayNoLongerCounts() {
        assertNull(groupSummaryOf(listOf(chores, tasks), goneId = tasks.id))
        assertEquals(
            listOf("Chores", "Shopping list"),
            groupSummaryOf(listOf(chores, tasks, shopping), goneId = tasks.id)?.titles,
        )
    }

    @Test
    fun manifestDeclaresTheReceiverOfSwipedNotifications() {
        val manifest = File("src/androidMain/AndroidManifest.xml").readText()

        assertTrue("apps.shared.NotificationGroupReceiver\"\n      android:exported=\"false\"" in
            manifest)
    }
}
