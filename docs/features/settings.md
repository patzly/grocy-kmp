# Settings

The settings categories and pages, appearance and language. Moved from CLAUDE.md.

Settings plan: the overview lists the categories General (language, theme, contrast, date format), Server (server
URL and logout; a group "Grocy" with the version and Grocy's settings, loaded from the server, its
"Settings" menu; the server configuration, a dialog, and reloading it; on Android a group
"Certificates"), Network (loading timeout, Tor with Orbot, HTTP or SOCKS5 proxy), Behavior
(navigation, date and keyboard settings, Open Food Facts / Open Beauty Facts), Scanner (engine,
front camera, 2D formats, barcode formats, external scanners), Notifications (per feature) and
Shopping list (`shopping_cart`) as one group (`SettingsCategory`), then "Backup and restore" and
"Reset all" as a second group. Built so far: the overview, General (language, theme, contrast,
date format, the start screen's layout and whether it has the button "Scan to consume", on by
default),
Server, Network (the loading timeout everywhere, the proxy on Android only, see below), Behavior
(`BehaviorSettingsRoute`: `BehaviorSettings`, kept on the device in `SettingsStore`, DataStore keys
`behavior_*`, `grocy.behavior*` on the web, read at app start by `BehaviorSettingsRepository`; first
the product databases, each off by default, see `docs/features/product-facts.md`; then "Enter dates
with keyboard", off by default, with the order of typed dates below it while on, and "Use amount for
barcode generation", on by default as before the setting existed; on Android "App icon shortcuts",
a switch per page the app icon can offer, see `docs/features/deep-links.md`; navigation settings of
the plan are not built), Scanner (`ScannerSettingsRoute`; the 2D and barcode format choices of the
plan are not built: a single choice of `ScannerRepository.availableEngines`, saved at once. The
Play app offers ZXing and ML Kit; locked, ML Kit stays visible and disabled with an item below it
that explains the unlock app and opens it on Google Play, shown only where Google Play is installed
like the key item in About. Returning to the page checks the installed apps again, so a bought key
enables ML Kit at once without selecting it. FOSS and web offer ZXing alone and mention nothing of
the unlock app. Where the app can read text (`ScannerRepository.canReadText`, the Play app with ML
Kit, once unlocked), a group "Due dates" follows with the switch "Scan due dates", on by default
(`scan_due_dates`, `grocy.scanDueDates`), which hides the date scanners of due date fields when off,
see `docs/architecture/scanner.md`. Then a group "Camera" with the single choice "Back camera" (the
default), "Front camera" and "External camera" (a camera plugged in, the back camera while none is;
`frontCamera`, `externalCamera`, `ScannerOptions.camera`), which the scanner's switch button also
changes, then "Sound on scan", off by default, and on Android a group "Hardware scanner" with
"Built-in scanner", off by default, whose broadcast action and extra show below its switch while on
and are saved once typing pauses; all in `ScannerOptions`, stored as JSON (`scanner_options`,
`grocy.scannerOptions`), see `docs/architecture/scanner.md`), Notifications
(`docs/features/notifications.md`), Shopping mode (`ShoppingModeSettingsRoute`, also opened by the
shopping mode's menu beside its list with `inSettings = false`, which is then titled "Shopping mode
settings": auto sync with its interval in seconds, at least
`ShoppingModeSettings.MIN_SYNC_INTERVAL_SECONDS`, saved once typing pauses and only when valid,
"Keep screen on" and "Show checked items at the bottom", in the settings below the heading "Shopping
mode" and a group of its own above it with "Save unknown products as notes", off by default: text of
a new item's product field that names no product becomes its note, an exact name stays the product
(`ShoppingListItemFormState.unknownProductAsNote`); kept on the device in `SettingsStore` (DataStore
keys `shopping_mode_*`, `grocy.shoppingMode*` on the web), read at app start by
`ShoppingModeSettingsRepository`), Grocy settings (`GrocySettingsRoute`, the wrench icon of Grocy's
menu: a note that Grocy keeps them for the user on the server, then the pages of Grocy's settings
menu with settings of the user in its order: stock settings (always, like Grocy), shopping list,
recipes, chores, tasks and batteries settings (hidden like Grocy's entries by feature flag), then a
group of Grocy's "User settings", "Manage users" and "Change password" of the own account, see
`docs/features/master-data.md`) and the stock settings (`StockSettingsRoute`, also opened by
"Presets for new products": in wide windows the products open the categories, Grocy's settings and
the stock settings at once (`Navigator.navigateAll`), so they look like reached through the
settings, and back (`StockSettingsRoute.backLeavesSettings`, a `detailPaneMetadata(backLeavesScene)`
that `NestedDetailSceneStrategy` lets leave the whole scene, and the page's back button) returns to
the products in one step; the preset "Due date type" only from `GrocyVersions.DUE_TYPE_PRESET`,
Grocy 4.8) and Backup and restore (below) and "Reset all" (below).
- Backup and restore (`BackupSettingsRoute`, a detail page beside the categories, its item marked
  there like a category): "Save settings" writes `grocy-settings-<date>.grocysettings` (the app's
  own type `application/vnd.grocy-kmp.settings+json`) where the user chooses (`rememberFileSaver`,
  "Save as" on Android, a download in browsers; the file waits in `PendingFileHolder`, so turning
  the device in the system's dialog still saves it, and a process ended meanwhile reports a failure
  and removes the empty file), "Restore settings" reads one (`rememberFilePicker` with the type and
  the extension, as systems and browsers report unknown files as bytes; or any file dragged onto the
  item, `fileDropTarget`, whose content decides) and asks before it replaces anything. On Android a
  backup tapped in a file manager opens the page with that question too
  (`MainActivity.openBackupOf`, the manifest's filters by type and extension): the window keeps the
  file in `OpenedFiles` and opens `BackupSettingsRoute(openedFile)`, whose number leaves the content
  out of the saved state; logged out nothing opens, like other links. Browsers have no such filter.
  A snackbar tells the outcome. `SettingsBackup` (core:data) writes every setting of `SettingsStore`
  the user chose (appearance, scanner engine and options, due date scanning, the forms that open
  with the scanner, behavior, network, start screen, the width of lists beside their details and of
  two lists side by side, the options of every list and table, the calendar's view, the app's
  language) as one JSON
  section each under `format` `grocy-kmp-settings` and `version` 1, the same file on every platform
  (the models are `@Serializable` for it). Not in it: logins (credential store), certificates (whom
  the app trusts; a file must never add that), notifications (they need the permission on the
  device). The language (the system's per-app setting, read and set through `LanguageStore`) is
  applied last, because changing it restarts the app; a language the app does not have keeps the
  current one, and so does resetting all settings. Restoring applies each section it can
  read through the store's setters, so the app shows it at once, and keeps the others: a file of an
  older version restores what it has, sections a newer one changed are skipped, a newer `version` is
  refused with a hint to update. Values the app's own input would never allow (sync interval, proxy
  host and port, timeout, hue) fall back to their defaults; files over 1 MB are no backup. Restored
  network settings that need a restart offer "Restart app" below
  (`NetworkSettingsRepository.restartRequired`). A test decodes a fixed file of version 1
  (`SettingsBackupTest`).
- Reset all asks first (`QuestionDialog`), then returns this device's settings to what a new
  installation has: every section of the backup (`SettingsBackup.reset`, each with its default)
  and the notifications, turned off through their repositories so shown ones go away
  (`NotificationRepository.reset`, `ShoppingListNotificationRepository.reset`). Logins,
  certificates, the language and Grocy's settings on the server stay, like in a backup; the
  question says so. A snackbar tells it is done and offers "Restart" when the network settings
  apply only after one (`ResetSettingsViewModel`).
- Wide windows show the categories as list-detail scene like the master data: the detail pane
  says to choose a category (`settings_select_hint`) until a page is open; the pages are
  `DetailRoute`s opened with `openDetail`, the categories then single choice items marking the
  shown page (`settingsCategoryOf`). A page beside them has neither back button nor menu (the
  categories' bar has both). A page opened from a page (`StockSettingsRoute(inSettings =
  true)`) takes its place beside the categories with a back button to it; opened from the
  products (`inSettings = false`) it lies beside their list. The log (`LogRoute`) opens beside
  the categories too.
- Stock settings (`stock/`): every setting of Grocy's stock settings page in its groups, hidden
  by feature flag; each change is saved at once (`MasterDataRepository.saveUserSetting`,
  `UserSettingValue`), typed numbers once typing pauses and only when valid (Grocy's ranges,
  `StockNumberSetting`); a failed save returns to the stored value with a message
  (`UserSettingSaver`, `UserSettingEventEffect`, shared by every page of Grocy's settings).
- The other pages (`grocy/`, `GrocySettingsPageRoute(GrocySettingsPage)`): one generic page
  described as data (`GrocySettingsPage.groups`: Grocy's headings, checkboxes as switches with
  Grocy's help texts as help buttons, "Due soon days" from 0 as number picker with its help
  button in the field,
  the shopping list for products below their min. stock amount only with several lists and
  enabled like Grocy's choice), saved like the stock settings.
- Grocy's "User settings" (`user/`, `UserSettingsRoute`): the user's language in Grocy
  (`locale`, Grocy's codes such as "pt_BR" of its `localization` folders, `GrocyLanguages`,
  empty for its default, the browser's language), chosen in the language dialog of General
  (`GrocyLanguageDialog`, names in their language); disabled on demos, which always show the
  language of their address.

- Pending changes (`PendingRoute`, `PendingScreen`, `PendingViewModel`): like a mail app's
  outbox, no category of its own. Its entry (`PendingChangesItem` of `core:design`, "3 changes
  waiting for a connection", that line and the icon in the error color once sending failed or an
  execution was not sent, why below it) shows on the start screen below the demo warning and at
  the top of the server settings only while `PendingRepository.overview` is not empty. The page:
  what happens and the rule against doing anything twice, "Send now" (loading while it runs),
  then the changes by area (chores, batteries, tasks, meal plan, shopping list; a list's check
  offs counted together)
  with what, when, where they stand and "Discard" after a question, which brings back what
  they changed; then "Not sent" with the executions someone else tracked meanwhile, who and
  when, or the server refused, with its message, each hidden by its button or all at once.
- Server (`ServerSettingsScreen`): on the demo server first a group of its own with one
  non-clickable `DemoServerWarning` on the item's surface, icon and title in `error` (an
  `errorContainer` stands out too little from `surfaceContainer`) (warning icon, "Public demo
  server", supporting text that everything entered is public until the demo resets its changes once
  a day); then server URL, "Logged in as" with Grocy's display name or the username (once the login
  knows it, from the stored session, `ServerState.user`) and Grocy version, then "Reload
  configuration" and "Logout". On a demo the URL opens `DemoServerDialog`: all of Grocy's demos
  (`DemoServers` of `core:model`, the language menu the demos show themselves, e.g.
  `https://de.demo.grocy.info`; `demoServerFor` maps app tags such as "nb" and "iw"), named like the
  language dialog. `DemoServerSwitcher` checks the chosen demo (`AuthRepository.verify`, a demo that
  is down never replaces a working one), logs in to it (clears the data) and downloads its
  configuration. The version checks Grocy's newest GitHub release
  (`ServerRepository.checkGrocyVersion`: the server's version downloaded anew, the stored one
  offline, compared with `releases/latest` of `grocy/grocy`): up to date or a newer version with a
  link to its release as `TextDialog`, a failed check as snackbar. `ServerRepository` (`core:data`,
  eager `StateFlow` in the app scope) combines the stored connection with the stored `SystemInfo`
  (`server_values` key `system_info`, written by every `MasterDataRepository.refresh`); opening the
  screen downloads the version again quietly (an update of the server changes it). Reloading
  downloads version, `/system/config` and user settings (`MasterDataRepository.reloadConfiguration`)
  and then asks whether to restart now (`PlatformDependencies.restartApp`: a new process on Android,
  a page reload on the web, which keeps the back stack); failures show as snackbar. Logout goes
  through `AuthRepository.logout`; the screen keeps showing the server while it slides out.

- Certificates (`CertificateSettingsRoute`, `CertificatesScreen`, also from the manual login,
  since a server demanding a client certificate cannot be reached without): the client certificate
  and the trusted servers' certificates, and the switch for post-quantum encryption, see
  `docs/architecture/network.md`.
- Below the version "Logout" as a group of its own, then "Reload configuration" with "Current server
  configuration" below it in one group (`serverFeaturesOf`): enabled and disabled features and
  values as bullet lists, following `ServerRepository.serverConfig`, so a reload shows at once.
  Logging out no longer asks: the session stays and opens again with a tap.
- Android's app info links here: `MainActivity`'s `APPLICATION_PREFERENCES` filter adds an item for
  the settings, the `NOTIFICATION_PREFERENCES` category one on its notification page for the
  notification settings (`systemSettingsRouteOf`); where they appear is up to the system.
- Network (`NetworkSettingsRoute`, `NetworkSettingsScreen`): first a group "Connection" with the
  loading timeout in seconds on every platform, saved once typing pauses and only when valid
  (`docs/architecture/network.md`). Only where `isProxySupported` (not on the web, whose `fetch()`
  always uses the browser's proxy), under "Proxy" "Use Tor" ("Requires Orbot") and "Enable proxy",
  whose type (HTTP or SOCKS5, a connected button group), host and port spring open below it while on
  (the host takes the focus when it is empty) and are disabled while Tor is on, which takes every
  request. `NetworkSettings` in `SettingsStore` (DataStore keys `network_*`; the web store keeps the
  defaults), read at app start by `NetworkSettingsRepository`. Switches are saved at once, host
  (`isValidProxyHost`: a name, IPv4 or IPv6 address, never a scheme, path, port or credentials) and
  port (1 to 65535) once typing pauses and only when valid. The app keeps the way it started with
  for the whole process (`docs/architecture/network.md`), so switching Tor asks to restart at once
  (not when switched back to how the app runs), and any other change that sends requests elsewhere
  leaves a "Restart app" item below the group. On Android 17 and newer a group "Local network"
  follows with the state of `ACCESS_LOCAL_NETWORK` (`rememberLocalNetworkAccess`, core:ui): a tap
  asks for it, or opens the app's settings once Android no longer asks or to take it back.
- Every settings screen uses `SettingsScaffold` (`feature:settings:impl`): `SegmentedListScreen`
  with back button and the same overflow menu (Help, Send feedback, Show logcat / Show log)
  plus its dialogs; About is in the start screen's menu only. The menu item shapes
  (`itemShape(i, 3)` in the first group,
  `itemShape(1, 2)` for the single log item) look wrong but are the only way the ripples of the
  expressive menu groups come out right; keep them.
- The log item opens `LogRoute`, named by `LogReader.source`, with reload and copy. Android
  ("Logcat"): `LogcatReader` reads the newest 300 error lines of the app's own process
  (`logcat *:E -t 300`). Web ("Log"): browsers do not let a page read its console, so
  `BrowserErrorLog` (`core:data`, installed by `WebPlatformDependencies` at start) records
  `console.error`, uncaught errors and unhandled rejections, logcat-like
  (`MM-dd HH:mm:ss.SSS E ...`), the newest 300 lines in `sessionStorage` (survives a reload, not
  closing the tab or app). `redactSecrets` removes API keys (the web sends them in the URL),
  access tokens, Bearer tokens and ingress sessions before anything is stored.
- Appearance (`AppearanceSettings`: theme, static/dynamic color, hue, palette style, contrast,
  date format) lives in `SettingsStore` (DataStore keys `theme`, `color`, `hue`, `style`,
  `contrast`, `date_format`; `grocy.theme`
  etc. on the web), read once at app start by `AppearanceRepository` (eager `StateFlow` in the app
  scope of `AppGraph`), which `GrocyApp` passes to `GrocyTheme(appearance)` and the General screen
  shows; nothing is drawn until it is read, so no default flashes up. Dynamic color shows only where
  `isDynamicColorAvailable` (Android 12+); its contrast follows the system from Android 14 on
  (`dynamicColorFollowsSystemContrast`), so the contrast buttons are disabled with dynamic color.
  The date format (`AppDateFormat`, own group of General): as the language writes dates (with the
  device's region) or "31.12.2026", "31/12/2026", "12/31/2026", "2026-12-31", each shown with
  today's date; Android has no regional setting for it. `AppearanceRepository` puts it into
  `appDateFormat` of `core:model`, which `formatDate` and `formatDateRange` follow, and with them
  the typed date order "Like the language"; dates without year or with month names stay the
  language's. Pages open after a change show it, the open ones once they format again.
  `HueSlider` (`core:design`) is the rainbow slider, colored with the same chroma and tone as the
  theme's seed; it vibrates exactly once per step (`SliderStepTracker`: drags report a step on every
  move) and ignores the stored hue while it is dragged or pressed (the value arrives late and would
  move the thumb back, which ticked twice). Below it a button group chooses MaterialKolor's
  `PaletteStyle` (`AppPaletteStyle`: tonal spot, neutral, vibrant, rainbow, monochrome; the ones
  that do not fit go into its overflow menu; stored styles that were removed fall back to tonal
  spot). Changing light/dark, color source, style or contrast fades the whole app into the new
  colors (`animateColorScheme`: one animation blends every color of the scheme); hue changes apply
  at once, so dragging the slider never piles up animations.
- Language (`AppLanguageStore`, null = system language). The translations are the tags in
  `AppLanguages` (core:model, English first as the base in `values/`); `locales_config.xml` of
  apps:shared lists the same and the Android build reads its `localeFilters` from it;
  `LocalesConfigTest` checks the lists, that every language has its `values-<tag>/strings.xml` and
  that translations keep the placeholders of English. The dialog shows only the names, from the
  platform in the language itself (`languageName`: `Locale.getDisplayName` / `Intl.DisplayNames`),
  sorted by the collation of the app language (`languageNameComparator`: `Collator` /
  `localeCompare`, so "Čeština" follows "Català"); it opens scrolled to the chosen language,
  `DemoServerDialog` to the current demo; a regional system language resolves to its base
  translation (`resolveAppLanguage`, "de-CH" uses "de"). Choosing a language in the app while logged
  in to a demo first asks whether to switch to the demo in that language too (only if one exists and
  it is not the current demo; "System default" means the language the app will show, from
  `systemLanguageTag`: Android's system resources, on the web the browser language that `index.html`
  keeps in `window.grocySystemLanguage` before overriding it). The question comes before the
  language is applied, which restarts the screen; switching applies the language only once the demo
  answered, "Keep current" or dismissing applies it right away. Changes from Android's per-app
  language settings never ask. Compose Multiplatform takes the text language from
  `Locale.getDefault()` on Android, so `AndroidAppLanguageStore` works like Tack: from Android 13 on
  `LocaleManager` (system settings show it, the system recreates the activity); before, the tag is
  stored in a plain preference, `MainActivity.attachBaseContext` wraps the context and sets
  `Locale.setDefault`, and a change recreates the activity. No AppCompat. Compose reads the text
  language once, so the web keeps it in `localStorage` (`grocy.language`), `index.html` overrides
  `navigator.language(s)` with it before the app starts, and a change reloads the page (the
  `languagechange` event alone does not update Compose's texts).
- Dates on Android follow the app language with the device's region (`regionalDateLocale`,
  `core:model` androidMain): a language without region takes the system locale's region
  (English on a German phone writes "24 Oct 2026", not the US "Oct 24, 2026"), a language with
  its own region (pt-BR) keeps it, and the first day of the week of Android 14's regional
  preferences (the `-u-fw-` extension) wins over the region's. Widgets redraw when it changes.
  Relative times and durations only need the language. No date format of its own (#824). The
  web formats dates in the app language only.
- Android only lists the app in the system's per-app language settings when the app manifests
  (`android-foss`, `android-play`) declare `android:localeConfig`: the manifest merger rejects
  the attribute from libraries such as `apps:shared`. `LocalesConfigTest` checks both manifests.
