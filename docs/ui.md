# UI details

Logo, scrollbars, button groups, pointer, web page, status bar and keyboard. Moved from CLAUDE.md.

- `GrocyLogo` (`core:design`, 30.dp by default, 100.dp above the login choices; `AppBarLogo` in the
  start screen's app bar, in the place of the navigation button the first screen has none of, the
  title stays centered) stacks the logo's layers (`ic_logo_*`, one color each) and tints them like
  the API 34 splash screen with the theme's roles instead of the system's (`onSurface` outlines,
  `primaryContainer` basket, `onPrimaryContainer` letter at 80 %), the fruits' fixed colors
  harmonized with primary (`grocyLogoColors`).
- Every vertically scrolling list, form, dialog and menu shows Material's
  `nonInteractiveScrollbar` through `Modifier.verticalScrollbar` (`core:design`): no track, a
  4.dp fully round thumb in Material's default `outline` at 70 % while scrolling, 2.dp from the
  end edge and as far from the top and bottom (`ScrollbarInset`), where the rounded corners of
  panes and menus cover it; `SegmentedListScreen` lays it between app bar and navigation bar
  (beside side cutouts), dialogs 2.dp from their edge between the dividers, also lists that
  scroll a dialog themselves (`dialogListScrollbar`, in the dialog's end padding). Material's
  scrollbar cannot be dragged, on purpose no own one that can. Lazy lists use
  `LazyListScrollIndicatorState` instead of Compose's estimate (the visible items' average
  size for all of them, so the thumb jumped with every item of another height): it remembers
  each laid out item's size (`ItemSizes`) and estimates only the others, by the known average;
  other items at the same indices start anew. The unwrapped log text shows the same thumb along
  its bottom edge (`Modifier.horizontalScrollbar`), the filter chips of `EdgeToEdgeRow` none on
  purpose (it distracts right below them); the whole day events of the calendar's time grid
  scroll with `verticalScrollbar`.
- Never use Material's `ButtonGroup` itself but `StandardButtonGroup` (`core:design`,
  `ButtonGroupTest` checks it): in a pane whose width animates Compose measures the final and the
  current width, and Material's group leaves out other items in each, which crashed the start
  screen in landscape.
