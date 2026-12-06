package com.patrickzedler.grocy.apps.wear

import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.start_shopping_list_undone
import com.patrickzedler.grocy.core.resources.wear_area_off
import com.patrickzedler.grocy.core.resources.wear_due_today
import com.patrickzedler.grocy.core.resources.wear_login_waiting
import com.patrickzedler.grocy.core.resources.wear_overdue
import com.patrickzedler.grocy.core.wear.WearComplicationState
import com.patrickzedler.grocy.core.wear.WearSection
import com.patrickzedler.grocy.core.wear.WearSectionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource

class ComplicationTextsTest {

    private val plurals = mapOf(
        Res.plurals.start_shopping_list_undone to "to buy",
        Res.plurals.wear_overdue to "overdue",
        Res.plurals.wear_due_today to "due today",
    )
    private val strings = mapOf(
        Res.string.wear_login_waiting to "Open Grocy on your phone",
        Res.string.wear_area_off to "Switched off on the server",
    )

    private fun texts(state: WearComplicationState, title: String = "Due today") =
        complicationTexts(
            state = state,
            title = title,
            plural = { text: PluralStringResource, count: Int -> "$count ${plurals[text]}" },
            string = { text: StringResource -> strings[text].orEmpty() },
        )

    @Test
    fun theNumberStandsAloneAndTheScreenReaderHearsTheStartPagesSentences() {
        val state = WearComplicationState.Shown(
            section = WearSection.CHORES,
            status = WearSectionStatus.Due(overdue = 1, dueToday = 2, dueSoon = 0),
            count = 3,
        )

        assertEquals(
            ComplicationTexts(short = "3", description = "Due today, 1 overdue, 2 due today"),
            texts(state),
        )
    }

    @Test
    fun theShoppingListSaysWhatIsLeftToBuy() {
        val state = WearComplicationState.Shown(
            section = WearSection.SHOPPING_LIST,
            status = WearSectionStatus.ToBuy(4),
            count = 4,
        )

        assertEquals("Shopping list, 4 to buy", texts(state, "Shopping list").description)
    }

    @Test
    fun withoutNumberTheComplicationShowsADash() {
        val state = WearComplicationState.Shown(
            section = WearSection.CHORES,
            status = WearSectionStatus.Unknown,
            count = null,
        )

        assertEquals(ComplicationTexts(short = "–", description = "Due today"), texts(state))
    }

    @Test
    fun loggedOutOrSwitchedOffTheScreenReaderHearsWhy() {
        assertEquals(
            ComplicationTexts("–", "Due today, Open Grocy on your phone"),
            texts(WearComplicationState.LoggedOut),
        )
        assertEquals(
            ComplicationTexts("–", "Due today, Switched off on the server"),
            texts(WearComplicationState.Unavailable),
        )
    }
}
