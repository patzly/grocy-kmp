package com.patrickzedler.grocy.core.data.scanner

import com.patrickzedler.grocy.core.data.settings.SettingsStore
import com.patrickzedler.grocy.core.data.unlock.UnlockRepository
import com.patrickzedler.grocy.core.model.ScannerEngine
import com.patrickzedler.grocy.core.model.UnlockState
import com.patrickzedler.grocy.core.model.scanner.ScannerOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Decides which barcode engine scans and whether due dates are scanned, read once at app start
 * in [scope].
 *
 * [availableEngines] are the engines the platform ships (ML Kit only in the Play app). ZXing is
 * the default; unlocking never switches the engine, the user has to select ML Kit.
 * [canReadText] tells whether the platform ships a text recognition engine for due dates, which
 * like ML Kit's barcodes needs the unlock key, whichever barcode engine is selected.
 * [supportsHardwareScanners] tells whether built-in scanners of rugged devices can send codes.
 */
class ScannerRepository(
    private val settingsStore: SettingsStore,
    unlockRepository: UnlockRepository,
    val availableEngines: Set<ScannerEngine>,
    scope: CoroutineScope,
    val canReadText: Boolean = false,
    val supportsHardwareScanners: Boolean = false,
) {

    /**
     * The chosen engine if it can be used, otherwise ZXing, which is always available. Null for
     * the moment until it is read.
     */
    val activeEngine: StateFlow<ScannerEngine?> = combine(
        settingsStore.scannerEngine,
        unlockRepository.unlockState,
    ) { selected, unlockState ->
        if (isUsable(selected, unlockState)) selected else ScannerEngine.ZXING
    }.stateIn(scope, SharingStarted.Eagerly, null)

    /** Whether the platform ships [engine] and [unlockState] allows it. */
    fun isUsable(engine: ScannerEngine, unlockState: UnlockState?): Boolean =
        engine in availableEngines &&
            (engine != ScannerEngine.ML_KIT || unlockState?.isUnlocked == true)

    suspend fun selectEngine(engine: ScannerEngine) {
        settingsStore.setScannerEngine(engine)
    }

    /** The user's choice to scan due dates, null for the moment until it is read. */
    val scanDueDates: StateFlow<Boolean?> = settingsStore.scanDueDates
        .stateIn(scope, SharingStarted.Eagerly, null)

    /**
     * Whether due date fields offer their scanner: chosen, possible on this platform and
     * unlocked, false for the moment until that is read.
     */
    val scansDueDates: StateFlow<Boolean> =
        combine(scanDueDates, unlockRepository.unlockState) { chosen, unlockState ->
            chosen == true && canScanDueDates(unlockState)
        }.stateIn(scope, SharingStarted.Eagerly, false)

    /**
     * Whether due date fields show their scan button only to offer the unlock app: the platform
     * can read text, but the key is missing; false for the moment until that is read.
     */
    val offersDueDateUnlock: StateFlow<Boolean> =
        combine(scanDueDates, unlockRepository.unlockState) { chosen, unlockState ->
            chosen == true && canReadText && unlockState?.isUnlocked == false
        }.stateIn(scope, SharingStarted.Eagerly, false)

    /** Whether [unlockState] and the platform allow reading due dates at all. */
    fun canScanDueDates(unlockState: UnlockState?): Boolean =
        canReadText && unlockState?.isUnlocked == true

    suspend fun setScanDueDates(scanDueDates: Boolean) {
        settingsStore.setScanDueDates(scanDueDates)
    }

    /** Camera, sound and hardware scanner, null for the moment until they are read. */
    val options: StateFlow<ScannerOptions?> = settingsStore.scannerOptions
        .stateIn(scope, SharingStarted.Eagerly, null)

    // Two fields saved at once must not write the options each read before the other's change
    private val optionsMutex = Mutex()

    suspend fun updateOptions(change: (ScannerOptions) -> ScannerOptions) {
        optionsMutex.withLock {
            settingsStore.setScannerOptions(change(settingsStore.scannerOptions.first()))
        }
    }
}
