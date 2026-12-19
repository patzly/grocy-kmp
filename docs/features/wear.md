# Wear OS app

`apps:wear`: a start page with the areas of Grocy, the shopping list to check off and add to by
voice or keyboard, chores and batteries to track, tasks to complete, due products to consume or
open, today's and tomorrow's meal plan with its recipes and cooking steps, widgets and
complications. Screens, widgets, complications and `WearGraph` there; logic in `core:wear`, tested
in `allTests`.

Deliberately not on the watch: purchase, inventory, transfer, the scanner, master data and
forms, manuals, the calendar. Each screen is checked on a small (192 dp) and a large (227 dp)
round display, also with large text.

## Start

The splash screen follows Wear OS: the round launcher icon at 48 dp on black
(`Theme.Grocy.Wear.Starting`, `androidx.core:core-splashscreen`, so Wear OS 3 shows it too; the
nightly build its own icon, `src/nightly/res`), kept until the stored login is read
(`keepsSplash`), so neither a spinner nor the login page flashes up. The launcher names the
nightly build "Grocy Nightly" (`${appLabel}`) like the phone.

## Start page

- `WearHome` counts what each area has from the database, with the user's "due soon" days and
  the functions of the phone's start screen (`choresSummaryOf`, `tasksSummaryOf`,
  `batteriesSummaryOf`, `stockSummaryOf`), so watch, phone and notifications agree. Tracked
  offline counts as done (`currentNotQueued`). An area tells nothing until it has data or this
  process downloaded it, so an empty table never claims "Nothing due".
- Order of the phone's start screen: Stock (the due products, so the counts say what they are
  about), shopping list, meal plan, chores, tasks, batteries; areas the server turned off
  (`WearSection.isAvailable`) are left out. With only the shopping list left the app opens it
  directly, as before. The buttons stay tonal; only the urgent counts of the line below take
  their status color (`markedAreaStatusParts`, `statusLine`), the pending card's first line turns
  red once sending failed or something was discarded, like the phone's entry.
- Coming to the front downloads only what the counts need, each area on its own so one failing
  keeps the others: the shopping list with its names, configuration and user settings (always,
  it brings the configuration), `/chores`, the tasks, `/stock` alone
  (`StockRepository.refreshAmounts`), the meal plan, `/batteries`. The edge button reloads.
- Pending changes: `WearGraph` sends every queue at start and when a network comes, like the
  phone. While something waits, `WearPendingWorker` (WorkManager, unique `wear_pending`, network
  required, exponential backoff) sends it also after the app's process ended. While something
  waits or was discarded a card leads to `WearPendingScreen`, the phone's page on the watch
  (same `PendingRepository`): changes by area with their state, a tap asks whether to discard
  (`AlertDialog`), discarded executions with why, a tap hides them, the edge button sends
  everything.
- Navigation 3 with typed `@Serializable` routes (`WearRoutes.kt`) and Wear's
  `rememberSwipeDismissableSceneStrategy`; a logout from the phone leaves only the start page.
  The routes of items carry the list's name, so a detail page shows its title at once;
  until its data is there `DetailSkeleton` shows shimmering placeholders (Wear's
  `placeholderShimmer`) and its main edge button switched off, never a full screen spinner.
- `WearStatusColors` (in `GrocyWearTheme`): the phone's status colors, overdue/expired red, due
  today blue, due soon yellow, harmonized with the theme's primary in the tones of Material's dark
  roles (`statusColorOf` with MaterialKolor, like `core:design`); containers for rows, `color`
  for text on surfaces. Always together with a text.
- Lists without an edge button end with room for the last item to reach the middle of the round
  screen (`withCenteredEnd`), where it is whole and large instead of cut off by the curve.
- Details of a page (chores, batteries, tasks, products, meal plan entries) are one item of
  labels with their values (`Facts`), so scrolling does not squeeze each row on its own.
