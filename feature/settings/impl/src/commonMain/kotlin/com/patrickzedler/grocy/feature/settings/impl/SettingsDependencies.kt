package com.patrickzedler.grocy.feature.settings.impl

import com.patrickzedler.grocy.core.data.auth.AuthRepository
import com.patrickzedler.grocy.core.data.language.AppLanguageStore
import com.patrickzedler.grocy.core.data.log.LogReader
import com.patrickzedler.grocy.core.data.masterdata.MasterDataRepository
import com.patrickzedler.grocy.core.data.notifications.NotificationRepository
import com.patrickzedler.grocy.core.data.notifications.ShoppingListNotificationRepository
import com.patrickzedler.grocy.core.data.scanner.ScannerRepository
import com.patrickzedler.grocy.core.data.server.ServerRepository
import com.patrickzedler.grocy.core.data.settings.AppearanceRepository
import com.patrickzedler.grocy.core.data.settings.BehaviorSettingsRepository
import com.patrickzedler.grocy.core.data.settings.CertificateRepository
import com.patrickzedler.grocy.core.data.settings.NetworkSettingsRepository
import com.patrickzedler.grocy.core.data.settings.OpenedFiles
import com.patrickzedler.grocy.core.data.settings.SettingsStore
import com.patrickzedler.grocy.core.data.settings.ShoppingModeSettingsRepository
import com.patrickzedler.grocy.core.data.settings.StartLayoutRepository
import com.patrickzedler.grocy.core.data.sync.PendingRepository
import com.patrickzedler.grocy.core.data.unlock.UnlockRepository

interface SettingsDependencies {
    val settingsStore: SettingsStore

    /** Backups another app opened with this one, until their page takes them. */
    val openedFiles: OpenedFiles
    val appearanceRepository: AppearanceRepository
    val appLanguageStore: AppLanguageStore
    val unlockRepository: UnlockRepository

    /** Logcat on Android, the errors the web app recorded itself in browsers. */
    val logReader: LogReader

    val serverRepository: ServerRepository
    val authRepository: AuthRepository

    /** The user's settings on the server and the objects of their presets. */
    val masterDataRepository: MasterDataRepository

    /** Product databases, date input, the start screen's scan button, ..., read at app start. */
    val behaviorSettings: BehaviorSettingsRepository

    /** How many shortcuts the app icon can offer, 0 except on Android. */
    val maxLauncherShortcuts: Int

    /** The scanner's engine and the ones this app ships. */
    val scannerRepository: ScannerRepository

    /** How the shopping mode syncs and shows the list, read at app start. */
    val shoppingModeSettings: ShoppingModeSettingsRepository

    /** The daily notifications per feature and when they come. */
    val notificationRepository: NotificationRepository

    /** Which changes of the shopping lists notify the user. */
    val shoppingListNotifications: ShoppingListNotificationRepository

    /** Tor and the HTTP proxy, read at app start; a process keeps those it started with. */
    val networkSettings: NetworkSettingsRepository

    /** The client certificate and the trusted servers' certificates. */
    val certificateRepository: CertificateRepository

    /** How the user arranged the start screen, read at app start. */
    val startLayoutRepository: StartLayoutRepository

    /** What was done offline and waits to be sent, and the executions discarded meanwhile. */
    val pendingRepository: PendingRepository

    /** After the configuration or the network settings changed, so everything uses them. */
    fun restartApp()
}
