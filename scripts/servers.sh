#!/usr/bin/env bash
# Downloads the Paper server and the Velocity proxy for runServersTest into .servers. Builds and checksums are pinned.
set -euo pipefail

PAPER="2279e4e07120679c8847eee24565b37494b8189b7fd9f33767a3757f2f041364/paper-26.3-273.jar"
VELOCITY="35a5596a5468a035d8a32c8de5ebb0dc6b8d8f0cc3ff5169d514aca762af8aa8/velocity-4.2.0-30.jar"

folder="$(cd "$(dirname "$0")/.." && pwd)/.servers"
mkdir -p "$folder"

checksum() {
    if command -v sha256sum > /dev/null; then sha256sum "$1"; else shasum -a 256 "$1"; fi | cut -d ' ' -f 1
}

download() {
    local jar="$folder/$1" expected="${2%%/*}"
    if [ -f "$jar" ] && [ "$(checksum "$jar")" = "$expected" ]; then return; fi

    curl --fail --silent --show-error --location --retry 3 \
        --output "$jar.part" "https://fill-data.papermc.io/v1/objects/$2"
    if [ "$(checksum "$jar.part")" != "$expected" ]; then
        rm "$jar.part"
        echo "$1 has the wrong checksum" >&2
        exit 1
    fi
    mv "$jar.part" "$jar"
}

download Paper.jar "$PAPER"
download Velocity.jar "$VELOCITY"

# Paper gets the server of Mojang itself. Once is enough for all servers of the test.
cd "$folder"
"${JAVA_HOME:+$JAVA_HOME/bin/}java" -Dpaperclip.patchonly=true "-DbundlerRepoDir=$folder/repo" -jar Paper.jar
