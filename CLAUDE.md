# CLAUDE.md

Grocy KMP is a client for [Grocy](https://grocy.info), the self-hosted groceries and household
management server. It is a full rewrite of the old Grocy Android app in Kotlin Multiplatform with
Compose Multiplatform. Targets: Android (phone, Wear OS) and Web (Kotlin/Wasm). No iOS or desktop.

Current state: login (demo, QR code, manual, Home Assistant ingress, headers and a browser login for
an auth proxy on Android; restored on a new device in the Play app), the barcode
scanner, scanning printed due dates (Play app), update checks, the start screen, About, the settings (General, Server, Grocy settings,
Network with the loading timeout, Tor, HTTP and SOCKS5 proxy and the local network permission on
Android, Behavior, Scanner, backup, reset),
Grocy's stock overview with its reports (location content sheet, spendings) and scan menu,
master data with all their forms, the users with their form and permissions, the stock bookings,
the shopping list and its shopping mode, the recipes with their cards and forms and the import from
recipe sites (Android), the meal plan, the
chores with their tracking and journal, the tasks, the batteries with their tracking and journal,
the equipment with its manuals, the calendar, the daily notifications, new products filled in from open product
databases, the home screen widgets (task list, calendar month and list), `grocy://` deep links
and NFC tags, several windows, offline check offs, executions and shopping list additions with the page of pending changes, the Wear OS
app (start page, shopping list with adding by voice, chores, tasks, due products, meal plan with
recipes and cooking steps, batteries, their widgets and complications), the AppFunctions for Gemini
and other assistants (Play app).

## Details

Read the matching file before working on one of these areas; CLAUDE.md keeps only what most
tasks need.

- `docs/design.md`: binding layout and color rules of screens and dialogs.
- `docs/ui.md`: logo, scrollbars, button groups, tooltips, pointer kind, web status bar, keyboard,
  the `core:design` components (`SearchableDropdownField`, `SupportingLines`, `SwipeActionBox`,
  status colors), `FormattedText` markup.
- `docs/focus.md`: binding focus and keyboard rules of every form: what takes the focus when it
  opens, scanner or keyboard per form, IME actions, Enter, invalid fields; a checklist for new
  screens. Read it before adding a field, form or dialog.
- `docs/translations.md`: languages and the rules for writing a translation.
- `docs/testing.md`: `FakeGrocyServer` and its data, Room tests, formatter caveats, decoders.
- `docs/features/start-screen.md`: the start screen and the full list of what is built.
- `docs/features/stock-bookings.md`: Purchase, Consume, Transfer, Inventory (`booking/`).
- `docs/features/shopping-list.md`: the shopping list, its offline check offs and notes, the
  shopping mode.
- `docs/features/stock-overview.md`: Grocy's stock overview page, its reports (location content
  sheet, spendings) and the scan button's menu.
- `docs/features/recipes.md`: the recipes list and gallery, the recipe card, its form and
  dialogs, the meal plan dialog.
- `docs/features/meal-plan.md`: the meal plan's week (agenda and grid), its entries, actions,
  dialogs and sections, the recipes Grocy keeps for it.
- `docs/features/chores.md`: the chores overview with its card, tracking and journal.
- `docs/features/tasks.md`: the tasks with their filters, table options, actions and form.
- `docs/features/batteries.md`: the batteries overview with its card, tracking and journal.
- `docs/features/equipment.md`: the equipment with its manual, notes, files and form.
- `docs/features/notifications.md`: the daily notifications per feature: settings, alarm, current
  state before notifying, what browsers allow.
- `docs/features/calendar.md`: Grocy's calendar with its views, colors and iCal link.
- `docs/features/widgets.md`: the Android home screen widgets, their colors and how they stay
  current without costing battery.
- `docs/features/stock-pages.md`: stock entries, stock journal and journal summary.
- `docs/features/product-overview.md`: the product overview card (`core:productcard`), price
  chart, grocycodes, "Add to shopping list".
- `docs/features/master-data.md`: master data lists and forms, list-detail scenes, menus, pull to
  refresh, products, barcodes, conversions, the users and their permissions.
