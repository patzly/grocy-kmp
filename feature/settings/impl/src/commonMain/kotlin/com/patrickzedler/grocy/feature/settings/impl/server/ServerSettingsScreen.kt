package com.patrickzedler.grocy.feature.settings.impl.server

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.patrickzedler.grocy.core.data.log.LogSource
import com.patrickzedler.grocy.core.data.server.GrocyVersionCheck
import com.patrickzedler.grocy.core.data.server.ServerState
import com.patrickzedler.grocy.core.data.util.RefreshError
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.DemoServerWarning
import com.patrickzedler.grocy.core.design.component.FormattedText
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.PendingChangesItem
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialog
import com.patrickzedler.grocy.core.design.component.ScrollableAlertDialogContent
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.TextDialog
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.design.component.showNewestSnackbar
import com.patrickzedler.grocy.core.design.withTabularNumbers
import com.patrickzedler.grocy.core.model.GrocyCompatibility
import com.patrickzedler.grocy.core.model.GrocyVersions
import com.patrickzedler.grocy.core.model.ServerConnection
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.network.areCertificatesSupported
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.action_close
import com.patrickzedler.grocy.core.resources.action_later
import com.patrickzedler.grocy.core.resources.action_restart
import com.patrickzedler.grocy.core.resources.ic_rounded_build
import com.patrickzedler.grocy.core.resources.ic_rounded_dns
import com.patrickzedler.grocy.core.resources.ic_rounded_info
import com.patrickzedler.grocy.core.resources.ic_rounded_logout
import com.patrickzedler.grocy.core.resources.ic_rounded_person
import com.patrickzedler.grocy.core.resources.ic_rounded_refresh
import com.patrickzedler.grocy.core.resources.ic_rounded_tune
import com.patrickzedler.grocy.core.resources.login_error_unsupported_version
import com.patrickzedler.grocy.core.resources.settings_certificates
import com.patrickzedler.grocy.core.resources.settings_grocy
import com.patrickzedler.grocy.core.resources.settings_server
import com.patrickzedler.grocy.core.resources.settings_server_config
import com.patrickzedler.grocy.core.resources.settings_server_config_barcode_plugin
import com.patrickzedler.grocy.core.resources.settings_server_config_currency
import com.patrickzedler.grocy.core.resources.settings_server_config_disabled
import com.patrickzedler.grocy.core.resources.settings_server_config_enabled
import com.patrickzedler.grocy.core.resources.settings_server_config_energy_unit
import com.patrickzedler.grocy.core.resources.settings_server_config_grocycode
import com.patrickzedler.grocy.core.resources.settings_server_config_values
import com.patrickzedler.grocy.core.resources.settings_server_demo_switch_failed
import com.patrickzedler.grocy.core.resources.settings_server_grocy
import com.patrickzedler.grocy.core.resources.settings_server_grocy_newer
import com.patrickzedler.grocy.core.resources.settings_server_logout
import com.patrickzedler.grocy.core.resources.settings_server_logout_description
import com.patrickzedler.grocy.core.resources.settings_server_reload
import com.patrickzedler.grocy.core.resources.settings_server_reload_description
import com.patrickzedler.grocy.core.resources.settings_server_reload_failed
import com.patrickzedler.grocy.core.resources.settings_server_reload_offline
import com.patrickzedler.grocy.core.resources.settings_server_restart_message
import com.patrickzedler.grocy.core.resources.settings_server_restart_title
import com.patrickzedler.grocy.core.resources.settings_server_url
import com.patrickzedler.grocy.core.resources.settings_server_user
import com.patrickzedler.grocy.core.resources.settings_server_version
import com.patrickzedler.grocy.core.resources.settings_server_version_check_failed
import com.patrickzedler.grocy.core.resources.settings_server_version_loading
import com.patrickzedler.grocy.core.resources.settings_server_version_unknown
import com.patrickzedler.grocy.core.resources.settings_server_version_up_to_date_message
import com.patrickzedler.grocy.core.resources.settings_server_version_up_to_date_title
import com.patrickzedler.grocy.core.resources.settings_server_version_update_message
import com.patrickzedler.grocy.core.resources.settings_server_version_update_title
import com.patrickzedler.grocy.feature.settings.impl.QuestionDialog
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuActions
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuViewModel
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffold
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffoldContent
import com.patrickzedler.grocy.feature.settings.impl.certificates.CertificateCheckEffect
import com.patrickzedler.grocy.feature.settings.impl.certificates.CertificatesViewModel
import com.patrickzedler.grocy.feature.settings.impl.certificates.certificateGroup
import com.patrickzedler.grocy.feature.settings.impl.certificates.encryptionGroup
import com.patrickzedler.grocy.feature.settings.impl.certificates.rememberClientCertificatePicker
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ServerSettingsScreen(
    viewModel: ServerSettingsViewModel,
    certificatesViewModel: CertificatesViewModel,
    menuViewModel: SettingsMenuViewModel,
    menuActions: SettingsMenuActions,
    onBackClick: () -> Unit,
    onGrocySettingsClick: () -> Unit,
    onPendingClick: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
) {
    val server by viewModel.server.collectAsStateWithLifecycle()
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val reloadState by viewModel.reloadState.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDemoServerDialog by rememberSaveable { mutableStateOf(false) }
    var showConfigDialog by rememberSaveable { mutableStateOf(false) }
    val certificates by certificatesViewModel.settings.collectAsStateWithLifecycle()
    val checkableServer by certificatesViewModel.checkableServer.collectAsStateWithLifecycle()
    val pickCertificate = rememberClientCertificatePicker(
        currentAlias = certificates?.clientAlias,
        onPicked = certificatesViewModel::setClientAlias,
    )

    CertificateCheckEffect(certificatesViewModel, snackbarHostState)

    LaunchedEffect(viewModel.error) {
        val message = when (viewModel.error) {
            ServerSettingsError.DEMO_SERVER_UNREACHABLE ->
                Res.string.settings_server_demo_switch_failed
            ServerSettingsError.VERSION_CHECK_FAILED ->
                Res.string.settings_server_version_check_failed
            null -> return@LaunchedEffect
        }
        // Cleared afterwards, a new key would cancel the snackbar while it shows
        snackbarHostState.showNewestSnackbar(getString(message))
        viewModel.onErrorShown()
    }

    LaunchedEffect(reloadState.error) {
        val message = when (reloadState.error) {
            RefreshError.OFFLINE -> Res.string.settings_server_reload_offline
            RefreshError.FAILED -> Res.string.settings_server_reload_failed
            null -> return@LaunchedEffect
        }
        // Cleared afterwards, a new key would cancel the snackbar while it shows
        snackbarHostState.showNewestSnackbar(getString(message))
        viewModel.onReloadErrorShown()
    }

    if (viewModel.isRestartOffered) {
        RestartDialog(
            onRestart = {
                viewModel.onRestartAnswered()
                onRestart()
            },
            onLater = viewModel::onRestartAnswered,
        )
    }

    if (showDemoServerDialog) {
        server?.let {
            DemoServerDialog(
                selectedUrl = it.connection.serverUrl,
                onDemoServerSelected = viewModel::switchDemoServer,
                onDismissRequest = { showDemoServerDialog = false },
            )
        }
    }

    if (showConfigDialog) {
        config?.let { ServerConfigDialog(it, onDismissRequest = { showConfigDialog = false }) }
    }

    viewModel.versionCheck?.let { check ->
        VersionCheckDialog(check = check, onDismissRequest = viewModel::onVersionCheckShown)
    }

    SettingsScaffold(
        title = stringResource(Res.string.settings_server),
        menuViewModel = menuViewModel,
        menuActions = menuActions,
        onBackClick = onBackClick,
        modifier = modifier,
        pane = pane,
        snackbarHostState = snackbarHostState,
    ) {
        // Empty only for the moment until the stored login is read
        server?.let {
            // What waits to be sent leads to its page, only while there is any
            if (!pending.isEmpty) {
                segmentedGroup(key = "pending") {
                    PendingChangesItem(
                        overview = pending,
                        index = 0,
                        count = 1,
                        onClick = onPendingClick,
                    )
                }
            }
            serverSettings(
                server = it,
                config = config,
                isLoadingVersion = viewModel.isLoadingVersion,
                isSwitchingDemoServer = viewModel.isSwitchingDemoServer,
                isCheckingVersion = viewModel.isCheckingVersion,
                isReloading = reloadState.isRefreshing,
                onUrlClick = { showDemoServerDialog = true },
                onVersionClick = viewModel::checkGrocyVersion,
                onReloadClick = viewModel::reloadConfiguration,
                onLogoutClick = viewModel::logout,
                onGrocySettingsClick = onGrocySettingsClick,
                onConfigClick = { showConfigDialog = true },
            )
        }
        // Android only, a browser keeps its certificates to itself
        if (areCertificatesSupported) {
            certificates?.let {
                certificateGroup(
                    title = Res.string.settings_certificates,
                    settings = it,
                    canCheckServer = checkableServer != null,
                    isChecking = certificatesViewModel.isChecking,
                    onClientClick = pickCertificate,
                    onClientRemove = { certificatesViewModel.setClientAlias(null) },
                    onTrustedRemove = certificatesViewModel::remove,
                    onCheckClick = certificatesViewModel::checkServer,
                )
                encryptionGroup(
                    isPostQuantumOn = it.postQuantum,
                    support = certificatesViewModel.postQuantumSupport,
                    onPostQuantumChange = certificatesViewModel::setPostQuantum,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.serverSettings(
    server: ServerState,
    config: ServerConfig?,
    isLoadingVersion: Boolean,
    isSwitchingDemoServer: Boolean,
    isCheckingVersion: Boolean,
    isReloading: Boolean,
    onUrlClick: () -> Unit,
    onVersionClick: () -> Unit,
    onReloadClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onGrocySettingsClick: () -> Unit,
    onConfigClick: () -> Unit,
) {
    if (server.isDemo) {
        segmentedGroup(key = "demo") {
            DemoServerWarning(onLogoutClick = onLogoutClick)
        }
    }
    // Grocy's web frontend names the user in its top bar; the app as soon as the login knows it
    val user = server.user
    val serverCount = if (user != null) 3 else 2
    segmentedGroup(key = "server") {
        ValueItem(
            title = stringResource(Res.string.settings_server_url),
            value = server.connection.serverUrl,
            icon = Res.drawable.ic_rounded_dns,
            index = 0,
            count = serverCount,
            // Only a demo can be swapped for another, an own server needs a new login
            onClick = if (server.isDemo) {
                { if (!isSwitchingDemoServer) onUrlClick() }
            } else {
                null
            },
            isLoading = isSwitchingDemoServer,
        )
        if (user != null) {
            ValueItem(
                title = stringResource(Res.string.settings_server_user),
                value = user,
                icon = Res.drawable.ic_rounded_person,
                index = 1,
                count = serverCount,
            )
        }
        ActionItem(
            title = stringResource(Res.string.settings_server_logout),
            description = stringResource(Res.string.settings_server_logout_description),
            icon = Res.drawable.ic_rounded_logout,
            index = serverCount - 1,
            count = serverCount,
            onClick = onLogoutClick,
        )
    }
    segmentedGroup(key = "grocy", title = Res.string.settings_server_grocy) {
        ValueItem(
            title = stringResource(Res.string.settings_server_version),
            value = server.grocyVersion ?: stringResource(
                if (isLoadingVersion) {
                    Res.string.settings_server_version_loading
                } else {
                    Res.string.settings_server_version_unknown
                },
            ),
            icon = Res.drawable.ic_rounded_info,
            index = 0,
            count = 2,
            isNumber = server.grocyVersion != null,
            note = server.grocyVersion?.let { version ->
                when (GrocyVersions.compatibility(version)) {
                    GrocyCompatibility.SUPPORTED -> null
                    GrocyCompatibility.NEWER ->
                        stringResource(Res.string.settings_server_grocy_newer)
                    GrocyCompatibility.TOO_OLD -> stringResource(
                        Res.string.login_error_unsupported_version,
                        version,
                        GrocyVersions.MINIMUM,
                    )
                }
            },
            // A second tap would only repeat the running check
            onClick = { if (!isCheckingVersion) onVersionClick() },
            isLoading = isCheckingVersion,
        )
        ActionItem(
            title = stringResource(Res.string.settings_grocy),
            icon = Res.drawable.ic_rounded_build,
            index = 1,
            count = 2,
            onClick = onGrocySettingsClick,
        )
    }
    segmentedGroup(key = "configuration") {
        val count = if (config != null) 2 else 1
        if (config != null) {
            ActionItem(
                title = stringResource(Res.string.settings_server_config),
                icon = Res.drawable.ic_rounded_tune,
                index = 0,
                count = count,
                onClick = onConfigClick,
            )
        }
        ActionItem(
            title = stringResource(Res.string.settings_server_reload),
            description = stringResource(Res.string.settings_server_reload_description),
            icon = Res.drawable.ic_rounded_refresh,
            index = count - 1,
            count = count,
            // A second tap would only repeat the running download
            onClick = { if (!isReloading) onReloadClick() },
            trailing = if (isReloading) {
                { LoadingIndicator(modifier = Modifier.size(40.dp)) }
            } else {
                null
            },
        )
    }
}

/** What the loaded configuration turned on and off and its values; a reload updates it. */
@Composable
private fun ServerConfigDialog(config: ServerConfig, onDismissRequest: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val features = serverFeaturesOf(config)
    val enabled = features.filter { it.isEnabled }.map { stringResource(it.name) }
    val disabled = features.filterNot { it.isEnabled }.map { stringResource(it.name) }
    val values = listOfNotNull(
        stringResource(Res.string.settings_server_config_currency, config.currency),
        stringResource(Res.string.settings_server_config_energy_unit, config.energyUnit),
        stringResource(Res.string.settings_server_config_grocycode, grocycodeTypeOf(config)),
        config.barcodeLookupPlugin?.let {
            stringResource(Res.string.settings_server_config_barcode_plugin, it)
        },
    )
    val markup = serverConfigMarkup(
        listOf(
            stringResource(Res.string.settings_server_config_enabled) to enabled,
            stringResource(Res.string.settings_server_config_disabled) to disabled,
            stringResource(Res.string.settings_server_config_values) to values,
        ),
    )
    ScrollableAlertDialog(onDismissRequest = onDismissRequest) {
        ScrollableAlertDialogContent(
            title = { Text(stringResource(Res.string.settings_server_config)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptic.confirm()
                        onDismissRequest()
                    },
                    modifier = Modifier.clickCursor(),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(Res.string.action_close))
                }
            },
        ) {
            FormattedText(text = markup, isDialog = true)
        }
    }
}

/** A value of the server, clickable if [onClick] is given, with a loading indicator at its end. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ValueItem(
    title: String,
    value: String,
    icon: DrawableResource,
    index: Int,
    count: Int,
    onClick: (() -> Unit)? = null,
    isLoading: Boolean = false,
    isNumber: Boolean = false,
    note: String? = null,
) {
    val haptic = LocalHapticFeedback.current
    val shapes = ListItemDefaults.segmentedShapes(index = index, count = count)
    val trailing: (@Composable () -> Unit)? = if (isLoading) {
        { LoadingIndicator(modifier = Modifier.size(40.dp)) }
    } else {
        null
    }
    // The version arrives later on a first visit, a switched demo changes the address
    val supporting: @Composable () -> Unit = {
        Column {
            Text(
                text = value,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                // Every digit equally wide, so a "1" is no narrower than a "5"
                style = if (isNumber) {
                    LocalTextStyle.current.withTabularNumbers()
                } else {
                    LocalTextStyle.current
                },
            )
            note?.let { Text(it) }
        }
    }

    if (onClick == null) {
        ListItem(
            modifier = Modifier.fillMaxWidth(),
            leadingContent = { SettingIcon(icon) },
            trailingContent = trailing,
            supportingContent = supporting,
            shapes = shapes,
            colors = SegmentedListDefaults.colors(),
            content = { Text(title) },
        )
    } else {
        SegmentedListItem(
            onClick = {
                haptic.confirm()
                onClick()
            },
            shapes = shapes,
            colors = SegmentedListDefaults.colors(),
            modifier = Modifier.fillMaxWidth().clickCursor(),
            verticalAlignment = Alignment.CenterVertically,
            leadingContent = { SettingIcon(icon) },
            trailingContent = trailing,
            supportingContent = supporting,
            content = { Text(title) },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ActionItem(
    title: String,
    icon: DrawableResource,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    description: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current

    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = { SettingIcon(icon) },
        trailingContent = trailing,
        supportingContent = description?.let { { Text(it) } },
        content = { Text(title) },
    )
}

@Composable
private fun SettingIcon(icon: DrawableResource) {
    LeadingTrailingContentWrapper {
        Icon(painter = painterResource(icon), contentDescription = null)
    }
}

/** Asked after the configuration was reloaded; dismissing it counts as later. */
@Composable
private fun RestartDialog(
    onRestart: () -> Unit,
    onLater: () -> Unit,
) {
    QuestionDialog(
        title = stringResource(Res.string.settings_server_restart_title),
        message = stringResource(Res.string.settings_server_restart_message),
        confirmText = stringResource(Res.string.action_restart),
        dismissText = stringResource(Res.string.action_later),
        onConfirm = onRestart,
        onDismiss = onLater,
    )
}

/** The answer of a version check; a newer Grocy links to its release. */
@Composable
private fun VersionCheckDialog(
    check: GrocyVersionCheck,
    onDismissRequest: () -> Unit,
) {
    when (check) {
        is GrocyVersionCheck.UpToDate -> TextDialog(
            title = stringResource(Res.string.settings_server_version_up_to_date_title),
            text = stringResource(
                Res.string.settings_server_version_up_to_date_message,
                check.serverVersion,
            ),
            onDismissRequest = onDismissRequest,
        )
        is GrocyVersionCheck.Available -> TextDialog(
            title = stringResource(Res.string.settings_server_version_update_title),
            text = stringResource(
                Res.string.settings_server_version_update_message,
                check.latestVersion,
                check.serverVersion,
            ),
            onDismissRequest = onDismissRequest,
            link = check.releaseUrl,
        )
        // Shown as snackbar
        GrocyVersionCheck.Failed -> Unit
    }
}

@Preview
@Composable
private fun ServerSettingsDemoPreview() {
    GrocyTheme {
        SettingsScaffoldContent(
            title = stringResource(Res.string.settings_server),
            menuActions = SettingsMenuActions(
                onLogClick = {},
                logSource = LogSource.LOGCAT,
            ),
            onBackClick = {},
            onHelpClick = {},
            onFeedbackClick = {},
        ) {
            serverSettings(
                server = ServerState(
                             ServerConnection.Demo(),
                             grocyVersion = "4.7.1",
                             user = "Demo User",
                         ),
                config = ServerConfig(equipment = false),
                isLoadingVersion = false,
                isSwitchingDemoServer = false,
                isCheckingVersion = true,
                isReloading = false,
                onUrlClick = {},
                onVersionClick = {},
                onReloadClick = {},
                onLogoutClick = {},
                onGrocySettingsClick = {},
                onConfigClick = {},
            )
        }
    }
}
