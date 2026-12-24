# Screen and dialog design

Binding layout and color rules. `SegmentedListScreen`, `segmentedGroup`, `SegmentedContainer`,
`ScrollableAlertDialog` and `AppBarIconButton` of `core:design` apply all of them; build with
those instead of raw Material components.

## Screens

- The background is `surfaceContainer`. Nothing but group titles and text fields with their
  supporting text sits directly on it; all other content (text, values, buttons, switches) lives
  in Material 3 Expressive segmented list items, grouped logically, 16 dp between groups.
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

## Text fields

Material 3 Expressive's text fields (`RoundedTextField` of `core:design`), one variant for every
form. `TextFieldsTest` checks the rules that the sources show.

- Filled look: Material's rounded shape (12 dp), the label inside, the item color `surface`
  (Material's own container color would vanish on our background), no line. Focused a 2 dp
  `primary` border, in an error the `errorContainer` with border, label and icons in
  `onErrorContainer` (`error` is too weak there in higher contrasts) and Material's error icon as
  the field's first action; the error's text below stays `error`. Technically an
  `OutlinedTextField` whose border only shows then; `RoundedTextFieldTest` keeps the borders at
  3:1 in every appearance.
- A field stands on its own, never in a `SegmentedContainer`; only the group's other items
  (switches, choices, chips, list items) are segmented, each run of them on its own. Forms build
  their groups with `GroupItems` of `core:forms`: `fieldItem`, `rowItem` and `connectedFields`.
- At least 20 dp from a field to what follows: the field keeps the line of its supporting text
  free even while empty (`FieldPlacement.reservesSupportingLine`), so a hint or an error fills it
  instead of moving the form; rows keep the same distance to a field after them.
- Hint and error are Material's supporting text below the field, an error replaces the hint.
- What belongs to a field (a camera, the price's per unit or total) is a container of its own
  right below it.
- Connected fields: 2 or 3 that belong together and follow each other, 4 dp corners between
  them, a hint only on the last and errors of one line. Errors of numbers, dates with time and
  the login's headers are too long, such fields stay on their own. Connected are first and last
  name (user), the units of a conversion, a product's default and consume location, store and
  location (purchase, stock entry), purchased and due date (stock entry), due, category and
  assignee (task), a unit's name and plural, the two objects of a merge, a proxy's host and port.
- Number fields of Grocy's number pickers have minus and plus as their last actions, narrow icon
  buttons without a container, and step with the arrow keys (`NumberStepperActions`).
- Required fields, those Grocy's validation needs while they are shown, carry Material's asterisk
  after their label (`required = true`, `FieldLabel`, also the headline of chips or a switch);
  screen readers say "Name, required". The form explains it once at its top, a dialog like its
  message (`RequiredFieldsNote`), only while a required field is shown. A userfield is required
  when it is mandatory. Settings save at once and have no asterisk; neither has "product or
  note" of a shopping list item, one of which is enough.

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
