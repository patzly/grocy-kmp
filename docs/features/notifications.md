# Notifications

Daily notifications per feature. Grocy's web frontend has none, so texts and counts follow its
messages above its tables (the start screen's sentences); each opens the feature's page.

## Daily notifications

- Kinds: stock, chores, tasks, batteries, meal plan, each with its own Android channel, shown and
  sent only while the server has the feature. Per kind: on or off, the time, the topics (due soon
  of chores, tasks and batteries off by default), "Only what is assigned to me", "Show now".
- Text: a line per topic, the start screen's sentence with up to three names ("6 products are due
  within the next 5 days: Eggs, Paprika, Cucumber and 3 more.").
- `NotificationRepository.check()` runs when the alarm fires, at boot, at app start and when
  settings, login or features change. All logic works on stored deliveries, so a killed process
  changes nothing: one delivery per kind and day, a missed one comes later that day. Turning a kind
  on never fires at once for a time that passed.
- Every notification downloads first (at most 20 s). Offline it shows what is stored, marked as the
  last known state, and retries every 15 minutes, 8 times, without alerting again.
- Executions tracked offline count as done.
- "Show now" removes the kind's notification first (platforms replace one silently); with nothing
  to tell it shows an example with made up names, marked "Example".
- Category icons (Android, on by default, the first setting as it applies to every kind): each
  notification has its feature's icon.

## Shopping lists

Like Bring: what others added or checked off (two switches, off until wanted). Grocy has no push,
so the app looks regularly: WorkManager every 15 minutes with a network on Android, every minute
while the page is open on the web. A look is one small request (`db-changed-time`). Every download
is compared with what is stored; the device's own changes never count, Grocy does not record who
changed what. Nothing is told for an account's first download or while the list is on screen; one
notification grows instead of a second coming.

## Android

- One alarm for all kinds with `setExactAndAllowWhileIdle`, which fires in Doze; without "Alarms
  and reminders" (not granted by default from Android 14) the inexact version. The local time
  becomes an instant by its calendar fields, so clock changes stay right. No WorkManager for daily
  notifications: it runs when it likes.
- Permissions are asked for when the user turns a kind on. The page warns only once something is
  on: notifications blocked, exact alarms not allowed, battery optimization on (a link to the list;
  asking directly needs a permission Play restricts).
- The settings page lists the features, the shopping list right below the stock, each with
  whether and when its notification comes; its time, topics, "Only what is assigned to me" and
  "Show now" are in the feature's dialog, in groups: the switch with the time, the topics with
  "Only what is assigned to me", "Show now" on its own. Changes count at once, the dialog only
  closes.
- All notifications, the shopping list's too, are one group of the app with a summary from two on,
  which carries Grocy's notification icon. Android's own group of mixed icons would show the
  monochrome launcher icon in the status bar. The summary is only the group's head, built from
  what is shown (channel and color of the first); swiping (a delete intent to
  `NotificationGroupReceiver`), a tap and cancelling update it, removing it below two.

## Web

A page cannot be woken at a time: Web Push needs a push server neither Grocy nor the static site
has, notification triggers were dropped, periodic background sync is unreliable. So the page checks
every 30 seconds while open, also in the background, and what was missed comes when it opens; the
settings say so. Notifications go through the service worker; their tag keeps two tabs from
alerting twice. A tap opens `./?notification=<KIND>`.

Whether the system really fires an alarm in Doze needs a device.
