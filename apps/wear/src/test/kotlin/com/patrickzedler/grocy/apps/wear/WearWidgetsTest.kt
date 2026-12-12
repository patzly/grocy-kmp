package com.patrickzedler.grocy.apps.wear

import androidx.glance.wear.core.ContainerInfo
import com.patrickzedler.grocy.core.wear.WearSection
import com.patrickzedler.grocy.core.wear.WearAreaWidget
import com.patrickzedler.grocy.core.wear.WearWidgetTarget
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WearWidgetsTest {

    @Test
    fun aSmallWidgetShowsNoItems() {
        val layout = widgetLayoutOf(ContainerInfo.CONTAINER_TYPE_SMALL, heightDp = 60f)

        assertEquals(WidgetLayout(WidgetKind.SMALL, items = 0), layout)
    }

    @Test
    fun aLargeWidgetShowsTheItemsThatFitBelowNameAndCounts() {
        val small = widgetLayoutOf(ContainerInfo.CONTAINER_TYPE_LARGE, heightDp = 104f)
        val large = widgetLayoutOf(ContainerInfo.CONTAINER_TYPE_LARGE, heightDp = 136f)

        assertEquals(WidgetLayout(WidgetKind.LARGE, items = 1), small)
        assertEquals(WidgetLayout(WidgetKind.LARGE, items = 2), large)
    }

    @Test
    fun fullScreenHasRoomForMoreItemsButNeverMoreThanThree() {
        val fullScreen = widgetLayoutOf(ContainerInfo.CONTAINER_TYPE_TILE_COMPAT, heightDp = 132f)
        val tall = widgetLayoutOf(ContainerInfo.CONTAINER_TYPE_TILE_COMPAT, heightDp = 400f)

        assertEquals(WidgetLayout(WidgetKind.FULL_SCREEN, items = 3), fullScreen)
        assertEquals(WidgetLayout(WidgetKind.FULL_SCREEN, items = 3), tall)
    }

    @Test
    fun aWidgetTooLowForItemsShowsOnlyTheCounts() {
        val layout = widgetLayoutOf(ContainerInfo.CONTAINER_TYPE_LARGE, heightDp = 30f)

        assertEquals(0, layout.items)
    }

    @Test
    fun everyTargetHasItsOwnIntent() {
        val targets = listOf(
            WearWidgetTarget(WearSection.CHORES),
            WearWidgetTarget(WearSection.CHORES, 1),
            WearWidgetTarget(WearSection.CHORES, 11),
            WearWidgetTarget(WearSection.TASKS, 1),
        )

        assertEquals(targets.size, targets.map { it.key }.toSet().size)
    }

    @Test
    fun everyAreaHasItsOwnWidgetClass() {
        val classes = WearAreaWidget.entries.map { it.glanceWidget()::class }

        // The system finds a widget's service by its class, a shared one would update the others
        assertEquals(WearAreaWidget.entries.size, classes.toSet().size)
    }

    @Test
    fun aLoggedOutCardOrFullScreenWidgetAsksToLogIn() {
        assertTrue(showsLoginButton(WidgetKind.LARGE, isLoggedOut = true))
        assertTrue(showsLoginButton(WidgetKind.FULL_SCREEN, isLoggedOut = true))
    }

    @Test
    fun aSmallOrLoggedInWidgetHasNoLoginButton() {
        assertFalse(showsLoginButton(WidgetKind.SMALL, isLoggedOut = true))
        assertFalse(showsLoginButton(WidgetKind.LARGE, isLoggedOut = false))
    }

    @Test
    fun onlyAFullScreenWidgetIsOnBlack() {
        assertTrue(widgetBackgroundIsBlack(WidgetKind.FULL_SCREEN))
        assertFalse(widgetBackgroundIsBlack(WidgetKind.SMALL))
        assertFalse(widgetBackgroundIsBlack(WidgetKind.LARGE))
    }
}
