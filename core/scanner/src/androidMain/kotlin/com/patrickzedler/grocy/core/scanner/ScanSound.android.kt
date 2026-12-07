package com.patrickzedler.grocy.core.scanner

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember

private const val BEEP_VOLUME = 80
private const val BEEP_MILLIS = 120

@Composable
internal actual fun rememberScanSound(): ScanSound {
    // Created on the first beep, so a scanner without sound holds no audio resources
    val holder = remember { ToneHolder() }
    DisposableEffect(holder) {
        onDispose { holder.release() }
    }
    return holder
}

private class ToneHolder : ScanSound {
    private var tone: ToneGenerator? = null
    private var failed = false

    override fun play() {
        if (failed) return
        val generator = tone ?: try {
            // The notification stream follows the ringer: silent or vibrating phones stay quiet
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, BEEP_VOLUME).also { tone = it }
        } catch (_: RuntimeException) {
            // No audio output, e.g. a device without speaker
            failed = true
            return
        }
        generator.startTone(ToneGenerator.TONE_PROP_BEEP, BEEP_MILLIS)
    }

    fun release() {
        tone?.release()
        tone = null
    }
}
