package com.patrickzedler.grocy.core.model.notifications

import com.patrickzedler.grocy.core.model.server.ServerConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExampleNotificationTest {

    @Test
    fun exampleTellsAboutTheChosenTopics() {
        val settings = NotificationSettings()[NotificationKind.CHORES]

        val summary = exampleNotificationSummary(
            NotificationKind.CHORES,
            settings,
            ServerConfig(),
            dueSoonDays = 5,
        )

        assertTrue(summary.isExample)
        assertEquals(5, summary.dueSoonDays)
        assertEquals(
            listOf(NotificationTopic.CHORES_OVERDUE, NotificationTopic.CHORES_DUE_TODAY),
            summary.sections.map { it.topic },
        )
    }

    @Test
    fun exampleWithoutChosenTopicsShowsAllTheServerHas() {
        val settings = NotificationSettings()[NotificationKind.STOCK].copy(topics = emptySet())

        val summary = exampleNotificationSummary(
            NotificationKind.STOCK,
            settings,
            ServerConfig(stockBestBeforeDateTracking = false),
            dueSoonDays = 5,
        )

        assertEquals(
            listOf(NotificationTopic.STOCK_BELOW_MIN),
            summary.sections.map { it.topic },
        )
    }

    @Test
    fun dueSoonIncludesWhatIsDueToday() {
        val names = listOf("Bathroom", "Plants", "Vacuum", "Trash")

        assertEquals(
            listOf("Plants", "Vacuum"),
            exampleNamesOf(NotificationTopic.CHORES_DUE_TODAY, names),
        )
        assertEquals(
            listOf("Plants", "Vacuum", "Trash"),
            exampleNamesOf(NotificationTopic.CHORES_DUE_SOON, names),
        )
    }

    @Test
    fun everyTopicHasExampleNames() {
        val names = List(7) { "Name $it" }

        NotificationTopic.entries.forEach {
            assertTrue(exampleNamesOf(it, names).isNotEmpty(), it.name)
        }
    }

    @Test
    fun aTranslationWithFewerNamesStillWorks() {
        val names = exampleNamesOf(NotificationTopic.STOCK_DUE_SOON, listOf("Milk"))

        assertEquals(listOf("Milk"), names)
    }
}
