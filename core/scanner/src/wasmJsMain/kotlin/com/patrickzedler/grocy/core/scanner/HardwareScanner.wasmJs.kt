package com.patrickzedler.grocy.core.scanner

import androidx.compose.runtime.Composable

// Browsers see a hardware scanner only as keyboard, which the scanner fields take already
actual val supportsHardwareScanners: Boolean = false

@Composable
actual fun HardwareScannerEffect(config: HardwareScannerConfig?, scanner: ExternalScanner) = Unit
