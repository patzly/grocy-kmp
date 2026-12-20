# Meal plan

Grocy's meal plan (`/mealplan`) and its sections, part of `feature:recipes` (Grocy keeps it with
the recipes, behind `FEATURE_FLAG_RECIPES_MEALPLAN`). A screen of its own that uses the whole
window.

## Data

- Entries (recipe with servings, product with amount, or note; section; done) and sections.
- Grocy computes costs, energy and fulfillment through recipes its triggers keep: one per day, one
  per week (SQLite's `%Y-%W`, Monday to Sunday) and a shadow recipe per planned recipe. They are
  downloaded with their fulfillment; nothing is computed locally. The week recipe shown is the one
  of the shown week's middle day, which shares most days with Grocy's weeks.
- Marking an entry done works offline; every other change is online only and downloads again.

## Week

- The week starts at Grocy's `MEAL_PLAN_FIRST_DAY_OF_WEEK`, else `CALENDAR_FIRST_DAY_OF_WEEK`,
  else the language's first day.
- The week item: dates, "Week costs", Grocy's "Put missing products on shopping list" and "Consume
  all ingredients" of the week.
- Toolbar: previous week, today, next week (also K, T, J); "Add recipe" as FAB.
- Narrow windows: the days below each other, the current week opened at today. Wide windows (at
  least 136 dp per day): Grocy's grid, a column per day and a row per section.
- Entries: the name (crossed out once done) and chips: servings, status, costs, energy; a
  product's amount and whether the stock covers it. Entries of deleted recipes or products are left
  out like Grocy; entries of a deleted section show in the default one.
- A tap shows the recipe at the planned servings, the product overview or the note. Swiping marks
  done. The menu: Edit, Delete (at once, with "Undo"), consuming and putting missing products on
  the shopping list per entry, mark as done.
- Each day's add button: recipe, product, note, or copy the day.
- Print prints the shown week like Grocy's page, in landscape.

## Dialogs and sections

- The entry dialog: day, then recipe and servings, product with amount in one of its units (stored
  in the stock unit, the entered unit kept), or a note; then the section.
- Sections: Grocy's table without its internal default section; name, sort number, time.
