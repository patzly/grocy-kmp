package com.patrickzedler.grocy.core.scanner

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import com.patrickzedler.grocy.core.model.scanner.CameraLens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CameraStartEffectTest {

    private val back = CameraOption("0", CameraLens.BACK)
    private val front = CameraOption("1", CameraLens.FRONT)
    private val selection = CameraSelection()
    private val started = mutableListOf<CameraOption?>()

    /** Opens a scanner whose provider arrives once [provider] completes. */
    @Composable
    private fun Scanner(provider: CompletableDeferred<List<CameraOption>>) {
        var loaded by remember { mutableStateOf<List<CameraOption>?>(null) }
        LaunchedEffect(Unit) {
            loaded = provider.await().also { selection.cameras = it }
        }
        CameraStartEffect(loaded, selection, CameraLens.BACK) { _, camera ->
            started += camera
        }
    }

    @Test
    fun providerReadyAtOnceStartsItsCameraInsteadOfReportingNone() = runTest {
        compose { Scanner(CompletableDeferred(listOf(back, front))) }

        assertEquals(listOf<CameraOption?>(back), started)
    }

    @Test
    fun providerArrivingLaterStartsItsCamera() = runTest {
        val provider = CompletableDeferred<List<CameraOption>>()
        val recompose = compose { Scanner(provider) }

        provider.complete(listOf(back, front))
        recompose()

        assertEquals(listOf<CameraOption?>(back), started)
    }

    @Test
    fun deviceWithoutCamerasReportsNone() = runTest {
        compose { Scanner(CompletableDeferred(emptyList())) }

        assertEquals(listOf<CameraOption?>(null), started)
    }

    @Test
    fun switchingStartsTheOtherCamera() = runTest {
        val recompose = compose { Scanner(CompletableDeferred(listOf(back, front))) }

        selection.chosenId = front.id
        recompose()

        assertEquals(listOf<CameraOption?>(back, front), started)
    }

    /** Runs [content] with its effects; the returned function runs what changed since. */
    private fun TestScope.compose(content: @Composable () -> Unit): () -> Unit {
        val clock = BroadcastFrameClock()
        val recomposer = Recomposer(backgroundScope.coroutineContext + clock)
        backgroundScope.launch(clock) { recomposer.runRecomposeAndApplyChanges() }
        Composition(NoNodes, recomposer).setContent(content)
        val recompose = {
            repeat(FRAMES) {
                runCurrent()
                Snapshot.sendApplyNotifications()
                runCurrent()
                clock.sendFrame(0)
            }
            runCurrent()
        }
        recompose()
        return recompose
    }

    private object NoNodes : AbstractApplier<Unit>(Unit) {
        override fun insertTopDown(index: Int, instance: Unit) = Unit
        override fun insertBottomUp(index: Int, instance: Unit) = Unit
        override fun remove(index: Int, count: Int) = Unit
        override fun move(from: Int, to: Int, count: Int) = Unit
        override fun onClear() = Unit
    }

    private companion object {
        const val FRAMES = 3
    }
}
