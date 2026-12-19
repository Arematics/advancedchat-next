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

page() {
    printf '<!doctype html><style>*{margin:0;overflow:hidden}</style><img src="%s" style="width:100vw">' "$1" > page.html
}

trap 'rm -f page.html' EXIT
render banner.html "$PWD/banner.png" 1280,400 1.4
page mark.svg
render page.html "$PWD/mark.png" 1024,1024 1
page logo.svg
render page.html "$PWD/logo.png" 512,512 1
render page.html "$PWD/../../app-fabric/src/main/resources/assets/advancedchat-next/icon.png" 128,128 1
