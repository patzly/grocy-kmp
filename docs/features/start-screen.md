# Start screen

The first screen after login (`feature:start`). Grocy has no such page; it gathers Grocy's
messages above its tables and opens every area.

## Sections

- Warnings first, each a group of its own (`WarningItem`): Grocy's public demo, a client
  certificate missing on this device (after moving to a new phone), a Grocy older than the app
  supports, and pending offline changes.
  The demo's warning opens a dialog that warns in detail (`DemoServerWarning`), with "Logout"
  as its primary button beside "Close": the way out of the demo to an own server, which loses
  nothing of the user's, so the dialog is the only question. The other warnings lead straight to
  where they are dealt with.
- Then one section per area the server has (`StartSection.isAvailable`): stock overview and
  shopping list, recipes and meal plan, chores, tasks, batteries, equipment, calendar, the
  userentities shown in Grocy's sidebar, master data. Each tells about its data in Grocy's
  sentences (`stockSummaryOf` and friends of `core:model`, counted like Grocy's messages; numbers
  of 0 are left out).
- Sections with buttons: the stock's Purchase, Consume, Transfer and Inventory; the shopping
  list's "Add item" and shopping mode; "Chore tracking", "Create task", "Battery tracking".
- A section without data yet shows its empty text; once the start screen's download worked, lists
  it covers show their empty text at once instead of a loading indicator.
- "Consume" with a scan icon is a centered extended FAB that opens Consume with the camera in
  one tap. Its text stays one short word, so it fits on small phones in every language. It
  hides while scrolling down; it can be turned off in the general settings.

## Layout and windows

- From Material's expanded width on the start screen is a list-detail scene: a section's page
  opens beside it. Pages with list-detail scenes of their own (shopping list, recipes, chores,
  tasks, batteries, equipment) open on their own. Buttons like "Chore tracking" open the overview
  with the tracking beside it in wide windows, the tracking alone in narrow ones.
- Back leaves the whole scene, never closing the page beside it first.
- Settings open from the app menu; About only from the start screen's menu.

## Start screen layout

The order and groups are the user's ("Start screen layout" in the general settings):
`StartLayout` is a list of sections and dividers, a divider starts a group. Sections the server
hides keep their place; a section a future version adds stays available until added. The dialog
drags rows within one `LazyColumn`; what keeps a drag reliable: `requestScrollToItem` before every
change, the held row pinned, one move per layout, and scrolling only towards the carried row. Up,
down and remove are also in each row's menu and accessibility actions.

## Sessions

The logo in the app bar turns into a profile circle while pressed, hovered or open. A tap opens
the sessions dialog (who is logged in, logout, the other sessions). A swipe down on the circle
switches to the next session like the account particle of Google's apps; the last choice wins.
