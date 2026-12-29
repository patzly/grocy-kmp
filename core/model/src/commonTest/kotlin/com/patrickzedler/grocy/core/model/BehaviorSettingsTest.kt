package com.patrickzedler.grocy.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class BehaviorSettingsTest {

    @Test
    fun databasesAreOffAndTheAmountIsUsedByDefault() {
        val settings = BehaviorSettings()

        assertEquals(emptySet(), settings.productFactsSources)
        assertEquals(false, settings.dateKeyboard)
        assertEquals(DateInputOrder.AUTOMATIC, settings.dateInputOrder)
        assertEquals(true, settings.barcodeUsesAmount)
    }

    @Test
    fun nothingStoredGivesTheDefaults() {
        assertEquals(BehaviorSettings(), BehaviorSettings.of(null, null, null, null))
    }

    @Test
    fun storedValuesAreReadBack() {
        val stored = BehaviorSettings.storedSources(
            setOf(ProductFactsSource.FOOD, ProductFactsSource.BEAUTY),
        )

        val settings = BehaviorSettings.of(stored, true, "YEAR_FIRST", false, true)

        assertEquals(
            setOf(ProductFactsSource.FOOD, ProductFactsSource.BEAUTY),
            settings.productFactsSources,
        )
        assertEquals(true, settings.dateKeyboard)
        assertEquals(DateInputOrder.YEAR_FIRST, settings.dateInputOrder)
        assertEquals(false, settings.barcodeUsesAmount)
        assertEquals(true, settings.brandInProductName)
    }

    @Test
    fun unknownValuesOfANewerVersionAreIgnored() {
        val settings = BehaviorSettings.of("FOOD,MARS", null, "SIDEWAYS", null)

        assertEquals(setOf(ProductFactsSource.FOOD), settings.productFactsSources)
        assertEquals(DateInputOrder.AUTOMATIC, settings.dateInputOrder)
    }

    @Test
    fun everyShortcutCanBeTurnedOff() {
        val stored = BehaviorSettings.storedShortcuts(emptySet())

        val settings = BehaviorSettings.of(null, null, null, null, launcherShortcuts = stored)

        assertEquals(emptySet(), settings.launcherShortcuts)
    }

    @Test
    fun theScanButtonIsThereUntilTurnedOff() {
        val untouched = BehaviorSettings.of(null, null, null, null)
        val turnedOff = BehaviorSettings.of(null, null, null, null, startScanButton = false)

        assertEquals(true, untouched.startScanButton)
        assertEquals(false, turnedOff.startScanButton)
    }

    @Test
    fun pricesTakeTheirSeparatorUntilCentsAreTurnedOn() {
        val untouched = BehaviorSettings.of(null, null, null, null)
        val turnedOn = BehaviorSettings.of(null, null, null, null, centsPrices = true)

        assertEquals(false, untouched.centsPrices)
        assertEquals(true, turnedOn.centsPrices)
    }

    @Test
    fun timePickersOpenWithTheDialUntilTheInputWasChosen() {
        val untouched = BehaviorSettings.of(null, null, null, null)
        val input = BehaviorSettings.of(null, null, null, null, timeInput = true)

        assertEquals(false, untouched.timeInput)
        assertEquals(true, input.timeInput)
    }

    @Test
    fun storedShortcutsStayReadable() {
        val settings = BehaviorSettings.of(
            null,
            null,
            null,
            null,
            launcherShortcuts = "MEAL_PLAN,SHOPPING_LIST_ITEM,TELEPORT",
        )

        assertEquals(
            setOf(LauncherShortcut.MEAL_PLAN, LauncherShortcut.SHOPPING_LIST_ITEM),
            settings.launcherShortcuts,
        )
    }

    @Test
    fun theStoredFormatStaysReadable() {
        val settings = BehaviorSettings.of("PET_FOOD,PRODUCTS", null, "DAY_FIRST", null)

        assertEquals(
            setOf(ProductFactsSource.PET_FOOD, ProductFactsSource.PRODUCTS),
            settings.productFactsSources,
        )
        assertEquals(DateInputOrder.DAY_FIRST, settings.dateInputOrder)
    }
}
