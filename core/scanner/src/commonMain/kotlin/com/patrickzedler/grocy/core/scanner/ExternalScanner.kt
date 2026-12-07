package com.patrickzedler.grocy.core.scanner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf

/** Longer is no barcode, the scanner sent something else. */
private const val MAX_CODE_LENGTH = 2048

/**
 * Codes of a scanner outside the app's camera: the built-in scanners of rugged devices (Zebra,
 * Honeywell, others sending a broadcast). Each goes to the scanner field shown last, the one of
 * a dialog before the one of the screen below it, like a scan of its camera. Used on the main
 * thread only.
 */
class ExternalScanner {

    private val receivers = mutableListOf<(String) -> Unit>()
    private var unclaimedReceiver: ((String) -> Unit)? = null

    /** Receives codes until the returned function is called. */
    fun register(receiver: (String) -> Unit): () -> Unit {
        receivers += receiver
        return { receivers -= receiver }
    }

    /**
     * Receives the codes no scanner field takes, e.g. scanned on the start screen, until the
     * returned function is called. Only one at a time, a newer one replaces it.
     */
    fun registerUnclaimed(receiver: (String) -> Unit): () -> Unit {
        unclaimedReceiver = receiver
        return { if (unclaimedReceiver === receiver) unclaimedReceiver = null }
    }

    /**
     * Passes [raw] as a code to the newest receiver, else to the one of unclaimed codes, cleaned
     * of the line end and control characters scanners add. False when it is no code or nothing
     * takes it now.
     */
    fun dispatch(raw: String?): Boolean {
        val code = scannedCode(raw) ?: return false
        val receiver = receivers.lastOrNull() ?: unclaimedReceiver ?: return false
        receiver(code)
        return true
    }
}

/** [raw] without the control characters scanners add (line ends, GS1 separators), or null. */
internal fun scannedCode(raw: String?): String? =
    raw?.filterNot { it.isISOControl() }
        ?.trim()
        ?.takeIf { it.isNotEmpty() && it.length <= MAX_CODE_LENGTH }

/** Provided at the root of the app where a hardware scanner can send codes, otherwise null. */
val LocalExternalScanner = staticCompositionLocalOf<ExternalScanner?> { null }

/**
 * Takes the codes of a hardware scanner while this is in the composition and [enabled], e.g.
 * while the form's scanner field is shown. Pass what the camera scanner does with a code.
 */
@Composable
fun ExternalScanEffect(enabled: Boolean = true, onScanned: (String) -> Unit) {
    val scanner = LocalExternalScanner.current ?: return
    val currentOnScanned by rememberUpdatedState(onScanned)
    DisposableEffect(scanner, enabled) {
        val unregister = if (enabled) scanner.register { currentOnScanned(it) } else null
        onDispose { unregister?.invoke() }
    }
}

/**
 * Takes the codes of a hardware scanner no scanner field takes while this is in the composition
 * and [enabled], e.g. to ask what to do with a product scanned on the start screen.
 */
@Composable
fun UnclaimedScanEffect(enabled: Boolean = true, onScanned: (String) -> Unit) {
    val scanner = LocalExternalScanner.current ?: return
    val currentOnScanned by rememberUpdatedState(onScanned)
    DisposableEffect(scanner, enabled) {
        val unregister = if (enabled) {
            scanner.registerUnclaimed { currentOnScanned(it) }
        } else {
            null
        }
        onDispose { unregister?.invoke() }
    }
}

/**
 * Where a hardware scanner sends codes: [action] with the code in [extra]. DataWedge and
 * Honeywell's scanner service are set up to send [setupAction], which is received as well.
 */
data class HardwareScannerConfig(val action: String, val extra: String, val setupAction: String)

/** Whether the platform can receive codes of hardware scanners: Android, not browsers. */
expect val supportsHardwareScanners: Boolean

/**
 * Receives the codes of a hardware scanner set up with [config] into [scanner] while the app is
 * started, nothing without [config]. Zebra's DataWedge and Honeywell's scanner service are set
 * up to send them, other devices need their broadcast set to [config].
 */
@Composable
expect fun HardwareScannerEffect(config: HardwareScannerConfig?, scanner: ExternalScanner)

/**
 * The code of a scanner's broadcast: the configured [extra], else the extras of DataWedge and
 * Honeywell, which the app sets up with its default action.
 */
internal fun codeOfBroadcast(extra: String, readExtra: (String) -> String?): String? =
    sequenceOf(extra, DATAWEDGE_DATA_EXTRA, HONEYWELL_DATA_EXTRA)
        .firstNotNullOfOrNull { key -> key.takeIf { it.isNotBlank() }?.let(readExtra) }

internal const val DATAWEDGE_DATA_EXTRA = "com.symbol.datawedge.data_string"
internal const val HONEYWELL_DATA_EXTRA = "data"
