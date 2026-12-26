package com.patrickzedler.grocy.feature.login.impl.manual

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.patrickzedler.grocy.core.design.component.AppBarIconButton
import com.patrickzedler.grocy.core.design.component.ConnectedButtonGroup
import com.patrickzedler.grocy.core.design.component.FieldLabel
import com.patrickzedler.grocy.core.design.component.FormTextFieldDefaults
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.LocalFormFocus
import com.patrickzedler.grocy.core.design.component.NavigateBackButton
import com.patrickzedler.grocy.core.design.component.FormSecureTextField
import com.patrickzedler.grocy.core.design.component.FormTextField
import com.patrickzedler.grocy.core.design.component.SegmentedContainer
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.SegmentedListScreen
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.insetItem
import com.patrickzedler.grocy.core.design.component.rememberFormFocus
import com.patrickzedler.grocy.core.design.component.requiredFieldsNote
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.design.component.tryOpenUri
import com.patrickzedler.grocy.core.forms.GroupItem
import com.patrickzedler.grocy.core.forms.GroupItems
import com.patrickzedler.grocy.core.forms.connectedFields
import com.patrickzedler.grocy.core.forms.fieldItem
import com.patrickzedler.grocy.core.forms.radioChoiceItems
import com.patrickzedler.grocy.core.forms.rowItem
import com.patrickzedler.grocy.core.network.RequestHeaderError
import com.patrickzedler.grocy.core.network.ServerUrl
import com.patrickzedler.grocy.core.network.areCertificatesSupported
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.certificates_login_description
import com.patrickzedler.grocy.core.resources.ic_rounded_add
import com.patrickzedler.grocy.core.resources.ic_rounded_check
import com.patrickzedler.grocy.core.resources.ic_rounded_delete
import com.patrickzedler.grocy.core.resources.ic_rounded_dns
import com.patrickzedler.grocy.core.resources.ic_rounded_key
import com.patrickzedler.grocy.core.resources.ic_rounded_language
import com.patrickzedler.grocy.core.resources.login_browser
import com.patrickzedler.grocy.core.resources.login_browser_description
import com.patrickzedler.grocy.core.resources.login_browser_done
import com.patrickzedler.grocy.core.resources.login_browser_done_description
import com.patrickzedler.grocy.core.resources.login_browser_remove
import com.patrickzedler.grocy.core.resources.login_manual_add_header
import com.patrickzedler.grocy.core.resources.login_manual_add_header_description
import com.patrickzedler.grocy.core.resources.login_manual_addon_slug
import com.patrickzedler.grocy.core.resources.login_manual_addon_slug_hint
import com.patrickzedler.grocy.core.resources.login_manual_api_key
import com.patrickzedler.grocy.core.resources.login_manual_connect
import com.patrickzedler.grocy.core.resources.login_manual_create_key
import com.patrickzedler.grocy.core.resources.login_manual_create_key_description
import com.patrickzedler.grocy.core.resources.login_manual_group_addon
import com.patrickzedler.grocy.core.resources.login_manual_group_grocy
import com.patrickzedler.grocy.core.resources.login_manual_group_headers
import com.patrickzedler.grocy.core.resources.login_manual_ha_create_token
import com.patrickzedler.grocy.core.resources.login_manual_ha_create_token_description
import com.patrickzedler.grocy.core.resources.login_manual_ha_token
import com.patrickzedler.grocy.core.resources.login_manual_ha_unsupported
import com.patrickzedler.grocy.core.resources.login_manual_ha_url
import com.patrickzedler.grocy.core.resources.login_manual_ha_url_hint
import com.patrickzedler.grocy.core.resources.login_manual_header_duplicate
import com.patrickzedler.grocy.core.resources.login_manual_header_invalid_name
import com.patrickzedler.grocy.core.resources.login_manual_header_invalid_value
import com.patrickzedler.grocy.core.resources.login_manual_header_name
import com.patrickzedler.grocy.core.resources.login_manual_header_remove
import com.patrickzedler.grocy.core.resources.login_manual_header_reserved
import com.patrickzedler.grocy.core.resources.login_manual_header_value
import com.patrickzedler.grocy.core.resources.login_manual_server_type
import com.patrickzedler.grocy.core.resources.login_manual_server_type_description
import com.patrickzedler.grocy.core.resources.login_manual_server_url
import com.patrickzedler.grocy.core.resources.login_manual_type_grocy
import com.patrickzedler.grocy.core.resources.login_manual_type_home_assistant
import com.patrickzedler.grocy.core.resources.login_manual_url_invalid
import com.patrickzedler.grocy.core.resources.login_manual_use_grocy
import com.patrickzedler.grocy.core.resources.login_title
import com.patrickzedler.grocy.core.resources.settings_certificates
import com.patrickzedler.grocy.core.ui.BrowserLoginDialog
import com.patrickzedler.grocy.feature.login.impl.LoginErrorItem
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LoginManualScreen(
    viewModel: LoginManualViewModel,
    onBackClick: () -> Unit,
    onCertificatesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val isEditable = !viewModel.isLoggingIn
    val isHomeAssistant = viewModel.serverType == ServerType.HOME_ASSISTANT

    // A login saves nothing, Ctrl+S stays the browser's
    val listState = rememberLazyListState()
    val formFocus = rememberFormFocus(listState, saveLabel = null) {
        viewModel.connect()
        true
    }
    CompositionLocalProvider(LocalFormFocus provides formFocus) {
        SegmentedListScreen(
            title = stringResource(Res.string.login_title),
            modifier = modifier,
            listState = listState,
            navigationIcon = { NavigateBackButton(onClick = onBackClick) },
        ) {
            requiredFieldsNote(formFocus)
            segmentedGroup(key = "type") {
                GroupItems(
                    *radioChoiceItems(
                        title = { stringResource(Res.string.login_manual_server_type) },
                        hint = { stringResource(Res.string.login_manual_server_type_description) },
                        options = ServerType.entries,
                        selected = viewModel.serverType,
                        onSelect = viewModel::selectServerType,
                        optionLabel = { it.label() },
                        enabled = isEditable,
                    ),
                )
            }

            when {
                !isHomeAssistant -> grocyGroup(
                    viewModel = viewModel,
                    enabled = isEditable,
                    onCreateKeyClick = {
                        viewModel.grocyAddress?.let { uriHandler.tryOpenUri("$it/manageapikeys") }
                    },
                )

                viewModel.isHomeAssistantSupported -> homeAssistantGroups(
                    viewModel = viewModel,
                    enabled = isEditable,
                    onCreateTokenClick = {
                        viewModel.normalizedHomeAssistantUrl?.let {
                            uriHandler.tryOpenUri("$it/profile/security")
                        }
                    },
                )

                else -> homeAssistantUnsupportedGroup(
                    onUseGrocyClick = { viewModel.selectServerType(ServerType.GROCY) },
                )
            }

            if (!isHomeAssistant && viewModel.areHeadersSupported) {
                headersGroup(viewModel = viewModel, enabled = isEditable)
            }

            // A server that demands a client certificate answers nothing without it
            if (areCertificatesSupported) {
                segmentedGroup(key = "certificates") {
                    CertificatesItem(enabled = isEditable, onClick = onCertificatesClick)
                }
            }

            if (!isHomeAssistant || viewModel.isHomeAssistantSupported) {
                viewModel.error?.let { error ->
                    segmentedGroup(key = "error") {
                        LoginErrorItem(error = error, index = 0, count = 1)
                    }
                }
                // The primary action of the form, on the background like a dialog's buttons
                insetItem(key = "connect") {
                    ConnectButton(
                        isLoggingIn = viewModel.isLoggingIn,
                        enabled = viewModel.canConnect,
                        onClick = viewModel::connect,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CertificatesItem(enabled: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        enabled = enabled,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(enabled = enabled),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            LeadingTrailingContentWrapper {
                Icon(
                    painter = painterResource(Res.drawable.ic_rounded_key),
                    contentDescription = null,
                )
            }
        },
        supportingContent = {
            Text(stringResource(Res.string.certificates_login_description))
        },
        content = { Text(stringResource(Res.string.settings_certificates)) },
    )
}

private fun LazyListScope.grocyGroup(
    viewModel: LoginManualViewModel,
    enabled: Boolean,
    onCreateKeyClick: () -> Unit,
) {
    segmentedGroup(key = "grocy", title = Res.string.login_manual_group_grocy) {
        GroupItems(
            schemeItem(viewModel.scheme, viewModel::selectScheme, enabled),
            // Where Grocy is and its key belong together
            connectedFields(
                fieldItem {
                    AddressField(
                        state = viewModel.grocyUrl,
                        label = stringResource(Res.string.login_manual_server_url),
                        isInvalid = viewModel.grocyUrl.text.isNotBlank() &&
                            viewModel.normalizedGrocyUrl == null,
                        enabled = enabled,
                    )
                },
                fieldItem {
                    SecretField(
                        state = viewModel.apiKey,
                        label = stringResource(Res.string.login_manual_api_key),
                        required = true,
                        enabled = enabled,
                        // The headers below come next when there are any
                        imeAction = if (viewModel.headers.isEmpty()) {
                            ImeAction.Done
                        } else {
                            ImeAction.Next
                        },
                        onDone = viewModel::connect,
                    )
                },
            ),
            rowItem { index, count ->
                LinkItem(
                    title = stringResource(Res.string.login_manual_create_key),
                    description = stringResource(Res.string.login_manual_create_key_description),
                    icon = Res.drawable.ic_rounded_key,
                    enabled = enabled && viewModel.normalizedGrocyUrl != null,
                    index = index,
                    count = count,
                    onClick = onCreateKeyClick,
                )
            },
        )
    }
}

/**
 * Headers for a proxy in front of Grocy that asks for a login of its own, each a name and a
 * secret value, and an item that adds one.
 */
private fun LazyListScope.headersGroup(viewModel: LoginManualViewModel, enabled: Boolean) {
    segmentedGroup(key = "headers", title = Res.string.login_manual_group_headers) {
        val headers = viewModel.headers
        GroupItems(
            if (viewModel.isBrowserLoginSupported) {
                rowItem { index, count ->
                    BrowserLoginItem(
                        viewModel = viewModel,
                        enabled = enabled,
                        index = index,
                        count = count,
                    )
                }
            } else {
                null
            },
            *headers.mapIndexed { index, header ->
                headerItem(
                    header = header,
                    error = viewModel.headerErrors.getOrNull(index),
                    isLast = index == headers.lastIndex,
                    enabled = enabled,
                    onRemove = { viewModel.removeHeader(header) },
                    onDone = viewModel::connect,
                )
            }.toTypedArray(),
            rowItem { index, count ->
                LinkItem(
                    title = stringResource(Res.string.login_manual_add_header),
                    description = stringResource(Res.string.login_manual_add_header_description),
                    icon = Res.drawable.ic_rounded_add,
                    enabled = enabled,
                    index = index,
                    count = count,
                    onClick = viewModel::addHeader,
                )
            },
        )
    }
}

/**
 * The login on the proxy's page in the browser, which opens it; once done it says so and can
 * be removed again.
 */
@Composable
private fun BrowserLoginItem(
    viewModel: LoginManualViewModel,
    enabled: Boolean,
    index: Int,
    count: Int,
) {
    val isDone = viewModel.hasBrowserLogin
    LinkItem(
        title = stringResource(
            if (isDone) Res.string.login_browser_done else Res.string.login_browser,
        ),
        description = stringResource(
            if (isDone) {
                Res.string.login_browser_done_description
            } else {
                Res.string.login_browser_description
            },
        ),
        icon = if (isDone) Res.drawable.ic_rounded_check else Res.drawable.ic_rounded_language,
        enabled = enabled && viewModel.grocyAddress != null,
        index = index,
        count = count,
        onClick = viewModel::openBrowserLogin,
        trailing = if (isDone) {
            {
                AppBarIconButton(
                    painter = painterResource(Res.drawable.ic_rounded_delete),
                    contentDescription = stringResource(Res.string.login_browser_remove),
                    onClick = viewModel::removeBrowserLogin,
                )
            }
        } else {
            null
        },
    )
    viewModel.browserLoginAddress?.let { address ->
        BrowserLoginDialog(
            serverUrl = address,
            onServerPage = viewModel::onBrowserPage,
            onDismissRequest = viewModel::closeBrowserLogin,
        )
    }
}

/**
 * Name and value of a header as two connected fields, the name's last action removes the header;
 * an added one takes the focus for its name.
 */
private fun headerItem(
    header: HeaderInput,
    error: RequestHeaderError?,
    isLast: Boolean,
    enabled: Boolean,
    onRemove: () -> Unit,
    onDone: () -> Unit,
): GroupItem {
    val nameError = when (error) {
        RequestHeaderError.InvalidName -> Res.string.login_manual_header_invalid_name
        RequestHeaderError.Reserved -> Res.string.login_manual_header_reserved
        RequestHeaderError.Duplicate -> Res.string.login_manual_header_duplicate
        RequestHeaderError.InvalidValue, null -> null
    }
    val valueError = Res.string.login_manual_header_invalid_value
        .takeIf { error == RequestHeaderError.InvalidValue }
    // A header's name and value belong together; the header keeps their state when one before
    // it is removed
    return checkNotNull(
        connectedFields(
            fieldItem {
                val nameText = nameError?.let { stringResource(it) }
                FormTextField(
                    state = header.name,
                    label = { FieldLabel(stringResource(Res.string.login_manual_header_name)) },
                    trailingIcon = {
                        AppBarIconButton(
                            painter = painterResource(Res.drawable.ic_rounded_delete),
                            contentDescription =
                                stringResource(Res.string.login_manual_header_remove),
                            onClick = onRemove,
                        )
                    },
                    supportingText = nameText?.let { { Text(it) } },
                    isError = nameText != null,
                    errorMessage = nameText,
                    enabled = enabled,
                    autoFocus = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            fieldItem {
                SecretField(
                    state = header.value,
                    label = stringResource(Res.string.login_manual_header_value),
                    enabled = enabled,
                    isError = valueError != null,
                    supportingText = valueError?.let { stringResource(it) },
                    imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
                    onDone = onDone,
                    // A proxy's secret, not the password of an account
                    isPassword = false,
                )
            },
            key = header,
        ),
    )
}

private fun LazyListScope.homeAssistantGroups(
    viewModel: LoginManualViewModel,
    enabled: Boolean,
    onCreateTokenClick: () -> Unit,
) {
    segmentedGroup(
        key = "home_assistant",
        title = Res.string.login_manual_type_home_assistant,
    ) {
        GroupItems(
            schemeItem(viewModel.scheme, viewModel::selectScheme, enabled),
            fieldItem {
                AddressField(
                    state = viewModel.homeAssistantUrl,
                    label = stringResource(Res.string.login_manual_ha_url),
                    hint = stringResource(Res.string.login_manual_ha_url_hint),
                    isInvalid = viewModel.homeAssistantUrl.text.isNotBlank() &&
                        viewModel.normalizedHomeAssistantUrl == null,
                    enabled = enabled,
                )
            },
            fieldItem {
                SecretField(
                    state = viewModel.homeAssistantToken,
                    label = stringResource(Res.string.login_manual_ha_token),
                    required = true,
                    enabled = enabled,
                )
            },
            rowItem { index, count ->
                LinkItem(
                    title = stringResource(Res.string.login_manual_ha_create_token),
                    description =
                        stringResource(Res.string.login_manual_ha_create_token_description),
                    icon = Res.drawable.ic_rounded_key,
                    enabled = enabled && viewModel.normalizedHomeAssistantUrl != null,
                    index = index,
                    count = count,
                    onClick = onCreateTokenClick,
                )
            },
        )
    }
    segmentedGroup(key = "addon", title = Res.string.login_manual_group_addon) {
        GroupItems(
            fieldItem {
                FormTextField(
                    state = viewModel.addonSlug,
                    label = {
                        FieldLabel(stringResource(Res.string.login_manual_addon_slug), true)
                    },
                    supportingText = {
                        Text(stringResource(Res.string.login_manual_addon_slug_hint))
                    },
                    enabled = enabled,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            fieldItem {
                SecretField(
                    state = viewModel.apiKey,
                    label = stringResource(Res.string.login_manual_api_key),
                    required = true,
                    enabled = enabled,
                    imeAction = ImeAction.Done,
                    onDone = viewModel::connect,
                )
            },
        )
    }
}

private fun LazyListScope.homeAssistantUnsupportedGroup(onUseGrocyClick: () -> Unit) {
    segmentedGroup(
        key = "home_assistant_unsupported",
        title = Res.string.login_manual_type_home_assistant,
    ) {
        SegmentedContainer(index = 0, count = 2) {
            Text(
                text = stringResource(Res.string.login_manual_ha_unsupported),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        LinkItem(
            title = stringResource(Res.string.login_manual_use_grocy),
            description = null,
            icon = Res.drawable.ic_rounded_dns,
            enabled = true,
            index = 1,
            count = 2,
            onClick = onUseGrocyClick,
        )
    }
}

/**
 * The scheme buttons right above the address, without an item, as the scheme belongs to it; the
 * space below them is the one between an item and a field.
 */
private fun schemeItem(
    scheme: ServerUrl.Scheme,
    onSchemeChange: (ServerUrl.Scheme) -> Unit,
    enabled: Boolean,
): GroupItem = fieldItem {
    Column {
        ConnectedButtonGroup(
            options = ServerUrl.Scheme.entries,
            checked = scheme,
            onCheckedChange = onSchemeChange,
            enabled = enabled,
            onBackground = true,
            // Protocol names, not translated
            label = { it.name.uppercase() },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(FormTextFieldDefaults.SpacingAbove))
    }
}

/** The server's address, without the scheme of the buttons above. */
@Composable
private fun AddressField(
    state: TextFieldState,
    label: String,
    isInvalid: Boolean,
    enabled: Boolean,
    hint: String? = null,
) {
    val invalidText = stringResource(Res.string.login_manual_url_invalid)
    val supportingText = if (isInvalid) invalidText else hint
    FormTextField(
        state = state,
        // Every address is needed to connect
        label = { FieldLabel(label, required = true) },
        supportingText = supportingText?.let { { Text(it) } },
        isError = isInvalid,
        errorMessage = invalidText.takeIf { isInvalid },
        enabled = enabled,
        lineLimits = TextFieldLineLimits.SingleLine,
        // The first thing to enter, unless the address came with the link or scan
        autoFocus = state.text.isEmpty(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SecretField(
    state: TextFieldState,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
    isError: Boolean = false,
    supportingText: String? = null,
    isPassword: Boolean = true,
    required: Boolean = false,
) {
    FormSecureTextField(
        state = state,
        label = { FieldLabel(label, required) },
        supportingText = supportingText?.let { { Text(it) } },
        isError = isError,
        errorMessage = supportingText.takeIf { isError },
        enabled = enabled,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            autoCorrectEnabled = false,
            imeAction = imeAction,
        ),
        onKeyboardAction = { performDefaultAction ->
            if (imeAction == ImeAction.Done) onDone() else performDefaultAction()
        },
        // Password managers offer the key they keep for this app
        modifier = modifier.fillMaxWidth().then(
            if (isPassword) Modifier.semantics { contentType = ContentType.Password } else Modifier,
        ),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LinkItem(
    title: String,
    description: String?,
    icon: DrawableResource,
    enabled: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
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
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().clickCursor(enabled = enabled),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            LeadingTrailingContentWrapper {
                Icon(painter = painterResource(icon), contentDescription = null)
            }
        },
        supportingContent = description?.let { { Text(it) } },
        trailingContent = trailing,
        content = { Text(title) },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectButton(
    isLoggingIn: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val buttonHeight = ButtonDefaults.MediumContainerHeight

    Button(
        onClick = {
            haptic.confirm()
            onClick()
        },
        enabled = enabled,
        shapes = ButtonDefaults.shapesFor(buttonHeight),
        contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = buttonHeight)
            .clickCursor(enabled = enabled),
    ) {
        if (isLoggingIn) {
            LoadingIndicator(modifier = Modifier.size(32.dp))
        } else {
            Text(
                text = stringResource(Res.string.login_manual_connect),
                style = ButtonDefaults.textStyleFor(buttonHeight),
            )
        }
    }
}

@Composable
private fun ServerType.label(): String =
    stringResource(
        when (this) {
            ServerType.GROCY -> Res.string.login_manual_type_grocy
            ServerType.HOME_ASSISTANT -> Res.string.login_manual_type_home_assistant
        },
    )
