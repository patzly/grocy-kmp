# Deep links and NFC

`grocy://<page>?<parameter>=<id>` opens a page of the Android app from an NFC tag, a QR code, a
browser or another app (`DeepLinks`, apps:shared). Links only open a page: whatever it books the
user still confirms, so a link from anywhere cannot change data. Only while logged in; a link
before the login is ignored.

- Pages (case does not matter): `start`, `stockOverview`, `purchase`, `consume`,
  `transfer`, `inventory` (each `?product=<id>`), `stockEntries`, `stockJournal` (each
  `?product=<id>`), `locationContentSheet`, `spendings`, `shoppingList` (`?list=<id>`),
  `shoppingMode`, `recipes`, `recipe?id=<id>`, `mealPlan`, `chores`, `choreTracking`
  (`?chore=<id>`), `tasks`, `task` (`?id=<id>`, without one a new task), `batteries`,
  `batteryTracking` (`?battery=<id>`), `equipment` (`?id=<id>`), `calendar`, `settings`.
  Examples: `grocy://consume?product=12` on a tag at the pantry,
  `grocy://choreTracking?chore=3` at the washing machine.
- A parameter that is no positive id spoils the link (nothing opens), parameters a page does
  not know are left out; a page opened by a link lies beside the list open at the moment
  (`master-data.md`), so back returns to where the user was.
- Manifest: `VIEW` with `BROWSABLE` for scheme `grocy` and `NDEF_DISCOVERED` for NFC tags with
  such a URI record, which Android opens without asking which app; `MainActivity` is
  `singleTask`, so a link from another app brings the app forward instead of a second copy. The
  activity hands `intent.dataString` to `AppGraph.openDeepLink`, which shows the page on top like
  a widget's link (`openedRoute`).
- Tags are written with any NFC app as URI record. The web app has its own URLs (route paths)
  and no `grocy://` scheme.

## Launcher shortcuts (Android)

A long press on the app icon offers `LauncherShortcut`s, most used first: shopping list,
purchase, consume, create task, chore tracking. Each is one of the links above, so it opens like
one and books nothing by itself. They are dynamic shortcuts (`AndroidLauncherShortcuts`,
`ShortcutManagerCompat`), set from the login and the server's feature flags
(`launcherShortcutsOf`): none while logged out, none of a feature the server turned off; the
launcher shows as many as it has room for. A shortcut pinned to the home screen is greyed out
while it would open nothing. Labels are the app's strings, icons adaptive (Material Symbols
Rounded in the app's green, a circle on Android 7.1).
