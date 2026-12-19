#!/bin/sh
# Starts Minecraft with the mod, for trying it out. No Minecraft account is needed for a local server.
#
#   scripts/client.sh              title screen
#   scripts/client.sh localhost    joins the server of scripts/server.sh right away
#
# NAME=Alex chooses another player name. The game folder is app-fabric/run.
set -eu

cd "$(dirname "$0")/.."
. scripts/java.sh

if [ ! -d .local-maven/io/wispforest ]; then
    echo "Building owo-lib once, this takes a few minutes"
    scripts/install-owo.sh
fi

arguments="--username ${NAME:-Dev}"
if [ $# -gt 0 ]; then arguments="$arguments --quickPlayMultiplayer $1"; fi
exec ./gradlew :app-fabric:runClient --args="$arguments" --console=plain
