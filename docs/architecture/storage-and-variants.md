# Storage and variants

## Credentials

- `CredentialStore`: on Android DataStore with values AES-GCM encrypted by an Android Keystore
  key, excluded from backups; on the web `localStorage`, which is all a browser offers. Both use
  `ServerConnectionCodec` (polymorphic JSON: "demo", "api_key", "home_assistant").
- Headers and proxy cookies are stored with the connection and encrypted like the key;
  `toString` masks every secret.
- Sessions: a logout keeps the login so it opens again without typing; only the bin in the
  sessions dialog deletes it. One account per server and user. The watch keeps none. Switching
  logs in anew, because the database holds one server's data at a time.

## Settings

- `SettingsStore`: DataStore on Android, `localStorage` keys prefixed `grocy.` on the web.
  Unknown values of a newer version fall back to defaults.
- The settings models are `@Serializable` for the settings backup, which stores them by property
  name: renaming a property loses that value of older backups.
- Web stores go through `KeyValueStorage`. Blocked or full browser storage must not crash the
  app; values are then kept for the session only.
- Android's handoff to another device sends only the page's `grocy://` link and a SHA-256 of the
  server address, never the address or a secret.

## First login

Above "Own server" and "Demo server" a note says that the app needs an own Grocy server and some
technical knowledge or a hosting provider: many install it expecting a shopping list that works by
itself. It is an item in the usual colors, not a page or dialog of its own, which would only cost
everyone with a server a tap. It opens the help at the answer about hosting (`HostingHelpDialog`).
It shows only without saved sessions. The stores' short descriptions say the same, so that those
people notice before installing.

## Login on a new device (Play app)

Google Play requires the login to move to a new device without a tap (from April 2027). The
credentials file cannot, its Keystore key never leaves the device. `core:restore-credentials`
(closed source) uses Credential Manager's restore key instead:

- The login and sessions are encrypted (AES-256-GCM, key by HKDF-SHA256) with a random secret into
  `files/login_backup.bin`, which goes into the backup. The secret is the user id of the restore
  key, which Play services carry end-to-end encrypted to the new device and give only to this app.
  Without the key the file is worthless. Its test decrypts a fixed literal.
- Every change of the login gets a new secret, key and file. A marker in `noBackupFilesDir` tells
  whether the current login is backed up.
- Restoring logs in right after Android restored the files (`LoginBackupAgent`), or at the next
  start, only when the device has no login. Logging out deletes key, file and marker.
- The client certificate does not move; the start screen warns.
- Test it by hand with Android Studio's "Backup App Data" and "Restore App Data" only; `bmgr`
  does not carry the key.

## FOSS and Play

Behaviour differs through nullable dependencies, never build flags, and closed source code enters
only through `android-play`:

- `unlockChecker` exists only in the Play app: the unlock key section, Play links, ML Kit and the
  due date scanner.
- `additionalBarcodeDecoders` brings ML Kit; `apps:shared` never depends on `core:scanner-mlkit`.
- `appUpdater`: Play's in-app updates wrap the GitHub updater.
- The watch login (`PhoneConnectionPublisher`), the login on a new device (`LoginBackup`) and the
  assistants' AppFunctions exist only in the Play app; FOSS users log in on the watch through the
  phone's keyboard and log in again after moving.
