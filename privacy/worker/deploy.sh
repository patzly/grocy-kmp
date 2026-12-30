#!/usr/bin/env sh
# Deploys the worker that redirects the policy's former address $1 to the website, then checks both
# languages. Needs CLOUDFLARE_API_TOKEN and CLOUDFLARE_ACCOUNT_ID.
set -eu

public="$1"
cd "$(dirname "$0")"

WRANGLER_SEND_METRICS=false npx --yes wrangler@4.176.0 deploy

# It takes a while until every data center has the new version
await_policy() {
    i=0
    until curl -fsL -o /dev/null -w '%{num_redirects} %{url_effective}' "$1" |
        grep -q "^1 https://patrickzedler.com/grocy-kmp$2\$"; do
        i=$((i + 1))
        [ "$i" -lt 150 ] || { echo "$1 does not lead to the policy" >&2; exit 1; }
        sleep 2
    done
}
await_policy "$public" /privacy/
await_policy "${public}de/" /privacy/de/