- `docs/features/product-facts.md`: Open Food Facts and its sister databases, what they fill in.
- `docs/features/wear.md`: the Wear OS app, its areas, widgets and complications, its login from
  the phone and offline check offs.
- `docs/features/settings.md`: settings categories, Grocy settings, server, appearance, language.
- `docs/features/deep-links.md`: `grocy://` links and NFC tags, their pages and parameters.
- `docs/features/assistant.md`: what Gemini and other assistants can do through the Play app's
  AppFunctions, how names are found, the Connected Apps preview.
- `docs/architecture/build.md`: build logic, yarn.lock, R8 and Play's DEX and 16 KB
  requirements, convention plugins, adding a feature.
- `docs/architecture/web-navigation.md`: browser history, entry decorators, navigationevent.
- `docs/architecture/network.md`: HTTP client, error mapping, API key placement, Home Assistant
  ingress, proxy and Tor, the local network permission.
- `docs/architecture/database.md`: repositories, refresh, schema history, the web worker database.
- `docs/architecture/storage-and-variants.md`: credential and settings stores, the login on a new
  device, FOSS vs Play.
- `docs/architecture/updates.md`: update checks per platform, the web service worker.
- `docs/architecture/scanner.md`: barcode scanner engines, camera and permissions, scanning
  printed due dates.
- `docs/architecture/ci.md`: workflows, signing, reproducible builds.

## Product requirements (binding)

These rules come from the project owner and apply to every change.

### Parity with the official Grocy web UI

- grocy-kmp is a native client for Grocy. Forms, lists, fields, columns, data and their order
  must match what the official Grocy web frontend shows, so users find their way immediately
  because everything works the same.
- Only the presentation differs: more intuitive and polished, with real Material 3 Expressive
  (e.g. segmented expressive lists as in `AboutScreen`).
