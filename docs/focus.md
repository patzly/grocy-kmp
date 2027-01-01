# Focus, keyboard and scanner

Binding for every screen, dialog and field. The goal: a user works through a form with as few
extra taps as possible. It follows Grocy's web forms (`public/viewjs/*.js`) where they work, and
Android's and Material's guidance on top: the keyboard opens by itself only where typing is the
main task, and everything works with a hardware keyboard and a mouse.

The pieces: `FormFocus`, `rememberFormFocus`, `AutoFocusEffect`, `FormTextField`,
`SearchableDropdownField` (`core:design`), `ScannerFieldState` (`core:forms`),
`ScannerFormsRepository` (`core:data`).

## When a form opens

- **New object:** the first field the user types into takes the focus, usually the name, as in
  Grocy.
- **Editing:** nothing in master data forms (the user may only want to look). Where an edit is
  usually about one value, that value takes it: the amount of a shopping list item, an
  ingredient, a meal plan entry, a stock entry.
- **A choice or date first:** nothing, unless it is the only input. A form whose number follows
  choices focuses the number once they are made.
- **Screens without input** never open the keyboard, and a search or filter that is not open
  takes no focus.

`autoFocus` acts once per opened form, across scrolling and rotation, and waits for the window's
focus, without which a dialog would not get its keyboard. Every focus a form asks for
(`FocusRequestEffect`) also waits until its screen has scaled in (`LocalIsScreenEntering`, set by
`GrocyNavDisplay`): Android draws the handles of a selected number in windows of their own, which
do not follow the screen's scaling and flickered on every frame of it.

## Scanner or keyboard

Forms whose first field can be scanned (the four stock bookings, shopping list item, recipe
ingredient, meal plan product, barcode dialog, chore and battery tracking) remember per form what
the user entered with last (`ScannerForm`):

- The form opens with the scanner and no keyboard if the scanner was used last, else with the
  focus and the keyboard in the field, already in its first frame.
- Opening the scanner closes the keyboard, which would cover the camera; closing it focuses the
  field.
- A scan closes the scanner and moves on to the amount, with the keyboard; the next empty form
  opens with the scanner again. Scan mode keeps it open. Where everything after the scan is prefilled (chore and
  battery tracking) nothing takes the focus: one tap on the FAB books.
- Tapping into the field while scanning means the keyboard: the scanner closes, and that is
  remembered.
- Opened to scan (the stock overview's scan menu, the start screen's FAB): the form scans this
  time whatever was remembered, and its scans change nothing remembered.
- A form opened with its value (a preset product, an edited item) needs neither and changes
  nothing remembered.
