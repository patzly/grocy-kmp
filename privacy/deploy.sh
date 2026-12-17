#!/usr/bin/env sh
# Deploys the privacy policy pages to the Cloudflare Pages project $1 (created on the first run)
# and checks both languages. Needs CLOUDFLARE_API_TOKEN and CLOUDFLARE_ACCOUNT_ID.
set -eu

project="$1"
source="$(cd "$(dirname "$0")" && pwd)"
site="$(mktemp -d)"
log="$(mktemp)"
trap 'rm -rf "$site" "$log"' EXIT

# Only the pages, never this script
mkdir -p "$site/de"
cp "$source/index.html" "$source/privacy.css" "$source/_headers" "$site/"
cp "$source/de/index.html" "$site/de/"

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
for page in / /de/; do
    i=0
    until curl -fs "$url$page" | grep -q '<h1>'; do
        i=$((i + 1))
        [ "$i" -lt 150 ] || { echo "$url$page does not answer" >&2; exit 1; }
        sleep 2
    done
done
curl -fsSI "$url/" | tr -d '\r' | grep -qi '^content-security-policy:' \
    || { echo "$url/ lacks its headers" >&2; exit 1; }
