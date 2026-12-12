package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable

// Browsers do not tell about keyboards; a fine pointer means a desktop with one
@Composable
internal actual fun hasHardwareKeyboard(): Boolean = hasFinePointer()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => window.matchMedia('(any-pointer: fine)').matches")
private external fun hasFinePointer(): Boolean
