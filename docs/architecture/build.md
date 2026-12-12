# Build details

Build logic, convention plugins and adding a feature. Moved from CLAUDE.md.

## Build

- Configuration cache, build cache and parallel builds are on (`gradle.properties`). Keep build
  logic configuration-cache compatible (use `providers`, no `project` access at execution time).
- `kotlin-js-store/wasm/yarn.lock` updates itself locally; with `CI` set an outdated lock fails
  the build, so npm dependencies only change through a reviewed commit. Commit lock file changes
  after changing npm dependencies. The local lock must equal the one a clean CI checkout computes:
  every workspace `package.json` is regenerated on each build (the Compose convention plugin
  disables Wasm test tasks but keeps the `PackageJson` tasks, stale ones kept old versions in the
  lock). On a failed check `checks.yml` prints the lock diff to commit.
- Node.js, Yarn and Binaryen downloads come only from the repositories in `settings.gradle.kts`
  (`downloadBaseUrl = null` in the root build and `useDeclaredWasmToolingRepositories()` in the
  convention plugins), so Kotlin adds no project repositories.
- App version lives only in root `gradle.properties` (`grocy.versionName`, `grocy.versionCode`),
  shared by all apps. The web app gets it through a generated `BuildInfo.kt`
  (`apps/web/build.gradle.kts`). Wear adds `1_000_000` to the version code.

## Play's requirements on DEX and native code

- Release and Nightly run R8 in full mode with `proguard-android-optimize.txt`, without
  `-dontobfuscate`; the only own keep rule is in `core:scanner-mlkit`.
- From 15 February 2027 Play requires at least 25 % shrinking, optimization and obfuscation for
  apps with more than 10 MB DEX (App bundle explorer in the Play Console). The phone apps are
  above that, the watch app is not.
- Check locally with `./gradlew :apps:android-play:analyzeReleaseR8Config` (AGP's R8
  Configuration Analyzer, report in `build/reports/r8/`; a release build writes it to
  `build/outputs/mapping/release/configanalyzer.html` too). Each score is the share of classes,
  fields and methods no keep rule blocks. Measured in December 2026:

  | App | DEX | Shrinking | Optimization | Obfuscation |
  |---|---|---|---|---|
  | Play | 12.1 MiB | over 95 % | over 95 % | over 95 % |
  | FOSS | 10.0 MiB | over 98 % | over 98 % | over 98 % |
  | Wear | 3.8 MiB | not required | not required | not required |

  The lowest values are the Play app's fields (95.5 % of the live ones, mostly ML Kit's own rules
  on its protobuf fields); classes and methods are at about 99 %. The broadest rules come from
  libraries (ML Kit, `androidx.webkit`'s `org.chromium.support_lib_boundary`, enums, Parcelable,
  serialization). Leave them as they are; check again after adding a library with wide keep
  rules.
- 16 KB pages: every native library of the 64-bit ABIs (`arm64-v8a`, `x86_64`) of the three
  Android apps has 16 KB aligned LOAD segments and lies uncompressed at a 16 KB offset of the
  APK (checked in December 2026). Only ML Kit's 32-bit libraries use 4 KB, which does not matter:
  16 KB pages exist on 64-bit devices only. Check again after adding a library with native code.

## Convention plugins (`build-logic/convention`)

Apply these instead of raw plugins; IDs are aliased in `gradle/libs.versions.toml`:

| Alias | Use for | Does |
|---|---|---|
| `grocy.kmp.library` | non-UI KMP modules | KMP + `com.android.kotlin.multiplatform.library`, Android + `wasmJs { browser() }`, JVM 21, tests on JVM and Wasm |
| `grocy.kmp.compose` | KMP modules with Compose | above + Compose MPP + compiler, adds runtime/foundation/ui/preview, tests on JVM only |
| `grocy.android.application` | Android apps | AGP 9 built-in Kotlin, applicationId, signing, release/nightly types |
| `grocy.web.application` | the web app | wasmJs executable, output `grocy.js` |

- Android namespace is derived from the Gradle path: `:core:design` ->
  `com.patrickzedler.grocy.core.design` (`-` becomes `.`). Kotlin packages follow the same scheme.
- All Android apps share `applicationId = "com.patrickzedler.grocy"` (phone and watch must match
  for the Wear Data Layer). FOSS and Play are separate apps with the same ID, not flavors.
- Modules that ship Android resources/assets (`apps:shared`, `core:resources`) need
  `androidResources.enable = true` in the `kotlin { android { } }` block.
- Use `api(...)` only when a type of the dependency appears in the module's public API; such
  lines carry a comment explaining why. Everything else is `implementation(...)`.
- New modules must be added to `settings.gradle.kts`; reference them via type-safe accessors
  (`projects.core.data`). All versions go into `gradle/libs.versions.toml`.

## Adding a feature

To add a feature: create `feature/<name>/api` + `impl`, add routes and a `SerializersModule`,
add a `Dependencies` interface if needed, wire it in `AppGraph`, register the serializers in
`routeSerializers` and the entries in `GrocyNavigation` (`apps/shared/.../GrocyApp.kt`), add
both modules to `apps/shared/build.gradle.kts`, and add the new routes to `allRoutes` in
`RouteSerializersTest` (`apps/shared/src/commonTest`).
