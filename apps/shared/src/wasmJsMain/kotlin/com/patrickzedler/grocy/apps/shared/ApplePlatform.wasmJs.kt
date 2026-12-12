package com.patrickzedler.grocy.apps.shared

internal actual fun isApplePlatform(): Boolean = isAppleUserAgent()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => /Mac|iPhone|iPad/.test(navigator.userAgent)")
private external fun isAppleUserAgent(): Boolean
