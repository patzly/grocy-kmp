# Wear OS app

`apps:wear`: screens, widgets, complications and `WearGraph`; the logic is in `core:wear`, tested
in `allTests`. It covers what is quick on the wrist: the shopping list (check off, add by voice),
chores, tasks, due products, today's and tomorrow's meal plan with its recipes, batteries, widgets
and complications. Not on the watch: purchase, inventory, transfer, the scanner, master data and
forms, manuals, the calendar. Check every screen on a small (192 dp) and a large (227 dp) round
display, also with large text.

## Common rules

- Compose for Wear OS Material 3 (`AppScaffold`, `ScreenScaffold` with `EdgeButton`,
  `TransformingLazyColumn`), Navigation 3 with Wear's swipe to dismiss.
- The splash shows until the stored login is read, so neither a spinner nor the login flashes up.
- Counts use the phone's functions (`choresSummaryOf`, ...), so watch, phone and notifications
  agree. An area tells nothing until it has data, so an empty table never claims "Nothing due".
- Detail pages show the title at once and shimmering placeholders until their data is there, never
  a full screen spinner.
- Status colors are the phone's, harmonized in Material's dark tones, always with a text.
- Lists without an edge button leave room for the last item to reach the middle of the round
  screen.
- Ambient mode only on the shopping list and the cooking steps, where the wrist is down: white text
  on black, moving for burn-in protection. No `keepScreenOn`.
- `GrocyWearTheme`: the watch face's colors where offered (API 35+), else the phone's green. Google
  Sans Flex in every style: Material's `Typography(fontFamily)` skips the styles naming Roboto
  Flex, which is all of them.
- Offline through the phone's repositories and queues. `WearPendingWorker` sends what waits also
  after the process ended; a card leads to the page of pending changes.

## Areas

- Start page: the areas in the order of the phone's start screen, without those the server turned
  off. With only the shopping list it opens the list directly. Coming to the front downloads only
  what the counts need, each area on its own.
- Chores and batteries share their pages (`WearDueKind`): Grocy's groups Overdue, Due today, Due
  soon, then what was tracked offline. The edge button is Grocy's main button; "Undo" until the page
  is left. While an offline tracking waits, tracking again is disabled: the next time is the
  server's to compute.
- Tasks: a check mark completes, taking it away undoes; checked tasks stay crossed out until the
  list is left.
- Due products: Grocy's quick consume and open buttons with their rules; "Consume all" asks first.
  Online only.
- Meal plan: today and tomorrow by section. A recipe shows its ingredients at the planned
  servings and "Cook": the preparation split into steps, one page each. Marking done works offline.

## Shopping list

- Grocy's first or the chosen list, grouped like the shopping mode, done items last. Options in a
  scrolling list (Wear OS has no menus); a choice applies at once.
- Adding: the edge button opens the system's text input (voice, keyboard, the phone's keyboard). A
  leading number is the amount ("2 milk"). Up to five matching products are suggested, last "Add as
  note"; one exact match or none chooses itself, so "Add" is all it takes. What was said survives
  the process ending; the manual login keeps only its address, never the key.
- Auto sync every 10 s while visible. Master data never as a whole: only what names the items.

## Login

- Zero click: the Play phone app keeps its login in a Wearable Data Layer item (removed on logout),
  readable because phone and watch share application id and signature. A watch that finds nothing
  asks the phone to publish.
- Another server clears the watch's data. Logging out on the phone logs out the watch only if its
  login came from there. Invalid data is ignored. A renewed browser login replaces only the
  cookies; the watch has no browser of its own.
- Fallback for the FOSS app and phones without Play services: the system's text input, which offers
  the paired phone's keyboard, verified before it is stored. "Demo server" needs no typing.
- Trusted certificates and the post-quantum setting come with the login. Client certificates are
  impossible: Android never hands out the phone's private key, and a watch cannot install one.

## Widgets and complications

- Wear Widgets (Glance Wear with Remote Compose, alphas like the design stack). Each service also
  answers the older full screen binding, so watches without widget cards show them full screen
  (Wear OS 3 shows nothing). Each widget has its own class: the system finds its service by name.
- Layouts small, large and full screen; a tap opens the area or an item's page. Logged out they
  offer the login. They answer from the database and download at most once a minute.
- Picker previews are PNGs rendered from HTML with headless Chromium (English only); update them
  when a layout changes (`TilePreviewTest`).
- Complications: shopping list (items left, also as ring), chores and tasks, stock. White icons,
  because many watch faces draw them untinted.

## Open

- Large installations: the watch downloads all products for the suggestions; if that is too much
  for a watch, download only names and ids.
- Number words ("two milk") are not read as amounts.
