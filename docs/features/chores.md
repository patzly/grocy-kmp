# Chores

Grocy's chores overview, chore tracking and chores journal (`feature:chores`). The chore form and
list stay in the master data, the chores settings in Grocy's settings.

## Data

- `/chores` (Grocy's view with everything the server computes: next execution, assignment,
  rescheduled), the journal, each chore's card and the logged in user.
- Chores without a schedule have no next execution; older servers answer "2999-12-31".
- Tracking, skipping and undoing work offline (`docs/architecture/database.md`). A chore tracked
  offline shows "Done, being sent", counts as done and has no due color; the journal shows queued
  executions as rows of their own. Rescheduling is online only. Nothing about the next execution is
  computed locally.

## Overview

- Chips: status with the counts of Grocy's messages ("Due soon" includes today like Grocy's hidden
  column), "Assigned to me" (with assignments), sort, group by (assigned to, userfields) and shown
  fields, kept like Grocy's table options.
- Chores without a schedule sort last in both directions; Grocy's text sort puts its "-" first,
  which pushed everything due down.
- Rows: next tracking relative in Grocy's row colors, last tracked, assigned to, userfields.
  Grocy's main button stays on the row (with `chores_overview_swap_tracking_buttons`); swiping
  towards the end does the same, towards the start skips. A tap opens the chore overview.
- Messages carry "Undo", also where Grocy has none: a swipe is easily done by mistake. Grocy's
  buttons send no user, so the logged in one counts.
- "Reschedule next execution" is Grocy's dialog; past dates pass, as in Grocy.

## Chore overview, tracking, journal

- Grocy's "Chore overview" is a dialog like the product overview: description, next tracking and
  assignment, tracked count, average frequency, last tracked and done by. Stored values show at
  once and download again.
- Tracking: chore (typed, chosen or scanned as `grcy:c:<id>`), time (a date only for chores that
  track no time; a time entered first stays, Grocy overwrites it), done by, userfields. The form
  starts over once tracked.
- Journal: Grocy's chore and date range filters (a year by default), "Undo chore execution" on the
  row, table options with Grocy's "Time of tracking" hidden by default.