- Exception: barcode scanning must work much better natively than in the web app.
- To find out how something works, read the official Grocy repository
  (https://github.com/grocy/grocy: OpenAPI spec, controllers, views, JS) and design the best
  client implementation from that. Do not rebuild or port the old grocy-android app.

### Composable quality

Composables must be finished work that leaves nothing to improve:

- Accessibility: semantics, content descriptions, headings, live regions, minimum touch targets,
  sensible focus and keyboard traversal order.
- Correct, current API usage and official formatting.
- Material 3 Expressive components, shapes, motion and typography.
- Haptic feedback on Android for every tap on a button, list item, toggle or menu item (not on
  text fields), usually `Confirm` via `haptic.confirm()`; use another `HapticFeedbackType` where
  it fits better. The shared components of `core:design` (`AppBarIconButton`,
  `ConnectedButtonGroup`, `VerticalButtonGroup`, `FormattedText` links, ...) vibrate themselves;
  wrappers around raw Material components must do it too. Long presses get `LongPress` from
  `combinedClickable` already. The web app has no haptics (silent `LocalHapticFeedback`, see
  `docs/design.md`).
- A user works through forms with as few extra taps as possible: first field focused or scanner
  open as last used per form, keyboard actions that go on and submit, Enter like Grocy's forms,
  the first invalid field focused. `docs/focus.md` is binding for every field, form and dialog.
- Text input never hides behind the keyboard, on every platform and in every window size: the
  scrolling container shrinks with the keyboard (padding from `WindowInsets.keyboard`, not
  content padding), so Compose keeps the focused field in view; on Android the change is
  animated in sync with the keyboard. `SegmentedListScreen` and `ScrollableAlertDialog` do this
  already.

### Screen and dialog design

Every screen should look as polished as `AboutScreen`, every dialog like `FeedbackDialog`. Build
them with `core:design` (`SegmentedListScreen`, `segmentedGroup`, `SegmentedContainer`,
`ScrollableAlertDialog`, `AppBarIconButton`), which already applies the binding layout and color
rules of `docs/design.md`; read it before building a screen or dialog. Nothing except group
titles sits directly on the `surfaceContainer` background.

### Adaptive layouts and platforms

- Android apps must be fully optimized for phones in every format (portrait, landscape, split
  screen), foldables, tablets in every format with freely resizable windows, and desktops
  (Chromebook, Googlebook). Follow all of Google's adaptive and large screen best practices
  (window size classes, no orientation locks, keyboard, mouse and trackpad support, state kept
  across configuration changes; plugging in a keyboard recreates no activity, `docs/ui.md`) and all Material 3 / Material 3 Expressive rules for each form
  factor, for navigation, design and usability.
- Use Navigation 3 scene strategies for automatic list-detail layouts.
- The Wear OS app covers what is quick to do on the wrist: the shopping list (check off, add by
  voice), chores, tasks, due products, the meal plan with its recipes and batteries, with widgets
  and complications. Not on the watch: purchase, inventory, transfer, the scanner, master data
  and forms, manuals, the calendar. It must follow all Material 3 Expressive for Wear OS
  standards just as strictly; check each screen on a small and a large round display, also with
  large text.
- The web app must behave like the Android app wherever the browser allows it, ideally including
  login and scanning.

### Permissions

Request a permission only at the moment it is needed (e.g. notifications when the user enables
them in settings, camera when the scanner opens), never on first launch. Handle grant, denial
and permanent denial correctly on Android and on the web.

### Security

- The app talks to the internet, so security must be state of the art: no new vulnerabilities,
  secrets encrypted at rest and never logged, safe defaults everywhere.
- The privacy policy (`privacy/`, English and German, by app: every app, Android, Google Play,
  Wear OS, web, self-hosted web) describes every data flow: a change that sends data somewhere
  new, stores it differently or adds a permission updates both languages in the same commit.
- Use stable dependency versions only. The exception is the design stack: Compose
  Multiplatform and the Material 3 Expressive libraries use the newest pre-release.
- Updating all dependencies includes the web image's nginx (`apps/web/docker/Dockerfile`):
  Dependabot only brings patches of the current stable branch, so check for a newer stable
  branch (even minor, e.g. 1.32) and switch to it with its digest; odd minors are mainline.

### Data and offline behaviour (Android, Wear OS and the web)

- Database: Room 3 (`androidx.room3`, Kotlin Multiplatform), stable since 3.0.0. Use the
  latest stable 3.0.x, not the 3.1 alphas. It also ships Wasm artifacts.
- Follow Google's offline-first architecture: the local database is the source of truth for the
  UI, the network syncs into it.
- Transactions that change server state through calculations (consume, purchase, open, transfer,
  inventory, consume a recipe, ...) are online-only. When offline, show an offline error. Never
  calculate the new server state locally.
- Exception: marks and executions the server needs no calculation of ours for must work offline:
  checking off shopping list items and editing their notes, putting items on a shopping list
  (shown as the user entered them until the replay, where the amount is added to an open
  item of the product like then), completing and undoing tasks,
  marking meal plan entries done, tracking, skipping and undoing chores, tracking and undoing
  batteries. Persist the local state and queue the actions, then run them against the server as
  soon as the device is online again. A queued chore execution or battery charge is sent with
  the time it was done and is discarded, with a notice to the user, when the server got another
  execution or charge of it since the one the device knew when it was tracked, so nothing is done
  twice. The next due date and assignee stay the server's to calculate; until the replay the UI
  shows the item as done and waiting to be sent.
- Syncing must not overwrite changes made by others in the meantime (items added, removed or
  changed by someone else). Replay the user's own per-item actions against the current server
  state and refresh afterwards, so the result makes sense for everyone involved.

### Testing

- The project must always be thoroughly tested, so every error shows up immediately.
- Every change comes with its tests: new code gets tests, changed behaviour gets updated tests,
  fixed bugs get a test that would have caught them. All tests must pass before a step is done.
- Choose the most useful and efficient kind of test per case; there is no coverage target.
  Unit tests of logic, ViewModels, repositories, parsers and the network layer are the baseline.
  Screenshot and UI tests are overkill for now.
- Code that is hard to test gets refactored to be testable (inject dispatchers, time sources,
  storage, HTTP engines) instead of being left untested.
- Placeholders get no tests; their tests come with the real implementation.

### Wear OS login

- Nobody wants to type an API key on a watch. Primary path: automatic zero-click sync of the
  server connection from the phone app to the watch in the background (Wearable Data Layer).
- Fallback, when the phone has no Play Services or automatic pairing fails: entry through the
  phone's system keyboard (remote input on the phone).
- Wear OS always has Google Play Services, so the watch app may depend on them. Requiring the
  Play phone app as companion for the automatic sync is acceptable, since Wear OS users need
  Google's Wear OS app on their phone anyway.

## Build and run

Any recent JDK can launch the wrapper; Gradle downloads JDK 21 for the daemon itself via foojay
(`gradle/gradle-daemon-jvm.properties`). Android modules need an Android SDK (`sdk.dir` in the
git-ignored `local.properties` or `ANDROID_HOME`); AGP downloads missing platforms and build tools
once the SDK licenses are accepted. On Linux the Node.js that Kotlin/Wasm downloads needs
`libatomic`.

```bash
./gradlew :apps:android-foss:assembleDebug        # FOSS phone APK
./gradlew :apps:android-play:assembleDebug        # Play phone APK
./gradlew :apps:wear:assembleDebug                # Wear OS app
./gradlew :apps:web:wasmJsBrowserDevelopmentRun   # web app dev server
./gradlew :apps:web:wasmJsBrowserDistribution     # web bundle -> apps/web/build/dist/wasmJs/productionExecutable
./gradlew :apps:android-foss:assembleNightly      # nightly build type (.nightly suffix, own icon/label)
./gradlew :core:network:compileKotlinWasmJs       # quick compile check of one module for Wasm
./gradlew allTests                                # all tests on JVM and Wasm (what CI runs)
./gradlew :core:network:allTests                  # all tests of one module
./gradlew :core:network:testAndroidHostTest       # JVM only, fastest feedback
./gradlew :core:network:wasmJsNodeTest            # Wasm only
```

Test reports: `<module>/build/reports/tests/`. There is no lint/detekt/ktlint setup yet. Before a
step is done, run `allTests` and build the apps whose code changed.

Apply the `grocy.*` convention plugins instead of raw plugins; new modules go in
`settings.gradle.kts`, all versions in `gradle/libs.versions.toml`; `api(...)` only when a type
of the dependency is in the module's public API, with a comment why. Keep build logic
configuration-cache compatible. Reproducible FOSS builds: never add build inputs that vary per
machine, path or time. Build logic, yarn.lock, adding a feature: `docs/architecture/build.md`;
CI and releases: `docs/architecture/ci.md`.

## Module layout

```
apps/
  shared/        KMP: GrocyApp (root composable), AppGraph (manual DI), PlatformDependencies,
                 Android MainActivity, home screen widgets, launcher icons, themes, splash,
                 backup + network config
  android-foss/  Android app, FossApplication -> AppGraph(isPlayVariant = false)
  android-play/  Android app, PlayApplication -> AppGraph(isPlayVariant = true), <queries> for
                 unlock app, GrocyAppFunctions for assistants
  wear/          standalone Wear OS app (Android only, not KMP), its screens and WearGraph
  web/           Kotlin/Wasm browser app, main() + index.html loading screen
core/
  model/         plain models: ServerConnection, User, SystemInfo, UnlockState, theme enums
  network/       Ktor client, GrocyApi, GrocyApiException, ServerUrl.normalize, DTOs
  data/          AuthRepository, UnlockRepository, CredentialStore, SettingsStore (+ platform impls),
                 MasterDataRepository
  database/      Room 3 GrocyDatabase (copy of the server's data), DAOs, entity mappings,
                 web-worker/ with the SQLite worker of the browser
  resources/     Compose Resources: strings, drawables, fonts, text files; public Res class
  design/        GrocyTheme (Material 3 Expressive, MaterialKolor), typography, shapes, components
  navigation/    Navigator, Route, GrocyNavDisplay (Navigation 3)
  ui/            cross-feature UI: AppDialog/AppDialogHost, feedback/help/unlock dialogs, share
  forms/         form and list building blocks of the features: TextItem, DropdownItem,
                 userfields, ObjectFormViewModel/Screen, object actions, filter chips, ChangeError
  productcard/   Grocy's product overview (productcard) of every stock page: ProductOverviewHost,
                 "Add to shopping list", grocycodes and labels, rememberStockPageActions
  scanner/       BarcodeScanner composable, BarcodeDecoder interface, ZXing on Android + Web
  scanner-mlkit/ ML Kit implementation of BarcodeDecoder, closed source, only for android-play
  update-play/   Google Play in-app updates (PlayAppUpdater), closed source, only for android-play
  restore-credentials/ the login on a new device (LoginBackup, Credential Manager's restore key,
                 backup agent), closed source, only for android-play
  assistant/     AssistantActions: what Gemini and other assistants do through the Play app's
                 AppFunctions (GrocyAppFunctions in android-play)
  wear/          the watch's logic (start page, areas, widgets, complications, ViewModels) and its
                 login sync (Wearable Data Layer, closed source), only for android-play and
                 apps:wear
  testing/       test fakes (FakeGrocyServer, FakeCredentialStore, ...), only a commonTest dependency
feature/<name>/
  api/           @Serializable routes + <name>RouteSerializers (no UI)
  impl/          screens, ViewModels, <name>Dependencies interface, <name>Entries/Entry function
```

Dependency direction: `apps` -> `feature:*:impl` -> `feature:*:api` / `core:*`.
`impl` modules never depend on other `impl` modules; to navigate to another feature, depend on
its `api` module (e.g. `feature:start:impl` uses `AboutRoute` from `feature:about:api`).

## Architecture

### Dependency injection

Manual, no DI framework. `AppGraph` (`apps/shared/.../AppGraph.kt`) creates every shared object
lazily, once per process (Android `Application`, web `main()`). Each feature `impl` declares a
small `XxxDependencies` interface listing what it needs; `AppGraph` implements it as an anonymous
object. Platform specifics come in through `PlatformDependencies` (`AndroidPlatformDependencies`,
`WebPlatformDependencies`).

### Navigation (Navigation 3)

- Routes are `@Serializable @SerialName("<url path>") data object/class XxxRoute : Route` in the
  feature `api` module. They end up in the browser history and URL, so never put secrets in them.
- Every route must be registered in the feature's `SerializersModule` under
  `polymorphic(NavKey::class)`. Wasm has no reflection, so a missing registration breaks state
  saving at runtime, not at compile time.
- Features only use `Navigator` (`navigate`, `goBack`, `replaceAll`, `openDetail`,
  `goBack(from)`, `currentRoute`), never the back stack. List-detail: see
  `docs/features/master-data.md`; web history: `docs/architecture/web-navigation.md`.
- Each feature exposes `fun EntryProviderScope<NavKey>.xxxEntries(dependencies, navigator)`.
  ViewModels are created there with `viewModel { XxxViewModel(...) }` and are scoped to the entry
  by `GrocyNavDisplay`.
- Login/logout is driven by `AuthRepository.authState`: saving or clearing credentials makes
  `GrocyApp` call `navigator.replaceAll(StartRoute | LoginChoiceRoute)`. Login screens therefore
  never navigate after success; they just call `authRepository.saveLogin(...)`.
- Pages that notifications, widgets and links open go into the `WindowRequests` of one window
  (activity or browser tab), never a process-wide flow; several windows:
  `docs/features/deep-links.md`.

### Screens and state

- Pattern: `XxxScreen(viewModel, callbacks)` collects state and delegates to a private stateless
  `XxxContent(...)`, which `@Preview` functions call inside `GrocyTheme`.
- ViewModels are `internal`, extend `androidx.lifecycle.ViewModel`, and expose either a
  `StateFlow<UiState>` (`LoginChoiceViewModel`) or Compose state with `private set` +
  `TextFieldState` for form input (`LoginManualViewModel`).
- Always rethrow `CancellationException` before catching generic exceptions in coroutines.
- Map `GrocyApiException` to UI error enums (`LoginError`) and resolve messages via string
  resources. Errors shown in UI get `liveRegion = LiveRegionMode.Polite`.
- Loading states use `withMinimumDuration(MINIMUM_LOADING_DURATION)` (`core:data` `util`) so
  indicators do not flicker.
- Navigation must be smooth on every platform: a screen shows its real values in its first
  frame, never a default that jumps to the stored value (sliders, button groups, items).
  Settings and state that screens show are read once at app start into an eager `StateFlow`
  of a repository (`stateIn(appScope, SharingStarted.Eagerly, null)`, e.g.
  `AppearanceRepository`, `UnlockRepository.unlockState`); ViewModels expose that flow
  directly instead of their own `stateIn(WhileSubscribed, null)`. Data from the network shows a
  loading state instead.

### Network, database, storage

- One `HttpClient` per process; `GrocyApi` methods take the `ServerConnection` per call, whose
  URL comes from `ServerUrl.normalize`. DTOs are `internal` with a `toModel()` mapping. Details
  and error mapping: `docs/architecture/network.md`.
- Screens read `GrocyDatabase` through repositories; changes are online only and store the
  object as the server returns it. Every schema change needs a new version and a migration.
  DTOs use `FlexInt`, `FlexDouble`, `FlexBoolean`, `FlexString`. A screen that opens skips
  downloads of what the server did not change (`ServerChanges` around a repository's download,
  keyed with its arguments); pull to refresh downloads all. Details:
  `docs/architecture/database.md`.
- Secrets are encrypted at rest and kept out of `toString` and logs. FOSS and Play differ only
  through nullability (`unlockChecker`), never build flags; closed-source code only enters
  through `android-play`. Details: `docs/architecture/storage-and-variants.md`.
- Dates are entered with `DateTextItem` (`core:forms`), never a plain text field.
- Always use `BarcodeScanner` as an item of a group; details in `docs/architecture/scanner.md`,
  which also covers `TextScanner` and the due date scanner (`DateTextItem(scanDueDate)`).

### Theming and UI

- `GrocyTheme(appearance)` wraps `MaterialExpressiveTheme`; colors come from MaterialKolor with a
  seed hue (`AppearanceSettings.DEFAULT_HUE = 154`), optional dynamic color on Android 12+,
  contrast levels.
  Compose Multiplatform and `compose-material3` are alphas on purpose, always the newest pair
  (newest Compose and Material 3 Expressive design state); many APIs need
  `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`, tooltips `ExperimentalMaterial3Api`
  (kept out of public APIs: `HapticTooltipBox` takes its own `TooltipPosition`). Compose 1.13
  needs compileSdk 37.1 or newer (`android-compileSdkMinor`). Material's adaptive libraries
  (`adaptive-navigation3`, list-detail scenes) follow the same rule: newest alpha.
- Reuse the components of `core:design` (list in `docs/ui.md`), e.g. `SearchableDropdownField`
  for every choice of objects, `SupportingLines` for multi-line supporting content in lazy
  lists, `SwipeActionBox` for gestures (every swipe action also in the item's menu and its
  accessibility actions), `rememberStatusColors` for Grocy's highlighted rows (always together
  with a text).
