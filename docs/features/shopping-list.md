# Shopping list

Grocy's shopping list, including offline check offs. Moved from CLAUDE.md.

Shopping list (`feature:shoppinglist`, `ShoppingListRepository` of `core:data`):
- `ShoppingListRoute(listId)` is the list pane of a list-detail scene of its own (scene key
  "shoppinglist"), the item form `ShoppingListItemRoute(id, listId, productId)` and the list form
  `ShoppingListFormRoute(id)` its details (`DetailRoute`s; the start screen's quick add in narrow
  windows opens the form alone, beside the start screen once the window grows). A new item without
  preset product starts with the product field or its scanner as last used, an edited item or a
  preset product with the amount (`ScannerFieldState`, `docs/focus.md`); both forms close after
  creating (`ObjectFormViewModel.closesWhenCreated`), a new item without list goes to Grocy's first
  list by name, a list created in its form becomes the shown one
  (`ShoppingListRepository.selectedListId`, kept for the process). The item form is titled "New
  item" / "Item" like every form (`master-data.md`).
- The app bar's title is always "Shopping list" with the total value as subtitle; the floating
  toolbar starts with the shopping mode (`storefront`), then the stock, notes and search actions
  and "Add item" as FAB.
- Rows: a checkbox checks off (in `LeadingTrailingContentWrapper`, so it keeps its distance from the
  top edge of items aligned to the top; done items struck through), a tap opens the item form, swipe
  towards the end checks off, towards the start "Add this item to stock"; the menu has Product
  overview, done/edit, add to stock and delete (no question, like Grocy). A long press by touch or
  stylus drags the row as text ("1.5 Packs Milk – Low fat", `dragText`) into another app or a
  field (Android). The amount chip is blue
  below the min. stock amount. Chips: the list ("Name (count)", with several lists), status with
  counts, the sort (`SortChip`: the name or a shown column, the userfield columns included, like a
  click on Grocy's column headers; within the groups, rows without a value last in both directions,
  Grocy's name order for the rest; the name again while the column is hidden), group by (none,
  product group, default store) and the shown fields (amount, product group, last price per unit and
  total, default store, barcodes, the userfields Grocy shows as columns, the product's picture,
  which Grocy shows only in its stock overview, so off by default), kept in `SettingsStore`
  (`ShoppingListOptions`, `ShoppingListOptionsRepository`; the status only for the process,
  `ShoppingListOptionsRepository.status`, shared with the shopping mode). The total value counts
  only the shown list; "Ungrouped" and "Not set" groups come last. `shoppingListState` builds the
  state of both screens.
- The picture (`ProductThumbnailButton`, `ShoppingListPictures`) stands at the end of a row, in the
  list before the menu; a tap on it opens the `PictureViewerDialog`, in the shopping mode too, where
  a tap on the rest of the row checks off. The open picture belongs to the screen
  (`ShownPicture`), so it stays when someone else checks the item off. While the field is shown,
  refreshing stores the list pictures of all products for stores without network.
- The overflow menu has "Open in new window" where the device has windows
  (`docs/features/deep-links.md`), Grocy's list actions (new, edit, copy, delete list, notes edited
  as plain text in a dialog; copy is Grocy's `POST stock/shoppinglist/copy`, which copies name
  as "Copy of …", description and items and opens the copy; offered from
  `GrocyVersions.SHOPPING_LIST_COPY`, Grocy 4.8), clear list (asks) and clear done items, the
  stock actions (add products below min. stock amount, overdue/expired ones, "Add all list items to stock") and Print.
- Print opens Grocy's print options (show header, group by product group, layout type table or
  list), saved as Grocy's user settings `shopping_list_print_show_header`,
  `shopping_list_print_group_by_product_group` and `shopping_list_print_layout_type`. "Print" builds
  the page of Grocy's print view (`shoppingListPrintBody`: header with the list's name and the time
  of printing, every item of the list whatever the filter, `allRows`, then the notes) for
  `rememberDocumentPrinter`; grouping applies to the table only, like Grocy. The table has Grocy's
  userfield columns after the amount: the item's, the product's and the product group's shown as
  table columns, files and pictures left out (`printColumns`, `ShoppingListRow.printedUserfields`).
  "Thermal printer" (only with `ServerConfig.thermalPrinter`) lets the server print.
- Left out on purpose: the month calendar of `shopping_list_show_calendar` (a plain date picker
  without data beside the table) and collapsing groups (only the shopping mode collapses them).
- "Add this item to stock" opens `PurchaseRoute(productId, amount, quId, shoppingListItemId)`
  as detail beside the list (`openDetail`, the list it was opened from; the list marks the
  item), whose booking removes the item
  (`ShoppingListRepository.deleteItem`). "Add all list items to stock" opens the first purchase
  with the other items' ids as `shoppingListQueue` (`PurchaseProgress`); like Grocy's dialog, a
  booked or skipped item (Grocy's "Skip", a button in the purchase's note) opens the next one
  in its place (`nextShoppingListPurchase`: items gone meanwhile or without product are passed
  over), leaving the purchase stops without asking, like closing Grocy's dialog.
