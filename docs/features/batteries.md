# Batteries

Grocy's batteries overview, battery tracking and batteries journal (`feature:batteries`). The
battery form and list stay in the master data.

- Data: `/batteries` (Grocy's view; "2999-12-31" or never charged means no next charge cycle), the
  journal, each battery's card and `objects/batteries` for the names. Tracking and undoing work
  offline like chores (`docs/architecture/database.md`); a battery tracked offline shows "Charged,
  being sent".
- Overview chips: status ("Due soon" includes today), sort, group by (used in, userfields) and
  shown fields. Batteries without a next charge cycle sort last.
- Rows: used in, last charged, next charge cycle in Grocy's row colors, userfields. "Track charge
  cycle" stays on the row and is the swipe towards the end; it tracks now without a question like
  Grocy. Messages carry "Undo".
- Grocy's "Battery overview" is a dialog like the product overview.
- Tracking: battery (typed, chosen or scanned as `grcy:b:<id>`), time (Grocy's "This can only be
  before now" is enforced), userfields. The form starts over once tracked.
- Journal: Grocy's battery and date range filters (two years by default, Grocy's default here) and
  "Undo charge cycle" on the row.
