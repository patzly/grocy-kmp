# Tasks

Grocy's tasks page and task form (`feature:tasks`), hidden with `FEATURE_FLAG_TASKS`. Task
categories stay in the master data.

- Data: `objects/tasks`, also the done ones that Grocy's `/tasks` leaves out, so "Show done
  tasks" works offline. Completing and undoing work offline; saving is online only and never sends
  `done`, which only Grocy's own endpoints change.
- Chips: status ("Due soon" includes today), category ("Uncategorized"), assignment, "Show done
  tasks", sort, group by (due date, category, assigned to, userfields) and shown fields. "Clear
  filter" also ends "Show done tasks", which Grocy's button means to do but does not.
- Tasks without a due date sort last in both directions.
- Rows: due date relative in Grocy's row colors, category, assigned to, userfields. Grocy's
  "Mark task as completed" or "Undo task" stays on the row; swiping towards the end does the same,
  towards the start asks to delete. Messages carry "Undo" and failures show, where Grocy only logs
  them.
- "Copy", which Grocy lacks for tasks, opens a new task filled in from it, unsaved until saved.
- Form: name, description, due date (date only), category, assigned to (the logged in user for a
  new task), userfields. A new task closes like "Save & close"; "Save & add another task" starts
  over.
