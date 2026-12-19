#!/usr/bin/env bash
# Starts a real Grocy with its demo data and an API key, for GrocyServerTest (docs/testing.md).
#
# Usage: start.sh <version|minimum|latest> <port>     (ENGINE=podman instead of docker)
# "minimum" is GrocyVersions.MINIMUM. Stop it with: docker rm -f grocy-test-<port>
set -euo pipefail

version=${1:?version, "minimum" or "latest"}
port=${2:?port}
engine=${ENGINE:-docker}
name="grocy-test-$port"
# The key of a server that only listens on this machine and is thrown away after the tests
api_key="grocy-kmp-test-key"
versions="$(dirname "$0")/../../core/model/src/commonMain/kotlin/com/patrickzedler/grocy/core/model/GrocyVersions.kt"

if [ "$version" = minimum ]; then
  version=$(sed -n 's/.*const val MINIMUM = "\(.*\)".*/\1/p' "$versions")
elif [ "$version" = latest ]; then
  # The redirect of the newest release, the API would need a token against its rate limit
  version=$(curl -fsS -o /dev/null -w '%{redirect_url}' \
    https://github.com/grocy/grocy/releases/latest | sed 's/.*\/v//')
fi
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "No Grocy version: $version" >&2; exit 1; }

# Only its PHP is used, which fits the Grocy of its time; a new Grocy has no image for days
image="ghcr.io/linuxserver/grocy:version-v$version"
"$engine" pull -q "$image" 2>/dev/null || image="ghcr.io/linuxserver/grocy:latest"

echo "Starting Grocy $version on port $port with $image"
"$engine" run -d --name "$name" -p "127.0.0.1:$port:8080" --entrypoint sh \
  -e VERSION="$version" -e API_KEY="$api_key" "$image" -euc '
    mkdir /grocy && cd /grocy
    curl -fsSL --retry 3 -o /tmp/grocy.zip \
      "https://github.com/grocy/grocy/releases/download/v$VERSION/grocy_$VERSION.zip"
    unzip -q /tmp/grocy.zip
    cp config-dist.php data/config.php

    # The demo mode fills its own database on the first visit
    GROCY_MODE=demo php -S 127.0.0.1:8081 -t public public/index.php 2>/tmp/demo.log &
    until curl -fsSL -o /dev/null http://127.0.0.1:8081/; do sleep 1; done
    kill $!
    mv data/grocy_en.db data/grocy.db
    [ ! -d data/storage/en ] || mv data/storage/en/* data/storage/

    # Then a normal server on it, which asks for the key
    php -r "
      \$db = new PDO(\"sqlite:data/grocy.db\");
      \$db->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
      \$db->prepare(\"INSERT INTO api_keys (api_key, user_id, expires) VALUES (?, 1, ?)\")
        ->execute([getenv(\"API_KEY\"), \"2999-12-31 23:59:59\"]);
    "
    PHP_CLI_SERVER_WORKERS=4 exec php -S 0.0.0.0:8080 -t public public/index.php
  ' > /dev/null

for _ in $(seq 90); do
  if curl -fsS -H "GROCY-API-KEY: $api_key" "http://127.0.0.1:$port/api/user" > /dev/null 2>&1; then
    echo "Grocy $version answers at http://127.0.0.1:$port"
    exit 0
  fi
  sleep 1
done
"$engine" logs "$name" >&2
echo "Grocy $version did not start" >&2
exit 1
