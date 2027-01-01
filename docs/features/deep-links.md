# Deep links, windows and shortcuts

## `grocy://` links (Android)

`grocy://<page>?<parameter>=<id>` opens a page from an NFC tag, a QR code, a browser or another app
(`DeepLinks`, `apps:shared`). Links only open a page; whatever it books the user still confirms, so
a link from anywhere cannot change data. Only while logged in.

- Pages (case does not matter): `start`, `stockOverview`, `purchase`, `consume`, `transfer`,
  `inventory`, `stockEntries`, `stockJournal` (each `?product=<id>`), `locationContentSheet`,
  `spendings`, `shoppingList` and `shoppingListItem` (`?list=<id>`), `shoppingMode`, `recipes`,
  `recipe?id=<id>`, `mealPlan`, `chores`, `choreTracking?chore=<id>`, `tasks`, `task` (`?id=<id>`,
  without a new task), `batteries`, `batteryTracking?battery=<id>`, `equipment?id=<id>`,
  `calendar`, `settings`. Example: `grocy://consume?product=12` on a tag at the pantry.
- A parameter that is no positive id spoils the link; unknown parameters are left out. The page
  lies beside the list open at the moment, so back returns to where the user was.
- NFC tags with such a URI record open without asking which app. Tags are written with any NFC
  app. The web app has its own addresses and no `grocy://` scheme.
- `DeepLinks.linkOf(route)` is the way back for pages a new window opens, so a window only opens
  what a link could ask for (`DeepLinksTest`).
- Handoff (Android 17, "Continue on" another device): the page's link and a SHA-256 of the server
  address, opened only when the other device is logged in to the same server. No web fallback: the
  address would leave the device. Still to be checked on two devices.

## Windows

- Several windows side by side, like Grocy's pages in several tabs. `MainActivity` is
  `singleInstancePerTask` from Android 12 (`singleTask` before, which does not know it).
- Every window has its own `WindowRequests` for what notifications, widgets and links open, so a
  link in one window never moves another.
- "Open in new window" (recipes, equipment, shopping list), from Android 12 where the device shows
  windows or is a tablet; the web opens a new tab with `./?open=<link>`, which gets an in-memory
  database.
- There is no "Open in Grocy" that leads to the web frontend's page, by decision of the project
  owner.

## Launcher shortcuts (Android)

A long press on the app icon offers the shortcuts chosen in the Behavior settings, by default
shopping list, purchase, consume, chore tracking and create task. Each is one of the links above.
They are dynamic shortcuts: none while logged out or for features the server turned off. The
launcher shows as many as fit (usually four or five, which no launcher tells); the settings show
the system's limit (mostly 15). A pinned shortcut keeps working when turned off in the settings.
Their icons are fixed resources in Grocy green; each has its symbol as monochrome layer, so
launchers with themed icons (Android 13+) color them like the app icon. Colors of the app's own
scheme would need icons drawn at runtime, which leave that layer out.
