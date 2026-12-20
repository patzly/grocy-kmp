# Stock pages

Grocy's stock entries, stock journal and journal summary (`stock/`, `journal/` of
`feature:stock`), opened from the product form, the product overview and the stock overview.

- Entries and journal are stored for offline use (a downloaded date range replaces that range);
  bookings on them (consume, spoiled, open, edit, undo) are online only.
- Entries show Grocy's columns and due highlighting; the row has one button, "Consume", so phones
  keep room for the texts; the rest is in its menu in Grocy's groups.
- The journal filters by product, type, location, user and Grocy's date ranges, searches and
  undoes. The summary sums every booking not undone per product, type and user, because Grocy's
  view is not exposed.
