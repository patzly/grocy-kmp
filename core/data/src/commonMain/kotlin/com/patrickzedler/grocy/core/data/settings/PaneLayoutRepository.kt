package com.patrickzedler.grocy.core.data.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** How the user shares the window between a list and its details, read at app start. */
class PaneLayoutRepository(
    private val settingsStore: SettingsStore,
    scope: CoroutineScope,
) {
    /**
     * The list's width in percent of the window, [DEFAULT_LIST_PANE_WIDTH] until changed; null
     * for the moment until it is read.
     */
    val listPaneWidth: StateFlow<Int?> = settingsStore.listPaneWidth
        .map { it ?: DEFAULT_LIST_PANE_WIDTH }
        .stateIn(scope, SharingStarted.Eagerly, null)

    suspend fun saveListPaneWidth(percent: Int) {
        settingsStore.setListPaneWidth(percent)
    }

    companion object {
        /** Half and half, Material's first anchor. */
        const val DEFAULT_LIST_PANE_WIDTH = 50
    }
}
