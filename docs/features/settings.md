# Settings

`feature:settings`. Categories in one group (General, Server, Network, Behavior, Scanner,
Notifications, Shopping list), then "Backup and restore" and "Reset all". Wide windows show them
as a list-detail scene like the master data. Every settings screen uses `SettingsScaffold` with
Help, Send feedback and the log in its menu. The app's own settings are kept on the device in
`SettingsStore` and read at app start by their repository, so pages show them in the first frame.

## General

- Language (`AppLanguageStore`, none for the system's): names from the platform in each language,
  sorted by the app language's collation. A regional system language uses its base translation.
  Android 13+ uses `LocaleManager`, older versions wrap the context in `attachBaseContext` (no
  AppCompat). The web keeps it in `localStorage`, `index.html` overrides `navigator.language`
  before start and a change reloads the page. Android lists the app in its per-app language
  settings only through `android:localeConfig` in the app manifests (`LocalesConfigTest`).
- Changing the language on a demo first asks whether to switch to the demo in that language.
- Appearance: theme, dynamic color (Android 12+, its contrast follows the system from Android 14),
  hue (`HueSlider`, one tick per step), palette style, contrast. Changes fade the whole app into
  the new colors; hue changes apply at once.
- One group in this order: the start screen's layout, the date format, "Tall dialogs" and the
  start screen's "Consume" button.
- Date format, chosen in a dialog: like the language (with the device's region) or a fixed one.
  Android writes dates in the app language with the device's region and its first day of the
  week; the web uses the app language only.
- "Tall dialogs": dialogs grow to nearly the window's height instead of Material's 600 dp, for
  small phones and large fonts (`LocalTallDialogs`, `ScrollableAlertDialog`). Short dialogs stay
  as high as their content.
- "Short messages": every snackbar closes after Material's short 4 s, also those with "Undo"
  (`LocalShortSnackbars`, `ScreenSnackbar`); Android's time to take action still lengthens it.

## Server

- On a demo the warning first, with the start screen's dialog; the address then switches
  between Grocy's demos in every language (a demo that is down never replaces a working one).
- "Logged in as", the Grocy version with a check against Grocy's newest release, "Logout" (no
  question: the session stays), "Reload configuration" (then asks to restart) and the current
  server configuration.
- Grocy's settings (Grocy's wrench menu): the stock settings and the generic pages of shopping
  list, recipes, chores, tasks and batteries, hidden by feature flag like Grocy's. Each change is
  saved on the server at once, typed numbers once typing pauses and only when valid; a failure
  returns to the stored value. Grocy's "User settings" holds the user's Grocy language.
- "Presets for new products" of the products opens the stock settings beside the products in one
  step, and back returns there at once.
- Certificates (Android): client certificate, trusted certificates, post-quantum key exchange
  (`docs/architecture/network.md`).
- The page of pending changes, like a mail app's outbox: what waits, "Send now", "Discard" (which
  brings back the previous state) and the executions not sent with why. Its entry shows on the
  start screen and in the server settings only while something waits.

## Network

The loading timeout everywhere. On Android Tor (Orbot) and an HTTP or SOCKS5 proxy, saved once
valid; they apply after a restart, which the page offers. On Android 17 the state of the local
network permission. Browsers always use their own proxy.

## Behavior

Product databases (each off, `product-facts.md`) with "Brand in product name", "Enter dates with
keyboard" with the order of typed dates, "Use amount for barcode generation" (on), "Prices without
decimal separator" (off, `docs/focus.md`), and on Android "App shortcuts" (`deep-links.md`). The
databases and the shortcuts are many switches, so one item each opens them in a dialog, which
keeps the page short: the databases' item names those turned on (or "None"), the shortcuts' item
how many are on. The order of typed dates is an item right below its switch, disabled while dates
are picked, and opens its choice in a dialog; the page never gains or loses items by a switch.

## Scanner

Engine (ZXing; ML Kit in the Play app once unlocked, else disabled with a link to the unlock
app; a key bought meanwhile enables it on return), "Scan due dates", "Camera used" (back,
front, external, chosen in a dialog like the order of typed dates), "Sound on scan", and on
Android "Built-in scanner" with its broadcast action and extra (`docs/architecture/scanner.md`).

## Notifications and shopping list

Notifications: `notifications.md`. Shopping list: auto sync of the shopping mode with its
interval, keep screen on, show on lock screen, checked items at the bottom, smaller text, and
"Save unknown products as notes" (a new item's text that names no product becomes its note).

## Backup and restore

- "Save settings" writes a `.grocysettings` file (JSON, `format` `grocy-kmp-settings`,
  `version` 1, the same on every platform) with every setting of `SettingsStore` the user chose.
  Not in it: logins, certificates (a file must never add trust) and notifications (they need the
  device's permission).
- "Restore settings" reads such a file (picked, dropped, or opened from a file manager on Android)
  and asks first. Each readable section is applied, others are kept; a newer `version` is refused.
  Values the app's input would never allow fall back to defaults, files over 1 MB are refused. The
  language is applied last, because it restarts the app.
- "Reset all" returns this device's settings to a new installation's, the notifications included.
  Logins, certificates, the language and Grocy's settings on the server stay.

## Log

"Show logcat" on Android: the newest 300 error lines of the app's own process. "Show log" on the
web: browsers do not let a page read its console, so `BrowserErrorLog` records errors in
`sessionStorage`. API keys, tokens and ingress sessions are removed before anything is stored.

## System links

Android's app info links to the settings and to the notification settings
(`APPLICATION_PREFERENCES`, `NOTIFICATION_PREFERENCES`).
