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

- Material's filled `TextField` with its tonal colors (`TextFieldDefaults.tonalColors()`), not
  changed in any state: the rounded shape (12 dp), the label inside, `surfaceContainer`, no line
  and no border, also not with the focus, which the label and the cursor show; in an error
  Material's error colors and its error icon as the field's first action.
- Fields stand in segmented items (`surface`), like a group's switches, choices and list items:
  on our `surfaceContainer` background a tonal field alone would vanish. Forms build their groups
  with `GroupItems` of `core:forms`, each item one segment: `fieldItem` (a field in an item),
  `connectedFields` and `fieldRow` (fields that belong together sharing one item) and `rowItem`
  (any other item). Only the list's search and a few settings and dialogs without groups put
  their fields in a `SegmentedContainer` themselves.
- Two short fields that belong together stand side by side in their item (`fieldRow`), 16 dp
  apart, when each gets its least width at the font size inside the item's padding, else one
  below the other, connected if they were. `MinFieldWidth` (140 dp) is for short values with at
  most one action besides the error's icon: first and last name, sort number and time; the items
  of phone screens fit it. `WideMinFieldWidth` (220 dp) is for a stepper (with the error's icon
  it leaves an amount no room for its label on phones), more actions or longer values: amount and
  unit, servings and section, both dates, store and location, both units of a conversion, a
  unit's two names, sort number and type of a userfield. Long labels, long values and three
  fields never share a row.
- Hint and error are Material's supporting text below the field in its item, an error replaces
  the hint.
- What belongs to a field (a camera, a scanner) is in the field's item right below it.
- Connected fields: 2 or 3 that belong together and follow each other in one item, 2 dp apart
  like segmented items (`ListItemDefaults.SegmentedGap`), 4 dp corners between them, a hint
  only on the last and errors of one line. Errors of numbers, dates with time and the login's
  headers are too long, such fields stay on their own. Connected (or side by side where they
  fit) are first and last
  name (user), the units of a conversion, a product's default and consume location, store and
  location (purchase, stock entry), purchased and due date (stock entry), due, category and
  assignee (task), a unit's name and plural, the two objects of a merge, a proxy's host and port.
- Number fields of Grocy's number pickers have minus and plus as their last actions, narrow icon
  buttons without a container, and step with the arrow keys (`NumberStepperActions`).
- Required fields, those Grocy's validation needs while they are shown, carry Material's asterisk
  after their label (`required = true`, `FieldLabel`, also the headline of chips or a switch);
  screen readers say "Name, required". The form explains it once at its top, a dialog like its
  message (`RequiredFieldsNote`), only while a required field is shown. It appears after the
  fields that need it, so a form at its top scrolls to it then: the list would keep its first
  field on top, the note pushed out above (`rememberFormFocus` with the list's state). A
  userfield is required when it is mandatory. Settings save at once and have no asterisk;
  neither has "product or note" of a shopping list item, one of which is enough.

## Dialogs

- Dialogs are segmented lists too: `ScrollableAlertDialog` + `ScrollableAlertDialogContent`, an
  optional short `bodyMedium` message in `onSurfaceVariant`, then groups of segmented items in
  `surface`, 16 dp between groups. Only the plain text dialog (`TextDialog`) has none.
- A dialog's subtitle is short (a name, a count, two lines of context at most, like the app
  language's note): a longer explanation is an item of its own above the content
  (`SegmentedHint`), or the subtitle leaves the content little room to scroll.
  `DialogSubtitleTest` checks the subtitles of strings (130 characters in English).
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