- Grocy's question mark help texts go into the `help` of form items (`HelpButton`, a rich
  tooltip), never into a visible `hint`, which is for what the user must see; `docs/ui.md`.
- Version numbers (app, Grocy) and other numbers read as columns use tabular figures
  (`TextStyle.withTabularNumbers()`), every digit equally wide.
- Web pages show the hand cursor over clickable things, Compose does not: every button, item,
  chip, toggle, slider and link applies `Modifier.clickCursor(enabled)` (`core:design`, a no-op
  on Android, whose convention, also with a mouse on ChromeOS, keeps the arrow on buttons).
  New interactive components must apply it too.
- `UriHandler.tryOpenUri` instead of `openUri` when the target app might be missing.
- Platform differences use `expect`/`actual` with files named `Xxx.android.kt` / `Xxx.wasmJs.kt`.
  Wasm JS interop uses `@JsFun` with `@OptIn(ExperimentalWasmJsInterop::class)`.

### Resources and strings

- All UI strings, icons (`ic_rounded_*`), fonts and text files live in `core:resources`
  (`composeResources/`), accessed via `com.patrickzedler.grocy.core.resources.Res`. Do not add
  resources to feature modules.
- Icons are Material Symbols Rounded in their outlined form only (`FILL 0`, the `<name>_24px.svg`
  of `google/material-design-icons`, not `_fill1`), never filled variants; vectors use the
  960 viewport with y shifted by 960 like the existing files.
