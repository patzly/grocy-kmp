package com.patrickzedler.grocy.apps.wear

import androidx.compose.ui.text.SpanStyle
import androidx.wear.compose.material3.ColorScheme
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.start_shopping_list_undone
import com.patrickzedler.grocy.core.resources.wear_due_soon
import com.patrickzedler.grocy.core.resources.wear_due_today
import com.patrickzedler.grocy.core.resources.wear_expired
import com.patrickzedler.grocy.core.resources.wear_overdue
import com.patrickzedler.grocy.core.wear.WearSectionStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource

class WearAreaTextsTest {

    private val plurals = mapOf(
        Res.plurals.start_shopping_list_undone to "to buy",
        Res.plurals.wear_overdue to "overdue",
        Res.plurals.wear_due_today to "today",
        Res.plurals.wear_due_soon to "soon",
        Res.plurals.wear_expired to "expired",
    )

    private fun parts(status: WearSectionStatus) = markedAreaStatusParts(
        status = status,
        plural = { text: PluralStringResource, count: Int -> "$count ${plurals[text]}" },
        string = { _: StringResource -> "" },
    )

    @Test
    fun dueCountsAreMarkedByHowUrgentTheyAre() {
        val parts = parts(WearSectionStatus.Due(overdue = 1, dueToday = 2, dueSoon = 3))

        assertEquals(
            listOf(
                StatusPart("1 overdue", StatusMark.OVERDUE),
                StatusPart("2 today", StatusMark.DUE_TODAY),
                StatusPart("3 soon", StatusMark.DUE_SOON),
            ),
            parts,
        )
    }

    @Test
    fun expiredProductsAreAsUrgentAsOverdueOnes() {
        val parts = parts(WearSectionStatus.DueProducts(expired = 1, overdue = 0, dueSoon = 2))

        assertEquals(
            listOf(
                StatusPart("1 expired", StatusMark.OVERDUE),
                StatusPart("2 soon", StatusMark.DUE_SOON),
            ),
            parts,
        )
    }

    @Test
    fun theShoppingListIsNeverUrgent() {
        assertEquals(listOf(StatusPart("4 to buy")), parts(WearSectionStatus.ToBuy(4)))
    }

    @Test
    fun theLineColorsOnlyTheUrgentParts() {
        val colors = wearStatusColors(ColorScheme())
        val parts = listOf(
            StatusPart("4 to buy"),
            StatusPart("1 overdue", StatusMark.OVERDUE),
            StatusPart("3 soon", StatusMark.DUE_SOON),
        )

        val line = statusLine(parts, colors)

        assertEquals("4 to buy · 1 overdue · 3 soon", line.text)
        assertEquals(
            listOf(
                SpanStyle(color = colors.overdue.color) to "1 overdue",
                SpanStyle(color = colors.dueSoon.color) to "3 soon",
            ),
            line.spanStyles.map { it.item to line.text.substring(it.start, it.end) },
        )
    }
}
