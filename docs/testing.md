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
