package com.patrickzedler.grocy.apps.shared

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.data.auth.ProxyLoginRenewal
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialog
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialogContent
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_not_now
import com.patrickzedler.grocy.core.resources.login_browser
import com.patrickzedler.grocy.core.resources.login_manual_group_headers
import com.patrickzedler.grocy.core.resources.proxy_login_expired
import com.patrickzedler.grocy.core.ui.BrowserLoginDialog
import com.patrickzedler.grocy.core.ui.isBrowserLoginSupported
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Asks for a new login in the browser when the proxy in front of the [current] login's server
 * wants one, typically because the last one expired, and renews the login with it. "Not now"
 * asks no more for this login until the app starts again.
 */
@Composable
internal fun ProxyLoginPrompt(renewal: ProxyLoginRenewal, current: ServerConnection) {
    if (!isBrowserLoginSupported || current !is ServerConnection.ApiKey) return
    val requested by renewal.requested.collectAsStateWithLifecycle(initialValue = null)
    // Stays open while its own tries of cookies fail, those are other connections; saved, so
    // rotating or folding keeps the browser
    var isBrowserOpen by rememberSaveable(current) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    when {
        isBrowserOpen -> BrowserLoginDialog(
            serverUrl = current.serverUrl,
            onServerPage = { cookies ->
                scope.launch {
                    if (renewal.tryCookies(current, cookies)) isBrowserOpen = false
                }
            },
            onDismissRequest = { isBrowserOpen = false },
        )

        requested == current -> ScrollableAlertDialog(onDismissRequest = renewal::decline) {
            ProxyLoginDialogContent(
                onConfirmClick = {
                    haptic.confirm()
                    isBrowserOpen = true
                },
                onDismissClick = {
                    haptic.confirm()
                    renewal.decline()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProxyLoginDialogContent(
    onConfirmClick: () -> Unit = {},
    onDismissClick: () -> Unit = {},
) {
    ScrollableAlertDialogContent(
        title = { Text(stringResource(Res.string.login_manual_group_headers)) },
        confirmButton = {
            TextButton(
                onClick = onConfirmClick,
                modifier = Modifier.clickCursor(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(Res.string.login_browser))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissClick,
                modifier = Modifier.clickCursor(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(stringResource(Res.string.action_not_now))
            }
        },
    ) {
        Text(
            text = stringResource(Res.string.proxy_login_expired),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview
@Composable
private fun ProxyLoginDialogPreview() {
    GrocyTheme {
        ProxyLoginDialogContent()
    }
}
