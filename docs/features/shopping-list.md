# Shopping list

`feature:shoppinglist` with `ShoppingListRepository` of `core:data`.

## List

- A list-detail scene of its own: the list, the item form and the list form beside it. Both forms
  close after creating; a new item without a list goes to Grocy's first list by name.
- Title "Shopping list" with the total value; the toolbar starts with the shopping mode, then
  stock actions, notes and search, "Add item" as FAB.
- Rows: a checkbox checks off, a tap edits, swiping towards the end checks off, towards the start
  "Add this item to stock". Delete has no question, like Grocy. A long press drags the row as text
  into another app (Android). The amount is blue below the min. stock amount.
- Chips: the list (with several), status, sort (the name or a shown column, the userfield columns
  included, like a click on Grocy's headers), group by (product group, default store) and the
  shown fields. The product's picture is off by default, Grocy shows it only in the stock overview.
  "Ungrouped" and "Not set" groups come last; the total counts the shown list.
- The menu: "Open in new window", Grocy's list actions (new, edit, copy (needs Grocy 4.8), delete,
  notes), clear list (asks), clear done items, the stock actions and Print.
- Print uses Grocy's print options, saved as Grocy's user settings, and builds the page of Grocy's
  print view (every item whatever the filter, Grocy's userfield columns, then the notes). "Thermal
  printer" only when the server has one.
- Left out on purpose: the month calendar of `shopping_list_show_calendar` and collapsing groups
  outside the shopping mode.
- "Add all list items to stock" goes through the purchases one by one like Grocy's dialog
  (`stock-bookings.md`), of the items shown. "Add done items to stock" does the same with the
  done items, whatever is shown, for what was checked off while shopping; Grocy's page does this
  with the status "Only done items".
- A new item whose product is already open on the list asks: "Add amount" or "Add separately". A
  wanted difference to Grocy, which just adds a second item.
- "Add to shopping list" keeps Grocy's merge of add-product without its two flaws: add-product
  replaces the item's note, so the existing one is sent along; and it takes a done item too, so the
  amount goes onto an open item directly, or a new item is created if all are done.

## Offline

- Checking off, editing the notes and putting items on a list work offline
  (`docs/architecture/database.md`).
- A check off writes the local `done` and a queued entry in one transaction; the replay sends only
  `{"done":0|1}`. A row shows its state with `SyncIndicator` (muted after 500 ms while sending, in
  `error` at once when it failed).
- An item added offline gets a negative id below the lowest stored one and stands on its list at
  once. The replay sends additions first, through the same merge as online, so the amount goes onto
  an item others added meanwhile. Until sent it can be checked off, edited and deleted locally.
  Grocy's add-product answers without the item, so the app asks for it afterwards; that failing
  never sends the addition again.
- Notes are sent as only `description`, replayed like check offs.

## Shopping mode

- Opened from the start screen and the list's toolbar, beside the list. Large type
  (`ChipSize.LARGE`), a tap anywhere on a row checks it off, no swiping or menu. With the
  setting, done items move into a last "Done" group. "Use smaller text" (off by default, like
  the former app's "Use smaller font") gives the rows the shopping list's sizes, chips included,
  and leaves out the checkboxes: the struck through title shows what is done, the tap stays.
- Group titles collapse their rows (kept until the mode closes); expanding makes room first, then
  fades the rows in, so nothing is cut off.
- Auto sync downloads only the items every interval while shown, so several people can shop
  together. "Keep screen on" and "Show on lock screen" (Android 8.1+, only while the mode is shown,
  so no other page is reachable locked).
- While the picture field is shown, refreshing stores the pictures for stores without network.
