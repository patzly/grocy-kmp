package com.patrickzedler.grocy.feature.settings.impl.grocy

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.log.LogSource
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.design.GrocyTheme
import com.patrickzedler.grocy.core.design.component.LeadingTrailingContentWrapper
import com.patrickzedler.grocy.core.design.component.ScreenPane
import com.patrickzedler.grocy.core.design.component.SegmentedListDefaults
import com.patrickzedler.grocy.core.design.component.clickCursor
import com.patrickzedler.grocy.core.design.component.confirm
import com.patrickzedler.grocy.core.design.component.segmentedGroup
import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.network.GrocyApiException
import com.patrickzedler.grocy.core.resources.Res
import com.patrickzedler.grocy.core.resources.ic_rounded_box
import com.patrickzedler.grocy.core.resources.ic_rounded_cloud_sync
import com.patrickzedler.grocy.core.resources.ic_rounded_group
import com.patrickzedler.grocy.core.resources.ic_rounded_key
import com.patrickzedler.grocy.core.resources.ic_rounded_person
import com.patrickzedler.grocy.core.resources.settings_grocy
import com.patrickzedler.grocy.core.resources.settings_stock
import com.patrickzedler.grocy.core.resources.settings_user
import com.patrickzedler.grocy.core.resources.settings_user_synced
import com.patrickzedler.grocy.core.resources.settings_user_synced_hint
import com.patrickzedler.grocy.core.resources.user_change_password
import com.patrickzedler.grocy.core.resources.users_manage
import com.patrickzedler.grocy.feature.settings.api.GrocySettingsPage
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuActions
import com.patrickzedler.grocy.feature.settings.impl.SettingsMenuViewModel
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffold
import com.patrickzedler.grocy.feature.settings.impl.SettingsScaffoldContent
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The server's feature flags, which hide the pages of switched off features like Grocy. */
/**
 * Grocy's settings: the server's features and who is logged in, for their own account; the
 * latter is downloaded when no download stored it yet.
 */
internal class GrocySettingsViewModel(
    val serverConfig: StateFlow<ServerConfig?>,
    repository: MasterDataRepository,
) : ViewModel() {

    /** The logged in user, null until known. */
    val currentUserId: StateFlow<Int?> =
        repository.currentUserId.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            if (repository.currentUserId.first() != null) return@launch
            try {
                repository.refreshCurrentUser()
            } catch (e: CancellationException) {
                throw e
            } catch (_: GrocyApiException) {
                // "Change password" stays off until the next time
            }
        }
    }
}

/** Where the items of Grocy's settings lead. */
internal class GrocySettingsLinks(
    val onStockSettingsClick: () -> Unit,
    val onPageClick: (GrocySettingsPage) -> Unit,
    val onUserSettingsClick: () -> Unit,
    val onManageUsersClick: () -> Unit,
    /** The own account's form with "Change password" on, like Grocy's user menu. */
    val onChangePasswordClick: (userId: Int) -> Unit,
)

/**
 * Grocy's settings like the "Settings" menu of its web frontend: a note that the server keeps
 * them for the user, the settings of the user a page per area (hidden like Grocy's entries for
 * switched off features), then Grocy's user settings.
 */
@Composable
internal fun GrocySettingsScreen(
    viewModel: GrocySettingsViewModel,
    menuViewModel: SettingsMenuViewModel,
    menuActions: SettingsMenuActions,
    links: GrocySettingsLinks,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    pane: ScreenPane? = null,
) {
    val config by viewModel.serverConfig.collectAsStateWithLifecycle()
    val currentUserId by viewModel.currentUserId.collectAsStateWithLifecycle()

    SettingsScaffold(
        title = stringResource(Res.string.settings_grocy),
        menuViewModel = menuViewModel,
        menuActions = menuActions,
        onBackClick = onBackClick,
        modifier = modifier,
        pane = pane,
        // Opened from the server settings, also beside the categories
        hasBackButton = true,
    ) {
        // Shown while the configuration is unknown, Grocy's defaults have every feature on
        grocySettings(config ?: ServerConfig(), currentUserId, links)
    }
}

private fun LazyListScope.grocySettings(
    config: ServerConfig,
    currentUserId: Int?,
    links: GrocySettingsLinks,
) {
    segmentedGroup(key = "synced") {
        SyncedItem()
    }
    val pages = GrocySettingsPage.entries.filter { it.isAvailable(config) }
    // Grocy shows its stock settings without the stock feature too, they hold the presets
    val count = pages.size + 1
    segmentedGroup(key = "pages") {
        PageItem(
            title = stringResource(Res.string.settings_stock),
            icon = Res.drawable.ic_rounded_box,
            index = 0,
            count = count,
            onClick = links.onStockSettingsClick,
        )
        pages.forEachIndexed { index, page ->
            PageItem(
                title = stringResource(page.title),
                icon = page.icon,
                index = index + 1,
                count = count,
                onClick = { links.onPageClick(page) },
            )
        }
    }
    // Like Grocy's settings and user menus
    segmentedGroup(key = "user") {
        PageItem(
            title = stringResource(Res.string.settings_user),
            icon = Res.drawable.ic_rounded_person,
            index = 0,
            count = 3,
            onClick = links.onUserSettingsClick,
        )
        PageItem(
            title = stringResource(Res.string.users_manage),
            icon = Res.drawable.ic_rounded_group,
            index = 1,
            count = 3,
            onClick = links.onManageUsersClick,
        )
        PageItem(
            title = stringResource(Res.string.user_change_password),
            icon = Res.drawable.ic_rounded_key,
            index = 2,
            count = 3,
            enabled = currentUserId != null,
            onClick = { currentUserId?.let(links.onChangePasswordClick) },
        )
    }
}

/** Not a setting: says that Grocy keeps these settings for the user, not this device. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SyncedItem() {
    ListItem(
        modifier = Modifier.fillMaxWidth(),
        leadingContent = { PageIcon(Res.drawable.ic_rounded_cloud_sync) },
        supportingContent = { Text(stringResource(Res.string.settings_user_synced_hint)) },
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = SegmentedListDefaults.colors(),
        content = { Text(stringResource(Res.string.settings_user_synced)) },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PageItem(
    title: String,
    icon: DrawableResource,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current

    SegmentedListItem(
        onClick = {
            haptic.confirm()
            onClick()
        },
        enabled = enabled,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = SegmentedListDefaults.colors(),
        modifier = Modifier.fillMaxWidth().clickCursor(enabled),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = { PageIcon(icon) },
        content = { Text(title) },
    )
}

@Composable
private fun PageIcon(icon: DrawableResource) {
    LeadingTrailingContentWrapper {
        Icon(painter = painterResource(icon), contentDescription = null)
    }
}

@Preview
@Composable
private fun GrocySettingsPreview() {
    GrocyTheme {
        SettingsScaffoldContent(
            title = stringResource(Res.string.settings_grocy),
            menuActions = SettingsMenuActions(
                onLogClick = {},
                logSource = LogSource.LOGCAT,
            ),
            onBackClick = {},
            onHelpClick = {},
            onFeedbackClick = {},
        ) {
            grocySettings(ServerConfig(), 1, GrocySettingsLinks({}, {}, {}, {}, {}))
        }
    }
}
