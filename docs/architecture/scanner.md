# Scanner

## Barcode scanner

- One component for the whole app: `BarcodeScanner(onBarcodeScanned, formats, shape, paused)`,
  always an item of a group with its segmented shape, never on the background. A 16:10 rectangle
  of at most 240 dp height, with its own background, permission and error states and the torch.
- Engines implement `BarcodeDecoder`: ZXing (zxing-core on Android, zxing-wasm in browsers) and
  ML Kit (`core:scanner-mlkit`, Play app). All share `ScanResultFilter` (linear codes need two
  equal reads in a row, a code in view is reported once) and `BarcodeFormat`, so they behave the
  same. ZXing on Android also decodes the image turned by 90 degrees for linear codes.
- ML Kit creates its components by reflection; the keep rule in `core:scanner-mlkit` keeps R8's
  full mode from removing them, which crashed every ML Kit client.
- Engine: ZXing is the default. ML Kit needs the unlock key and the user's choice in the scanner
  settings; unlocking never switches by itself. A removed key falls back to ZXing but keeps the
  choice. `GrocyApp` provides the factory, screens only call `BarcodeScanner`.
- Permission: asked only on the scanner's button. Android detects a permanent denial and opens the
  app settings; browsers get a hint for the site settings.

## Android

- CameraX in `EMBEDDED` mode (a TextureView, so the rounded clip works), analysis at 1280x720
  keeping only the latest frame.
- The manifest declares the camera features as optional: the permission alone implies a required
  back camera with autofocus, which would hide the app from Chromebooks and XR headsets
  (`ScannerManifestTest`).
- Preview and analysis follow the display's rotation: turning by 180° keeps the activity.
- Another app holding the camera (split screen) shows a message until the camera is free.
- Start the camera with the provider and camera of one composition (`CameraStartEffect`): reading
  the provider as state paired it with an empty choice ("No camera was found", issue 10).

## Web

A `<video>` from `getUserMedia` (needs HTTPS) lies above the Compose canvas, so its corners are
rounded with CSS and Compose cannot draw over it. Frames are decoded every 120 ms. The
`zxing_reader.wasm` is served by the app, not by zxing-wasm's CDN.

## Cameras and sound

The cameras are listed like the platform's defaults (one back, one front, then every external
one). A switch button goes round them; the kind is kept for the next scanner, external camera ids
are not stored. Plugged cameras update the list at once. On Android the next camera is bound
only once the former is unbound (`CameraStartEffect`): binding both at once fails in CameraX,
which showed as an error at every other switch. The front camera shows mirrored, its
frames are decoded unmirrored. "Sound on scan" beeps on the notification stream, so silent phones
stay quiet.

## Hardware scanners (Android)

- Rugged devices send codes as keystrokes, which every scanner field takes, or as broadcasts.
  With "Built-in scanner" on and the app started, an exported receiver takes the configured action,
  creates a DataWedge profile for Zebra devices (the user's later changes stay) and claims
  Honeywell's scanner, released on stop.
- Control characters are removed and overlong data ignored. The code goes to the newest scanner
  field (`ExternalScanEffect`), so a dialog's field gets it before the screen below; the camera
  may stay closed.
- A code no field takes opens "Open with this barcode" with the scan menu's bookings. The code is
  `@Transient` in the route: never saved or put into the address, so restoring never books again.
- Any app can send the broadcast. That is acceptable: codes only fill a field or open a page the
  user still confirms, and the receiver exists only in the foreground while turned on.

## Due dates

- `TextScanner` reads the due date printed on packages, often in dot matrix. Only ML Kit's bundled
  Latin model (Play app, needs the unlock key); an open engine bundled for FOSS made the APK about
  50 MB larger.
- Every other frame has its dots joined into strokes before recognition; voting combines both.
- `printedDueDateOf` finds the date among the lines: numeric dates, month names of six languages,
  month and year (its last day), digits without separators only after a keyword. It fixes confused
  characters, skips lot numbers, times and phone numbers, prefers dates near keywords like MHD or
  EXP over production dates, and accepts three years back to 25 years ahead. Dots are day first;
  other separators follow the date order, a swappable date asks.
- A date must be read in two of the last five frames, so a misread digit never fills a field.
- The Play app without the key shows the buttons anyway and offers the unlock app; FOSS and web
  show none.
