# Stock overview and reports

`stockoverview/` and `reports/` of `feature:stock`.

## Stock overview

- Grocy's stock overview page: active products not hidden there that are in stock or below their
  min. stock amount (every active one with `stock_overview_show_all_out_of_stock_products`).
- Grocy computes the page in a view the API does not expose, so `refreshOverview` downloads its
  parts as the server computed them (`/stock`, `/stock/volatile`, last purchased, average price,
  locations, products on shopping lists). `buildStockOverview` only joins, filters, sorts and
  groups them like Grocy's template and JS. Unknown due dates sort as Grocy's 2888-12-31.
- Subtitle: Grocy's "%s Products, %s total value".
- Chips: status (the counts of Grocy's colored messages in its menu; "not fresh", "in stock" and
  "opened" are additions), location, product group, then Grocy's table options: sort, group by
  (groups without a value last as "Not set") and shown fields. The products' userfield columns are
  one field ("Userfields", a chip each) but each a sort and grouping of its own; files and
  pictures are left out. Value and energy are no groupings, like in Grocy. Hiding the sorted field
  falls back to Grocy's default sort.
- Rows: the name with Grocy's cart while on a shopping list, the shown fields as chips (amount blue
  below min. stock, the sum with sub products, the next due date relative and colored), the
  picture at the end. A tap opens the product overview.
- Grocy's row buttons are swipe actions: towards the end "Consume" (quick consume amount), towards
  the start "Mark as opened" in another color. Both are also accessibility actions and the first
  menu group with "Consume all" and "Consume as spoiled"; impossible actions are disabled like
  Grocy's buttons.
- Bookings are online only, carry "Undo" for the whole transaction and download the overview
  again. A failed download afterwards never reports the booking as failed, which would invite
  booking twice. Bookings elsewhere (the booking pages, stock entries, the assistant) download
  it too, since the server computes from the amounts which products are missing.
- Toolbar: journal, stock entries, reports, search, and the scan FAB as menu of the bookings in
  Grocy's order; each opens its page scanning.

## Location content sheet

Grocy's `/locationcontentsheet` without printing: a group per location, its active products with
amount and opened part, "Show only in stock products" on by default. Computed from the stored
stock entries, downloaded again on open.

## Spendings

- Grocy's `/stockreports/spendings`: grouped by product, product group or store, Grocy's date
  presets (this month by default) and a custom range, the product group filter while grouped by
  product.
- Grocy's API does not expose its price history, so the app rebuilds it from the stock journal
  like Grocy's migrations: purchases, inventory corrections and self-production with a price and
  amount, not undone, an edited entry once with its newest price and its original amount.
  Self-production costs nothing. Online only, every range is read anew.
- A doughnut of the totals (chart colors of `product-overview.md`, by size; past 8 rows the
  smallest share one gray "Other", so no color repeats), then Grocy's table, which is the chart's
  table view. A tap on a slice or row selects it; arrow keys walk the ring, Escape clears.
