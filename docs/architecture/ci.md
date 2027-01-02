# CI and releases

## Workflows (`.github/workflows`)

- `checks.yml` (every push to `main`, every pull request): `allTests`, test reports on failure.
- `grocy.yml` (changes of the data layer, weekly): `GrocyServerTest` on the oldest supported and
  the newest Grocy (`docs/testing.md`).
- `nightly.yml` (daily 02:00 UTC, skipped without new commits): signed FOSS and Play nightly APKs,
  the web app on `grocy-nightly.patrickzedler.com`, a reproducibility check that builds the
  unsigned FOSS release twice and compares the bytes, then it replaces the `nightly` release.
- `screenshots.yml` (changed raw screenshots, template or texts, monthly for a new Android version):
  renders the store screenshots and the feature graphic and commits them to `main`.
- `release.yml` (a tag `v*` equal to `v` + `grocy.versionName`): `allTests`, the signed FOSS and
  Play APKs, `Grocy-web-<tag>.zip` and `SHA256SUMS` on the GitHub release, the Play and Wear
  bundles as artifacts, the Docker image `ghcr.io/<owner>/grocy-kmp-web` (amd64 and arm64;
  `1.2.3`, `1.2`, `latest`) and the web app on `grocy.patrickzedler.com`. A tag with a suffix
  (`v1.0.0-rc1`) is a pre-release: not deployed to the web, skipped by the update check, older
  than the release of its numbers. A release created by hand for the tag before the workflow gets
  there keeps its notes, the workflow only adds the files.
- The privacy policy has no workflow: the developer's website shows `privacy/en.md` and
  `privacy/de.md` at `patrickzedler.com/grocy-kmp/privacy/` (English, `de/` German) and reads them
  when it is built. After a change here, start the website's build by hand, until then the former
  version stays online. The texts use the website's subset of Markdown (no italics, numbered lists,
  tables, HTML or links within the page); with a mistake its build fails.
  `PrivacyPolicyTextsTest` keeps the structure of both languages the same.
- Actions are pinned by commit SHA; Dependabot updates them weekly.

## Signing

Signing reads `RELEASE_*` and `NIGHTLY_*` variables (`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`,
`KEY_ALIAS`, `KEY_PASSWORD`). Without them builds are unsigned, never debug-signed. FOSS and Play
share the application id and the release key, and Play App Signing uses that key too (uploaded
as the app signing key, not one Google created): the Play Store's app, the Play APK and the FOSS
APK install over each other with their data.

## Web hosting

- Cloudflare Pages, projects `grocy-web` and `grocy-web-nightly`, each with its own domain. Two
  origins, so release and nightly never share logins, settings or the database; a shared
  `github.io` origin would let every other site of the account read the API keys in
  `localStorage`.
- `apps/web/deploy/cloudflare-pages.sh` drops the source maps, adds a `404.html` (Pages answers
  missing files with the app otherwise) and `_headers` like `nginx.conf`, deploys and checks the
  site with `check-site.sh`.
- The Docker image (`apps/web/docker`): `nginxinc/nginx-unprivileged` on port 8080, pinned by
  digest. `nginx.conf`: gzip, `no-cache` except the content-hashed files (a year, immutable),
  `nosniff`, `no-referrer`, `frame-ancestors 'none'`; no further CSP, the app connects to any Grocy
  server. URLs use a hash, so no fallback to `index.html` is needed. `check.sh` builds and checks
  the image in `nightly.yml` and `release.yml`.

## Store texts

F-Droid and IzzyOnDroid read `fastlane/metadata/android/en-US/`, in English only: title, short
description (at most 80 characters), full description (at most 4000), and
`changelogs/<versionCode>.txt` (at most 500) for every release. They describe the FOSS app, so no
Play-only features.

