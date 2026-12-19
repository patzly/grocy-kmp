# Database details

Schema history and the web database driver. Moved from CLAUDE.md.

- Version 4 added chores, batteries, task
  categories, userentities, users and the userfield values of the simple objects; version 5
  quantity unit conversions (defined and resolved), shopping lists, stock entries, the stock
  journal and the userfield values of barcodes; version 6 the stock overview (opened amounts,
  value and next due date of `stock`, `product_stock_info`, `stock_locations`); version 7 the
  shopping list items, the lists' description and userfields and the queue of offline check
  offs (`pending_shopping_list_done`, `ShoppingListDao`), an AutoMigration; version 8 the queue
  of notes edited offline (`pending_shopping_list_notes`), an AutoMigration too; version 9 the
  recipes (`recipes`, `recipe_fulfillment`, `recipe_ingredients`, `recipe_ingredients_resolved`,
  `recipe_nestings`, `recipe_pictures`; `RecipeDao`, `RecipesRepository`), an AutoMigration;
  version 10 the meal plan (`meal_plan`, `meal_plan_sections` and `meal_plan_recipes`, the
  recipes Grocy keeps per day, week and planned recipe with what it computed for them;
  `MealPlanDao`, `MealPlanRepository`), an AutoMigration; version 11 the chores overview, journal
  and cards (`chores_current`, `chores_log`, `chore_details`; `ChoreDao`, `ChoresRepository`), an
  AutoMigration; version 12 the tasks (`tasks`; `TaskDao`, `TasksRepository`), an AutoMigration;
  version 13 the batteries overview, journal and cards and the equipment (`batteries_current`,
  `battery_charge_cycles`, `battery_details`, `equipment`; `BatteryDao`, `EquipmentDao`,
  `BatteriesRepository`, `EquipmentRepository`), an AutoMigration; version 14 the objects of
  userentities; version 15 the queues of what was done offline to tasks, the meal plan, chores
  and batteries (`pending_task_done`, `pending_meal_plan_done`, `pending_chore_executions`,
  `pending_charge_cycles`, `pending_execution_undos`) and the executions discarded because
  someone else tracked them meanwhile (`discarded_executions`; `PendingDao`), an AutoMigration;
  version 16 the items put on shopping lists offline (`pending_shopping_list_additions`), an
  AutoMigration; version 17 the first and last names, pictures and userfield values of `users`
  for Grocy's users page, an AutoMigration; version 18 the server's message of a refused execution
  (`discarded_executions`), an AutoMigration.
- Offline changes (CLAUDE.md, "Data and offline behaviour"): every queue is sent by the
  repository that owns it with `PendingSender` (`core:data` `sync`): when asked (the change
  itself, `AppGraph` at app start, a refresh), whenever the device gets a network and, while an
  attempt failed, by itself after `PendingRetry.FIRST_DELAY` (15 s), doubled up to 5 min.
  `PendingFailures` replays a queue in order: a 4xx drops the entry (the object is gone or
  refused), offline or a 5xx keeps it and everything after it and marks them `SyncState.FAILED`
  (in memory, sending again after a restart); an entry is removed only while unchanged. Each
  repository sends and stores downloads under one mutex, and downloads put what is still
  queued on top of the server's state.
- Tasks and meal plan entries store the user's choice at once and replay it; a task already as
  the user chose on the server is left alone, so someone else's done time stays. Chore
  executions and battery charge cycles are sent at once when the server can be reached and
  nothing of that object waits before them (`sendingWhileReachable`), otherwise queued with
  their time and the last tracked time the device knew (`knownLastTrackedOf`, a second
  offline execution counts the first). The replay asks the server's last tracked time first
  (`queuedExecutionReplayOf`): not newer sends it, its own time means an earlier attempt got
  through (nothing is sent), anything else discards it into `DiscardedExecutionsRepository`
  for a notice. A chore execution the server refuses (Grocy 4.8 does when the product it consumes
  is not in stock) leaves a notice with the server's message too. `track` answers `TrackedExecution.Sent` or `.Queued`; undoing a queued one
  forgets it, or undoes what it became if it was sent meanwhile. Undos of sent executions are
  queued too and show as undone in the journal until the server has them.
