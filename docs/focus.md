# Focus and keyboard

Binding for every screen, dialog and field. The goal: a user works through a form with as few
extra taps as possible, without switching between keyboard and screen. It follows Grocy's web
forms (`public/viewjs/*.js`) where those work, and Android's and Material's guidance on top: the
keyboard opens on its own only where typing is the main task, everything works with a hardware
keyboard and mouse too.

The pieces: `FormFocus`, `LocalFormFocus`, `rememberFormFocus`, `FocusRequestEffect`,
`AutoFocusEffect` (`core:design`, `FormFocus.kt`), `RoundedTextField`, `SearchableDropdownField`,
`TextItem`, `DropdownItem`, `ScannerFieldState` and `ScannerToggleButton` (`core:forms`),
`ScannerFormsRepository` (`core:data`).

## What takes the focus when a form opens

- **New object:** the first field the user types into (`autoFocus = viewModel.isNew`), usually
  the name. Grocy does this too.
- **Editing an object:** nothing in master data forms, because the user may only want to look and
  the keyboard would cover half of it. Only where the edit is usually about one value, that value
  takes the focus: the amount of a shopping list item, an ingredient, a meal plan entry or a stock
  entry; the servings of a nested recipe.
- **Product forms** (`ScannerFieldState`): see below.
- **Dialog with a choice or a date first:** nothing, unless it is the dialog's only input. A
  picker or calendar button needs no keyboard. Fields with both a value to choose first and a
  number after it focus the number once the choices are made (`ConversionDialog`).
- **Screens without input** never open the keyboard. Never auto-focus a field on a screen whose
  main job is reading, or a filter or search that is not open yet.

`autoFocus` acts once per opened form: `AutoFocusEffect` keeps that across scrolling and rotating,
and waits for the window's focus, without which a dialog would not get its keyboard.

## Scanner or keyboard

Forms whose first field can be scanned (Purchase, Consume, Transfer, Inventory, shopping list item,
recipe ingredient, meal plan product, barcode dialog, chore and battery tracking) remember per form
(`ScannerForm`) what the user entered with last:

- The form opens with the scanner and no keyboard if the scanner was used last, else with the
  focus in the field and the keyboard. It shows that in its first frame, the repository is an
  eager flow.
- The scanner button sets it, and turning on scan mode opens the scanner the same way. Closing the scanner focuses the field, opening it closes the
  keyboard, which would cover the camera.
- A scan means "the scanner": it closes the scanner and the amount takes the focus, but the next
  empty form opens with the scanner again. Scan mode leaves it open and books. Where everything
  after the scan is prefilled (chore and battery tracking) nothing takes the focus: the keyboard
  would only cover the FAB, one tap on which books.
- Tapping into the field while scanning means "the keyboard": the scanner closes and that is
  remembered.
- Opened to scan (the stock overview's scan menu, the start screen's FAB, `opensScanner`): the form scans this time
  whatever was remembered, also after each booking, and its scans change nothing remembered;
  the next normal opening is as before. Only the user's own choice there (the scanner button,
  typing in the field) is remembered as usual and ends the scanning.
- A form opened with its value (a preset product, an edited item) needs neither. It does not
  change what is remembered.