- Button groups of icon buttons (`ButtonGroupItems.kt` of `core:design`): Material's 12.dp lie
  between the visible containers, the touch targets take no room in the group (48.dp targets
  of narrow 32.dp buttons would leave 16.dp at least): Compose's hit test extends small
  targets to 48.dp anyway and gives a touch in their overlap to the nearer button, each keeps
  about 46 x 48.dp of its own. Items go in with `animatedItem` (the pressed one grows by
  Material's ratio, its neighbours give way), icon buttons size themselves with
  `smallIconButtonSize(width)`: in an item they fill the width the group animates (Material's
  `TooltipBox` passes no minimum width on, so the button kept its size while only its slot
  grew), on their own they keep the 48.dp room; overflow indicators go in
  `ButtonGroupOverflowIndicator` (own width, hidden from screen readers until the group shows
  it: the web announced the unplaced indicator as empty button). The outer edges of the top app
  bar's group keep the room of single buttons (`touchTargetRoom`), so they sit where single buttons
  would; in list items single buttons take no such room, so `ItemButtons` keeps none either and its
  menu button ends where `ListItemOverflowMenu` does.
  The top app bar's actions are such a group too (`SegmentedListScreen(actions:
  List<AppBarAction>)` plus "Reload" and the overflow menu); a menu button in a group wraps
  button and popup in one `Box`, the popup's anchor would be an item of its own.
  `ConnectedButtonGroup` centers its overflow indicator in the touch target height of its toggle
  buttons: the group lines its items up at the top, so the smaller indicator sat higher.
- Several actions at the end of a text field: `TextFieldActions` with `fieldActionSize()` on each,
  the narrow size and 12.dp between containers of a button group. Material's text fields expect one
  trailing icon and no button group, so it is a plain row; a single action keeps its 48.dp.
- Overflow menus: `AppBarMenuItem(checked = ...)` is a checkable item (check mark while on, the
  menu stays open, `ToggleOn`/`ToggleOff` haptics), e.g. the shopping mode's auto sync.
  `AppBarMenuItem(selected = ...)` is one of several choices, the current one selected
  (Material's `SelectableDropdownMenuItem`), choosing closes the menu, e.g. the calendar's views.
  `OverflowMenuPopup(above = true)` opens a menu above its button, e.g. in a floating toolbar.
- Everything clickable shows hover, press and focus: no `indication = null` on what the user
  sees as a button (`ripple(focusRingShape)` for clipped shapes, `docs/design.md`); own drawings
  show what the mouse is over (the price chart's point, the spendings donut's slice, `sliceAt`),
  the start layout's drag handle has Material's hover layer. Focusable own drawings show
  Material's focus ring through `indication(source, ripple(focusRingShape = ...,
  enablePressIndication = false, ...))` on the `focusable(interactionSource = source)`, which
  draws it only for focus (price chart, spendings donut).
- Texts to read are selectable, so a mouse or keyboard copies them (double and triple click,
  Ctrl+A and C, the text's context menu): `SelectionContainer` around `FormattedText` (its link
  buttons excluded with `DisableSelection`), a recipe's preparation, the product description of
  the product overview, the descriptions of the chore and battery cards and the equipment's
  notes. Never around clickable items, whose tap would turn into a selection; new reading texts
  get one too.
- Keyboard shortcuts: `KeyboardShortcutEffect(action, label)` while a screen is shown,
  `FloatingToolbarIconButton(shortcut)`, `FloatingToolbarWithFab(fabShortcut)`; the table and rules
  are in `docs/focus.md`. Ctrl+Z undoes what the newest snackbar offers to undo (`isUndoSnackbar`,
  its action is `action_undo`).
- Context menus: a right click (two finger tap on a trackpad) on a list item opens the menu of
  its three dots button where the pointer is, the menu key or Shift+F10 opens it at the item's
  start (`rememberContextMenuState()`, `Modifier.contextMenu(state)` on the item and the same
  state in `ListItemOverflowMenu(contextMenu)`; `ItemButtons(contextMenu)` shows its buttons'
  actions first, then its menu; `ContextMenuPopup` for other menus). The menu turns at the
  window's edges (`contextMenuPosition`). The whole right click is consumed, so it neither taps
  nor swipes the item. Every new list item with a menu gets one.
- `SegmentedListScreen(body = ...)` replaces the list for screens that lay out and scroll
  themselves (parts that stay, pages sideways, e.g. the calendar); `ScreenBodyPadding` gives the
  bar's height and the padding a list would have.
  `ListItemMenuButton` is a narrow standard icon button of its own with such a menu, the choices of
  one action, e.g. the meal plan day's "Add" (recipe, product, note, copy the day).
- Time fields like Grocy's time inputs ("HH:MM") get `TimePickerButton` (`core:forms`,
  Material's time picker), dates `DatePickerButton`.
- `insetItem`/`insetItems(animate = true)` (with keys) apply `animateItem`: items fade in and
  out and move to their new place with the default spring, e.g. between groups.
- Chips: `LocalChipSize` (`core:forms`) provides `ChipSize.LARGE` for field and filter chips
  readable at arm's length (title medium, 40.dp high, 20.dp icons), e.g. the shopping mode.
- `rememberFullscreenController()` (`core:ui`) is Grocy's "Expand to fullscreen": on Android
  the system bars hide until swiped in and, from Android 14 in split screen or a desktop window,
  `requestFullscreenMode` fills the display (`requestsFullscreenMode`); browsers use the
  Fullscreen API, which only works in a click, so `enter()` runs in the click and again when the
  screen opens (Android after recreation), `exit()` when it leaves. Equipment's fullscreen and
  the recipes' preparation mode use it.
- `rememberDocumentPrinter()` (`core:ui`) prints like Grocy's pages with the browser, the
  system's print dialog also saves as PDF: `printHtml` for documents the app builds (Android: a
  `WebView` without JavaScript or file access hands its print adapter to `PrintManager`; web: a
  hidden `iframe` of the app's origin, sandboxed without scripts, `srcdoc` and `print()`),
  `printPdf` for a PDF as it is (Android: a `PrintDocumentAdapter` that writes the bytes; web: the
  same frame on a blob of the type PDF). Saved as PDF it is named after the title
  (`printFileNameOf`).
- Links open beside the app while it shares the screen: `MainActivity` provides
  `AdjacentUriHandler` as `LocalUriHandler`, which adds `FLAG_ACTIVITY_LAUNCH_ADJACENT` in split
  screen, free windows and on desktops (`viewIntentFlags`, `core:ui`), e.g. Grocy's API keys page
  next to the login form. `rememberFileOpener()` (`core:ui`) opens a file in another app the same
  way: Android writes only the latest one to `cacheDir/opened/` (`cacheFileNameOf` keeps a
  server's name from leaving it) and hands it over through the `.pictures` `FileProvider` with
  read permission; browsers open only PDFs, as blob of their type in a new tab.
- Handles that move a border sideways (the panes' drag handle, `SplitColumns`) show
  `Modifier.resizeCursor()` instead of `clickCursor`: Android's double arrow, the hand in
  browsers, whose arrows Compose cannot show.
- Zoom (`core:design`): `rememberZoomState()` and `Modifier.zoomable(state, panWithOneFinger)`
  before the content's `graphicsLayer` (scale and offset from the state). Two fingers and a
  trackpad's pinch zoom and move, Ctrl and the wheel zoom around the mouse, a double tap zooms
  to 2x at the tap or back, Ctrl+Plus, Ctrl+Minus and Ctrl+0 (`ShortcutAction.ZoomIn`,
  `ZoomOut`, `ZoomReset`, in the list of shortcuts while a zoomable view is shown, also `=` and
  the number pad's keys); 1x to 4x, the point under fingers or mouse stays where it is, zoomed
  in a mouse drags the content under the grab cursor; saved across rotations and kept within
  the window when it changes size. The PDF and the picture viewer use it.
- `PictureViewerDialog` (`core:forms`): a picture over the whole window, uncropped and
  zoomable (one finger moves it once zoomed), a close button and Esc or back close it. It shows
  the picture the screen has in its first frame and downloads a sharper one where the window is
  wider than the stored picture (`viewerPictureWidth`, at most 2400 px), only for as long as it
  is open; offline it keeps the stored one. A tap on a recipe's picture on its card, on a
  product's picture in its overview and on the shopping list opens it ("Show picture").
- `PdfDocumentView` (`core:ui`): a PDF in a bounded height that scrolls on its own. Android renders
  its pages with `PdfRenderer` (`zoomable`, one finger scrolls; temp file gone once opened; two
  pages side by side where a book posture's fold divides it, `pagePairs`), browsers use their viewer
  in an `iframe` on a blob that is always of the type PDF (it shares the app's origin, so it must
  never run as a page) that lies above all of Compose: `isCovered` hides it while a menu, dialog or
  snackbar is open (`SegmentedListScreen(onMenuExpandedChange)`, `AppMenu.isDialogOpen`); without a
  viewer (`navigator.pdfViewerEnabled`) `onFailed` lets the screen offer the download.
  `rememberFilePicker(mimeType)` chooses any file.
- Drag and drop (`core:ui`): `fileDropTarget(mimeType)` and `imageDropTarget` take one file
  dragged onto an element from another app (Android, with the permission the dragging app grants,
  `requestDragAndDropPermissions`, given back once read) or the desktop (browsers), wherever a
  picker chooses one: the product and recipe picture, the equipment manual, the settings backup.
  Touch drags start with a long press, mouse drags at once. `DropTargetState` follows the drag:
  `dropHighlight` outlines the target in primary while a file is above it, `message(hint)` says
  what dropping does and afterwards why a drop was refused (several files, unreadable), shown
  in the target's text with a polite live region, so it never relies on the outline alone.
  Pictures are prepared like chosen ones. `fileDragSource` drags a file out into other apps on
  Android (written ahead to `cache/shared/`, only the latest kept, shared through the
  `FileProvider` of `apps/shared` with `DRAG_FLAG_GLOBAL_URI_READ`); browsers take no files out
  of a canvas, so it does nothing there (the picture of a product's overview and of its picture
  dialog, the manual's download button). `textDragSource(text)` drags plain text
  (`DRAG_FLAG_GLOBAL`): a shopping list row as "amount unit product – note" after a long press
  by touch or stylus, not with a mouse, whose drag swipes the row.
- Pictures (`ProductThumbnail`, `RecipePicture`) go through `rememberPicture` (`core:forms`): it
  keeps decoded pictures by file name in an LRU cache of 64 MB for the whole app, so a screen
  opened again shows them in its first frame (Grocy gives every upload a new name, a name never
  shows an old picture), and decodes new ones off the main thread where there is another one.
  On Android the phone apps empty it once no screen is visible (`onTrimMemory` from
  `TRIM_MEMORY_UI_HIDDEN` on, `trimAppMemory` in `apps:shared`), so the app holds no cached
  bitmaps in the background, where Play limits them (200 MB, 400 MB cached).
- `KeepScreenOn(enabled)` (`core:ui`): the window's `keepScreenOn` on Android, a screen wake lock
  in browsers that offer one (requested again whenever the page becomes visible).
- Font is Google Sans Flex from Compose Resources. On web fonts load async;
  `rememberResourcesReady()` (also every string and icon: browsers load them asynchronously, so a
  new screen would fill in its texts while sliding in) gates `onContentReady`, which removes the
  Android splash / the HTML `#loading` element.
