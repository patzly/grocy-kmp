package com.patrickzedler.grocy.feature.settings.impl.network

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.data.log.LogSource
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.ConnectedButtonGroup
import com.patrickzedler.grocy.core.design.component.FieldPlacement
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.LocalFieldPlacement
import com.patrickzedler.grocy.core.design.component.RoundedTextField
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedContainer
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedSwitchItem
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.model.network.NetworkSettings
import com.patrickzedler.grocy.core.model.network.ProxyType
import com.patrickzedler.grocy.core.model.network.isValidProxyHost
import com.patrickzedler.grocy.core.network.isProxySupported
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_later
import com.patrickzedler.grocy.core.resources.action_restart
import com.patrickzedler.grocy.core.resources.ic_rounded_lan
import com.patrickzedler.grocy.core.resources.ic_rounded_restart_alt
import com.patrickzedler.grocy.core.resources.settings_network
import com.patrickzedler.grocy.core.resources.settings_network_connection
import com.patrickzedler.grocy.core.resources.settings_network_custom_proxy
import com.patrickzedler.grocy.core.resources.settings_network_custom_proxy_hint
import com.patrickzedler.grocy.core.resources.settings_network_loading_timeout
import com.patrickzedler.grocy.core.resources.settings_network_loading_timeout_hint
import com.patrickzedler.grocy.core.resources.settings_network_local
import com.patrickzedler.grocy.core.resources.settings_network_local_access
import com.patrickzedler.grocy.core.resources.settings_network_local_denied
import com.patrickzedler.grocy.core.resources.settings_network_local_granted
import com.patrickzedler.grocy.core.resources.settings_network_local_hint
import com.patrickzedler.grocy.core.resources.settings_network_proxy
import com.patrickzedler.grocy.core.resources.settings_network_proxy_host
import com.patrickzedler.grocy.core.resources.settings_network_proxy_host_invalid
import com.patrickzedler.grocy.core.resources.settings_network_proxy_host_missing
import com.patrickzedler.grocy.core.resources.settings_network_proxy_port
import com.patrickzedler.grocy.core.resources.settings_network_proxy_type_http
import com.patrickzedler.grocy.core.resources.settings_network_proxy_type_socks
import com.patrickzedler.grocy.core.resources.settings_network_restart
import com.patrickzedler.grocy.core.resources.settings_network_restart_hint
import com.patrickzedler.grocy.core.resources.settings_network_tor
import com.patrickzedler.grocy.core.resources.settings_network_tor_hint
import com.patrickzedler.grocy.core.resources.settings_network_tor_off_message
import com.patrickzedler.grocy.core.resources.settings_network_tor_on_message
import com.patrickzedler.grocy.core.resources.settings_server_restart_title
import com.patrickzedler.grocy.core.ui.LocalNetworkAccess
import com.patrickzedler.grocy.core.ui.LocalNetworkPermission
import com.patrickzedler.grocy.core.ui.rememberLocalNetworkAccess
import com.patrickzedler.grocy.feature.settings.impl.QuestionDialog
import com.patrickzedler.grocy.feature.settings.impl.SettingError
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuActions
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuViewModel
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffold
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffoldContent
import com.patrickzedler.grocy.feature.settings.impl.settingErrorText
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The loading timeout on every platform. Then, where the app chooses the way of its requests
 * (Android), under "Proxy": Tor through Orbot, else the user's HTTP or SOCKS5 proxy whose type,
 * host and port show below its switch while it is on. Changing Tor asks to restart, other
 * changes leave an item that does, since the app keeps the way it started with. Below, the
 * permission for the local network where Android asks for it.
 */
@Composable
internal fun NetworkSettingsScreen(
    viewModel: NetworkSettingsViewModel,
    menuViewModel: SettingsMenuViewModel,
    menuActions: SettingsMenuActions,
    onBackClick: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val localNetwork = rememberLocalNetworkAccess()

    SettingsScaffold(
        title = stringResource(Res.string.settings_network),
        menuViewModel = menuViewModel,
        menuActions = menuActions,
        onBackClick = onBackClick,
        modifier = modifier,
        pane = pane,
    ) {
        // Empty for the moment until the stored settings are read
        settings?.let { current ->
            networkSettings(
                settings = current,
                timeout = TimeoutField(viewModel.loadingTimeout, viewModel.loadingTimeoutError),
                fields = ProxyFields(
                    host = viewModel.host,
                    port = viewModel.port,
                    hostInvalid = viewModel.hostInvalid,
                    portError = viewModel.portError,
                    focusesHost = viewModel.focusesHost,
                ).takeIf { isProxySupported },
                restartRequired = viewModel.restartRequired(current),
                localNetwork = localNetwork,
                actions = ProxyActions(
                    onUseTorChange = viewModel::setUseTor,
                    onHttpProxyChange = viewModel::setHttpProxyEnabled,
                    onProxyTypeChange = viewModel::setProxyType,
                    onRestartClick = onRestart,
                ),
            )
        }
    }

    val useTor = settings?.useTor
    if (viewModel.isRestartOffered && useTor != null) {
        QuestionDialog(
            title = stringResource(Res.string.settings_server_restart_title),
            message = stringResource(
                if (useTor) {
                    Res.string.settings_network_tor_on_message
                } else {
                    Res.string.settings_network_tor_off_message
                },
            ),
            confirmText = stringResource(Res.string.action_restart),
            dismissText = stringResource(Res.string.action_later),
            onConfirm = {
                viewModel.onRestartAnswered()
                onRestart()
            },
            onDismiss = viewModel::onRestartAnswered,
        )
    }
}