- Mark URLs and names `translatable="false"`. Only English (`values/`) is edited in the
  repository; every other language comes from Transifex (`transifex.yml`, Hebrew only as
  `values-iw`), details in `docs/translations.md`.
- Long texts (changelog, licenses) are files in `composeResources/files/`, rendered by
  `FormattedText` with its own markup (`docs/ui.md`).
- Android-only resources (launcher icon, splash, themes, `app_name_nightly`, the widgets' icons,
  previews and picker texts, translated like the others) are in `apps/shared/src/androidMain/res`.

## Testing

- Tests live in `src/commonTest/kotlin/` next to the code they test, same package. Platform-only
  code is tested in `wasmJsTest` (or `androidHostTest`) of its module.
- Where tests run: modules on `grocy.kmp.library` run `commonTest` on the JVM (Android host test)
  and on Wasm in Node.js, which catches platform differences (regex, exceptions, number
  formatting). Compose modules (`grocy.kmp.compose`) run tests on the JVM only, because Compose
  on Wasm needs Skiko in a browser; their Wasm test tasks are disabled entirely (linking those
  binaries costs minutes and gigabytes of memory). Keep platform-sensitive logic out of Compose
  modules when it can live elsewhere.
- Fakes over mocks, there is no mocking library. `core:testing` provides `FakeGrocyServer`
  (`MockEngine` behind the real `GrocyApi`, serving `MasterDataJson`), `FakeCredentialStore`,
  `FakeSettingsStore` and more; add `projects.core.testing` to `commonTest` when fakes are
  needed. Details and database tests: `docs/testing.md`.
