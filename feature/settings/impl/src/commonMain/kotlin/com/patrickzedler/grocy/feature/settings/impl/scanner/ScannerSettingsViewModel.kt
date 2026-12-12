package com.patrickzedler.grocy.feature.settings.impl.scanner

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.scanner.ScannerRepository
import com.patrickzedler.grocy.core.data.unlock.UnlockRepository
import com.patrickzedler.grocy.core.model.ScannerEngine
import com.patrickzedler.grocy.core.model.UnlockState
import com.patrickzedler.grocy.core.model.scanner.CameraLens
import com.patrickzedler.grocy.core.model.scanner.ScannerOptions
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * The scanner engine the user chooses from what the app ships: both in the Play app, ML Kit there
 * only once unlocked, ZXing alone in the FOSS and web apps. Where the app can read text, also
 * whether due dates are scanned. Then the camera, the sound and, on Android, the hardware scanner,
 * whose action and extra are saved once typing pauses.
 */
@OptIn(FlowPreview::class)
internal class ScannerSettingsViewModel(
    private val scannerRepository: ScannerRepository,
    private val unlockRepository: UnlockRepository,
) : ViewModel() {

    /** Read at app start, so the page shows the engine in its first frame. */
    val activeEngine: StateFlow<ScannerEngine?> = scannerRepository.activeEngine

    /** Null without an unlock app, which hides everything related to it. */
    val unlockState: StateFlow<UnlockState?> = unlockRepository.unlockState

    /** The choices of this app, in the order of [ScannerEngine]. */
    val engines: List<ScannerEngine> =
        ScannerEngine.entries.filter { it in scannerRepository.availableEngines }

    fun isSelectable(engine: ScannerEngine, unlockState: UnlockState?): Boolean =
        scannerRepository.isUsable(engine, unlockState)

    /** Buying needs Google Play, like the unlock item in About. */
    fun showsUnlockHint(unlockState: UnlockState?): Boolean =
        ScannerEngine.ML_KIT in engines &&
            unlockState?.isUnlocked == false &&
            unlockState.isPlayStoreInstalled

    fun selectEngine(engine: ScannerEngine) {
        viewModelScope.launch { scannerRepository.selectEngine(engine) }
    }

    /** Only where the app can read text: the Play app with ML Kit, once unlocked. */
    fun showsDueDates(unlockState: UnlockState?): Boolean =
        scannerRepository.canScanDueDates(unlockState)

    /** Read at app start like [activeEngine]. */
    val scanDueDates: StateFlow<Boolean?> = scannerRepository.scanDueDates

    fun setScanDueDates(scanDueDates: Boolean) {
        viewModelScope.launch { scannerRepository.setScanDueDates(scanDueDates) }
    }

    /** Read at app start like [activeEngine]. */
    val options: StateFlow<ScannerOptions?> = scannerRepository.options

    /** Built-in scanners send broadcasts on Android only. */
    val showsHardwareScanner: Boolean = scannerRepository.supportsHardwareScanners

    val hardwareScannerAction = TextFieldState(
        options.value?.hardwareScannerAction ?: ScannerOptions.DEFAULT_HARDWARE_SCANNER_ACTION,
    )

    val hardwareScannerExtra = TextFieldState(
        options.value?.hardwareScannerExtra ?: ScannerOptions.DEFAULT_HARDWARE_SCANNER_EXTRA,
    )

    init {
        viewModelScope.launch {
            snapshotFlow { hardwareScannerAction.text.toString().trim() }
                .drop(1)
                .debounce(TYPING_DELAY_MILLIS)
                .collect { action ->
                    scannerRepository.updateOptions { it.copy(hardwareScannerAction = action) }
                }
        }
        viewModelScope.launch {
            snapshotFlow { hardwareScannerExtra.text.toString().trim() }
                .drop(1)
                .debounce(TYPING_DELAY_MILLIS)
                .collect { extra ->
                    scannerRepository.updateOptions { it.copy(hardwareScannerExtra = extra) }
                }
        }
    }

    fun setCamera(camera: CameraLens) {
        update { it.withCamera(camera) }
    }

    fun setScanSound(scanSound: Boolean) {
        update { it.copy(scanSound = scanSound) }
    }

    fun setHardwareScanner(enabled: Boolean) {
        update { it.copy(hardwareScanner = enabled) }
    }

    private fun update(change: (ScannerOptions) -> ScannerOptions) {
        viewModelScope.launch { scannerRepository.updateOptions(change) }
    }

    /** Checks the installed apps again, e.g. after returning from Google Play. */
    fun refreshUnlockState() {
        unlockRepository.refresh()
    }

    internal companion object {
        const val TYPING_DELAY_MILLIS = 800L
    }
}