Google Play's are in `assets/google-play/en-US/`, English only too, entered in the Play Console by
hand. The phone's release notes are the same changelogs, the watch has its own in
`changelogs/<versionCode>.txt` there (1,000,000 more than the phone's code). The texts add the Wear
OS app, which shares the entry, and the Play-only features, without HTML. They are outside
`fastlane/` so that F-Droid does not take them. A feature worth a line goes into both descriptions;
`StoreTextsTest` checks the limits.
The store icon (512 x 512 px) is `assets/google-play/icon.png`. The feature graphic is
`featured.png` beside it: 1024 x 500 px without transparency, required by Google. It is rendered
from `featured-template.svg` and the first phone screenshot (below).

`app_access.txt` there is the instruction for Google's reviewers (Play Console, "Sign in details").
They get in with the demo server, which accepts any API key. Google rejected the app twice while the
fields for username and password were empty, so they hold the demo's address (`en.demo.grocy.info`)
and the key `demo`, and the text explains the login form first. Change it with the login screens;
the test checks that it names their buttons and fields. Google also wants access to the paid
features. How reviewers get it is only in the Play Console, because this repository is public: keep
that paragraph there when the text changes (at most 500 characters in total).

The unlock app has its own entry in Google Play; its texts are in
`assets/google-play/unlock/en-US/`, with `<b>` for the headings. Its code is in another
repository (`patzly/grocy-android-unlock`).

Both stores have the same title, longer than the launcher's "Grocy": it names this project and what
the app is for, so that nobody takes it for the Grocy project's own app (at most 30 characters).

### Store screenshots

Taken by hand in emulators. When one of these screens changes visibly, take its screenshot again.
The text stands above the phone, in one line:

| File | Screen | Text |
|---|---|---|
| `phone_1` | Start screen | Your household at a glance |
| `phone_2` | Stock overview with pictures and colored due dates | Know what’s in stock |
| `phone_3` | Shopping list, grouped, a few items checked off | Shop together, even offline |
| `phone_4` | Purchase with a product selected | Restock in a few taps |
| `phone_5` | Recipes as gallery | Cook with what you have |
| `phone_6` | Meal plan | Plan your week |
| `tablet_1` | Start screen with the stock overview beside it | |
| `tablet_2` | Shopping list with the form of an item beside it | |
| `tablet_3` | Recipes with a recipe beside them | |
| `tablet_4` | Meal plan as week grid | |
| `wear_1` | Start page | |
| `wear_2` | Shopping list | |
| `wear_3` | Chores | |
| `wear_4` | Recipe with its ingredients (the demo's cooking steps are only "Lorem ipsum") | |

- Every screenshot: the app in English, sample data on an own server (the demo's warning would show
  on the start screen), no notifications or carrier in the status bar, battery and Wi-Fi full.
  `adb exec-out screencap -p > phone_1.png` takes it without the emulator's frame.
- Phone (upright): saved as `assets/screenshots/raw/phone_<n>.png`, 1280 x 2856 px, with an empty
  status bar and transparent corners; `screenshots.yml` does the rest (below).
- Tablet (landscape): saved as `assets/screenshots/raw/tablet_<n>.png`, 2560 x 1440 px (the
  Pixel Tablet has 16:10: `adb shell wm size 2560x1440`), with a tidy status bar and without
  transparent corners. They stay without frame and text, which Google advises against on large
  screens. The same pictures serve 7 inch, 10 inch and Chromebook; Google has no place for
  foldables.
- Watch ("Wear OS Large Round"): saved as `assets/screenshots/raw/wear_<n>.png`, 454 x 454 px.
  Google requires 1:1, at least 384 x 384 px, and forbids a watch frame, mask, transparency and
  added text. They show the app, not its tiles, which look poor as a picture.
- Google takes no alpha channel, which `screencap` usually adds: upload the ones of `generated/`.

`tools/store-screenshots/render.py` puts each raw phone screenshot into `screenshot-template.svg`,
in place of the rectangle `screenshot-bounds`, with its text from the table above (`description`)
and the newest stable Android version as the time (`time`, Android 17: 17:00, from endoflife.date).
The ids in the template must stay. It writes:

- `assets/screenshots/generated/`: 1125 x 2000 px without alpha channel, for the stores. The raw
  tablet and watch screenshots get here unchanged, after a check of their size and transparency.
- `assets/screenshots/generated-rounded/`: with round corners and a transparent margin, for the
  README, because GitHub removes styles from it.
- `assets/google-play/featured.png`: the feature graphic, `raw/phone_1.png` in place of the
  rectangle `screenshot-bounds` of `featured-template.svg`, with the same time and no text.

Chrome renders it, not Inkscape, with a fixed version of Google Sans Flex from Google Fonts that
the script downloads, so nothing needs to be installed. It stops if a text is too wide for one line
with a margin. Only screenshots with changed inputs are rendered again (`generated/inputs.json`).

When the watch app changes, also check the "WEAR OS" part of the description, which names tiles,
widgets and complications and never says "Android Wear".
