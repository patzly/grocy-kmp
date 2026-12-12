package com.patrickzedler.grocy.feature.shoppinglist.impl

import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class ShowPressTest {

    private val center = Offset(12f, 20f)

    @Test
    fun aHeldPressShowsOnTheButtonsCenterAfterTheTapTimeout() = runTest {
        val interactions = recorder()
        val release = CompletableDeferred<Boolean>()

        launch { showPress(interactions.source, { center }, { release.await() }) }
        advanceTimeBy(50)
        runCurrent()
        val early = interactions.seen.toList()
        advanceTimeBy(100)
        runCurrent()

        assertEquals(emptyList(), early)
        val press = assertIs<PressInteraction.Press>(interactions.seen.single())
        assertEquals(center, press.pressPosition)
        release.complete(true)
    }

    @Test
    fun aQuickTapStillShowsAPressAndItsRelease() = runTest {
        val interactions = recorder()

        showPress(interactions.source, { center }, { true })

        val (press, release) = interactions.seen
        assertIs<PressInteraction.Press>(press)
        assertEquals(press, assertIs<PressInteraction.Release>(release).press)
    }

    @Test
    fun aGestureCancelledBeforeTheTimeoutShowsNothing() = runTest {
        val interactions = recorder()

        showPress(interactions.source, { center }, { false })

        assertEquals(emptyList(), interactions.seen)
    }

    @Test
    fun aGestureCancelledWhileShownCancelsThePress() = runTest {
        val interactions = recorder()
        val release = CompletableDeferred<Boolean>()

        val job = launch { showPress(interactions.source, { center }, { release.await() }) }
        advanceTimeBy(150)
        release.complete(false)
        job.join()

        val (press, cancel) = interactions.seen
        assertEquals(press, assertIs<PressInteraction.Cancel>(cancel).press)
    }

    private class Recorder(val source: MutableInteractionSource) {
        val seen = mutableListOf<Interaction>()
    }

    private fun TestScope.recorder(): Recorder {
        val recorder = Recorder(MutableInteractionSource())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            recorder.source.interactions.collect { recorder.seen += it }
        }
        return recorder
    }
}
