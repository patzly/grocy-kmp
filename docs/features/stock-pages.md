# Stock pages

Grocy's stock entries, stock journal and journal summary (`stock/`, `journal/` of
`feature:stock`); they open the product overview (`product-overview.md`).

- Routes `StockEntriesRoute`, `StockJournalRoute`, `StockJournalSummaryRoute` of
  `feature:stock:api`, opened from the product form's toolbar, the product overview's
  buttons and the stock overview's toolbar (beside the list they were opened from, e.g. the
  start screen on top of the overview, see `stock-overview.md`). `StockRepository` (`core:data`) stores the entries (`stock_entries`, with the
  amounts) and the journal (`stock_log`, a download of a date range replaces the bookings of that range) for
  offline use; bookings (consume, consume as spoiled, open, edit, undo) are online only and
  download the entries again. Entries lead with the product like the journal, the amount
  below (`stockEntryTexts`; one product's page leads with the amount), and show Grocy's columns and due highlighting
  (`dueStatusOf`: overdue/expired by due type, due soon by `stock_due_soon_days`), price per
  price unit; the item has one button, "Consume", so phones keep room for the texts; "Mark as
  opened" and Grocy's other actions are in its menu, in Grocy's groups. Booking messages offer
  "Undo" in the snackbar. The journal filters by product, type, location, user and Grocy's
  date ranges (`journalSince`, SQLite month arithmetic), searches, undoes; the summary sums
  every booking not undone per product, type and user (Grocy's view is not exposed).