- Every queue keeps what it changed before the user's first change (`previous_done`,
  `previous_description`), so discarding an entry brings that back (`discardPending…`,
  `cancelQueued`, `cancelQueuedUndo`). `PendingRepository` (`core:data` `sync`) combines every
  queue, its sync states, the names and `DiscardedExecutionsRepository` into a `PendingOverview`
  (`pendingOverviewOf`, a list's check offs counted together), kept from app start in the app
  scope; it sends everything (`sendAll`, each repository's `sendPendingNow`) and discards by
  `PendingTarget`. Executions tracked offline count as done until sent
  (`currentNotQueued`, `withoutQueued`): the overviews' counts, the start screen, the
  notifications and the calendar never show them as due.
- Android: `BundledSQLiteDriver`, file `grocy.db`. Web: `WebWorkerSQLiteDriver` with the worker
  `core/database/web-worker/worker.js` (npm package `grocy-sqlite-worker` on top of
  `@sqlite.org/sqlite-wasm`, androidx's message protocol). It stores the database in OPFS with
  the "opfs-sahpool" VFS, which needs no COOP/COEP headers (static hosts like Cloudflare Pages); a second tab or a
  browser without OPFS gets an in-memory database that the app fills from the server again.
  Webpack bundles worker and `sqlite3.wasm`, `precache.json` lists them for offline use.

## Repositories and data rules

- Offline first: screens read `GrocyDatabase` through repositories (`MasterDataRepository` in
  `core:data`), `refresh()` downloads everything a screen shows in parallel and replaces the
  tables in one `withWriteTransaction`, so readers never see half an update. Changes are online
  only (`saveProduct`, `deleteProduct`, `saveLocation`, `saveChore`, ...: one `saveObject` per
  type posts or puts, sends changed userfields, then stores the object as the server returns it).
  `refresh()` downloads all master data at once; users need a permission of their own, a 403
  keeps the stored ones instead of failing the refresh.
- Downloads skip what did not change (`ServerChanges`, one instance from `AppGraph` for all
  repositories): Grocy moves `/system/db-changed-time` with every change of its database (not
  with the use of an API key or session). Each refresh asks for it first (downloads that start
  together, like the calendar's parts, share one request) and stores it with the day and the
  schema version per download and its arguments (`downloaded_state <key>` in `server_values`).
  Only the first refresh of a screen (`RefreshController`, `ServerChanges.SkipUnchanged`) skips
  when nothing changed, so its indicator shows just `MINIMUM_LOADING_DURATION`; pulling to
  refresh, retries, saving and the background work always download. Another day downloads again
  (due dates, the calendar), queued offline changes are sent first and so change the time, a
  server that refuses the request is downloaded as before. The master data download also runs
  once per app start, for what Grocy keeps outside its database (config.php, its version).
- `AuthRepository` clears the database before a login and on logout (`clearLocalData`), so no
  screen shows the data of another server. The database file is excluded from backups.
- Server configuration and user settings live as JSON in `server_values`; only the known feature
  flags are kept (`ServerConfig`), the rest of `/system/config` (e.g. webhooks) never is stored.
- What only the server computes (product overviews: averages, spoil rate, price history) is
  stored as the last downloaded JSON per object (`product_overviews`, version 3), never derived
  from the other tables; a refresh deletes the ones of removed products.
- Room 3.0.x via the `grocy.room` convention plugin (KSP per target, schemas exported to
  `core/database/schemas`). Every schema change needs a new version and a migration; check it
  against the exported schema.
- Grocy sends numbers as numbers or strings depending on version: DTOs use `FlexInt`,
  `FlexDouble`, `FlexBoolean`, `FlexString`. Writes send JSON with exactly `application/json`
  (Grocy compares the header as string and rejects a charset) and get `GrocyApiException.
  HttpError.serverMessage` from Grocy's `error_message`. Browsers can write too: the preflight
  carries the API key in the query and Grocy answers it.
