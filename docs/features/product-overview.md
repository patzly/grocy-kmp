# Product overview

Grocy's product overview card (`core:productcard`), shown by the products, the stock pages and the
shopping list through `ProductOverviewHost`. Grocy computes none for disabled products.

- Buttons: Edit, Add to shopping list, and a menu with the stock pages, the four bookings, the
  grocycode download and its label print (only when the server runs the webhook).
- Every value of Grocy's card in its order, hidden by feature flag like Grocy's; the description
  below the name ("Show more"), the picture, the price history. Every opening downloads
  `/stock/products/{id}` and the price history, stored as JSON so the last overview shows offline.
- "Add to shopping list": Grocy's form with `updateexistingproduct`; the item's userfields are
  saved afterwards on the item, because Grocy forgets them.

## Price history chart

- One 2 dp line per store with points, Grocy's dotted trend, the y axis from zero, a legend from
  two series. Every series also has its own point shape, in the legend too.
- Chart colors (`rememberChartColors`, `core:design`): fixed hues in the order of a validated
  categorical palette, starting at the one closest to primary, harmonized with primary at least at
  the default theme's chroma. Their tones are graphic roles: the tone closest to the surface that
  keeps 3:1 (more with higher contrast), every other series 24 further away, so neighbours differ
  in lightness too. `ChartColorsTest` runs the palette validator over every style, contrast and
  scheme.
- More than eight stores share one "Other stores" series. Tap, drag, hover and arrow keys select a
  price; screen readers get all prices.

## Grocycodes

`grcy:p:<id>` (`:<stock_id>` for entries) as DataMatrix or, with Grocy's 1D setting, Code 128,
black on white, written by `core:scanner`. "Download" saves a PNG. "Print on label printer" calls
Grocy's `printlabel` only when the server runs the webhook; the app never stores webhook
addresses.