- Coroutines: wrap tests in `runTest`. Inject dispatchers (`UnlockRepository(checkDispatcher)`)
  and time sources (`withMinimumDuration(timeSource)`) instead of using globals; pass
  `testTimeSource` / test dispatchers in tests. Assert flows with Turbine (`flow.test {}`).
- ViewModels: `Dispatchers.setMain(StandardTestDispatcher())` in `@BeforeTest`, `resetMain()` in
  `@AfterTest`, create `FakeGrocyServer(requestDispatcher = dispatcher)` so requests finish in
  virtual time, then `advanceUntilIdle()`. `stateIn(WhileSubscribed)` state needs a collector:
  `backgroundScope.launch { viewModel.state.collect {} }`. Repositories with an eager app-scope
  flow get `backgroundScope + UnconfinedTestDispatcher(testScheduler)` as scope, so their state
  is there right away like at app start (work in plain `backgroundScope` does not run under
  `advanceUntilIdle`). Compose state and `TextFieldState`
  work directly in tests (`setTextAndPlaceCursorAtEnd`).
- ViewModels get the app language as parameter (`appLanguage()` of the entries,
  `LocalLocale`; a change restarts the app), composables read `LocalLocale`: Compose
  deprecated `Locale.current`, which no state backs. Builds have no compiler warnings of the
  project's own code.
- Logic inside composables (parsing, mapping) is extracted into plain `internal` functions and
  tested there, e.g. `parseFormattedText` for `FormattedText`.
- Test names describe behaviour (`rejectedKeyShowsErrorAndAllowsRetry`); one behaviour per test;
  given/when/then separated by blank lines.
- Persisted formats get a test that decodes a fixed literal (see `ServerConnectionCodecTest`), so
  stored data of existing installations stays readable.

## Code style

- Always follow the official formatting standards: JetBrains Kotlin coding conventions and
  Google's Android Kotlin style guide.
- `.editorconfig`: 4 spaces, max line length 100, trailing commas allowed, no wildcard imports.
  A few Android-only files and some `build.gradle.kts` files still use 2 spaces; reformat them to
  4 spaces when touching them.
- Comments explain *why* in one short sentence, KDoc on public APIs. Keep this density.
- Sources go under `src/<sourceSet>/kotlin/` in nested directories matching the package
  (`com/patrickzedler/grocy/core/ui/`, not `com/patrickzedler/grocy.core.ui/`). Files outside
  `kotlin/` are silently not compiled.
- `internal` by default for screens, ViewModels, DTOs and helpers; public only what other modules
  use.
