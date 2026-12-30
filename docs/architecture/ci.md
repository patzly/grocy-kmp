# CI and releases

## Workflows (`.github/workflows`)

- `checks.yml` (every push to `main`, every pull request): `allTests`, test reports on failure.
- `grocy.yml` (changes of the data layer, weekly): `GrocyServerTest` on the oldest supported and
  the newest Grocy (`docs/testing.md`).
- `nightly.yml` (daily 02:00 UTC, skipped without new commits): signed FOSS and Play nightly APKs,
  the web app on `grocy-nightly.patrickzedler.com`, a reproducibility check that builds the
  unsigned FOSS release twice and compares the bytes, then it replaces the `nightly` release.
- `release.yml` (a tag `v*` equal to `v` + `grocy.versionName`): `allTests`, the signed FOSS and
  Play APKs, `Grocy-web-<tag>.zip` and `SHA256SUMS` on the GitHub release, the Play and Wear
  bundles as artifacts, the Docker image `ghcr.io/<owner>/grocy-kmp-web` (amd64 and arm64;
  `1.2.3`, `1.2`, `latest`) and the web app on `grocy.patrickzedler.com`. A tag with a suffix
  (`v1.0.0-rc1`) is a pre-release: not deployed to the web, skipped by the update check, older
  than the release of its numbers.
- `homepage.yml` (changes of `privacy/*.md` on `main`): starts the build of the developer's website
  (`patzly/pz-homepage`), which shows the privacy policy at `patrickzedler.com/grocy-kmp/privacy/`
  (English, `de/` German) and reads the newest texts from here, independent of releases. Needs the
  secret `HOMEPAGE_TOKEN`: a fine-grained token with "Actions: read and write" for that repository
  only. The texts use the website's subset of Markdown (no italics, numbered lists, tables, HTML or
  links within the page); with a mistake its build fails and the published policy stays.
  `PrivacyPolicyTextsTest` keeps the structure of both languages the same.
- `privacy.yml` (changes of `privacy/worker/` on `main`): a Cloudflare Worker redirects the policy's
  former address `grocy.patrickzedler.com/privacy/`, which published apps link to, while the web app
  keeps the rest of the host; the service worker leaves those paths alone. The worker's tests run
  first.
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
