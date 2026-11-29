#!/usr/bin/env bash
# Fails unless the tag (e.g. v0.1.0) matches versionName in app/build.gradle.kts.
set -euo pipefail

tag="$1"
version="$(sed -nE 's/^ *versionName = "([^"]+)".*/\1/p' app/build.gradle.kts)"
if [ "v$version" != "$tag" ]; then
  echo "::error::Tag $tag does not match the versionName $version of app/build.gradle.kts."
  exit 1
fi