- A code that needs an answer (Grocy's "Create or assign product") closes the scanner until it
  is answered.

A new form with a scanner adds a `ScannerForm` entry and gets its state from
`ScannerFormsRepository.fieldState`.

## Going through a form

- Single-line fields have `ImeAction.Next`; multi-line fields keep Enter for line breaks.
- The last field the user usually changes has `isLastField = true`: its action is `Done` and
  submits. What follows it is prefilled or optional (Consume from the amount, Purchase from the
  price). With userfields the last userfield is the last field. Outside a form `isLastField`
  closes the keyboard.
- A number's text is selected when it takes the focus, so typing replaces it.
- A picker's keyboard action takes the best suggestion and goes on. A suggestion tapped while the
  field has the focus goes on too; a choice through the arrow leaves the keyboard closed.
- A chosen product moves on to the amount; without a product the focus stays in the field.
- A typed name that matches an option chooses it but the focus stays, so longer names stay
  reachable ("Cucumber" besides "Cucumber Lidl", issue #37); the suggestions stay open while
  other options contain it. Only a choice moves on (`onChosen`): tapped, taken by the keyboard's
  action or Enter, also the typed name confirmed by them.
- What appears once the product is known (the stock pages' chips) must not take the focus away:
  the items of a group after it need a key (`fieldItem(key = …)`), else they are kept by their
  place, composed anew and lose the focus and the keyboard.
- The keyboard's action of an amount goes past its unit while one is chosen, which rarely
  changes (`KeyboardPass`): stock bookings, recipe ingredient, meal plan product, barcode. Tab
  and taps still reach the unit. The shopping list item's amount is its last field anyway.
- A barcode reader types like a keyboard and ends with Enter: pickers taking codes handle it
  like a scan (`onSubmitText`). Built-in scanners sending broadcasts reach the field through
  `ExternalScanEffect` (`docs/architecture/scanner.md`).
- After "Cancel" in Grocy's "Create or assign product" the field takes the focus back with its
  text selected.

## Submitting

- The FAB and a dialog's button call `FormFocus.submit`, so every way to submit behaves alike.
- A refused submit focuses the first invalid field, also outside the composed part of a long
  list. Errors must set the field's `isError`, which is how it is found.
- After a booking the form starts over at the top, with the scanner or the focus in the field.

## Hardware keyboard and browser

- Enter submits like in Grocy's forms, except where the field uses it: a picker takes its
  suggestion first.
- Amount fields with a stepper calculate: "2 × 1,5 + 3" (plus, minus, times, divided by,
  brackets, either decimal separator) becomes its result on Enter, the keyboard action or leaving
  the field; saving reads a calculation still in a field as its result (`parseNumberInput`).
- "Prices without decimal separator" (behavior setting, off; issue #35): price fields
  (`TextItem(priceDecimals = …)`) take the last digits as Grocy's decimal places of price inputs,
  like a cash register: typed digits come in from the right ("8" 0,08, "85" 0,85), the field
  always shows the price it saves, a typed separator changes nothing and a calculation stays as
  typed. Prices the app sets get all their places ("2" becomes 2,00), so digits after them count
  as cents too. Grocy has no such mode; it is opt-in since "2" means 0,02 with it.
- Arrow up and down step a number field with a stepper like its minus and plus, within Grocy's
  range; with Shift, Ctrl, Alt or Meta they keep their usual meaning.
- In multi-line fields Ctrl or Cmd with Enter submits.
- Tab reaches every control in order. Never make a control unfocusable to skip it; touch input
  skips buttons by itself.
- A picker is a combobox: arrow down opens and moves through the suggestions, arrow up back,
  Home and End jump, Enter takes one, Escape closes them. The focus stays in the field.
- Escape and back close an open camera first, then leave the form. Escape closes the search.
  Unlike the camera button, that is no choice of the keyboard: the field stays closed and the
  form still opens with the camera next time.
- List and detail beside each other are one focus group each: F6 or Shift+F6 moves between them.

### Shortcuts

| Keys | Action | Where |
| --- | --- | --- |
| Ctrl+F | Search | lists with a search |
| Ctrl+N | Add | lists whose FAB adds; a FAB menu opens |
| Ctrl+S | Save or book | forms, also from their fields in dialogs |
| Ctrl+R, F5 | Reload | screens with a reload |
| Ctrl+Z | Undo | while a snackbar offers "Undo" |
| K, J, T | Previous, next, today | calendar and meal plan, outside text fields |
| F6, Shift+F6 | Other pane | list beside detail |
| Ctrl+/ | List of shortcuts | Android also shows the system's list |

Cmd works like Ctrl. A screen adds a shortcut with `KeyboardShortcutEffect` (or the `shortcut` of
`FloatingToolbarIconButton`, `fabShortcut`) while it is shown, labelled like its button; every new
frequent action gets one. Of two panes the focused one takes the keys, else the detail. Focused
text fields keep Ctrl+Z, C, V and A; redo stays with them, Grocy has no redo of bookings.

## Choosing the keyboard

- Numbers `KeyboardType.Decimal` or `Number`, addresses `Uri`, `autoCorrect = false` for codes.
- Dates use `DateTextItem`: a button for Material's date picker by default, Tab stops on it and
  a refused submit opens its picker. With "Enter dates with keyboard" it takes digits only, the
  separators are shown, not typed. Due dates also have a scan button (`scanDueDate`).
- Like Grocy's "MMDD" shorthand, four digits in a date without time are day and month in the
  language's order (month first where the year is), the next such date from today on; leaving
  the field shows its year. Unlike Grocy, today counts as coming, not as passed.
- Secrets use `FormSecureTextField` with `ContentType.Password`, new passwords
  `ContentType.NewPassword`, so password managers help.
- Stylus handwriting (Android 14+) works in every Compose text field. To keep it, input always
  goes through `FormTextField`; `readOnly` only for fields that are buttons. An area that looks
  like a field and opens one gets `Modifier.handwritingDetector`.

## Checklist for a new form or dialog

1. Which field does the user type into first, and does typing come first at all?
2. Inside a form, provide `LocalFormFocus` (`ObjectFormScreen` and `FormDialog` do) and submit
   through it.
3. Which field ends the keyboard's way (`isLastField`)? Check it by hand.
4. Can the first field be scanned? Use `ScannerFieldState`.
5. Does a chosen value have an obvious next field? Move the focus there.
6. Do all errors reach `isError`?
7. Can a stylus write into every field?
8. Test the logic that decides this (`ScannerFieldStateTest`, `keyboardEndField`).
