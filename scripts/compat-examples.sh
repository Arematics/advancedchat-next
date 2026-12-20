#!/bin/sh
# Writes what the version in gradle.properties sends and stores, so all later versions are tested with it.
set -eu

cd "$(dirname "$0")/.."
version=$(sed -n 's/^mod_version=//p' gradle.properties)
folder=core/src/test/resources/compat/$version
if git rev-parse --verify --quiet "refs/tags/v$version" > /dev/null; then
    echo "$version is released already, its examples must never change. Set the new version first." >&2
    exit 1
fi

rm -rf "$folder"
./gradlew :core:test --tests '*CompatibilityTest.writeExamples' "-PcompatVersion=$version" --rerun --console=plain "$@"
echo "Written: $folder"
