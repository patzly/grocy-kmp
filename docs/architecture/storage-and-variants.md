# Storage and variants

Credential and settings stores, and the FOSS vs Play variant. Moved from CLAUDE.md.

## Storage

- `CredentialStore`: Android uses DataStore with values AES-GCM encrypted by an Android Keystore
  key (`KeystoreCipher`); the credentials file is excluded from backups. Web uses `localStorage`
  (no secure storage available). Both serialize via `ServerConnectionCodec` (JSON, polymorphic
  `ServerConnection` with `@SerialName` discriminators "demo" / "api_key" / "home_assistant").
- `SettingsStore`: DataStore on Android, `localStorage` keys prefixed `grocy.` on web. Holds
  `checkUnlockKey`, `scannerEngine` (stored by enum name, unknown values fall back to ZXing),
  `scannerForms` (the forms that open with their scanner, enum names joined with commas),
  the appearance, the stock overview's table options (`StockOverviewOptions.of`: unknown
  values of a newer version fall back to the defaults) and the shopping list's
  (`shopping_list_fields`/`shopping_list_grouping`, on the web `grocy.shoppingListFields`/
  `grocy.shoppingListGrouping`), the notification settings and what was delivered
  (`NotificationSettings`, `NotificationDeliveries`). The settings models are also
  `@Serializable`: a settings backup (`SettingsBackup`, `docs/features/settings.md`) stores them
  by their property names, so renaming a property loses that value of older backups.
- `ServerConnection.ApiKey.headers` (headers for an auth proxy) and `proxyCookies` (the cookies
  of a login on the proxy's page in the browser) are stored with the connection, encrypted like
  the API key; `toString` names the headers without their values and masks the cookies. The
  browser of that login keeps no cookies or web storage after it closes.
- Sessions (`CredentialStore.sessions`, `SavedSession`, most recently used first; Android key
  `saved_sessions`, encrypted like the connection; web `grocy.savedSessions`): a logout keeps the
  login so it can be opened again without typing, only the bin of the sessions dialog
  (`AuthRepository.removeSession`) deletes the credentials. An account is unique per server and
  user, every demo counts as one (`SavedSession.isSameAs`). The watch keeps none
  (`keepsSessions = false`), its logout really forgets. Switching logs in anew: the database holds
  one server's data at a time, so it is cleared and downloaded again.
- Web stores access the browser only through `KeyValueStorage` (`BrowserLocalStorage` in
  production, an in-memory one in tests). Blocked or full browser storage must not crash the app:
  values are then kept for the session only.
- `ServerConnection.ApiKey`/`HomeAssistant.toString()` mask the secrets; keep secrets out of
  `toString`/logs.
- Android's handoff to another device of the user (`Handoff`, `docs/features/deep-links.md`)
  sends only the page's `grocy://` link and a SHA-256 of the server's address, never the address,
  a key, a header or a cookie.

## Login on a new device (Play app)

Google Play requires the login to move along to a new device without a tap (zero-tap sign-in
restoration, from April 2027). The credentials file cannot: its Keystore key never leaves the
device, so it stays excluded from backups. `core:restore-credentials` (closed source, only
`android-play`) does it with Credential Manager's restore key instead:

- `LoginBackup` encrypts the login and the kept sessions (`LoginBackupPayload`, JSON) with a
  random 32-byte secret into `files/login_backup.bin`, which the backup rules of `apps/shared`
  take along. The secret becomes the user id of the restore key (`CredentialManagerRestoreKey`,
  WebAuthn JSON in `RestoreKeyJson`, rpId `patrickzedler.com`, which Play services check no
  Asset Links for). Play services carry that key to the new device end-to-end encrypted (cloud
  backup, which needs a screen lock, `E2eeUnavailableException` falls back to device to
  device only) and give it only to this app with the same signature; without it the file is
  worthless. No server checks the key's signatures, the challenges are random bytes of the app.
- Encryption: `AesGcmLoginBackupCrypto`, AES-256-GCM with a key from HKDF-SHA256 of the secret,
  format version byte + 12-byte nonce + ciphertext and tag. Persisted in backups, so its test
  decrypts a fixed literal.
- Every change of the login or the sessions gets a new secret, a new key and a new file, so no
  secret is kept on the device. A marker in `noBackupFilesDir` (SHA-256 fingerprint of the
  payload) tells whether the current login is backed up already; a new device has none, so it
  backs up anew, and a backup file without a marker came from another device.
- Restoring: `LoginBackupAgent.onRestoreFinished` (manifest of `android-play`: `backupAgent`,
  `fullBackupOnly`, `PROPERTY_USE_RESTRICTED_BACKUP_MODE=false` so Android 16+ starts the app
  normally) logs in right after Android restored the files, before the app is opened; Android
  restores the key first. As a fallback `LoginBackup.start` (from `PlayApplication.onCreate`)
  tries at every start until it worked. It only logs in when the device has no login and no
  marker, saves the connection like a login (`authState` then opens the start screen) and joins
  the sessions to the device's own. Nothing is checked with the server, the first refresh does.
- Logout: the connection gone while a marker exists deletes the key
  (`TYPE_CLEAR_RESTORE_CREDENTIAL`), the file and the marker, so a later restore stays logged
  out; a logout that did not finish is completed at the next start and never undone.
- Not along: the client certificate (Android's key chain, chosen again; the start screen warns,
  `ClientCertificateCheck`). Trusted server certificates come along with the settings.
- Testing by hand: only Android Studio's "Backup App Data" / "Restore App Data" carry the key;
  `bmgr backupnow` does not back up Play services' block store. Launch option "Nothing", so the
  app does not start after the installation.

## FOSS vs Play variant

Behaviour differences are expressed through nullability, not build flags: `unlockChecker` is
non-null only in the Play app, which makes `UnlockState` non-null and shows the unlock key
section, Play links, and "Recommend" pointing to Google Play. FOSS and web hide all of that.
`UnlockState.isUnlocked` (key installed or the check turned off) unlocks the extras, currently
the ML Kit scanner. Closed-source code only enters through `android-play`: it passes
`additionalBarcodeDecoders = mapOf(ML_KIT to MlKitBarcodeDecoderFactory)` to
`AndroidPlatformDependencies`; `apps:shared` never depends on `core:scanner-mlkit`. The same
goes for updates: `PlayApplication` wraps the GitHub updater in `PlayAppUpdater`
(`core:update-play`) through the `appUpdater` parameter. And for the watch: `PlayApplication`
publishes the login with `PhoneConnectionPublisher` (`core:wear`, `docs/features/wear.md`), the
FOSS app does not, its users log in on the watch through the phone's keyboard. And for the login
on a new device: `PlayApplication` starts `LoginBackup` (`core:restore-credentials`, see above);
FOSS has no Play services for the restore key, so its users log in again after moving. And for
assistants: only `android-play` declares `GrocyAppFunctions` and depends on
`androidx.appfunctions`, since Google links Gemini's connected apps to a Play listing
(`docs/features/assistant.md`); `AssistantActions` itself is in `core:assistant` for both.
