#!/usr/bin/env bash
# Builds owo-lib for Minecraft 26.3 from a pinned commit into .local-maven.
# There is no official owo-lib release for 26.3 yet. Delete this script once there is one.
set -euo pipefail

REPOSITORY="https://github.com/metabrixkt/owo-lib.git"
COMMIT="9cc0d8c067b3392c88c14d3e3adde640edff49d3"
BRANCH="26.3"

root="$(cd "$(dirname "$0")/.." && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

git clone --quiet --branch "$BRANCH" "$REPOSITORY" "$work/owo-lib"
git -C "$work/owo-lib" checkout --quiet --detach "$COMMIT"

cd "$work/owo-lib"
# Their build requires these variables, the remote repository itself is never used
MAVEN_URL="file://$work/unused" MAVEN_USER="" MAVEN_PASSWORD="" \
    ./gradlew :publishToMavenLocal -Dmaven.repo.local="$root/.local-maven" --console=plain
