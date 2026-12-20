# Database and repositories

## Rules

- Offline first: screens read `GrocyDatabase` (Room 3) through repositories of `core:data`.
  `refresh()` downloads what a screen shows in parallel and replaces the tables in one write
  transaction, so readers never see half an update.
- Changes are online only (`saveObject` per type posts or puts, sends changed userfields, stores
  the object as the server returns it), except the offline actions below.
- What only the server computes (product overviews, recipe fulfillment, chore schedules) is stored
  as downloaded, never derived from other tables.
- Every schema change needs a new version and a migration (mostly AutoMigrations), checked against
  the schemas exported to `core/database/schemas`.
- `AuthRepository` clears the database before a login and on logout, so no screen shows another
  server's data. The database file is excluded from backups.
- Server configuration and user settings are stored as JSON in `server_values`; only the known
  feature flags are kept, never the rest of `/system/config` (webhooks).

## Grocy's quirks

- Grocy sends numbers as numbers or strings depending on its version: DTOs use `FlexInt`,
  `FlexDouble`, `FlexBoolean`, `FlexString`.
- Writes send exactly `application/json`: Grocy compares the header as a string and rejects a
  charset. Its `error_message` becomes `HttpError.serverMessage`.
- Users need a permission of their own; a 403 keeps the stored users instead of failing the
  refresh.

## Skipping unchanged downloads

Grocy moves `/system/db-changed-time` with every change of its database (not with the use of an
API key). `ServerChanges` (one for all repositories) asks for it first and stores it per download
and its arguments. Only the first refresh of a screen skips when nothing changed; pull to
refresh, retries, saving and background work always download. Another day downloads again (due
dates), and the master data download runs once per app start for what Grocy keeps outside its
database (`config.php`, its version).

## Offline actions

- Every queue is sent by its repository through `PendingSender`: after the change itself, at app
  start, on refresh, whenever the device gets a network, and after a failure by itself from 15 s,
  doubling up to 5 min.
- `PendingFailures` replays a queue in order: a 4xx drops the entry (the object is gone or
  refused, it is never recreated), offline or a 5xx keeps it and everything after it as `FAILED`
  (in memory). An entry is removed only while unchanged.
- Each repository sends and stores downloads under one mutex; downloads put what is still queued
  on top of the server's state.
- Every queue keeps the value before the user's first change, so discarding an entry brings it
  back. `PendingRepository` combines all queues for the page of pending changes.
- Tasks and meal plan entries replay the user's choice; a task already as chosen on the server is
  left alone, so someone else's done time stays.
- Chore executions and battery charges are sent at once while the server is reachable and nothing
  of that object waits before them; otherwise they are queued with their time and the last tracked
  time the device knew. The replay asks the server's last tracked time first: not newer sends it,
  its own time means an earlier attempt got through, anything else discards it with a notice
  (`DiscardedExecutionsRepository`). A refused execution keeps the server's message for the notice.
- Executions tracked offline count as done until sent everywhere: overviews, the start screen,
  notifications, the calendar, the watch.
- Shopping list specifics: `docs/features/shopping-list.md`.

## Platforms

- Android: `BundledSQLiteDriver`, file `grocy.db`.
- Web: `WebWorkerSQLiteDriver` with `core/database/web-worker/worker.js` (on
  `@sqlite.org/sqlite-wasm`). It stores the database in OPFS with the "opfs-sahpool" VFS, which
  needs no COOP/COEP headers. A second tab or a browser without OPFS gets an in-memory database
  that the app fills from the server again. Webpack bundles the worker and `sqlite3.wasm` for
  offline use.
- On the web a refresh's write transaction can keep the single connection busy for seconds;
  what a screen needs in its first frame comes from eager flows, not from reads behind it.
