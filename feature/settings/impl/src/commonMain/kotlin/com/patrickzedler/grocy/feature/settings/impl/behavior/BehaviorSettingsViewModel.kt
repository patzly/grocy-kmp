package com.patrickzedler.grocy.feature.settings.impl.behavior

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrickzedler.grocy.core.data.settings.BehaviorSettingsRepository
import com.patrickzedler.grocy.core.model.BehaviorSettings
import com.patrickzedler.grocy.core.model.DateInputOrder
import com.patrickzedler.grocy.core.model.LauncherShortcut
import com.patrickzedler.grocy.core.model.ProductFactsSource
import com.patrickzedler.grocy.core.model.server.ServerConfig
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The behavior settings, kept on the device; every change is saved at once. */
internal class BehaviorSettingsViewModel(
    private val repository: BehaviorSettingsRepository,
    serverConfig: StateFlow<ServerConfig?>,
    private val maxShortcuts: Int,
) : ViewModel() {

    /** Read at app start, so the page shows the stored values in its first frame. */
    val settings: StateFlow<BehaviorSettings?> = repository.settings

    /** The app icon's shortcuts to choose from, null where the platform has none. */
    val shortcuts: StateFlow<ShortcutSelection?> =
        combine(serverConfig, repository.settings, ::selectionOf).stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            selectionOf(serverConfig.value, repository.settings.value),
        )

    private fun selectionOf(config: ServerConfig?, settings: BehaviorSettings?) =
        if (maxShortcuts > 0 && config != null && settings != null) {
            ShortcutSelection.of(config, settings.launcherShortcuts, maxShortcuts)
        } else {
            null
        }

    fun setSource(source: ProductFactsSource, enabled: Boolean) = update {
        val sources = it.productFactsSources
        it.copy(productFactsSources = if (enabled) sources + source else sources - source)
    }

    fun setDateKeyboard(enabled: Boolean) = update { it.copy(dateKeyboard = enabled) }

    fun setDateInputOrder(order: DateInputOrder) = update { it.copy(dateInputOrder = order) }

    fun setBarcodeUsesAmount(enabled: Boolean) = update { it.copy(barcodeUsesAmount = enabled) }

    fun setBrandInProductName(enabled: Boolean) = update { it.copy(brandInProductName = enabled) }

    fun setCentsPrices(enabled: Boolean) = update { it.copy(centsPrices = enabled) }

    fun setShortcut(shortcut: LauncherShortcut, enabled: Boolean) = update {
        val shortcuts = it.launcherShortcuts
        it.copy(launcherShortcuts = if (enabled) shortcuts + shortcut else shortcuts - shortcut)
    }

    private fun update(transform: (BehaviorSettings) -> BehaviorSettings) {
        viewModelScope.launch { repository.update(transform) }
    }
}