- `LocalPointerKind` (`core:design`, provided and tracked by `GrocyApp` with
  `trackPointerKind`): whether the user works with a mouse or trackpad right now. It starts with
  the device (`(pointer: fine)` in browsers, `FEATURE_PC` on Android) and follows the pointer of
  the last press or wheel turn; hover moves do not count, browsers emulate them after a tap.
- `ScrollableAlertDialog` closes on a tap beside it through `detectTapGestures`, not
  `clickable`, which would merge the dialog's pane title into one node (the web throws).
- "Recommend" (`rememberRecommendAction`) opens the system share sheet; where there is none
  (desktop browsers on Linux, `isTextSharingAvailable`) it shows `AppDialog.RECOMMEND` with the
  text and "Copy to clipboard" (`plainTextClipEntry` of `core:ui`).
- `GrocyApp` draws a `surfaceContainer` background below all screens, so fading transitions never
  show the window or page behind them. On the web `SystemBarAppearance` also sets the page
  background to `surfaceContainer`.
- System bars of the installed web app (Chrome on Android): a page cannot draw behind them, not
  even with `viewport-fit=cover`. Chrome paints the status bar in the page's `theme-color`, so
  `SegmentedListScreen` reports its app bar color (`StatusBarColorEffect`, the same
  `lerp(surfaceContainer, surfaceContainerHighest, FastOutLinearIn(collapsedFraction))` the large
  app bar uses) and `StatusBarColorRequests` writes the newest screen's color into the meta tags
  (`surfaceContainer` without app bar). The gesture bar takes the manifest's `theme_color`, which
  has no dark variant; `manifest.webmanifest` therefore has none, so the bar follows the
  system's light or dark mode. Never add `theme_color` back.
