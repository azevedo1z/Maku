#!/usr/bin/env bash
# Writes the release keystore and keystore.properties from the MAKU_* secrets (passed as env vars).
set -euo pipefail

: "${KEYSTORE_BASE64:?Missing secret MAKU_KEYSTORE_BASE64 (see the README)}"
: "${KEYSTORE_PASSWORD:?Missing secret MAKU_KEYSTORE_PASSWORD (see the README)}"
: "${KEY_ALIAS:?Missing secret MAKU_KEY_ALIAS (see the README)}"
: "${KEY_PASSWORD:?Missing secret MAKU_KEY_PASSWORD (see the README)}"

keystore="${RUNNER_TEMP:-/tmp}/maku-release.jks"
printf '%s' "$KEYSTORE_BASE64" | base64 --decode > "$keystore"
{
  echo "storeFile=$keystore"
  echo "storePassword=$KEYSTORE_PASSWORD"
  echo "keyAlias=$KEY_ALIAS"
  echo "keyPassword=$KEY_PASSWORD"
} > keystore.properties
