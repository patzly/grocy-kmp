# Screen and dialog design

Binding layout and color rules. `SegmentedListScreen`, `segmentedGroup`, `SegmentedContainer`,
`ScrollableAlertDialog` and `AppBarIconButton` of `core:design` apply all of them; build with
those instead of raw Material components.

## Screens

- The background is `surfaceContainer`. Nothing but group titles sits directly on it; all
  content (text, values, fields, buttons, switches) lives in Material 3 Expressive segmented list
  items, grouped logically, 16 dp between groups.
  Exceptions: the header of the login choice (logo and welcome text), a primary button that ends
  a form at full width, filter chip rows, the calendar's hour labels and weekdays.
- Group titles: `titleSmall` in `secondary`, a heading for screen readers. A heading or
  explanation that belongs to one control goes inside its item, not above it.
- Items use the `surface` container (`SegmentedListDefaults.colors()`), shapes from
  `ListItemDefaults.segmentedShapes(index, count)`; clickable items are `SegmentedListItem`s.
- Clipped content inside an item (a picture with padding) gets corners concentric with the
  item's (`SegmentedListDefaults.contentShape`), never a fixed shape.
- Top app bar: `LargeFlexibleTopAppBar`, `surfaceContainer` while not scrolled,
  `surfaceContainerHighest` when scrolled. Titles keep one line; a title too long for the bar
  runs through like a marquee (`AppBarTitle`).
- App bar actions are `FilledIconButton`s on `surfaceContainerHighest` with `onSurface` content,
  inside a tooltip (`AppBarIconButton`).
- Lists with pull to refresh (start screen, master data, products) and every screen while a mouse
  is used get the small centered bar, always in its scrolled color: a mouse wheel has no gesture
  end the large bar could settle on.
- Two panes: in windows wide enough, every screen is a pane on a `surfaceContainerHighest`
  background with a small bar and a rounded `surfaceContainer` surface below it
  (`docs/features/master-data.md`). A single screen keeps the same look with margins on both
  sides.

## Dialogs

- Dialogs are segmented lists too: `ScrollableAlertDialog` + `ScrollableAlertDialogContent`, an
  optional short `bodyMedium` message in `onSurfaceVariant`, then groups of segmented items in
  `surface`, 16 dp between groups. Only the plain text dialog (`TextDialog`) has none.
- A dialog has at most two buttons. With two actions (Save and Discard), the second takes the
  place of Cancel; tapping outside or back cancels. `DialogButtonsTest` checks every dialog.
- On a foldable in tabletop posture `ScrollableAlertDialog` lies in the lower half, where the
  hands are. Material's own pickers stay centered.

## Focus ring

The keyboard's focus is Material 3 Expressive's inset ring (2 dp `secondary`, inner ring
`onSecondary`), at least 3:1 against `surface` and `surfaceContainer` in every appearance
(`FocusRingTest`). A raw `clickable` on a clipped shape passes the shape:
`indication = ripple(focusRingShape = shape)`. Never `indication = null` on something the keyboard
reaches.

## Haptics

Android vibrates on every tap of a button, item, toggle or menu item. The web app provides a
silent `LocalHapticFeedback`: browsers only offer `navigator.vibrate` at full strength, which
feels like a cheap buzz.
