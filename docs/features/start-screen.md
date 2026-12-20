# Start screen

What is built so far and how the start screen works. Moved from CLAUDE.md.

Current state: login (demo server, QR code of Grocy's API key page, manual Grocy URL + API key,
Home Assistant ingress on Android), the reusable barcode scanner (`core:scanner`), update checks
on every platform, the start screen (on Grocy's public demo first its warning as a group of its
own, `DemoServerWarning` of `core:design` like the server settings show it, a tap opens them
through the settings categories; just as a group of its own the warning that the chosen client
certificate is missing on this device, e.g. after moving to a new phone (`ClientCertificateCheck`
of `core:data`, checked again whenever the screen resumes, the same alias chosen anew stores no
change; `WarningItem`), a tap opens the server settings where it is chosen; the same way the
warning that the server's Grocy is older than the app supports, for logins from before a raised
minimum (`ServerState.outdatedGrocyVersion`); then sections grouped by
`StartGroup`: the stock overview (only
with the stock feature, `StartSection.isAvailable`) and the shopping list (also with the
shopping list feature) as one group, then the recipes (with the recipes feature, a group of
their own like Grocy's menu; how many and how many the stock covers, see `recipes.md`) and in
the same group the meal plan (with its feature too; what is planned for today, a screen of its
own, see `meal-plan.md`), then Grocy's chores overview (with the chores feature, a group of its
own, a list-detail scene of its own: how many, then Grocy's messages overdue, due today, due soon
and assigned to me; as its only action "Chore tracking", a wide filled icon button with a start
arrow, `ChoreTrackingButton`; from Material's expanded width on beside the overview, both opened
at once, narrower the tracking alone: `choreTrackingRoutes`; see `chores.md`) and in the same
group Grocy's tasks (with the tasks feature, a list-detail scene of its own: how many to do, then
Grocy's messages overdue, due today and due soon; as its only action "Create task", a wide filled
icon button with a plus, `TaskCreateButton`, opened like the chore tracking: `taskCreateRoutes`;
see `tasks.md`), Grocy's batteries overview (with the batteries feature, a list-detail scene of its
own: how many, then Grocy's messages overdue, due today and due soon; as its only action "Battery
tracking", a wide filled icon button with a good battery, `BatteryTrackingButton`, opened like
the chore tracking: `batteryTrackingRoutes`; see `batteries.md`) and Grocy's equipment (with the
equipment feature, a list-detail scene of its own: how many; see `equipment.md`) and Grocy's
calendar
(with the calendar feature: how many events today; beside the start screen when the user chose
its list last, else a screen of its own; see `calendar.md`), then
Master data, each telling about
its data as supporting text (`SupportingBulletList` of `core:design`, numbers of 0 left out;
`StartViewModel` downloads master data and stock overview when it opens): the products in stock
and, with prices, their value, then as list Grocy's messages above its stock overview (due
within the due soon days, overdue, expired, below min. stock amount with how many of them are
on shopping lists; `stockSummaryOf` of `core:model`, counted like Grocy's messages; below them
Grocy's Purchase, Consume, Transfer (with location tracking) and Inventory as a standard button
group of wide filled (primary) icon buttons, `StockActionButtons`, the last ones in the menu of a
filled overflow button when the item is too narrow;
they open beside the start screen like its sections, `StockAction.route`), the items still to buy
(with several lists
holding some, per list as "Name (count)"; below it a standard button group of two wide filled
(primary) icon buttons, `ShoppingListButtons`: Grocy's "Add item", a plain plus, opening
`ShoppingListItemRoute` for the list the shopping list shows or Grocy's default list
(`StartViewModel.quickAddListId`; from Material's expanded width on beside that shopping list,
both opened at once, narrower the form alone, beside the start screen once the window grows:
`shoppingListAddRoutes`), and the shopping mode (`storefront`, `ShoppingModeRoute`, beside the
start screen)), and the
objects of each master data category the server has in one line joined by commas
(`MasterDataCount`, `start_list_join`); centered at the bottom "Scan to consume" as an extended FAB
(`ScreenFab`, `scanToConsumeRoute`), which opens Consume with the camera in one tap like the old
app's, hiding while the list scrolls down (`floatingToolbarHides`), shown with the stock feature
unless turned off in the general settings (`BehaviorSettings.startScanButton`, on by default); the
settings open as their own scene from the app
menu like on every other screen, About only from here (Settings above About; beside the start
screen like its sections); from
Material's expanded width on a list-detail scene like the settings: `StartSection`, the
section's page (`StockOverviewRoute`, `MasterDataRoute`, both `DetailRoute`s) opens beside it,
`start_select_hint` until then; the shopping list and the recipes are list-detail scenes of
their own and open on their own (`StartSection.route` is no `DetailRoute`), and a category of the
master data still
opens its list as a scene of its own with its forms beside it, never in place of the master
data; back leaves the whole scene like every list-detail scene, from the start screen the app,
it never closes the page beside it first, on purpose), an About
screen, the Settings overview (`feature:settings`), the master data (`feature:masterdata`): the
overview of Grocy's master data categories, the list and form of every category (products with
their overview dialog, locations, stores, quantity units, product groups, chores, batteries,
task categories, userfields, userentities and their objects), with the product's barcodes, grocycode
and
conversion overrides, the default conversions of units, "Add to shopping list", the stock
settings ("Presets for new products"); Grocy's stock overview, stock pages of products (stock
entries, stock journal, journal summary) and stock bookings Purchase, Consume, Transfer and
Inventory (`feature:stock`, see `stock-bookings.md`) and Grocy's shopping list
(`feature:shoppinglist`, see `shopping-list.md`) and Grocy's recipes with their cards, forms and
meal plan dialog (`feature:recipes`, see `recipes.md`) and its meal plan with its sections
(`feature:recipes`, see `meal-plan.md`) and its chores (`feature:chores`, see `chores.md`) and its
tasks (`feature:tasks`, see `tasks.md`) and its batteries (`feature:batteries`, see
`batteries.md`) and its equipment (`feature:equipment`, see `equipment.md`).

