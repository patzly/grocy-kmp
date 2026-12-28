# Stock bookings

Grocy's Purchase, Consume, Transfer and Inventory pages (`booking/` of `feature:stock`): one
`BookingViewModel(kind)` and `BookingScreen` with every field of Grocy's form in its order,
hidden by feature flag and user setting like Grocy.

- The booking is the FAB; "Mark as opened" of Consume is a toolbar button, then "Product
  overview".
- Pure and tested: which products a page offers (`bookableProducts`), code matching (barcodes,
  grocycodes `grcy:p:<id>[:<stock_id>]`), price per stock unit (tare weight left out), due dates
  (the product's default only into an empty field, a freezer's over it), Grocy's number picker
  limits.
- Choosing a product prefills like Grocy: units, default amounts, store, location, due date, last
  price, the barcode's amount, unit, store, price and note. Its stock comes from the server, so
  offline a product cannot be booked.
- Chips below the product field tell that stock on every page, like Grocy's product card beside
  its pages: the amount with the opened part, a parent's amount with sub products, and the next
  due date with the stock overview's colors, which Grocy's card leaves out (issue #33). Unlike
  the overview the date itself with how far it is, to find the package by its print. Chips, not
  the field's hint, so hints and errors never hide the stock.
- Bookings use Grocy's endpoints with amounts and prices in the stock unit and show Grocy's
  message with "Undo" and its warnings, closing after 10 s like Grocy's (issue #34). After a
  purchase or consume the stock amount is asked from the server, never added up here. Userfields
  of `stock` go with the transaction like Grocy's pages.
- The form resets like Grocy's page and starts over at the top (`docs/focus.md`).
- Grocy's scan mode books a scanned product with one unit once every field is filled and keeps the
  scanner open.
- From a shopping list item the purchase opens with its amount, books itself with Grocy's
  `shopping_list_to_stock_workflow_auto_submit_when_prefilled`, removes the item and goes back, or
  on to the next item for "Add all list items to stock" (with Grocy's "Skip"). It leaves at
  once and hands its message with "Undo" to the page that follows (`SnackbarHandover`), like
  Grocy shows it on the shopping list; waiting for its 10 s would hold up the next item.
- "Create or assign product": `master-data.md`. Consume and transfer only assign, like Grocy. A
  purchase updates the used barcode, and with "Use amount for barcode generation" also its amount
  and unit.
- The due date can be scanned from the package (`docs/architecture/scanner.md`).
