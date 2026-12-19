# Deep links and NFC

`grocy://<page>?<parameter>=<id>` opens a page of the Android app from an NFC tag, a QR code, a
browser or another app (`DeepLinks`, apps:shared). Links only open a page: whatever it books the
user still confirms, so a link from anywhere cannot change data. Only while logged in; a link
before the login is ignored.

- Pages (case does not matter): `start`, `stockOverview`, `purchase`, `consume`, `transfer`,
  `inventory` (each `?product=<id>`), `stockEntries`, `stockJournal` (each `?product=<id>`),
  `locationContentSheet`, `spendings`, `shoppingList` (`?list=<id>`), `shoppingListItem`
  (`?list=<id>`, a new item), `shoppingMode`, `recipes`, `recipe?id=<id>`, `mealPlan`, `chores`,
  `choreTracking` (`?chore=<id>`), `tasks`, `task` (`?id=<id>`, without one a new task),
  `batteries`, `batteryTracking` (`?battery=<id>`), `equipment` (`?id=<id>`), `calendar`,
  `settings`.
  Examples: `grocy://consume?product=12` on a tag at the pantry,
  `grocy://choreTracking?chore=3` at the washing machine.
- A parameter that is no positive id spoils the link (nothing opens), parameters a page does
  not know are left out; a page opened by a link lies beside the list open at the moment
  (`master-data.md`), so back returns to where the user was.
- Manifest: `VIEW` with `BROWSABLE` for scheme `grocy` and `NDEF_DISCOVERED` for NFC tags with
  such a URI record, which Android opens without asking which app; a link from another app
  brings a window of the app forward instead of a second copy. The activity hands its intent to
  `WindowRequests.openPageOf` (`AppWindows.kt`), which shows the page on top like a widget's link
  (`openedRoute`).
- `DeepLinks.linkOf(route)` is the way back for the pages a new window opens (recipe,
  equipment, shopping list), so a window only ever opens what a link could ask for;
  `DeepLinksTest` checks `routeOf(linkOf(route)) == route`.
- `DeepLinks.handoffLinkOf(route)` covers every page a link opens, with its ids: Android 17's
  handoff ("Continue on" another device of the user). `GrocyNavigation` keeps the window's page
  in `WindowRequests.shownPage` while logged in, `MainActivity` enables the handoff and answers
  `onHandoffActivityDataRequested` with the link and the SHA-256 of the server's address
  (`Handoff`, `androidMain`). The other device opens the link like any other (`openDeepLink`),
  only when it is logged in to the same server; what was typed into a form stays on the first
  device. No web fallback: the address would leave the device and a proxy or Home Assistant
  would not let a browser in. How the system hands the extras to the activity (intent extras)
  is still to be checked on two devices.

## Windows

Several windows of the app side by side, like Grocy's pages in several browser tabs:

- `MainActivity`'s launch mode is `@integer/main_launch_mode`: `singleTask` before Android 12,
  which treats the unknown `singleInstancePerTask` as standard (copies in other apps' tasks),
  `singleInstancePerTask` from then on. Without `FLAG_ACTIVITY_MULTIPLE_TASK` it acts like
  `singleTask`; `PROPERTY_SUPPORTS_MULTI_INSTANCE_SYSTEM_UI` gives Android 15's taskbar and
  window header "New window".
- Every window has its own `WindowRequests` (a `ViewModel` of the activity, a value in `main()`
  of each browser tab) for what notifications, widgets and links ask it to show, so a link in
  one window never moves another. Android delivers those intents to the window it brings
  forward; logging out moves every window to the login.
- "Open in new window" (`newWindowMenuItem` of `core:forms`, through `LocalWindowOpener`) is
  in the menus of recipes (list and card), equipment (list and details) and the shopping list,
  from Android 12 on where the device shows windows (split screen, free windows, `FEATURE_PC`)
  or is a tablet (`offersNewWindows`): `MainActivity` with the page's link and
  `NEW_TASK | MULTIPLE_TASK | LAUNCH_ADJACENT`, beside the current window. The web opens a new
  tab with `./?open=<link>`, which `openLinkOfAddress` shows and removes from the address; a
  second tab gets an in-memory database (`docs/architecture/database.md`).
- Tags are written with any NFC app as URI record. The web app has its own URLs (route paths)
  and no `grocy://` scheme.

## Launcher shortcuts (Android)

A long press on the app icon offers the `LauncherShortcut`s (core:model) chosen in the Behavior
settings ("App icon shortcuts", `BehaviorSettings.launcherShortcuts`, from Android 7.1 on), in the
order of the enum: by default shopping list, purchase, consume, chore tracking and create task;
every other page of Grocy with a use from outside the app can be turned on. Each is one of the
links above, so it opens like one and books nothing by itself. They are dynamic shortcuts
(`AndroidLauncherShortcuts`, `ShortcutManagerCompat`), set from the login, the server's feature
flags and the choice (`launcherShortcutsOf`): none while logged out, none of a feature the server
turned off, which the settings do not list either; the launcher shows as many as it has room for,
usually four or five, which no launcher tells. The settings group them like the master data, show
how many of the system's limit (`PlatformDependencies.maxLauncherShortcuts`, mostly 15) are
selected and disable the others once it is reached (`ShortcutSelection`). A shortcut pinned to the
home screen keeps working when it is turned off in the settings and is greyed out only while it
would open nothing. Labels are the app's strings, icons adaptive (Material Symbols Rounded in the
app's green, a circle on Android 7.1).