/** The loading timeout's field and its error. */
private class TimeoutField(val state: TextFieldState, val error: SettingError?)

/** What the proxy's switches, type and restart item change. */
private class ProxyActions(
    val onUseTorChange: (Boolean) -> Unit,
    val onHttpProxyChange: (Boolean) -> Unit,
    val onProxyTypeChange: (ProxyType) -> Unit,
    val onRestartClick: () -> Unit,
)

/** What the user's proxy's fields show. */
private class ProxyFields(
    val host: TextFieldState,
    val port: TextFieldState,
    val hostInvalid: Boolean,
    val portError: SettingError?,
    val focusesHost: Boolean,
)

private fun LazyListScope.networkSettings(
    settings: NetworkSettings,
    timeout: TimeoutField,
    fields: ProxyFields?,
    restartRequired: Boolean,
    localNetwork: LocalNetworkAccess?,
    actions: ProxyActions,
) {
    segmentedGroup(key = "connection", title = Res.string.settings_network_connection) {
        LoadingTimeoutField(timeout)
    }
    // Null where the browser chooses the way of the requests
    if (fields != null) {
        segmentedGroup(key = "proxy", title = Res.string.settings_network_proxy) {
            ProxyItems(settings, fields, actions)
        }
        if (restartRequired) {
            segmentedGroup(key = "restart") {
                RestartItem(onClick = actions.onRestartClick)
            }
        }
    }
    // Only where a permission guards it, Android 17 and newer
    localNetwork?.let { access ->
        segmentedGroup(key = "local-network", title = Res.string.settings_network_local) {
            LocalNetworkItem(access)
        }
    }
}

@Composable
private fun ProxyItems(settings: NetworkSettings, fields: ProxyFields, actions: ProxyActions) {
    val count = if (settings.httpProxyEnabled) PROXY_ROWS_OPEN else 2
    SegmentedSwitchItem(
        headline = stringResource(Res.string.settings_network_tor),
        supporting = stringResource(Res.string.settings_network_tor_hint),
        checked = settings.useTor,
        onCheckedChange = actions.onUseTorChange,
        index = 0,
        count = count,
    )
    // Tor takes every request, the proxy would not see any
    SegmentedSwitchItem(
        headline = stringResource(Res.string.settings_network_custom_proxy),
        supporting = stringResource(Res.string.settings_network_custom_proxy_hint),
        checked = settings.httpProxyEnabled,
        onCheckedChange = actions.onHttpProxyChange,
        index = 1,
        count = count,
        enabled = !settings.useTor,
    )
    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = settings.httpProxyEnabled,
        enter = expandVertically(
            animationSpec = motionScheme.defaultSpatialSpec(),
            expandFrom = Alignment.Top,
        ) + fadeIn(motionScheme.defaultEffectsSpec()),
        exit = shrinkVertically(
            animationSpec = motionScheme.defaultSpatialSpec(),
            shrinkTowards = Alignment.Top,
        ) + fadeOut(motionScheme.defaultEffectsSpec()),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            ProxyTypeItem(
                type = settings.proxyType,
                onTypeChange = actions.onProxyTypeChange,
                enabled = !settings.useTor,
            )
            // Where the proxy is, connected like Material's fields in one item
            SegmentedContainer(index = PROXY_ROWS_OPEN - 1, count = PROXY_ROWS_OPEN) {
                CompositionLocalProvider(LocalFieldPlacement provides FieldPlacement(0, 2)) {
                    ProxyHostField(
                        fields = fields,
                        storedHostMissing = !isValidProxyHost(settings.httpProxyHost),
                        enabled = !settings.useTor,
                    )
                }
                CompositionLocalProvider(LocalFieldPlacement provides FieldPlacement(1, 2)) {
                    ProxyPortField(fields = fields, enabled = !settings.useTor)
                }
            }
        }
    }
}

