#!/usr/bin/env sh
# Deploys the privacy policy pages under /privacy/ to the Cloudflare Pages project $1 (created on
# the first run) and the worker that serves them at $2 (privacy/worker), then checks both
# languages. Needs CLOUDFLARE_API_TOKEN and CLOUDFLARE_ACCOUNT_ID.
set -eu

project="$1"
public="$2"
source="$(cd "$(dirname "$0")" && pwd)"
site="$(mktemp -d)"
log="$(mktemp)"
trap 'rm -rf "$site" "$log"' EXIT

# Only the pages, never this script or the worker; the paths are the public ones, so the worker
# passes them on unchanged, and the project's own root sends old links there
mkdir -p "$site/privacy/de"
cp "$source/_headers" "$source/_redirects" "$site/"
cp "$source/index.html" "$source/privacy.css" "$site/privacy/"
cp "$source/de/index.html" "$site/privacy/de/"

export WRANGLER_SEND_METRICS=false
wrangler="npx --yes wrangler@4.169.1"
if ! $wrangler pages project list | grep -q " $project "; then
    $wrangler pages project create "$project" --production-branch=main
fi

# A failed upload must fail the job, which a pipe into tee would hide
status=0
$wrangler pages deploy "$site" \
    --project-name="$project" --branch=main --commit-dirty=true > "$log" 2>&1 || status=$?
cat "$log"
[ "$status" -eq 0 ] || exit "$status"

url="$(grep -Eo 'https://[a-z0-9-]+\.[a-z0-9-]+\.pages\.dev' "$log" | head -n 1)"
[ -n "$url" ] || { echo "no deployment URL in wrangler's output" >&2; exit 1; }

# A new deployment can take a moment to answer everywhere, the DNS of a new project minutes
await_page() {
    i=0
    until curl -fs "$1" | grep -q '<h1>'; do
        i=$((i + 1))
        [ "$i" -lt 150 ] || { echo "$1 does not answer" >&2; exit 1; }
        sleep 2
    done
}
await_page "$url/privacy/"
await_page "$url/privacy/de/"

(cd "$source/worker" && $wrangler deploy)

# A new route takes a while to reach every data center; until then the web app's project answers
await_headers() {
    i=0
    until curl -fsSI "$1" | tr -d '\r' | grep -qi '^content-security-policy:'; do
        i=$((i + 1))
        [ "$i" -lt 150 ] || { echo "$1 lacks its headers" >&2; exit 1; }
        sleep 2
    done
}
await_page "$public"
await_page "${public}de/"
await_headers "$public"
