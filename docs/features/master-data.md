# Master data, list-detail scenes and shared list parts

`feature:masterdata` after Grocy's "Manage master data". Its building blocks (fields, userfields,
`ObjectFormViewModel`/`ObjectFormScreen`, object actions, filter chips, list parts) live in
`core:forms` and are shared with the other features.

## Overview

The categories of Grocy's menu in its order, in three groups, without those whose feature flag is
off (read from the eager server configuration, so they show in the first frame). Each shows its
number of objects once known.

## List-detail scenes

- Lists and their forms are list-detail scenes (Material's `ListDetailSceneStrategy` in
  `GrocyNavDisplay`): from the expanded width (840 dp) the form opens beside its list; before a
  choice `DetailPlaceholder` fills the detail pane. Narrower windows show one after the other.
- Panes: a `surfaceContainerHighest` background with 16 dp margins, a small bar per pane and a
  rounded `surfaceContainer` surface below, so content looks the same in every window size.
  Material's drag handle between them snaps to 1/3, 1/2, 2/3 and the edges, which fold a pane
  away; the width is kept for every scene and the next start. Panes cannot be swapped and toolbars
  cannot be moved, by decision of the project owner.
- Book posture shows one pane on each half of the fold without the handle, from the medium width.
- Each pane is one focus group (F6). The scene never moves the focus into a pane by itself:
  browsers would show the first item focused after a reload.
