# Assistants (Gemini, AppFunctions)

The Play app lets Gemini and other assistants do Grocy's everyday actions through Android's
AppFunctions (`androidx.appfunctions`, Android 16+): the user says "put milk on the shopping list"
or "I vacuumed" and the assistant calls the app, without opening it.

## Functions

| Function | What it does | Offline |
|---|---|---|
| `addToShoppingList(productName, amount?, shoppingListName?)` | Grocy's "Add to shopping list" in the purchase unit; no product of that name: a note, like the watch | queued |
| `checkOffShoppingListItem(itemName, shoppingListName?)` | checks off an open item by its product or note | queued |
| `getShoppingList(shoppingListName?)` | the items with amounts, open ones first | stored list |
| `consumeProduct(productName, amount?)` | Grocy's "Consume" in the stock unit, default consume rule; without an amount what Grocy's consume page suggests | online only |
| `purchaseProduct(productName, amount?)` | Grocy's "Purchase" in the purchase unit with the product's defaults, no price; without an amount Grocy's default purchase amount | online only |
| `getProductStock(productName)` | the amount in stock (sub products included) and how much is opened | stored amounts |
| `trackChore(choreName)` | like the main button of Grocy's chores overview (next schedule, now when swapped) | queued |
| `completeTask(taskName)` | "Mark task as completed" now | queued |
| `chargeBattery(batteryName)` | "Track charge cycle" now | queued |

Without a list name the list shown in the app is meant. Names are found like the user says them
(`matchByName`): exactly (case and accents aside), otherwise the only result of the app's search;
nothing found once downloads the data again, in case it was added on the server meanwhile.
Several matches are an error that names them, so the assistant asks which one.

## Code

- `core:assistant`: `AssistantActions`, the logic on the repositories, tested with
  `FakeGrocyServer`. It throws `AssistantException` with a reason the assistant can tell the
  user: not found, ambiguous, invalid amount, Grocy's refusal, offline, not logged in.
  `AppGraph.assistantActions(language)` creates it.
- `apps:android-play`: `GrocyAppFunctions`, an `AppFunctionService` whose
  `@AppFunctionDeclaration` functions call `AssistantActions`. Their KDoc is the description the
  assistant chooses by, so it stays short and in English. KSP (`appfunctions-compiler`) generates
  `GrocyAppFunctionService` and `assets/grocy_app_functions.xml`; the manifest declares the
  service with `BIND_APP_FUNCTION_SERVICE`, which only the system holds. Callers need
  `EXECUTE_APP_FUNCTIONS`, which only trusted assistants get. `AssistantException` becomes the
  matching `AppFunctionException` (`appFunctionError`).
- Only the Play app: Google lets Gemini call the functions of apps registered as connected app
  in the Google Connected Console and linked to their Play listing; the FOSS app stays without
  `androidx.appfunctions` and its Guava.

## Availability

Gemini calls AppFunctions only in Google's Connected Apps developer preview (apply at
https://connected.google.com/console/help/?apply), for testers of the registered app bundle.
Until Google opens it, the functions are there and wait. On a device they can be tried with
`adb shell cmd app_function list-app-functions --package com.patrickzedler.grocy` and
`execute-app-function`.