The order and groups are the user's (General settings, "Start screen layout"): `StartLayout`
(`core:model`, stored as text by `StartLayoutRepository`) is a list of sections and dividers, a
divider
starts a new group. `StartLayoutDialog` edits a `StartLayoutDraft` in one `LazyColumn`, so a held
row
survives going from "On the start screen" to "Available"; the drag handle feeds `DragInteraction`s
into
Material's `SegmentedListItem`, which takes its dragged shape, color and elevation from them. The
first
available row is always a divider. A row held below the available heading already stands among those
rows at the finger (`dialogRowsOf`, `HeldInAvailable`), so it never leaves the screen, and is
removed
when released; a cancelled gesture restores the draft. What keeps a
drag reliable: `requestScrollToItem` before every change (the list otherwise follows its first row
by
key and pushes the held row out of composition), the held row is pinned, no second move before the
layout of the last one, and the list only scrolls towards where the row was carried, ramping up near
its edges (`edgeScrollSpeed`). Up, down and remove
are also in each row's menu and accessibility actions. Sections the server hides are not offered and
keep their place (`withHiddenFrom`). The user's entities stay right above the master data, at the
end
without them. A section a future version adds stays available until added.

The logo in the app bar (`SessionLogoButton`) turns into a 32.dp profile circle (a 150 ms crossfade,
no scaling) while pressed,
hovered and with its dialog open: the first letter of the username, one of three container colors
per account, outlined in `outline` (the circles in the dialog have none). A tap opens
`SessionsDialog` (`core:ui`) at once: who is logged in and the instance, Logout, the
other sessions most recently used first, a bin at every item. With a finger or stylus a swipe
down moves the circle away and brings the next one from above, like the account particle of Google's
apps; past half the way
it opens that session. Swipes go round in a fixed order (`nextSession`), the last use would only
ever
lead back. While one opens, the circle already shows it and the next swipe goes on from it; the last
choice wins (`SessionsViewModel.switchTo` gives a running switch up, a login it already started
still completes). The same dialog opens from "Saved sessions" of the login. See
`docs/architecture/storage-and-variants.md`.

A section whose data is not there yet (e.g. right after switching accounts) shows what it says when
empty (`placeholderOf`), so a text always stands between its title and buttons.

A section without data says so once `markEverythingDownloaded` recorded that the start screen's
download worked (`server_values`, gone with the data). Then every list it covers
(`emptyListItem(storedByStart = true)`) shows its empty text at once instead of a loading indicator.

The start screen's items use the segmented item's default text styles for title and supporting
text. Items with buttons below their text (`SectionButtons`) keep 16.dp between the visible
buttons and the item's bottom edge (`buttonsContentPadding`; Material's bottom padding is too
tight there): the room a standalone button keeps for its touch target counts towards it (0.dp
for button groups, whose items take no touch target room).
