@file:OptIn(ExperimentalWasmJsInterop::class)

package com.patrickzedler.grocy.core.scanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember

@Composable
internal actual fun rememberScanSound(): ScanSound {
    val holder = remember { AudioHolder() }
    DisposableEffect(holder) {
        onDispose { holder.release() }
    }
    return holder
}

private class AudioHolder : ScanSound {
    // Created on the first beep, which follows a user gesture that opened the scanner
    private var context: JsAny? = null

    override fun play() {
        val audio = context ?: createAudioContext()?.also { context = it } ?: return
        beep(audio)
    }

    fun release() {
        context?.let(::closeAudioContext)
        context = null
    }
}

private fun createAudioContext(): JsAny? = js(
    "(typeof AudioContext === 'undefined') ? null : new AudioContext()",
)

/** A short sine beep at 1.2 kHz with a soft end, like a checkout scanner. */
private fun beep(context: JsAny) {
    js(
        """(() => {
            const oscillator = context.createOscillator();
            const gain = context.createGain();
            const now = context.currentTime;
            oscillator.type = 'sine';
            oscillator.frequency.value = 1200;
            gain.gain.setValueAtTime(0.2, now);
            gain.gain.exponentialRampToValueAtTime(0.001, now + 0.12);
            oscillator.connect(gain).connect(context.destination);
            oscillator.start(now);
            oscillator.stop(now + 0.12);
        })()""",
    )
}

private fun closeAudioContext(context: JsAny) {
    js("context.close()")
}
