#!/bin/sh
# Draws logo, icon and banner again after a change in docs/branding. Needs Python and Chrome or Chromium.
#
#   CHROME=/path/to/chrome scripts/branding.sh
set -eu

cd "$(dirname "$0")/../docs/branding"
python3 logo.py

render() {
    "${CHROME:-google-chrome}" --headless --hide-scrollbars --allow-file-access-from-files \
        --default-background-color=00000000 --force-device-scale-factor="$4" --window-size="$3" \
        --screenshot="$2" "file://$PWD/$1" 2> /dev/null
}

render banner.html "$PWD/banner.png" 1280,400 2
printf '<!doctype html><style>*{margin:0;overflow:hidden}</style><img src="logo.svg" style="width:100vw">' > logo.html
trap 'rm -f logo.html' EXIT
render logo.html "$PWD/logo.png" 512,512 1
render logo.html "$PWD/../../app-fabric/src/main/resources/assets/advancedchat-next/icon.png" 128,128 1
