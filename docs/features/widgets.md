# Home screen widgets

Widgets of the Android phone apps, built with Glance (`apps/shared`, package `widget`). Grocy has
none; they take the form of Google's Tasks and Calendar widgets, which the project owner chose,
with Grocy's data and the app's colors.

## Widgets

- Task list: Grocy's tasks to do by due date, the date in the error color when overdue, no
  circles. From four cells across also category and assignee. A tap opens the task, the title the
  tasks page, "+" a new task.
- Calendar month: the month like the app's, as many chips per day as fit, dots for the rest,
  previous and next month. A tap on a day opens it; while days are smaller than 48 dp the whole
  grid opens the month.
- Calendar list (`ScheduleWidget`, the class keeps its first name: the system knows placed widgets
  by it): today and every day with events, like Google's schedule.
- Shopping list: what is left on one list, chosen per widget when placed (and later in the
  widget's settings); the checkbox checks off, offline too; the title starts the shopping mode.
- Every widget can be two cells wide and one high: then it is one row with a summary, the whole
  widget one target. There is no maximum size.
- Empty, logged out or without the server's feature, a widget says so and opens the app.
- A tap opens `MainActivity` with one of the few `WidgetLinks`, so another app cannot open anything
  else through it.
- Previews: Android 15+ draws the widgets with sample data in the app's colors and language;
  Android 12 to 14 use layouts, older versions vector drawables without text.
- The refresh button shows only where everything else keeps its room.

## Colors

Every color is a day and night pair, so the system switches with the dark theme. The background is
secondary at tone 95 and 20 like Google's widgets; events use the calendar's colors. Every text has
at least 4.5:1 on its background for every hue, style and contrast (`WidgetContrastTest`).

## Staying current without costing battery

Widgets draw what the database holds, so they work offline, and nothing runs without a widget.

- While the app runs, widgets redraw when their data changes.
- At midnight an `RTC` alarm, which does not wake the device, moves them to the new day.
- `WidgetRefreshWorker` (every 30 minutes, only with a network) asks `system/db-changed-time` and
  downloads only after a change or a new day, and only what placed widgets show. Changes made
  elsewhere therefore arrive within about 30 minutes.
- The refresh button runs the worker once at once, without the network constraint, so offline it
  fails and says so.
- A failed run shows a line in the error color; a rejected key opens the app instead.

How they look and behave on a launcher needs a device.
