package com.patrickzedler.grocy.core.ui

import androidx.compose.runtime.Composable

// The browser keeps the proxy's login itself and sends its cookies with the requests
actual val isBrowserLoginSupported: Boolean = false

@Composable
actual fun BrowserLoginDialog(
    serverUrl: String,
    onServerPage: (cookies: String) -> Unit,
    onDismissRequest: () -> Unit,
) = Unit
