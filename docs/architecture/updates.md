# Updates

- `AppUpdater` per platform, run by `UpdateRepository`. About has "Check for updates" everywhere.
  Only the web app checks by itself (at start, back in the foreground, every 4 hours). "Later"
  postpones a version for the session. Never reload or install without the user's tap.
- Android outside Google Play (FOSS, nightly, APKs): `GitHubAppUpdater` asks GitHub's public API
  without credentials. Releases compare versions, nightly builds their commit with the `nightly`
  release. Installing opens the release page; the app never installs APKs itself.
- The Play app installed by the Play Store uses Play's in-app updates; other installs fall back to
  GitHub.
- Web: every deployment has a build id (the commit), compiled into the app and written into
  `precache.json` with the file list. `sw.js?build=<id>` caches exactly the files of its build,
  serves them cache first, leaves `privacy/` and other origins to the network and deletes older
  caches. A check fetches `precache.json` with `no-store`; a new build's worker downloads in the
  background, and the update is offered once installed. Builds without id (the dev server)
  register no worker, so local builds always run fresh code.
- The service worker also answers taps on notifications (`docs/features/notifications.md`).
