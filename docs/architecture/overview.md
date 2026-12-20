# Architecture overview

## Modules

```
apps/
  shared/        GrocyApp (root composable), AppGraph (manual DI), PlatformDependencies,
                 MainActivity, home screen widgets, launcher icons, themes, splash
  android-foss/  FossApplication -> AppGraph(isPlayVariant = false)
  android-play/  PlayApplication -> AppGraph(isPlayVariant = true), GrocyAppFunctions
  wear/          the Wear OS app (Android only), its screens and WearGraph
  web/           the Kotlin/Wasm browser app, main() and index.html
core/
  model/         plain models and pure logic (formatting, search, calculations)
  network/       Ktor client, GrocyApi, GrocyApiException, ServerUrl, DTOs
  data/          repositories, CredentialStore, SettingsStore and their platform versions
  database/      Room 3 GrocyDatabase, DAOs, the SQLite worker of the browser
  resources/     strings, icons, fonts, text files (public Res class)
  design/        GrocyTheme and the shared components
  navigation/    Navigator, Route, GrocyNavDisplay
  ui/            cross-feature UI: app dialogs, feedback, unlock, share, printing, files
  forms/         form and list building blocks: items, userfields, ObjectFormViewModel
  productcard/   Grocy's product overview of every stock page
  scanner/       BarcodeScanner, BarcodeDecoder, ZXing on Android and the web
  assistant/     what assistants do through the Play app's AppFunctions
  wear/          the watch's logic and login sync, only for android-play and apps:wear
  testing/       test fakes, only a commonTest dependency
  scanner-mlkit/, update-play/, restore-credentials/
                 closed source, only for android-play
feature/<name>/
  api/           @Serializable routes and their SerializersModule, no UI
  impl/          screens, ViewModels, the XxxDependencies interface, xxxEntries
```

- Dependencies point `apps` -> `feature:*:impl` -> `feature:*:api` / `core:*`. An `impl` never
  depends on another `impl`; it navigates through the other feature's `api`.
- FOSS and Play differ through nullable dependencies, never build flags
  (`docs/architecture/storage-and-variants.md`).

## Dependency injection

Manual, no framework. `AppGraph` creates every shared object lazily, once per process (Android's
`Application`, the web's `main()`). Each feature declares a small `XxxDependencies` interface that
`AppGraph` implements as an anonymous object. Platform specifics come through
`PlatformDependencies` (`AndroidPlatformDependencies`, `WebPlatformDependencies`).

## Navigation 3

- Routes are `@Serializable @SerialName("<url path>")` objects or classes in the feature's `api`.
  They end up in the browser's history and address, so never put secrets in them.
- Every route is registered in its feature's `SerializersModule` under
  `polymorphic(NavKey::class)`. Wasm has no reflection, so a missing registration breaks state
  saving at runtime, not at compile time (`RouteSerializersTest`).
- Features use only `Navigator` (`navigate`, `goBack`, `replaceAll`, `openDetail`,
  `goBack(from)`), never the back stack. Each feature exposes
  `EntryProviderScope<NavKey>.xxxEntries(dependencies, navigator)`, which creates the ViewModels,
  scoped to their entry.
- Login and logout follow `AuthRepository.authState`: `GrocyApp` replaces the back stack, so login
  screens only save the login and never navigate.
- Pages that notifications, widgets and links open go into the `WindowRequests` of one window,
  never a process-wide flow (`docs/features/deep-links.md`).
- List-detail scenes and where every screen is placed: `docs/features/master-data.md`. The web's
  history: `docs/architecture/web-navigation.md`.

## Screens and state

- `XxxScreen(viewModel, callbacks)` collects state and calls a private stateless `XxxContent`,
  which `@Preview`s call inside `GrocyTheme`.
- ViewModels are `internal` and expose a `StateFlow<UiState>` or Compose state with `private set`
  and `TextFieldState` for input.
- Always rethrow `CancellationException` before catching other exceptions.
- `GrocyApiException` maps to UI error enums whose messages come from string resources.
- Loading states use `withMinimumDuration(MINIMUM_LOADING_DURATION)`, so indicators do not
  flicker.
- A screen shows its real values in its first frame, never a default that jumps to the stored
  value. Settings and state screens show are read once at app start into an eager `StateFlow` of a
  repository (`stateIn(appScope, SharingStarted.Eagerly, null)`), which ViewModels expose
  directly. Data from the network shows a loading state instead.
- ViewModels get the app language as a parameter; composables read `LocalLocale` (a language
  change restarts the app).

## Network, database, storage

- One `HttpClient` per process; `GrocyApi` takes the `ServerConnection` per call, whose address
  comes from `ServerUrl.normalize`. DTOs are `internal` with `toModel()` and use `FlexInt`,
  `FlexDouble`, `FlexBoolean`, `FlexString`. Details: `docs/architecture/network.md`.
- Screens read `GrocyDatabase` through repositories; changes are online only unless they are
  queued offline actions. Every schema change needs a new version and a migration. Details:
  `docs/architecture/database.md`.
- Credentials and settings: `docs/architecture/storage-and-variants.md`.
- Dates are entered with `DateTextItem`; scanners are always an item of a group
  (`docs/architecture/scanner.md`).

## Theming

`GrocyTheme(appearance)` wraps `MaterialExpressiveTheme`; colors come from MaterialKolor with a
seed hue (`AppearanceSettings.DEFAULT_HUE = 154`), optional dynamic color on Android 12+ and
contrast levels. Many APIs need `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`; tooltips need
`ExperimentalMaterial3Api`, kept out of public APIs. Colors outside the scheme: `docs/ui.md`.