- Keyboard: `WindowInsets.keyboard` (`core:design`) is `WindowInsets.ime` on Android (edge-to-edge
  plus `adjustResize`, animated frame by frame). On the web `observeBrowserKeyboard` (called in
  `main()`) measures it from the visual viewport, without animation: Chromium and Firefox shrink the
  page above the keyboard themselves (`interactive-widget=resizes-content`), so nothing is covered
  and the app lays out anew; Safari only shrinks the visual viewport, the covered part applies at
  once. Browsers expose no keyboard animation; an own one (the old VirtualKeyboard API with
  `overlaysContent`) never matched it and let the page background flash above the keyboard, so never
  add one back. `SegmentedListScreen` pads the list by the keyboard and puts only the uncovered part
  of the navigation bar below the content (`ScreenContentPadding`, read during layout, so animations
  relayout without recomposing).
- Hardware keyboards: plugging one in or out does not recreate an activity
  (`configChanges="keyboard|keyboardHidden|navigation"` on every activity in
  `apps/shared/src/androidMain/AndroidManifest.xml`, checked by `KeyboardConfigChangesTest`), so
  open menus and typed text stay. New activities get the same attribute. Size, orientation, UI
  mode and language stay out of it on purpose: they recreate the activity, whose state must
  survive that anyway.