- Beside its list a form has no back button (the list's leaves both), unless opened from another
  detail, which its back button returns to.
- One rule places every screen (`scenePlacements`): a list starts its scene, its details stay in
  it, every other screen opens as detail in the scene it was opened from, in place of the detail
  shown there, and back returns to that detail. So pages without a list (About, stock pages, the
  shopping mode) never open alone while a list is open. Screens of their own (`ownScreenMetadata`:
  meal plan, recipe preparation, calendar views, equipment fullscreen) end the scene.
- A detail opened from a detail takes its place, and back returns to it
  (`NestedDetailSceneStrategy`; Material's scene would leave the list).
- A form with unsaved changes asks (`UnsavedChangesDialog`) also when another item of the list is
  chosen or the list is left (`rememberLeaveGuard`); the target survives rotation.
- Beside a form, list items are single choice items marking the shown object (`ListDetailItem`),
  otherwise plain clickable items.

## Lists

- The categories but products share one list (`objects/`): `ObjectListKind` describes each like
  its Grocy table (columns in Grocy's order to sort by, the first as default, "Show disabled"
  where objects can be disabled). `buildObjectList` filters, sorts (empty values last, ties by
  name) and searches every column.
- Userfields filter by entity (Grocy's entity list); every "Configure userfields" opens them.
- Filter chips (`FilterChipRow`, `DropdownFilterChip`, `ShowDisabledChip`, `SortChip`) and
  `ClearFilterButton` lie directly on the background, centered while they fit, else scrolling
  sideways to the screen's edges. Chips keep Material's expressive tonal colors and have no
  elevation in any state, like the guidelines show them (Compose's default raises a selected
  chip on hover, which the web draws as a dark frame).
  "Clear filter" is an action: Material's outlined button in extra small, unchanged with its
  round shape (small beside the shopping mode's large chips). The square shape the expressive
  migration suggests for buttons replacing assist chips made it pass for one of the chips.
- "Ungrouped" for products without a product group is offered like on Grocy's spendings report.
- The search is an item of its own below the chips; back closes it first.
- Searches that find barcodes (stock overview, shopping list, products) have a camera button
  (`searchItem(scannable)`, issue 23): a scanned code becomes the search and the camera closes,
  so the list shows the product without a booking. A hardware scanner's codes go there while the
  search is open; back closes the camera first.
- Pull to refresh on the start screen, master data and products, with "Reload" in the menu for
  keyboards and screen readers. With a mouse, pulling is off (a wheel only showed the indicator)
  and "Reload" is a button of the bar.
- List pictures are stored for offline use; Grocy gives every new picture a new name, so they
  never get outdated.

## Menus and actions

- Every list item has the narrow three dots menu, also as context menu. Actions follow Grocy's
  buttons (`ObjectActionsViewModel`): delete with Grocy's question, products copied
  (`stock/products/{id}/copy`, older servers say it needs Grocy 4.7.1) and merged, chores
  merged, chores and batteries copied. Grocy has no copy endpoint for those: the form opens
  filled in from the original (`copyOf`), unsaved until saved, without files and pictures.
- A deleted or merged away object closes its form.
- Every screen but About and the settings has the app menu: Settings, Help, Send feedback.

## Forms

- `ObjectFormViewModel` and `ObjectFormScreen`: loading, refresh for unknown ids, validation,
  unsaved changes, userfields, the save FAB. Fields and rules follow Grocy's forms, each with a
  pure `XxxValues.validate`.
- Saved objects close the form like in Grocy (`closesWhenCreated`). Only a new quantity unit
  becomes its edit form, for Grocy's "Save & continue to add conversions"; a created product and
  recipe too, so their related objects can be added.
- While saving, the save FAB shows a loading indicator: a save is up to four requests (object,
  userfields, chore assignment, reading it back), the independent ones sent at once.
- Titles name the kind ("New chore", "Chore"), not Grocy's "Create chore", which the bar cut off.
- Quantity units: plural forms only for languages with more than two, and only then "Test plural
  forms", which tests the typed forms without saving first. Units are named like Grocy's `__n`
  (`QuantityUnit.nameFor`).
- Chores: Grocy's first period and assignment type, hidden period fields set like Grocy's JS;
  saving lets Grocy calculate the next assignment, alongside the userfields.
- Number fields are Grocy's number pickers (`NumberStepperActions` in the field, and the arrow
  keys), stepping within Grocy's range and keeping the typed decimals.
- Date fields use Material's date picker, then its vibrant time picker for datetimes, which
  opens with the dial or the text input as the user switched any time picker of the app last
  (`LocalTimeInput`, stored in the behavior settings). `PickerHaptics` adds the vibration
  Material's pickers lack. The product's due days fields also take a date (the
  days until it) and the default due days scan the printed date.
- Related objects (barcodes, conversions, ingredients) are Grocy's popup forms as `FormDialog`s,
  online only.
- Userfields are edited by type, only changed ones are sent. Files and images are uploaded before
  the save under a random name with Grocy's value format and the replaced file deleted after it,
  so no value refers to a missing file. Queued offline forms keep them read only.

## Products

- The product list: picture at the end of an item, chips for product group, status, "Show
  disabled", sort (also by userfield columns) and "Clear filter". "In stock" means
  `amount_aggregated > 0` of an active product, like Grocy.
- The product form has every field of Grocy's form in its order, hidden by feature. Hidden fields
  keep their values, an unchanged description keeps its HTML, the other units follow the stock
  unit. After the userfields comes Grocy's right column: barcodes, grocycode, conversion overrides
  ("Show resolved conversions") and the picture.
- Pictures (`PictureDialog`, shared with recipes): chosen, taken, pasted or dropped, turned upright,
  scaled to at most 2048 px and encoded again, so a photo is no huge upload and its location never
  reaches the server.
- The parent product can be scanned.

## Unknown products ("Create or assign product")

Grocy's product picker asks what to do with text or a code that names no product
(`UnknownProductDialog`): on Enter, the keyboard action, a scan, and when the text leaves the
field, unless a suggestion contains the text, so a new name never silently becomes a similar
product.

P is "Add as new product", B "Add as barcode", A both ("... and prefill barcode"). O, "Add as
copy of a product and prefill barcode", is the app's own: wherever Grocy offers A.

| Form | Answers |
| --- | --- |
| Purchase, inventory, shopping list item | P, B, A, O, external lookup (E), scan again (C) |
| Consume, transfer | B, scan again |
| Recipe ingredient | P, B, A, O, scan again |
| Meal plan product | B, scan again (Grocy's B does nothing there; the app saves it) |
| Product form's parent | none |

- A product the picker does not offer (inactive, not in stock) does not ask: Grocy's "This product
  is not in stock" shows below the field.
- "Add as new product" opens the product form and returns with the new product chosen, like
  Grocy's `returnto`. "Add as barcode" saves the code with the next chosen product.
- "Add as copy of a product" asks for the product in the same dialog, then opens the product form
  with its values (`copyOf`), an empty name and the code as barcode, so a new variant of a known
  product needs only its name and picture (issue 23, grocy-android did this). Grocy's web only
  copies saved products; the server's copy would create the product before it has a name, so the
  form copies on its own, on every Grocy version: unsaved until saved, without barcodes, picture
  and files, hidden fields included.
- "External barcode lookup" is the server's plugin; its product form opens with the user's presets
  for new products over it, like Grocy 4.8. The app's own lookup: `product-facts.md`.
  Its failures are mostly the server not reaching the database (cURL errors), so the message
  names the server's lookup with Grocy's message below, not the app's connection.
- Grocy asks only when no product contains the text, so "Zwiebeln" with "Röstzwiebeln" known never
  asked. The suggestions then end with "Add “Zwiebeln”…", which asks like leaving the field.
- Grocy's letters answer on a hardware keyboard and are shown then.

## Objects of userentities

- `/objects/userobjects` has no field values, so each object's values are downloaded on their own,
  at most six at a time, when the page opens. Entities with "Show in sidebar menu" are sections of
  the start screen.
- The list shows Grocy's columns; the first value names the item. Without any column every field
  shows, because Grocy's rows would be empty. Font Awesome icons are not shown.

## Users and permissions

- Grocy opens its users from its settings menu, so here they are in Grocy's settings ("Manage
  users", "Change password"), not in the master data.
- The logged in user cannot delete themselves. A new user needs a password; an existing one keeps
  theirs until "Change password" is turned on. The password is never stored or logged.
- Permissions: Grocy's tree as switches; a granted permission shows everything below it on and
  disabled, saving sends only what no granted parent includes. Turning off the own "All
  permissions" asks first. Online only and only with Grocy's "ADMIN".
