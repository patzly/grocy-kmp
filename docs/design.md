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

Material 3's text fields in their Expressive style (`FormTextField` of `core:design`), one
variant for every form. `TextFieldsTest` checks the rules that the sources show.

- On pages Material's filled `TextField` and `SecureTextField` with its Expressive settings:
  `TextFieldDefaults.roundedShape`, the label inside the field and `tonalColors()`, whose fill
  (surfaceContainer, the page's own background) is surfaceContainerHighest instead
  (`FormTextFieldDefaults.filledColors`). In an error Material's error colors and its error icon
  as the field's first action.
- In dialogs (`ScrollableAlertDialog` provides `LocalFormFieldStyle`) Material's outlined field
  with `OutlinedTextFieldDefaults.roundedShape`, `tonalColors()` and the label inside. Expressive's
  dialogs keep the outline 1 dp with the focus too, which Material's own `OutlinedTextField`
  cannot (it is 2 dp there), so `FormTextField` builds it from `BasicTextField`, Material's
  outlined decorator and its container with both thicknesses 1 dp. Dialogs connect no fields.
- Fields stand on their own on the background, never in a segmented item. Forms build their
  groups with `GroupItems` of `core:forms`: `fieldItem` (a field), `fieldRow` (two side by side),
  `connectedFields` and `rowItem` (a segmented item, e.g. a switch). Items that follow each other
  form one segmented run with its own shapes, a field between them starts a new one.
- Up to 3 fields that belong together are connected on pages (`connectedFields`): 2 dp apart,
  also side by side, the group's outer corners Material's rounded ones and the inner ones the
  4 dp of segmented items. Only the last line keeps the hint line below it, so fields above it
  show no hint (nor an item below them); an error below one of them takes the room it needs, so
  there are Material's 20 dp again. A row of a connected group goes side by side in the same
  windows as on its own (each field 7 dp wider); a row alone stays 16 dp apart. Connected are
  e.g. the period day, interval and start of a chore, a unit's names and plural forms, the
  product's locations, its default units of purchase, consumption and price, its due days after
  opening, freezing and thawing, a task's name and description, the login's address and key,
  a header's name and value, a transfer's from and to, and the presets of new products.
- Spacing is Material's: at least 20 dp between fields one below the other, so a hint or error
  fits without moving what follows. Every field keeps the room of one line of supporting text
  below it (4 dp and a `bodySmall` line, `FormTextFieldDefaults.Spacing`), which is the space to
  the next field or item. Above a field only 16 dp to the item before it
  (`FormTextFieldDefaults.SpacingAbove`): no hint appears there. A list's group that ends in a
  field leaves its group spacing to the field's hint line, so the next group follows after 20 dp
  too; dialogs keep it, there the line would be cut off at their end. Only the list's search,
  which never shows a hint, leaves it out.
- Two short fields that belong together stand side by side (`fieldRow`), 16 dp apart, when each
  gets its least width at the font size, else one below the other. `MinFieldWidth` (156 dp) is
  for short values with at most one action besides the error's icon: first and last name, sort
  number and time; phone screens fit it. `WideMinFieldWidth` (236 dp) is for a stepper (with the
  error's icon it leaves an amount no room for its label on phones), more actions or longer
  values: amount and unit, servings and section, both dates, store and location, both units of a
  conversion, a unit's two names, sort number and type of a userfield. Both are the 140 and
  220 dp fields had inside an item plus its 16 dp padding, so they go side by side in the same
  windows as then. Long labels, long values and three fields never share a row.
- Hint and error are Material's supporting text below the field, an error replaces the hint.
- A field that opens something on a tap, e.g. a date picker or its choices, shows hover and press
  over the whole field in its shape, its buttons included, while the tap before them opens it
  and they keep their own (`FieldClickArea`).
- A camera that belongs to a field is in an item of its own right below it, up to the item's
  edges in its shape; its messages and buttons stand right on the item.
- Buttons that belong to a field, e.g. unit or total price, http or https, stand without an item
  right by the field on the background (`ConnectedButtonGroup(onBackground = true)`): unchecked
  in the fields' fill surfaceContainerHighest, since Material's surfaceContainer is the
  background itself. Button groups in items are for settings with a headline.
- A choice of its own in a form, e.g. the server type or Grocy's due date type, is an item with
  its title and a radio button item per option (`radioChoiceItems`), so its options line up
  with the items around it. Grocy's selects, e.g. the stock entry label or the default price
  type, are choice fields (`StockLabelItem`, `PurchasePriceTypeItem`).
  An option's explanation too long for a line below it, like Grocy's of the due date types,
  stands behind a question mark at the item's end (`optionHelp`).
- A field's label keeps one line, as Material asks: a tall field with a wrapped label breaks the
  rows on phones. English labels have at most 24 characters (`FieldLabelsTest`), so they fit a
  phone's field in full; a label that needs more context there, e.g. "Opened" for Grocy's
  "Default due days after opened", says its full name to screen readers and in its help
  (`fullLabel`). Translations may be longer; what doesn't fit ends with an ellipsis
  (`FieldLabel`) instead of blocking a translator. Headlines of items wrap. Fields with four
  or more actions, like the product's due days, leave less room: their labels have at most 12
  characters, e.g. "Frozen" with the unit "days" as the field's suffix.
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
