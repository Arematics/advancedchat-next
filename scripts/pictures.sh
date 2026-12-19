#!/bin/sh
# Takes the pictures of the README again, in the real game with a hidden window. Needs ImageMagick.
# Pictures for the gallery of a download page, below 1 MB each, end up in app-fabric/build/gallery.
set -eu

cd "$(dirname "$0")/.."
. scripts/java.sh
./gradlew :app-fabric:runClientGameTest -Pbackend=vulkan -Ponly=showcase --console=plain
gallery=app-fabric/build/gallery
mkdir -p "$gallery"
for picture in app-fabric/build/run/clientGameTest-vulkan/screenshots/*_showcase-*.png; do
    file=${picture##*/}
    name=${file#*_showcase-}
    magick "$picture" -quality 88 "docs/images/${name%.png}.webp"
    magick "$picture" -sampling-factor 4:4:4 -define jpeg:extent=950KB "$gallery/${file%%_*}-${name%.png}.jpg"
done
