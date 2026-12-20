# Equipment

Grocy's equipment page and form (`feature:equipment`), hidden with `FEATURE_FLAG_EQUIPMENT`.

- A list-detail scene of its own. Grocy selects the first row; the app shows the placeholder
  instead, because opening a manual downloads a file nobody asked for.
- Manuals and file userfields are downloaded when their tab shows and kept while the screen
  lives, not in the database: they can be large, so offline a tab says so with "Retry".
- List chips only with userfield columns (Grocy's table has only the name otherwise). File
  userfields are tabs, not columns, like Grocy.
- Details: Grocy's tabs as connected buttons (manual, notes, a tab per file userfield). It opens
  with the notes when there are some (quick to read, no download), else the manual; Grocy always
  opens the manual. Only what starts like a PDF is shown, everything else can be downloaded. "Open
  with", "Print" and drag out (Android) are in the menu. Book posture shows two pages side by
  side.
- "Expand to fullscreen" is a screen of its own that takes the window to full screen.
- Form: name, notes (an unchanged one keeps its HTML), userfields, the manual (picked or dropped
  PDF, deleted from the menu). A new file is uploaded first under a new name, so the piece never
  names a file the server does not have; the replaced one goes last.