- A code the page does not offer keeps scanning; a code that needs an answer (Grocy's "Create or
  assign product") closes the scanner until it is answered.

The product form's parent picker is not remembered: scanning is a rare extra there, far below the
first field, and must not open a camera with the form.

A new form with a scanner adds a `ScannerForm` entry, gets its state from
`ScannerFormsRepository.fieldState` and passes `onFocusChange = scanner::onFieldFocusChange`.

## Going through a form

- Single-line fields have `ImeAction.Next`, multi-line fields keep Enter for their line breaks.
- The last field the user usually changes has `isLastField = true`: its action is `Done` and
  submits the form (`LocalFormFocus`). What follows it is prefilled or optional. Examples:
  Consume and Inventory from the amount, Transfer from the target location, Purchase from the
  price (`keyboardEndField`). A field before userfields is only last without userfields
  (`viewModel.hasUserfields`), the last userfield then is.
- Outside of a form `isLastField` makes `Done` close the keyboard.
- A number's text is selected when it takes the focus, so typing replaces it (`RoundedTextField`).
  A value set from code while the field may be focused uses `setTextAndSelectAll`.
- A picker (`SearchableDropdownField`): the keyboard's action takes the best suggestion for typed
  text and goes on. Without typed text it changes nothing. A tapped suggestion goes on as well
  while the field has the focus; a choice from the arrow leaves the keyboard closed, the arrow
  exists to choose without it. A picker that is no `searchable` one has no keyboard at all: a tap
  on it opens its options, a choice stays in the field, arrow down opens them from the keyboard.
- Rows a user adds (the login's headers for a proxy) focus their first field when added; the API
  key goes on to them with `Next`, the last row's value submits with `Done`.
- The browser of a login on a proxy (`BrowserLoginDialog`) leaves the focus to the login page;
  back goes back in its history first, then closes it.
- A product picker's value is followed by the amount. `onKeyboardNext` keeps the focus in the
  field while it has no product, because the disabled amount cannot take it.
- A barcode reader types like a keyboard and ends with Enter: pickers that accept codes use
  `onSubmitText`, so a code works like a scanned one, in scan mode too.
- A built-in scanner sending broadcasts (Android, `docs/architecture/scanner.md`) reaches the
  field through `ExternalScanEffect`, which every scanner field adds with the handler of its
  camera scanner, so its code is handled exactly like a camera scan, with the camera closed.
- Product pickers with Grocy's "Create or assign product" ask for text no suggestion contains, also
  when the focus leaves the field (`submitsTextOnLeave`, `docs/features/master-data.md`). After
  "Cancel" the field takes the focus back with its text selected, so typing replaces it.

## Submitting

- The FAB and the dialog's button call `FormFocus.submit`, not the ViewModel's save, so all ways
  to submit behave alike.
- A refused submit takes the focus to the first invalid field, also outside the composed part of a
  long list (`rememberFormFocus(listState)`). `onSubmit` returns false only for invalid input, not
  while saving or loading. Errors must set the `isError` of the field, which is how it is found.
- After a booking the form starts over at the top, with the scanner or the focus in the field.

## Hardware keyboard, browser

- Enter submits like in Grocy's forms, except where the field uses it itself: a picker takes its
  suggestion first, Enter again submits. A number field with a stepper (amounts) calculates what was
  typed first (`TextItem(calculates)`, `calculate` of `core:model`): "2 × 1,5 + 3" with plus, minus,
  times ("*", "×", "·"), divided by ("/", "÷", ":") and brackets, spaces ignored, either decimal
  separator, becomes its result (up to 4 decimals) and the next Enter goes on; a wrong calculation
  shows "Invalid calculation" until the text changes. The soft keyboard's action does the same
  before going on or submitting, and so does leaving the field (without the reject vibration).
  Saving reads a calculation still in a field as its result (`parseNumberInput`, `numberInputPlaces`
  for the decimal places; forms and validations of number input use them instead of `parseDecimal`),
  so "2*3" next to the save button books 6 instead of failing as invalid number. Nothing is
  calculated while typing. In multi-line fields Ctrl or Cmd with Enter submits. All of this comes
  with `RoundedTextField` inside a form.
- A `HelpButton` shows its tooltip while it has the keyboard's focus, Escape closes it; touch
  input passes it like every button.
- What has the keyboard's focus shows the focus ring (`docs/design.md`), touch shows none.
- Beside each other, list and detail are one focus group each: F6 or Shift+F6 goes to the
  other pane, back in a pane the focus is where it was (`docs/features/master-data.md`).
- Tab reaches every control in order. Never make a control unfocusable to skip it on the way,
  touch input skips buttons by itself (`clickable` is not focusable in touch mode).
- The search closes with Escape, its keyboard action only closes the keyboard.
- A picker is a combobox: arrow down opens its suggestions and moves through them, arrow up
  back (from the first one back to the text), Home and End jump while one is highlighted, Enter
  takes the highlighted one, Escape closes the suggestions without leaving the form
  (`suggestionKeyAction`). The focus stays in the field; the highlighted suggestion gets the
  focus state layer, scrolls into view and is announced as the field's state.
- Escape and every other back close an open camera of a scanner field first, like its button
  (`ScannerBackHandler` next to the scanner, also for the date scanners), so the keyboard is
  remembered and the field takes the focus; only then back leaves the form.
- Arrow keys walk through a price chart's prices, Escape clears the shown price.

### Shortcuts

| Keys | Action | Where |
| --- | --- | --- |
| Ctrl+F | Search | lists with a search (their search button) |
| Ctrl+N | Add | lists whose FAB adds (`fabShortcut`), a FAB menu opens |
| Ctrl+S | Save or book | forms with `rememberFormFocus`, also from their fields in dialogs |
| Ctrl+R, F5 | Reload | screens with `SegmentedListScreen(onRefresh)` |
| Ctrl+Z | Undo | while a snackbar offers "Undo" (same as its button) |
| K, J, T | Previous, next, today | calendar and meal plan, outside of text fields |
| F6, Shift+F6 | Other pane | list beside detail |
| Ctrl+/ | List of shortcuts | Android: Meta+/ shows the system's list too |

Cmd works like Ctrl. A screen adds a shortcut with `KeyboardShortcutEffect` (or the `shortcut` of
`FloatingToolbarIconButton`, `fabShortcut`) while it is shown, labelled like its button; every new
frequent action gets one. Of two panes, the one with the focus takes the keys, else the detail
(`handlerFor`). `GrocyApp` handles them at its root, so focused text fields keep Ctrl+Z, C, V and A;
keys that reach no focused element come through `MainActivity.dispatchKeyEvent` on Android and a
`keydown` listener of the page (only what Compose left alone, never in text input) on the web. Redo
stays with the text fields: Grocy has no redo of bookings. The list: Android's Keyboard Shortcuts
Helper (`onProvideKeyboardShortcuts`), in browsers `KeyboardShortcutsDialog`; the app menu shows
"Keyboard shortcuts" with a hardware keyboard. Browsers keep some keys for themselves (Ctrl+N opens
a window in Chrome).

## Choosing the keyboard

- Numbers `KeyboardType.Decimal` or `Number`; addresses `Uri`.
- Dates always use `DateTextItem`. By default it needs no keyboard: the field is a button for
  Material's date picker (with "Clear"), the keyboard's way through the form passes it, Tab
  stops on it, and a refused submit opens the picker of the first invalid date. With "Enter dates
  with keyboard" it is a number field of digits only, the separators are shown, not typed
  (`typedDateSeparators`), and the form's state keeps Grocy's format as soon as the digits name a
  date (`grocyDateOfTyped`). The order follows the language (`languageDateOrder`) unless the user
  chose one, both through `LocalDateInput`.
- Due dates (`DateTextItem(scanDueDate = true)`: bookings, stock entries) also have a scan
  button after the calendar (`TextItem(trailingButton)`, which keeps its click above the
  field's button). It closes the keyboard and opens the camera below the field; a read date fills
  the field and closes it, a date whose day and month could be swapped first asks which one.
- `autoCorrect = false` for what is no language (codes). Pickers and the search turn it off
  themselves.
- Secrets use `RoundedSecureTextField` with `ContentType.Password` for password managers; a
  new password `PasswordItem` with `ContentType.NewPassword`, so they offer to generate one.
- Writing with a stylus (Android 14+) works in every Compose text field without code of ours.
  To keep it: input always goes through `RoundedTextField`/`RoundedSecureTextField`;
  `readOnly` only for fields that are buttons (dates, dropdowns); `KeyboardType.Password` and the
  secure field only for secrets, which the system leaves out of handwriting on purpose. An area
  that looks like a field and opens a real one (a search bar) gets
  `Modifier.handwritingDetector`, the field it opens `Modifier.handwritingHandler()`.

## Checklist for a new screen or dialog

1. Which field does the user type into first? Does typing come first here at all?
2. Inside a form? Provide `LocalFormFocus` (`ObjectFormScreen` and `FormDialog` do), submit through
   it.
3. Which field ends the keyboard's way through the form? `isLastField`, checked by hand: going on
   from the real last field otherwise jumps back to the top.
4. Can its first field be scanned? `ScannerFieldState`.
5. Does a chosen value have an obvious next field? Move the focus there.
6. Do the errors reach `isError`?
7. Can a stylus write into every field (see "Choosing the keyboard")?
8. Test the logic that decides this (`ScannerFieldStateTest`, `keyboardEndField`).
