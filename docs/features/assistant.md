# Assistants (Gemini, AppFunctions)

The Play app lets Gemini and other assistants do Grocy's everyday actions through Android's
AppFunctions (Android 16+): "put milk on the shopping list" or "I vacuumed", without opening the
app.

| Function | What it does | Offline |
|---|---|---|
| `addToShoppingList(productName, amount?, shoppingListName?)` | adds it; unknown: a note | queued |
| `checkOffShoppingListItem(itemName, shoppingListName?)` | checks off an open item | queued |
| `getShoppingList(shoppingListName?)` | the items, open ones first | stored list |
| `consumeProduct(productName, amount?)` | Grocy's "Consume" with the default rule | online only |
| `purchaseProduct(productName, amount?)` | Grocy's "Purchase" with defaults | online only |
| `getProductStock(productName)` | amount in stock and opened | stored amounts |
| `trackChore(choreName)` | Grocy's main button of the chores overview | queued |
| `completeTask(taskName)` | "Mark task as completed" | queued |
| `chargeBattery(batteryName)` | "Track charge cycle" | queued |

- Without a list name the list shown in the app is meant. Names match exactly (case and accents
  aside), otherwise the only result of the app's search; nothing found downloads once again.
  Several matches are an error naming them, so the assistant asks.
- `core:assistant` holds the logic (`AssistantActions`, tested with `FakeGrocyServer`) and throws
  `AssistantException` with a reason the assistant can tell.
- `apps:android-play` declares `GrocyAppFunctions`; their KDoc is the description the assistant
  chooses by, short and in English. Only the system may bind the service, only trusted assistants
  may call it.
- Only the Play app: Google links Gemini's connected apps to a Play listing, and the FOSS app stays
  without `androidx.appfunctions` and its Guava.
- Gemini calls AppFunctions only once the app is registered as a Connected App in the Google
  Connected Console and linked to its Play listing, so far only in the developer preview
  (https://connected.google.com/console/help/?apply). Until then they wait. On a device they can
  be tried with `adb shell cmd app_function list-app-functions --package com.patrickzedler.grocy`
  and `execute-app-function`.
