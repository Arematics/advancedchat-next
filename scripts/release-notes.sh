#!/bin/sh
# Prints the section of a version in CHANGELOG.md. Fails if it is missing or gradle.properties has another version.
set -eu

version=$1
cd "$(dirname "$0")/.."
built=$(sed -n 's/^mod_version=//p' gradle.properties)
if [ "$built" != "$version" ]; then
    echo "The release is called $version, but mod_version in gradle.properties is $built" >&2
    exit 1
fi

notes=$(awk -v heading="## $version" '
    /^## / { inside = ($0 == heading || index($0, heading " ") == 1); next }
    inside
' CHANGELOG.md)
if [ -z "$(printf %s "$notes" | tr -d '[:space:]')" ]; then
    echo "CHANGELOG.md has no section \"## $version\"" >&2
    exit 1
fi
printf '%s\n' "$notes"
