# Testing

Where tests run, the fakes, and what needs care.

## Where tests run

- Tests live in `src/commonTest/kotlin/` next to the code, same package; platform-only code in
  `androidHostTest` or `wasmJsTest` of its module.
- Modules on `grocy.kmp.library` run `commonTest` on the JVM and on Wasm in Node.js, which catches
  platform differences (regex, exceptions, number formatting). Compose modules run on the JVM only:
  Compose on Wasm needs a browser, and linking those binaries costs minutes and gigabytes. Keep
  platform-sensitive logic out of Compose modules.
- JVM tests of Android code run against stubbed Android classes: test plain data instead of
  Android graphics types.

## Writing tests

- Names describe behaviour (`rejectedKeyShowsErrorAndAllowsRetry`), one behaviour per test,
  given, when and then separated by blank lines.
- Coroutines: `runTest`, injected dispatchers and time sources (`testTimeSource`), Turbine for
  flows.
- ViewModels: `Dispatchers.setMain(StandardTestDispatcher())` before, `resetMain()` after,
  `FakeGrocyServer(requestDispatcher = dispatcher)` and `advanceUntilIdle()`. State of
  `stateIn(WhileSubscribed)` needs a collector in `backgroundScope`. Repositories with an eager
  app-scope flow get `backgroundScope + UnconfinedTestDispatcher(testScheduler)`.
- `snapshotFlow` over a `TextFieldState` needs `Snapshot.sendApplyNotifications()`, which the frame
  clock does in the app.
- Logic inside composables (parsing, mapping) moves into plain `internal` functions with tests.
- Persisted formats get a test that decodes a fixed literal (`ServerConnectionCodecTest`,
  `SettingsBackupTest`), so stored data of existing installations stays readable.

## Fakes (`core:testing`)

- `FakeGrocyServer`: a Ktor `MockEngine` behind the real `GrocyApi`, answering like a healthy
  Grocy (shapes from `grocy.openapi.json`) with the data of `MasterDataJson`. Change answers with
  `respond(path, status, body, method)`, lose the network with `unreachable = true`, inspect
  `requests` and `requestsTo(path, method)`. Home Assistant connections get a fake ingress session.
- `FakeCredentialStore`, `FakeSettingsStore`, `FakeUnlockChecker`, `FakeAppUpdater`,
  `FakeAppLanguageStore`.
- Network code is tested against `MockEngine` through `createGrocyHttpClient(engine)`, the same
  configuration as production. Socket protocols go through a small message interface
  (`IngressSessionHandshakeTest`); proxies and TLS are tested with real sockets on loopback.

## Database

Room needs a real SQLite: database tests live in `androidHostTest` (Node has no web worker) and
use `createInMemoryGrocyDatabase(queryContext = testDispatcher)`; their module applies
`grocy.sqlite.host.tests`. `RepositoryTestEnvironment` puts the repositories on
`FakeGrocyServer` and such a database.

## Formatting

Dates, durations, currencies and percents are formatted by the platform (ICU and `java.text` on
Android, `Intl` in browsers); rounding and day arithmetic are common code. Android's ICU is
stubbed in JVM tests, so tests never call the relative time and duration formatters.

## Decoders

`ZxingBarcodeDecoderTest` renders real QR and EAN codes with ZXing's writer (with a quiet zone,
also turned by 90 degrees) and decodes them. Camera, permissions and ML Kit need a device.

## By hand, on devices

Only what neither the tests nor everyday use show: other devices, postures and Android versions,
accessibility services, battery. Repeat a check when its area changes.

XR (emulator "XR Headset"):

- Scanner: Purchase asks for the camera only when the scanner opens, then shows a picture or "No
  camera", without a crash.

Foldables (emulator "Pixel 9 Pro Fold", the hinge under Extended Controls > Device Pose):

- Book posture: master data's products show list and form on one half each, nothing on the fold; an
  equipment manual in full screen shows two pages side by side.
- Tabletop posture, landscape: a recipe's preparation on the upper half, its ingredients on the
  lower; the dialog that deletes a shopping list item lies completely below the fold.
- Camera: folded and unfolded, also turned straight by 180°, the preview is upright and undistorted
  and barcodes are read.
- Two windows: with a recipe in a new window, a notification or `grocy://` link moves exactly one of
  them. With the scanner in both, the one without the camera says so and works after "Try again".

Desktop (emulator with a desktop profile, Android 16+, mouse and keyboard):

- Panes: drag the handle to the edge and back, restart the app: the width is kept.
- Printing: shopping list, week plan, recipe and manual as PDF, with Grocy's options (header,
  groups, table or list).
- Drag and drop from the file manager: a JPG onto a product's picture dialog, a PDF onto the manual,
  a file onto a file userfield.

Home screen widgets (Android 9 and 12, light and dark):

- Each in its smallest and largest size: the background reaches the grid's edges, corners like the
  system's widgets, nothing cut off, the picker's preview matches.

Wear OS:

- "Wear OS Small Round" with the largest text: start page, shopping list, a detail page, the amount
  page and the cooking steps scroll to their end without overlaps or cut off text.
- Ambient mode (power button) on the shopping list and the cooking steps: the open items or the step
  in white on black, afterwards the same place again. Every other page gives way to the watch face.
- Login: with a paired phone that has the Play app, logging in and out there does the same on the
  watch, without a tap.
- Battery: after `adb shell dumpsys batterystats --reset` and an hour with only widgets and
  complications, `dumpsys batterystats` shows no wakelocks or jobs besides the updates every 30
  minutes.

Accessibility (phone and tablet):

- Accessibility Scanner on the start page, shopping list, calendar month, product form and a dialog:
  no small touch targets, no low contrast. TalkBack through the shopping list and a purchase: every
  element says something useful.

Assistants (Android 16+, debug build of the Play app, logged in):

- `adb shell cmd app_function list-app-functions --package com.patrickzedler.grocy` lists nine
  functions with their descriptions. `execute-app-function` (its format: `adb shell cmd app_function
  help`) with `GrocyAppFunctions#addToShoppingList` and a `productName` puts it on the list.

## A real Grocy

`GrocyServerTest` (`core:data`) runs the repositories on a real Grocy: login, every download,
bookings, shopping lists, tracking, recipes and forms. CI runs it on the oldest supported and the
newest Grocy (`grocy.yml`). Locally, with Docker or `ENGINE=podman`:

```bash
tools/grocy-server/start.sh latest 9283
GROCY_TEST_URL=http://127.0.0.1:9283 ./gradlew :core:data:testAndroidHostTest \
    --tests '*GrocyServerTest' --rerun
docker rm -f grocy-test-9283
```

A request a new feature adds gets its call there too, a feature of a newer Grocy its
`isAtLeast`.