- Web page (`index.html`): `viewport-fit=cover` and `interactive-widget=resizes-content`; the
  page fills the screen (behind the gesture bar of an installed app) while `#composeApp` is
  fixed inside `env(safe-area-inset-*)`, because Compose on the web knows no window insets.
  Layout and colors of screens and dialogs: see `docs/design.md`.

## Components of `core:design`

- Custom colors (`CustomColors.kt`, `core:design`): only a hue is fixed, nothing else is
  stored. `customColorRoles(hue, primary, spec)` gives its roles `color`, `onColor`,
  `container`, `onContainer` exactly like Material gives primary's: a `DynamicScheme` whose
  palettes are the hue at primary's HCT chroma, in the theme's variant, light or dark scheme and
  contrast level (`ColorRoleSpec`, provided by `GrocyTheme` as `LocalColorRoleSpec`; with the
  wallpaper's colors tonal spot at the system's contrast, `platformContrastLevel`; widgets get
  it from `appColorRoleSpecs`). Hues are harmonized with primary first (`harmonizedHue`).
  `CustomColorsTest` checks that a custom color of primary's hue has primary's very roles in
  every contrast level. Every color outside the scheme is built on it, never on stored tones.
- Colors of states outside the color scheme (Grocy's highlighted rows) come from
  `rememberStatusColors` (`core:design`): positive (green), info (blue), warning (yellow),
  critical (red): custom colors of CAM16's unique hues (red 20.14, yellow 90, green 164.25,
  blue 237.53, the purest of each, no amber or pink), container and on container for areas,
  `color` for small marks such as dots, always together with a text. A color the user chose
  (calendar, `customStatusColorOf`) keeps its harmonized hue and at most primary's chroma, so a
  calm choice stays calm, and takes the filled `color` and `onColor` roles. Gestures on list items
  use `SwipeActionBox` (Gmail's look, the action runs on letting go beyond the threshold, the
  item springs back; passing the threshold ticks, also dragging back below it, letting go is
  silent); every swipe action must also be in the item's menu and its accessibility
  actions.
- Warnings that must not be overlooked: `WarningItem(title, text, onClick)`, a group of its own,
  icon and title in `error` on the item's surface (`DemoServerWarning` is one).
- Changes made offline: `SyncIndicator(sync)` after a row's title (sending muted after 500 ms,
  failed in `error` at once, read as text) and `PendingChangesItem`, the entry to the page of
  pending changes, shown only while something waits or was not sent.
- A picture or other clipped content with padding inside an item gets corners concentric with
  the item's: `SegmentedListDefaults.contentShape(index, count, ...)` (`ConcentricShape`, each
  corner `max(item radius - padding, 0)`, on its own, since segmented items have different
  radii per corner; a null side is no edge of the item, e.g. text below a picture). Never a
  fixed `MaterialTheme.shapes` there.
