package com.patrickzedler.grocy.feature.masterdata.impl.objects

import com.patrickzedler.grocy.core.model.masterdata.ChorePeriodType
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.chore_every_days
import com.patrickzedler.grocy.core.resources.chore_every_weeks
import com.patrickzedler.grocy.core.resources.chore_period_adaptive
import com.patrickzedler.grocy.core.resources.chore_period_daily
import kotlin.test.Test
import kotlin.test.assertEquals

class ChorePeriodTextTest {

    @Test
    fun anIntervalAboveOneIsShownInsteadOfThePeriodType() {
        val text = chorePeriodText(ChorePeriodType.DAILY, interval = 3)

        assertEquals(ChorePeriodText.Every(Res.plurals.chore_every_days, 3), text)
    }

    @Test
    fun anIntervalOfOneShowsThePeriodType() {
        val text = chorePeriodText(ChorePeriodType.DAILY, interval = 1)

        assertEquals(ChorePeriodText.Type(Res.string.chore_period_daily), text)
    }

    @Test
    fun weeksCountInWeeks() {
        val text = chorePeriodText(ChorePeriodType.WEEKLY, interval = 2)

        assertEquals(ChorePeriodText.Every(Res.plurals.chore_every_weeks, 2), text)
    }

    @Test
    fun periodsWithoutIntervalShowTheirType() {
        val text = chorePeriodText(ChorePeriodType.ADAPTIVE, interval = 4)

        assertEquals(ChorePeriodText.Type(Res.string.chore_period_adaptive), text)
    }
}
