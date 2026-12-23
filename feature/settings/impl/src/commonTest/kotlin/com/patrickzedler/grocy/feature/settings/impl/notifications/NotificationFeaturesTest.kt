package com.patrickzedler.grocy.feature.settings.impl.notifications

import com.patrickzedler.grocy.core.model.notifications.NotificationKind
import com.patrickzedler.grocy.core.model.notifications.ShoppingListNotificationSettings
import com.patrickzedler.grocy.core.model.notifications.ShoppingListNotificationType
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.notifications_off
import com.patrickzedler.grocy.core.resources.notifications_shopping_when_added
import com.patrickzedler.grocy.core.resources.notifications_shopping_when_both
import com.patrickzedler.grocy.core.resources.notifications_shopping_when_checked_off
import kotlin.test.Test
import kotlin.test.assertEquals

class NotificationFeaturesTest {

    @Test
    fun theShoppingListsComeRightBelowTheStock() {
        val kinds = listOf(NotificationKind.STOCK, NotificationKind.CHORES)

        assertEquals(
            listOf(NotificationKind.STOCK, null, NotificationKind.CHORES),
            featureEntries(kinds, hasShoppingList = true),
        )
    }

    @Test
    fun withoutShoppingListsOrStockThereIsNoShoppingListItem() {
        assertEquals(
            listOf(NotificationKind.STOCK, NotificationKind.TASKS),
            featureEntries(
                listOf(NotificationKind.STOCK, NotificationKind.TASKS),
                hasShoppingList = false,
            ),
        )
        // The shopping lists' notifications belong to the stock, which the server turned off
        assertEquals(
            listOf(NotificationKind.TASKS),
            featureEntries(listOf(NotificationKind.TASKS), hasShoppingList = true),
        )
    }

    @Test
    fun theShoppingListsItemTellsWhatNotifies() {
        fun summary(vararg types: ShoppingListNotificationType) =
            shoppingListSummary(ShoppingListNotificationSettings(enabled = types.toSet()))

        assertEquals(Res.string.notifications_off, summary())
        assertEquals(
            Res.string.notifications_shopping_when_added,
            summary(ShoppingListNotificationType.ADDED),
        )
        assertEquals(
            Res.string.notifications_shopping_when_checked_off,
            summary(ShoppingListNotificationType.CHECKED_OFF),
        )
        assertEquals(
            Res.string.notifications_shopping_when_both,
            summary(ShoppingListNotificationType.ADDED, ShoppingListNotificationType.CHECKED_OFF),
        )
    }

    @Test
    fun aDialogShowsTheSwitchAloneWhileTheNotificationIsOff() {
        assertEquals(1, kindItemCount(enabled = false, topics = 4, canOnlyMine = true))
        // The switch, the time, the topics and showing now
        assertEquals(7, kindItemCount(enabled = true, topics = 4, canOnlyMine = false))
        assertEquals(6, kindItemCount(enabled = true, topics = 2, canOnlyMine = true))
    }
}
