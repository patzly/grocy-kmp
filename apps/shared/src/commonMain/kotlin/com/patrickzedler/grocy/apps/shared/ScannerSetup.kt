package com.patrickzedler.grocy.apps.shared

import com.patrickzedler.grocy.core.model.scanner.CameraLens
import com.patrickzedler.grocy.core.model.scanner.ScannerOptions
import com.patrickzedler.grocy.core.scanner.HardwareScannerConfig
import com.patrickzedler.grocy.core.scanner.ScannerBehavior

/** What the camera scanners do with [options], the defaults until they are read. */
internal fun scannerBehaviorOf(options: ScannerOptions?): ScannerBehavior =
    ScannerBehavior(
        camera = options?.camera ?: CameraLens.BACK,
        scanSound = options?.scanSound == true,
    )

/** Where a hardware scanner sends codes, null while it is off or not read yet. */
internal fun hardwareScannerConfigOf(options: ScannerOptions?): HardwareScannerConfig? =
    options?.takeIf { it.hardwareScanner }?.let {
        HardwareScannerConfig(
            action = it.hardwareScannerAction.trim(),
            extra = it.hardwareScannerExtra.trim(),
            setupAction = ScannerOptions.DEFAULT_HARDWARE_SCANNER_ACTION,
        )
    }