/** Tor, the proxy's switch, its type and the item of host and port. */
private const val PROXY_ROWS_OPEN = 4

@Composable
private fun LoadingTimeoutField(timeout: TimeoutField) {
    val error = timeout.error?.let { settingErrorText(it) }
    SegmentedContainer(index = 0, count = 1) { TimeoutTextField(timeout, error) }
}

@Composable
private fun TimeoutTextField(timeout: TimeoutField, error: String?) {
    RoundedTextField(
        state = timeout.state,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(Res.string.settings_network_loading_timeout)) },
        supportingText = {
            Text(error ?: stringResource(Res.string.settings_network_loading_timeout_hint))
        },
        isError = error != null,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
    )
}

@Composable
private fun ProxyTypeItem(type: ProxyType, onTypeChange: (ProxyType) -> Unit, enabled: Boolean) {
    SegmentedContainer(index = 2, count = PROXY_ROWS_OPEN) {
        ConnectedButtonGroup(
            options = ProxyType.entries,
            checked = type,
            onCheckedChange = onTypeChange,
            enabled = enabled,
            label = {
                stringResource(
                    when (it) {
                        ProxyType.HTTP -> Res.string.settings_network_proxy_type_http
                        ProxyType.SOCKS -> Res.string.settings_network_proxy_type_socks
                    },
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ProxyHostField(fields: ProxyFields, storedHostMissing: Boolean, enabled: Boolean) {
    // Without a host nothing goes out, which the user should know before wondering why
    val supporting = when {
        fields.hostInvalid -> stringResource(Res.string.settings_network_proxy_host_invalid)
        storedHostMissing -> stringResource(Res.string.settings_network_proxy_host_missing)
        else -> null
    }
    RoundedTextField(
        state = fields.host,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(stringResource(Res.string.settings_network_proxy_host)) },
        supportingText = supporting?.let { { Text(it) } },
        isError = fields.hostInvalid,
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Next,
        ),
        autoFocus = fields.focusesHost,
    )
}

@Composable
private fun ProxyPortField(fields: ProxyFields, enabled: Boolean) {
    val error = fields.portError?.let { settingErrorText(it) }
    RoundedTextField(
        state = fields.port,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        label = { Text(stringResource(Res.string.settings_network_proxy_port)) },
        supportingText = error?.let { { Text(it) } },
        isError = error != null,
        // The last field of the page: done closes the keyboard
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RestartItem(onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            LeadingTrailingContentWrapper {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_restart_alt),
                    contentDescription = null,
                )
            }
        },
        supportingContent = { Text(stringResource(Res.string.settings_network_restart_hint)) },
        content = { Text(stringResource(Res.string.settings_network_restart)) },
    )
}

/** The permission's state; a tap asks for it, or leads to the settings where it changes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LocalNetworkItem(access: LocalNetworkAccess) {
    val haptic = LocalHapticFeedback.current
    val permission = access.permission
    SegmentedListItem(
        onClick = {
            haptic.confirm()
            if (permission == LocalNetworkPermission.Requestable) {
                access.request()
            } else {
                access.openSettings()
            }
        },
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            LeadingTrailingContentWrapper {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_lan),
                    contentDescription = null,
                )
            }
        },
        supportingContent = {
            Text(
                stringResource(
                    when (permission) {
                        LocalNetworkPermission.Granted -> Res.string.settings_network_local_granted
                        LocalNetworkPermission.Requestable -> Res.string.settings_network_local_hint
                        LocalNetworkPermission.Denied -> Res.string.settings_network_local_denied
                    },
                ),
                color = if (permission == LocalNetworkPermission.Denied) {
                    MaterialTheme.colorScheme.error
                } else {
                    Color.Unspecified
                },
            )
        },
        content = { Text(stringResource(Res.string.settings_network_local_access)) },
    )
}

@Preview
@Composable
private fun NetworkSettingsPreview() {
    GrocyTheme {
        SettingsScaffoldContent(
            title = stringResource(Res.string.settings_network),
            menuActions = SettingsMenuActions(
                onLogClick = {},
                logSource = LogSource.LOGCAT,
            ),
            onBackClick = {},
            onHelpClick = {},
            onFeedbackClick = {},
        ) {
            networkSettings(
                settings = NetworkSettings(httpProxyEnabled = true, httpProxyHost = "proxy.lan"),
                timeout = TimeoutField(TextFieldState("30"), error = null),
                fields = ProxyFields(
                    host = TextFieldState("proxy.lan"),
                    port = TextFieldState("8080"),
                    hostInvalid = false,
                    portError = null,
                    focusesHost = false,
                ),
                restartRequired = true,
                localNetwork = null,
                actions = ProxyActions({}, {}, {}, {}),
            )
        }
    }
}
