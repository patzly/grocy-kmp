# Recipes

Grocy's recipes page, recipe card and recipe form (`feature:recipes`). The meal plan:
`meal-plan.md`.

## Data

- Grocy's normal recipes, what the server computes at their desired servings
  (`/recipes/fulfillment`), the ingredients as defined and as resolved, the included recipes and
  the pictures. Meal plan recipes are filtered out by type.
- Nothing computed is derived locally. Every change (servings, consume, missing products,
  ingredients, the recipe itself) is online only and downloads everything again; a failed
  download there never fails the change.

## List

- Grocy's tabs as list or gallery, kept like Grocy's last tab. Chips: status (with the stock
  feature), sort, group by (desired servings, due score, requirements, a userfield), shown fields
  (the picture after Grocy's columns) and "Clear filter". The userfield columns are one field but
  each a sort and grouping. The search covers the name, the ingredients' products (Grocy's hidden
  column) and the userfields.
- Requirements are status chips shared with the card: "Enough in stock", "2 missing" while the
  shopping list covers them (with "On shopping list"), otherwise red. Screen readers get Grocy's
  long text.
- Gallery cards fit as many per row as the width allows (156 to 240 dp, two on upright phones).
- The menu: "Open in new window", Edit, "Put on shopping list", Add to meal plan, Copy, Delete, the
  grocycode. Swiping a row towards the end puts the missing products on the shopping list.
- "Put on shopping list" asks no question, but sends nothing while the shopping list covers what is
  missing, so repeating it never adds twice.

## Card

- The picture, the name with its status, Grocy's "Desired servings" (saved once typing pauses, the
  server scales the ingredients), energy and costs (a tap explains Grocy's notes).
- Ingredients by Grocy's group and, with the user setting, product group: amounts as Grocy shows
  them, chips for stock status, due state, the sub product used, energy and costs. Grocy's
  ingredient checkboxes cross out, kept only while the card is open.
- The preparation as text, then each included recipe.
- Toolbar: "Consume all ingredients" as FAB (Edit without the stock feature), "Put missing
  products on shopping list" with Grocy's choice of products, Edit, the preparation mode.
- Print builds Grocy's printout (name, energy and costs, ingredients, preparation).
- Preparation mode: a screen of its own in full screen like Grocy's fullscreen card, the screen
  kept on while open. Wide windows and half opened foldables show ingredients and preparation side
  by side (tabletop: the preparation on the upright half).

## Form

Name, servings, "Do not check against the shopping list", "Produces product", preparation (an
unchanged one keeps its HTML), userfields, then Grocy's right column: ingredients and included
recipes (in dialogs, added once the recipe is saved, so a created recipe becomes its edit form),
the picture and the grocycode. No copy or delete, like Grocy's form.

- Ingredient dialog: product, "Only check if any amount is in stock", amount and unit (saved
  divided by the unit's factor like Grocy's picker), variable amount, round up (sent only where
  the server knows it), "Disable stock fulfillment checking", group, note, price factor.

## Import from recipe sites (Android)

- Browsers may not read other sites' pages, so only Android has it: "Import recipe" in the list's
  toolbar and in Android's share sheet opens a new recipe's form with the address.
- The page is read without credentials (at most 10 MB, its picture 15 MB) and its schema.org
  `Recipe` JSON-LD is taken, which nearly every recipe site embeds for search engines. No AI: the
  sites describe their recipes this way on purpose, so it is exact.
- It fills what is empty: name, servings, picture and a preparation with the description,
  ingredients as written, steps, times, nutrition, category, cuisine, author and the source.
- Every ingredient line is parsed (amounts with fractions and ranges, units of several languages)
  and gets a proposed product and unit. Once saved, the lines wait below the ingredients; "Add all
  proposed" adds the confident ones in one go.