- Reuse components from `core:design` (`SegmentedListScreen`, `segmentedGroup`,
  `SegmentedContainer`, `AppBarIconButton`, `InsetLazyColumn` + `insetItem` with max width 640.dp,
  `RoundedTextField`, `ConnectedButtonGroup`, `NavigateBackButton`, `HapticTooltipBox`,
  `TextDialog`, `FormattedText`, `FloatingToolbarWithFab` + `FloatingToolbarIconButton` for the
  floatingToolbar slot of `SegmentedListScreen`, or `FloatingToolbarWithFabMenu` whose FAB opens
  Material's FAB menu (`ToggleFloatingActionButton`, the items in a popup above it, their end at the
  FAB's end, `fabMenuPosition`; the popup stays composed so the items animate, focusable only while
  open: back, Escape and a tap outside close it; Material's tertiary set, `fabMenuColors`, whose
  closed FAB is the vibrant toolbar's). Either lies in that slot with its bar 16 dp above the bottom
  (and the last item 16 dp above the bar: Material lays a toolbar with FAB out 80 dp high and
  centers the 64 dp bar in it, so the layout lies 8 dp lower; it hides while scrolling down only in
  windows of compact height below 480 dp, a phone in landscape, `hidesToolbarOnScroll`; snackbars
  never cover it: they lie 16 dp above it (a snackbar brings 12 dp margin; a pane's toolbar lies the
  margin higher, `snackbarSpace`) and follow it while it slides out and back in, `snackbarLift`;
  `ScreenSnackbar` spans one of two panes up to that margin, elsewhere it has Material's limit of
  624 dp, which Material's own composable always applies (`snackbarMaxWidth`); `secondContent` adds
  a second list beside the first from 840 dp width, `showsSecondColumn`, laid out like list and
  details: each on its own pane surface, Material's `VerticalDragHandle` in the 24 dp between them,
  `SplitColumns` with the anchors (a column folded away at either edge) and key, screen reader and
  haptic behaviour of the list-detail panes, the chosen width kept across starts on its own
  (`LocalSplitLayout` from `PaneLayoutRepository.splitColumnsWidth`, every screen starts at the last
  one); a vertical fold of book posture fixes the split, one column per half without the handle, a
  horizontal one of tabletop posture puts the second list on the upper half and the first on the
  lower one, `SplitRows`; `WindowFold`, `currentWindowFold`, `hingeSplit`), `SegmentedSwitchItem`,
  `SupportingLines` for every multi-line supporting content in lazy lists (Material sizes items by
  the slot's baselines, a reused column kept those of its former line count, so items stayed too
  high), `SupportingBulletList` for a text with a bulleted list in that slot (wrapping lines;
  `FormattedText`'s lists bring paragraph spacing a list item does not want),
  `SearchableDropdownField` for every choice of objects, a combobox like Grocy's pickers: the text
  is the value (a text naming an option chooses it, an empty one chooses nothing, other text shows
  "Choose an entry from the list" once no suggestion is open, except in product pickers
  (`submitsTextOnLeave`), which ask what it means, and is reported through `onUnmatchedChange`, so
  forms refuse to save); the menu only suggests (fuzzy, no check marks, optional fields offer
  "None"), typed text survives rotating, folding and new window sizes (`DropdownTextState`, saved
  with the text), opens through its arrow or while typing and closes on a choice or once the text
  names an option completely; a tap on the field or its trailing action (scan) only focuses, the
  arrow never does (choosing needs no keyboard). Typing is only for `searchable` pickers, like
  Grocy's comboboxes: products, recipes, the chore and battery to track and every picker taking
  codes (`onSubmitText`); the others are Grocy's selects (users, locations, units, categories,
  ...): read only, no cursor or keyboard, a tap anywhere on the field except its buttons opens all
  options, the choice keeps the focus there. Its menu is one expressive menu group in a
  `DropdownMenuPopup`, not `ExposedDropdownMenu`, whose old menu padding sits outside the scrolling
  and cuts the items off, and no `ExposedDropdownMenuBox` either: it focuses the field whenever its
  menu opens), units of text fields go in the `suffix` slot of `RoundedTextField`.
  `SegmentedSwitchItem` is Material's checkable segmented item: while on it takes the selected shape
  and color (`secondaryContainer`) of the segmented defaults. Clicks trigger `haptic.confirm()`.
  `HapticTooltipBox` puts its modifier on an outer `Box`, because Material's `TooltipBox` loses
  parent data such as `align`. Tooltips show on long press, mouse hover and keyboard focus, never
  after a plain tap or click: Compose on the web focuses a clicked button, so `TooltipPressTracker`
  tells a pointer focus (`TooltipTrigger.PointerFocus`) from keyboard focus and long press. Focus
  counts as keyboard focus only while the keyboard is in use (`rememberKeyboardInput`: Android's
  input mode, on the web the last of `keydown` and `pointerdown`), because a screen opened by a
  click focuses its first button (the back button) by itself.
