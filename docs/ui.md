# UI components and platform details

What `core:design`, `core:forms` and `core:ui` offer and the pitfalls behind them. Layout and
colors: `docs/design.md`; focus and keyboard: `docs/focus.md`.

## Components to reuse

- `SegmentedListScreen`: scaffold, app bar, list or own `body`, pull to refresh, keyboard
  padding, scrollbar, floating toolbar slot, snackbars, an optional `secondContent` column beside
  the list from 840 dp (`SplitColumns`, a drag handle like list and detail).
- `InsetLazyColumn` with `insetItem`/`insetItems(animate = true)` (640 dp max width, items move
  and fade with Material's springs), `edgeToEdgeItem` for filter chip rows.
- Filter chips use Material's expressive overload with `shapes = filterChipShapes()`
  (`core:forms`): they morph when pressed and selected (12 dp, round when selected);
  `ChipShapesTest` checks every call. The theme keeps Material's shapes: those of components come
  from them, an own medium of 16 dp made the 32 dp chips round in every state.
- `FloatingToolbarWithFab`, `FloatingToolbarWithFabMenu` (Material's FAB menu),
  `FloatingToolbarIconButton`. The toolbar hides while scrolling down only in windows below
  480 dp height; snackbars lie above it and follow it.
- `SearchableDropdownField` for every choice of objects, a combobox like Grocy's pickers: the
  text is the value, a text naming no option is reported (`onUnmatchedChange`) so forms refuse to
  save, the menu only suggests (fuzzy). Typing only for Grocy's comboboxes (products, recipes,
  the chore and battery to track, pickers taking codes); Grocy's selects (users, locations, units,
  ...) are read only and open all options on a tap. It is no `ExposedDropdownMenuBox`, which
  focuses the field whenever the menu opens. Its menu window is not focusable, so the keyboard
  stays; on Android it also declares it works with the keyboard, else it would lie over the
  keys. The menu is only as high as the room the keyboard leaves (also in a dialog's window) and
  opens above the field when about three suggestions don't fit below.
- `GroupItems` with `fieldItem`, `rowItem` and `fieldRow` lays out a form's group: fields on
  their own with Material's spacing, the items between them as segmented runs
  (`docs/design.md`); a `key` keeps an item's state when items before it go.
- `TextItem`, `DropdownItem`, `DateTextItem` (dates are never plain text fields),
  `TimePickerButton`, `SegmentedSwitchItem`, `radioChoiceItems`, `RadioChoiceItem`,
  `StockLabelItem`, `PurchasePriceTypeItem`, `PasswordItem`, `UserfieldItems`,
  `TextFieldActions` for several buttons at a field's end. A `stepper` gives a number field
  Grocy's number picker buttons (`NumberStepperActions`).
- `HelpButton`: Grocy's question mark help texts as a rich tooltip, passed as `help` of the form
  items. `help` explains what a field does; `hint` is for what the user must see without asking
  (what a value means, why a field is off, warnings). The app's own settings use supporting text
  like Android's settings.
- `SupportingLines` for multi-line supporting content in lazy lists (Material sized reused items
  by their former line count), `SupportingBulletList` for a bulleted list there.
- `SwipeActionBox` (Gmail's look, the item springs back). Every swipe action is also in the
  item's menu and its accessibility actions.
- `ListItemOverflowMenu` and `Modifier.contextMenu`: a right click, two finger tap, the menu key
  or Shift+F10 opens an item's menu. Every new list item with a menu gets one.
- `StandardButtonGroup` instead of Material's `ButtonGroup`, which crashed in panes whose width
  animates (`ButtonGroupTest`). Icon buttons in groups size themselves with
  `smallIconButtonSize`; Compose extends their touch targets to 48 dp.
- `AppBarMenuItem(checked)` for checkable menu items (the menu stays open),
  `AppBarMenuItem(selected)` for one of several choices.
- `WarningItem` for warnings that must not be overlooked (`isFilled` on `error` only for the
  demo, whose dialog has its buttons in the error color too), `SyncIndicator` and
  `PendingChangesItem` for changes made offline, `DetailPlaceholder` for an empty detail pane
  (its icon in Material's `Cookie9Sided` shape in `primaryContainer`).
- `PictureViewerDialog`, `PdfDocumentView`, `rememberZoomState` + `Modifier.zoomable`,
  `rememberPicture` (an app-wide 64 MB cache, emptied once no screen is visible, where Play
  limits cached bitmaps).
- `TextDialog`, `FormattedText` (markup below), `HapticTooltipBox` (tooltips on long press, hover
  and keyboard focus, never after a plain tap).

## Colors outside the scheme

- `customColorRoles(hue, ...)` gives a fixed hue the roles Material gives primary (`color`,
  `onColor`, `container`, `onContainer`), in the theme's variant and contrast, harmonized with
  primary. Everything outside the scheme is built on it, never on stored tones (`CustomColorsTest`).
- `rememberStatusColors`: Grocy's highlighted rows as positive, info, warning and critical,
  always together with a text. A color the user chose (calendar) keeps its harmonized hue at most
  at primary's chroma.
- Chart colors: `rememberChartColors` (`docs/features/product-overview.md`).

## Pointer, hover and text

- Everything clickable shows hover, press and focus; own drawings show what the mouse is over.
- Web pages show the hand cursor over clickable things: every new interactive component applies
  `Modifier.clickCursor(enabled)` (a no-op on Android). Handles that move a border use
  `resizeCursor()`.
- `LocalPointerKind`: whether a mouse or trackpad is in use right now, from the last press or
  wheel turn (browsers emulate hover after a tap, so hover does not count).
- Texts to read (recipe preparation, descriptions, notes, `FormattedText`) are selectable, never
  clickable items.
- Version numbers and other numbers read as columns use `withTabularNumbers()`.

## Scrollbars

Every vertically scrolling list, form, dialog and menu shows Material's non-interactive scrollbar
(`Modifier.verticalScrollbar`), by design not draggable. Lazy lists measure items they laid out
(`LazyListScrollIndicatorState`), so the thumb does not jump with items of other heights. Filter
chip rows have none: it distracts right below them.

## Snackbars

Only one at a time, the newest replaces it at once: screens call `showNewestSnackbar`, event loops
use `collectLatest`. What belongs together is one message, e.g. a booking with Grocy's warning
below its "Undo". Ctrl+Z runs the newest "Undo".

An "Undo" closes after 10 s (`SnackbarDuration.Long`) like Grocy's messages, which close after
20 s; only actions that need an answer stay until dismissed. The setting "Short messages" closes
every snackbar after 4 s instead. Android's time to take action lengthens both.

## Keyboard and insets

- `WindowInsets.keyboard` is `WindowInsets.ime` on Android (animated). On the web
  `observeBrowserKeyboard` measures the visual viewport: Chromium and Firefox resize the page
  (`interactive-widget=resizes-content`), Safari only the visual viewport. Browsers expose no
  keyboard animation; an own one let the page background flash, never add one back.
- Plugging in a hardware keyboard recreates no activity:
  `configChanges="keyboard|keyboardHidden|navigation"` on every activity
  (`KeyboardConfigChangesTest`). Size, orientation and language stay out on purpose.

## Web page

- Compose on the web knows no window insets: `index.html` uses `viewport-fit=cover` and puts
  `#composeApp` inside `env(safe-area-inset-*)`.
- Chrome paints an installed app's status bar in the page's `theme-color`, so screens report
  their app bar color (`StatusBarColorEffect`). The manifest has no `theme_color`, which has no
  dark variant; never add it back.
- Fonts, strings and icons load asynchronously in browsers: `rememberResourcesReady()` gates
  removing the loading screen, so a new screen never fills in its texts while sliding in.

## Platform helpers of `core:ui`

- `rememberFullscreenController` (Grocy's "Expand to fullscreen"; browsers allow it only in a
  click), `KeepScreenOn`, `ShowWhenLocked`.
- `rememberDocumentPrinter`: printing like Grocy's pages (`printHtml` through a `WebView`
  without JavaScript or a sandboxed iframe, `printPdf`).
- `rememberFileSaver`, `rememberFilePicker`, `rememberImagePicker` (upright, at most 2048 px, no
  location data), `rememberCameraCapture`, `rememberImagePaste`, `rememberFileOpener`.
- Drag and drop: `fileDropTarget`, `imageDropTarget` (with a visible text, not only an outline),
  `fileDragSource` (Android; browsers take no files out of a canvas).
- Links open beside the app while it shares the screen (`AdjacentUriHandler`). Use
  `tryOpenUri` where the target app might be missing.
- "Recommend" uses the share sheet, or a dialog with "Copy" where there is none.

## XR headsets

The app runs on headsets as it does on a tablet; nothing in it is made for XR yet. Planned, in one
step, once `androidx.xr.compose` is stable (a release candidate in January 2027, its Material an
alpha; https://developer.android.com/jetpack/androidx/releases/xr-compose):

- Material for XR, which turns navigation and app bars into orbiters, active only where the device
  reports XR, with tests of that detection.
- Optionally list and detail as two panels in the room.
- SceneCore 1.0.0 or newer: its release candidate leaked memory.

## `FormattedText` markup

Long texts (changelog, licenses) are files in `composeResources/files/`: paragraphs split by blank
lines, `#` headlines (`#_` with tabular numbers), `__` subtitles, `**bold**` or `<b>`, `=> ` and
`> ` link lines, `? ` note and `! ` warning boxes, `?- ` and `!- ` with small text.
