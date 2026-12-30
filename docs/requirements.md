# Requirements

The project owner's rules for every change. They are binding.

## Same as Grocy, better presented

- Pages, forms, lists, fields, columns and their order match Grocy's web frontend, so users find
  their way at once. Read the official repository (https://github.com/grocy/grocy: OpenAPI spec,
  controllers, views, JS) to see how something works and design the best client from that. Do
  not port the old grocy-android app.
- Only the presentation differs: native Material 3 Expressive, more intuitive and polished, as few
  taps as possible. Barcode scanning must work much better than in a browser.
- A deliberate difference to Grocy is written down in the feature's doc with its reason.

## Quality of the UI

Composables are finished work that leaves nothing to improve:

- Build screens and dialogs with `core:design`, which applies `docs/design.md`.
- Accessibility: semantics, headings, content descriptions, live regions for errors
  (`LiveRegionMode.Polite`), 48 dp touch targets, a sensible focus and traversal order.
- Correct, current API usage; Material 3 Expressive components, shapes, motion and typography.
- Haptics on Android for every tap on a button, list item, toggle or menu item (not on text
  fields), usually `haptic.confirm()`, another `HapticFeedbackType` where it fits better. The
  `core:design` components vibrate themselves; wrappers around raw Material components must do it
  too. The web app has no haptics.
- Forms follow `docs/focus.md`: as few extra taps as possible.
- Text input never hides behind the keyboard, on every platform and window size: the scrolling
  container shrinks with the keyboard (padding from `WindowInsets.keyboard`, not content padding),
  animated in sync on Android. `SegmentedListScreen` and `ScrollableAlertDialog` do this.

## Platforms and window sizes

- Android is optimized for phones in every format (portrait, landscape, split screen), foldables,
  tablets with freely resizable windows and desktops (Chromebook, Googlebook): window size
  classes, no orientation locks, keyboard, mouse and trackpad, state kept across configuration
  changes, Material's rules for each form factor. List-detail layouts use Navigation 3 scene
  strategies.
- The web app behaves like the Android app wherever the browser allows it, login and scanning
  included.
- The Wear OS app covers what is quick on the wrist (`docs/features/wear.md`), just as strictly
  after Material 3 Expressive for Wear OS, checked on a small and a large round display, also
  with large text.
- Wear OS login: the phone hands the connection to the watch without a tap (Wearable Data Layer);
  the fallback is the phone's keyboard through remote input. Nobody types an API key on a watch.

## Permissions

Ask for a permission only when it is needed (notifications when turned on, the camera when the
scanner opens), never at first start. Handle grant, denial and permanent denial on Android and on
the web.

## Data and offline

- Room 3 is the source of truth for the UI; the network syncs into it (Google's offline-first
  architecture), on Android, Wear OS and the web.
- Changes that make the server calculate the new state (purchase, consume, open, transfer,
  inventory, consuming a recipe, ...) are online only and show an offline error. Never compute the
  new server state locally.
- What the server needs no calculation of ours for works offline: checking off shopping list
  items and editing their notes, putting items on a shopping list, completing and undoing tasks,
  marking meal plan entries done, tracking, skipping and undoing chores, tracking and undoing
  batteries. The local state is stored and the actions queued, then replayed once online.
- A queued chore execution or battery charge is sent with the time it was done and discarded,
  with a notice, when the server got another one since the device last knew, so nothing is done
  twice. Next due dates and assignees stay the server's to calculate.
- Syncing never overwrites what others changed: replay the user's own actions per item against
  the current server state, then refresh. Details: `docs/architecture/database.md`.

## Security and privacy

- State of the art: no new vulnerabilities, secrets encrypted at rest and never logged or put
  into `toString`, safe defaults everywhere. Routes end up in the browser history and never carry
  secrets.
- The privacy policy (`privacy/en.md` and `privacy/de.md`, by app: every app, Android, Google Play,
  Wear OS, web, self-hosted web) describes every data flow. A change that sends data somewhere
  new, stores it differently or adds a permission updates both languages in the same commit.
  The website that shows it must be built again afterwards (`docs/architecture/ci.md`).

## Dependencies

- Stable versions only, except the design stack: Compose Multiplatform, `compose-material3` and
  Material's adaptive libraries use the newest pre-release on purpose.
- Room: the latest stable 3.0.x, not the 3.1 alphas.
- Updating all dependencies includes the web image's nginx (`apps/web/docker/Dockerfile`):
  Dependabot only brings patches of the current stable branch, so check for a newer stable branch
  (an even minor, e.g. 1.32; odd minors are mainline) and switch to it with its digest.

## Tests

- Every change comes with its tests: new code gets tests, changed behaviour updated tests, a
  fixed bug a test that would have caught it. All tests pass before a step is done.
- Choose the most useful kind of test, no coverage target. Unit tests of logic, ViewModels,
  repositories, parsers and the network layer are the baseline; screenshot and UI tests are
  overkill for now. Placeholders get no tests.
- Hard to test code is refactored to be testable (inject dispatchers, time sources, storage,
  engines). Details: `docs/testing.md`.

## Code style

- JetBrains' Kotlin coding conventions and Google's Android Kotlin style guide. `.editorconfig`:
  4 spaces, lines of at most 100 characters (docs too), trailing commas allowed, no wildcard
  imports. Files still indented with 2 spaces are reformatted when touched. `LineLengthTest`
  checks the lines of every Kotlin source and Gradle script; imports don't count.
- No compiler warnings in the project's own code.
- Comments explain why in one short sentence; KDoc on public APIs.
- `internal` by default for screens, ViewModels, DTOs and helpers.
- Sources go under `src/<sourceSet>/kotlin/` in directories matching the package; files outside
  `kotlin/` are silently not compiled.

## Strings and resources

- All UI strings, icons (`ic_rounded_*`), fonts and text files live in `core:resources`, never in
  feature modules. Android-only resources (launcher icon, splash, widgets) are in
  `apps/shared/src/androidMain/res`.
- Icons are Material Symbols Rounded, outlined only (`FILL 0`, the `<name>_24px.svg`), as vectors
  in the 960 viewport shifted by 960 like the existing files.
- URLs and names are `translatable="false"`. A new or changed English string comes with its
  translation into every language, in the repository and on Transifex (`docs/translations.md`).
