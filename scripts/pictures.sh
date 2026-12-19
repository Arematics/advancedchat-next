#!/bin/sh
# Takes the pictures of the README again, in the real game with a hidden window. Needs ImageMagick.
set -eu

cd "$(dirname "$0")/.."
. scripts/java.sh
./gradlew :app-fabric:runClientGameTest -Pbackend=vulkan -Ponly=showcase --console=plain
for picture in app-fabric/build/run/clientGameTest-vulkan/screenshots/*_showcase-*.png; do
    name=${picture##*_showcase-}
    magick "$picture" -quality 88 "docs/images/${name%.png}.webp"
done