- Ambient mode only where the user looks at the watch with the wrist down: the shopping list and
  the cooking steps (`AmbientAware`, Wear Compose's `rememberAmbientModeManager`, only while they
  are shown, so every other page gives way to the watch face). Lowering the wrist keeps the app
  and shows white and grey text on black: the list's name and up to five items still to buy
  (`ambientItems`), or the step's number and text (`cookingAmbientStep`); where the display needs
  burn-in protection it moves by 4 dp every minute (`burnInOffset`). The page stays composed
  below, so raising the wrist brings back its scroll position and step. No `keepScreenOn`.

## Chores and batteries

- One pair of pages for both (`WearDueScreens.kt`, `WearDueKind` holds their texts and icons) on
  `WearDueSource`, which `WearChores` and `WearBatteries` implement over the repositories of
  `core:data`; the ViewModels are `WearDueListViewModel` and `WearDueDetailViewModel`.
- List (`wearDueList`): Grocy's groups Overdue, Due today, Due soon (the user's "due soon" days,
  `choreDueStatusOf`, which batteries share) in the status colors, sorted by the next time, then
  "Done" with what was tracked offline and waits (sync icon, "Done, being sent"). Not due yet and
  without a schedule only under "Show all", which says how many it hides; Grocy's "Assigned to
  me" while the server assigns chores. Opening it downloads the overview; the chores and users
  only once per process and again when the overview names an unknown one
  (`MasterDataRepository.refreshChoresAndUsers`), the batteries bring their names along.
  Offline with nothing stored it says it could not connect.
- Detail: next time, last tracked, last done by, assigned to, how often (the server's card,
  downloaded when it opens). The edge button is Grocy's main button: chores track the next
  schedule unless the user swapped Grocy's buttons (`choresOverviewSwapTrackingButtons`), then
  now; batteries track now. "Skip" for scheduled chores. Afterwards "Undo" takes back what was
  booked on the page until it is left, also while it is still queued. Every booking ends in a
  `SuccessConfirmationDialog` or `FailureConfirmationDialog`. While something tracked offline
  waits, tracking again is disabled: the next time is the server's to compute.
- Offline everything goes through the queue of the repositories, like on the phone.

## Tasks

- `WearTasks` over `TasksRepository`, `WearTasksViewModel` and `WearTaskViewModel`, the pages in
  `WearTasksScreens.kt`.
- List (`wearTasksState`): what is not done grouped like Grocy's tasks page (Overdue, Due today,
  Due soon by the user's days, `taskDueStatusOf`) in the status colors and sorted by due date;
  due later only under "Show all"; then those without a date. Each row is a
  `SplitCheckboxButton`: the check mark completes the task now, taking it away is Grocy's undo;
  the rest of the row opens the task. Due date and category below the name.
- What was checked off on the list stays at its end, crossed out, until the list is left
  (`WearTasks.doneHere`, cleared when the list opens; the detail page adds to it too). Offline
  the check stays with the sync icon until the server has it, like the shopping list.
- Detail: due date, category, the description as plain text (`htmlToPlainText`, now in
  `core:model` with the date texts); the edge button completes or undoes it.

## Stock (due products)

- `WearDueProducts` builds the list from Grocy's `/stock` (amounts with each product's next due
  date, `StockRepository.refreshAmounts`), the same the start page counts, with `dueProductsOf` of
  `core:model`: expired, overdue, due soon by `stockDueSoonDays`, only shown products with stock
  of their own, like Grocy's stock overview filters. A row: name, amount in the stock unit, due
  date relative, the default location with location tracking (`refreshLocations`, once per
  process); expired and overdue red, due soon yellow.
- Opening the list downloads the amounts; the products only when one is unknown. Offline the
  stored list stays.
- `WearProductScreen`: amount, opened amount, next due date and default location, then Grocy's
  quick buttons of the stock overview row with its rules (`canConsume`, `canOpen`,
  `canConsumeAll`: tare weight handling and "disable open" leave them out). The edge button
  consumes the quick consume amount, a `ButtonGroup` opens (quick open amount) or consumes it as
  spoiled (on watches narrower than 200 dp or with text above 115 % one below the other with
  labels of two lines, `quickButtonsSideBySide`), "Consume all" asks first in an
  `AlertDialog`. Amounts are named in the consume unit, booked in the stock unit.
