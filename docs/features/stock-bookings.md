# Stock bookings

Grocy's Purchase, Consume, Transfer and Inventory pages. Moved from CLAUDE.md.

Stock bookings (`booking/` of `feature:stock`, routes `PurchaseRoute`, `ConsumeRoute`,
`TransferRoute`, `InventoryRoute` of `feature:stock:api`, `bookingRoute(BookingKind)` for one
of them, from the start screen's buttons and the product overview's menu):
- `BookingRoute`s are `StockPageRoute`s (`DetailRoute`s without a list of their own): from
  Material's expanded width on beside the list they were opened from (`master-data.md`), e.g.
  the start screen's buttons in place of the section shown there without back button, the
  shopping list's "Add this item to stock", or on top of the page they came from with one
  (`ScreenPane.Detail`).
- One `BookingViewModel(kind)` and `BookingScreen` for Grocy's four pages, every field of
  Grocy's form in its order as segmented groups (`BookingForm`), hidden by feature flag and
  user setting like Grocy; the booking is the FAB, "Mark as opened" of the consume page a
  toolbar button, then "Product overview" (disabled until a product is chosen) before "Scroll to
  top". The pure logic is tested: `bookableProducts` (purchase and inventory: active
  with own stock; consume: in stock, sub products included; transfer: own stock in stock),
  `matchCode` (barcode, grocycode `grcy:p:<id>[:<stock_id>]` of `ProductGrocycode`, a known
  name or barcode the page does not offer is Grocy's "not in stock" under the field, anything else
  (also a grocycode of a product not offered) asks Grocy's "Create or assign product", see
  `docs/features/master-data.md`), `pricePerStockUnit` (unit or total price, the tare weight left
  out), `purchaseDueDate` (the product's default only into an empty field, a freezer's over
  it), `amountLimits`/`validateBooking` (Grocy's number picker rules: smallest step, stock at
  the location or the chosen entry as maximum, parents without maximum, gross weight above
  container and stock, inventory not the current stock), `inventoryChange`,
  `consumeLocation`/`transferSource`.
- The due date can be scanned from the package (`DateTextItem(scanDueDate = true)`, see
  `docs/architecture/scanner.md`), like the due date of a stock entry's dialog.
- Prefills like Grocy's pages when a product is chosen: units of `productAmountUnits` (purchase
  unit, consume unit, stock unit for transfer, inventory and tare weight), default amounts of
  the user settings, store, location, due date, price from the last price, label type and
  price type of the product, a barcode's amount, unit, store, last price (as total) and note;
  the product's stock is loaded from the server (`StockRepository.productStockDetails`,
  `productLocationAmounts`, `productStockEntries`; online only, offline the product shows the
  offline message and nothing can be booked). Consume and transfer list only locations with
  stock, the product's default one marked like Grocy's "(Default location)", and its entries
  for "Use a specific stock item" (Grocy's text of an entry); a stock entry's grocycode chooses
  that entry with its whole amount.
- Bookings (`StockRepository.purchase/consume/open/transfer/inventory`, Grocy's endpoints,
  amounts and prices sent in the stock unit) show Grocy's message with "Undo" (undoes the
  transaction) and its warnings (due earlier than the stock, frozen, thawed, should not be
  frozen, moved on opening); after a purchase or consume a line below tells the product's stock
  amount, asked from the server once booked (`BookingEvent.Booked.stockAmount`, never added up
  here, someone else may have booked too; left out when that request fails); userfields of `stock` are saved under the transaction like
  Grocy's pages (the server moves them to the new entries), the used barcode gets the typed
  price as last price. The form resets like Grocy's page (each keeps what Grocy keeps).
- Focus and scanner (`BookingViewModel.scanner`, rules in `docs/focus.md`): each page opens with
  its scanner or the focus in the product field, as it was used last, or scanning this time only
  when opened from the stock overview's scan menu (`BookingRoute.opensScanner`,
  `ScannerFieldState(opensScanner)`); a chosen product moves on to
  the amount; `keyboardEndField` is the field whose keyboard action books; after a booking the
  page starts over at the top. A code typed into the field (or by a barcode reader, ending with
  Enter) works like a scanned one. A product the page does not offer (not in stock, inactive)
  says "This product is not in stock" below the field, also for its grocycode, where Grocy asks
  what the code is; the page downloads the data when it opens, so what was just bought elsewhere
  is offered.
- Grocy's scan mode (user settings `scan_mode_purchase_enabled`/`_consume_enabled`, a switch
  on the page): a scanned product is booked with one unit (a barcode's amount stays) once every
  field is filled, the scanner stays open; otherwise Grocy's message. Turning it on opens the
  scanner, remembered like opening it by hand.
- From a shopping list item (`PurchaseRoute(productId, amount, quId, shoppingListItemId)`) the
  purchase opens with the item's amount in its unit, books itself with
  `shopping_list_to_stock_workflow_auto_submit_when_prefilled` when complete, removes the item
  (`ShoppingListRepository.deleteItem`) and goes back, or for "Add all list items to stock" on
  to the next item of `shoppingListQueue` (`docs/features/shopping-list.md`). A note in
  `secondaryContainer` at the top (`BookingViewModel.shoppingListItem`) says what happens:
  Grocy's "Add this item to stock", or "Adding shopping list item %s of %s" for "Add all list
  items to stock" (`shoppingListPosition`, `shoppingListCount` of the route) with Grocy's "Skip"
  as button at its bottom end, and that booking removes the item.
- Grocy's "Create or assign product" (`BookingViewModel.unknownProduct`, rules in
  `docs/features/master-data.md`): consume and transfer only assign, like Grocy. A barcode added
  this way is saved with the booking. A purchase updates that barcode; only with "Use amount for
  barcode generation" (`barcodeUsesAmount`, on by default) it adds the amount and unit booked.