- Grocy's question marks (`data-toggle="tooltip"` next to a label, the `hint` of its number, date
  and object pickers) are `HelpButton`s (`core:design`): an icon button (`ic_rounded_help`,
  `onSurfaceVariant`) with Material's `RichTooltip` (the field's label as title), a container
  without caret like Material 3 Expressive's rich tooltips, at least 16.dp from the window's sides
  (`HelpTooltipPosition`; Material's placement let it touch them). Items take them as `help`:
  `TextItem`, `DateTextItem`, `DropdownItem` (`SearchableDropdownField`), `ChoiceItem`,
  `SegmentedSwitchItem` and the number picker of Grocy's settings. Where it sits: in fields the
  first of the actions at the end (nested action rows join its row), in switch items before the
  switch, in `ChoiceItem` at the end of the headline without making it higher (`lineHeight`); it
  costs no height anywhere. Its size: always a narrow small button, like the actions of fields
  beside it (an extra small one looked odd beside them and on its own). A field that is a button
  (dates) keeps its click away from the help (`fieldEndOf`), its calendar icon after it opens the
  picker itself. A tap or click opens the tooltip until a tap beside it or on the button again,
  mouse or stylus hover shows it while hovering (a click keeps it), keyboard focus shows it while
  focused, Escape closes it (`HelpTooltipToggle`); screen readers hear it open, Material's tooltip
  is a live region. `help` is for Grocy's help texts and other explanations of what a field does;
  `hint` stays for what the user must see without asking: what an entered value means (conversions,
  the schedule), why a field is off, warnings, input formats while typing. The app's own settings
  keep their descriptions as supporting text like Android's settings, Grocy's settings pages use
  help buttons like Grocy.

## `FormattedText` markup

Long texts (changelog, licenses) are files in `composeResources/files/`, rendered by
`FormattedText`, which has its own markup: paragraphs split by blank lines, `#` headlines
(`#_` for tabular numbers), `__` subtitles, `**bold**` / `<b>`, `=> ` / `> ` link lines,
`? ` note and `! ` warning boxes in the size of the surrounding paragraphs (`bodyMedium` in
dialogs), `?- ` / `!- ` boxes with small text (`bodySmall`).

## Snackbars

Only one snackbar shows at a time and the newest replaces it at once, as Material asks and Android's
own snackbars do. `SnackbarHostState.showSnackbar` would wait in line, so screens call
`showNewestSnackbar` (`core:design`) and event loops use `collectLatest`, whose next event also ends
the wait for an "Undo" result. What belongs together is one message, e.g. a booking with Grocy's
warning about it (`BookingNote`) below its "Undo". `ScreenSnackbar` can be swiped away to either
side
(Material's `SwipeToDismissBox`), screen readers get the host's dismiss action.
