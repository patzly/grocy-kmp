# Build

## Setup

- Any recent JDK starts the wrapper; Gradle downloads JDK 21 for the daemon through foojay
  (`gradle/gradle-daemon-jvm.properties`).
- Android modules need an Android SDK (`sdk.dir` in the git-ignored `local.properties` or
  `ANDROID_HOME`). AGP downloads missing platforms and build tools once the licenses are accepted.
- On Linux the Node.js that Kotlin/Wasm downloads needs `libatomic`.

## Commands

```bash
./gradlew :apps:android-foss:assembleDebug        # FOSS phone APK
./gradlew :apps:android-play:assembleDebug        # Play phone APK
./gradlew :apps:wear:assembleDebug                # Wear OS app
./gradlew :apps:android-foss:assembleNightly      # nightly build type, own icon and label
./gradlew :apps:web:wasmJsBrowserDevelopmentRun   # web app dev server
./gradlew :apps:web:wasmJsBrowserDistribution     # web bundle in apps/web/build/dist/
./gradlew allTests                                # every test on JVM and Wasm (CI)
./gradlew :core:network:allTests                  # all tests of one module
./gradlew :core:network:testAndroidHostTest       # JVM only, fastest
./gradlew :core:network:wasmJsNodeTest            # Wasm only
./gradlew :core:network:compileKotlinWasmJs       # quick Wasm compile check
```

Test reports are in `<module>/build/reports/tests/`. There is no lint, detekt or ktlint setup.

## Build logic

- Configuration cache, build cache and parallel builds are on. Keep build logic configuration
  cache compatible (`providers`, no `project` access at execution time).
- Reproducible FOSS builds (F-Droid, IzzyOnDroid): never add build inputs that vary per machine,
  path or time. `vcsInfo` and the dependency info block are off.
- The app version lives only in the root `gradle.properties` (`grocy.versionName`,
  `grocy.versionCode`), shared by all apps; Wear adds `1_000_000` to the code, the web app gets it
  through a generated `BuildInfo.kt`.
- Compose 1.13 and newer need compileSdk 37.1 or newer (`android-compileSdkMinor`).
- `kotlin-js-store/wasm/yarn.lock` updates itself locally; with `CI` set an outdated lock fails
  the build, so npm dependencies only change through a reviewed commit. Commit the lock after
  changing npm dependencies; on a failed check `checks.yml` prints the diff.
- Node.js, Yarn and Binaryen come only from the repositories in `settings.gradle.kts`, so Kotlin
  adds no project repositories.
- Maven Central answers bursts of downloads with 429; `gradle.properties` raises Gradle's retries.

## Convention plugins (`build-logic/convention`)

Apply these instead of raw plugins; their aliases are in `gradle/libs.versions.toml`.

| Alias | For | Does |
|---|---|---|
| `grocy.kmp.library` | non-UI KMP modules | Android and `wasmJs`, JVM 21, tests on JVM and Wasm |
| `grocy.kmp.compose` | KMP modules with Compose | the above with Compose, tests on JVM only |
| `grocy.android.application` | Android apps | built-in Kotlin, signing, release and nightly |
| `grocy.web.application` | the web app | wasmJs executable, output `grocy.js` |
| `grocy.room` | the database | Room 3 with KSP per target, schemas exported |

- The Android namespace and the Kotlin package follow the Gradle path: `:core:design` is
  `com.patrickzedler.grocy.core.design`.
- All Android apps share `applicationId = "com.patrickzedler.grocy"`: the watch and the phone must
  match for the Wear Data Layer. FOSS and Play are separate apps, not flavors.
- Modules shipping Android resources (`apps:shared`, `core:resources`) need
  `androidResources.enable = true`.
- `api(...)` only when a type of the dependency is in the module's public API, with a comment why;
  everything else is `implementation(...)`.
- New modules go into `settings.gradle.kts` and are referenced through type-safe accessors
  (`projects.core.data`). All versions are in `gradle/libs.versions.toml`.

## Adding a feature

Create `feature/<name>/api` and `impl`, add the routes and their `SerializersModule`, a
`Dependencies` interface if needed, wire it in `AppGraph`, register the serializers in
`routeSerializers` and the entries in `GrocyNavigation` (`GrocyApp.kt`), add both modules to
`apps/shared/build.gradle.kts` and the routes to `allRoutes` in `RouteSerializersTest`.

## Google Play's requirements

- Release and nightly builds run R8 in full mode with `proguard-android-optimize.txt` and
  obfuscation. The only own keep rule is in `core:scanner-mlkit` (`docs/architecture/scanner.md`).
- From 15 February 2027 Play requires at least 25 % shrinking, optimization and obfuscation for
  apps with more than 10 MB of DEX. The phone apps are above that, each at over 95 % in December
  2026; the lowest values come from libraries' keep rules (ML Kit). Check with
  `./gradlew :apps:android-play:analyzeReleaseR8Config` after adding a library with wide keep
  rules.
- 16 KB pages: every 64-bit native library of the three apps is 16 KB aligned and stored
  uncompressed (December 2026). Check again after adding a library with native code.
