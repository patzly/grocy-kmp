# AGENTS.md

Grocy KMP is a client for [Grocy](https://grocy.info), the self-hosted groceries and household
management server: Android (phone, tablet, desktop, Wear OS) and the web (Kotlin/Wasm), built
with Kotlin Multiplatform and Compose Multiplatform.

This guide is for everyone who changes the code, people and coding agents alike. `docs/` holds
the details; read the matching file before working on an area.

## The most important rules

Binding, with their details in `docs/requirements.md`:

- Pages, forms, lists and fields match Grocy's web frontend; only the presentation differs
  (native Material 3 Expressive, fewer taps, better scanning).
- Screens and dialogs are built with `core:design` (`docs/design.md`); forms follow
  `docs/focus.md`. Accessibility, haptics and every window size are part of every screen.
- Offline first: the database is the source of truth. Bookings the server calculates are online
  only; marks like check offs work offline and are queued.
- Secrets are encrypted, never logged and never in routes. A new data flow updates the privacy
  policy in both languages.
- Every change comes with tests, and all tests pass before it is done.
- Stable dependencies, except the design stack, which uses the newest pre-releases.
- New or changed English strings come with translations into every language, also on Transifex.
- Lines of at most 100 characters, no compiler warnings.

## Build and test

```bash
./gradlew :apps:android-foss:assembleDebug        # FOSS phone app
./gradlew :apps:android-play:assembleDebug        # Play phone app
./gradlew :apps:wear:assembleDebug                # Wear OS app
./gradlew :apps:web:wasmJsBrowserDevelopmentRun   # web app dev server
./gradlew allTests                                # every test on JVM and Wasm, as CI runs it
./gradlew :core:data:testAndroidHostTest          # one module on the JVM, fastest
```

Before a change is done: `allTests` and a build of every app whose code changed. Setup, more
commands and the build logic: `docs/architecture/build.md`.

## Documentation

General:

- `docs/requirements.md`: the binding rules of every change.
- `docs/architecture/overview.md`: modules, dependency injection, navigation, screens and state.
- `docs/design.md`: binding layout and color rules of screens and dialogs.
- `docs/ui.md`: the shared components and the platform details of the UI.
- `docs/focus.md`: binding focus, keyboard and scanner rules of every form.
- `docs/testing.md`: where tests run, the fakes, a real Grocy in tests.
- `docs/translations.md`: languages, Transifex and the rules for translators.

Architecture (`docs/architecture/`):

- `build.md`: setup, commands, convention plugins, R8 and Play's requirements, adding a feature.
- `ci.md`: workflows, releases, store texts and screenshots, signing, web hosting, reproducible
  builds.
- `database.md`: repositories, downloads, offline queues, the browser's database.
- `network.md`: client, errors, API key, Home Assistant, auth proxies, certificates, proxy, Tor.
- `scanner.md`: barcode engines, camera, hardware scanners, scanning due dates.
- `storage-and-variants.md`: credentials, settings, sessions, the login on a new device, FOSS
  and Play.
- `updates.md`: update checks per platform, the web's service worker.
- `web-navigation.md`: the browser history of the web app.

Features (`docs/features/`):

- `start-screen.md`, `master-data.md` (also list-detail scenes and menus), `settings.md`
- `stock-overview.md`, `stock-pages.md`, `stock-bookings.md`, `product-overview.md`,
  `product-facts.md`
- `shopping-list.md`, `recipes.md`, `meal-plan.md`
- `chores.md`, `tasks.md`, `batteries.md`, `equipment.md`, `calendar.md`
- `notifications.md`, `widgets.md`, `deep-links.md`, `assistant.md`, `wear.md`

Keep the docs current: a change that makes a statement there wrong updates it in the same
commit. They describe decisions and what the code does not show (reasons, Grocy's behaviour,
platform pitfalls), not every class.
