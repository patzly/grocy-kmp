# Calendar

Grocy's calendar (`feature:calendar`). Grocy uses FullCalendar; this is a Material 3 Expressive
calendar in the form of Google Calendar, which the project owner chose, with Grocy's events.

## Events

- Grocy's `CalendarService`: products in stock on their due date, tasks to do, chores (with their
  time unless they track the date only), active batteries and the meal plan's entries. Grocy offers
  them only in its iCal file or inside its page, so `CalendarRepository` computes them from what
  the other repositories stored; the calendar works offline.
- Events have no duration, so they are one line chips like Google's tasks; Grocy's 23:59:59 counts
  as no time. Grocy's title ("Product due: Milk") shows where the name stays whole, screen readers
  always get it.
- A tap opens what the event is about (task form, chore or battery tracking, recipe, product
  overview, meal plan week); Grocy's links lead to whole lists.
- Colors: Grocy's user settings `calendar_color_*`, saved online like Grocy's ("Configure colors"),
  harmonized with the theme (`customStatusColorOf`).

## Views

- Grocy's day, week, month and list, the last choice kept. The list view lies beside the list it
  was opened from; the other views are screens of their own that use the whole window.
- Weeks start at `CALENDAR_FIRST_DAY_OF_WEEK`, else the language's first day; week numbers with
  Grocy's `CALENDAR_SHOW_WEEK_OF_YEAR`.
- Day, week and month page sideways (`HorizontalPager`); the toolbar's arrows, K and J turn, the
  FAB and T go to today. Changing views moves events and days into their new place with shared
  bounds.
- Hour labels and weekdays stand directly on the background, an exception like Google's app.
- Chips are 32 dp with 4 dp between them, below Material's 48 dp on purpose: a dense calendar
  needs it, and every event is also a 48 dp item in the list. A day's whole month cell opens it.
- The list: every day with events and today, below week headings; the day's badge sticks to the
  top while its events scroll past.

## iCal

"Share/Integrate calendar (iCal)" asks the server for the public link (which creates its key),
shows it with a QR code and copies it. The link holds a key, so it is kept only while the dialog
is open, never stored.
