# Navigation details

Entry decorators, the navigationevent version and the browser history of the web app. Moved from CLAUDE.md.

- `GrocyNavDisplay` gives every entry its own `LookaheadScope` (an entry decorator): a list
  moving out of the list-detail scene when the window gets narrower otherwise had its items ask
  the left scene's lookahead pass for text baselines, which threw (`NullPointerException` in
  `LookaheadDelegate`) and broke the layout.
- Android uses androidx `navigationevent` 1.2.0 (`apps:shared`, newer than the JetBrains 1.1.0
  of the other platforms): older versions crashed when a popup (an item's menu) closed during a
  predictive back gesture; `NavigationEventVersionTest` guards it.
- Web: `BrowserHistoryInput` (a `NavigationEventInput`, installed by `GrocyNavDisplay` through
  `BrowserBackIntegration`) mirrors the app's back stack (not Navigation 3's scenes, which do
  not tell list-detail steps apart and change with the window's width) into the browser
  history. Every entry stores `{ index, stack, trail }`: the back stack as JSON
  (`BackStackCodec`) and the back stack sizes of all entries of the app up to it (`-1` for a
  dialog's entry); the URL shows the screen as hash: the route's `@SerialName` is its path, its
  arguments not at their default the query (`#/settings/general`,
  `#/masterdata/product?productId=5`, the first screen keeps the plain address;
  `RouteSerializersTest` checks paths are URL-like and unique). The rules, the same in every
  window size:
  - A back stack that grows (one screen or several at once) pushes one entry; a change that
    keeps the number of screens (another detail beside its list, the first screen after login,
    a page replaced beside the start screen) rewrites the current entry, so back never walks
    through details looked at before.
  - Back in the app (its back arrows, a form closing after saving) moves the browser back to
    the entry with as many screens; the entries after it stay for the forward button.
  - Browser back by one entry is the system back: the input hands it to the dispatcher, so the
    app does what Android's back gesture does (closes a dialog first, asks about unsaved
    changes, Material's list-detail scene leaves list and detail together). Where the app is
    two frames later decides the entry: rewritten, or pushed again when the app stayed.
  - Browser forward and jumps of several entries show the back stack their entry stored
    (`Navigator.restore`, the common start stays); entries of another login state are refused.
    A dialog's entry reached by forward becomes its screen's, a dialog cannot open again.
  - An open dialog or popup (the dispatcher's current info is no `SceneInfo`, looked at one
    frame later because replaced screens briefly look like dialogs) gets an entry of its own,
    so back closes it first; closed in the app, the browser goes back from it.
  A reload restores the entry's back stack (`rememberNavigator`, only if it starts with the
  start route of the current login state) and stays on its entry; on a dialog's entry it
  returns to the screen below, a back stack the app could not restore returns to the entry of
  as many screens. Browsers move asynchronously: the input queues its pushes, rewrites and
  moves and waits for each move's arrival (one second at most, a move past the end is ignored
  silently); a move of the user meanwhile cancels the rest. A back the browser animated itself
  (`hasUAVisualTransition`) skips the app's pop transition. Browsers expose no gesture
  progress, so the web cannot run Compose's predictive back animation.
  From `beforeunload` until the next `pageshow` `WindowBrowserHistory` moves nothing: closing a
  dialog while the page reloads (language change) would otherwise cancel the reload.
- "Open in new window" opens another tab at `./?open=<grocy:// link>` with a history of its
  own; the tab shows the link's page above its start screen and drops the parameter from the
  address (`BrowserWindows.kt`, `docs/features/deep-links.md`).