- Checking off works offline (product requirement): `setDone` writes the local `done` and a
  queued entry (`pending_shopping_list_done`, the item id as key) in one transaction and sends
  it in the app scope; the replay PUTs only `{"done":0|1}`, drops the entry on a 4xx (the item is
  gone or refused, it is never recreated), keeps it on a 5xx or offline, and removes it only
  while its value is unchanged. Downloads put queued check offs on top of the server's state. The
  queue is sent on the next check off, on refresh, at app start (`AppGraph` init), whenever the
  device gets a network (`PlatformDependencies.networkAvailable`: Android's default network
  callback with `ACCESS_NETWORK_STATE`, the browser's `online` event) and, while an attempt
  failed (offline, 5xx), by itself after 15 s, doubled up to 5 min
  (`ShoppingListRepository.FIRST_RETRY_DELAY`, `firstRetryDelay = null` in tests that run until
  idle). `syncStates` tells per item whether its check off is being sent (`SENDING`) or its last
  attempt failed (`FAILED`, kept in memory, so after a restart it is sending until tried); the
  row shows it after the title with `SyncIndicator` (`core:design`, also used by tasks, chores,
  batteries and the meal plan), like the stock overview's cart (18.dp, 6.dp gap): `sync` in
  onSurfaceVariant only after 500 ms (an answer right away flashes nothing), `sync_problem` in
  `error` at once, both read as text. Sending goes through the shared `PendingSender`
  (`docs/architecture/database.md`); the page of pending changes counts a list's queued check
  offs together and can discard them, which brings back what the items were.
- Putting items on a list works offline too (product requirement): "Add to shopping list"
  (`addProduct`, also the watch's), a new item of the item form (`saveItem`) and the watch's
  spoken notes try the server first (`sendingWhileReachable`); offline or on a 5xx they are
  queued (`pending_shopping_list_additions`, `adds_product` for Grocy's add-product) and an item
  with a new negative id (below the lowest stored one) stands for each on its list at once, with
  its sync state like a check off. The replay sends them in their order before the check offs:
  the same adding as online, so the amount goes onto an item of the product others put on the list
  meanwhile, or a POST of the item; the item then stands under its real
  id until the download, so the notification of others' changes never counts it, a check off of
  it goes into the check off queue, its userfields follow when the server can. A 4xx drops it,
  a 5xx or offline keeps it. Until sent it can be checked off, edited (the queued entry changes;
  a changed product makes it a plain item) and deleted (just not added) offline, discarding the
  list's changes on the page of pending changes forgets it, "Clear list" and deleting the list
  take it along. Downloads keep the queued items after the server's. Grocy's add-product answers
  without the item, so `GrocyApi.addProductToShoppingList` asks for it afterwards; that question
  failing only leaves the id out, the product was added and must not be queued or sent again.
- The list's notes work offline too (`ShoppingListRepository.saveNotes`): stored at once with a
  queued entry (`pending_shopping_list_notes`, the list id as key), replayed like the check offs
  (PUT of only `description`, dropped on a 4xx, kept on a 5xx or offline, removed only while
  unchanged, the same retries); downloads and saved lists keep queued notes on top. The notes
  item shows `notesSyncStates` like a row its check off.
- Shopping mode (`ShoppingModeRoute`, `ShoppingModeScreen`, `ShoppingModeViewModel`), opened by the
  start screen's `storefront` button and the shopping list's toolbar: beside the list it was opened
  from (`master-data.md`) with a close button, "Shopping mode" as title without subtitle, no search
  or toolbar. Its overflow menu holds "Reload", then the checkable "Auto sync" and "Shopping mode
  settings" in one group. The shopping list's chips (list, status and table options are the same,
  not separate settings) and rows in large type (`LocalChipSize` large: title medium chips; titles
  in headline small, wrapping; group titles in title large emphasized), the total value below on the
  background in title large with prices. A tap anywhere on a row checks it off (no swiping, no
  menu), sent at once where possible; with the setting done items move into a group "Done" after all
  others, which exists only while an item is done (`buildShoppingList(doneGroup)`). Rows, group
  titles and the total are animated items (`insetItems(animate = true)`, Compose's `animateItem`:
  they move to their new place with its default spring). Each group title has the same space above
  and below and a narrow icon button with an arrow at its end (`ic_rounded_expand_more`, turned up
  while expanded; "Collapse"/"Expand") that collapses the group: its rows leave the list
  (`ShoppingModeViewModel.collapsedGroups`, kept until the shopping mode closes). A tap anywhere on
  the title works like the arrow and shows the arrow's ripple (`showPress`, delayed like a
  clickable's so scrolling shows none); screen readers and the keyboard reach the arrow alone. Like
  the help dialog's answers nothing is cut off: expanding makes room first and fades the rows in
  afterwards, collapsing fades them out first and moves the items below up afterwards
  (`ItemAnimation` of `insetItem(s)`, only while a toggle runs). Pull to refresh; with auto sync
  `syncWhileShown` downloads only the items (`ShoppingListRepository.refreshItemsOnly`, queued
  changes first) every interval while the screen is started, quietly offline, so several people can
  shop together. The screen stays on with the setting (`KeepScreenOn`). "Show on lock screen"
  (Android 8.1+, off by default, `ShoppingModeSettings.showWhenLocked`) sets `setShowWhenLocked`
  only while the shopping mode is shown (`ShowWhenLocked`, `core:ui`): the power button brings the
  list without unlocking, leaving it brings the lock screen back, so no other page is reachable
  locked.
- "Add to shopping list" and the item form share their fields (`ShoppingListItemInputs`,
  `ShoppingListItemFields`); `ShoppingListRepository.addProduct` keeps Grocy's merge of
  add-product, without its two flaws (`addToOpenItem`, first asks the server for the product's
  items on the list): add-product replaces the item's note, so the existing one is sent along with
  a new one below it; and it takes any item, also a done one, so with done items around the amount
  is put onto the open one directly, or a new item is created if all are done (check offs still
  queued here count).
- A new item of the item form asks when its product is open on the list already
  (`DuplicateListItemDialog`, `ShoppingListItemViewModel.duplicate`): "Add amount" goes through
  `addProduct`, "Add separately" creates the item, tapping outside goes back to the form. A wanted
  difference to Grocy's form, which just adds a second item.
- A scanned or typed code no product has asks Grocy's "Create or assign product"
  in the item form (`UnknownProductDialog`, like the stock bookings).
