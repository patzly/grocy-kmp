# Navigation details and the browser history

## Navigation pitfalls

- `GrocyNavDisplay` gives every entry its own `LookaheadScope`: a list leaving the list-detail
  scene in a narrowing window otherwise threw in the lookahead pass.
- Android uses androidx `navigationevent` 1.2.0 or newer: older versions crashed when a popup
  closed during a predictive back gesture (`NavigationEventVersionTest`).

## Browser history

`BrowserHistoryInput` mirrors the app's back stack (not Navigation 3's scenes, which change with
the window's width) into the browser history. Each entry stores the back stack as JSON and the
stack sizes up to it. The address shows the screen as a hash: the route's `@SerialName` as path,
arguments not at their default as query (`#/masterdata/product?productId=5`). Route paths must be
URL-like and unique (`RouteSerializersTest`).

- A growing back stack pushes one entry; a change that keeps the number of screens (another
  detail beside its list) rewrites the current one, so back never walks through details looked at
  before.
- Back in the app moves the browser back to the entry with as many screens.
- Browser back by one entry is the system back: the app does what Android's back gesture does
  (closes a dialog, asks about unsaved changes).
- Forward and jumps show the stack their entry stored; entries of another login state are
  refused.
- An open dialog or popup gets an entry of its own, so back closes it first.
- A reload restores its entry's back stack. Browsers move asynchronously, so moves are queued and
  each waits for its arrival (at most a second). During a reload nothing moves, or closing a
  dialog would cancel it.
- Browsers expose no gesture progress, so the web has no predictive back animation.

"Open in new window" opens a tab at `./?open=<grocy:// link>`, which shows the page above its
start screen and drops the parameter (`docs/features/deep-links.md`).