- Online only; afterwards only the amounts are downloaded again (`amountsOnly`), a product
  consumed completely leaves the list. "Undo" takes back the last booking of the page through its
  transaction until the page is left. Success and failure (offline, rejected) confirm like the
  chores.

## Meal plan

- `WearMealPlan` builds today and tomorrow from the stored meal plan like the phone's week: the
  entries in the order of their sections (`ListSubHeader` with Grocy's time), then as planned;
  entries of deleted recipes or products are left out. Each a `TitleCard`: a recipe with its
  servings and, with the stock feature, whether the stock covers it (the fulfillment of Grocy's
  shadow recipe at the planned servings), a product with its amount, a note; done ones faded
  with a check mark, the sync icon while waiting to be sent.
- Opening it sends what is queued and downloads the meal plan and the recipes with what Grocy
  computed for them (`RecipesRepository.refresh`), the products when one planned is unknown.
- `WearMealEntryScreen`: the edge button marks the entry done or undone, offline too through
  the queue of `MealPlanRepository`. A recipe shows its servings, its status, "Cook", the
  ingredients at the planned servings in their unit (Grocy resolves them at the desired
  servings, the watch scales them; not covered by the stock in the error color, checked like
  Grocy: any amount with "only check if any amount is in stock", else all of it) and Grocy's
  "Consume all ingredients needed by this recipe" after asking, online only (`consumeRecipe`
  with the shadow recipe, which marks the entry done).
- `WearCookingScreen`: `cookingSteps` splits the preparation (HTML) into steps: every list item
  (nested ones too), paragraph and heading; plain text at its blank lines. One page per step in
  large type, `HorizontalPagerScaffold` with its page indicator. Recipes without preparation have
  no "Cook".

## Login

- Zero click: `PlayApplication` keeps the phone's login in a data item of the Wearable Data Layer
  (`PhoneConnectionPublisher`, path `/grocy/connection`), urgent, removed on logout. Phone and watch
  share application ID and signature, which is what lets the watch read it. The watch takes it
  from `PhoneConnectionService`, also while closed, and at start (`DataLayerPhoneLink`).
- A watch that finds nothing sends `/grocy/request-connection`, whose `WatchRequestService` only
  has to start the phone's process, which publishes at every start.
- `WearConnectionSync`: another server clears the watch's data, the same one keeps it. Logging out
  on the phone logs out the watch only if its login came from there (`PhoneLoginMarker`). Unreadable
  data, addresses `ServerUrl.normalize` would change and headers or proxy cookies that could not be
  sent (`RequestHeaders.areValid`) are ignored. A browser login renewed on the phone arrives the
  same way and only replaces the cookies (`AuthRepository.renewProxyLogin`), so the watch keeps
  its data and the check offs waiting to be sent; the watch itself has no browser to log in to a
  proxy.
- Fallback for the FOSS app and phones without Play Services: "Enter server" opens the system's
  text input for address and API key (`RemoteInput`), which on a watch offers the keyboard of the
  paired phone. Verified with `AuthRepository.verify` before it is stored. Home Assistant only
  arrives from the phone. "Demo server" needs no typing.
- Stored with the same `AndroidCredentialStore` as the phone; the app has no backups.
- Certificates: with the login the phone publishes the self-signed certificates the user trusted
  for that server (`WEAR_CERTIFICATES_KEY`, `trustedFor`), so nothing is asked on the watch and a
  renewed one follows by itself; the watch keeps only those of its login's server and forgets them
  with the phone's logout. A login entered on the watch asks like the phone's
  (`WearCertificatePrompt`, the fingerprint is what counts). Client certificates are not possible:
  Android never hands out the private key of the phone's `KeyChain`, and a watch has no way to
  install or pick one, so such a server cannot be reached from the watch.
- Post-quantum encryption follows the phone's setting (`WEAR_POST_QUANTUM_KEY`), off again with
  its logout; a watch whose Android does not know it ignores it.

## List

- `WearShoppingList` (app and widget) builds what `WearViewModel` shows: Grocy's first list or the
  chosen one (kept across processes in `WearGraph`), like the phone's shopping mode with group
  titles (`ListSubHeader`), done items in a last group and amounts in the item's unit. Several
  lists make the title a button to choose (`ListChoiceScreen`).
- Options: the button at the end of the list opens `WearOptionsScreen`, a scrolling list
  because Wear OS has no menus: reload and what is on or off (auto sync, done items last) right
  there, settings with several values (sync interval, group by, status) as buttons showing their
  value, each with a screen of its own under the same title. A choice takes effect at once and
  stays on its screen, the user swipes back. Stored on the watch with the phone's
  `ShoppingListOptions` and `ShoppingModeSettings` and their defaults. Left out: the shown fields
  (one line of details fits), keeping the screen on (battery), the status below min. stock amount
  (would need the whole stock).
- Adding: the list's edge button (microphone) opens the system's text input
  (`rememberRemoteInput`: voice, keyboard, handwriting or the phone's keyboard). `WearShoppingAdd`
  reads a leading whole number as the amount ("2 milk", "2x milk", 1 to 99, else 1) and suggests
  at most 5 active products, ignoring case and accents: exact names, then a word starting with
  it, then containing it, then names said within it ("fresh milk"). `WearAddScreen` shows them as
  `RadioButton`s with their stock, last "Add as note" with the whole text; one exact match or no
  match at all chooses itself, so the edge button "Add" is all it takes. The amount (only for
  products) is in the product's purchase unit on its own page, a `Stepper` that the crown and
  bezel also turn (`rotarySteps`); its minus and plus are "Decrease" and "Increase" for TalkBack,
  a long unit wraps. What was said, the amount and the choice are kept in the `SavedStateHandle`
  of `WearAddViewModel` (`add_text`, `add_amount`, `add_choice`), so both pages show them again
  after the system ended the process; the manual login keeps only its address, never the API
  key. A product goes through Grocy's "Add to shopping list"
  (amount converted to the stock unit, which adds to an item of it on the list), a note as a new
  item of the shown list. Offline both are queued like on the phone and the row shows the `sync`
  icon until sent. Success confirms and returns to the list; a rejected request shows a failure
  confirmation and stays. Names come from the list's master data download, nothing more.
- Offline first with the phone's `ShoppingListRepository`: a check off is stored and queued,
  replayed per item; a row shows the `sync` or `sync_problem` icon until the server has it.
- Coming to the front downloads the list, auto sync (on by default, every 10 s) the items while
  the app is visible (`syncWhileShown`). Master data never as a whole: what names, groups and
  counts items (`refreshShoppingListNames`) once per process and when an item names something
  missing.
- Compose for Wear OS Material 3: `AppScaffold`, Navigation 3, `ScreenScaffold` with
  `EdgeButton`, `TransformingLazyColumn`, `CheckboxButton`; rotary input comes with the list.
- `GrocyWearTheme`: the watch face's colors where the system offers them (`dynamicColorScheme`,
  API 35 and newer with the setting on), otherwise `WearPalette`, the phone's green in Wear's tones
  on black. Google Sans Flex from `core:resources` in every style (`withFontFamily`):
  Material's `Typography(fontFamily)` skips the styles that name the system's Roboto Flex, which
  is all of them.

## Widgets

Wear Widgets (Glance Wear with Remote Compose, `androidx.glance.wear`, alphas like the design
stack). One service per widget (`GlanceWearWidgetService`, `@AssociateWithGlanceWearWidget`,
`ShoppingListWidgetService`, `DueTodayWidgetService`, ...) also answers the older full screen
binding, so watches without widget cards (Wear OS 4 to 6, Wear OS 7 without partial height like the
Pixel Watch) show the widget full screen; Wear OS 3 shows nothing (renderer 1.6.1 needed). The
manifest therefore keeps the system's `BIND_TILE_PROVIDER` names. Each widget has its own class:
the system finds a widget's service by its class name.

`widgetLayoutOf` turns the container into a `WidgetLayout`: `SMALL` (a short card, icon, name and
counts, no items), `LARGE` (name with icon, counts, the items that fit, one at 104 dp and two at 136
dp) and `FULL_SCREEN` (the full screen container, the system shows the name above it, so only counts
and up to three items). The background of a card is `surfaceContainerLow` of
`dynamicRemoteColorScheme` with `GrocyColorScheme` as fallback, full screen it is black like every
Wear OS screen (`widgetBackgroundIsBlack`); text asks the system font for full roundness
(`RoundedText`), widgets cannot load fonts. A tap of the card opens the area, of an item its page
with the area below it (`openIntent`: a `PendingIntent` per target, told apart by
`Intent.setIdentifier`, extras `EXTRA_SECTION`/`EXTRA_ID`; `MainActivity` is `singleTask` and
passes them to `WearApp`, `WearWidgetTarget.routes`). Widgets cannot draw an edge button.

`ShoppingListWidget`: the cart in a ring of what is done, how many items are left, the list name
and, outside the small card, the next items. `AreaWidget` (Chores & tasks, overdue or due today
together, `WearAreaWidget.DUE_TODAY`; Chores, Tasks, Batteries, Stock, Meal plan): `WearAreaWidgets`
builds them in `core:wear` from the start page's counts and the areas' own lists
(`wearWidgetState`), the items in the order of the areas' pages, overdue and expired ones in the
error colors. Logged out they ask for the phone, cards and full screen with a "Login" button that
opens the app's login (`showsLoginButton`, `openAppIntent`); an area the server switched off says
so. Each
answers from the database, then `refreshForWidget` / `WearAreaWidgets.refresh` downloads at most
once a minute (the meal plan not the recipes); `WearGraph` pushes an update (`triggerUpdateAll`,
failures only logged) whenever a widget's state changes. The start page and the widgets share their
counting texts (`areaStatusParts`). The card of Chores & tasks opens the chores, or the tasks when
the server has no chores; items of an area switched off since stay out.

Providers in `res/xml/widget_*.xml` (both sizes, the preferred one per widget). The pickers'
previews `drawable-nodpi/widget_*_{small,large}_preview.png` follow Google's rectangular preview
sizes (192 × 60 and 168 × 112 dp content) and are rendered from HTML with headless Chromium. The
full screen picker (`androidx.wear.tiles.PREVIEW`) shows `widget_*_tile_preview.png` instead:
400 × 400 px on black like the `FULL_SCREEN` layout (counts and up to three items, no name),
English only like the other previews (`TilePreviewTest` checks size and black corners). Update
them when the layout changes.

## Complications

Three numbers for watch faces (`AreaComplicationService` on
`SuspendingComplicationDataSourceService`, one subclass each): Shopping list (items left; also
`RANGED_VALUE` with the ring of what is done), Chores & tasks (overdue or due today, like its
widget) and Stock (expired, overdue and due soon products). Each is `SHORT_TEXT` with the area's
icon as `MONOCHROMATIC_IMAGE`, a tap opens the area. The `ic_widget_*` icons are white: the picker
and many watch faces draw them untinted, widgets tint them themselves. `WearComplications` in
`core:wear` counts them from the start page's states (`wearComplicationState`); a dash while nothing
was downloaded, logged out or switched off. The screen reader hears the name and the start page's
sentences (`complicationTexts`). Like the widgets they answer from the database and download with
the widgets' limit of once a minute; `WearGraph` asks for an update whenever a number changes
(`ComplicationDataSourceUpdateRequester`), watch faces themselves only every 30 minutes, for changes
made elsewhere. The names in the watch face's list are the widgets'.

## Open

- Large installations: the watch downloads all products with the shopping list's names (adding
  suggests from them). If that is too much for a watch's memory, download only names and IDs.
- Number words ("two milk") are not read as an amount; voice input mostly gives digits.
